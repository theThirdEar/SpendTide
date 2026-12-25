@file:Suppress("FunctionNaming")

package com.spendtide.app.ui.detail

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
internal fun RecordDetailDestination(
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onDeleted: () -> Unit,
    viewModel: RecordDetailViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val currentOnDeleted by rememberUpdatedState(onDeleted)
    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            if (event is RecordDetailEvent.Deleted) {
                currentOnDeleted()
            }
        }
    }
    RecordDetailScreen(
        state = state,
        actions =
            RecordDetailActions(
                onBack = onBack,
                onEdit = onEdit,
                onDelete = viewModel::delete,
                onToggleReveal = viewModel::toggleRevealMoney,
            ),
    )
}
