package com.spendtide.app.ui.editor

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import app.cash.turbine.test
import com.spendtide.app.domain.backup.LedgerCategory
import com.spendtide.app.domain.backup.LedgerRecord
import com.spendtide.app.domain.category.CategoryType
import com.spendtide.app.domain.preferences.UserPreferences
import com.spendtide.app.testutil.FakeCategoryRepository
import com.spendtide.app.testutil.FakeRecordRepository
import com.spendtide.app.testutil.FakeUserPreferencesRepository
import com.spendtide.app.testutil.MainDispatcherRule
import com.spendtide.app.testutil.ledgerCategory
import com.spendtide.app.testutil.ledgerRecord
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset

class RecordEditorViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val clock = Clock.fixed(Instant.parse("2026-12-25T04:00:00Z"), ZoneOffset.UTC)
    private val zone = ZoneId.of("Asia/Shanghai")
    private val otherExpense =
        ledgerCategory(
            id = "expense-other",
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
    private val otherIncome =
        ledgerCategory(
            id = "income-other",
            type = CategoryType.INCOME,
            builtinKey = "OtherIncome",
            iconKey = "other",
            sortOrder = 16,
        ).copy(isSystem = true)
    private val salary =
        ledgerCategory(
            id = "salary",
            type = CategoryType.INCOME,
            builtinKey = "XinZi",
            iconKey = "salary",
            sortOrder = 17,
        )
    private val allCategories = listOf(otherExpense, food, otherIncome, salary)

    @Test
    fun newRecordSelectsDefaultExpenseCategoryAndUsesClock() {
        val viewModel = createViewModel()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertFalse(state.isEditing)
        assertEquals(CategoryType.EXPENSE, state.type)
        assertEquals("", state.amount.text)
        assertEquals(otherExpense.id, state.selectedCategoryId)
        assertEquals(listOf(otherExpense, food), state.categories)
        assertEquals(clock.instant(), state.occurredAt)
        assertEquals("", state.note)
        assertNull(state.loadError)

        viewModel.viewModelScope.cancel()
    }

    @Test
    fun newRecordUsesRememberedActiveCategory() {
        val preferences =
            FakeUserPreferencesRepository(UserPreferences(lastExpenseCategoryId = food.id))

        val viewModel = createViewModel(preferences = preferences)

        assertEquals(food.id, viewModel.uiState.value.selectedCategoryId)
        viewModel.viewModelScope.cancel()
    }

    @Test
    fun newRecordFallsBackToDefaultWhenRememberedCategoryIsArchived() {
        val archivedFood = food.copy(archivedAt = Instant.parse("2026-12-01T00:00:00Z"))
        val preferences =
            FakeUserPreferencesRepository(UserPreferences(lastExpenseCategoryId = archivedFood.id))

        val viewModel =
            createViewModel(
                categoryRepository = FakeCategoryRepository(listOf(otherExpense, archivedFood, otherIncome, salary)),
                preferences = preferences,
            )

        val state = viewModel.uiState.value
        assertEquals(otherExpense.id, state.selectedCategoryId)
        assertFalse(state.categories.any { it.id == archivedFood.id })
        viewModel.viewModelScope.cancel()
    }

    @Test
    fun typeSwitchSelectsTargetTypeCategoryAndPreservesDraft() {
        val preferences =
            FakeUserPreferencesRepository(
                UserPreferences(
                    lastExpenseCategoryId = food.id,
                    lastIncomeCategoryId = salary.id,
                ),
            )
        val viewModel = createViewModel(preferences = preferences)
        viewModel.appendDigit('1')
        viewModel.appendDecimal()
        viewModel.appendDigit('2')
        viewModel.setNote("lunch")

        viewModel.selectType(CategoryType.INCOME)

        val income = viewModel.uiState.value
        assertEquals(CategoryType.INCOME, income.type)
        assertEquals(listOf(otherIncome, salary), income.categories)
        assertEquals(salary.id, income.selectedCategoryId)
        assertEquals("1.2", income.amount.text)
        assertEquals("lunch", income.note)

        viewModel.selectCategory(food.id)
        assertEquals(salary.id, viewModel.uiState.value.selectedCategoryId)

        viewModel.selectType(CategoryType.EXPENSE)
        val expense = viewModel.uiState.value
        assertEquals(CategoryType.EXPENSE, expense.type)
        assertEquals(food.id, expense.selectedCategoryId)
        assertEquals(listOf(otherExpense, food), expense.categories)
        viewModel.viewModelScope.cancel()
    }

    @Test
    fun keypadOperationsRespectAmountInputRules() {
        val viewModel = createViewModel()

        listOf('1', '2').forEach { digit -> viewModel.appendDigit(digit) }
        viewModel.appendDecimal()
        listOf('3', '4', '5').forEach { digit -> viewModel.appendDigit(digit) }
        assertEquals("12.34", viewModel.uiState.value.amount.text)

        viewModel.backspace()
        assertEquals("12.3", viewModel.uiState.value.amount.text)

        viewModel.clearAmount()
        assertEquals("", viewModel.uiState.value.amount.text)

        viewModel.appendDecimal()
        assertEquals("0.", viewModel.uiState.value.amount.text)
        viewModel.viewModelScope.cancel()
    }

    @Test
    fun dateAndTimeSettersPreserveTheOtherComponent() {
        val viewModel = createViewModel()

        viewModel.setDate(LocalDate.of(2026, 12, 10))
        assertEquals(
            LocalDateTime.of(2026, 12, 10, 12, 0),
            viewModel.uiState.value.occurredAt
                .atZone(zone)
                .toLocalDateTime(),
        )

        viewModel.setTime(LocalTime.of(9, 30))
        assertEquals(
            LocalDateTime.of(2026, 12, 10, 9, 30),
            viewModel.uiState.value.occurredAt
                .atZone(zone)
                .toLocalDateTime(),
        )
        viewModel.viewModelScope.cancel()
    }

    @Test
    fun saveRejectsEmptyAmountAndClearsErrorOnInput() =
        runTest {
            val records = fakeRecordRepository()
            val viewModel = createViewModel(recordRepository = records)

            viewModel.save()

            assertEquals(RecordEditorError.AMOUNT_INVALID, viewModel.uiState.value.amountError)
            assertTrue(records.getAll().isEmpty())

            viewModel.appendDigit('1')
            assertNull(viewModel.uiState.value.amountError)
            viewModel.viewModelScope.cancel()
        }

    @Test
    fun saveRejectsTooLongNoteAndOutOfRangeTime() =
        runTest {
            val records = fakeRecordRepository()
            val viewModel = createViewModel(recordRepository = records)
            viewModel.appendDigit('1')
            viewModel.setNote("\uD83D\uDE00".repeat(201))
            viewModel.setOccurredAt(Instant.parse("1969-12-31T23:59:59Z"))

            viewModel.save()

            val state = viewModel.uiState.value
            assertEquals(RecordEditorError.NOTE_TOO_LONG, state.noteError)
            assertEquals(RecordEditorError.TIME_OUT_OF_RANGE, state.timeError)
            assertTrue(records.getAll().isEmpty())
            viewModel.viewModelScope.cancel()
        }

    @Test
    fun saveRejectsMissingCategory() =
        runTest {
            val records = fakeRecordRepository()
            val viewModel =
                createViewModel(
                    recordRepository = records,
                    categoryRepository = FakeCategoryRepository(listOf(otherIncome, salary)),
                )
            viewModel.appendDigit('1')

            viewModel.save()

            assertEquals(RecordEditorError.CATEGORY_REQUIRED, viewModel.uiState.value.categoryError)
            assertTrue(records.getAll().isEmpty())
            viewModel.viewModelScope.cancel()
        }

    @Test
    fun saveCreatesRecordSetsLastCategoryAndSignalsSaved() =
        runTest {
            val records = fakeRecordRepository()
            val preferences = FakeUserPreferencesRepository()
            val viewModel = createViewModel(recordRepository = records, preferences = preferences)
            viewModel.selectCategory(food.id)
            viewModel.appendDigit('1')
            viewModel.appendDecimal()
            viewModel.appendDigit('2')
            viewModel.appendDigit('3')
            viewModel.setNote("午餐")

            viewModel.events.test {
                viewModel.save()
                assertEquals(RecordEditorEvent.Saved, awaitItem())
                cancelAndIgnoreRemainingEvents()
            }

            val saved = records.getAll().single()
            assertEquals(food.id, saved.categoryId)
            assertEquals(CategoryType.EXPENSE, saved.type)
            assertEquals(123L, saved.amountMinor)
            assertEquals("午餐", saved.note)
            assertEquals(clock.instant(), saved.occurredAt)
            assertEquals(food.id, preferences.current().lastExpenseCategoryId)
            assertFalse(viewModel.uiState.value.isSaving)
            viewModel.viewModelScope.cancel()
        }

    @Test
    fun editingLoadsExistingRecord() {
        val record =
            ledgerRecord(
                id = "record-1",
                categoryId = food.id,
                type = CategoryType.EXPENSE,
                amountMinor = 1_234,
                occurredAt = "2026-12-20T10:00:00Z",
            ).copy(note = "旧备注")
        val viewModel =
            createViewModel(
                recordRepository = fakeRecordRepository(listOf(record)),
                savedState = SavedStateHandle(mapOf(RecordEditorViewModel.RECORD_ID_KEY to record.id)),
            )

        val state = viewModel.uiState.value
        assertTrue(state.isEditing)
        assertEquals(CategoryType.EXPENSE, state.type)
        assertEquals(food.id, state.selectedCategoryId)
        assertEquals("12.34", state.amount.text)
        assertEquals("旧备注", state.note)
        assertEquals(record.occurredAt, state.occurredAt)
        viewModel.viewModelScope.cancel()
    }

    @Test
    fun editingKeepsArchivedOriginalCategoryAvailableAndSelected() {
        val archivedFood = food.copy(archivedAt = Instant.parse("2026-12-01T00:00:00Z"))
        val record =
            ledgerRecord(
                id = "record-archived",
                categoryId = archivedFood.id,
                type = CategoryType.EXPENSE,
                amountMinor = 500,
                occurredAt = "2026-12-20T10:00:00Z",
            )
        val viewModel =
            createViewModel(
                recordRepository = fakeRecordRepository(listOf(record)),
                categoryRepository =
                    FakeCategoryRepository(listOf(otherExpense, archivedFood, otherIncome, salary)),
                savedState = SavedStateHandle(mapOf(RecordEditorViewModel.RECORD_ID_KEY to record.id)),
            )

        val state = viewModel.uiState.value
        assertEquals(archivedFood.id, state.selectedCategoryId)
        assertTrue(state.categories.any { it.id == archivedFood.id })
        viewModel.viewModelScope.cancel()
    }

    @Test
    fun saveUpdatesExistingRecordIncludingTypeSwitch() =
        runTest {
            val record =
                ledgerRecord(
                    id = "record-2",
                    categoryId = food.id,
                    type = CategoryType.EXPENSE,
                    amountMinor = 2_500,
                    occurredAt = "2026-12-20T10:00:00Z",
                )
            val records = fakeRecordRepository(listOf(record))
            val preferences = FakeUserPreferencesRepository()
            val viewModel =
                createViewModel(
                    recordRepository = records,
                    preferences = preferences,
                    savedState = SavedStateHandle(mapOf(RecordEditorViewModel.RECORD_ID_KEY to record.id)),
                )
            viewModel.selectType(CategoryType.INCOME)
            viewModel.selectCategory(salary.id)
            viewModel.setNote("改")

            viewModel.events.test {
                viewModel.save()
                assertEquals(RecordEditorEvent.Saved, awaitItem())
                cancelAndIgnoreRemainingEvents()
            }

            val updated = records.getAll().single()
            assertEquals(record.id, updated.id)
            assertEquals(salary.id, updated.categoryId)
            assertEquals(CategoryType.INCOME, updated.type)
            assertEquals("改", updated.note)
            assertEquals(2_500L, updated.amountMinor)
            assertEquals(record.occurredAt, updated.occurredAt)
            assertEquals(salary.id, preferences.current().lastIncomeCategoryId)
            viewModel.viewModelScope.cancel()
        }

    @Test
    fun missingRecordShowsNotFoundError() {
        val viewModel =
            createViewModel(
                savedState = SavedStateHandle(mapOf(RecordEditorViewModel.RECORD_ID_KEY to "missing")),
            )

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertEquals(RecordEditorError.RECORD_NOT_FOUND, state.loadError)
        viewModel.viewModelScope.cancel()
    }

    @Test
    fun draftIsPersistedAndRestoredFromSavedState() {
        val savedState = SavedStateHandle()
        val viewModel = createViewModel(savedState = savedState)
        viewModel.appendDigit('5')
        viewModel.appendDecimal()
        viewModel.appendDigit('6')
        viewModel.setNote("draft")
        viewModel.setDate(LocalDate.of(2026, 12, 10))
        viewModel.selectType(CategoryType.INCOME)
        viewModel.selectCategory(salary.id)

        assertEquals(CategoryType.INCOME.name, savedState[RecordEditorViewModel.TYPE_KEY])
        assertEquals("5.6", savedState[RecordEditorViewModel.AMOUNT_KEY])
        assertEquals(salary.id, savedState[RecordEditorViewModel.CATEGORY_KEY])
        assertEquals("draft", savedState[RecordEditorViewModel.NOTE_KEY])

        val restored = createViewModel(savedState = savedState)
        val state = restored.uiState.value
        assertEquals(CategoryType.INCOME, state.type)
        assertEquals("5.6", state.amount.text)
        assertEquals(salary.id, state.selectedCategoryId)
        assertEquals("draft", state.note)
        assertEquals(
            LocalDateTime.of(2026, 12, 10, 12, 0),
            state.occurredAt.atZone(zone).toLocalDateTime(),
        )
        restored.viewModelScope.cancel()
        viewModel.viewModelScope.cancel()
    }

    @Test
    fun temporaryRevealTogglesWhenMoneyIsHidden() {
        val preferences = FakeUserPreferencesRepository(UserPreferences(hideMoney = true))
        val viewModel = createViewModel(preferences = preferences)

        assertTrue(viewModel.uiState.value.hideMoney)
        assertFalse(viewModel.uiState.value.revealMoney)

        viewModel.toggleRevealMoney()
        assertTrue(viewModel.uiState.value.revealMoney)

        viewModel.toggleRevealMoney()
        assertFalse(viewModel.uiState.value.revealMoney)
        viewModel.viewModelScope.cancel()
    }

    @Test
    fun revealMoneyIsNotRestoredOrPersistedAcrossRecreation() {
        val preferences = FakeUserPreferencesRepository(UserPreferences(hideMoney = true))
        val savedState = SavedStateHandle()
        val first = createViewModel(preferences = preferences, savedState = savedState)

        first.toggleRevealMoney()
        assertTrue(first.uiState.value.revealMoney)
        assertNull(savedState.get<Boolean>("editor.revealMoney"))

        savedState["editor.revealMoney"] = true
        val recreated = createViewModel(preferences = preferences, savedState = savedState)
        assertTrue(recreated.uiState.value.hideMoney)
        assertFalse(recreated.uiState.value.revealMoney)
        first.viewModelScope.cancel()
        recreated.viewModelScope.cancel()
    }

    private fun RecordEditorViewModel.appendDigit(digit: Char) {
        onKeypadKey(RecordEditorKeypadKey.Digit(digit))
    }

    private fun RecordEditorViewModel.appendDecimal() {
        onKeypadKey(RecordEditorKeypadKey.Decimal)
    }

    private fun RecordEditorViewModel.backspace() {
        onKeypadKey(RecordEditorKeypadKey.Backspace)
    }

    private fun RecordEditorViewModel.clearAmount() {
        onKeypadKey(RecordEditorKeypadKey.Clear)
    }

    private fun RecordEditorViewModel.selectType(type: CategoryType) {
        onTypeSelected(type)
    }

    private fun RecordEditorViewModel.selectCategory(id: String) {
        onCategorySelected(id)
    }

    private fun RecordEditorViewModel.setNote(note: String) {
        onNoteChanged(note)
    }

    private fun RecordEditorViewModel.setDate(date: LocalDate) {
        val zoned = uiState.value.occurredAt.atZone(uiState.value.zone)
        onDateTimeSelected(date, zoned.toLocalTime())
    }

    private fun RecordEditorViewModel.setTime(time: LocalTime) {
        val zoned = uiState.value.occurredAt.atZone(uiState.value.zone)
        onDateTimeSelected(zoned.toLocalDate(), time)
    }

    private fun RecordEditorViewModel.setOccurredAt(instant: Instant) {
        val zoned = instant.atZone(uiState.value.zone)
        onDateTimeSelected(zoned.toLocalDate(), zoned.toLocalTime())
    }

    private fun createViewModel(
        recordRepository: FakeRecordRepository = fakeRecordRepository(),
        categoryRepository: FakeCategoryRepository = FakeCategoryRepository(allCategories),
        preferences: FakeUserPreferencesRepository = FakeUserPreferencesRepository(),
        savedState: SavedStateHandle = SavedStateHandle(),
    ): RecordEditorViewModel =
        RecordEditorViewModel(
            recordRepository = recordRepository,
            categoryRepository = categoryRepository,
            userPreferencesRepository = preferences,
            clock = clock,
            zone = zone,
            savedStateHandle = savedState,
        )

    private fun fakeRecordRepository(records: List<LedgerRecord> = emptyList()): FakeRecordRepository =
        FakeRecordRepository(
            initial = records,
            categoryType = { id -> allCategories.first { it.id == id }.type },
        )
}
