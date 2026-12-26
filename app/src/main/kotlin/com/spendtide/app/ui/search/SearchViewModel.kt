package com.spendtide.app.ui.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.spendtide.app.domain.backup.LedgerRecord
import com.spendtide.app.domain.category.CategoryRepository
import com.spendtide.app.domain.preferences.UserPreferencesRepository
import com.spendtide.app.domain.record.RecordRepository
import com.spendtide.app.domain.search.matchingSearchCategoryIds
import com.spendtide.app.domain.search.updatedRecentSearches
import com.spendtide.app.ui.bills.DeletedRecordSnapshot
import com.spendtide.app.ui.bills.RecordActionEvent
import com.spendtide.app.ui.bills.RecordRowActionsController
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.ZoneId
import javax.inject.Inject

private const val STOP_TIMEOUT_MS = 5_000L
private const val SEARCH_DEBOUNCE_MS = 250L

@HiltViewModel
internal class SearchViewModel
    @Inject
    constructor(
        private val recordRepository: RecordRepository,
        categoryRepository: CategoryRepository,
        private val userPreferencesRepository: UserPreferencesRepository,
        private val zone: ZoneId,
    ) : ViewModel() {
        private val local = MutableStateFlow(SearchLocalState())
        private var searchJob: Job? = null
        private val recordRowActions =
            RecordRowActionsController(
                recordRepository = recordRepository,
                userPreferencesRepository = userPreferencesRepository,
                scope = viewModelScope,
            )
        val events: Flow<RecordActionEvent> = recordRowActions.events
        private val categories =
            categoryRepository
                .observeAll()
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                    initialValue = emptyList(),
                )
        private val results =
            combine(
                local.map { it.submittedQuery }.distinctUntilChanged(),
                categories,
            ) { submitted, currentCategories -> submitted to currentCategories }
                .flatMapLatest { (submitted, currentCategories) ->
                    if (submitted == null) {
                        flowOf(SearchResultsSnapshot(query = null, results = emptyList()))
                    } else {
                        recordRepository
                            .search(submitted, matchingSearchCategoryIds(currentCategories, submitted))
                            .map { records -> SearchResultsSnapshot(query = submitted, results = records) }
                    }
                }

        val uiState: StateFlow<SearchUiState> =
            combine(
                categories,
                userPreferencesRepository.preferences,
                local,
                results,
            ) { currentCategories, preferences, localState, snapshot ->
                val submitted = localState.submittedQuery
                val snapshotMatches = snapshot.query == submitted
                SearchUiState(
                    query = localState.query,
                    submittedQuery = submitted,
                    results = if (snapshotMatches) snapshot.results else emptyList(),
                    categories = currentCategories.associateBy { it.id },
                    markedRecordIds = preferences.markedRecordIds,
                    recentSearches = preferences.recentSearches,
                    hideMoney = preferences.hideMoney,
                    revealMoney = preferences.hideMoney && localState.revealMoney,
                    isLoading = false,
                    isSearching = submitted != null && !snapshotMatches,
                    zone = zone,
                )
            }.stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = SearchUiState(isLoading = true, zone = zone),
            )

        init {
            viewModelScope.launch {
                userPreferencesRepository.preferences
                    .map { it.hideMoney }
                    .distinctUntilChanged()
                    .collect { hidden ->
                        local.update { current ->
                            if (!hidden || current.revealMoney) {
                                current.copy(revealMoney = false)
                            } else {
                                current
                            }
                        }
                    }
            }
        }

        fun onQueryChanged(query: String) {
            local.update { it.copy(query = query, submittedQuery = null) }
            searchJob?.cancel()
            val normalized = query.trim()
            if (normalized.isEmpty()) return
            searchJob =
                viewModelScope.launch {
                    delay(SEARCH_DEBOUNCE_MS)
                    if (local.value.query.trim() == normalized) {
                        local.update { it.copy(submittedQuery = normalized) }
                    }
                }
        }

        fun onSearch() {
            searchJob?.cancel()
            submitQuery(local.value.query)
        }

        fun onSelectRecent(query: String) {
            searchJob?.cancel()
            submitQuery(query)
        }

        fun onRemoveRecentSearch(query: String) {
            viewModelScope.launch {
                val current = userPreferencesRepository.current().recentSearches
                userPreferencesRepository.setRecentSearches(current.filterNot { it == query })
            }
        }

        fun onClearRecentSearches() {
            viewModelScope.launch {
                userPreferencesRepository.setRecentSearches(emptyList())
            }
        }

        fun toggleRevealMoney() {
            if (!uiState.value.hideMoney) return
            local.update { it.copy(revealMoney = !it.revealMoney) }
        }

        fun deleteRecord(recordId: String) {
            recordRowActions.delete(recordId)
        }

        fun undoDelete(snapshot: DeletedRecordSnapshot) {
            recordRowActions.undo(snapshot)
        }

        fun toggleMarked(recordId: String) {
            recordRowActions.toggleMarked(recordId)
        }

        private fun submitQuery(query: String) {
            val normalized = query.trim()
            if (normalized.isEmpty()) return
            local.update { it.copy(query = normalized, submittedQuery = normalized) }
            viewModelScope.launch {
                val current = userPreferencesRepository.current().recentSearches
                userPreferencesRepository.setRecentSearches(updatedRecentSearches(current, normalized))
            }
        }

        private data class SearchLocalState(
            val query: String = "",
            val submittedQuery: String? = null,
            val revealMoney: Boolean = false,
        )

        private data class SearchResultsSnapshot(
            val query: String?,
            val results: List<LedgerRecord>,
        )
    }
