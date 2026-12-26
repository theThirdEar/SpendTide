package com.spendtide.app.ui.settings

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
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
@Config(qualifiers = "zh-rCN-w360dp-h800dp")
class AboutScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun showsVersionPrivacyAndLicenses() {
        composeRule.setContent {
            SpendTideTheme {
                AboutScreen(versionName = "1.0.0", onBack = {})
            }
        }

        composeRule.onNodeWithText("SpendTide").assertIsDisplayed()
        composeRule.onNodeWithTag("about-version").assertIsDisplayed()
        composeRule.onNodeWithText("版本 1.0.0").assertIsDisplayed()
        composeRule.onNodeWithTag("about-privacy").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("about-license").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("应用图标为自绘原创", substring = true).assertExists()
        composeRule.onNodeWithText("Material Symbols", substring = true).assertExists()
    }

    @Test
    fun backButtonDispatches() {
        var back = false
        composeRule.setContent {
            SpendTideTheme {
                AboutScreen(versionName = "1.0.0", onBack = { back = true })
            }
        }

        composeRule.onNodeWithContentDescription("返回").performClick()
        assertTrue(back)
    }
}
