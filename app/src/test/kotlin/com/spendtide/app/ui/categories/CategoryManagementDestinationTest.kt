package com.spendtide.app.ui.categories

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.spendtide.app.domain.backup.LedgerCategory
import com.spendtide.app.domain.category.CategoryType
import com.spendtide.app.testutil.FakeCategoryRepository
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
class CategoryManagementDestinationTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun opensOnRequestedTypeAndDispatchesBack() {
        val repository =
            FakeCategoryRepository(
                listOf(
                    builtin("food", CategoryType.EXPENSE, "CanYin", 0),
                    builtin("salary", CategoryType.INCOME, "XinZi", 1),
                ),
            )
        val viewModel = CategoryManagementViewModel(repository)
        var back = false
        composeRule.setContent {
            SpendTideTheme {
                CategoryManagementDestination(
                    onBack = { back = true },
                    initialType = CategoryType.INCOME,
                    viewModel = viewModel,
                )
            }
        }

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("薪资").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("薪资").assertIsDisplayed()
        composeRule.onNodeWithText("餐饮").assertDoesNotExist()
        composeRule.onNodeWithTag("categories-tab-income").assertIsSelected()

        composeRule.onNodeWithTag("categories-back").performClick()
        assertTrue(back)
    }

    private fun builtin(
        id: String,
        type: CategoryType,
        builtinKey: String,
        sortOrder: Int,
    ): LedgerCategory =
        LedgerCategory(
            id = id,
            type = type,
            iconKey = "other",
            sortOrder = sortOrder,
            isSystem = false,
            builtinKey = builtinKey,
            legacyUniqueName = builtinKey,
        )
}
