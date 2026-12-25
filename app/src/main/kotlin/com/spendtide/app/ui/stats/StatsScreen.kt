@file:Suppress("FunctionNaming")

package com.spendtide.app.ui.stats

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.spendtide.app.R
import com.spendtide.app.ui.components.PlaceholderScreen
import com.spendtide.app.ui.icons.SpendTideIcons

@Composable
fun StatsScreen() {
    PlaceholderScreen(
        title = stringResource(R.string.nav_stats),
        description = stringResource(R.string.stats_placeholder),
        icon = SpendTideIcons.stats,
    )
}
