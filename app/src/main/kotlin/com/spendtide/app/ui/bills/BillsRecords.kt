@file:Suppress("FunctionNaming")

package com.spendtide.app.ui.bills

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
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
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 8.dp, bottom = 2.dp),
    )
}

@Composable
internal fun BillsRecordRow(
    record: LedgerRecord,
    category: LedgerCategory?,
    visible: Boolean,
    zone: ZoneId,
    onClick: () -> Unit,
) {
    val locale = LocalConfiguration.current.locales[0]
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().testTag("bills-record-${record.id}"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CategoryBadge(category = category)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = categoryDisplayName(category),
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
                Text(
                    text = formatTime(record.occurredAt, zone, locale),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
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
