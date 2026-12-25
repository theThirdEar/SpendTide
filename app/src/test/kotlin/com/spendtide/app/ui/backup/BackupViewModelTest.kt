package com.spendtide.app.ui.backup

import androidx.lifecycle.viewModelScope
import app.cash.turbine.ReceiveTurbine
import app.cash.turbine.test
import com.spendtide.app.data.backup.ExportFailureStage
import com.spendtide.app.data.backup.ExportResult
import com.spendtide.app.domain.backup.BackupFormat
import com.spendtide.app.domain.backup.BudgetAction
import com.spendtide.app.domain.backup.BudgetApplyResult
import com.spendtide.app.domain.backup.BudgetApplyStatus
import com.spendtide.app.domain.backup.BudgetPreview
import com.spendtide.app.domain.backup.ImportFailure
import com.spendtide.app.domain.backup.ImportFailureCode
import com.spendtide.app.domain.backup.ImportPreviewResult
import com.spendtide.app.domain.backup.ImportResult
import com.spendtide.app.domain.preferences.UserPreferences
import com.spendtide.app.testutil.FakeBackupOperations
import com.spendtide.app.testutil.FakeUserPreferencesRepository
import com.spendtide.app.testutil.MainDispatcherRule
import com.spendtide.app.testutil.testBudgetPreview
import com.spendtide.app.testutil.testImportPreview
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

private typealias BackupTurbine = ReceiveTurbine<BackupUiState>

class BackupViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun minePreviewUsesDefaultNoBudgetActionAndShowsMineMetadata() =
        runTest {
            val operations = FakeBackupOperations()
            val viewModel = createViewModel(operations)

            viewModel.uiState.test {
                awaitState { it.importState is BackupImportState.Idle }
                viewModel.previewMine("content://mine.json")
                val previewing =
                    awaitState { it.importState is BackupImportState.Previewing }
                        .importState as BackupImportState.Previewing

                assertEquals("content://mine.json", operations.lastDocumentId)
                assertEquals(BackupFormat.MINE_LEGACY, previewing.preview.format)
                assertEquals(BudgetAction.NONE, previewing.selectedBudgetAction)
                assertEquals(setOf(1L), previewing.preview.mine?.accountIds)
                cancelAndIgnoreRemainingEvents()
            }
            viewModel.viewModelScope.cancel()
        }

    @Test
    fun rejectedAndFailedPreviewsExposeStableStates() =
        runTest {
            val operations = FakeBackupOperations()
            val viewModel = createViewModel(operations)

            viewModel.uiState.test {
                awaitState { it.importState is BackupImportState.Idle }
                operations.spendTidePreviewResult =
                    ImportPreviewResult.Rejected(
                        ImportFailure(ImportFailureCode.INVALID_JSON, "bad json"),
                    )
                viewModel.previewSpendTide("content://v1.json")
                val rejected = awaitState { it.importState is BackupImportState.Rejected }.importState
                rejected as BackupImportState.Rejected
                assertEquals(BackupFormat.SPENDTIDE_V1, rejected.format)
                assertEquals(ImportFailureCode.INVALID_JSON, rejected.failure.code)

                viewModel.cancelImport()
                awaitState { it.importState is BackupImportState.Idle }
                operations.previewException = IllegalStateException("read failed")
                viewModel.previewMine("content://broken.json")
                assertEquals(
                    BackupImportState.Failed(BackupError.PREVIEW_FAILED),
                    awaitState { it.importState is BackupImportState.Failed }.importState,
                )
                cancelAndIgnoreRemainingEvents()
            }
            viewModel.viewModelScope.cancel()
        }

    @Test
    fun budgetActionSelectionConfirmAndFailedBudgetRetry() =
        runTest {
            val operations =
                FakeBackupOperations().apply {
                    spendTidePreviewResult =
                        ImportPreviewResult.Ready(
                            testImportPreview(
                                budget = testBudgetPreview(),
                            ),
                        )
                    confirmResult =
                        ImportResult(
                            categoriesInserted = 2,
                            recordsInserted = 3,
                            budget = BudgetApplyResult(BudgetApplyStatus.FAILED, "write failed"),
                        )
                }
            val viewModel = createViewModel(operations)

            viewModel.uiState.test {
                awaitState { it.importState is BackupImportState.Idle }
                viewModel.previewSpendTide("content://v1.json")
                awaitState { it.importState is BackupImportState.Previewing }

                viewModel.selectBudgetAction(BudgetAction.USE_BACKUP)
                val selected = awaitState { it.importState is BackupImportState.Previewing }
                assertEquals(
                    BudgetAction.USE_BACKUP,
                    (selected.importState as BackupImportState.Previewing).selectedBudgetAction,
                )

                viewModel.confirmImport()
                val confirmed =
                    awaitState {
                        val state = it.importState
                        state is BackupImportState.Previewing && state.result != null
                    }
                val result = (confirmed.importState as BackupImportState.Previewing).result
                assertEquals(2, result?.categoriesInserted)
                assertEquals(3, result?.recordsInserted)
                assertEquals(BudgetApplyStatus.FAILED, result?.budget?.status)
                assertEquals(BudgetAction.USE_BACKUP, operations.lastBudgetAction)

                viewModel.retryBudget()
                awaitState {
                    val state = it.importState
                    state is BackupImportState.Previewing &&
                        state.result?.budget?.status == BudgetApplyStatus.APPLIED
                }
                cancelAndIgnoreRemainingEvents()
            }
            viewModel.viewModelScope.cancel()
        }

    @Test
    fun exportSuccessAndFailureAreExposed() =
        runTest {
            val operations = FakeBackupOperations()
            val viewModel = createViewModel(operations)

            viewModel.uiState.test {
                awaitState { it.exportState is BackupExportState.Idle }
                viewModel.export("content://out.json")
                val success = awaitState { it.exportState is BackupExportState.Success }.exportState
                success as BackupExportState.Success
                assertEquals("spendtide-backup-test.json", success.fileName)
                assertEquals(1, success.categoryCount)
                assertEquals(2, success.recordCount)

                operations.exportResult = ExportResult.Failure(ExportFailureStage.TARGET_WRITE, "write failed")
                viewModel.export("content://out-2.json")
                val failure = awaitState { it.exportState is BackupExportState.Failure }.exportState
                failure as BackupExportState.Failure
                assertEquals(ExportFailureStage.TARGET_WRITE, failure.stage)
                assertNull(failure.error)
                cancelAndIgnoreRemainingEvents()
            }
            viewModel.viewModelScope.cancel()
        }

    @Test
    fun exportExceptionAndHiddenMoneyRevealAreHandled() =
        runTest {
            val operations =
                FakeBackupOperations().apply {
                    exportException = IllegalStateException("copy failed")
                }
            val preferences = FakeUserPreferencesRepository(UserPreferences(hideMoney = true))
            val viewModel = createViewModel(operations, preferences)

            viewModel.uiState.test {
                awaitState { it.exportState is BackupExportState.Idle }
                assertTrue(viewModel.uiState.value.hideMoney)
                assertFalse(viewModel.uiState.value.revealMoney)
                viewModel.toggleRevealMoney()
                assertTrue(awaitState { it.revealMoney }.revealMoney)
                viewModel.export("content://out.json")
                val failure = awaitState { it.exportState is BackupExportState.Failure }.exportState
                failure as BackupExportState.Failure
                assertEquals(BackupError.EXPORT_FAILED, failure.error)
                cancelAndIgnoreRemainingEvents()
            }
            viewModel.viewModelScope.cancel()
        }

    private suspend fun BackupTurbine.awaitState(predicate: (BackupUiState) -> Boolean): BackupUiState {
        while (true) {
            val state = awaitItem()
            if (predicate(state)) return state
        }
    }

    private fun createViewModel(
        operations: FakeBackupOperations,
        preferences: FakeUserPreferencesRepository = FakeUserPreferencesRepository(),
    ): BackupViewModel = BackupViewModel(operations, preferences)
}
