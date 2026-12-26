package com.spendtide.app.domain.preferences

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
}

data class UserPreferences(
    val hideMoney: Boolean = false,
    val monthlyBudgetMinor: Long? = null,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = false,
    val recentSearches: List<String> = emptyList(),
    val lastExpenseCategoryId: String? = null,
    val lastIncomeCategoryId: String? = null,
    val markedRecordIds: Set<String> = emptySet(),
)
