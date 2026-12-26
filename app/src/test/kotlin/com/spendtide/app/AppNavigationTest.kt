package com.spendtide.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.spendtide.app.domain.category.BuiltinCategoryIds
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

    @Test
    fun addRecordOpensCategoryManagementSheetInPlace() {
        composeRule.onNodeWithTag("bills-add-record").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("editor-manage-categories").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("editor-categories-sheet").assertIsDisplayed()
        composeRule
            .onNodeWithTag("categories-row-${BuiltinCategoryIds.forKey("CanYin")}")
            .assertIsDisplayed()
        composeRule.onNodeWithTag("categories-add").assertIsDisplayed()

        composeRule.onNodeWithTag("categories-back").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("editor-categories-sheet").assertDoesNotExist()
        composeRule.onNodeWithTag("editor-manage-categories").assertIsDisplayed()
    }
}
