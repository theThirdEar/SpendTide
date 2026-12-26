@file:Suppress("FunctionNaming")

package com.spendtide.app.ui.search

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
internal fun SearchDestination(
    onBack: () -> Unit,
    onOpenRecord: (String) -> Unit,
    viewModel: SearchViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    SearchScreen(
        state = state,
        events = viewModel.events,
        actions =
            SearchActions(
                onBack = onBack,
                onQueryChanged = viewModel::onQueryChanged,
                onSearch = viewModel::onSearch,
                onSelectRecent = viewModel::onSelectRecent,
                onRemoveRecent = viewModel::onRemoveRecentSearch,
                onClearRecentSearches = viewModel::onClearRecentSearches,
                onOpenRecord = onOpenRecord,
                onDeleteRecord = viewModel::deleteRecord,
                onToggleMarked = viewModel::toggleMarked,
                onUndoDelete = viewModel::undoDelete,
                onToggleReveal = viewModel::toggleRevealMoney,
            ),
    )
}
