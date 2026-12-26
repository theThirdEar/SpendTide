@file:Suppress("FunctionNaming", "MagicNumber", "LongMethod")

package com.spendtide.app.ui.stats

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.spendtide.app.R
import com.spendtide.app.core.Money
import com.spendtide.app.domain.backup.LedgerCategory
import com.spendtide.app.domain.category.CategoryType
import com.spendtide.app.domain.stats.StatsCategorySlice
import com.spendtide.app.domain.stats.StatsInterval
import com.spendtide.app.ui.components.MoneyText
import com.spendtide.app.ui.components.categoryDisplayName
import com.spendtide.app.ui.components.formatMonthTitle
import com.spendtide.app.ui.components.formatYearTitle
import com.spendtide.app.ui.icons.SpendTideIcons
import java.time.YearMonth
import java.util.Locale

@Composable
internal fun StatsScreen(
    state: StatsUiState,
    actions: StatsActions,
) {
    val locale = LocalConfiguration.current.locales[0]
    val moneyVisible = !state.hideMoney || state.revealMoney
    Column(modifier = Modifier.fillMaxSize()) {
        StatsTopBar(state = state, actions = actions)
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            StatsPeriodSelector(
                state = state,
                actions = actions,
                locale = locale,
                modifier = Modifier.padding(top = 4.dp),
            )
            StatsTypeSelector(state = state, actions = actions)
            StatsSummaryCard(
                state = state,
                locale = locale,
                moneyVisible = moneyVisible,
            )
            when {
                !moneyVisible -> {
                    StatsMessageCard(
                        text = stringResource(R.string.stats_privacy),
                        modifier = Modifier.testTag("stats-privacy"),
                    )
                    if (state.categorySlices.isNotEmpty()) {
                        StatsHiddenCategoriesCard(state = state)
                    }
                }

                state.recordCount == 0 -> {
                    StatsMessageCard(
                        text = stringResource(R.string.stats_empty),
                        modifier = Modifier.testTag("stats-empty"),
                    )
                }

                else -> {
                    StatsCategoryCard(
                        state = state,
                        locale = locale,
                    )
                    StatsTrendCard(
                        state = state,
                        locale = locale,
                    )
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
private fun StatsHiddenCategoriesCard(state: StatsUiState) {
    val categories =
        state.categorySlices
            .mapNotNull { state.categories[it.categoryId] }
            .sortedWith(compareBy({ it.sortOrder }, { it.id }))
    if (categories.isEmpty()) return
    Surface(
        modifier = Modifier.fillMaxWidth().testTag("stats-hidden-categories"),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(R.string.stats_hidden_categories),
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(Modifier.height(12.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                categories.forEach { category ->
                    Surface(
                        shape = RoundedCornerShape(100.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    ) {
                        Text(
                            text = categoryDisplayName(category),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatsTopBar(
    state: StatsUiState,
    actions: StatsActions,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.nav_stats),
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.weight(1f),
        )
        if (state.hideMoney) {
            val visible = state.revealMoney
            IconButton(
                onClick = actions.onToggleReveal,
                modifier = Modifier.testTag("stats-reveal"),
            ) {
                Icon(
                    imageVector =
                        if (visible) {
                            SpendTideIcons.visibilityOff
                        } else {
                            SpendTideIcons.visibility
                        },
                    contentDescription =
                        stringResource(
                            if (visible) {
                                R.string.action_hide_amounts
                            } else {
                                R.string.action_show_amounts
                            },
                        ),
                )
            }
        }
    }
}

@Composable
private fun StatsPeriodSelector(
    state: StatsUiState,
    actions: StatsActions,
    locale: Locale,
    modifier: Modifier = Modifier,
) {
    val title =
        if (state.interval == StatsInterval.MONTH) {
            formatMonthTitle(state.anchorMonth, locale)
        } else {
            formatYearTitle(state.anchorMonth.year, locale)
        }
    val current =
        if (state.interval == StatsInterval.MONTH) {
            state.anchorMonth == state.currentMonth
        } else {
            state.anchorMonth.year == state.currentMonth.year
        }
    Column(modifier = modifier) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatsInterval.entries.forEach { interval ->
                FilterChip(
                    selected = state.interval == interval,
                    onClick = { actions.onSelectInterval(interval) },
                    label = {
                        Text(
                            stringResource(
                                if (interval == StatsInterval.MONTH) {
                                    R.string.stats_interval_month
                                } else {
                                    R.string.stats_interval_year
                                },
                            ),
                        )
                    },
                    modifier =
                        Modifier.testTag(
                            if (interval == StatsInterval.MONTH) {
                                "stats-interval-month"
                            } else {
                                "stats-interval-year"
                            },
                        ),
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = actions.onPreviousPeriod,
                modifier = Modifier.testTag("stats-previous"),
            ) {
                Icon(
                    imageVector = SpendTideIcons.chevronLeft,
                    contentDescription = stringResource(R.string.stats_previous_period),
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(1f).testTag("stats-period-title"),
            )
            IconButton(
                onClick = actions.onNextPeriod,
                modifier = Modifier.testTag("stats-next"),
            ) {
                Icon(
                    imageVector = SpendTideIcons.chevronRight,
                    contentDescription = stringResource(R.string.stats_next_period),
                )
            }
        }
        if (!current) {
            TextButton(
                onClick = actions.onGoToCurrentPeriod,
                modifier = Modifier.testTag("stats-back-to-current"),
            ) {
                Text(stringResource(R.string.stats_back_to_current))
            }
        }
    }
}

@Composable
private fun StatsTypeSelector(
    state: StatsUiState,
    actions: StatsActions,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        CategoryType.entries.forEach { type ->
            FilterChip(
                selected = state.selectedType == type,
                onClick = { actions.onSelectType(type) },
                label = {
                    Text(
                        stringResource(
                            if (type == CategoryType.EXPENSE) {
                                R.string.editor_type_expense
                            } else {
                                R.string.editor_type_income
                            },
                        ),
                    )
                },
                modifier =
                    Modifier.testTag(
                        if (type == CategoryType.EXPENSE) {
                            "stats-type-expense"
                        } else {
                            "stats-type-income"
                        },
                    ),
            )
        }
    }
}

@Composable
private fun StatsSummaryCard(
    state: StatsUiState,
    locale: Locale,
    moneyVisible: Boolean,
) {
    val expense = state.selectedType == CategoryType.EXPENSE
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        colors =
            CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            ),
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(
                text =
                    stringResource(
                        if (expense) R.string.stats_total_expense else R.string.stats_total_income,
                    ),
                style = MaterialTheme.typography.labelLarge,
            )
            Spacer(Modifier.height(4.dp))
            MoneyText(
                display = Money(state.totalMinor).format(locale),
                visible = moneyVisible,
                modifier = Modifier.testTag("stats-total"),
                style = MaterialTheme.typography.headlineLarge,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.stats_record_count, state.recordCount),
                style = MaterialTheme.typography.bodyMedium,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text =
                    if (moneyVisible) {
                        stringResource(
                            R.string.stats_summary,
                            state.recordCount,
                            Money(state.totalMinor).format(locale),
                        )
                    } else {
                        stringResource(R.string.stats_summary_hidden, state.recordCount)
                    },
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.testTag("stats-text-summary"),
            )
        }
    }
}

@Composable
private fun StatsCategoryCard(
    state: StatsUiState,
    locale: Locale,
) {
    val colors = statsChartColors()
    val names = state.categorySlices.map { categoryDisplayName(state.categories[it.categoryId]) }
    val breakdown =
        state.categorySlices
            .mapIndexed { index, slice ->
                "${names[index]} ${formatSharePercent(slice.shareBasisPoints, locale)}"
            }.joinToString(", ")
    val chartDescription = stringResource(R.string.stats_chart_description, breakdown)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(R.string.stats_category_breakdown),
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(Modifier.height(12.dp))
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                StatsDonutChart(
                    slices = state.categorySlices,
                    totalMinor = state.totalMinor,
                    colors = colors,
                    contentDescription = chartDescription,
                    modifier = Modifier.size(160.dp),
                )
            }
            Spacer(Modifier.height(12.dp))
            state.categorySlices.forEachIndexed { index, slice ->
                StatsCategoryRow(
                    category = state.categories[slice.categoryId],
                    slice = slice,
                    color = colors[index % colors.size],
                    locale = locale,
                )
            }
        }
    }
}

@Composable
private fun StatsCategoryRow(
    category: LedgerCategory?,
    slice: StatsCategorySlice,
    color: Color,
    locale: Locale,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(vertical = 5.dp)
                .testTag("stats-slice-${slice.categoryId}"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier =
                Modifier
                    .size(10.dp)
                    .background(color, CircleShape),
        )
        Spacer(Modifier.size(8.dp))
        Text(
            text = categoryDisplayName(category),
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f),
        )
        Column(horizontalAlignment = Alignment.End) {
            MoneyText(
                display = Money(slice.amountMinor).format(locale),
                visible = true,
                style = MaterialTheme.typography.bodyLarge,
            )
            Text(
                text = formatSharePercent(slice.shareBasisPoints, locale),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun StatsTrendCard(
    state: StatsUiState,
    locale: Locale,
) {
    val titleRes =
        if (state.interval == StatsInterval.MONTH) {
            R.string.stats_trend_daily
        } else {
            R.string.stats_trend_monthly
        }
    val description =
        stringResource(
            R.string.stats_trend_description,
            state.recordCount,
            Money(state.totalMinor).format(locale),
        )
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(titleRes),
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(Modifier.height(12.dp))
            StatsTrendChart(
                trend = state.trend,
                interval = state.interval,
                locale = locale,
                color = MaterialTheme.colorScheme.primary,
                contentDescription = description,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun StatsMessageCard(
    text: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(20.dp),
        )
    }
}
