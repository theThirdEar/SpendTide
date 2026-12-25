package com.spendtide.app.ui.editor

import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.spendtide.app.ui.navigation.BillsRoute
import com.spendtide.app.ui.navigation.RecordDetailRoute
import com.spendtide.app.ui.navigation.RecordEditorRoute
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class RecordEditorNavigationTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun editorRouteCarriesRecordIdIntoBackStackArguments() {
        composeRule.setContent {
            val navController = rememberNavController()
            NavHost(
                navController = navController,
                startDestination = BillsRoute,
            ) {
                composable<BillsRoute> {
                    LaunchedEffect(Unit) {
                        navController.navigate(RecordEditorRoute(recordId = "record-1"))
                    }
                }
                composable<RecordEditorRoute> { entry ->
                    Text(entry.arguments?.getString("recordId") ?: "missing")
                }
            }
        }

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("record-1").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("record-1").assertExists()
    }

    @Test
    fun detailRouteCarriesRecordIdIntoTypedRoute() {
        composeRule.setContent {
            val navController = rememberNavController()
            NavHost(
                navController = navController,
                startDestination = BillsRoute,
            ) {
                composable<BillsRoute> {
                    LaunchedEffect(Unit) {
                        navController.navigate(RecordDetailRoute(recordId = "record-2"))
                    }
                }
                composable<RecordDetailRoute> { entry ->
                    Text(entry.toRoute<RecordDetailRoute>().recordId)
                }
            }
        }

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("record-2").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("record-2").assertExists()
    }
}
