package com.spendtide.app.ui.settings

internal data class SettingsUiState(
    val monthlyBudgetMinor: Long? = null,
    val hideMoney: Boolean = false,
    val revealMoney: Boolean = false,
    val isLoading: Boolean = true,
)

internal data class SettingsActions(
    val onBudgetChanged: (Long?) -> Unit = {},
    val onHideMoneyChanged: (Boolean) -> Unit = {},
    val onToggleReveal: () -> Unit = {},
)
