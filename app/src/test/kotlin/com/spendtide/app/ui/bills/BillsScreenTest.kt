package com.spendtide.app.ui.bills

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.spendtide.app.core.Money
import com.spendtide.app.domain.bills.BillsDayGroup
import com.spendtide.app.domain.category.CategoryType
import com.spendtide.app.testutil.ledgerCategory
import com.spendtide.app.testutil.ledgerRecord
import com.spendtide.app.ui.theme.SpendTideTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "zh-rCN-w360dp-h800dp")
class BillsScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val food = ledgerCategory("food", CategoryType.EXPENSE, "CanYin", "food", 1)
    private val salary = ledgerCategory("salary", CategoryType.INCOME, "XinZi", "salary", 17)
    private val baseState =
        BillsUiState(
            selectedMonth = YearMonth.of(2026, 12),
            today = LocalDate.of(2026, 12, 24),
            monthIncomeMinor = 100_000,
            monthExpenseMinor = 12_345,
            todayIncomeMinor = 3_000,
            todayExpenseMinor = 1_234,
            budgetRemainingMinor = 87_655,
            categories = mapOf(food.id to food, salary.id to salary),
            dayGroups =
                listOf(
                    BillsDayGroup(
                        date = LocalDate.of(2026, 12, 24),
                        records =
                            listOf(
                                ledgerRecord(
                                    id = "lunch",
                                    categoryId = food.id,
                                    type = CategoryType.EXPENSE,
                                    amountMinor = 1_234,
                                    occurredAt = "2026-12-24T04:00:00Z",
                                ).copy(note = "午餐"),
                            ),
                    ),
                ),
            hideMoney = false,
            revealMoney = false,
            isLoading = false,
            zone = ZoneOffset.UTC,
        )

    @Test
    fun displaysMonthSummaryTodayGroupAndRecord() {
        setContent(baseState)

        composeRule.onNodeWithText("2026年12月").assertIsDisplayed()
        composeRule.onNodeWithTag("bills-month-expense").assertTextEquals("¥123.45")
        composeRule.onNodeWithTag("bills-month-income").assertTextEquals("¥1,000.00")
        composeRule.onNodeWithTag("bills-budget-remaining", useUnmergedTree = true).assertTextEquals("¥876.55")
        composeRule.onNodeWithTag("bills-today-expense").assertTextEquals("¥12.34")
        composeRule.onNodeWithTag("bills-today-income").assertTextEquals("¥30.00")
        composeRule.onNodeWithText("餐饮").assertIsDisplayed()
        composeRule.onNodeWithText("午餐").assertIsDisplayed()
        composeRule.onNodeWithTag("bills-record-amount-lunch", useUnmergedTree = true).assertTextEquals("−¥12.34")
        composeRule.onNodeWithText("04:00", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithText("记一笔", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithContentDescription("搜索").assertIsDisplayed()
    }

    @Test
    fun buttonsInvokeNavigationCallbacks() {
        var add = false
        var search = false
        var previous = false
        var next = false
        var settings = false
        setContent(
            state = baseState.copy(budgetRemainingMinor = null),
            actions =
                BillsActions(
                    onAddRecord = { add = true },
                    onSearch = { search = true },
                    onPreviousMonth = { previous = true },
                    onNextMonth = { next = true },
                    onOpenSettings = { settings = true },
                ),
        )

        composeRule.onNodeWithTag("bills-add-record").performClick()
        composeRule.onNodeWithContentDescription("搜索").performClick()
        composeRule.onNodeWithContentDescription("上个月").performClick()
        composeRule.onNodeWithContentDescription("下个月").performClick()
        composeRule.onNodeWithText("去设置").performClick()

        assertTrue(add)
        assertTrue(search)
        assertTrue(previous)
        assertTrue(next)
        assertTrue(settings)
    }

    @Test
    fun hideMoneyMasksSummaryAndRowValuesInTextAndSemantics() {
        var revealToggled = false
        setContent(
            state = baseState.copy(hideMoney = true),
            actions = BillsActions(onToggleReveal = { revealToggled = true }),
        )

        composeRule.onNodeWithTag("bills-month-expense").assertTextEquals(Money.MASK)
        composeRule.onNodeWithTag("bills-month-income").assertTextEquals(Money.MASK)
        composeRule.onNodeWithTag("bills-budget-remaining", useUnmergedTree = true).assertTextEquals(Money.MASK)
        composeRule.onNodeWithTag("bills-today-expense").assertTextEquals(Money.MASK)
        composeRule.onNodeWithTag("bills-today-income").assertTextEquals(Money.MASK)
        composeRule.onNodeWithTag("bills-record-amount-lunch", useUnmergedTree = true).assertTextEquals(Money.MASK)
        composeRule.onNodeWithText("¥123.45").assertDoesNotExist()
        assertTrue(
            composeRule.onAllNodesWithContentDescription("金额已隐藏").fetchSemanticsNodes().isNotEmpty(),
        )
        composeRule.onNodeWithContentDescription("显示金额").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("显示金额").performClick()
        assertTrue(revealToggled)
    }

    @Test
    fun unsetBudgetShowsSettingsEntry() {
        var settings = false
        setContent(
            state = baseState.copy(budgetRemainingMinor = null),
            actions = BillsActions(onOpenSettings = { settings = true }),
        )

        composeRule.onNodeWithText("未设置预算").assertIsDisplayed()
        composeRule.onNodeWithText("去设置").performClick()

        assertTrue(settings)
    }

    @Test
    fun budgetEntryOpensSettingsWhenBudgetIsSet() {
        var settings = false
        setContent(
            state = baseState,
            actions = BillsActions(onOpenSettings = { settings = true }),
        )

        composeRule.onNodeWithText("预算剩余").performClick()

        assertTrue(settings)
    }

    @Test
    fun recordRowInvokesOpenRecord() {
        var openedId: String? = null
        setContent(
            state = baseState,
            actions = BillsActions(onOpenRecord = { openedId = it }),
        )

        composeRule.onNodeWithTag("bills-record-lunch").performClick()

        assertEquals("lunch", openedId)
    }

    @Test
    @Config(qualifiers = "en-rUS-w360dp-h800dp")
    fun englishLocaleUsesLocalizedCategoryAndMonthLabels() {
        setContent(
            baseState.copy(
                categories =
                    mapOf(
                        food.id to food,
                        salary.id to salary,
                    ),
            ),
        )

        composeRule.onNodeWithText("December 2026").assertIsDisplayed()
        composeRule.onNodeWithText("Dining").assertIsDisplayed()
    }

    private fun setContent(
        state: BillsUiState,
        actions: BillsActions = BillsActions(),
    ) {
        composeRule.setContent {
            SpendTideTheme {
                BillsScreen(
                    state = state,
                    actions = actions,
                )
            }
        }
    }
}
