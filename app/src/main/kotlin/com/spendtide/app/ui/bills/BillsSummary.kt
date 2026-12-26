@file:Suppress("FunctionNaming")

package com.spendtide.app.ui.bills

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.spendtide.app.R
import com.spendtide.app.core.Money
import com.spendtide.app.ui.components.MoneyText
import com.spendtide.app.ui.components.formatMonthTitle
import com.spendtide.app.ui.icons.SpendTideIcons
import java.time.LocalDate
import java.time.YearMonth
import java.util.Locale

private const val LARGE_FONT_SCALE = 1.3f

@Composable
internal fun BillsMonthSelector(
    month: YearMonth,
    today: LocalDate,
    locale: Locale,
    actions: BillsActions,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = actions.onPreviousMonth) {
                Icon(
                    imageVector = SpendTideIcons.chevronLeft,
                    contentDescription = stringResource(R.string.action_previous_month),
                )
            }
            Text(
                text = formatMonthTitle(month, locale),
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f).testTag("bills-month-title"),
            )
            IconButton(onClick = actions.onNextMonth) {
                Icon(
                    imageVector = SpendTideIcons.chevronRight,
                    contentDescription = stringResource(R.string.action_next_month),
                )
            }
        }
        if (month != YearMonth.from(today)) {
            TextButton(
                onClick = actions.onGoToCurrentMonth,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            ) {
                Text(stringResource(R.string.action_back_to_current_month))
            }
        }
    }
}

@Composable
internal fun BillsSummaryCard(
    state: BillsUiState,
    locale: Locale,
    actions: BillsActions,
    modifier: Modifier = Modifier,
) {
    val visible = !state.hideMoney || state.revealMoney
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        colors =
            CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            ),
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.bills_month_expense),
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.weight(1f),
                )
                BillsMoneyVisibilityButton(state = state, actions = actions)
            }
            MoneyText(
                display = Money(state.monthExpenseMinor).format(locale),
                visible = visible,
                modifier = Modifier.testTag("bills-month-expense"),
                style = MaterialTheme.typography.headlineLarge,
            )
            Spacer(Modifier.height(16.dp))
            BillsSummaryBottomRow(
                state = state,
                locale = locale,
                actions = actions,
                visible = visible,
            )
        }
    }
}

@Composable
private fun BillsMoneyVisibilityButton(
    state: BillsUiState,
    actions: BillsActions,
) {
    if (state.hideMoney) {
        val icon = if (state.revealMoney) SpendTideIcons.visibilityOff else SpendTideIcons.visibility
        val label =
            if (state.revealMoney) {
                stringResource(R.string.action_hide_amounts)
            } else {
                stringResource(R.string.action_show_amounts)
            }
        IconButton(onClick = actions.onToggleReveal) {
            Icon(imageVector = icon, contentDescription = label)
        }
    }
}

@Composable
private fun BillsSummaryBottomRow(
    state: BillsUiState,
    locale: Locale,
    actions: BillsActions,
    visible: Boolean,
) {
    val largeFont = LocalDensity.current.fontScale >= LARGE_FONT_SCALE
    if (largeFont) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            BillsLabeledAmount(
                amount =
                    BillsAmount(
                        label = stringResource(R.string.bills_month_income),
                        display = Money(state.monthIncomeMinor).format(locale),
                        valueTag = "bills-month-income",
                    ),
                visible = visible,
                modifier = Modifier.fillMaxWidth(),
            )
            BillsBudgetStatus(
                state = state,
                locale = locale,
                actions = actions,
                visible = visible,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    } else {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            BillsLabeledAmount(
                amount =
                    BillsAmount(
                        label = stringResource(R.string.bills_month_income),
                        display = Money(state.monthIncomeMinor).format(locale),
                        valueTag = "bills-month-income",
                    ),
                visible = visible,
                modifier = Modifier.weight(1f),
            )
            BillsBudgetStatus(
                state = state,
                locale = locale,
                actions = actions,
                visible = visible,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun BillsBudgetStatus(
    state: BillsUiState,
    locale: Locale,
    actions: BillsActions,
    visible: Boolean,
    modifier: Modifier,
) {
    val budgetRemainingMinor = state.budgetRemainingMinor
    if (budgetRemainingMinor == null) {
        BillsBudgetUnset(
            onOpenSettings = actions.onOpenSettings,
            modifier = modifier,
        )
    } else {
        val overspent = budgetRemainingMinor < 0
        val remainingMinor = if (overspent) -budgetRemainingMinor else budgetRemainingMinor
        BillsLabeledAmount(
            amount =
                BillsAmount(
                    label =
                        stringResource(
                            if (overspent) R.string.bills_overspent else R.string.bills_budget_remaining,
                        ),
                    display = Money(remainingMinor).format(locale),
                    valueTag = "bills-budget-remaining",
                    color = if (overspent) MaterialTheme.colorScheme.error else Color.Unspecified,
                ),
            visible = visible,
            modifier = modifier.clickable(onClick = actions.onOpenSettings),
        )
    }
}

@Composable
internal fun BillsTodaySummary(
    state: BillsUiState,
    locale: Locale,
) {
    val visible = !state.hideMoney || state.revealMoney
    val expenseAmount =
        BillsAmount(
            label = stringResource(R.string.bills_today_expense),
            display = Money(state.todayExpenseMinor).format(locale),
            valueTag = "bills-today-expense",
        )
    val incomeAmount =
        BillsAmount(
            label = stringResource(R.string.bills_today_income),
            display = Money(state.todayIncomeMinor).format(locale),
            valueTag = "bills-today-income",
        )
    if (LocalDensity.current.fontScale >= LARGE_FONT_SCALE) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            BillsTodayCard(
                amount = expenseAmount,
                visible = visible,
                modifier = Modifier.fillMaxWidth(),
            )
            BillsTodayCard(
                amount = incomeAmount,
                visible = visible,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        return
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        BillsTodayCard(
            amount = expenseAmount,
            visible = visible,
            modifier = Modifier.weight(1f),
        )
        BillsTodayCard(
            amount = incomeAmount,
            visible = visible,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun BillsTodayCard(
    amount: BillsAmount,
    visible: Boolean,
    modifier: Modifier,
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        BillsLabeledAmount(
            amount = amount,
            visible = visible,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
        )
    }
}

@Composable
private fun BillsLabeledAmount(
    amount: BillsAmount,
    visible: Boolean,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Text(
            text = amount.label,
            style = MaterialTheme.typography.labelMedium,
        )
        MoneyText(
            display = amount.display,
            visible = visible,
            modifier = Modifier.testTag(amount.valueTag),
            style = MaterialTheme.typography.titleMedium,
            color = amount.color,
        )
    }
}

@Composable
private fun BillsBudgetUnset(
    onOpenSettings: () -> Unit,
    modifier: Modifier,
) {
    Column(modifier = modifier) {
        Text(
            text = stringResource(R.string.bills_budget_remaining),
            style = MaterialTheme.typography.labelMedium,
        )
        Text(
            text = stringResource(R.string.bills_budget_unset),
            style = MaterialTheme.typography.titleSmall,
        )
        TextButton(
            onClick = onOpenSettings,
            contentPadding = PaddingValues(0.dp),
        ) {
            Text(stringResource(R.string.bills_budget_set))
        }
    }
}

private data class BillsAmount(
    val label: String,
    val display: String,
    val valueTag: String,
    val color: Color = Color.Unspecified,
)
