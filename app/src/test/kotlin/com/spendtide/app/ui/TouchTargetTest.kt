package com.spendtide.app.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import com.spendtide.app.screenshots.Stage3ScreenshotFixtures
import com.spendtide.app.screenshots.Stage4ScreenshotFixtures
import com.spendtide.app.ui.backup.BackupActions
import com.spendtide.app.ui.backup.BackupScreen
import com.spendtide.app.ui.bills.BillsActions
import com.spendtide.app.ui.bills.BillsScreen
import com.spendtide.app.ui.categories.CategoryManagementActions
import com.spendtide.app.ui.categories.CategoryManagementScreen
import com.spendtide.app.ui.detail.RecordDetailActions
import com.spendtide.app.ui.detail.RecordDetailScreen
import com.spendtide.app.ui.editor.RecordEditorActions
import com.spendtide.app.ui.editor.RecordEditorScreen
import com.spendtide.app.ui.search.SearchActions
import com.spendtide.app.ui.search.SearchScreen
import com.spendtide.app.ui.settings.SettingsActions
import com.spendtide.app.ui.settings.SettingsScreen
import com.spendtide.app.ui.stats.StatsActions
import com.spendtide.app.ui.stats.StatsScreen
import com.spendtide.app.ui.theme.SpendTideTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "zh-rCN-w360dp-h800dp-xhdpi")
class TouchTargetTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val stage3 = Stage3ScreenshotFixtures(english = false)
    private val stage4 = Stage4ScreenshotFixtures(english = false)

    @Test
    fun billsClickablesMeetMinimumTarget() {
        setContent { BillsScreen(state = stage3.billsState, actions = BillsActions()) }
        assertMinimumClickTarget()
    }

    @Test
    fun editorClickablesMeetMinimumTarget() {
        setContent { RecordEditorScreen(state = stage3.editorState, actions = RecordEditorActions()) }
        assertMinimumClickTarget()
    }

    @Test
    fun detailClickablesMeetMinimumTarget() {
        setContent { RecordDetailScreen(state = stage3.detailState, actions = RecordDetailActions()) }
        assertMinimumClickTarget()
    }

    @Test
    fun searchClickablesMeetMinimumTarget() {
        setContent { SearchScreen(state = stage3.searchState, actions = SearchActions()) }
        assertMinimumClickTarget()
    }

    @Test
    fun settingsClickablesMeetMinimumTarget() {
        setContent { SettingsScreen(state = stage3.settingsState, actions = SettingsActions()) }
        assertMinimumClickTarget()
    }

    @Test
    fun categoriesClickablesMeetMinimumTarget() {
        setContent {
            CategoryManagementScreen(
                state = stage4.categoryManagementState,
                actions = CategoryManagementActions(),
            )
        }
        assertMinimumClickTarget()
    }

    @Test
    fun statsClickablesMeetMinimumTarget() {
        setContent { StatsScreen(state = stage4.statsState, actions = StatsActions()) }
        assertMinimumClickTarget()
    }

    @Test
    fun backupClickablesMeetMinimumTarget() {
        setContent {
            BackupScreen(
                state = stage4.backupPreviewState,
                actions = BackupActions(),
            )
        }
        assertMinimumClickTarget()
    }

    private fun setContent(content: @Composable () -> Unit) {
        composeRule.setContent {
            SpendTideTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    content()
                }
            }
        }
    }

    private fun assertMinimumClickTarget() {
        composeRule.waitForIdle()
        val density =
            composeRule
                .onRoot()
                .fetchSemanticsNode()
                .layoutInfo.density
        val minimumPx = with(density) { 48.dp.toPx() }
        val offenders =
            composeRule
                .onAllNodes(hasClickAction(), useUnmergedTree = true)
                .fetchSemanticsNodes()
                .filter { node ->
                    val bounds = node.touchBoundsInRoot
                    (bounds.width > 0f && bounds.height > 0f) &&
                        (bounds.width + 0.5f < minimumPx || bounds.height + 0.5f < minimumPx)
                }

        assertTrue(
            "Clickable nodes smaller than 48dp: " +
                offenders.joinToString { node -> node.touchBoundsInRoot.toString() },
            offenders.isEmpty(),
        )
    }
}
