package com.spendtide.app.ui.settings

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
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
class AboutScreenEnglishTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun showsEnglishFinalVersionAndIconLicensing() {
        composeRule.setContent {
            SpendTideTheme {
                AboutScreen(versionName = "1.0.0", onBack = {})
            }
        }

        composeRule.onNodeWithText("Version 1.0.0").assertExists()
        composeRule
            .onNodeWithText("The launcher icon is an original design", substring = true)
            .performScrollTo()
            .assertExists()
        composeRule
            .onNodeWithText("Material Symbols", substring = true)
            .assertExists()
    }
}
