package com.spendtide.app.ui.bills

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import app.cash.turbine.ReceiveTurbine
import app.cash.turbine.test
import com.spendtide.app.domain.backup.LedgerCategory
import com.spendtide.app.domain.backup.LedgerRecord
import com.spendtide.app.domain.category.CategoryType
import com.spendtide.app.domain.preferences.UserPreferences
import com.spendtide.app.testutil.FakeCategoryRepository
import com.spendtide.app.testutil.FakeRecordRepository
import com.spendtide.app.testutil.FakeUserPreferencesRepository
import com.spendtide.app.testutil.MainDispatcherRule
import com.spendtide.app.testutil.ledgerCategory
import com.spendtide.app.testutil.ledgerRecord
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZoneOffset

class BillsViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val clock = Clock.fixed(Instant.parse("2026-12-24T04:00:00Z"), ZoneOffset.UTC)
    private val zone = ZoneId.of("Asia/Shanghai")
    private val food = ledgerCategory("food", CategoryType.EXPENSE, "CanYin", "food", 1)
    private val salary = ledgerCategory("salary", CategoryType.INCOME, "XinZi", "salary", 17)

    @Test
    fun buildsMonthlySummaryAndCategoriesFromRepositories() =
        runTest {
            val records =
                listOf(
                    ledgerRecord("income", salary.id, CategoryType.INCOME, 10_000, "2026-11-30T16:30:00Z"),
                    ledgerRecord("expense-one", food.id, CategoryType.EXPENSE, 2_500, "2026-12-01T10:00:00Z"),
                    ledgerRecord("expense-two", food.id, CategoryType.EXPENSE, 500, "2026-12-02T10:00:00Z"),
                    ledgerRecord("today-expense", food.id, CategoryType.EXPENSE, 700, "2026-12-24T01:00:00Z"),
                    ledgerRecord("today-income", salary.id, CategoryType.INCOME, 300, "2026-12-24T02:00:00Z"),
                    ledgerRecord("november", food.id, CategoryType.EXPENSE, 9_999, "2026-11-30T10:00:00Z"),
                )
            val viewModel =
                createViewModel(
                    records = records,
                    preferences = FakeUserPreferencesRepository(UserPreferences(monthlyBudgetMinor = 50_000)),
                )

            viewModel.uiState.test {
                val state = awaitState { !it.isLoading }

                assertEquals(YearMonth.of(2026, 12), state.selectedMonth)
                assertEquals(LocalDate.of(2026, 12, 24), state.today)
                assertEquals(10_300L, state.monthIncomeMinor)
                assertEquals(3_700L, state.monthExpenseMinor)
                assertEquals(46_300L, state.budgetRemainingMinor)
                assertEquals(300L, state.todayIncomeMinor)
                assertEquals(700L, state.todayExpenseMinor)
                assertEquals(
                    listOf(LocalDate.of(2026, 12, 24), LocalDate.of(2026, 12, 2), LocalDate.of(2026, 12, 1)),
                    state.dayGroups.map { it.date },
                )
                assertEquals(mapOf(food.id to food, salary.id to salary), state.categories)
                cancelAndIgnoreRemainingEvents()
            }
            viewModel.viewModelScope.cancel()
        }

    @Test
    fun previousNextAndCurrentMonthActionsRefetchAndPersistTheSelection() =
        runTest {
            val records =
                listOf(
                    ledgerRecord("december", food.id, CategoryType.EXPENSE, 300, "2026-12-10T10:00:00Z"),
                    ledgerRecord("november", food.id, CategoryType.EXPENSE, 100, "2026-11-10T10:00:00Z"),
                )
            val savedState = SavedStateHandle()
            val viewModel = createViewModel(records = records, savedState = savedState)

            viewModel.uiState.test {
                awaitState { !it.isLoading }

                viewModel.previousMonth()
                val november = awaitState { it.selectedMonth == YearMonth.of(2026, 11) }
                assertEquals(100L, november.monthExpenseMinor)
                assertEquals("2026-11", savedState[BillsViewModel.SELECTED_MONTH_KEY])

                viewModel.nextMonth()
                awaitState { it.selectedMonth == YearMonth.of(2026, 12) }
                viewModel.nextMonth()
                val nextJanuary = awaitState { it.selectedMonth == YearMonth.of(2027, 1) }
                assertEquals(0L, nextJanuary.monthExpenseMinor)

                viewModel.goToCurrentMonth()
                awaitState { it.selectedMonth == YearMonth.of(2026, 12) }
                cancelAndIgnoreRemainingEvents()
            }
            viewModel.viewModelScope.cancel()
        }

    @Test
    fun savedMonthIsRestoredOnCreation() =
        runTest {
            val savedState = SavedStateHandle(mapOf(BillsViewModel.SELECTED_MONTH_KEY to "2026-11"))
            val viewModel = createViewModel(records = emptyList(), savedState = savedState)

            viewModel.uiState.test {
                val state = awaitState { !it.isLoading }
                assertEquals(YearMonth.of(2026, 11), state.selectedMonth)
                cancelAndIgnoreRemainingEvents()
            }
            viewModel.viewModelScope.cancel()
        }

    @Test
    fun temporaryRevealTogglesAndIsResetWhenHideMoneyIsTurnedOn() =
        runTest {
            val preferences = FakeUserPreferencesRepository(UserPreferences(hideMoney = true))
            val viewModel = createViewModel(records = emptyList(), preferences = preferences)

            viewModel.uiState.test {
                val hidden = awaitState { !it.isLoading }
                assertTrue(hidden.hideMoney)
                assertFalse(hidden.revealMoney)

                viewModel.toggleRevealMoney()
                assertTrue(awaitState { it.revealMoney }.revealMoney)

                preferences.setHideMoney(false)
                awaitState { !it.hideMoney }
                preferences.setHideMoney(true)
                val hiddenAgain = awaitState { it.hideMoney && !it.revealMoney }
                assertFalse(hiddenAgain.revealMoney)
                cancelAndIgnoreRemainingEvents()
            }
            viewModel.viewModelScope.cancel()
        }

    @Test
    fun revealMoneyIsNotRestoredOrPersistedAcrossRecreation() =
        runTest {
            val preferences = FakeUserPreferencesRepository(UserPreferences(hideMoney = true))
            val savedState = SavedStateHandle()
            val first = createViewModel(records = emptyList(), preferences = preferences, savedState = savedState)

            first.uiState.test {
                awaitState { !it.isLoading }
                first.toggleRevealMoney()
                assertTrue(awaitState { it.revealMoney }.revealMoney)
                assertNull(savedState.get<Boolean>("bills.revealMoney"))
                cancelAndIgnoreRemainingEvents()
            }

            savedState["bills.revealMoney"] = true
            val recreated =
                createViewModel(
                    records = emptyList(),
                    preferences = preferences,
                    savedState = savedState,
                )
            recreated.uiState.test {
                val state = awaitState { !it.isLoading }
                assertTrue(state.hideMoney)
                assertFalse(state.revealMoney)
                cancelAndIgnoreRemainingEvents()
            }
            first.viewModelScope.cancel()
            recreated.viewModelScope.cancel()
        }

    @Test
    @OptIn(ExperimentalCoroutinesApi::class)
    fun todayRefreshesAcrossMidnightAndCurrentMonthUsesTheLiveDate() =
        runTest {
            val mutableClock = MutableClock(Instant.parse("2026-12-31T04:00:00Z"), zone)
            val records =
                listOf(
                    ledgerRecord("dec-31", food.id, CategoryType.EXPENSE, 700, "2026-12-31T01:00:00Z"),
                    ledgerRecord("jan-1", food.id, CategoryType.EXPENSE, 800, "2027-01-01T01:00:00Z"),
                )
            val viewModel = createViewModel(records = records, clock = mutableClock)

            viewModel.uiState.test {
                val initial = awaitState { !it.isLoading }
                assertEquals(LocalDate.of(2026, 12, 31), initial.today)
                assertEquals(700L, initial.todayExpenseMinor)
                assertEquals(YearMonth.of(2026, 12), initial.selectedMonth)

                mutableClock.advanceTo(Instant.parse("2026-12-31T20:00:00Z"))
                mainDispatcherRule.dispatcher.scheduler.advanceTimeBy(Duration.ofHours(13).toMillis())

                val nextDay = awaitState { it.today == LocalDate.of(2027, 1, 1) }
                assertEquals(800L, nextDay.todayExpenseMinor)
                assertEquals(YearMonth.of(2026, 12), nextDay.selectedMonth)

                viewModel.goToCurrentMonth()
                val current = awaitState { it.selectedMonth == YearMonth.of(2027, 1) }
                assertEquals(800L, current.monthExpenseMinor)
                cancelAndIgnoreRemainingEvents()
            }
            viewModel.viewModelScope.cancel()
        }

    private fun createViewModel(
        records: List<LedgerRecord>,
        categories: List<LedgerCategory> = listOf(food, salary),
        preferences: FakeUserPreferencesRepository = FakeUserPreferencesRepository(),
        savedState: SavedStateHandle = SavedStateHandle(),
        clock: Clock = this.clock,
    ): BillsViewModel =
        BillsViewModel(
            recordRepository = FakeRecordRepository(records),
            categoryRepository = FakeCategoryRepository(categories),
            userPreferencesRepository = preferences,
            clock = clock,
            zone = zone,
            savedStateHandle = savedState,
        )

    private suspend fun ReceiveTurbine<BillsUiState>.awaitState(predicate: (BillsUiState) -> Boolean): BillsUiState {
        while (true) {
            val state = awaitItem()
            if (predicate(state)) return state
        }
    }

    private class MutableClock(
        private var current: Instant,
        private val currentZone: ZoneId,
    ) : Clock() {
        override fun getZone(): ZoneId = currentZone

        override fun withZone(zone: ZoneId): Clock = MutableClock(current, zone)

        override fun instant(): Instant = current

        fun advanceTo(value: Instant) {
            current = value
        }
    }
}
