package com.spendtide.app.ui.stats

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.spendtide.app.core.Money
import com.spendtide.app.domain.backup.LedgerCategory
import com.spendtide.app.domain.category.CategoryType
import com.spendtide.app.domain.stats.StatsCategorySlice
import com.spendtide.app.domain.stats.StatsInterval
import com.spendtide.app.domain.stats.StatsTrendPoint
import com.spendtide.app.ui.theme.SpendTideTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.YearMonth

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "zh-rCN-w360dp-h800dp")
class StatsScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val food =
        LedgerCategory(
            id = "food",
            type = CategoryType.EXPENSE,
            iconKey = "food",
            sortOrder = 0,
            isSystem = false,
            builtinKey = "CanYin",
            name = null,
            legacyUniqueName = "CanYin",
        )
    private val transport =
        LedgerCategory(
            id = "transport",
            type = CategoryType.EXPENSE,
            iconKey = "transport",
            sortOrder = 1,
            isSystem = false,
            builtinKey = "JiaoTong",
            name = null,
            legacyUniqueName = "JiaoTong",
        )
    private val trend =
        List(31) { index ->
            StatsTrendPoint(
                index = index,
                amountMinor =
                    when (index) {
                        0 -> 3_000L
                        19 -> 1_000L
                        else -> 0L
                    },
            )
        }
    private val baseState =
        StatsUiState(
            interval = StatsInterval.MONTH,
            anchorMonth = YearMonth.of(2026, 12),
            currentMonth = YearMonth.of(2026, 12),
            selectedType = CategoryType.EXPENSE,
            totalMinor = 4_000L,
            recordCount = 3,
            categorySlices =
                listOf(
                    StatsCategorySlice(food.id, 3_000L, 2, 7_500),
                    StatsCategorySlice(transport.id, 1_000L, 1, 2_500),
                ),
            categories = mapOf(food.id to food, transport.id to transport),
            trend = trend,
            hideMoney = false,
            revealMoney = false,
            isLoading = false,
        )

    @Test
    fun displaysSummaryCategoryChartAndTrend() {
        setContent()

        composeRule.onNodeWithText("统计").assertIsDisplayed()
        composeRule.onNodeWithText("总支出").assertIsDisplayed()
        composeRule.onNodeWithTag("stats-total", useUnmergedTree = true).assertTextEquals("¥40.00")
        composeRule.onNodeWithText("共 3 笔").assertIsDisplayed()
        composeRule.onNodeWithText("分类占比").assertIsDisplayed()
        composeRule.onNodeWithTag("stats-donut").assertExists()
        composeRule.onNodeWithText("餐饮").assertIsDisplayed()
        composeRule.onNodeWithText("交通").assertIsDisplayed()
        composeRule.onNodeWithTag("stats-trend-chart").performScrollTo().assertExists()
        composeRule.onNodeWithContentDescription("分类占比", substring = true).assertExists()
    }

    @Test
    fun selectorsAndPeriodNavigationDispatch() {
        var interval: StatsInterval? = null
        var type: CategoryType? = null
        var previous = false
        var next = false
        setContent(
            state = baseState.copy(anchorMonth = YearMonth.of(2026, 11)),
            actions =
                StatsActions(
                    onSelectInterval = { interval = it },
                    onSelectType = { type = it },
                    onPreviousPeriod = { previous = true },
                    onNextPeriod = { next = true },
                ),
        )

        composeRule.onNodeWithTag("stats-interval-year").performClick()
        composeRule.onNodeWithTag("stats-type-income").performClick()
        composeRule.onNodeWithTag("stats-previous").performClick()
        composeRule.onNodeWithTag("stats-next").performClick()

        assertEquals(StatsInterval.YEAR, interval)
        assertEquals(CategoryType.INCOME, type)
        assertTrue(previous)
        assertTrue(next)
    }

    @Test
    fun backToCurrentIsShownForNonCurrentPeriod() {
        var current = false
        setContent(
            state = baseState.copy(anchorMonth = YearMonth.of(2026, 11)),
            actions = StatsActions(onGoToCurrentPeriod = { current = true }),
        )

        composeRule.onNodeWithTag("stats-back-to-current").performScrollTo().performClick()

        assertTrue(current)
    }

    @Test
    fun hiddenMoneyMasksSummaryAndChartsButKeepsCategoryNames() {
        setContent(state = baseState.copy(hideMoney = true))

        composeRule
            .onNodeWithTag("stats-total", useUnmergedTree = true)
            .assertTextEquals(Money.MASK)
        composeRule.onNodeWithContentDescription("金额已隐藏").assertExists()
        composeRule
            .onNodeWithTag("stats-text-summary")
            .assertTextEquals("金额已隐藏，共 3 笔。")
        composeRule.onNodeWithTag("stats-privacy").assertIsDisplayed()
        composeRule.onNodeWithTag("stats-donut").assertDoesNotExist()
        composeRule.onNodeWithTag("stats-trend-chart").assertDoesNotExist()
        composeRule.onNodeWithTag("stats-hidden-categories").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("餐饮").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("交通").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("¥30.00").assertDoesNotExist()
        composeRule.onNodeWithText("75.0%").assertDoesNotExist()
        composeRule.onNodeWithText("总支出").assertIsDisplayed()
    }

    @Test
    fun revealButtonRestoresCharts() {
        var toggled = false
        setContent(
            state = baseState.copy(hideMoney = true, revealMoney = true),
            actions = StatsActions(onToggleReveal = { toggled = true }),
        )

        composeRule.onNodeWithTag("stats-total", useUnmergedTree = true).assertTextEquals("¥40.00")
        composeRule.onNodeWithTag("stats-donut").assertExists()
        composeRule.onNodeWithTag("stats-reveal").performClick()
        assertTrue(toggled)
    }

    private fun setContent(
        state: StatsUiState = baseState,
        actions: StatsActions = StatsActions(),
    ) {
        composeRule.setContent {
            SpendTideTheme {
                StatsScreen(state = state, actions = actions)
            }
        }
    }
}
