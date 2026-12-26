package com.spendtide.app.ui.editor

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import app.cash.turbine.test
import com.spendtide.app.domain.backup.LedgerCategory
import com.spendtide.app.domain.backup.LedgerRecord
import com.spendtide.app.domain.category.CategoryRepository
import com.spendtide.app.domain.category.CategoryType
import com.spendtide.app.domain.preferences.UserPreferences
import com.spendtide.app.testutil.FakeCategoryRepository
import com.spendtide.app.testutil.FakeRecordRepository
import com.spendtide.app.testutil.FakeUserPreferencesRepository
import com.spendtide.app.testutil.MainDispatcherRule
import com.spendtide.app.testutil.ledgerCategory
import com.spendtide.app.testutil.ledgerRecord
import com.spendtide.app.ui.categories.CategoryManagementViewModel
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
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

@Suppress("LargeClass")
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

    @Test
    fun repositoryRenameAndIconChangeRefreshSelectedCategoryAndKeepDraft() =
        runTest {
            val coffee = customCategory("coffee", CategoryType.EXPENSE, "Coffee", sortOrder = 2)
            val repository =
                FakeCategoryRepository(listOf(otherExpense, food, coffee, otherIncome, salary))
            val viewModel = createViewModel(categoryRepository = repository)
            viewModel.appendDigit('8')
            viewModel.setNote("咖啡")
            viewModel.selectCategory(coffee.id)

            repository.rename(coffee.id, "拿铁")
            repository.setIcon(coffee.id, "card")

            val state = viewModel.uiState.value
            val updated = state.categories.first { it.id == coffee.id }
            assertEquals("拿铁", updated.name)
            assertEquals("card", updated.iconKey)
            assertEquals(coffee.id, state.selectedCategoryId)
            assertEquals("8", state.amount.text)
            assertEquals("咖啡", state.note)
            assertEquals(clock.instant(), state.occurredAt)
            viewModel.viewModelScope.cancel()
        }

    @Test
    fun archivingSelectedCategoryFallsBackThroughRepositoryFlowAndPreservesDraft() =
        runTest {
            val coffee = customCategory("coffee", CategoryType.EXPENSE, "Coffee", sortOrder = 2)
            val repository =
                FakeCategoryRepository(listOf(otherExpense, food, coffee, otherIncome, salary))
            val viewModel = createViewModel(categoryRepository = repository)
            viewModel.appendDigit('3')
            viewModel.setNote("draft")
            viewModel.selectCategory(coffee.id)

            repository.archive(coffee.id)

            val state = viewModel.uiState.value
            assertFalse(state.categories.any { it.id == coffee.id })
            assertEquals(otherExpense.id, state.selectedCategoryId)
            assertEquals(RecordEditorCategoryNotice.FALLBACK, state.categoryNotice)
            assertEquals("3", state.amount.text)
            assertEquals("draft", state.note)
            assertEquals(clock.instant(), state.occurredAt)
            assertEquals(CategoryType.EXPENSE, state.type)
            viewModel.viewModelScope.cancel()
        }

    @Test
    fun deletingSelectedCustomCategoryFallsBackAndClearsSelectionWhenNoneRemain() =
        runTest {
            val coffee = customCategory("coffee", CategoryType.EXPENSE, "Coffee", sortOrder = 0)
            val repository = FakeCategoryRepository(listOf(coffee))
            val records = fakeRecordRepository()
            val viewModel =
                createViewModel(recordRepository = records, categoryRepository = repository)
            viewModel.appendDigit('2')
            assertEquals(coffee.id, viewModel.uiState.value.selectedCategoryId)

            repository.delete(coffee.id)

            val cleared = viewModel.uiState.value
            assertTrue(cleared.categories.isEmpty())
            assertNull(cleared.selectedCategoryId)
            assertEquals(RecordEditorCategoryNotice.CLEARED, cleared.categoryNotice)
            assertEquals("2", cleared.amount.text)

            viewModel.save()
            assertEquals(RecordEditorError.CATEGORY_REQUIRED, viewModel.uiState.value.categoryError)
            assertTrue(records.getAll().isEmpty())

            val tea = repository.createCustom("Tea", CategoryType.EXPENSE, "other")
            val restored = viewModel.uiState.value
            assertEquals(tea.id, restored.selectedCategoryId)
            assertEquals(listOf(tea), restored.categories)
            assertNull(restored.categoryNotice)
            assertNull(restored.categoryError)
            viewModel.viewModelScope.cancel()
        }

    @Test
    fun creatingCategoryForAnotherTypeDoesNotLeakIntoCurrentEditorType() =
        runTest {
            val repository = FakeCategoryRepository(allCategories)
            val viewModel = createViewModel(categoryRepository = repository)

            val bonus = repository.createCustom("奖金", CategoryType.INCOME, "card")
            assertEquals(listOf(otherExpense, food), viewModel.uiState.value.categories)
            assertEquals(otherExpense.id, viewModel.uiState.value.selectedCategoryId)

            val snack = repository.createCustom("零食", CategoryType.EXPENSE, "food")
            assertTrue(
                viewModel.uiState.value.categories
                    .any { it.id == snack.id },
            )

            viewModel.selectType(CategoryType.INCOME)
            val incomeIds =
                viewModel.uiState.value.categories
                    .map { it.id }
            assertTrue(bonus.id in incomeIds)
            assertFalse(snack.id in incomeIds)
            viewModel.viewModelScope.cancel()
        }

    @Test
    fun builtinCategoryEditsFromManagementActionsFlowIntoEditor() =
        runTest {
            val repository = FakeCategoryRepository(allCategories)
            val editor = createViewModel(categoryRepository = repository)
            val management = CategoryManagementViewModel(repository)

            management.rename(food.id, "美食")
            assertEquals(
                "美食",
                editor.uiState.value.categories
                    .first { it.id == food.id }
                    .name,
            )

            management.changeIcon(food.id, "card")
            assertEquals(
                "card",
                editor.uiState.value.categories
                    .first { it.id == food.id }
                    .iconKey,
            )

            management.rename(food.id, null)
            val reset =
                editor.uiState.value.categories
                    .first { it.id == food.id }
            assertNull(reset.name)
            assertEquals("CanYin", reset.builtinKey)

            management.create("Coffee")
            assertTrue(
                editor.uiState.value.categories
                    .any { it.name == "Coffee" },
            )

            management.moveDown(food.id)
            val ordered =
                editor.uiState.value.categories
                    .map { it.id }
            assertEquals(listOf(otherExpense.id, "fake-custom-1", food.id), ordered)
            editor.viewModelScope.cancel()
            management.viewModelScope.cancel()
        }

    @Test
    fun staleArchivedSelectionIsNotSavedAndRefreshesBeforeRetry() =
        runTest {
            val coffee = customCategory("coffee", CategoryType.EXPENSE, "Coffee", sortOrder = 2)
            val backing =
                FakeCategoryRepository(listOf(otherExpense, food, coffee, otherIncome, salary))
            val repository = StaleObservingCategoryRepository(backing)
            val records = fakeRecordRepository()
            val viewModel =
                createViewModel(recordRepository = records, categoryRepository = repository)
            viewModel.selectCategory(coffee.id)
            viewModel.appendDigit('1')

            backing.archive(coffee.id)
            assertEquals(coffee.id, viewModel.uiState.value.selectedCategoryId)

            viewModel.save()

            assertTrue(records.getAll().isEmpty())
            val refreshed = viewModel.uiState.value
            assertFalse(refreshed.isSaving)
            assertFalse(refreshed.categories.any { it.id == coffee.id })
            assertEquals(otherExpense.id, refreshed.selectedCategoryId)
            assertEquals(RecordEditorCategoryNotice.FALLBACK, refreshed.categoryNotice)

            viewModel.save()
            val saved = records.getAll().single()
            assertEquals(otherExpense.id, saved.categoryId)
            assertEquals(100L, saved.amountMinor)
            assertFalse(viewModel.uiState.value.isSaving)
            viewModel.viewModelScope.cancel()
        }

    @Test
    fun restoredDraftWithUnavailableCategoryFallsBackAndKeepsOtherDraftFields() {
        val savedState =
            SavedStateHandle(
                mapOf(
                    RecordEditorViewModel.TYPE_KEY to CategoryType.EXPENSE.name,
                    RecordEditorViewModel.AMOUNT_KEY to "5.6",
                    RecordEditorViewModel.CATEGORY_KEY to "gone",
                    RecordEditorViewModel.NOTE_KEY to "draft",
                    RecordEditorViewModel.OCCURRED_AT_KEY to
                        Instant.parse("2026-12-10T04:00:00Z").toEpochMilli(),
                ),
            )
        val viewModel = createViewModel(savedState = savedState)

        val state = viewModel.uiState.value
        assertEquals(otherExpense.id, state.selectedCategoryId)
        assertEquals(RecordEditorCategoryNotice.FALLBACK, state.categoryNotice)
        assertEquals("5.6", state.amount.text)
        assertEquals("draft", state.note)
        assertEquals(Instant.parse("2026-12-10T04:00:00Z"), state.occurredAt)
        viewModel.viewModelScope.cancel()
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
        categoryRepository: CategoryRepository = FakeCategoryRepository(allCategories),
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

    private fun customCategory(
        id: String,
        type: CategoryType,
        name: String,
        sortOrder: Int,
        iconKey: String = "other",
    ): LedgerCategory =
        LedgerCategory(
            id = id,
            type = type,
            iconKey = iconKey,
            sortOrder = sortOrder,
            isSystem = false,
            builtinKey = null,
            name = name,
        )

    private class StaleObservingCategoryRepository(
        private val delegate: FakeCategoryRepository,
    ) : CategoryRepository {
        private val initial = delegate.categories.value

        override fun observeAll(): Flow<List<LedgerCategory>> = flowOf(initial)

        override suspend fun getAll(): List<LedgerCategory> = delegate.getAll()

        override suspend fun getById(id: String): LedgerCategory? = delegate.getById(id)

        override suspend fun createCustom(
            name: String,
            type: CategoryType,
            iconKey: String,
        ): LedgerCategory = delegate.createCustom(name, type, iconKey)

        override suspend fun rename(
            id: String,
            name: String?,
        ): LedgerCategory = delegate.rename(id, name)

        override suspend fun setIcon(
            id: String,
            iconKey: String,
        ): LedgerCategory = delegate.setIcon(id, iconKey)

        override suspend fun archive(id: String): LedgerCategory = delegate.archive(id)

        override suspend fun restore(id: String): LedgerCategory = delegate.restore(id)

        override suspend fun delete(id: String) = delegate.delete(id)

        override suspend fun reorder(
            type: CategoryType,
            orderedIds: List<String>,
        ) = delegate.reorder(type, orderedIds)
    }
}
