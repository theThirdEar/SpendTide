@file:Suppress("FunctionNaming")

package com.spendtide.app.ui.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.spendtide.app.R
import com.spendtide.app.ui.components.formatDate
import com.spendtide.app.ui.components.formatTime
import com.spendtide.app.ui.icons.SpendTideIcons
import com.spendtide.app.ui.theme.SpendTideShapes
import java.time.Instant
import java.time.ZoneId

private const val LARGE_FONT_SCALE = 1.3f

@Composable
internal fun RecordEditorDetailsRow(
    note: String,
    occurredAt: Instant,
    zone: ZoneId,
    onNoteClick: () -> Unit,
    onDateTimeClick: () -> Unit,
) {
    val containerModifier =
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)
    if (LocalDensity.current.fontScale >= LARGE_FONT_SCALE) {
        Column(
            modifier = containerModifier,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            NoteButton(
                note = note,
                onClick = onNoteClick,
                modifier = Modifier.fillMaxWidth(),
            )
            DateTimeButton(
                occurredAt = occurredAt,
                zone = zone,
                onClick = onDateTimeClick,
            )
        }
    } else {
        Row(
            modifier = containerModifier,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            NoteButton(
                note = note,
                onClick = onNoteClick,
                modifier = Modifier.weight(1f),
            )
            DateTimeButton(
                occurredAt = occurredAt,
                zone = zone,
                onClick = onDateTimeClick,
            )
        }
    }
}

@Composable
private fun NoteButton(
    note: String,
    onClick: () -> Unit,
    modifier: Modifier,
) {
    val display = note.ifBlank { stringResource(R.string.editor_note_placeholder) }
    val description = stringResource(R.string.editor_note_accessibility, display)
    Surface(
        onClick = onClick,
        modifier =
            modifier
                .heightIn(min = 48.dp)
                .testTag("editor-note")
                .semantics { contentDescription = description },
        shape = SpendTideShapes.field,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = SpendTideIcons.edit,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = display,
                style = MaterialTheme.typography.bodyMedium,
                color =
                    if (note.isBlank()) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun DateTimeButton(
    occurredAt: Instant,
    zone: ZoneId,
    onClick: () -> Unit,
) {
    val locale = LocalConfiguration.current.locales[0]
    val zoned = occurredAt.atZone(zone)
    val dateText = formatDate(zoned.toLocalDate(), locale)
    val timeText = formatTime(occurredAt, zone, locale)
    val description = stringResource(R.string.editor_date_time_accessibility, "$dateText $timeText")
    Surface(
        onClick = onClick,
        modifier =
            Modifier
                .heightIn(min = 48.dp)
                .testTag("editor-date-time")
                .semantics { contentDescription = description },
        shape = SpendTideShapes.field,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Row(
            modifier =
                Modifier
                    .heightIn(min = 48.dp)
                    .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = SpendTideIcons.calendar,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.width(6.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = dateText,
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                )
                Text(
                    text = timeText,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
