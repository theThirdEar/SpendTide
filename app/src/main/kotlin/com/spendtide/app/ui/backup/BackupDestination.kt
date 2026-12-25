@file:Suppress("FunctionNaming")

package com.spendtide.app.ui.backup

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
internal fun BackupDestination(
    onBack: () -> Unit,
    viewModel: BackupViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val minePicker =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) viewModel.previewMine(uri.toString())
        }
    val spendTidePicker =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) viewModel.previewSpendTide(uri.toString())
        }
    val exportCreator =
        rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
            if (uri != null) viewModel.export(uri.toString())
        }
    BackupScreen(
        state = state,
        actions =
            BackupActions(
                onBack = onBack,
                onPickMineFile = { minePicker.launch(arrayOf("*/*")) },
                onPickSpendTideFile = { spendTidePicker.launch(arrayOf("*/*")) },
                onExportRequest = { exportCreator.launch(state.suggestedExportFileName) },
                onCancelImport = viewModel::cancelImport,
                onBudgetActionSelected = viewModel::selectBudgetAction,
                onConfirmImport = viewModel::confirmImport,
                onRetryBudget = viewModel::retryBudget,
                onFinishImport = viewModel::finishImport,
                onToggleReveal = viewModel::toggleRevealMoney,
            ),
    )
}
