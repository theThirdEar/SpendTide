package com.spendtide.app.ui.backup

import com.spendtide.app.data.backup.ExportFailureStage
import com.spendtide.app.domain.backup.BackupFormat
import com.spendtide.app.domain.backup.BudgetAction
import com.spendtide.app.domain.backup.ImportFailure
import com.spendtide.app.domain.backup.ImportPreview
import com.spendtide.app.domain.backup.ImportResult

internal enum class BackupError {
    PREVIEW_FAILED,
    CONFIRM_FAILED,
    BUDGET_RETRY_FAILED,
    EXPORT_FAILED,
}

internal sealed interface BackupImportState {
    data object Idle : BackupImportState

    data object Loading : BackupImportState

    data class Previewing(
        val preview: ImportPreview,
        val selectedBudgetAction: BudgetAction,
        val isConfirming: Boolean = false,
        val isRetryingBudget: Boolean = false,
        val result: ImportResult? = null,
        val error: BackupError? = null,
    ) : BackupImportState

    data class Rejected(
        val format: BackupFormat,
        val failure: ImportFailure,
    ) : BackupImportState

    data class Failed(
        val error: BackupError,
    ) : BackupImportState
}

internal sealed interface BackupExportState {
    data object Idle : BackupExportState

    data object Exporting : BackupExportState

    data class Success(
        val fileName: String,
        val categoryCount: Int,
        val recordCount: Int,
    ) : BackupExportState

    data class Failure(
        val stage: ExportFailureStage,
        val error: BackupError? = null,
    ) : BackupExportState
}

internal data class BackupUiState(
    val importState: BackupImportState = BackupImportState.Idle,
    val exportState: BackupExportState = BackupExportState.Idle,
    val hideMoney: Boolean = false,
    val revealMoney: Boolean = false,
    val suggestedExportFileName: String = "",
)

internal data class BackupActions(
    val onBack: () -> Unit = {},
    val onPickMineFile: () -> Unit = {},
    val onPickSpendTideFile: () -> Unit = {},
    val onExportRequest: () -> Unit = {},
    val onCancelImport: () -> Unit = {},
    val onBudgetActionSelected: (BudgetAction) -> Unit = {},
    val onConfirmImport: () -> Unit = {},
    val onRetryBudget: () -> Unit = {},
    val onFinishImport: () -> Unit = {},
    val onToggleReveal: () -> Unit = {},
)
