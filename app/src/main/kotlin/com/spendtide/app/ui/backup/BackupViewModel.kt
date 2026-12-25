package com.spendtide.app.ui.backup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.spendtide.app.data.backup.BackupOperations
import com.spendtide.app.data.backup.ExportResult
import com.spendtide.app.domain.backup.BackupFormat
import com.spendtide.app.domain.backup.BudgetAction
import com.spendtide.app.domain.backup.BudgetApplyStatus
import com.spendtide.app.domain.backup.ImportPreview
import com.spendtide.app.domain.backup.ImportPreviewResult
import com.spendtide.app.domain.backup.ImportResult
import com.spendtide.app.domain.preferences.UserPreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

private const val STOP_TIMEOUT_MS = 5_000L

@HiltViewModel
@Suppress("TooManyFunctions")
internal class BackupViewModel
    @Inject
    constructor(
        private val backupOperations: BackupOperations,
        private val userPreferencesRepository: UserPreferencesRepository,
    ) : ViewModel() {
        private val local = MutableStateFlow(LocalState())
        private val revealMoney = MutableStateFlow(false)
        private val suggestedExportFileName = backupOperations.suggestedExportFileName()

        val uiState: StateFlow<BackupUiState> =
            combine(
                local,
                userPreferencesRepository.preferences,
                revealMoney,
            ) { localState, preferences, reveal ->
                BackupUiState(
                    importState = localState.importState,
                    exportState = localState.exportState,
                    hideMoney = preferences.hideMoney,
                    revealMoney = preferences.hideMoney && reveal,
                    suggestedExportFileName = suggestedExportFileName,
                )
            }.stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue =
                    BackupUiState(
                        suggestedExportFileName = suggestedExportFileName,
                    ),
            )

        init {
            viewModelScope.launch {
                userPreferencesRepository.preferences
                    .map { it.hideMoney }
                    .distinctUntilChanged()
                    .collect { hidden ->
                        if (hidden) revealMoney.value = false
                    }
            }
        }

        fun previewMine(documentId: String) {
            loadPreview(BackupFormat.MINE_LEGACY) { backupOperations.previewMine(documentId) }
        }

        fun previewSpendTide(documentId: String) {
            loadPreview(BackupFormat.SPENDTIDE_V1) { backupOperations.previewSpendTide(documentId) }
        }

        fun cancelImport() {
            local.update { it.copy(importState = BackupImportState.Idle) }
        }

        fun selectBudgetAction(action: BudgetAction) {
            val previewing = local.value.importState as? BackupImportState.Previewing
            val allowed =
                previewing != null &&
                    previewing.result == null &&
                    !previewing.isConfirming &&
                    action in previewing.preview.budget.availableActions
            if (allowed) {
                local.update { current ->
                    val state = current.importState as? BackupImportState.Previewing
                    if (state == null) {
                        current
                    } else {
                        current.copy(
                            importState =
                                state.copy(
                                    selectedBudgetAction = action,
                                    error = null,
                                ),
                        )
                    }
                }
            }
        }

        fun confirmImport() {
            val previewing = local.value.importState as? BackupImportState.Previewing ?: return
            if (!previewing.preview.canConfirm || previewing.isConfirming || previewing.result != null) return
            local.update { current ->
                val state = current.importState as? BackupImportState.Previewing ?: return@update current
                current.copy(importState = state.copy(isConfirming = true, error = null))
            }
            viewModelScope.launch {
                try {
                    val result =
                        backupOperations.confirm(
                            preview = previewing.preview,
                            budgetAction = previewing.selectedBudgetAction,
                        )
                    updatePreviewing { state ->
                        state.copy(isConfirming = false, result = result, error = null)
                    }
                } catch (cancellation: CancellationException) {
                    throw cancellation
                } catch (_: Exception) {
                    updatePreviewing { state ->
                        state.copy(isConfirming = false, error = BackupError.CONFIRM_FAILED)
                    }
                }
            }
        }

        fun retryBudget() {
            val previewing = local.value.importState as? BackupImportState.Previewing
            val result = previewing?.result
            if (previewing == null || result == null) {
                return
            }
            if (previewing.isRetryingBudget || result.budget.status != BudgetApplyStatus.FAILED) {
                return
            }
            updatePreviewing { it.copy(isRetryingBudget = true, error = null) }
            viewModelScope.launch {
                try {
                    val budget =
                        backupOperations.retryBudget(
                            preview = previewing.preview,
                            budgetAction = previewing.selectedBudgetAction,
                        )
                    updatePreviewing { state ->
                        val currentResult = state.result ?: return@updatePreviewing state
                        state.copy(
                            isRetryingBudget = false,
                            result = currentResult.copy(budget = budget),
                            error = null,
                        )
                    }
                } catch (cancellation: CancellationException) {
                    throw cancellation
                } catch (_: Exception) {
                    updatePreviewing { state ->
                        state.copy(isRetryingBudget = false, error = BackupError.BUDGET_RETRY_FAILED)
                    }
                }
            }
        }

        fun finishImport() {
            local.update { it.copy(importState = BackupImportState.Idle) }
        }

        fun export(documentId: String) {
            if (local.value.exportState == BackupExportState.Exporting) return
            local.update { it.copy(exportState = BackupExportState.Exporting) }
            viewModelScope.launch {
                try {
                    updateExport(backupOperations.export(documentId))
                } catch (cancellation: CancellationException) {
                    throw cancellation
                } catch (_: Exception) {
                    local.update {
                        it.copy(
                            exportState =
                                BackupExportState.Failure(
                                    stage = com.spendtide.app.data.backup.ExportFailureStage.TARGET_WRITE,
                                    error = BackupError.EXPORT_FAILED,
                                ),
                        )
                    }
                }
            }
        }

        fun toggleRevealMoney() {
            if (!uiState.value.hideMoney) return
            revealMoney.value = !revealMoney.value
        }

        private fun loadPreview(
            format: BackupFormat,
            block: suspend () -> ImportPreviewResult,
        ) {
            local.update { it.copy(importState = BackupImportState.Loading) }
            viewModelScope.launch {
                try {
                    when (val result = block()) {
                        is ImportPreviewResult.Ready -> {
                            local.update {
                                it.copy(
                                    importState =
                                        BackupImportState.Previewing(
                                            preview = result.preview,
                                            selectedBudgetAction = result.preview.budget.defaultAction,
                                        ),
                                )
                            }
                        }

                        is ImportPreviewResult.Rejected -> {
                            local.update {
                                it.copy(
                                    importState =
                                        BackupImportState.Rejected(
                                            format = format,
                                            failure = result.failure,
                                        ),
                                )
                            }
                        }
                    }
                } catch (cancellation: CancellationException) {
                    throw cancellation
                } catch (_: Exception) {
                    local.update {
                        it.copy(importState = BackupImportState.Failed(BackupError.PREVIEW_FAILED))
                    }
                }
            }
        }

        private fun updatePreviewing(transform: (BackupImportState.Previewing) -> BackupImportState.Previewing) {
            local.update { current ->
                val state = current.importState as? BackupImportState.Previewing ?: return@update current
                current.copy(importState = transform(state))
            }
        }

        private fun updateExport(result: ExportResult) {
            val state =
                when (result) {
                    is ExportResult.Success -> {
                        BackupExportState.Success(
                            fileName = result.fileName,
                            categoryCount = result.categoryCount,
                            recordCount = result.recordCount,
                        )
                    }

                    is ExportResult.Failure -> {
                        BackupExportState.Failure(stage = result.stage)
                    }
                }
            local.update { it.copy(exportState = state) }
        }

        private data class LocalState(
            val importState: BackupImportState = BackupImportState.Idle,
            val exportState: BackupExportState = BackupExportState.Idle,
        )
    }
