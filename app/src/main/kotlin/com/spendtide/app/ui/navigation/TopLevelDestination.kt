package com.spendtide.app.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.vector.ImageVector
import com.spendtide.app.R
import com.spendtide.app.ui.icons.SpendTideIcons
import kotlin.reflect.KClass

internal enum class TopLevelDestination(
    val route: Any,
    val routeClass: KClass<*>,
    @StringRes val labelRes: Int,
    val icon: ImageVector,
) {
    BILLS(
        route = BillsRoute,
        routeClass = BillsRoute::class,
        labelRes = R.string.nav_bills,
        icon = SpendTideIcons.bills,
    ),
    STATS(
        route = StatsRoute,
        routeClass = StatsRoute::class,
        labelRes = R.string.nav_stats,
        icon = SpendTideIcons.stats,
    ),
    SETTINGS(
        route = SettingsRoute,
        routeClass = SettingsRoute::class,
        labelRes = R.string.nav_settings,
        icon = SpendTideIcons.settings,
    ),
}
