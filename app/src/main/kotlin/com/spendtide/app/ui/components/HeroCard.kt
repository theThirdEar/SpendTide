@file:Suppress("FunctionNaming")

package com.spendtide.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import com.spendtide.app.ui.theme.SpendTideShapes
import com.spendtide.app.ui.theme.SpendTideSpacing

private const val GRADIENT_ACCENT_FRACTION = 0.2f
private const val HERO_SHADOW_ALPHA = 0.22f

/**
 * The single "hero" surface used for headline numbers (month summary, stats summary,
 * record detail). It layers a soft tonal gradient over the brand container colour so the
 * most important number on a screen reads first without adding extra chrome.
 */
@Composable
internal fun SpendTideHeroCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    contentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = SpendTideShapes.hero
    CompositionLocalProvider(LocalContentColor provides contentColor) {
        Column(
            modifier =
                modifier
                    .fillMaxWidth()
                    .shadow(
                        elevation = 8.dp,
                        shape = shape,
                        clip = false,
                        ambientColor = accentColor.copy(alpha = HERO_SHADOW_ALPHA),
                        spotColor = accentColor.copy(alpha = HERO_SHADOW_ALPHA),
                    ).clip(shape)
                    .background(
                        Brush.linearGradient(
                            listOf(containerColor, lerp(containerColor, accentColor, GRADIENT_ACCENT_FRACTION)),
                        ),
                    ).padding(SpendTideSpacing.cardPadding),
            content = content,
        )
    }
}
