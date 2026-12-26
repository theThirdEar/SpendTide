package com.spendtide.app.ui.search

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import com.spendtide.app.core.Money
import com.spendtide.app.domain.category.CategoryType
import com.spendtide.app.testutil.ledgerCategory
import com.spendtide.app.testutil.ledgerRecord
import com.spendtide.app.ui.bills.DeletedRecordSnapshot
import com.spendtide.app.ui.bills.RecordActionEvent
import com.spendtide.app.ui.theme.SpendTideTheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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
class SearchScreenTest {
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
            id = "lunch",
            categoryId = food.id,
            type = CategoryType.EXPENSE,
            amountMinor = 1_234,
            occurredAt = "2026-12-25T04:00:00Z",
        ).copy(note = "午餐")
    private val baseState =
        SearchUiState(
            query = "",
            submittedQuery = null,
            results = emptyList(),
            categories = mapOf(food.id to food),
            recentSearches = listOf("午餐", "咖啡"),
            isLoading = false,
            isSearching = false,
            zone = ZoneOffset.UTC,
        )
    private val resultState =
        baseState.copy(
            query = "午餐",
            submittedQuery = "午餐",
            results = listOf(record),
        )

    @Test
    fun showsRecentSearchesAndDispatchesHistoryActions() {
        var selected: String? = null
        var removed: String? = null
        var cleared = false
        setContent(
            state = baseState,
            actions =
                SearchActions(
                    onSelectRecent = { query -> selected = query },
                    onRemoveRecent = { query -> removed = query },
                    onClearRecentSearches = { cleared = true },
                ),
        )

        composeRule.onNodeWithText("最近搜索").assertIsDisplayed()
        composeRule.onNodeWithText("午餐").assertIsDisplayed()
        composeRule.onNodeWithText("咖啡").assertIsDisplayed()
        composeRule.onNodeWithText("咖啡").performClick()
        composeRule.onNodeWithTag("search-history-remove-午餐", useUnmergedTree = true).performClick()
        composeRule.onNodeWithTag("search-clear-history").performClick()

        assertEquals("咖啡", selected)
        assertEquals("午餐", removed)
        assertTrue(cleared)
    }

    @Test
    fun searchFieldDispatchesQueryAndImeSearch() {
        var state by mutableStateOf(baseState)
        var searched = false
        composeRule.setContent {
            SpendTideTheme {
                SearchScreen(
                    state = state,
                    actions =
                        SearchActions(
                            onQueryChanged = { query -> state = state.copy(query = query) },
                            onSearch = { searched = true },
                        ),
                )
            }
        }

        composeRule.onNodeWithTag("search-input").performTextInput("晚餐")
        composeRule.onNodeWithTag("search-input").assertTextContains("晚餐")
        composeRule.onNodeWithTag("search-input").performImeAction()

        assertTrue(searched)
    }

    @Test
    fun resultsShowRecordAndDispatchOpenRecord() {
        var openedId: String? = null
        setContent(
            state = resultState,
            actions = SearchActions(onOpenRecord = { id -> openedId = id }),
        )

        composeRule.onNodeWithTag("bills-record-lunch").assertIsDisplayed()
        composeRule
            .onNodeWithTag("bills-record-amount-lunch", useUnmergedTree = true)
            .assertTextEquals("−¥12.34")
        composeRule.onNodeWithTag("bills-record-lunch").performClick()

        assertEquals("lunch", openedId)
    }

    @Test
    fun emptyResultsShowMessage() {
        setContent(
            baseState.copy(
                query = "zzz",
                submittedQuery = "zzz",
                results = emptyList(),
            ),
        )

        composeRule.onNodeWithText("没有找到相关账单").assertIsDisplayed()
    }

    @Test
    fun hiddenMoneyMasksResultAmountAndTogglesReveal() {
        var toggled = false
        setContent(
            state = resultState.copy(hideMoney = true),
            actions = SearchActions(onToggleReveal = { toggled = true }),
        )

        composeRule
            .onNodeWithTag("bills-record-amount-lunch", useUnmergedTree = true)
            .assertTextEquals(Money.MASK)
        composeRule.onNodeWithText("−¥12.34").assertDoesNotExist()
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
    fun swipingSearchResultLeftDeletesItWithoutOpeningIt() {
        var deletedId: String? = null
        var openedId: String? = null
        setContent(
            state = resultState,
            actions =
                SearchActions(
                    onOpenRecord = { openedId = it },
                    onDeleteRecord = { deletedId = it },
                ),
        )

        composeRule.onNodeWithTag("bills-record-lunch").performTouchInput { swipeLeft() }
        composeRule.waitForIdle()

        assertEquals("lunch", deletedId)
        assertNull(openedId)
    }

    @Test
    fun longPressSearchResultShowsMarkMenuWithoutOpeningIt() {
        var toggledId: String? = null
        var openedId: String? = null
        setContent(
            state = resultState,
            actions =
                SearchActions(
                    onOpenRecord = { openedId = it },
                    onToggleMarked = { toggledId = it },
                ),
        )

        composeRule.onNodeWithTag("bills-record-lunch").performTouchInput { longClick() }
        composeRule.onNodeWithTag("bills-record-menu-mark-lunch").assertIsDisplayed().performClick()

        assertEquals("lunch", toggledId)
        assertNull(openedId)
        composeRule.onNodeWithTag("bills-record-menu-mark-lunch").assertDoesNotExist()
    }

    @Test
    fun markedSearchResultShowsFlagIconAndExposesCustomActions() {
        setContent(state = resultState.copy(markedRecordIds = setOf("lunch")))

        composeRule.onNodeWithTag("bills-record-marked-lunch", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithContentDescription("已标记", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun deletedSearchResultShowsSnackbarWhoseUndoDispatchesTheSnapshot() {
        val snapshot = DeletedRecordSnapshot(record = record, wasMarked = true)
        var undone: DeletedRecordSnapshot? = null
        setContent(
            state = resultState,
            actions = SearchActions(onUndoDelete = { undone = it }),
            events = flowOf(RecordActionEvent.RecordDeleted(snapshot)),
        )

        composeRule.onNodeWithText("已删除这笔账单").assertIsDisplayed()
        assertNull(undone)
        composeRule.onNodeWithText("撤销").performClick()
        composeRule.waitForIdle()

        assertEquals(snapshot, undone)
    }

    private fun setContent(
        state: SearchUiState,
        actions: SearchActions = SearchActions(),
        events: Flow<RecordActionEvent> = emptyFlow(),
    ) {
        composeRule.setContent {
            SpendTideTheme {
                SearchScreen(state = state, actions = actions, events = events)
            }
        }
    }
}
