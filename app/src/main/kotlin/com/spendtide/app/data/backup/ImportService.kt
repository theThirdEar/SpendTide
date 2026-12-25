package com.spendtide.app.data.backup

import androidx.room.withTransaction
import com.spendtide.app.data.local.CategoryDao
import com.spendtide.app.data.local.CategoryEntity
import com.spendtide.app.data.local.RecordDao
import com.spendtide.app.data.local.SpendTideDatabase
import com.spendtide.app.data.local.toDomain
import com.spendtide.app.data.local.toEntity
import com.spendtide.app.data.repository.CategoryNamePolicy
import com.spendtide.app.domain.backup.BackupLimits
import com.spendtide.app.domain.backup.BudgetAction
import com.spendtide.app.domain.backup.BudgetApplyResult
import com.spendtide.app.domain.backup.BudgetApplyStatus
import com.spendtide.app.domain.backup.BudgetPreview
import com.spendtide.app.domain.backup.ExistingLedger
import com.spendtide.app.domain.backup.ImportPreview
import com.spendtide.app.domain.backup.ImportPreviewEngine
import com.spendtide.app.domain.backup.ImportPreviewResult
import com.spendtide.app.domain.backup.ImportResult
import com.spendtide.app.domain.category.CategoryType
import com.spendtide.app.domain.preferences.BudgetPreferences
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.InputStream
import java.time.Clock
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ImportService
    @Inject
    constructor(
        private val database: SpendTideDatabase,
        private val categoryDao: CategoryDao,
        private val recordDao: RecordDao,
        private val budgetPreferences: BudgetPreferences,
        private val clock: Clock,
    ) {
        suspend fun previewMine(
            input: InputStream,
            limits: BackupLimits = BackupLimits(),
        ): ImportPreviewResult =
            withContext(Dispatchers.IO) {
                ImportPreviewEngine.previewMine(
                    input = input,
                    existing = loadExistingLedger(),
                    limits = limits,
                    importedAt = clock.instant(),
                )
            }

        suspend fun previewSpendTide(
            input: InputStream,
            limits: BackupLimits = BackupLimits(),
        ): ImportPreviewResult =
            withContext(Dispatchers.IO) {
                ImportPreviewEngine.previewSpendTide(
                    input = input,
                    existing = loadExistingLedger(),
                    limits = limits,
                )
            }

        suspend fun confirm(
            preview: ImportPreview,
            budgetAction: BudgetAction,
        ): ImportResult {
            require(preview.canConfirm) { "预览没有可导入的内容" }
            requireAllowedBudgetAction(preview.budget, budgetAction)

            val now = clock.instant()
            val newCategoryEntities = preview.categories.newCategories.map { it.toEntity(now) }
            database.withTransaction {
                if (newCategoryEntities.isNotEmpty()) {
                    validateNewCategoryNames(newCategoryEntities)
                    categoryDao.insertAll(newCategoryEntities)
                }
                if (preview.records.importable.isNotEmpty()) {
                    recordDao.insertAll(
                        preview.records.importable.map { it.toEntity() },
                    )
                }
            }

            return ImportResult(
                categoriesInserted = preview.categories.newCategories.size,
                recordsInserted = preview.records.importable.size,
                budget = applyBudget(preview.budget, budgetAction),
            )
        }

        suspend fun retryBudget(
            preview: ImportPreview,
            budgetAction: BudgetAction,
        ): BudgetApplyResult {
            requireAllowedBudgetAction(preview.budget, budgetAction)
            return applyBudget(preview.budget, budgetAction)
        }

        private suspend fun loadExistingLedger(): ExistingLedger =
            ExistingLedger(
                categories = categoryDao.getAll().map { it.toDomain() },
                records = recordDao.getAll().map { it.toDomain() },
                monthlyBudgetMinor = budgetPreferences.getMonthlyBudget(),
            )

        private suspend fun validateNewCategoryNames(newCategories: List<CategoryEntity>) {
            val categories = categoryDao.getAll().toMutableList()
            newCategories.forEach { category ->
                if (category.archivedAt == null) {
                    CategoryNamePolicy.requireNameAvailable(
                        id = category.id,
                        type = CategoryType.valueOf(category.type),
                        name = category.name,
                        builtinKey = category.builtinKey,
                        categories = categories,
                    )
                }
                categories += category
            }
        }

        private fun requireAllowedBudgetAction(
            budget: BudgetPreview,
            action: BudgetAction,
        ) {
            val allowed =
                if (budget.backupBudgetMinor == null) {
                    action == BudgetAction.NONE
                } else {
                    action in budget.availableActions
                }
            require(allowed) { "预算动作不可用于此预览：$action" }
        }

        private suspend fun applyBudget(
            budget: BudgetPreview,
            action: BudgetAction,
        ): BudgetApplyResult {
            if (action != BudgetAction.USE_BACKUP) {
                return BudgetApplyResult(BudgetApplyStatus.SKIPPED)
            }
            return try {
                budgetPreferences.setMonthlyBudget(
                    checkNotNull(budget.backupBudgetMinor) { "备份预算缺失" },
                )
                BudgetApplyResult(BudgetApplyStatus.APPLIED)
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                BudgetApplyResult(
                    status = BudgetApplyStatus.FAILED,
                    errorMessage = "预算写入失败",
                )
            }
        }
    }
