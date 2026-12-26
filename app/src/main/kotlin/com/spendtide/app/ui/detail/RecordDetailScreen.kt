@file:Suppress("FunctionNaming", "TooManyFunctions")

package com.spendtide.app.ui.detail

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.spendtide.app.R
import com.spendtide.app.domain.category.CategoryType
import com.spendtide.app.ui.components.CategoryBadge
import com.spendtide.app.ui.components.MoneyText
import com.spendtide.app.ui.components.SpendTideHeroCard
import com.spendtide.app.ui.components.categoryDisplayName
import com.spendtide.app.ui.components.formatDateTime
import com.spendtide.app.ui.components.formatSignedAmount
import com.spendtide.app.ui.icons.SpendTideIcons
import com.spendtide.app.ui.theme.SpendTideShapes

@Composable
internal fun RecordDetailScreen(
    state: RecordDetailUiState,
    actions: RecordDetailActions,
) {
    var deleteDialogOpen by rememberSaveable { mutableStateOf(false) }
    Column(modifier = Modifier.fillMaxSize()) {
        RecordDetailTopBar(
            hasRecord = state.record != null,
            deleteEnabled = !state.isDeleting,
            onBack = actions.onBack,
            onDeleteClick = { deleteDialogOpen = true },
        )
        when {
            state.isLoading -> {
                RecordDetailLoading(modifier = Modifier.fillMaxWidth().weight(1f))
            }

            state.record == null -> {
                RecordDetailMissing(modifier = Modifier.fillMaxWidth().weight(1f))
            }

            else -> {
                RecordDetailContent(
                    state = state,
                    actions = actions,
                    modifier = Modifier.fillMaxWidth().weight(1f),
                )
            }
        }
    }
    if (deleteDialogOpen) {
        RecordDetailDeleteDialog(
            onDismiss = { deleteDialogOpen = false },
            onConfirm = {
                actions.onDelete()
                deleteDialogOpen = false
            },
        )
    }
}

@Composable
private fun RecordDetailTopBar(
    hasRecord: Boolean,
    deleteEnabled: Boolean,
    onBack: () -> Unit,
    onDeleteClick: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(start = 4.dp, end = 8.dp, top = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack) {
            Icon(
                imageVector = SpendTideIcons.arrowBack,
                contentDescription = stringResource(R.string.action_back),
            )
        }
        Text(
            text = stringResource(R.string.detail_title),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.weight(1f),
        )
        if (hasRecord) {
            IconButton(
                onClick = onDeleteClick,
                enabled = deleteEnabled,
                modifier = Modifier.testTag("detail-delete"),
            ) {
                Icon(
                    imageVector = SpendTideIcons.delete,
                    contentDescription = stringResource(R.string.action_delete),
                )
            }
        }
    }
}

@Composable
private fun RecordDetailContent(
    state: RecordDetailUiState,
    actions: RecordDetailActions,
    modifier: Modifier,
) {
    Column(modifier = modifier) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
        ) {
            RecordDetailHero(state = state, actions = actions)
            RecordDetailInfoCard(state = state)
            if (state.deleteFailed) {
                Text(
                    text = stringResource(R.string.detail_delete_failed),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                    modifier =
                        Modifier
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                            .testTag("detail-delete-failed"),
                )
            }
        }
        Button(
            onClick = actions.onEdit,
            enabled = !state.isDeleting,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .testTag("detail-edit"),
        ) {
            Icon(
                imageVector = SpendTideIcons.edit,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.action_edit))
        }
    }
}

@Composable
private fun RecordDetailHero(
    state: RecordDetailUiState,
    actions: RecordDetailActions,
) {
    val record = state.record ?: return
    val locale = LocalConfiguration.current.locales[0]
    val visible = !state.hideMoney || state.revealMoney
    val income = record.type == CategoryType.INCOME
    SpendTideHeroCard(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        containerColor =
            if (income) {
                MaterialTheme.colorScheme.tertiaryContainer
            } else {
                MaterialTheme.colorScheme.primaryContainer
            },
        contentColor =
            if (income) {
                MaterialTheme.colorScheme.onTertiaryContainer
            } else {
                MaterialTheme.colorScheme.onPrimaryContainer
            },
        accentColor =
            if (income) {
                MaterialTheme.colorScheme.tertiary
            } else {
                MaterialTheme.colorScheme.primary
            },
    ) {
        Row(
            modifier = Modifier.testTag("detail-category"),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CategoryBadge(
                category = state.category,
                size = 40.dp,
                containerColor = LocalContentColor.current.copy(alpha = 0.12f),
            )
            Spacer(Modifier.width(12.dp))
            Text(
                text = categoryDisplayName(state.category),
                style = MaterialTheme.typography.titleLarge,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.height(12.dp))
        MoneyText(
            display = formatSignedAmount(record.amountMinor, record.type, locale),
            visible = visible,
            modifier = Modifier.testTag("detail-amount"),
            style = MaterialTheme.typography.headlineLarge,
        )
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            RecordDetailTypeChip(type = record.type)
            Spacer(Modifier.weight(1f))
            RecordDetailRevealButton(state = state, actions = actions)
        }
    }
}

@Composable
private fun RecordDetailRevealButton(
    state: RecordDetailUiState,
    actions: RecordDetailActions,
) {
    if (!state.hideMoney) return
    val labelRes =
        if (state.revealMoney) {
            R.string.action_hide_amounts
        } else {
            R.string.action_show_amounts
        }
    IconButton(onClick = actions.onToggleReveal) {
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

@Composable
private fun RecordDetailTypeChip(type: CategoryType) {
    val isIncome = type == CategoryType.INCOME
    Surface(
        modifier = Modifier.testTag("detail-type"),
        shape = CircleShape,
        color = LocalContentColor.current.copy(alpha = 0.12f),
        contentColor = LocalContentColor.current,
    ) {
        Text(
            text =
                stringResource(
                    if (isIncome) R.string.editor_type_income else R.string.editor_type_expense,
                ),
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
        )
    }
}

@Composable
private fun RecordDetailInfoCard(state: RecordDetailUiState) {
    val record = state.record ?: return
    val locale = LocalConfiguration.current.locales[0]
    Surface(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
        shape = SpendTideShapes.card,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.testTag("detail-date-time"),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = SpendTideIcons.calendar,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    text = formatDateTime(record.occurredAt, state.zone, locale),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
            RecordDetailNoteRow(note = record.note)
        }
    }
}

@Composable
private fun RecordDetailNoteRow(note: String) {
    val display = note.ifBlank { stringResource(R.string.detail_note_empty) }
    Row(
        modifier = Modifier.testTag("detail-note"),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(
            imageVector = SpendTideIcons.edit,
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = display,
            style = MaterialTheme.typography.bodyMedium,
            color =
                if (note.isBlank()) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
        )
    }
}

@Composable
private fun RecordDetailLoading(modifier: Modifier) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
    }
}

@Composable
private fun RecordDetailMissing(modifier: Modifier) {
    Box(
        modifier = modifier.padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = stringResource(R.string.editor_error_not_found),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun RecordDetailDeleteDialog(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.detail_delete_title)) },
        text = { Text(stringResource(R.string.detail_delete_message)) },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                modifier = Modifier.testTag("detail-delete-confirm"),
                colors =
                    ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error,
                    ),
            ) {
                Text(stringResource(R.string.action_delete))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("detail-delete-cancel"),
            ) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}
