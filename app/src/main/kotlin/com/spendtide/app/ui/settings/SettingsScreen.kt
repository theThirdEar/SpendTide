@file:Suppress("FunctionNaming")

package com.spendtide.app.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.spendtide.app.R
import com.spendtide.app.core.Money
import com.spendtide.app.ui.components.MoneyText
import com.spendtide.app.ui.icons.SpendTideIcons

@Composable
internal fun SettingsScreen(
    state: SettingsUiState,
    actions: SettingsActions,
) {
    var budgetDialogOpen by rememberSaveable { mutableStateOf(false) }
    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
    ) {
        Text(
            text = stringResource(R.string.nav_settings),
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.padding(top = 16.dp, bottom = 12.dp),
        )
        SettingsBudgetCard(
            state = state,
            actions = actions,
            onOpenBudget = { budgetDialogOpen = true },
        )
        Spacer(Modifier.height(12.dp))
        SettingsHideMoneyRow(state = state, actions = actions)
    }
    if (budgetDialogOpen) {
        SettingsBudgetDialog(
            state = state,
            onDismiss = { budgetDialogOpen = false },
            onBudgetChange = { value ->
                actions.onBudgetChanged(value)
                budgetDialogOpen = false
            },
        )
    }
}

@Composable
private fun SettingsBudgetCard(
    state: SettingsUiState,
    actions: SettingsActions,
    onOpenBudget: () -> Unit,
) {
    val locale = LocalConfiguration.current.locales[0]
    val budget = state.monthlyBudgetMinor
    Surface(
        onClick = onOpenBudget,
        modifier = Modifier.fillMaxWidth().testTag("settings-budget"),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.settings_budget),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Spacer(Modifier.height(4.dp))
                    if (budget == null) {
                        Text(
                            text = stringResource(R.string.settings_budget_not_set),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        MoneyText(
                            display = Money(budget).format(locale),
                            visible = !state.hideMoney || state.revealMoney,
                            modifier = Modifier.testTag("settings-budget-value"),
                            style = MaterialTheme.typography.titleLarge,
                        )
                    }
                }
                SettingsBudgetRevealButton(state = state, actions = actions)
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.settings_budget_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SettingsBudgetRevealButton(
    state: SettingsUiState,
    actions: SettingsActions,
) {
    if (state.hideMoney) {
        val labelRes =
            if (state.revealMoney) {
                R.string.action_hide_amounts
            } else {
                R.string.action_show_amounts
            }
        IconButton(
            onClick = actions.onToggleReveal,
            modifier = Modifier.testTag("settings-budget-eye"),
        ) {
            Icon(
                imageVector =
                    if (state.revealMoney) {
                        SpendTideIcons.visibilityOff
                    } else {
                        SpendTideIcons.visibility
                    },
                contentDescription = stringResource(labelRes),
            )
        }
    }
}

@Composable
private fun SettingsHideMoneyRow(
    state: SettingsUiState,
    actions: SettingsActions,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .toggleable(
                    value = state.hideMoney,
                    role = Role.Switch,
                    onValueChange = actions.onHideMoneyChanged,
                ).testTag("settings-hide-money")
                .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.settings_hide_money),
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.settings_hide_money_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(
            checked = state.hideMoney,
            onCheckedChange = null,
        )
    }
}
