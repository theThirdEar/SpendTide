@file:Suppress("FunctionNaming", "MagicNumber", "LongMethod", "LongParameterList")

package com.spendtide.app.ui.categories

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.spendtide.app.R
import com.spendtide.app.domain.category.DefaultCategories
import com.spendtide.app.ui.icons.CategoryIcons

@Composable
internal fun CategoryNameDialog(
    title: String,
    initialName: String,
    allowEmpty: Boolean,
    emptyHint: String?,
    onDismiss: () -> Unit,
    onSave: (String?) -> Unit,
) {
    var text by rememberSaveable(initialName) { mutableStateOf(initialName) }
    var invalid by rememberSaveable { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                OutlinedTextField(
                    value = text,
                    onValueChange = {
                        text = it
                        invalid = false
                    },
                    modifier = Modifier.fillMaxWidth().testTag("categories-name-input"),
                    label = { Text(stringResource(R.string.categories_name_hint)) },
                    singleLine = true,
                    isError = invalid,
                    supportingText =
                        when {
                            invalid -> {
                                {
                                    Text(stringResource(R.string.categories_error_invalid_name))
                                }
                            }

                            emptyHint != null -> {
                                {
                                    Text(emptyHint)
                                }
                            }

                            else -> {
                                null
                            }
                        },
                )
                if (emptyHint != null) {
                    Spacer(Modifier.height(8.dp))
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val trimmed = text.trim()
                    if (trimmed.isEmpty() && !allowEmpty) {
                        invalid = true
                    } else {
                        onSave(trimmed.ifEmpty { null })
                    }
                },
                modifier = Modifier.testTag("categories-name-save"),
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("categories-name-cancel"),
            ) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

@Composable
internal fun CategoryIconDialog(
    currentIconKey: String,
    onDismiss: () -> Unit,
    onSelect: (String) -> Unit,
) {
    val iconKeys = DefaultCategories.knownIconKeys.sorted()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.categories_icon_title)) },
        text = {
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp)
                        .verticalScroll(rememberScrollState())
                        .testTag("categories-icon-dialog"),
            ) {
                iconKeys.chunked(5).forEach { row ->
                    androidx.compose.foundation.layout.Row(
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        row.forEach { iconKey ->
                            IconButton(
                                onClick = { onSelect(iconKey) },
                                modifier =
                                    Modifier
                                        .weight(1f)
                                        .testTag("category-icon-$iconKey"),
                            ) {
                                Surface(
                                    shape = MaterialTheme.shapes.medium,
                                    color =
                                        if (iconKey == currentIconKey) {
                                            MaterialTheme.colorScheme.primaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.surfaceVariant
                                        },
                                    modifier = Modifier.padding(4.dp),
                                ) {
                                    Icon(
                                        imageVector = CategoryIcons.forKey(iconKey),
                                        contentDescription = stringResource(R.string.categories_icon_option, iconKey),
                                        tint =
                                            if (iconKey == currentIconKey) {
                                                MaterialTheme.colorScheme.onPrimaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                        modifier = Modifier.padding(8.dp),
                                    )
                                }
                            }
                        }
                        repeat(5 - row.size) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

@Composable
internal fun CategoryDeleteDialog(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.categories_delete_title)) },
        text = { Text(stringResource(R.string.categories_delete_message)) },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                modifier = Modifier.testTag("categories-delete-confirm"),
            ) {
                Text(stringResource(R.string.action_delete))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}
