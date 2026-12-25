package com.spendtide.app.ui.settings

import com.spendtide.app.domain.preferences.ThemeMode

internal data class SettingsUiState(
    val monthlyBudgetMinor: Long? = null,
    val hideMoney: Boolean = false,
    val revealMoney: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = false,
    val isLoading: Boolean = true,
)

internal data class SettingsActions(
    val onBudgetChanged: (Long?) -> Unit = {},
    val onHideMoneyChanged: (Boolean) -> Unit = {},
    val onToggleReveal: () -> Unit = {},
    val onThemeModeChanged: (ThemeMode) -> Unit = {},
    val onDynamicColorChanged: (Boolean) -> Unit = {},
    val onOpenCategories: () -> Unit = {},
    val onOpenBackup: () -> Unit = {},
    val onOpenAbout: () -> Unit = {},
)
