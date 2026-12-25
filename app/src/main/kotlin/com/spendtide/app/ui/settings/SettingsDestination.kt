@file:Suppress("FunctionNaming")

package com.spendtide.app.ui.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
internal fun SettingsDestination(
    onOpenCategories: () -> Unit = {},
    onOpenBackup: () -> Unit = {},
    onOpenAbout: () -> Unit = {},
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    SettingsScreen(
        state = state,
        actions =
            SettingsActions(
                onBudgetChanged = viewModel::setMonthlyBudget,
                onHideMoneyChanged = viewModel::setHideMoney,
                onToggleReveal = viewModel::toggleRevealMoney,
                onThemeModeChanged = viewModel::setThemeMode,
                onDynamicColorChanged = viewModel::setDynamicColor,
                onOpenCategories = onOpenCategories,
                onOpenBackup = onOpenBackup,
                onOpenAbout = onOpenAbout,
            ),
    )
}
