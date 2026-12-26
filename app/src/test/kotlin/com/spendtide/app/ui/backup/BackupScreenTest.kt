package com.spendtide.app.ui.backup

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.spendtide.app.core.Money
import com.spendtide.app.domain.backup.BackupFormat
import com.spendtide.app.domain.backup.BudgetAction
import com.spendtide.app.domain.backup.BudgetApplyResult
import com.spendtide.app.domain.backup.BudgetApplyStatus
import com.spendtide.app.domain.backup.CategoryConflict
import com.spendtide.app.domain.backup.CategoryConflictKind
import com.spendtide.app.domain.backup.CategoryDifference
import com.spendtide.app.domain.backup.CategoryField
import com.spendtide.app.domain.backup.CategoryPreview
import com.spendtide.app.domain.backup.ImportFailure
import com.spendtide.app.domain.backup.ImportFailureCode
import com.spendtide.app.domain.backup.ImportResult
import com.spendtide.app.domain.backup.ImportWarning
import com.spendtide.app.domain.backup.MergedCategory
import com.spendtide.app.domain.backup.MineInfo
import com.spendtide.app.domain.backup.PlannedCategory
import com.spendtide.app.domain.backup.RecordPreview
import com.spendtide.app.domain.backup.RowIssue
import com.spendtide.app.domain.backup.WarningKind
import com.spendtide.app.domain.category.CategoryType
import com.spendtide.app.testutil.ledgerCategory
import com.spendtide.app.testutil.ledgerRecord
import com.spendtide.app.testutil.testBudgetPreview
import com.spendtide.app.testutil.testImportPreview
import com.spendtide.app.ui.theme.SpendTideTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "zh-rCN-w360dp-h800dp")
class BackupScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val food = ledgerCategory("food", CategoryType.EXPENSE, "CanYin", "food", 0)
    private val preview =
        testImportPreview(
            format = BackupFormat.SPENDTIDE_V1,
            budget =
                testBudgetPreview(
                    local = 10_000,
                    backup = 20_000,
                    defaultAction = BudgetAction.KEEP_LOCAL,
                    availableActions = listOf(BudgetAction.KEEP_LOCAL, BudgetAction.USE_BACKUP),
                    effective = 10_000,
                ),
            categories =
                CategoryPreview(
                    sourceCount = 4,
                    newCategories =
                        listOf(
                            PlannedCategory(
                                sourceIndex = 0,
                                id = "new-coffee",
                                builtinKey = null,
                                name = "Coffee",
                                legacyUniqueName = null,
                                iconKey = "food",
                                type = CategoryType.EXPENSE,
                                sortOrder = 30,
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
                                            existingValue = "Dining",
                                            importedValue = "Coffee",
                                        ),
                                    ),
                            ),
                        ),
                    conflicts =
                        listOf(
                            CategoryConflict(
                                sourceIndex = 2,
                                sourceId = "conflict",
                                reason = "分类名称与现有或内置分类重复",
                                kind = CategoryConflictKind.NAME_DUPLICATE,
                            ),
                        ),
                    illegalRows = listOf(RowIssue(rowIndex = 3, reason = "非法分类行")),
                ),
            records =
                RecordPreview(
                    sourceCount = 5,
                    importable =
                        listOf(
                            ledgerRecord("record-1", food.id, CategoryType.EXPENSE, 100, "2026-12-01T00:00:00Z"),
                        ),
                    fileDuplicateCount = 2,
                    alreadyExistsCount = 3,
                    referenceConflictCount = 4,
                    illegalCount = 5,
                    illegalIssues = listOf(RowIssue(rowIndex = 4, reason = "非法记录行")),
                    conflictIssues = listOf(RowIssue(rowIndex = 5, reason = "记录引用冲突")),
                ),
            warnings =
                listOf(
                    ImportWarning(WarningKind.NOTE_TRUNCATED, 1, "备注已截断"),
                ),
        )
    private val idle =
        BackupUiState(
            suggestedExportFileName = "spendtide-backup-test.json",
        )

    @Test
    fun idleScreenDispatchesMineAndSpendTideFilePickers() {
        var mine = false
        var spendTide = false
        setContent(
            actions =
                BackupActions(
                    onPickMineFile = { mine = true },
                    onPickSpendTideFile = { spendTide = true },
                ),
        )

        composeRule.onNodeWithTag("backup-mine-import").performClick()
        composeRule.onNodeWithTag("backup-v1-import").performClick()

        assertTrue(mine)
        assertTrue(spendTide)
    }

    @Test
    fun exportRequiresPlaintextConfirmation() {
        var exported = false
        setContent(actions = BackupActions(onExportRequest = { exported = true }))

        composeRule.onNodeWithTag("backup-v1-export").performClick()
        composeRule.onNodeWithText("确认导出明文备份？").assertIsDisplayed()
        composeRule.onNodeWithTag("backup-export-confirm").performClick()

        assertTrue(exported)
    }

    @Test
    fun previewShowsSeparateCountsBudgetFinalValueAndConfirmDispatch() {
        var confirmed = false
        var selectedAction: BudgetAction? = null
        setContent(
            state = idle.copy(importState = BackupImportState.Previewing(preview, BudgetAction.KEEP_LOCAL)),
            actions =
                BackupActions(
                    onConfirmImport = { confirmed = true },
                    onBudgetActionSelected = { selectedAction = it },
                ),
        )

        composeRule.onNodeWithText("导入预览").assertIsDisplayed()
        listOf(
            "可导入记录",
            "文件内重复",
            "库内已存在",
            "引用冲突",
            "非法记录行",
            "新建分类",
            "合并分类",
            "冲突分类",
            "非法分类行",
        ).forEach { label ->
            composeRule.onAllNodesWithText(label, substring = true).onFirst().assertExists()
        }
        composeRule
            .onAllNodesWithText("Coffee", substring = true)
            .onFirst()
            .performScrollTo()
            .assertExists()
        composeRule.onNodeWithText("餐饮", substring = true).performScrollTo().assertExists()
        composeRule.onNodeWithText("名称：Dining → Coffee", substring = true).performScrollTo().assertExists()
        composeRule
            .onNodeWithText("分类名称与现有或内置分类重复", substring = true)
            .performScrollTo()
            .assertExists()
        composeRule.onNodeWithText("当前预算").performScrollTo().assertExists()
        composeRule.onNodeWithText("备份预算").performScrollTo().assertExists()
        composeRule
            .onNodeWithTag("backup-local-budget", useUnmergedTree = true)
            .performScrollTo()
            .assertTextEquals("¥100.00")
        composeRule
            .onNodeWithTag("backup-backup-budget", useUnmergedTree = true)
            .performScrollTo()
            .assertTextEquals("¥200.00")
        composeRule
            .onNodeWithText("第 2 行备注已截断为 200 个字符", substring = true)
            .performScrollTo()
            .assertExists()
        composeRule
            .onNodeWithTag("backup-final-budget", useUnmergedTree = true)
            .performScrollTo()
            .assertTextEquals("¥100.00")

        composeRule.onNodeWithTag("backup-budget-use_backup").performScrollTo().performClick()
        assertEquals(BudgetAction.USE_BACKUP, selectedAction)
        composeRule.onNodeWithTag("backup-confirm").performScrollTo().performClick()
        assertTrue(confirmed)
    }

    @Test
    fun minePreviewShowsVersionAccountsBudgetNoteAndWarnings() {
        val minePreview =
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
                        declaredRecordCount = 1,
                        accountIds = setOf(1L, 2L),
                    ),
                warnings =
                    listOf(
                        ImportWarning(WarningKind.MULTIPLE_ACCOUNT_IDS, null, "检测到多个账户 ID"),
                    ),
            )
        setContent(
            state = idle.copy(importState = BackupImportState.Previewing(minePreview, BudgetAction.NONE)),
        )

        composeRule.onNodeWithText("Mine 旧备份").assertIsDisplayed()
        composeRule.onNodeWithText("Mine 0.6.2（版本码 62）").assertIsDisplayed()
        composeRule.onNodeWithText("设备：fixture").assertIsDisplayed()
        composeRule.onNodeWithText("声明记录数：1；文件实际记录数：0").assertIsDisplayed()
        composeRule.onNodeWithText("账户 ID：1, 2").assertIsDisplayed()
        composeRule.onNodeWithText("Mine 旧备份不含预算；导入不会修改当前预算。").performScrollTo().assertExists()
        composeRule.onNodeWithText("检测到多个账户 ID", substring = true).performScrollTo().assertExists()
    }

    @Test
    fun hiddenMoneyMasksFinalBudgetAndRevealButtonDispatches() {
        var toggled = false
        setContent(
            state =
                idle.copy(
                    importState = BackupImportState.Previewing(preview, BudgetAction.KEEP_LOCAL),
                    hideMoney = true,
                ),
            actions = BackupActions(onToggleReveal = { toggled = true }),
        )

        composeRule
            .onNodeWithTag("backup-final-budget", useUnmergedTree = true)
            .performScrollTo()
            .assertTextEquals(Money.MASK)
        composeRule
            .onNodeWithTag("backup-local-budget", useUnmergedTree = true)
            .performScrollTo()
            .assertTextEquals(Money.MASK)
        composeRule
            .onNodeWithTag("backup-backup-budget", useUnmergedTree = true)
            .performScrollTo()
            .assertTextEquals(Money.MASK)
        composeRule.onNodeWithTag("backup-reveal").performClick()
        assertTrue(toggled)
    }

    @Test
    fun budgetFailureIsReportedAndRetryAndFinishDispatch() {
        var retried = false
        var finished = false
        val state =
            idle.copy(
                importState =
                    BackupImportState.Previewing(
                        preview = preview,
                        selectedBudgetAction = BudgetAction.USE_BACKUP,
                        result =
                            ImportResult(
                                categoriesInserted = 1,
                                recordsInserted = 1,
                                budget = BudgetApplyResult(BudgetApplyStatus.FAILED, "budget failed"),
                            ),
                    ),
            )
        setContent(
            state = state,
            actions =
                BackupActions(
                    onRetryBudget = { retried = true },
                    onFinishImport = { finished = true },
                ),
        )

        composeRule.onNodeWithText("导入完成").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("记录已导入，但预算写入失败。").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("backup-budget-retry").performScrollTo().performClick()
        composeRule.onNodeWithTag("backup-finish").performScrollTo().performClick()

        assertTrue(retried)
        assertTrue(finished)
    }

    @Test
    fun rejectedFileExplainsReasonAndAllowsChoosingAnother() {
        var reset = false
        setContent(
            state =
                idle.copy(
                    importState =
                        BackupImportState.Rejected(
                            format = BackupFormat.SPENDTIDE_V1,
                            failure = ImportFailure(ImportFailureCode.INVALID_JSON, "invalid json"),
                        ),
                ),
            actions = BackupActions(onCancelImport = { reset = true }),
        )

        composeRule.onNodeWithText("文件不是有效的 JSON。").assertIsDisplayed()
        composeRule.onNodeWithTag("backup-choose-other").performClick()
        assertTrue(reset)
    }

    @Test
    fun futureBackupVersionTellsTheUserToUpgrade() {
        setContent(
            state =
                idle.copy(
                    importState =
                        BackupImportState.Rejected(
                            format = BackupFormat.SPENDTIDE_V1,
                            failure =
                                ImportFailure(
                                    ImportFailureCode.UNSUPPORTED_FORMAT_VERSION,
                                    "backup format version is too new",
                                ),
                        ),
                ),
        )

        composeRule
            .onNodeWithText("备份由更新版本的 SpendTide 导出，请升级应用。")
            .assertIsDisplayed()
    }

    @Test
    fun invalidTopLevelFieldIsNotReportedAsAnUnknownField() {
        setContent(
            state =
                idle.copy(
                    importState =
                        BackupImportState.Rejected(
                            format = BackupFormat.SPENDTIDE_V1,
                            failure =
                                ImportFailure(
                                    ImportFailureCode.INVALID_TOP_LEVEL_FIELD,
                                    "appVersion must be a string",
                                ),
                        ),
                ),
        )

        composeRule
            .onNodeWithText("备份的顶层字段缺失、类型错误或超出范围。")
            .assertIsDisplayed()
        composeRule.onNodeWithText("未知的顶层字段", substring = true).assertDoesNotExist()
    }

    @Test
    fun backIsDisabledWhileConfirmingAnImport() {
        setContent(
            state =
                idle.copy(
                    importState =
                        BackupImportState.Previewing(
                            preview = preview,
                            selectedBudgetAction = BudgetAction.KEEP_LOCAL,
                            isConfirming = true,
                        ),
                ),
        )

        composeRule.onNodeWithTag("backup-back").assertIsNotEnabled()
    }

    @Test
    fun exportSuccessIsShown() {
        setContent(
            state =
                idle.copy(
                    exportState =
                        BackupExportState.Success(
                            fileName = "spendtide-backup-test.json",
                            categoryCount = 3,
                            recordCount = 4,
                        ),
                ),
        )

        composeRule.onNodeWithText("导出完成").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("spendtide-backup-test.json").performScrollTo().assertIsDisplayed()
    }

    private fun setContent(
        state: BackupUiState = idle,
        actions: BackupActions = BackupActions(),
    ) {
        composeRule.setContent {
            SpendTideTheme {
                BackupScreen(state = state, actions = actions)
            }
        }
    }
}
