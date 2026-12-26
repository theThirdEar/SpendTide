package com.spendtide.app.ui.editor

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.spendtide.app.core.AmountInput
import com.spendtide.app.core.Money
import com.spendtide.app.domain.category.CategoryType
import com.spendtide.app.testutil.ledgerCategory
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
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "zh-rCN-w360dp-h800dp")
class RecordEditorScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val other =
        ledgerCategory(
            id = "other",
            type = CategoryType.EXPENSE,
            builtinKey = "Other",
            iconKey = "other",
            sortOrder = 0,
        ).copy(isSystem = true)
    private val food =
        ledgerCategory(
            id = "food",
            type = CategoryType.EXPENSE,
            builtinKey = "CanYin",
            iconKey = "food",
            sortOrder = 1,
        )
    private val baseState =
        RecordEditorUiState(
            isEditing = false,
            isLoading = false,
            type = CategoryType.EXPENSE,
            amount = AmountInput("12.34"),
            selectedCategoryId = food.id,
            categories = listOf(other, food),
            occurredAt = Instant.parse("2026-12-25T12:30:00Z"),
            note = "午餐",
            zone = ZoneOffset.UTC,
        )

    @Test
    fun showsEditorContentAndAccessibleKeypad() {
        setContent(baseState)

        composeRule.onNodeWithText("记一笔").assertIsDisplayed()
        composeRule.onNodeWithText("支出").assertIsDisplayed()
        composeRule.onNodeWithText("收入").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("返回").assertIsDisplayed()
        composeRule.onNodeWithTag("editor-category-food").assertIsSelected()
        composeRule.onNodeWithTag("editor-amount").assertTextEquals("¥12.34")
        composeRule.onNodeWithTag("editor-note").assertIsDisplayed()
        composeRule.onNodeWithTag("editor-date-time").assertIsDisplayed()

        listOf(
            "数字 0",
            "数字 1",
            "数字 2",
            "数字 3",
            "数字 4",
            "数字 5",
            "数字 6",
            "数字 7",
            "数字 8",
            "数字 9",
            "小数点",
            "退格",
            "清空金额",
            "保存",
        ).forEach { description ->
            composeRule.onNodeWithContentDescription(description).assertExists()
        }
    }

    @Test
    fun keypadAndSaveDispatchActions() {
        val keys = mutableListOf<RecordEditorKeypadKey>()
        var saved = false
        setContent(
            state = baseState,
            actions =
                RecordEditorActions(
                    onKeypadKey = { key -> keys += key },
                    onSave = { saved = true },
                ),
        )

        composeRule.onNodeWithContentDescription("数字 1").performClick()
        composeRule.onNodeWithContentDescription("小数点").performClick()
        composeRule.onNodeWithContentDescription("退格").performClick()
        composeRule.onNodeWithContentDescription("清空金额").performClick()
        composeRule.onNodeWithContentDescription("保存").performClick()

        assertEquals(
            listOf(
                RecordEditorKeypadKey.Digit('1'),
                RecordEditorKeypadKey.Decimal,
                RecordEditorKeypadKey.Backspace,
                RecordEditorKeypadKey.Clear,
            ),
            keys,
        )
        assertTrue(saved)
    }

    @Test
    fun typeAndCategorySelectionsDispatchActions() {
        var selectedType: CategoryType? = null
        var selectedCategoryId: String? = null
        setContent(
            state = baseState,
            actions =
                RecordEditorActions(
                    onTypeSelected = { type -> selectedType = type },
                    onCategorySelected = { id -> selectedCategoryId = id },
                ),
        )

        composeRule.onNodeWithText("收入").performClick()
        composeRule.onNodeWithTag("editor-category-other").performClick()

        assertEquals(CategoryType.INCOME, selectedType)
        assertEquals(other.id, selectedCategoryId)
    }

    @Test
    fun hideMoneyMasksAmountAndTogglesReveal() {
        var toggled = false
        setContent(
            state = baseState.copy(hideMoney = true),
            actions = RecordEditorActions(onToggleReveal = { toggled = true }),
        )

        composeRule.onNodeWithTag("editor-amount").assertTextEquals(Money.MASK)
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
    fun validationErrorsAreRenderedInline() {
        setContent(
            baseState.copy(
                amount = AmountInput(),
                amountError = RecordEditorError.AMOUNT_INVALID,
                categoryError = RecordEditorError.CATEGORY_REQUIRED,
                noteError = RecordEditorError.NOTE_TOO_LONG,
                timeError = RecordEditorError.TIME_OUT_OF_RANGE,
                saveError = RecordEditorError.SAVE_FAILED,
            ),
        )

        listOf(
            "AMOUNT_INVALID",
            "CATEGORY_REQUIRED",
            "NOTE_TOO_LONG",
            "TIME_OUT_OF_RANGE",
            "SAVE_FAILED",
        ).forEach { name ->
            composeRule.onNodeWithTag("editor-error-$name").assertExists()
        }
    }

    @Test
    fun noteDialogValidatesLimitAndDispatchesReplacement() {
        var editedNote: String? = null
        setContent(
            state = baseState.copy(note = ""),
            actions = RecordEditorActions(onNoteChanged = { note -> editedNote = note }),
        )

        composeRule.onNodeWithTag("editor-note").performClick()
        composeRule.onNodeWithTag("editor-note-input").assertExists()
        composeRule
            .onNodeWithTag("editor-note-input")
            .performTextInput("a".repeat(201))
        composeRule.onNodeWithText("备注最多 200 个字符").assertExists()
        composeRule.onNodeWithTag("editor-note-confirm").assertIsNotEnabled()

        composeRule.onNodeWithTag("editor-note-input").performTextClearance()
        composeRule.onNodeWithTag("editor-note-input").performTextInput("午餐")
        composeRule.onNodeWithTag("editor-note-confirm").assertIsEnabled().performClick()

        assertEquals("午餐", editedNote)
        composeRule.onNodeWithTag("editor-note-input").assertDoesNotExist()
    }

    @Test
    fun dateTimeDialogsDeliverCombinedSelection() {
        var selectedDate: LocalDate? = null
        var selectedTime: LocalTime? = null
        setContent(
            state = baseState,
            actions =
                RecordEditorActions(
                    onDateTimeSelected = { date, time ->
                        selectedDate = date
                        selectedTime = time
                    },
                ),
        )

        composeRule.onNodeWithTag("editor-date-time").performClick()
        composeRule.onNodeWithTag("editor-date-confirm").assertIsEnabled().performClick()
        composeRule.onNodeWithTag("editor-time-confirm").assertIsEnabled().performClick()

        assertEquals(LocalDate.of(2026, 12, 25), selectedDate)
        assertEquals(LocalTime.of(12, 30), selectedTime)
    }

    @Test
    fun loadErrorIsShownInsteadOfForm() {
        setContent(
            baseState.copy(
                loadError = RecordEditorError.RECORD_NOT_FOUND,
                categories = emptyList(),
            ),
        )

        composeRule.onNodeWithText("记录不存在或已删除").assertExists()
        composeRule.onNodeWithTag("editor-amount").assertDoesNotExist()
    }

    @Test
    fun categoryPagerStartsOnThePageOfTheSelectedCategory() {
        val manyCategories =
            (0 until 12).map { index ->
                ledgerCategory(
                    id = "category-$index",
                    type = CategoryType.EXPENSE,
                    builtinKey = "Other",
                    iconKey = "other",
                    sortOrder = index,
                )
            }
        val selected = manyCategories.last()
        setContent(
            baseState.copy(
                categories = manyCategories,
                selectedCategoryId = selected.id,
            ),
        )

        composeRule
            .onNodeWithTag("editor-category-${selected.id}")
            .assertIsSelected()
            .assertIsDisplayed()
    }

    @Test
    fun categoryPagerGrowsAtOnePointThreeFontScale() {
        composeRule.setContent {
            val currentDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides
                    Density(
                        density = currentDensity.density,
                        fontScale = 1.3f,
                    ),
            ) {
                SpendTideTheme {
                    RecordEditorScreen(state = baseState, actions = RecordEditorActions())
                }
            }
        }

        composeRule
            .onNodeWithTag("editor-category-pager")
            .assertHeightIsAtLeast(240.dp)
    }

    @Test
    fun editStateShowsEditTitle() {
        setContent(baseState.copy(isEditing = true))

        composeRule.onNodeWithText("编辑账单").assertIsDisplayed()
    }

    private fun setContent(
        state: RecordEditorUiState,
        actions: RecordEditorActions = RecordEditorActions(),
    ) {
        composeRule.setContent {
            SpendTideTheme {
                RecordEditorScreen(state = state, actions = actions)
            }
        }
    }
}
