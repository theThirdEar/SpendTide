@file:Suppress("FunctionNaming")

package com.spendtide.app.ui.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
internal fun SettingsDestination(viewModel: SettingsViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    SettingsScreen(
        state = state,
        actions =
            SettingsActions(
                onBudgetChanged = viewModel::setMonthlyBudget,
                onHideMoneyChanged = viewModel::setHideMoney,
                onToggleReveal = viewModel::toggleRevealMoney,
            ),
    )
}
