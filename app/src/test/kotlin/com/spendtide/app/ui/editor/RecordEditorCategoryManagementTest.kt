package com.spendtide.app.ui.editor

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.lifecycle.SavedStateHandle
import com.spendtide.app.domain.backup.LedgerCategory
import com.spendtide.app.domain.category.CategoryType
import com.spendtide.app.testutil.FakeCategoryRepository
import com.spendtide.app.testutil.FakeRecordRepository
import com.spendtide.app.testutil.FakeUserPreferencesRepository
import com.spendtide.app.ui.categories.CategoryManagementActions
import com.spendtide.app.ui.categories.CategoryManagementScreen
import com.spendtide.app.ui.categories.CategoryManagementViewModel
import com.spendtide.app.ui.theme.SpendTideTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "zh-rCN-w360dp-h800dp")
class RecordEditorCategoryManagementTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val otherExpense =
        category("expense-other", CategoryType.EXPENSE, "Other", "other", 0).copy(isSystem = true)
    private val food = category("food", CategoryType.EXPENSE, "CanYin", "food", 1)
    private val coffee =
        LedgerCategory(
            id = "coffee",
            type = CategoryType.EXPENSE,
            iconKey = "card",
            sortOrder = 2,
            isSystem = false,
            builtinKey = null,
            name = "Coffee",
        )
    private val otherIncome =
        category("income-other", CategoryType.INCOME, "OtherIncome", "other", 16).copy(isSystem = true)
    private val salary = category("salary", CategoryType.INCOME, "XinZi", "salary", 17)
    private val initialCategories = listOf(otherExpense, food, coffee, otherIncome, salary)

    @Test
    fun sheetAddsCategoryAndRenamesBuiltinDefaultWhileKeepingDraft() {
        val repository = FakeCategoryRepository(initialCategories)
        val editorViewModel = createEditorViewModel(repository)
        val categoriesViewModel = CategoryManagementViewModel(repository)
        setEditorContent(editorViewModel, categoriesViewModel)

        composeRule.onNodeWithContentDescription("数字 5").performClick()
        composeRule.onNodeWithTag("editor-note").performClick()
        composeRule.onNodeWithTag("editor-note-input").performTextInput("午餐")
        composeRule.onNodeWithTag("editor-note-confirm").performClick()
        composeRule.onNodeWithTag("editor-category-coffee").performClick()
        composeRule.onNodeWithTag("editor-amount").assertTextEquals("¥5")
        composeRule.onNodeWithTag("editor-category-coffee").assertIsSelected()

        composeRule.onNodeWithTag("editor-manage-categories").performClick()
        waitForText("分类管理")
        waitForTag("categories-row-food")

        composeRule.onNodeWithTag("categories-add").performClick()
        composeRule.onNodeWithTag("categories-name-input").performTextReplacement("Tea")
        composeRule.onNodeWithTag("categories-name-save").performClick()
        waitUntilCondition { repository.categories.value.any { it.name == "Tea" } }
        waitForTag("categories-row-fake-custom-1")

        composeRule.onNodeWithTag("categories-more-food").performClick()
        composeRule.onNodeWithText("重命名").performClick()
        composeRule.onNodeWithTag("categories-name-input").performTextReplacement("美食")
        composeRule.onNodeWithTag("categories-name-save").performClick()
        waitUntilCondition {
            repository.categories.value
                .first { it.id == "food" }
                .name == "美食"
        }
        waitForText("美食")

        composeRule.onNodeWithTag("categories-back").performClick()
        waitUntilCondition {
            composeRule.onAllNodesWithText("分类管理").fetchSemanticsNodes().isEmpty()
        }
        composeRule.onNodeWithTag("editor-category-coffee").assertIsSelected()
        composeRule.onNodeWithTag("editor-amount").assertTextEquals("¥5")
        composeRule.onNodeWithTag("editor-note").assertIsDisplayed()
        composeRule.onNodeWithText("午餐").assertIsDisplayed()
        composeRule.onNodeWithText("Tea").assertIsDisplayed()
        composeRule.onNodeWithText("美食").assertIsDisplayed()
    }

    @Test
    fun archivingSelectedCategoryFromSheetFallsBackAndKeepsDraftSaveable() {
        val repository = FakeCategoryRepository(initialCategories)
        val records = FakeRecordRepository()
        val preferences = FakeUserPreferencesRepository()
        val editorViewModel = createEditorViewModel(repository, records, preferences)
        val categoriesViewModel = CategoryManagementViewModel(repository)
        setEditorContent(editorViewModel, categoriesViewModel)

        composeRule.onNodeWithContentDescription("数字 7").performClick()
        composeRule.onNodeWithTag("editor-note").performClick()
        composeRule.onNodeWithTag("editor-note-input").performTextInput("咖啡")
        composeRule.onNodeWithTag("editor-note-confirm").performClick()
        composeRule.onNodeWithTag("editor-category-coffee").performClick()

        composeRule.onNodeWithTag("editor-manage-categories").performClick()
        waitForTag("categories-row-coffee")
        composeRule.onNodeWithTag("categories-more-coffee").performClick()
        composeRule.onNodeWithText("归档").performClick()
        waitUntilCondition {
            categoriesViewModel.uiState.value.archived
                .any { it.id == "coffee" }
        }
        waitForText("已归档（1）")

        composeRule.onNodeWithTag("categories-back").performClick()
        waitUntilCondition {
            composeRule.onAllNodesWithText("分类管理").fetchSemanticsNodes().isEmpty()
        }
        waitUntilCondition {
            composeRule.onAllNodesWithTag("editor-category-coffee").fetchSemanticsNodes().isEmpty()
        }
        composeRule.onNodeWithTag("editor-category-expense-other").assertIsSelected()
        composeRule.onNodeWithTag("editor-category-notice").assertIsDisplayed()
        composeRule.onNodeWithText("原分类已不可用，已切换到其他分类").assertIsDisplayed()
        composeRule.onNodeWithTag("editor-amount").assertTextEquals("¥7")
        composeRule.onNodeWithText("咖啡").assertIsDisplayed()

        composeRule.onNodeWithContentDescription("保存").performClick()
        waitUntilCondition { runBlocking { records.getAll() }.size == 1 }
        val saved = runBlocking { records.getAll() }.single()
        assertEquals(otherExpense.id, saved.categoryId)
        assertEquals(700L, saved.amountMinor)
        assertEquals("咖啡", saved.note)
        assertEquals(otherExpense.id, runBlocking { preferences.current() }.lastExpenseCategoryId)
    }

    @Test
    fun incomeCategoryCreatedInSheetDoesNotLeakIntoExpenseEditor() {
        val repository = FakeCategoryRepository(initialCategories)
        val editorViewModel = createEditorViewModel(repository)
        val categoriesViewModel = CategoryManagementViewModel(repository)
        setEditorContent(editorViewModel, categoriesViewModel)

        composeRule.onNodeWithTag("editor-manage-categories").performClick()
        waitForTag("categories-row-food")
        composeRule.onNodeWithTag("categories-tab-income").performClick()
        waitUntilCondition { categoriesViewModel.uiState.value.selectedType == CategoryType.INCOME }
        waitForTag("categories-row-salary")
        composeRule.onNodeWithTag("categories-add").performClick()
        composeRule.onNodeWithTag("categories-name-input").performTextReplacement("奖金")
        composeRule.onNodeWithTag("categories-name-save").performClick()
        waitUntilCondition { repository.categories.value.any { it.name == "奖金" } }
        waitForTag("categories-row-fake-custom-1")

        composeRule.onNodeWithTag("categories-back").performClick()
        waitUntilCondition {
            composeRule.onAllNodesWithText("分类管理").fetchSemanticsNodes().isEmpty()
        }
        composeRule.waitForIdle()

        assertEquals(CategoryType.EXPENSE, editorViewModel.uiState.value.type)
        assertFalse(
            editorViewModel.uiState.value.categories
                .any { it.name == "奖金" },
        )
        composeRule.onNodeWithTag("editor-category-fake-custom-1").assertDoesNotExist()

        composeRule.onNodeWithText("收入").performClick()
        waitUntilCondition { editorViewModel.uiState.value.type == CategoryType.INCOME }
        waitForTag("editor-category-fake-custom-1")
    }

    private fun setEditorContent(
        editorViewModel: RecordEditorViewModel,
        categoriesViewModel: CategoryManagementViewModel,
    ) {
        composeRule.setContent {
            SpendTideTheme {
                val editorState by editorViewModel.uiState.collectAsState()
                val categoriesState by categoriesViewModel.uiState.collectAsState()
                RecordEditorScreen(
                    state = editorState,
                    actions =
                        RecordEditorActions(
                            onTypeSelected = editorViewModel::onTypeSelected,
                            onKeypadKey = editorViewModel::onKeypadKey,
                            onCategorySelected = editorViewModel::onCategorySelected,
                            onDateTimeSelected = editorViewModel::onDateTimeSelected,
                            onNoteChanged = editorViewModel::onNoteChanged,
                            onSave = editorViewModel::save,
                        ),
                    categoryManagementContent = { onClose ->
                        CategoryManagementScreen(
                            state = categoriesState,
                            actions =
                                CategoryManagementActions(
                                    onBack = onClose,
                                    onSelectType = categoriesViewModel::selectType,
                                    onMoveUp = categoriesViewModel::moveUp,
                                    onMoveDown = categoriesViewModel::moveDown,
                                    onMoveTo = categoriesViewModel::moveTo,
                                    onCreate = categoriesViewModel::create,
                                    onRename = categoriesViewModel::rename,
                                    onIconChanged = categoriesViewModel::changeIcon,
                                    onArchive = categoriesViewModel::archive,
                                    onRestore = categoriesViewModel::restore,
                                    onDelete = categoriesViewModel::delete,
                                    onDismissError = categoriesViewModel::dismissError,
                                ),
                        )
                    },
                )
            }
        }
    }

    private fun waitForText(text: String) {
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun waitForTag(tag: String) {
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun waitUntilCondition(condition: () -> Boolean) {
        composeRule.waitUntil(timeoutMillis = 5_000) { condition() }
    }

    private fun createEditorViewModel(
        repository: FakeCategoryRepository,
        records: FakeRecordRepository =
            FakeRecordRepository(
                categoryType = { id ->
                    repository.categories.value
                        .first { it.id == id }
                        .type
                },
            ),
        preferences: FakeUserPreferencesRepository = FakeUserPreferencesRepository(),
    ): RecordEditorViewModel =
        RecordEditorViewModel(
            recordRepository = records,
            categoryRepository = repository,
            userPreferencesRepository = preferences,
            clock = Clock.fixed(Instant.parse("2026-12-25T04:00:00Z"), ZoneOffset.UTC),
            zone = ZoneId.of("Asia/Shanghai"),
            savedStateHandle = SavedStateHandle(),
        )

    private fun category(
        id: String,
        type: CategoryType,
        builtinKey: String,
        iconKey: String,
        sortOrder: Int,
    ): LedgerCategory =
        LedgerCategory(
            id = id,
            type = type,
            iconKey = iconKey,
            sortOrder = sortOrder,
            isSystem = false,
            builtinKey = builtinKey,
            legacyUniqueName = builtinKey,
        )
}
