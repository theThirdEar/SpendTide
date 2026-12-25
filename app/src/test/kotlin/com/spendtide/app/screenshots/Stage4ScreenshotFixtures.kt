package com.spendtide.app.screenshots

import com.spendtide.app.domain.backup.BackupFormat
import com.spendtide.app.domain.backup.BudgetAction
import com.spendtide.app.domain.backup.CategoryConflict
import com.spendtide.app.domain.backup.CategoryConflictKind
import com.spendtide.app.domain.backup.CategoryDifference
import com.spendtide.app.domain.backup.CategoryField
import com.spendtide.app.domain.backup.CategoryPreview
import com.spendtide.app.domain.backup.ImportWarning
import com.spendtide.app.domain.backup.LedgerCategory
import com.spendtide.app.domain.backup.MergedCategory
import com.spendtide.app.domain.backup.MineInfo
import com.spendtide.app.domain.backup.PlannedCategory
import com.spendtide.app.domain.backup.RecordPreview
import com.spendtide.app.domain.backup.RowIssue
import com.spendtide.app.domain.backup.WarningKind
import com.spendtide.app.domain.category.CategoryType
import com.spendtide.app.domain.category.DefaultCategories
import com.spendtide.app.domain.stats.StatsCalculationInput
import com.spendtide.app.domain.stats.StatsCalculator
import com.spendtide.app.domain.stats.StatsInterval
import com.spendtide.app.testutil.ledgerRecord
import com.spendtide.app.testutil.testBudgetPreview
import com.spendtide.app.testutil.testImportPreview
import com.spendtide.app.ui.backup.BackupImportState
import com.spendtide.app.ui.backup.BackupUiState
import com.spendtide.app.ui.categories.CategoryManagementUiState
import com.spendtide.app.ui.stats.StatsUiState
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneOffset

