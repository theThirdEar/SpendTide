package com.spendtide.app.domain.preferences

import com.spendtide.app.domain.category.CategoryType
import kotlinx.coroutines.flow.Flow

interface BudgetPreferences {
    suspend fun getMonthlyBudget(): Long?

    suspend fun setMonthlyBudget(value: Long?)
}

interface UserPreferencesRepository : BudgetPreferences {
    val preferences: Flow<UserPreferences>

    suspend fun current(): UserPreferences

    suspend fun setHideMoney(value: Boolean)

    suspend fun setThemeMode(mode: ThemeMode)

    suspend fun setDynamicColor(value: Boolean)

    suspend fun setRecentSearches(searches: List<String>)

    suspend fun setLastCategory(
        type: CategoryType,
        categoryId: String?,
    )

    suspend fun setMarkedRecordIds(ids: Set<String>)
}
