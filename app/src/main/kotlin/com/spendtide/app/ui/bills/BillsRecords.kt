@file:Suppress("FunctionNaming")

package com.spendtide.app.ui.bills

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.spendtide.app.R
import com.spendtide.app.domain.backup.LedgerCategory
import com.spendtide.app.domain.backup.LedgerRecord
import com.spendtide.app.domain.category.CategoryType
import com.spendtide.app.ui.components.CategoryBadge
import com.spendtide.app.ui.components.MoneyText
import com.spendtide.app.ui.components.categoryDisplayName
import com.spendtide.app.ui.components.formatDayTitle
import com.spendtide.app.ui.components.formatSignedAmount
import com.spendtide.app.ui.components.formatTime
import com.spendtide.app.ui.icons.SpendTideIcons
import com.spendtide.app.ui.theme.SpendTideShapes
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale

@Composable
internal fun BillsDayHeader(
    date: LocalDate,
    today: LocalDate,
    locale: Locale,
) {
    val day = formatDayTitle(date, locale)
    val label = if (date == today) "${stringResource(R.string.today)} · $day" else day
    Text(
        text = label,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 10.dp),
    )
}

internal data class RecordRowData(
    val record: LedgerRecord,
    val category: LedgerCategory?,
    val marked: Boolean,
    val visible: Boolean,
    val zone: ZoneId,
)

internal data class RecordRowCallbacks(
    val onClick: () -> Unit,
    val onDelete: () -> Unit = {},
    val onToggleMarked: () -> Unit = {},
)

private data class RecordRowLabels(
    val mark: String,
    val marked: String,
    val delete: String,
    val more: String,
)

@Composable
private fun recordRowLabels(marked: Boolean): RecordRowLabels =
    RecordRowLabels(
        mark = stringResource(if (marked) R.string.record_action_unmark else R.string.record_action_mark),
        marked = stringResource(R.string.record_action_marked),
        delete = stringResource(R.string.action_delete),
        more = stringResource(R.string.record_actions_more),
    )

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun BillsRecordRow(
    data: RecordRowData,
    callbacks: RecordRowCallbacks,
) {
    val labels = recordRowLabels(marked = data.marked)
    var menuExpanded by rememberSaveable { mutableStateOf(false) }
    val currentOnDelete = rememberUpdatedState(callbacks.onDelete)
    val dismissState =
        rememberSwipeToDismissBoxState(
            confirmValueChange = { target ->
                if (target == SwipeToDismissBoxValue.EndToStart) {
                    currentOnDelete.value()
                    // Veto the settled state so a failed delete leaves the row in place; a
                    // successful delete removes the row from the list instead.
                    false
                } else {
                    true
                }
            },
        )
    Box(modifier = Modifier.fillMaxWidth()) {
        SwipeToDismissBox(
            state = dismissState,
            enableDismissFromStartToEnd = false,
            enableDismissFromEndToStart = true,
            backgroundContent = { SwipeToDeleteBackground(recordId = data.record.id) },
            modifier = Modifier.fillMaxWidth(),
        ) {
            RecordRowSurface(
                data = data,
                labels = labels,
                callbacks = callbacks,
                onLongClick = { menuExpanded = true },
            )
        }
        RecordRowMenu(
            recordId = data.record.id,
            labels = labels,
            expanded = menuExpanded,
            onDismiss = { menuExpanded = false },
            callbacks = callbacks,
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RecordRowSurface(
    data: RecordRowData,
    labels: RecordRowLabels,
    callbacks: RecordRowCallbacks,
    onLongClick: () -> Unit,
) {
    Surface(
        modifier =
            Modifier
                .fillMaxWidth()
                .testTag("bills-record-${data.record.id}")
                .semantics {
                    customActions =
                        listOf(
                            CustomAccessibilityAction(labels.mark) {
                                callbacks.onToggleMarked()
                                true
                            },
                            CustomAccessibilityAction(labels.delete) {
                                callbacks.onDelete()
                                true
                            },
                        )
                }.combinedClickable(
                    onClick = callbacks.onClick,
                    onLongClickLabel = labels.more,
                    onLongClick = onLongClick,
                ),
        shape = SpendTideShapes.row,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        RecordRowBody(data = data, labels = labels)
    }
}

@Composable
private fun RecordRowBody(
    data: RecordRowData,
    labels: RecordRowLabels,
) {
    val locale = LocalConfiguration.current.locales[0]
    val record = data.record
    Row(
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CategoryBadge(category = data.category)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = categoryDisplayName(data.category),
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (record.note.isNotBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = record.note,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        RecordRowAmount(
            record = record,
            visible = data.visible,
            zone = data.zone,
            locale = locale,
            markedLabel = if (data.marked) labels.marked else null,
        )
    }
}

@Composable
private fun RecordRowAmount(
    record: LedgerRecord,
    visible: Boolean,
    zone: ZoneId,
    locale: Locale,
    markedLabel: String?,
) {
    Column(horizontalAlignment = Alignment.End) {
        MoneyText(
            display = formatSignedAmount(record.amountMinor, record.type, locale),
            visible = visible,
            modifier = Modifier.testTag("bills-record-amount-${record.id}"),
            style = MaterialTheme.typography.titleMedium,
            color =
                if (record.type == CategoryType.INCOME) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (markedLabel != null) {
                Icon(
                    imageVector = SpendTideIcons.flag,
                    contentDescription = markedLabel,
                    modifier = Modifier.size(16.dp).testTag("bills-record-marked-${record.id}"),
                    tint = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.width(4.dp))
            }
            Text(
                text = formatTime(record.occurredAt, zone, locale),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun RecordRowMenu(
    recordId: String,
    labels: RecordRowLabels,
    expanded: Boolean,
    onDismiss: () -> Unit,
    callbacks: RecordRowCallbacks,
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("bills-record-menu-$recordId"),
    ) {
        DropdownMenuItem(
            text = { Text(labels.mark) },
            leadingIcon = {
                Icon(
                    imageVector = SpendTideIcons.flag,
                    contentDescription = null,
                )
            },
            onClick = {
                onDismiss()
                callbacks.onToggleMarked()
            },
            modifier = Modifier.testTag("bills-record-menu-mark-$recordId"),
        )
        DropdownMenuItem(
            text = { Text(labels.delete) },
            leadingIcon = {
                Icon(
                    imageVector = SpendTideIcons.delete,
                    contentDescription = null,
                )
            },
            colors =
                MenuDefaults.itemColors(
                    textColor = MaterialTheme.colorScheme.error,
                    leadingIconColor = MaterialTheme.colorScheme.error,
                ),
            onClick = {
                onDismiss()
                callbacks.onDelete()
            },
            modifier = Modifier.testTag("bills-record-menu-delete-$recordId"),
        )
    }
}

@Composable
private fun SwipeToDeleteBackground(recordId: String) {
    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .clip(SpendTideShapes.row)
                .background(MaterialTheme.colorScheme.errorContainer)
                .padding(horizontal = 20.dp)
                .testTag("bills-record-delete-background-$recordId"),
        contentAlignment = Alignment.CenterEnd,
    ) {
        Icon(
            imageVector = SpendTideIcons.delete,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onErrorContainer,
        )
    }
}

@Composable
internal fun BillsEmptyState() {
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = SpendTideIcons.bills,
            contentDescription = null,
            modifier = Modifier.size(56.dp),
            tint = MaterialTheme.colorScheme.primary,
        )
        Spacer(Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.bills_empty_title),
            style = MaterialTheme.typography.titleMedium,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.bills_empty_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
