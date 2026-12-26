package com.spendtide.app.ui.search

import androidx.lifecycle.viewModelScope
import app.cash.turbine.ReceiveTurbine
import app.cash.turbine.test
import com.spendtide.app.domain.backup.LedgerCategory
import com.spendtide.app.domain.backup.LedgerRecord
import com.spendtide.app.domain.category.CategoryType
import com.spendtide.app.domain.preferences.UserPreferences
import com.spendtide.app.domain.record.RecordRepository
import com.spendtide.app.testutil.FakeCategoryRepository
import com.spendtide.app.testutil.FakeRecordRepository
import com.spendtide.app.testutil.FakeUserPreferencesRepository
import com.spendtide.app.testutil.MainDispatcherRule
import com.spendtide.app.testutil.ledgerCategory
import com.spendtide.app.testutil.ledgerRecord
import com.spendtide.app.ui.bills.RecordActionEvent
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.ZoneOffset

class SearchViewModelTest {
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
    private val lunch =
        ledgerRecord(
            id = "lunch",
            categoryId = food.id,
            type = CategoryType.EXPENSE,
            amountMinor = 1_234,
            occurredAt = "2026-12-25T04:00:00Z",
        ).copy(note = "Lunch")
    private val dinner =
        ledgerRecord(
            id = "dinner",
            categoryId = food.id,
            type = CategoryType.EXPENSE,
            amountMinor = 2_000,
            occurredAt = "2026-12-24T04:00:00Z",
        ).copy(note = "Dinner")
    private val unrelated =
        ledgerRecord(
            id = "unrelated",
            categoryId = food.id,
            type = CategoryType.EXPENSE,
            amountMinor = 3_000,
            occurredAt = "2026-12-23T04:00:00Z",
        ).copy(note = "No keyword")

    @Test
    fun initialStateShowsRecentSearchesWithoutResults() =
        runTest {
            val preferences =
                FakeUserPreferencesRepository(UserPreferences(recentSearches = listOf("午餐", "咖啡")))
            val viewModel = createViewModel(preferences = preferences)

            viewModel.uiState.test {
                val state = awaitState { !it.isLoading }
                assertEquals("", state.query)
                assertNull(state.submittedQuery)
                assertTrue(state.results.isEmpty())
                assertEquals(listOf("午餐", "咖啡"), state.recentSearches)
                assertEquals(ZoneOffset.UTC, state.zone)
                cancelAndIgnoreRemainingEvents()
            }
            viewModel.viewModelScope.cancel()
        }

    @Test
    fun searchByNoteShowsResultsUpdatesHistoryAndQueryEditClears() =
        runTest {
            val preferences =
                FakeUserPreferencesRepository(UserPreferences(recentSearches = listOf("Dinner")))
            val viewModel =
                createViewModel(
                    records = listOf(lunch, dinner),
                    preferences = preferences,
                )

            viewModel.uiState.test {
                awaitState { !it.isLoading }
                viewModel.onQueryChanged("lunch")
                viewModel.onSearch()

                val resultState =
                    awaitState {
                        it.submittedQuery == "lunch" &&
                            it.results.map { record -> record.id } == listOf("lunch") &&
                            it.recentSearches.firstOrNull() == "lunch"
                    }
                assertEquals("lunch", resultState.query)
                assertFalse(resultState.isSearching)

                viewModel.onQueryChanged("din")
                val cleared = awaitState { it.submittedQuery == null && it.query == "din" && it.results.isEmpty() }
                assertNull(cleared.submittedQuery)
                cancelAndIgnoreRemainingEvents()
            }
            assertEquals(listOf("lunch", "Dinner"), preferences.current().recentSearches)
            viewModel.viewModelScope.cancel()
        }

    @Test
    fun partialQueryShowsMatchesAfterDebounceWithoutRecordingRecentSearch() =
        runTest {
            val preferences =
                FakeUserPreferencesRepository(UserPreferences(recentSearches = listOf("Dinner")))
            val viewModel =
                createViewModel(
                    records = listOf(lunch, dinner),
                    preferences = preferences,
                )

            viewModel.uiState.test {
                awaitState { !it.isLoading }
                viewModel.onQueryChanged("lun")
                awaitState { it.query == "lun" && it.results.isEmpty() && it.submittedQuery == null }

                mainDispatcherRule.dispatcher.scheduler.advanceTimeBy(300)

                val liveState = viewModel.uiState.value
                assertEquals("lun", liveState.query)
                assertEquals(listOf("lunch"), liveState.results.map { record -> record.id })
                assertFalse(liveState.isSearching)
                assertEquals(listOf("Dinner"), preferences.current().recentSearches)
                cancelAndIgnoreRemainingEvents()
            }
            viewModel.viewModelScope.cancel()
        }

