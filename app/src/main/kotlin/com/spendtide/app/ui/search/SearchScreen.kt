@file:Suppress("FunctionNaming")

package com.spendtide.app.ui.search

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.spendtide.app.R
import com.spendtide.app.ui.bills.RecordActionEvent
import com.spendtide.app.ui.bills.RecordActionSnackbarEffect
import com.spendtide.app.ui.icons.SpendTideIcons
import com.spendtide.app.ui.theme.SpendTideShapes
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

@Composable
internal fun SearchScreen(
    state: SearchUiState,
    actions: SearchActions,
    events: Flow<RecordActionEvent> = emptyFlow(),
) {
    val snackbarHostState = remember { SnackbarHostState() }
    RecordActionSnackbarEffect(
        events = events,
        snackbarHostState = snackbarHostState,
        onUndoDelete = actions.onUndoDelete,
    )
    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            SearchTopBar(state = state, actions = actions)
            if (state.isLoading) {
                Box(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }
            } else {
                SearchBody(
                    state = state,
                    actions = actions,
                    modifier = Modifier.fillMaxWidth().weight(1f),
                )
            }
        }
        SnackbarHost(
            hostState = snackbarHostState,
            modifier =
                Modifier
                    .align(Alignment.BottomCenter)
                    .padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
                    .testTag("search-snackbar"),
        ) { data ->
            Snackbar(snackbarData = data, shape = SpendTideShapes.field)
        }
    }
}

@Composable
private fun SearchTopBar(
    state: SearchUiState,
    actions: SearchActions,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(start = 4.dp, end = 8.dp, top = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = actions.onBack) {
            Icon(
                imageVector = SpendTideIcons.arrowBack,
                contentDescription = stringResource(R.string.action_back),
            )
        }
        SearchField(
            state = state,
            actions = actions,
            modifier = Modifier.weight(1f),
        )
        SearchMoneyVisibilityButton(state = state, actions = actions)
    }
}

@Composable
private fun SearchField(
    state: SearchUiState,
    actions: SearchActions,
    modifier: Modifier,
) {
    TextField(
        value = state.query,
        onValueChange = actions.onQueryChanged,
        modifier = modifier.testTag("search-input"),
        singleLine = true,
        shape = SpendTideShapes.row,
        placeholder = { Text(stringResource(R.string.search_placeholder)) },
        leadingIcon = {
            IconButton(onClick = actions.onSearch) {
                Icon(
                    imageVector = SpendTideIcons.search,
                    contentDescription = stringResource(R.string.action_search),
                )
            }
        },
        trailingIcon =
            if (state.query.isNotEmpty()) {
                {
                    IconButton(onClick = { actions.onQueryChanged("") }) {
                        Icon(
                            imageVector = SpendTideIcons.close,
                            contentDescription = stringResource(R.string.action_clear_search),
                        )
                    }
                }
            } else {
                null
            },
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { actions.onSearch() }),
        colors =
            TextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                disabledIndicatorColor = Color.Transparent,
            ),
    )
}

@Composable
private fun SearchMoneyVisibilityButton(
    state: SearchUiState,
    actions: SearchActions,
) {
    if (state.hideMoney) {
        val labelRes =
            if (state.revealMoney) {
                R.string.action_hide_amounts
            } else {
                R.string.action_show_amounts
            }
        IconButton(onClick = actions.onToggleReveal) {
            Icon(
                imageVector = if (state.revealMoney) SpendTideIcons.visibilityOff else SpendTideIcons.visibility,
                contentDescription = stringResource(labelRes),
            )
        }
    }
}

@Composable
private fun SearchBody(
    state: SearchUiState,
    actions: SearchActions,
    modifier: Modifier,
) {
    if (state.submittedQuery == null) {
        SearchHistoryView(
            recentSearches = state.recentSearches,
            actions = actions,
            modifier = modifier,
        )
    } else {
        SearchResultsView(
            state = state,
            actions = actions,
            modifier = modifier,
        )
    }
}
