package com.spendtide.app.ui.navigation

import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController

internal fun NavDestination.hasTopLevelRoute(destination: TopLevelDestination): Boolean =
    hierarchy.any { it.hasRoute(destination.routeClass) }

internal fun NavDestination?.isTopLevelDestination(): Boolean =
    if (this == null) {
        true
    } else {
        TopLevelDestination.entries.any { hasTopLevelRoute(it) }
    }

internal fun NavHostController.navigateToTopLevel(destination: TopLevelDestination) {
    navigate(destination.route) {
        popUpTo(graph.findStartDestination().id) {
            saveState = true
        }
        launchSingleTop = true
        restoreState = true
    }
}
