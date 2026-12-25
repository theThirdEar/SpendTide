@file:Suppress("FunctionNaming")

package com.spendtide.app.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.spendtide.app.BuildConfig
import com.spendtide.app.ui.backup.BackupDestination
import com.spendtide.app.ui.bills.BillsDestination
import com.spendtide.app.ui.categories.CategoryManagementDestination
import com.spendtide.app.ui.detail.RecordDetailDestination
import com.spendtide.app.ui.editor.RecordEditorDestination
import com.spendtide.app.ui.navigation.AboutRoute
import com.spendtide.app.ui.navigation.BackupRoute
import com.spendtide.app.ui.navigation.BillsRoute
import com.spendtide.app.ui.navigation.CategoriesRoute
import com.spendtide.app.ui.navigation.RecordDetailRoute
import com.spendtide.app.ui.navigation.RecordEditorRoute
import com.spendtide.app.ui.navigation.SearchRoute
import com.spendtide.app.ui.navigation.SettingsRoute
import com.spendtide.app.ui.navigation.StatsRoute
import com.spendtide.app.ui.navigation.TopLevelDestination
import com.spendtide.app.ui.navigation.hasTopLevelRoute
import com.spendtide.app.ui.navigation.isTopLevelDestination
import com.spendtide.app.ui.navigation.navigateToTopLevel
import com.spendtide.app.ui.search.SearchDestination
import com.spendtide.app.ui.settings.AboutScreen
import com.spendtide.app.ui.settings.SettingsDestination
import com.spendtide.app.ui.stats.StatsDestination

private const val WIDE_LAYOUT_MIN_WIDTH_DP = 600
private val CONTENT_MAX_WIDTH = 840.dp

internal fun useNavigationRail(widthDp: Int): Boolean = widthDp >= WIDE_LAYOUT_MIN_WIDTH_DP

@Composable
fun SpendTideApp() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val topLevelChrome = currentDestination.isTopLevelDestination()

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = useNavigationRail(maxWidth.value.toInt())
        Scaffold(
            bottomBar = {
                if (!useRail && topLevelChrome) {
                    SpendTideNavigationBar(
                        selectedDestination = currentDestination,
                        onSelect = { destination -> navController.navigateToTopLevel(destination) },
                    )
                }
            },
        ) { innerPadding ->
            if (useRail && topLevelChrome) {
                Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                    SpendTideNavigationRail(
                        selectedDestination = currentDestination,
                        onSelect = { destination -> navController.navigateToTopLevel(destination) },
                    )
                    SpendTideContent(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        SpendTideNavHost(navController)
                    }
                }
            } else {
                SpendTideContent(
                    modifier = Modifier.fillMaxSize().padding(innerPadding),
                ) {
                    SpendTideNavHost(navController)
                }
            }
        }
    }
}

@Composable
private fun SpendTideContent(
    modifier: Modifier,
    content: @Composable () -> Unit,
) {
    Box(modifier = modifier, contentAlignment = Alignment.TopCenter) {
        Box(
            modifier =
                Modifier
                    .widthIn(max = CONTENT_MAX_WIDTH)
                    .fillMaxWidth()
                    .fillMaxHeight(),
        ) {
            content()
        }
    }
}

@Composable
private fun SpendTideNavigationBar(
    selectedDestination: NavDestination?,
    onSelect: (TopLevelDestination) -> Unit,
) {
    NavigationBar {
        TopLevelDestination.entries.forEach { destination ->
            NavigationBarItem(
                selected = selectedDestination?.hasTopLevelRoute(destination) == true,
                onClick = { onSelect(destination) },
                icon = {
                    Icon(
                        imageVector = destination.icon,
                        contentDescription = null,
                    )
                },
                label = { Text(stringResource(destination.labelRes)) },
            )
        }
    }
}

@Composable
private fun SpendTideNavigationRail(
    selectedDestination: NavDestination?,
    onSelect: (TopLevelDestination) -> Unit,
) {
    NavigationRail {
        TopLevelDestination.entries.forEach { destination ->
            NavigationRailItem(
                selected = selectedDestination?.hasTopLevelRoute(destination) == true,
                onClick = { onSelect(destination) },
                icon = {
                    Icon(
                        imageVector = destination.icon,
                        contentDescription = null,
                    )
                },
                label = { Text(stringResource(destination.labelRes)) },
            )
        }
    }
}

@Composable
private fun SpendTideNavHost(navController: NavHostController) {
    NavHost(
        navController = navController,
        startDestination = BillsRoute,
    ) {
        composable<BillsRoute> {
            BillsDestination(
                onAddRecord = { navController.navigate(RecordEditorRoute()) },
                onSearch = { navController.navigate(SearchRoute) },
                onOpenRecord = { recordId -> navController.navigate(RecordDetailRoute(recordId)) },
                onOpenSettings = { navController.navigateToTopLevel(TopLevelDestination.SETTINGS) },
            )
        }
        composable<SearchRoute> {
            SearchDestination(
                onBack = { navController.navigateUp() },
                onOpenRecord = { recordId -> navController.navigate(RecordDetailRoute(recordId)) },
            )
        }
        composable<RecordDetailRoute> { entry ->
            val route = entry.toRoute<RecordDetailRoute>()
            RecordDetailDestination(
                onBack = { navController.navigateUp() },
                onEdit = { navController.navigate(RecordEditorRoute(recordId = route.recordId)) },
                onDeleted = { navController.popBackStack() },
            )
        }
        composable<RecordEditorRoute> {
            RecordEditorDestination(
                onBack = { navController.navigateUp() },
                onSaved = { navController.popBackStack() },
            )
        }
        composable<StatsRoute> { StatsDestination() }
        composable<SettingsRoute> {
            SettingsDestination(
                onOpenCategories = { navController.navigate(CategoriesRoute) },
                onOpenBackup = { navController.navigate(BackupRoute) },
                onOpenAbout = { navController.navigate(AboutRoute) },
            )
        }
        composable<BackupRoute> {
            BackupDestination(onBack = { navController.navigateUp() })
        }
        composable<CategoriesRoute> {
            CategoryManagementDestination(onBack = { navController.navigateUp() })
        }
        composable<AboutRoute> {
            AboutScreen(
                versionName = BuildConfig.VERSION_NAME,
                onBack = { navController.navigateUp() },
            )
        }
    }
}