internal class Stage4ScreenshotFixtures(
    private val english: Boolean,
) {
    private val allCategories: List<LedgerCategory> =
        DefaultCategories.entries.mapIndexed { index, entry ->
            LedgerCategory(
                id = categoryId(entry.builtinKey),
                type = entry.type,
                iconKey = entry.iconKey,
                sortOrder = index,
                isSystem = entry.isSystem,
                builtinKey = entry.builtinKey,
                name = null,
                legacyUniqueName = entry.builtinKey,
            )
        }
    private val categoriesById: Map<String, LedgerCategory> = allCategories.associateBy { it.id }
    private val food = allCategories.first { it.builtinKey == "CanYin" }
    private val transport = allCategories.first { it.builtinKey == "JiaoTong" }
    private val coffee =
        LedgerCategory(
            id = "screenshot-custom-coffee",
            type = CategoryType.EXPENSE,
            iconKey = "card",
            sortOrder = 2,
            isSystem = false,
            builtinKey = null,
            name = "Coffee",
        )
    private val archivedCoffee =
        LedgerCategory(
            id = "screenshot-archived-coffee",
            type = CategoryType.EXPENSE,
            iconKey = "wine",
            sortOrder = 30,
            isSystem = false,
            builtinKey = null,
            name = localized("旧咖啡馆", "Old café"),
            archivedAt = Instant.parse("2026-11-01T00:00:00Z"),
        )
    private val statsAnchor = YearMonth.of(2026, 12)
    private val statsRecords =
        listOf(
            ledgerRecord("screenshot-lunch", food.id, CategoryType.EXPENSE, 1_234, "2026-12-25T04:00:00Z"),
            ledgerRecord("screenshot-dinner", food.id, CategoryType.EXPENSE, 2_000, "2026-12-24T12:00:00Z"),
            ledgerRecord(
                "screenshot-groceries",
                categoriesById.getValue(categoryId("ShiCai")).id,
                CategoryType.EXPENSE,
                3_560,
                "2026-12-24T18:00:00Z",
            ),
            ledgerRecord("screenshot-bus", transport.id, CategoryType.EXPENSE, 600, "2026-12-24T08:00:00Z"),
            ledgerRecord(
                "screenshot-salary",
                categoriesById.getValue(categoryId("XinZi")).id,
                CategoryType.INCOME,
                100_000,
                "2026-12-25T00:30:00Z",
            ),
        )

    val categoryManagementState =
        CategoryManagementUiState(
            selectedType = CategoryType.EXPENSE,
            active = listOf(food, coffee, transport),
            archived = listOf(archivedCoffee),
            isLoading = false,
        )

    val statsState: StatsUiState =
        run {
            val summary =
                StatsCalculator.calculate(
                    StatsCalculationInput(
                        records = statsRecords,
                        interval = StatsInterval.MONTH,
                        anchorMonth = statsAnchor,
                        type = CategoryType.EXPENSE,
                        zone = ZoneOffset.UTC,
                    ),
                )
            StatsUiState(
                interval = StatsInterval.MONTH,
                anchorMonth = statsAnchor,
                currentMonth = statsAnchor,
                selectedType = CategoryType.EXPENSE,
                totalMinor = summary.totalMinor,
                recordCount = summary.recordCount,
                categorySlices = summary.categorySlices,
                categories = categoriesById,
                trend = summary.trend,
                hideMoney = false,
                revealMoney = false,
                isLoading = false,
            )
        }

    val statsHiddenState: StatsUiState =
        statsState.copy(hideMoney = true, revealMoney = false)

    private val backupIdle =
        BackupUiState(
            suggestedExportFileName = "spendtide-backup-20261225-160000.json",
        )

    val backupIdleState: BackupUiState = backupIdle

    private val v1Budget =
        testBudgetPreview(
            local = 150_000,
            backup = 200_000,
            defaultAction = BudgetAction.KEEP_LOCAL,
            availableActions = listOf(BudgetAction.KEEP_LOCAL, BudgetAction.USE_BACKUP),
            effective = 150_000,
        )

    val backupPreviewState: BackupUiState =
        backupIdle.copy(
            importState =
                BackupImportState.Previewing(
                    preview =
                        testImportPreview(
                            format = BackupFormat.SPENDTIDE_V1,
                            budget = v1Budget,
                            categories =
                                CategoryPreview(
                                    sourceCount = 4,
                                    newCategories =
                                        listOf(
                                            PlannedCategory(
                                                sourceIndex = 0,
                                                id = "screenshot-import-coffee",
                                                builtinKey = null,
                                                name = "Coffee",
                                                legacyUniqueName = null,
                                                iconKey = "card",
                                                type = CategoryType.EXPENSE,
                                                sortOrder = 100,
                                                archivedAt = null,
                                                isSystem = false,
                                            ),
                                        ),
                                    mergedCategories =
                                        listOf(
                                            MergedCategory(
                                                sourceIndex = 1,
                                                existing = food,
                                                differences =
                                                    listOf(
                                                        CategoryDifference(
                                                            field = CategoryField.NAME,
                                                            existingValue = localized("餐饮", "Dining"),
                                                            importedValue = localized("咖啡", "Coffee"),
                                                        ),
                                                    ),
                                            ),
                                        ),
                                    conflicts =
                                        listOf(
                                            CategoryConflict(
                                                sourceIndex = 2,
                                                sourceId = "conflicting-category",
                                                reason = "分类名称与现有或内置分类重复",
                                                kind = CategoryConflictKind.NAME_DUPLICATE,
                                            ),
                                        ),
                                    illegalRows =
                                        listOf(
                                            RowIssue(
                                                rowIndex = 3,
                                                reason = "type 不合法",
                                            ),
                                        ),
                                ),
                            records =
                                RecordPreview(
                                    sourceCount = 6,
                                    importable =
                                        listOf(
                                            ledgerRecord(
                                                "screenshot-import-record",
                                                food.id,
                                                CategoryType.EXPENSE,
                                                2_500,
                                                "2026-12-20T10:00:00Z",
                                            ),
                                        ),
                                    fileDuplicateCount = 1,
                                    alreadyExistsCount = 2,
                                    referenceConflictCount = 1,
                                    illegalCount = 1,
                                    illegalIssues =
                                        listOf(
                                            RowIssue(
                                                rowIndex = 4,
                                                reason = "amountMinor 超出范围",
                                            ),
                                        ),
                                    conflictIssues =
                                        listOf(
                                            RowIssue(
                                                rowIndex = 5,
                                                reason = "库内已有记录内容不一致",
                                            ),
                                        ),
                                ),
                            warnings =
                                listOf(
                                    ImportWarning(
                                        kind = WarningKind.NOTE_TRUNCATED,
                                        rowIndex = 1,
                                        message = "备注超过 200 个 Unicode 码点，已截断",
                                    ),
                                ),
                        ),
                    selectedBudgetAction = BudgetAction.KEEP_LOCAL,
                ),
        )

    val backupMinePreviewState: BackupUiState =
        backupIdle.copy(
            importState =
                BackupImportState.Previewing(
                    preview =
                        testImportPreview(
                            format = BackupFormat.MINE_LEGACY,
                            budget =
                                testBudgetPreview(
                                    local = 150_000,
                                    backup = null,
                                    defaultAction = BudgetAction.NONE,
                                    availableActions = emptyList(),
                                    effective = 150_000,
                                ),
                            categories =
                                CategoryPreview(
                                    sourceCount = 2,
                                    newCategories =
                                        listOf(
                                            PlannedCategory(
                                                sourceIndex = 0,
                                                id = "screenshot-mine-coffee",
                                                builtinKey = null,
                                                name = "Coffee",
                                                legacyUniqueName = null,
                                                iconKey = "card",
                                                type = CategoryType.EXPENSE,
                                                sortOrder = 100,
                                                archivedAt = null,
                                                isSystem = false,
                                            ),
                                        ),
                                    mergedCategories =
                                        listOf(
                                            MergedCategory(
                                                sourceIndex = 1,
                                                existing = food,
                                                differences =
                                                    listOf(
                                                        CategoryDifference(
                                                            field = CategoryField.NAME,
                                                            existingValue = localized("餐饮", "Dining"),
                                                            importedValue = localized("咖啡", "Coffee"),
                                                        ),
                                                    ),
                                            ),
                                        ),
                                    conflicts = emptyList(),
                                    illegalRows = emptyList(),
                                ),
                            records =
                                RecordPreview(
                                    sourceCount = 1,
                                    importable =
                                        listOf(
                                            ledgerRecord(
                                                "screenshot-mine-record",
                                                food.id,
                                                CategoryType.EXPENSE,
                                                1_800,
                                                "2026-12-20T10:00:00Z",
                                            ),
                                        ),
                                    fileDuplicateCount = 0,
                                    alreadyExistsCount = 0,
                                    referenceConflictCount = 0,
                                    illegalCount = 0,
                                    illegalIssues = emptyList(),
                                    conflictIssues = emptyList(),
                                ),
                            warnings =
                                listOf(
                                    ImportWarning(
                                        kind = WarningKind.MULTIPLE_ACCOUNT_IDS,
                                        rowIndex = null,
                                        message = "文件包含多个 accountId：${setOf(1_001L, 1_002L)}",
                                    ),
                                ),
                            mine =
                                MineInfo(
                                    clientVersionCode = 62,
                                    clientVersion = "0.6.2",
                                    deviceName = "fixture-device",
                                    backupDate = 1_700_000_000_000,
                                    declaredRecordCount = 1,
                                    accountIds = setOf(1_001L, 1_002L),
                                ),
                        ),
                    selectedBudgetAction = BudgetAction.NONE,
                ),
        )

    private fun localized(
        zh: String,
        en: String,
    ): String = if (english) en else zh

    private fun categoryId(builtinKey: String): String = "screenshot-$builtinKey"
}
