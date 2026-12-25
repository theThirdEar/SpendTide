package com.spendtide.app.ui.categories

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.spendtide.app.domain.backup.LedgerCategory
import com.spendtide.app.domain.category.CategoryType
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
class CategoryManagementEnglishTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun builtinNamesLocalizeWhileCustomNamesStayUnchanged() {
        val dining =
            LedgerCategory(
                id = "dining",
                type = CategoryType.EXPENSE,
                iconKey = "food",
                sortOrder = 0,
                isSystem = false,
                builtinKey = "CanYin",
                name = null,
                legacyUniqueName = "CanYin",
            )
        val coffee =
            LedgerCategory(
                id = "coffee",
                type = CategoryType.EXPENSE,
                iconKey = "card",
                sortOrder = 1,
                isSystem = false,
                builtinKey = null,
                name = "Coffee",
            )
        composeRule.setContent {
            SpendTideTheme {
                CategoryManagementScreen(
                    state =
                        CategoryManagementUiState(
                            active = listOf(dining, coffee),
                            isLoading = false,
                        ),
                    actions = CategoryManagementActions(),
                )
            }
        }

        composeRule.onNodeWithText("Dining").assertIsDisplayed()
        composeRule.onNodeWithText("Coffee").assertIsDisplayed()
        composeRule.onNodeWithText("餐饮").assertDoesNotExist()
    }
}
