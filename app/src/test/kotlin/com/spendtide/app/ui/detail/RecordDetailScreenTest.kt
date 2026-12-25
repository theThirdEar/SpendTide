package com.spendtide.app.ui.detail

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.spendtide.app.core.Money
import com.spendtide.app.domain.backup.LedgerCategory
import com.spendtide.app.domain.backup.LedgerRecord
import com.spendtide.app.domain.category.CategoryType
import com.spendtide.app.testutil.ledgerCategory
import com.spendtide.app.testutil.ledgerRecord
import com.spendtide.app.ui.theme.SpendTideTheme
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.ZoneOffset

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "zh-rCN-w360dp-h800dp")
class RecordDetailScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val food =
        ledgerCategory(
            id = "food",
            type = CategoryType.EXPENSE,
            builtinKey = "CanYin",
            iconKey = "food",
            sortOrder = 1,
        )
    private val record =
        ledgerRecord(
            id = "record-1",
            categoryId = food.id,
            type = CategoryType.EXPENSE,
            amountMinor = 1_234,
            occurredAt = "2026-12-25T04:00:00Z",
        ).copy(note = "午餐")
    private val baseState =
        RecordDetailUiState(
            record = record,
            category = food,
            isLoading = false,
            hideMoney = false,
            revealMoney = false,
            zone = ZoneOffset.UTC,
        )

    @Test
    fun showsRecordDetailsAndActions() {
        setContent(baseState)

        composeRule.onNodeWithText("账单详情").assertIsDisplayed()
        composeRule.onNodeWithTag("detail-amount").assertTextEquals("−¥12.34")
        composeRule.onNodeWithText("支出").assertIsDisplayed()
        composeRule.onNodeWithTag("detail-category").assertIsDisplayed()
        composeRule.onNodeWithText("餐饮").assertIsDisplayed()
        composeRule.onNodeWithTag("detail-date-time").assertIsDisplayed()
        composeRule.onNodeWithTag("detail-note").assertIsDisplayed()
        composeRule.onNodeWithText("午餐").assertIsDisplayed()
        composeRule.onNodeWithTag("detail-edit").assertIsDisplayed()
        composeRule.onNodeWithTag("detail-delete").assertIsDisplayed()
    }

    @Test
    fun editDispatchesAction() {
        var edited = false
        setContent(baseState, RecordDetailActions(onEdit = { edited = true }))

        composeRule.onNodeWithTag("detail-edit").performClick()

        assertTrue(edited)
    }

    @Test
    fun deleteRequiresConfirmation() {
        var deleted = false
        setContent(baseState, RecordDetailActions(onDelete = { deleted = true }))

        composeRule.onNodeWithTag("detail-delete").performClick()
        composeRule.onNodeWithText("删除这笔账单？").assertIsDisplayed()
        composeRule.onNodeWithTag("detail-delete-cancel").performClick()
        assertFalse(deleted)

        composeRule.onNodeWithTag("detail-delete").performClick()
        composeRule.onNodeWithTag("detail-delete-confirm").performClick()
        assertTrue(deleted)
    }

    @Test
    fun hideMoneyMasksAmountAndTogglesReveal() {
        var toggled = false
        setContent(
            baseState.copy(hideMoney = true),
            RecordDetailActions(onToggleReveal = { toggled = true }),
        )

        composeRule.onNodeWithTag("detail-amount").assertTextEquals(Money.MASK)
        composeRule.onNodeWithText("¥12.34").assertDoesNotExist()
        assertTrue(
            composeRule
                .onAllNodesWithContentDescription("金额已隐藏")
                .fetchSemanticsNodes()
                .isNotEmpty(),
        )
        composeRule.onNodeWithContentDescription("显示金额").assertIsDisplayed().performClick()
        assertTrue(toggled)
    }

    @Test
    fun missingRecordShowsMessageWithoutActions() {
        setContent(
            baseState.copy(
                record = null,
                category = null,
            ),
        )

        composeRule.onNodeWithText("记录不存在或已删除").assertIsDisplayed()
        composeRule.onNodeWithTag("detail-edit").assertDoesNotExist()
        composeRule.onNodeWithTag("detail-delete").assertDoesNotExist()
    }

    @Test
    fun deleteFailureIsShown() {
        setContent(baseState.copy(deleteFailed = true))

        composeRule.onNodeWithText("删除失败，请重试").assertIsDisplayed()
    }

    private fun setContent(
        state: RecordDetailUiState,
        actions: RecordDetailActions = RecordDetailActions(),
    ) {
        composeRule.setContent {
            SpendTideTheme {
                RecordDetailScreen(state = state, actions = actions)
            }
        }
    }
}
