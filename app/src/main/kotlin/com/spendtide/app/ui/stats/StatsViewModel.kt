package com.spendtide.app.ui.stats

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.spendtide.app.core.DateRanges
import com.spendtide.app.domain.backup.LedgerRecord
import com.spendtide.app.domain.category.CategoryRepository
import com.spendtide.app.domain.category.CategoryType
import com.spendtide.app.domain.preferences.UserPreferencesRepository
import com.spendtide.app.domain.record.RecordRepository
import com.spendtide.app.domain.stats.StatsCalculationInput
import com.spendtide.app.domain.stats.StatsCalculator
import com.spendtide.app.domain.stats.StatsInterval
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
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
import java.time.Year
import java.time.YearMonth
import java.time.ZoneId
import javax.inject.Inject

private const val STOP_TIMEOUT_MS = 5_000L
private const val MIN_MONTH_TICK_MS = 60_000L

@HiltViewModel
@OptIn(ExperimentalCoroutinesApi::class)
internal class StatsViewModel
    @Inject
    constructor(
        private val recordRepository: RecordRepository,
        private val categoryRepository: CategoryRepository,
        private val userPreferencesRepository: UserPreferencesRepository,
        private val clock: Clock,
        private val zone: ZoneId,
        private val savedStateHandle: SavedStateHandle,
    ) : ViewModel() {
        private val initialToday = DateRanges.today(clock, zone)
        private val currentMonth: YearMonth = YearMonth.from(initialToday)
        private val currentMonthFlow: Flow<YearMonth> =
            flow {
                while (true) {
                    val now = clock.instant()
                    val month = YearMonth.from(now.atZone(zone))
                    emit(month)
                    val nextMonthStart =
                        month
                            .plusMonths(1)
                            .atDay(1)
                            .atStartOfDay(zone)
                            .toInstant()
                    delay(Duration.between(now, nextMonthStart).toMillis().coerceAtLeast(MIN_MONTH_TICK_MS))
                }
            }.distinctUntilChanged()
        private val revealMoney = MutableStateFlow(false)
        private val selection =
            MutableStateFlow(
                StatsSelection(
                    interval =
                        savedStateHandle
                            .get<String>(SELECTED_INTERVAL_KEY)
                            ?.let { runCatching { StatsInterval.valueOf(it) }.getOrNull() }
                            ?: StatsInterval.MONTH,
                    anchorMonth =
                        savedStateHandle
                            .get<String>(SELECTED_MONTH_KEY)
                            ?.let { runCatching { YearMonth.parse(it) }.getOrNull() }
                            ?: currentMonth,
                    type =
                        savedStateHandle
                            .get<String>(SELECTED_TYPE_KEY)
                            ?.let { runCatching { CategoryType.valueOf(it) }.getOrNull() }
                            ?: CategoryType.EXPENSE,
                ),
            )

        private val recordsWithSelection: Flow<Pair<StatsSelection, List<LedgerRecord>>> =
            selection.flatMapLatest { selected ->
                val range =
                    when (selected.interval) {
                        StatsInterval.MONTH -> DateRanges.month(selected.anchorMonth, zone)
                        StatsInterval.YEAR -> DateRanges.year(Year.of(selected.anchorMonth.year), zone)
                    }
                recordRepository
                    .observeBetween(range.startInclusive, range.endExclusive)
                    .map { records -> selected to records }
            }

        val uiState: StateFlow<StatsUiState> =
            combine(
                recordsWithSelection,
                categoryRepository.observeAll(),
                userPreferencesRepository.preferences,
                revealMoney,
                currentMonthFlow,
            ) { (selected, records), categories, preferences, reveal, nowMonth ->
                val summary =
                    StatsCalculator.calculate(
                        StatsCalculationInput(
                            records = records,
                            interval = selected.interval,
                            anchorMonth = selected.anchorMonth,
                            type = selected.type,
                            zone = zone,
                        ),
                    )
                StatsUiState(
                    interval = selected.interval,
                    anchorMonth = selected.anchorMonth,
                    currentMonth = nowMonth,
                    selectedType = selected.type,
                    totalMinor = summary.totalMinor,
                    recordCount = summary.recordCount,
                    categorySlices = summary.categorySlices,
                    categories = categories.associateBy { it.id },
                    trend = summary.trend,
                    hideMoney = preferences.hideMoney,
                    revealMoney = preferences.hideMoney && reveal,
                    isLoading = false,
                )
            }.stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue =
                    StatsUiState(
                        interval = selection.value.interval,
                        anchorMonth = selection.value.anchorMonth,
                        currentMonth = currentMonth,
                        selectedType = selection.value.type,
                        isLoading = true,
                    ),
            )

        init {
            viewModelScope.launch {
                userPreferencesRepository.preferences
                    .map { it.hideMoney }
                    .distinctUntilChanged()
                    .collect { hidden ->
                        if (hidden) revealMoney.value = false
                    }
            }
        }

        fun selectInterval(interval: StatsInterval) {
            updateSelection { it.copy(interval = interval) }
        }

        fun previousPeriod() {
            updateSelection { current ->
                current.copy(
                    anchorMonth =
                        when (current.interval) {
                            StatsInterval.MONTH -> current.anchorMonth.minusMonths(1)
                            StatsInterval.YEAR -> current.anchorMonth.minusYears(1)
                        },
                )
            }
        }

        fun nextPeriod() {
            updateSelection { current ->
                current.copy(
                    anchorMonth =
                        when (current.interval) {
                            StatsInterval.MONTH -> current.anchorMonth.plusMonths(1)
                            StatsInterval.YEAR -> current.anchorMonth.plusYears(1)
                        },
                )
            }
        }

        fun goToCurrentPeriod() {
            updateSelection {
                it.copy(anchorMonth = YearMonth.from(DateRanges.today(clock, zone)))
            }
        }

        fun selectType(type: CategoryType) {
            updateSelection { it.copy(type = type) }
        }

        fun toggleRevealMoney() {
            if (!uiState.value.hideMoney) return
            revealMoney.value = !revealMoney.value
        }

        private fun updateSelection(transform: (StatsSelection) -> StatsSelection) {
            val updated = transform(selection.value)
            if (updated == selection.value) return
            selection.value = updated
            savedStateHandle[SELECTED_INTERVAL_KEY] = updated.interval.name
            savedStateHandle[SELECTED_MONTH_KEY] = updated.anchorMonth.toString()
            savedStateHandle[SELECTED_TYPE_KEY] = updated.type.name
        }

        private data class StatsSelection(
            val interval: StatsInterval,
            val anchorMonth: YearMonth,
            val type: CategoryType,
        )

        internal companion object {
            const val SELECTED_INTERVAL_KEY = "stats.interval"
            const val SELECTED_MONTH_KEY = "stats.month"
            const val SELECTED_TYPE_KEY = "stats.type"
        }
    }