    @Test
    fun searchByCategoryDisplayNameShowsItsRecords() =
        runTest {
            val viewModel = createViewModel(records = listOf(unrelated))

            viewModel.uiState.test {
                awaitState { !it.isLoading }
                viewModel.onQueryChanged("Dining")
                viewModel.onSearch()

                val state =
                    awaitState {
                        it.submittedQuery == "Dining" &&
                            it.results.map { record -> record.id } == listOf("unrelated")
                    }
                assertFalse(state.isSearching)
                cancelAndIgnoreRemainingEvents()
            }
            viewModel.viewModelScope.cancel()
        }

    @Test
    fun selectingRecentSearchRunsSearchAndMovesItToFront() =
        runTest {
            val preferences =
                FakeUserPreferencesRepository(UserPreferences(recentSearches = listOf("Lunch", "Dinner")))
            val viewModel =
                createViewModel(
                    records = listOf(lunch, dinner),
                    preferences = preferences,
                )

            viewModel.uiState.test {
                awaitState { !it.isLoading }
                viewModel.onSelectRecent("Dinner")

                val state =
                    awaitState {
                        it.query == "Dinner" &&
                            it.submittedQuery == "Dinner" &&
                            it.results.map { record -> record.id } == listOf("dinner") &&
                            it.recentSearches == listOf("Dinner", "Lunch")
                    }
                assertEquals(listOf("Dinner", "Lunch"), state.recentSearches)
                cancelAndIgnoreRemainingEvents()
            }
            viewModel.viewModelScope.cancel()
        }

    @Test
    fun removingAndClearingRecentSearchesUpdatesPreferences() =
        runTest {
            val preferences =
                FakeUserPreferencesRepository(UserPreferences(recentSearches = listOf("午餐", "咖啡")))
            val viewModel = createViewModel(preferences = preferences)

            viewModel.uiState.test {
                awaitState { !it.isLoading }
                viewModel.onRemoveRecentSearch("午餐")
                awaitState { it.recentSearches == listOf("咖啡") }

                viewModel.onClearRecentSearches()
                awaitState { it.recentSearches.isEmpty() }
                cancelAndIgnoreRemainingEvents()
            }
            viewModel.viewModelScope.cancel()
        }

