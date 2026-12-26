@file:Suppress("FunctionNaming")

package com.spendtide.app.ui.search

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.spendtide.app.R
import com.spendtide.app.ui.bills.BillsRecordRow
import com.spendtide.app.ui.bills.RecordRowCallbacks
import com.spendtide.app.ui.bills.RecordRowData
import com.spendtide.app.ui.icons.SpendTideIcons

@Composable
internal fun SearchResultsView(
    state: SearchUiState,
    actions: SearchActions,
    modifier: Modifier,
) {
    when {
        state.isSearching -> {
            Box(
                modifier = modifier,
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(modifier = Modifier.testTag("search-progress"))
            }
        }

        state.results.isEmpty() -> {
            SearchEmptyState(modifier = modifier)
        }

        else -> {
            LazyColumn(
                modifier = modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(
                    items = state.results,
                    key = { record -> record.id },
                ) { record ->
                    BillsRecordRow(
                        data =
                            RecordRowData(
                                record = record,
                                category = state.categories[record.categoryId],
                                marked = record.id in state.markedRecordIds,
                                visible = !state.hideMoney || state.revealMoney,
                                zone = state.zone,
                            ),
                        callbacks =
                            RecordRowCallbacks(
                                onClick = { actions.onOpenRecord(record.id) },
                                onDelete = { actions.onDeleteRecord(record.id) },
                                onToggleMarked = { actions.onToggleMarked(record.id) },
                            ),
                    )
                }
            }
        }
    }
}

@Composable
private fun SearchEmptyState(modifier: Modifier) {
    Column(
        modifier = modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = SpendTideIcons.search,
            contentDescription = null,
            modifier = Modifier.size(48.dp),
            tint = MaterialTheme.colorScheme.primary,
        )
        Spacer(Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.search_empty_title),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.search_empty_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}
