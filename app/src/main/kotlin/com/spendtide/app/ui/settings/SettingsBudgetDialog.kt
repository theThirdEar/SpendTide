@file:Suppress("FunctionNaming")

package com.spendtide.app.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.spendtide.app.R
import com.spendtide.app.core.AmountInput

@Composable
internal fun SettingsBudgetDialog(
    state: SettingsUiState,
    onDismiss: () -> Unit,
    onBudgetChange: (Long?) -> Unit,
) {
    val hidden = state.hideMoney && !state.revealMoney
    val initialText =
        remember {
            if (hidden) {
                ""
            } else {
                state.monthlyBudgetMinor?.let { AmountInput.fromMinor(it).text }.orEmpty()
            }
        }
    var text by rememberSaveable { mutableStateOf(initialText) }
    var invalid by rememberSaveable { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_budget_dialog_title)) },
        text = {
            BudgetDialogContent(
                text = text,
                onTextChange = { value ->
                    text = value
                    invalid = false
                },
                invalid = invalid,
                state = state,
                onClear = { onBudgetChange(null) },
            )
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val amount = AmountInput(text).toMinorOrNull()
                    if (amount == null || amount <= 0) {
                        invalid = true
                    } else {
                        onBudgetChange(amount)
                    }
                },
                modifier = Modifier.testTag("budget-save"),
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("budget-cancel"),
            ) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

@Composable
private fun BudgetDialogContent(
    text: String,
    onTextChange: (String) -> Unit,
    invalid: Boolean,
    state: SettingsUiState,
    onClear: () -> Unit,
) {
    val showHiddenNote = state.hideMoney && !state.revealMoney
    val canClear = state.monthlyBudgetMinor != null
    Column {
        if (showHiddenNote) {
            Text(
                text = stringResource(R.string.settings_budget_hidden_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))
        }
        OutlinedTextField(
            value = text,
            onValueChange = onTextChange,
            modifier = Modifier.fillMaxWidth().testTag("budget-input"),
            label = { Text(stringResource(R.string.settings_budget_hint)) },
            singleLine = true,
            isError = invalid,
            supportingText =
                if (invalid) {
                    {
                        Text(stringResource(R.string.editor_error_amount))
                    }
                } else {
                    null
                },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        )
        if (canClear) {
            TextButton(
                onClick = onClear,
                modifier = Modifier.testTag("budget-clear"),
            ) {
                Text(stringResource(R.string.settings_budget_clear))
            }
        }
    }
}
