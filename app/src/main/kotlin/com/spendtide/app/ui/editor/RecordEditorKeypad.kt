@file:Suppress("FunctionNaming")

package com.spendtide.app.ui.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.spendtide.app.R
import com.spendtide.app.ui.icons.SpendTideIcons
import com.spendtide.app.ui.theme.SpendTideShapes

private const val DIGIT_COLUMN_WEIGHT = 3f
private const val SAVE_ROW_WEIGHT = 3f
private val KEYPAD_HEIGHT = 224.dp

@Composable
internal fun RecordEditorKeypad(
    enabled: Boolean,
    actions: RecordEditorActions,
) {
    val digitRows =
        listOf(
            listOf('1', '2', '3'),
            listOf('4', '5', '6'),
            listOf('7', '8', '9'),
        )
    Column(modifier = Modifier.fillMaxWidth()) {
        HorizontalDivider()
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(KEYPAD_HEIGHT)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Column(
                modifier = Modifier.weight(DIGIT_COLUMN_WEIGHT),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                digitRows.forEach { rowDigits ->
                    KeypadDigitRow(
                        digits = rowDigits,
                        actions = actions,
                        enabled = enabled,
                        modifier = Modifier.weight(1f),
                    )
                }
                KeypadUtilityRow(
                    actions = actions,
                    enabled = enabled,
                    modifier = Modifier.weight(1f),
                )
            }
            KeypadSideColumn(
                actions = actions,
                enabled = enabled,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun KeypadDigitRow(
    digits: List<Char>,
    actions: RecordEditorActions,
    enabled: Boolean,
    modifier: Modifier,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        digits.forEach { digit ->
            KeypadButton(
                label = stringResource(R.string.keypad_digit, digit.toString()),
                onClick = {
                    actions.onKeypadKey(RecordEditorKeypadKey.Digit(digit))
                },
                enabled = enabled,
                modifier = Modifier.weight(1f).fillMaxHeight(),
                content = {
                    Text(
                        text = digit.toString(),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Normal),
                    )
                },
            )
        }
    }
}

@Composable
private fun KeypadUtilityRow(
    actions: RecordEditorActions,
    enabled: Boolean,
    modifier: Modifier,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        KeypadButton(
            label = stringResource(R.string.keypad_clear),
            onClick = {
                actions.onKeypadKey(RecordEditorKeypadKey.Clear)
            },
            enabled = enabled,
            modifier = Modifier.weight(1f).fillMaxHeight(),
            content = {
                Text(
                    text = stringResource(R.string.keypad_clear_label),
                    style = MaterialTheme.typography.labelLarge,
                )
            },
        )
        KeypadButton(
            label = stringResource(R.string.keypad_digit, "0"),
            onClick = {
                actions.onKeypadKey(RecordEditorKeypadKey.Digit('0'))
            },
            enabled = enabled,
            modifier = Modifier.weight(1f).fillMaxHeight(),
            content = {
                Text(
                    text = "0",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Normal),
                )
            },
        )
        KeypadButton(
            label = stringResource(R.string.keypad_decimal),
            onClick = {
                actions.onKeypadKey(RecordEditorKeypadKey.Decimal)
            },
            enabled = enabled,
            modifier = Modifier.weight(1f).fillMaxHeight(),
            content = {
                Text(
                    text = ".",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Normal),
                )
            },
        )
    }
}

@Composable
private fun KeypadSideColumn(
    actions: RecordEditorActions,
    enabled: Boolean,
    modifier: Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        KeypadButton(
            label = stringResource(R.string.keypad_backspace),
            onClick = {
                actions.onKeypadKey(RecordEditorKeypadKey.Backspace)
            },
            enabled = enabled,
            modifier = Modifier.fillMaxWidth().weight(1f),
            content = {
                Icon(
                    imageVector = SpendTideIcons.backspace,
                    contentDescription = null,
                    modifier = Modifier.size(24.dp),
                )
            },
        )
        KeypadSaveButton(
            onClick = actions.onSave,
            enabled = enabled,
            modifier = Modifier.fillMaxWidth().weight(SAVE_ROW_WEIGHT),
        )
    }
}

@Composable
private fun KeypadButton(
    label: String,
    onClick: () -> Unit,
    enabled: Boolean,
    modifier: Modifier,
    content: @Composable () -> Unit,
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier =
            modifier.semantics {
                contentDescription = label
                role = Role.Button
            },
        shape = SpendTideShapes.field,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            content()
        }
    }
}

@Composable
private fun KeypadSaveButton(
    onClick: () -> Unit,
    enabled: Boolean,
    modifier: Modifier,
) {
    val label = stringResource(R.string.keypad_save)
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier =
            modifier.semantics {
                contentDescription = label
                role = Role.Button
            },
        shape = SpendTideShapes.field,
        color = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
            )
        }
    }
}
