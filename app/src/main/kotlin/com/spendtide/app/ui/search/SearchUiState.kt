package com.spendtide.app.ui.search

import com.spendtide.app.domain.backup.LedgerCategory
import com.spendtide.app.domain.backup.LedgerRecord
import java.time.ZoneId

internal data class SearchUiState(
    val query: String = "",
    val submittedQuery: String? = null,
    val results: List<LedgerRecord> = emptyList(),
    val categories: Map<String, LedgerCategory> = emptyMap(),
    val recentSearches: List<String> = emptyList(),
    val hideMoney: Boolean = false,
    val revealMoney: Boolean = false,
    val isLoading: Boolean = true,
    val isSearching: Boolean = false,
    val zone: ZoneId = ZoneId.systemDefault(),
)

internal data class SearchActions(
    val onBack: () -> Unit = {},
    val onQueryChanged: (String) -> Unit = {},
    val onSearch: () -> Unit = {},
    val onSelectRecent: (String) -> Unit = {},
    val onRemoveRecent: (String) -> Unit = {},
    val onClearRecentSearches: () -> Unit = {},
    val onOpenRecord: (String) -> Unit = {},
    val onToggleReveal: () -> Unit = {},
)
