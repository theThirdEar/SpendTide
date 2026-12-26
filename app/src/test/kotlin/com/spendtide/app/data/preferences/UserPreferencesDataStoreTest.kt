package com.spendtide.app.data.preferences

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.spendtide.app.domain.category.CategoryType
import com.spendtide.app.domain.preferences.ThemeMode
import com.spendtide.app.domain.preferences.UserPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class UserPreferencesDataStoreTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private lateinit var scope: CoroutineScope
    private lateinit var repository: UserPreferencesDataStore

    @Before
    fun setUp() {
        scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        val dataStore =
            PreferenceDataStoreFactory.create(scope = scope) {
                File(temporaryFolder.root, "spendtide.preferences_pb")
            }
        repository = UserPreferencesDataStore(dataStore)
    }

    @After
    fun tearDown() {
        scope.cancel()
    }

    @Test
    fun freshStoreUsesPlannedDefaults() {
        runBlocking {
            assertEquals(UserPreferences(), repository.current())
        }
    }

    @Test
    fun monthlyBudgetValidatesPersistsAndClears() {
        runBlocking {
            repository.setMonthlyBudget(12345L)
            assertEquals(12345L, repository.current().monthlyBudgetMinor)
            assertEquals(12345L, repository.getMonthlyBudget())

            repository.setMonthlyBudget(null)
            assertNull(repository.current().monthlyBudgetMinor)

            assertThrows(IllegalArgumentException::class.java) {
                runBlocking { repository.setMonthlyBudget(0L) }
            }
            assertThrows(IllegalArgumentException::class.java) {
                runBlocking { repository.setMonthlyBudget(10_000_000_000L) }
            }
        }
    }

    @Test
    fun displayAndThemePreferencesPersist() {
        runBlocking {
            repository.setHideMoney(true)
            repository.setThemeMode(ThemeMode.DARK)
            repository.setDynamicColor(true)

            val preferences = repository.current()
            assertEquals(true, preferences.hideMoney)
            assertEquals(ThemeMode.DARK, preferences.themeMode)
            assertEquals(true, preferences.dynamicColor)
        }
    }

    @Test
    fun recentSearchesAreCappedAtTen() {
        runBlocking {
            val searches = (1..12).map { "query-$it" }

            repository.setRecentSearches(searches)

            assertEquals(searches.take(10), repository.current().recentSearches)
        }
    }

    @Test
    fun lastCategoryIsSeparateForExpenseAndIncome() {
        runBlocking {
            repository.setLastCategory(CategoryType.EXPENSE, "expense-id")
            repository.setLastCategory(CategoryType.INCOME, "income-id")

            val populated = repository.current()
            assertEquals("expense-id", populated.lastExpenseCategoryId)
            assertEquals("income-id", populated.lastIncomeCategoryId)

            repository.setLastCategory(CategoryType.EXPENSE, null)
            assertNull(repository.current().lastExpenseCategoryId)
            assertEquals("income-id", repository.current().lastIncomeCategoryId)
        }
    }

    @Test
    fun markedRecordIdsAreEmptyByDefaultAndPersistAsASet() {
        runBlocking {
            assertTrue(repository.current().markedRecordIds.isEmpty())

            repository.setMarkedRecordIds(setOf("a", "b"))

            assertEquals(setOf("a", "b"), repository.current().markedRecordIds)
        }
    }

    @Test
    fun markedRecordIdsCanBeAddedRemovedAndCleared() {
        runBlocking {
            repository.setMarkedRecordIds(setOf("a", "b"))

            repository.setMarkedRecordIds(repository.current().markedRecordIds + "c")
            assertEquals(setOf("a", "b", "c"), repository.current().markedRecordIds)

            repository.setMarkedRecordIds(repository.current().markedRecordIds - "a")
            assertEquals(setOf("b", "c"), repository.current().markedRecordIds)

            repository.setMarkedRecordIds(emptySet())
            assertTrue(repository.current().markedRecordIds.isEmpty())
        }
    }
}
