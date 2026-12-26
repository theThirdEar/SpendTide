package com.spendtide.app.ui.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import app.cash.turbine.ReceiveTurbine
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
import java.time.ZoneOffset

private typealias DetailTurbine = ReceiveTurbine<RecordDetailUiState>

class RecordDetailViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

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

    @Test
    fun loadsRecordCategoryAndPreferences() =
        runTest {
            val preferences = FakeUserPreferencesRepository(UserPreferences(hideMoney = true))
            val viewModel = createViewModel(preferences = preferences)

            viewModel.uiState.test {
                val state = awaitLoaded()
                assertEquals(record, state.record)
                assertEquals(food, state.category)
                assertTrue(state.hideMoney)
                assertFalse(state.revealMoney)
                assertFalse(state.deleteFailed)
                assertEquals(ZoneOffset.UTC, state.zone)
                cancelAndIgnoreRemainingEvents()
            }
            viewModel.viewModelScope.cancel()
        }

    @Test
    fun missingRecordLoadsWithoutRecord() =
        runTest {
            val viewModel = createViewModel(records = fakeRecordRepository(emptyList()), recordId = "missing")

            viewModel.uiState.test {
                val state = awaitLoaded()
                assertNull(state.record)
                assertNull(state.category)
                cancelAndIgnoreRemainingEvents()
            }
            viewModel.viewModelScope.cancel()
        }

    @Test
    fun temporaryRevealTogglesAndResetsWhenHideMoneyChanges() =
        runTest {
            val preferences = FakeUserPreferencesRepository(UserPreferences(hideMoney = true))
            val viewModel = createViewModel(preferences = preferences)

            viewModel.uiState.test {
                val hidden = awaitLoaded()
                assertFalse(hidden.revealMoney)

                viewModel.toggleRevealMoney()
                assertTrue(awaitState { it.revealMoney }.revealMoney)

                preferences.setHideMoney(false)
                awaitState { !it.hideMoney && !it.revealMoney }
                preferences.setHideMoney(true)
                val hiddenAgain = awaitState { it.hideMoney && !it.revealMoney }
                assertFalse(hiddenAgain.revealMoney)
                cancelAndIgnoreRemainingEvents()
            }
            viewModel.viewModelScope.cancel()
        }

    @Test
    fun deleteRemovesRecordAndSignalsDeleted() =
        runTest {
            val records = fakeRecordRepository(listOf(record))
            val viewModel = createViewModel(records = records)

            viewModel.events.test {
                viewModel.delete()
                assertEquals(RecordDetailEvent.Deleted, awaitItem())
                cancelAndIgnoreRemainingEvents()
            }

            assertTrue(records.getAll().isEmpty())
            viewModel.viewModelScope.cancel()
        }

    @Test
    fun deleteRemovesOnlyTheDeletedRecordsMark() =
        runTest {
            val preferences =
                FakeUserPreferencesRepository(
                    UserPreferences(markedRecordIds = setOf(record.id, "other-record")),
                )
            val viewModel = createViewModel(preferences = preferences)

            viewModel.events.test {
                viewModel.delete()
                assertEquals(RecordDetailEvent.Deleted, awaitItem())
                cancelAndIgnoreRemainingEvents()
            }

            assertEquals(setOf("other-record"), preferences.state.value.markedRecordIds)
            viewModel.viewModelScope.cancel()
        }

    @Test
    fun externalDeletionUpdatesStateToMissing() =
        runTest {
            val records = fakeRecordRepository(listOf(record))
            val viewModel = createViewModel(records = records)

            viewModel.uiState.test {
                awaitLoaded()
                records.delete(record.id)
                val gone = awaitState { !it.isLoading && it.record == null }
                assertNull(gone.category)
                cancelAndIgnoreRemainingEvents()
            }
            viewModel.viewModelScope.cancel()
        }

    private fun createViewModel(
        records: FakeRecordRepository = fakeRecordRepository(listOf(record)),
        categories: List<LedgerCategory> = listOf(food),
        preferences: FakeUserPreferencesRepository = FakeUserPreferencesRepository(),
        recordId: String = record.id,
    ): RecordDetailViewModel =
        RecordDetailViewModel(
            recordRepository = records,
            categoryRepository = FakeCategoryRepository(categories),
            userPreferencesRepository = preferences,
            savedStateHandle = SavedStateHandle(mapOf(RecordDetailViewModel.RECORD_ID_KEY to recordId)),
            zone = ZoneOffset.UTC,
        )

    private fun fakeRecordRepository(records: List<LedgerRecord>): FakeRecordRepository =
        FakeRecordRepository(
            initial = records,
            categoryType = { id -> if (id == food.id) food.type else CategoryType.EXPENSE },
        )

    private suspend fun DetailTurbine.awaitLoaded(): RecordDetailUiState = awaitState { !it.isLoading }

    private suspend fun DetailTurbine.awaitState(predicate: (RecordDetailUiState) -> Boolean): RecordDetailUiState {
        while (true) {
            val state = awaitItem()
            if (predicate(state)) return state
        }
    }
}
