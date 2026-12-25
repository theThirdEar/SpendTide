package com.spendtide.app.screenshots

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import com.spendtide.app.ui.bills.BillsActions
import com.spendtide.app.ui.bills.BillsScreen
import com.spendtide.app.ui.detail.RecordDetailActions
import com.spendtide.app.ui.detail.RecordDetailScreen
import com.spendtide.app.ui.editor.RecordEditorActions
import com.spendtide.app.ui.editor.RecordEditorScreen
import com.spendtide.app.ui.search.SearchActions
import com.spendtide.app.ui.search.SearchScreen
import com.spendtide.app.ui.settings.SettingsActions
import com.spendtide.app.ui.settings.SettingsScreen
import com.spendtide.app.ui.theme.SpendTideTheme
import org.junit.Rule
import org.junit.Test
import java.io.File

private const val SCREENSHOT_DIR_PROPERTY = "spendtide.screenshotDir"

internal abstract class Stage3ScreenshotTestBase {
    @get:Rule
    val composeRule = createComposeRule()

    protected abstract val localeFolder: String
    protected abstract val english: Boolean

    private val fixtures by lazy { Stage3ScreenshotFixtures(english) }

    @Test
    fun bills() {
        capturePair("bills") {
            BillsScreen(state = fixtures.billsState, actions = BillsActions())
        }
    }

    @Test
    fun editor() {
        capturePair("editor") {
            RecordEditorScreen(state = fixtures.editorState, actions = RecordEditorActions())
        }
    }

    @Test
    fun detail() {
        capturePair("detail") {
            RecordDetailScreen(state = fixtures.detailState, actions = RecordDetailActions())
        }
    }

    @Test
    fun search() {
        capturePair("search") {
            SearchScreen(state = fixtures.searchState, actions = SearchActions())
        }
    }

    @Test
    fun settings() {
        capturePair("settings") {
            SettingsScreen(state = fixtures.settingsState, actions = SettingsActions())
        }
    }

    private fun capturePair(
        name: String,
        content: @Composable () -> Unit,
    ) {
        var dark by mutableStateOf(false)
        composeRule.setContent {
            SpendTideTheme(darkTheme = dark) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    content()
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage(imagePath(name = name, light = true))
        composeRule.runOnIdle { dark = true }
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage(imagePath(name = name, light = false))
    }

    private fun imagePath(
        name: String,
        light: Boolean,
    ): String {
        val root = File(System.getProperty(SCREENSHOT_DIR_PROPERTY) ?: "build/outputs/roborazzi/stage3")
        val directory = File(root, localeFolder).apply { mkdirs() }
        return File(directory, "$name-${if (light) "light" else "dark"}.png").absolutePath
    }
}
