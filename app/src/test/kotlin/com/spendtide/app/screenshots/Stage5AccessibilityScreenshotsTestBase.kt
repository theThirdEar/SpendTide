package com.spendtide.app.screenshots

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import com.github.takahirom.roborazzi.captureRoboImage
import com.spendtide.app.BuildConfig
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
import com.spendtide.app.ui.settings.AboutScreen
import com.spendtide.app.ui.settings.SettingsActions
import com.spendtide.app.ui.settings.SettingsScreen
import com.spendtide.app.ui.stats.StatsActions
import com.spendtide.app.ui.stats.StatsScreen
import com.spendtide.app.ui.theme.SpendTideTheme
import org.junit.Rule
import org.junit.Test
import java.io.File

private const val SCREENSHOT_DIR_PROPERTY = "spendtide.screenshotDir"
private const val ACCESSIBILITY_FONT_SCALE = 2f

internal abstract class Stage5AccessibilityScreenshotsTestBase {
    @get:Rule
    val composeRule = createComposeRule()

    protected abstract val localeFolder: String
    protected abstract val english: Boolean

    private val stage3Fixtures by lazy { Stage3ScreenshotFixtures(english) }
    private val stage4Fixtures by lazy { Stage4ScreenshotFixtures(english) }

    @Test
    fun bills() {
        capture("bills") {
            BillsScreen(state = stage3Fixtures.billsState, actions = BillsActions())
        }
    }

    @Test
    fun editor() {
        capture("editor") {
            RecordEditorScreen(state = stage3Fixtures.editorState, actions = RecordEditorActions())
        }
    }

    @Test
    fun detail() {
        capture("detail") {
            RecordDetailScreen(state = stage3Fixtures.detailState, actions = RecordDetailActions())
        }
    }

    @Test
    fun search() {
        capture("search") {
            SearchScreen(state = stage3Fixtures.searchState, actions = SearchActions())
        }
    }

    @Test
    fun categories() {
        capture("categories") {
            CategoryManagementScreen(
                state = stage4Fixtures.categoryManagementState,
                actions = CategoryManagementActions(),
            )
        }
    }

    @Test
    fun statsMonthExpense() {
        capture("stats-month-expense") {
            StatsScreen(state = stage4Fixtures.statsState, actions = StatsActions())
        }
    }

    @Test
    fun statsHidden() {
        capture("stats-hidden") {
            StatsScreen(state = stage4Fixtures.statsHiddenState, actions = StatsActions())
        }
    }

    @Test
    fun settings() {
        capture("settings") {
            SettingsScreen(state = stage3Fixtures.settingsState, actions = SettingsActions())
        }
    }

    @Test
    fun backupPreview() {
        capture("backup-preview") {
            BackupScreen(state = stage4Fixtures.backupPreviewState, actions = BackupActions())
        }
    }

    @Test
    fun backupIdle() {
        capture("backup-idle") {
            BackupScreen(state = stage4Fixtures.backupIdleState, actions = BackupActions())
        }
    }

    @Test
    fun backupMinePreview() {
        capture("backup-mine-preview") {
            BackupScreen(state = stage4Fixtures.backupMinePreviewState, actions = BackupActions())
        }
    }

    @Test
    fun about() {
        capture("about") {
            AboutScreen(versionName = BuildConfig.VERSION_NAME, onBack = {})
        }
    }

    private fun capture(
        name: String,
        content: @Composable () -> Unit,
    ) {
        composeRule.setContent {
            val currentDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides
                    Density(
                        density = currentDensity.density,
                        fontScale = ACCESSIBILITY_FONT_SCALE,
                    ),
            ) {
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
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage(imagePath(name = name))
    }

    private fun imagePath(name: String): String {
        val root =
            File(
                System.getProperty(SCREENSHOT_DIR_PROPERTY)
                    ?: "build/outputs/roborazzi/stage5-accessibility",
            )
        val directory = File(root, "accessibility/$localeFolder").apply { mkdirs() }
        return File(directory, "$name-light.png").absolutePath
    }
}
