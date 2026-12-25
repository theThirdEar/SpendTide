package com.spendtide.app.testutil

import com.spendtide.app.data.backup.BackupOperations
import com.spendtide.app.data.backup.ExportResult
import com.spendtide.app.domain.backup.BackupFormat
import com.spendtide.app.domain.backup.BudgetAction
import com.spendtide.app.domain.backup.BudgetApplyResult
import com.spendtide.app.domain.backup.BudgetPreview
import com.spendtide.app.domain.backup.CategoryPreview
import com.spendtide.app.domain.backup.ImportPreview
import com.spendtide.app.domain.backup.ImportPreviewResult
import com.spendtide.app.domain.backup.ImportResult
import com.spendtide.app.domain.backup.ImportWarning
import com.spendtide.app.domain.backup.MineInfo
import com.spendtide.app.domain.backup.RecordPreview

internal fun testBudgetPreview(
    local: Long? = 10_000,
    backup: Long? = 20_000,
    defaultAction: BudgetAction = BudgetAction.KEEP_LOCAL,
    availableActions: List<BudgetAction> = listOf(BudgetAction.KEEP_LOCAL, BudgetAction.USE_BACKUP),
    effective: Long? = local,
): BudgetPreview =
    BudgetPreview(
        localBudgetMinor = local,
        backupBudgetMinor = backup,
        defaultAction = defaultAction,
        availableActions = availableActions,
        effectiveBudgetMinor = effective,
    )

@Suppress("LongParameterList")
internal fun testImportPreview(
    format: BackupFormat = BackupFormat.SPENDTIDE_V1,
    canConfirm: Boolean = true,
    budget: BudgetPreview = testBudgetPreview(),
    categories: CategoryPreview =
        CategoryPreview(
            sourceCount = 0,
            newCategories = emptyList(),
            mergedCategories = emptyList(),
            conflicts = emptyList(),
            illegalRows = emptyList(),
        ),
    records: RecordPreview =
        RecordPreview(
            sourceCount = 0,
            importable = emptyList(),
            fileDuplicateCount = 0,
            alreadyExistsCount = 0,
            referenceConflictCount = 0,
            illegalCount = 0,
            illegalIssues = emptyList(),
            conflictIssues = emptyList(),
        ),
    warnings: List<ImportWarning> = emptyList(),
    mine: MineInfo? = null,
): ImportPreview =
    ImportPreview(
        format = format,
        fileSha256 = "test-file-sha256",
        mine = mine,
        budget = budget,
        categories = categories,
        records = records,
        warnings = warnings,
        canConfirm = canConfirm,
    )

internal class FakeBackupOperations(
    var minePreviewResult: ImportPreviewResult =
        ImportPreviewResult.Ready(
            testImportPreview(
                format = BackupFormat.MINE_LEGACY,
                budget =
                    testBudgetPreview(
                        local = 10_000,
                        backup = null,
                        defaultAction = BudgetAction.NONE,
                        availableActions = emptyList(),
                        effective = 10_000,
                    ),
                mine =
                    MineInfo(
                        clientVersionCode = 62,
                        clientVersion = "0.6.2",
                        deviceName = "fixture",
                        backupDate = 1_700_000_000_000,
                        declaredRecordCount = 0,
                        accountIds = setOf(1L),
                    ),
            ),
        ),
    var spendTidePreviewResult: ImportPreviewResult = ImportPreviewResult.Ready(testImportPreview()),
    var confirmResult: ImportResult =
        ImportResult(
            categoriesInserted = 1,
            recordsInserted = 2,
            budget = BudgetApplyResult(com.spendtide.app.domain.backup.BudgetApplyStatus.SKIPPED),
        ),
    var retryBudgetResult: BudgetApplyResult =
        BudgetApplyResult(com.spendtide.app.domain.backup.BudgetApplyStatus.APPLIED),
    var exportResult: ExportResult =
        ExportResult.Success(fileName = "spendtide-backup-test.json", categoryCount = 1, recordCount = 2),
) : BackupOperations {
    var previewException: Throwable? = null
    var confirmException: Throwable? = null
    var retryBudgetException: Throwable? = null
    var exportException: Throwable? = null
    var lastDocumentId: String? = null
    var lastBudgetAction: BudgetAction? = null
    var lastPreview: ImportPreview? = null
    var exportCallCount = 0

    override fun suggestedExportFileName(): String = "spendtide-backup-test.json"

    override suspend fun previewMine(documentId: String): ImportPreviewResult {
        lastDocumentId = documentId
        previewException?.let { throw it }
        return minePreviewResult
    }

    override suspend fun previewSpendTide(documentId: String): ImportPreviewResult {
        lastDocumentId = documentId
        previewException?.let { throw it }
        return spendTidePreviewResult
    }

    override suspend fun confirm(
        preview: ImportPreview,
        budgetAction: BudgetAction,
    ): ImportResult {
        lastPreview = preview
        lastBudgetAction = budgetAction
        confirmException?.let { throw it }
        return confirmResult
    }

    override suspend fun retryBudget(
        preview: ImportPreview,
        budgetAction: BudgetAction,
    ): BudgetApplyResult {
        lastBudgetAction = budgetAction
        retryBudgetException?.let { throw it }
        return retryBudgetResult
    }

    override suspend fun export(documentId: String): ExportResult {
        exportCallCount += 1
        lastDocumentId = documentId
        exportException?.let { throw it }
        return exportResult
    }
}