    @Test
    fun aSearchWithNoMatchesStillFinishes() =
        runTest {
            val viewModel = createViewModel(records = listOf(lunch))

            viewModel.uiState.test {
                awaitState { !it.isLoading }
                viewModel.onQueryChanged("nothing")
                viewModel.onSearch()

                awaitState { it.submittedQuery == "nothing" && it.results.isEmpty() && !it.isSearching }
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
                val hidden = awaitState { !it.isLoading }
                assertTrue(hidden.hideMoney)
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
    fun toggleMarkedPersistsPreferenceAndExposesMarkedRecordIds() =
        runTest {
            val preferences = FakeUserPreferencesRepository()
            val viewModel =
                createViewModel(
                    records = listOf(lunch),
                    preferences = preferences,
                )

            viewModel.uiState.test {
                val initial = awaitState { !it.isLoading }
                assertTrue(initial.markedRecordIds.isEmpty())

                viewModel.toggleMarked("lunch")
                awaitState { it.markedRecordIds == setOf("lunch") }
                assertEquals(setOf("lunch"), preferences.current().markedRecordIds)

                viewModel.toggleMarked("lunch")
                awaitState { it.markedRecordIds.isEmpty() }
                assertTrue(preferences.current().markedRecordIds.isEmpty())
                cancelAndIgnoreRemainingEvents()
            }
            viewModel.viewModelScope.cancel()
        }

    @Test
    fun deletingASearchResultUpdatesLiveResultsClearsMarkAndUndoRestoresBoth() =
        runTest {
            val records = FakeRecordRepository(listOf(lunch, dinner))
            val preferences =
                FakeUserPreferencesRepository(
                    UserPreferences(markedRecordIds = setOf("lunch")),
                )
            val viewModel =
                createViewModel(
                    recordRepository = records,
                    preferences = preferences,
                )

            viewModel.uiState.test {
                awaitState { !it.isLoading }
                viewModel.onQueryChanged("Lunch")
                viewModel.onSearch()
                awaitState {
                    it.query == "Lunch" &&
                        it.submittedQuery == "Lunch" &&
                        it.results.map { record -> record.id } == listOf("lunch") &&
                        it.markedRecordIds == setOf("lunch")
                }

                viewModel.deleteRecord("lunch")
                awaitState {
                    it.query == "Lunch" &&
                        it.submittedQuery == "Lunch" &&
                        it.results.isEmpty() &&
                        it.markedRecordIds.isEmpty()
                }
                assertNull(records.getById("lunch"))

                val event = viewModel.events.first() as RecordActionEvent.RecordDeleted
                assertEquals("lunch", event.snapshot.record.id)
                assertTrue(event.snapshot.wasMarked)

                viewModel.undoDelete(event.snapshot)
                awaitState {
                    it.results.map { record -> record.id } == listOf("lunch") &&
                        it.markedRecordIds == setOf("lunch")
                }
                assertEquals(lunch, records.getById("lunch"))
                cancelAndIgnoreRemainingEvents()
            }
            viewModel.viewModelScope.cancel()
        }

    @Test
    fun undoRestoresAnUnmarkedSearchResultWithoutMarkingIt() =
        runTest {
            val records = FakeRecordRepository(listOf(lunch))
            val preferences = FakeUserPreferencesRepository()
            val viewModel =
                createViewModel(
                    recordRepository = records,
                    preferences = preferences,
                )

            viewModel.onQueryChanged("Lunch")
            viewModel.onSearch()
            viewModel.deleteRecord("lunch")
            val event = viewModel.events.first() as RecordActionEvent.RecordDeleted
            assertEquals(lunch, event.snapshot.record)
            assertFalse(event.snapshot.wasMarked)

            viewModel.undoDelete(event.snapshot)

            assertEquals(lunch, records.getById("lunch"))
            assertTrue(preferences.current().markedRecordIds.isEmpty())
            viewModel.viewModelScope.cancel()
        }

    @Test
    fun failedSearchResultDeletePublishesDeleteFailedAndKeepsTheRecord() =
        runTest {
            val records =
                FakeRecordRepository(listOf(lunch)).apply {
                    deleteFailure = IllegalStateException("delete failed")
                }
            val preferences =
                FakeUserPreferencesRepository(
                    UserPreferences(markedRecordIds = setOf("lunch")),
                )
            val viewModel =
                createViewModel(
                    recordRepository = records,
                    preferences = preferences,
                )

            viewModel.onQueryChanged("Lunch")
            viewModel.onSearch()
            viewModel.deleteRecord("lunch")

            assertEquals(RecordActionEvent.DeleteFailed, viewModel.events.first())
            assertEquals(lunch, records.getById("lunch"))
            assertEquals(setOf("lunch"), preferences.current().markedRecordIds)
            viewModel.viewModelScope.cancel()
        }

    private fun createViewModel(
        records: List<LedgerRecord> = emptyList(),
        recordRepository: RecordRepository? = null,
        categories: List<LedgerCategory> = listOf(food),
        preferences: FakeUserPreferencesRepository = FakeUserPreferencesRepository(),
    ): SearchViewModel =
        SearchViewModel(
            recordRepository =
                recordRepository
                    ?: FakeRecordRepository(
                        initial = records,
                        categoryType = { id -> if (id == food.id) CategoryType.EXPENSE else CategoryType.EXPENSE },
                    ),
            categoryRepository = FakeCategoryRepository(categories),
            userPreferencesRepository = preferences,
            zone = ZoneOffset.UTC,
        )

    private suspend fun ReceiveTurbine<SearchUiState>.awaitState(predicate: (SearchUiState) -> Boolean): SearchUiState {
        while (true) {
            val state = awaitItem()
            if (predicate(state)) return state
        }
    }
}
