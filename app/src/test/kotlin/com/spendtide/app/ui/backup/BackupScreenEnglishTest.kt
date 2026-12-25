package com.spendtide.app.ui.backup

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import com.spendtide.app.screenshots.Stage4ScreenshotFixtures
import com.spendtide.app.ui.theme.SpendTideTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "en-rUS-w360dp-h800dp")
class BackupScreenEnglishTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun previewLocalizesDomainReasonsAndWarnings() {
        val state = Stage4ScreenshotFixtures(english = true).backupPreviewState
        composeRule.setContent {
            SpendTideTheme {
                BackupScreen(
                    state = state,
                    actions = BackupActions(),
                )
            }
        }

        composeRule
            .onNodeWithText(
                "Category name conflicts with an existing or built-in category",
                substring = true,
            ).performScrollTo()
            .assertExists()
        composeRule
            .onNodeWithText("Category row 4 could not be imported", substring = true)
            .performScrollTo()
            .assertExists()
        composeRule
            .onNodeWithText("Row 2 note was truncated to 200 characters", substring = true)
            .performScrollTo()
            .assertExists()
        composeRule
            .onNodeWithText("Record row 5 could not be imported", substring = true)
            .performScrollTo()
            .assertExists()
        composeRule
            .onNodeWithText(
                "Record row 6 conflicts with existing or file data and was skipped",
                substring = true,
            ).performScrollTo()
            .assertExists()
        composeRule
            .onAllNodesWithText("分类名称与现有或内置分类重复", substring = true)
            .assertCountEquals(0)
        composeRule
            .onAllNodesWithText("amountMinor 超出范围", substring = true)
            .assertCountEquals(0)
    }
}
