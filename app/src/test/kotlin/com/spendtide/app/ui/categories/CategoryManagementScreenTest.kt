package com.spendtide.app.ui.categories

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import com.spendtide.app.domain.backup.LedgerCategory
import com.spendtide.app.domain.category.CategoryType
import com.spendtide.app.ui.theme.SpendTideTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.Instant

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "zh-rCN-w360dp-h800dp")
class CategoryManagementScreenTest {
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
    private val coffee =
        LedgerCategory(
            id = "coffee",
            type = CategoryType.EXPENSE,
            iconKey = "card",
            sortOrder = 1,
            isSystem = false,
            builtinKey = null,
            name = "Coffee",
        )
    private val archived =
        coffee.copy(id = "archived", name = "Old", archivedAt = Instant.parse("2026-12-20T00:00:00Z"))
    private val baseState =
        CategoryManagementUiState(
            selectedType = CategoryType.EXPENSE,
            active = listOf(food, coffee),
            archived = listOf(archived),
            isLoading = false,
        )

    @Test
    fun showsLocalizedBuiltinAndCustomNamesAndSwitchesType() {
        var selected: CategoryType? = null
        setContent(actions = CategoryManagementActions(onSelectType = { selected = it }))

        composeRule.onNodeWithText("分类管理").assertIsDisplayed()
        composeRule.onNodeWithText("餐饮").assertIsDisplayed()
        composeRule.onNodeWithText("Coffee").assertIsDisplayed()
        composeRule.onNodeWithTag("categories-tab-income").performClick()
        assertEquals(CategoryType.INCOME, selected)
    }

    @Test
    fun upDownButtonsDispatchAndRespectBoundaries() {
        var upId: String? = null
        var downId: String? = null
        setContent(
            actions =
                CategoryManagementActions(
                    onMoveUp = { upId = it },
                    onMoveDown = { downId = it },
                ),
        )

        composeRule.onNodeWithTag("categories-up-food").assertIsNotEnabled()
        composeRule.onNodeWithTag("categories-down-food").performClick()
        composeRule.onNodeWithTag("categories-up-coffee").performClick()
        composeRule.onNodeWithTag("categories-down-coffee").assertIsNotEnabled()

        assertEquals("food", downId)
        assertEquals("coffee", upId)
    }

    @Test
    fun archiveAndDeleteMenuActionsDispatch() {
        var archivedId: String? = null
        var deletedId: String? = null
        setContent(
            actions =
                CategoryManagementActions(
                    onArchive = { archivedId = it },
                    onDelete = { deletedId = it },
                ),
        )

        composeRule.onNodeWithTag("categories-more-coffee").performClick()
        composeRule.onNodeWithText("归档").performClick()
        assertEquals("coffee", archivedId)

        composeRule.onNodeWithTag("categories-more-coffee").performClick()
        composeRule.onNodeWithText("删除").performClick()
        composeRule.onNodeWithText("删除分类？").assertIsDisplayed()
        composeRule.onNodeWithTag("categories-delete-confirm").performClick()
        assertEquals("coffee", deletedId)
    }

    @Test
    fun createDialogDispatchesTrimmedName() {
        var created: String? = null
        setContent(actions = CategoryManagementActions(onCreate = { created = it }))

        composeRule.onNodeWithTag("categories-add").performClick()
        composeRule.onNodeWithTag("categories-name-input").performTextReplacement("  咖啡  ")
        composeRule.onNodeWithTag("categories-name-save").performClick()

        assertEquals("咖啡", created)
    }

    @Test
    fun builtinResetNameDispatchesNull() {
        var renamedId: String? = null
        var renamedTo: String? = "not-called"
        setContent(
            state = baseState.copy(active = listOf(food.copy(name = "Eating"), coffee)),
            actions =
                CategoryManagementActions(
                    onRename = { id, name ->
                        renamedId = id
                        renamedTo = name
                    },
                ),
        )

        composeRule.onNodeWithTag("categories-more-food").performClick()
        composeRule.onNodeWithText("恢复默认名称").performClick()

        assertEquals("food", renamedId)
        assertEquals(null, renamedTo)
    }

    @Test
    fun builtinRenameAndIconChangeDispatchFromRowMenu() {
        var renamedId: String? = null
        var renamedTo: String? = null
        var iconId: String? = null
        var iconKey: String? = null
        setContent(
            actions =
                CategoryManagementActions(
                    onRename = { id, name ->
                        renamedId = id
                        renamedTo = name
                    },
                    onIconChanged = { id, key ->
                        iconId = id
                        iconKey = key
                    },
                ),
        )

        composeRule.onNodeWithTag("categories-more-food").performClick()
        composeRule.onNodeWithText("重命名").performClick()
        composeRule.onNodeWithTag("categories-name-input").performTextReplacement("美食")
        composeRule.onNodeWithTag("categories-name-save").performClick()
        assertEquals("food", renamedId)
        assertEquals("美食", renamedTo)

        composeRule.onNodeWithTag("categories-more-food").performClick()
        composeRule.onNodeWithText("更换图标").performClick()
        composeRule.onNodeWithTag("category-icon-card").performClick()
        assertEquals("food", iconId)
        assertEquals("card", iconKey)
    }

    @Test
    fun errorBannerShowsLocalizedMessageAndDismisses() {
        var dismissed = false
        setContent(
            state = baseState.copy(error = CategoryManagementError.NAME_CONFLICT),
            actions = CategoryManagementActions(onDismissError = { dismissed = true }),
        )

        composeRule.onNodeWithTag("categories-error").assertIsDisplayed()
        composeRule.onNodeWithText("同类型中已有同名分类").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("关闭").performClick()
        assertTrue(dismissed)
    }

    @Test
    fun longPressDragDispatchesMoveTo() {
        var movedId: String? = null
        var targetIndex: Int? = null
        setContent(
            actions =
                CategoryManagementActions(
                    onMoveTo = { id, target ->
                        movedId = id
                        targetIndex = target
                    },
                ),
        )
        val rowHeight =
            composeRule
                .onNodeWithTag("categories-row-food")
                .fetchSemanticsNode()
                .size.height

        composeRule.onNodeWithTag("categories-row-food").performTouchInput {
            down(center)
            advanceEventTime(1_000L)
            moveBy(Offset(0f, rowHeight * 1.1f))
            up()
        }

        assertEquals("food", movedId)
        assertEquals(1, targetIndex)
    }

    private fun setContent(
        state: CategoryManagementUiState = baseState,
        actions: CategoryManagementActions = CategoryManagementActions(),
    ) {
        composeRule.setContent {
            SpendTideTheme {
                CategoryManagementScreen(state = state, actions = actions)
            }
        }
    }
}
