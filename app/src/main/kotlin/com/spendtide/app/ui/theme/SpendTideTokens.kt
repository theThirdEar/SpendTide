@file:Suppress("MagicNumber")

package com.spendtide.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

/**
 * Shared shape scale for SpendTide surfaces. Keeping every container on this small scale
 * (hero, card, row, field, badge) makes the hierarchy read as one system across screens.
 */
internal object SpendTideShapes {
    val hero = RoundedCornerShape(28.dp)
    val card = RoundedCornerShape(24.dp)
    val row = RoundedCornerShape(20.dp)
    val field = RoundedCornerShape(16.dp)
    val badge = RoundedCornerShape(14.dp)
    val iconTile = RoundedCornerShape(12.dp)
}

/** Shared spacing scale for screen padding, card padding and list rhythm. */
internal object SpendTideSpacing {
    val screen = 16.dp
    val cardPadding = 20.dp
    val rowGap = 12.dp
    val tightGap = 8.dp
}
