@file:Suppress("FunctionNaming")

package com.spendtide.app.ui.settings

import android.os.Build
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.spendtide.app.R
import com.spendtide.app.core.Money
import com.spendtide.app.domain.preferences.ThemeMode
import com.spendtide.app.ui.components.IconTile
import com.spendtide.app.ui.components.MoneyText
import com.spendtide.app.ui.icons.SpendTideIcons
import com.spendtide.app.ui.theme.SpendTideShapes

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
        SettingsSectionTitle(stringResource(R.string.settings_section_appearance))
        SettingsAppearanceCard(state = state, actions = actions)
        SettingsSectionTitle(stringResource(R.string.settings_section_data))
        SettingsNavigationRow(
            titleRes = R.string.settings_categories,
            noteRes = R.string.settings_categories_note,
            icon = SpendTideIcons.category,
            onClick = actions.onOpenCategories,
            modifier = Modifier.testTag("settings-categories"),
        )
        Spacer(Modifier.height(8.dp))
        SettingsNavigationRow(
            titleRes = R.string.settings_backup,
            noteRes = R.string.settings_backup_note,
            icon = SpendTideIcons.transfer,
            onClick = actions.onOpenBackup,
            modifier = Modifier.testTag("settings-backup"),
        )
        SettingsSectionTitle(stringResource(R.string.settings_section_about))
        SettingsNavigationRow(
            titleRes = R.string.settings_about,
            noteRes = R.string.settings_about_note,
            icon = SpendTideIcons.info,
            onClick = actions.onOpenAbout,
            modifier = Modifier.testTag("settings-about"),
        )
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
private fun SettingsSectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 20.dp, bottom = 8.dp),
    )
}

@Composable
private fun SettingsAppearanceCard(
    state: SettingsUiState,
    actions: SettingsActions,
) {
    Surface(
        modifier = Modifier.fillMaxWidth().testTag("settings-appearance"),
        shape = SpendTideShapes.card,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(R.string.settings_theme),
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                ThemeMode.entries.forEach { mode ->
                    FilterChip(
                        selected = state.themeMode == mode,
                        onClick = { actions.onThemeModeChanged(mode) },
                        label = { Text(stringResource(themeModeLabel(mode))) },
                        modifier = Modifier.testTag("settings-theme-${mode.name.lowercase()}"),
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            SettingsDynamicColorRow(state = state, actions = actions)
        }
    }
}

private fun themeModeLabel(mode: ThemeMode): Int =
    when (mode) {
        ThemeMode.SYSTEM -> R.string.settings_theme_system
        ThemeMode.LIGHT -> R.string.settings_theme_light
        ThemeMode.DARK -> R.string.settings_theme_dark
    }

@Composable
private fun SettingsDynamicColorRow(
    state: SettingsUiState,
    actions: SettingsActions,
) {
    val supported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .toggleable(
                    value = state.dynamicColor,
                    enabled = supported,
                    role = Role.Switch,
                    onValueChange = actions.onDynamicColorChanged,
                ).testTag("settings-dynamic-color")
                .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.settings_dynamic_color),
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text =
                    stringResource(
                        if (supported) {
                            R.string.settings_dynamic_color_note
                        } else {
                            R.string.settings_dynamic_color_unsupported
                        },
                    ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(
            checked = state.dynamicColor,
            onCheckedChange = null,
            enabled = supported,
        )
    }
}

@Composable
private fun SettingsNavigationRow(
    @StringRes titleRes: Int,
    @StringRes noteRes: Int,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = SpendTideShapes.card,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconTile(icon = icon)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(titleRes),
                    style = MaterialTheme.typography.titleMedium,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(noteRes),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(
                imageVector = SpendTideIcons.chevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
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
        shape = SpendTideShapes.card,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconTile(icon = SpendTideIcons.wallet)
                Spacer(Modifier.width(12.dp))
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
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = SpendTideShapes.card,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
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
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconTile(icon = SpendTideIcons.visibility)
            Spacer(Modifier.width(12.dp))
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
}
