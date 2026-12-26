@file:Suppress("FunctionNaming")

package com.spendtide.app.ui.bills

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.spendtide.app.R
import com.spendtide.app.ui.icons.SpendTideIcons
import com.spendtide.app.ui.theme.SpendTideShapes
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import java.util.Locale

@Composable
internal fun BillsDestination(
    viewModel: BillsViewModel = hiltViewModel(),
    onAddRecord: () -> Unit = {},
    onSearch: () -> Unit = {},
    onOpenRecord: (String) -> Unit = {},
    onOpenSettings: () -> Unit = {},
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    BillsScreen(
        state = state,
        events = viewModel.events,
        actions =
            BillsActions(
                onPreviousMonth = viewModel::previousMonth,
                onNextMonth = viewModel::nextMonth,
                onGoToCurrentMonth = viewModel::goToCurrentMonth,
                onToggleReveal = viewModel::toggleRevealMoney,
                onAddRecord = onAddRecord,
                onSearch = onSearch,
                onOpenRecord = onOpenRecord,
                onDeleteRecord = viewModel::deleteRecord,
                onToggleMarked = viewModel::toggleMarked,
                onUndoDelete = viewModel::undoDelete,
                onOpenSettings = onOpenSettings,
            ),
    )
}

@Composable
internal fun BillsScreen(
    state: BillsUiState,
    actions: BillsActions,
    events: Flow<RecordActionEvent> = emptyFlow(),
) {
    val locale = LocalConfiguration.current.locales[0]
    val moneyVisible = !state.hideMoney || state.revealMoney
    val snackbarHostState = remember { SnackbarHostState() }
    RecordActionSnackbarEffect(
        events = events,
        snackbarHostState = snackbarHostState,
        onUndoDelete = actions.onUndoDelete,
    )
    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            BillsTopBar(
                actions = actions,
            )
            if (state.isLoading) {
                Box(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }
            } else {
                BillsList(
                    state = state,
                    actions = actions,
                    locale = locale,
                    moneyVisible = moneyVisible,
                )
            }
        }
        ExtendedFloatingActionButton(
            onClick = actions.onAddRecord,
            icon = {
                Icon(
                    imageVector = SpendTideIcons.edit,
                    contentDescription = null,
                )
            },
            text = {
                Text(stringResource(R.string.action_add_record))
            },
            modifier = Modifier.align(Alignment.BottomEnd).padding(24.dp).testTag("bills-add-record"),
        )
        SnackbarHost(
            hostState = snackbarHostState,
            modifier =
                Modifier
                    .align(Alignment.BottomCenter)
                    .padding(start = 16.dp, end = 16.dp, bottom = 96.dp)
                    .testTag("bills-snackbar"),
        ) { data ->
            Snackbar(snackbarData = data, shape = SpendTideShapes.field)
        }
    }
}

@Composable
private fun ColumnScope.BillsList(
    state: BillsUiState,
    actions: BillsActions,
    locale: Locale,
    moneyVisible: Boolean,
) {
    LazyColumn(
        modifier = Modifier.fillMaxWidth().weight(1f),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "month") {
            BillsMonthSelector(
                month = state.selectedMonth,
                today = state.today,
                locale = locale,
                actions = actions,
            )
        }
        item(key = "summary") {
            BillsSummaryCard(
                state = state,
                locale = locale,
                actions = actions,
            )
        }
        item(key = "today") {
            BillsTodaySummary(
                state = state,
                locale = locale,
            )
        }
        billsDayItems(state = state, actions = actions, locale = locale, moneyVisible = moneyVisible)
    }
}

private fun LazyListScope.billsDayItems(
    state: BillsUiState,
    actions: BillsActions,
    locale: Locale,
    moneyVisible: Boolean,
) {
    if (state.dayGroups.isEmpty()) {
        item(key = "empty") {
            BillsEmptyState()
        }
        return
    }
    state.dayGroups.forEach { group ->
        item(key = "day-${group.date}") {
            BillsDayHeader(date = group.date, today = state.today, locale = locale)
        }
        items(items = group.records, key = { record -> record.id }) { record ->
            BillsRecordRow(
                data =
                    RecordRowData(
                        record = record,
                        category = state.categories[record.categoryId],
                        marked = record.id in state.markedRecordIds,
                        visible = moneyVisible,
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

@Composable
private fun BillsTopBar(actions: BillsActions) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.nav_bills),
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.weight(1f),
        )
        IconButton(onClick = actions.onSearch) {
            Icon(
                imageVector = SpendTideIcons.search,
                contentDescription = stringResource(R.string.action_search),
            )
        }
    }
}
