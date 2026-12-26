@file:Suppress("FunctionNaming", "MagicNumber")

package com.spendtide.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.spendtide.app.domain.backup.LedgerCategory
import com.spendtide.app.domain.category.CategoryType
import com.spendtide.app.ui.icons.CategoryIcons

@Composable
internal fun CategoryBadge(
    category: LedgerCategory?,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    containerColor: Color? = null,
) {
    val (defaultBackground, defaultForeground) =
        when (category?.type) {
            CategoryType.INCOME -> {
                MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
            }

            CategoryType.EXPENSE -> {
                MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
            }

            null -> {
                MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
            }
        }
    val background = containerColor ?: defaultBackground
    val foreground = if (containerColor == null) defaultForeground else LocalContentColor.current
    Box(
        modifier =
            modifier
                .size(size)
                .clip(RoundedCornerShape(14.dp))
                .background(background)
                .clearAndSetSemantics {},
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = CategoryIcons.forKey(category?.iconKey ?: "other"),
            contentDescription = null,
            tint = foreground,
            modifier = Modifier.size(size - 16.dp),
        )
    }
}
