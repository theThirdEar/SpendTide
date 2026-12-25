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
import com.spendtide.app.BuildConfig
import com.spendtide.app.ui.backup.BackupActions
import com.spendtide.app.ui.backup.BackupScreen
import com.spendtide.app.ui.categories.CategoryManagementActions
import com.spendtide.app.ui.categories.CategoryManagementScreen
import com.spendtide.app.ui.settings.AboutScreen
import com.spendtide.app.ui.stats.StatsActions
import com.spendtide.app.ui.stats.StatsScreen
import com.spendtide.app.ui.theme.SpendTideTheme
import org.junit.Rule
import org.junit.Test
import java.io.File

private const val SCREENSHOT_DIR_PROPERTY = "spendtide.screenshotDir"

internal abstract class Stage4ScreenshotTestBase {
    @get:Rule
    val composeRule = createComposeRule()

    protected abstract val localeFolder: String
    protected abstract val english: Boolean

    private val fixtures by lazy { Stage4ScreenshotFixtures(english) }

    @Test
    fun categories() {
        capturePair("categories") {
            CategoryManagementScreen(
                state = fixtures.categoryManagementState,
                actions = CategoryManagementActions(),
            )
        }
    }

    @Test
    fun statsMonthExpense() {
        capturePair("stats-month-expense") {
            StatsScreen(
                state = fixtures.statsState,
                actions = StatsActions(),
            )
        }
    }

    @Test
    fun statsHidden() {
        capturePair("stats-hidden") {
            StatsScreen(
                state = fixtures.statsHiddenState,
                actions = StatsActions(),
            )
        }
    }

    @Test
    fun about() {
        capturePair("about") {
            AboutScreen(
                versionName = BuildConfig.VERSION_NAME,
                onBack = {},
            )
        }
    }

    @Test
    fun backupIdle() {
        capturePair("backup-idle") {
            BackupScreen(
                state = fixtures.backupIdleState,
                actions = BackupActions(),
            )
        }
    }

    @Test
    fun backupPreview() {
        capturePair("backup-preview") {
            BackupScreen(
                state = fixtures.backupPreviewState,
                actions = BackupActions(),
            )
        }
    }

    @Test
    fun backupMinePreview() {
        capturePair("backup-mine-preview") {
            BackupScreen(
                state = fixtures.backupMinePreviewState,
                actions = BackupActions(),
            )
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
        val root = File(System.getProperty(SCREENSHOT_DIR_PROPERTY) ?: "build/outputs/roborazzi/stage4")
        val directory = File(root, localeFolder).apply { mkdirs() }
        return File(directory, "$name-${if (light) "light" else "dark"}.png").absolutePath
    }
}
