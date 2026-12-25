package com.spendtide.app.ui.stats

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import app.cash.turbine.ReceiveTurbine
import app.cash.turbine.test
import com.spendtide.app.domain.category.CategoryType
import com.spendtide.app.domain.preferences.UserPreferences
import com.spendtide.app.domain.stats.StatsInterval
import com.spendtide.app.testutil.FakeCategoryRepository
import com.spendtide.app.testutil.FakeRecordRepository
import com.spendtide.app.testutil.FakeUserPreferencesRepository
import com.spendtide.app.testutil.MainDispatcherRule
import com.spendtide.app.testutil.ledgerCategory
import com.spendtide.app.testutil.ledgerRecord
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneOffset

private typealias StatsTurbine = ReceiveTurbine<StatsUiState>

class StatsViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val clock = Clock.fixed(Instant.parse("2026-12-24T04:00:00Z"), ZoneOffset.UTC)
    private val food = ledgerCategory("food", CategoryType.EXPENSE, "CanYin", "food", 0)
    private val salary = ledgerCategory("salary", CategoryType.INCOME, "XinZi", "salary", 1)
    private val records =
        listOf(
            ledgerRecord("food-1", food.id, CategoryType.EXPENSE, 1_000, "2026-12-01T10:00:00Z"),
            ledgerRecord("food-2", food.id, CategoryType.EXPENSE, 2_000, "2026-12-02T10:00:00Z"),
            ledgerRecord("income", salary.id, CategoryType.INCOME, 50_000, "2026-12-03T10:00:00Z"),
            ledgerRecord("november", food.id, CategoryType.EXPENSE, 9_000, "2026-11-20T10:00:00Z"),
            ledgerRecord("last-year", food.id, CategoryType.EXPENSE, 7_000, "2025-12-20T10:00:00Z"),
        )

    @Test
    fun exposesMonthlySelectionAndSwitchesTypeAndInterval() =
        runTest {
            val viewModel = createViewModel()

            viewModel.uiState.test {
                val state = awaitState { !it.isLoading }
                assertEquals(StatsInterval.MONTH, state.interval)
                assertEquals(YearMonth.of(2026, 12), state.anchorMonth)
                assertEquals(YearMonth.of(2026, 12), state.currentMonth)
                assertEquals(CategoryType.EXPENSE, state.selectedType)
                assertEquals(3_000L, state.totalMinor)
                assertEquals(2, state.recordCount)
                assertEquals(listOf(food.id), state.categorySlices.map { it.categoryId })
                assertEquals(mapOf(food.id to food, salary.id to salary), state.categories)
                assertEquals(31, state.trend.size)

                viewModel.selectType(CategoryType.INCOME)
                val income = awaitState { it.selectedType == CategoryType.INCOME }
                assertEquals(50_000L, income.totalMinor)
                assertEquals(1, income.recordCount)

                viewModel.selectInterval(StatsInterval.YEAR)
                val year = awaitState { it.interval == StatsInterval.YEAR }
                assertEquals(12, year.trend.size)
                assertEquals(50_000L, year.totalMinor)
                cancelAndIgnoreRemainingEvents()
            }
            viewModel.viewModelScope.cancel()
        }

    @Test
    fun periodActionsNavigateAndPersistTheSelection() =
        runTest {
            val savedState = SavedStateHandle()
            val viewModel = createViewModel(savedState = savedState)

            viewModel.uiState.test {
                awaitState { !it.isLoading }
                viewModel.previousPeriod()
                val november = awaitState { it.anchorMonth == YearMonth.of(2026, 11) }
                assertEquals(9_000L, november.totalMinor)
                assertEquals("2026-11", savedState[StatsViewModel.SELECTED_MONTH_KEY])

                viewModel.nextPeriod()
                awaitState { it.anchorMonth == YearMonth.of(2026, 12) }

                viewModel.selectInterval(StatsInterval.YEAR)
                awaitState { it.interval == StatsInterval.YEAR }
                viewModel.previousPeriod()
                awaitState { it.anchorMonth == YearMonth.of(2025, 12) }
                assertEquals("YEAR", savedState[StatsViewModel.SELECTED_INTERVAL_KEY])

                viewModel.goToCurrentPeriod()
                awaitState { it.anchorMonth == YearMonth.of(2026, 12) && it.interval == StatsInterval.YEAR }
                cancelAndIgnoreRemainingEvents()
            }
            viewModel.viewModelScope.cancel()
        }

    @Test
    fun hiddenMoneyTemporarilyRevealsAndResets() =
        runTest {
            val preferences = FakeUserPreferencesRepository(UserPreferences(hideMoney = true))
            val viewModel = createViewModel(preferences = preferences)

            viewModel.uiState.test {
                val state = awaitState { !it.isLoading }
                assertTrue(state.hideMoney)
                assertFalse(state.revealMoney)

                viewModel.toggleRevealMoney()
                assertTrue(awaitState { it.revealMoney }.revealMoney)

                viewModel.toggleRevealMoney()
                assertFalse(awaitState { !it.revealMoney }.revealMoney)

                viewModel.toggleRevealMoney()
                awaitState { it.revealMoney }
                preferences.state.value = preferences.state.value.copy(hideMoney = false)
                assertFalse(awaitState { !it.hideMoney }.revealMoney)
                cancelAndIgnoreRemainingEvents()
            }
            viewModel.viewModelScope.cancel()
        }

    @Test
    fun restoresSavedSelection() =
        runTest {
            val savedState =
                SavedStateHandle(
                    mapOf(
                        StatsViewModel.SELECTED_INTERVAL_KEY to "YEAR",
                        StatsViewModel.SELECTED_MONTH_KEY to "2025-11",
                        StatsViewModel.SELECTED_TYPE_KEY to "INCOME",
                    ),
                )
            val viewModel = createViewModel(savedState = savedState)

            viewModel.uiState.test {
                val state = awaitState { !it.isLoading }
                assertEquals(StatsInterval.YEAR, state.interval)
                assertEquals(YearMonth.of(2025, 11), state.anchorMonth)
                assertEquals(CategoryType.INCOME, state.selectedType)
                cancelAndIgnoreRemainingEvents()
            }
            viewModel.viewModelScope.cancel()
        }

    private fun createViewModel(
        savedState: SavedStateHandle = SavedStateHandle(),
        preferences: FakeUserPreferencesRepository = FakeUserPreferencesRepository(),
    ): StatsViewModel =
        StatsViewModel(
            recordRepository = FakeRecordRepository(records),
            categoryRepository = FakeCategoryRepository(listOf(food, salary)),
            userPreferencesRepository = preferences,
            clock = clock,
            zone = ZoneOffset.UTC,
            savedStateHandle = savedState,
        )

    private suspend fun StatsTurbine.awaitState(predicate: (StatsUiState) -> Boolean): StatsUiState {
        while (true) {
            val state = awaitItem()
            if (predicate(state)) return state
        }
    }
}
