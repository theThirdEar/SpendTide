package com.spendtide.app.data.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.spendtide.app.domain.category.CategoryType
import com.spendtide.app.domain.preferences.BudgetPreferences
import com.spendtide.app.domain.preferences.ThemeMode
import com.spendtide.app.domain.preferences.UserPreferences
import com.spendtide.app.domain.preferences.UserPreferencesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

private const val MAX_MONTHLY_BUDGET_MINOR = 9_999_999_999L
private const val MAX_RECENT_SEARCHES = 10

private val HIDE_MONEY = booleanPreferencesKey("hide_money")
private val MONTHLY_BUDGET = longPreferencesKey("monthly_budget_minor")
private val THEME_MODE = stringPreferencesKey("theme_mode")
private val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
private val RECENT_SEARCHES = stringPreferencesKey("recent_searches")
private val LAST_EXPENSE_CATEGORY = stringPreferencesKey("last_expense_category_id")
private val LAST_INCOME_CATEGORY = stringPreferencesKey("last_income_category_id")
private val MARKED_RECORD_IDS = stringSetPreferencesKey("marked_record_ids")

private val recentSearchSerializer = ListSerializer(String.serializer())
private val preferencesJson = Json

@Singleton
class UserPreferencesDataStore
    @Inject
    constructor(
        private val dataStore: DataStore<Preferences>,
    ) : UserPreferencesRepository,
        BudgetPreferences {
        override val preferences: Flow<UserPreferences> =
            dataStore.data.map { it.toDomain() }

        override suspend fun current(): UserPreferences = preferences.first()

        override suspend fun getMonthlyBudget(): Long? = current().monthlyBudgetMinor

        override suspend fun setMonthlyBudget(value: Long?) {
            require(value == null || value in 1..MAX_MONTHLY_BUDGET_MINOR) {
                "Monthly budget must be 1-$MAX_MONTHLY_BUDGET_MINOR"
            }
            dataStore.edit { preferences ->
                if (value == null) {
                    preferences.remove(MONTHLY_BUDGET)
                } else {
                    preferences[MONTHLY_BUDGET] = value
                }
            }
        }

        override suspend fun setHideMoney(value: Boolean) {
            dataStore.edit { it[HIDE_MONEY] = value }
        }

        override suspend fun setThemeMode(mode: ThemeMode) {
            dataStore.edit { it[THEME_MODE] = mode.name }
        }

        override suspend fun setDynamicColor(value: Boolean) {
            dataStore.edit { it[DYNAMIC_COLOR] = value }
        }

        override suspend fun setRecentSearches(searches: List<String>) {
            val encoded = preferencesJson.encodeToString(recentSearchSerializer, searches.take(MAX_RECENT_SEARCHES))
            dataStore.edit { it[RECENT_SEARCHES] = encoded }
        }

        override suspend fun setLastCategory(
            type: CategoryType,
            categoryId: String?,
        ) {
            val key = if (type == CategoryType.EXPENSE) LAST_EXPENSE_CATEGORY else LAST_INCOME_CATEGORY
            dataStore.edit { preferences ->
                if (categoryId == null) {
                    preferences.remove(key)
                } else {
                    preferences[key] = categoryId
                }
            }
        }

        override suspend fun setMarkedRecordIds(ids: Set<String>) {
            dataStore.edit { it[MARKED_RECORD_IDS] = ids }
        }
    }

private fun Preferences.toDomain(): UserPreferences =
    UserPreferences(
        hideMoney = this[HIDE_MONEY] ?: false,
        monthlyBudgetMinor = this[MONTHLY_BUDGET]?.takeIf { it in 1..MAX_MONTHLY_BUDGET_MINOR },
        themeMode = this[THEME_MODE]?.toThemeMode() ?: ThemeMode.SYSTEM,
        dynamicColor = this[DYNAMIC_COLOR] ?: false,
        recentSearches = this[RECENT_SEARCHES]?.decodeRecentSearches().orEmpty(),
        lastExpenseCategoryId = this[LAST_EXPENSE_CATEGORY],
        lastIncomeCategoryId = this[LAST_INCOME_CATEGORY],
        markedRecordIds = this[MARKED_RECORD_IDS].orEmpty(),
    )

private fun String.toThemeMode(): ThemeMode = runCatching { ThemeMode.valueOf(this) }.getOrDefault(ThemeMode.SYSTEM)

private fun String.decodeRecentSearches(): List<String> =
    runCatching {
        preferencesJson.decodeFromString(recentSearchSerializer, this)
    }.getOrDefault(emptyList())
