package com.spendtide.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "zh-rCN-w360dp-h800dp")
class AppNavigationTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun settingsRoutesAndAboutVersionAreWiredThroughTheApp() {
        composeRule.onNodeWithText("设置").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("分类管理").performScrollTo().performClick()
        composeRule.onNodeWithText("分类管理").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("返回").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("导入与导出").performScrollTo().performClick()
        composeRule.onNodeWithText("导入与导出").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("返回").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("关于 SpendTide").performScrollTo().performClick()
        composeRule.onNodeWithText("版本 1.0.0").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("返回").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("导入与导出").performScrollTo().assertIsDisplayed()
    }
}
