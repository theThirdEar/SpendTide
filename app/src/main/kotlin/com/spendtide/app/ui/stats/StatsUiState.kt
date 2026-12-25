package com.spendtide.app.ui.stats

import com.spendtide.app.domain.backup.LedgerCategory
import com.spendtide.app.domain.category.CategoryType
import com.spendtide.app.domain.stats.StatsCategorySlice
import com.spendtide.app.domain.stats.StatsInterval
import com.spendtide.app.domain.stats.StatsTrendPoint
import java.time.YearMonth

internal data class StatsUiState(
    val interval: StatsInterval = StatsInterval.MONTH,
    val anchorMonth: YearMonth,
    val currentMonth: YearMonth,
    val selectedType: CategoryType = CategoryType.EXPENSE,
    val totalMinor: Long = 0,
    val recordCount: Int = 0,
    val categorySlices: List<StatsCategorySlice> = emptyList(),
    val categories: Map<String, LedgerCategory> = emptyMap(),
    val trend: List<StatsTrendPoint> = emptyList(),
    val hideMoney: Boolean = false,
    val revealMoney: Boolean = false,
    val isLoading: Boolean = true,
)

internal data class StatsActions(
    val onSelectInterval: (StatsInterval) -> Unit = {},
    val onPreviousPeriod: () -> Unit = {},
    val onNextPeriod: () -> Unit = {},
    val onGoToCurrentPeriod: () -> Unit = {},
    val onSelectType: (CategoryType) -> Unit = {},
    val onToggleReveal: () -> Unit = {},
)
