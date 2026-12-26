package com.spendtide.app.ui.bills

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.spendtide.app.core.DateRanges
import com.spendtide.app.domain.bills.BillsCalculationInput
import com.spendtide.app.domain.bills.BillsCalculator
import com.spendtide.app.domain.category.CategoryRepository
import com.spendtide.app.domain.preferences.UserPreferencesRepository
import com.spendtide.app.domain.record.RecordRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.Duration
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import javax.inject.Inject

private const val STOP_TIMEOUT_MS = 5_000L
private const val MIN_TODAY_DELAY_MS = 1_000L

@HiltViewModel
internal class BillsViewModel
    @Inject
    constructor(
        private val recordRepository: RecordRepository,
        private val categoryRepository: CategoryRepository,
        private val userPreferencesRepository: UserPreferencesRepository,
        private val clock: Clock,
        private val zone: ZoneId,
        savedStateHandle: SavedStateHandle,
    ) : ViewModel() {
        private val initialToday: LocalDate = DateRanges.today(clock, zone)
        private val savedStateHandle: SavedStateHandle = savedStateHandle
        private val selectedMonth: MutableStateFlow<YearMonth> =
            MutableStateFlow(
                savedStateHandle
                    .get<String>(SELECTED_MONTH_KEY)
                    ?.let { stored -> runCatching { YearMonth.parse(stored) }.getOrNull() }
                    ?: YearMonth.from(initialToday),
            )
        private val revealMoney = MutableStateFlow(false)
        private val recordRowActions =
            RecordRowActionsController(
                recordRepository = recordRepository,
                userPreferencesRepository = userPreferencesRepository,
                scope = viewModelScope,
            )

        val events: Flow<RecordActionEvent> = recordRowActions.events

        private val monthWithRecords =
            selectedMonth.flatMapLatest { month ->
                val range = DateRanges.month(month, zone)
                recordRepository
                    .observeBetween(range.startInclusive, range.endExclusive)
                    .map { records -> month to records }
            }

        private val todayDates: Flow<LocalDate> =
            flow {
                while (true) {
                    val now = clock.instant()
                    val date = DateRanges.dateOf(now, zone)
                    emit(date)
                    val nextMidnight = date.plusDays(1).atStartOfDay(zone).toInstant()
                    val waitMillis =
                        Duration.between(now, nextMidnight).toMillis().coerceAtLeast(MIN_TODAY_DELAY_MS)
                    delay(waitMillis)
                }
            }.distinctUntilChanged()

        private val todayRecords =
            todayDates.flatMapLatest { date ->
                val range = DateRanges.day(date, zone)
                recordRepository
                    .observeBetween(range.startInclusive, range.endExclusive)
                    .map { records -> date to records }
            }

        val uiState: StateFlow<BillsUiState> =
            combine(
                monthWithRecords,
                todayRecords,
                categoryRepository.observeAll(),
                userPreferencesRepository.preferences,
                revealMoney,
            ) { monthAndRecords, todayAndRecords, categories, preferences, reveal ->
                val (month, monthlyRecords) = monthAndRecords
                val (today, todayItems) = todayAndRecords
                val summary =
                    BillsCalculator.calculate(
                        BillsCalculationInput(
                            monthRecords = monthlyRecords,
                            todayRecords = todayItems,
                            selectedMonth = month,
                            today = today,
                            monthlyBudgetMinor = preferences.monthlyBudgetMinor,
                            zone = zone,
                        ),
                    )
                BillsUiState(
                    selectedMonth = month,
                    today = today,
                    monthIncomeMinor = summary.monthIncomeMinor,
                    monthExpenseMinor = summary.monthExpenseMinor,
                    todayIncomeMinor = summary.todayIncomeMinor,
                    todayExpenseMinor = summary.todayExpenseMinor,
                    budgetRemainingMinor = summary.budgetRemainingMinor,
                    categories = categories.associateBy { it.id },
                    dayGroups = summary.dayGroups,
                    markedRecordIds = preferences.markedRecordIds,
                    hideMoney = preferences.hideMoney,
                    revealMoney = reveal,
                    isLoading = false,
                    zone = zone,
                )
            }.stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue =
                    BillsUiState(
                        selectedMonth = selectedMonth.value,
                        today = initialToday,
                        isLoading = true,
                        zone = zone,
                    ),
            )

        init {
            viewModelScope.launch {
                userPreferencesRepository.preferences
                    .map { it.hideMoney }
                    .distinctUntilChanged()
                    .collect { hideMoney ->
                        if (hideMoney) updateRevealMoney(false)
                    }
            }
        }

        fun previousMonth() {
            selectMonth(selectedMonth.value.minusMonths(1))
        }

        fun nextMonth() {
            selectMonth(selectedMonth.value.plusMonths(1))
        }

        fun goToCurrentMonth() {
            selectMonth(YearMonth.from(DateRanges.today(clock, zone)))
        }

        fun toggleRevealMoney() {
            updateRevealMoney(!revealMoney.value)
        }

        fun deleteRecord(recordId: String) {
            recordRowActions.delete(recordId)
        }

        fun undoDelete(snapshot: DeletedRecordSnapshot) {
            recordRowActions.undo(snapshot)
        }

        fun toggleMarked(recordId: String) {
            recordRowActions.toggleMarked(recordId)
        }

        private fun selectMonth(month: YearMonth) {
            selectedMonth.value = month
            savedStateHandle[SELECTED_MONTH_KEY] = month.toString()
        }

        private fun updateRevealMoney(value: Boolean) {
            revealMoney.value = value
        }

        internal companion object {
            const val SELECTED_MONTH_KEY = "bills.selectedMonth"
        }
    }
