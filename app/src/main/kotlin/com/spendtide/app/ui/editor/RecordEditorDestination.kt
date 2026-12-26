@file:Suppress("FunctionNaming")

package com.spendtide.app.ui.editor

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.spendtide.app.ui.categories.CategoryManagementDestination

@Composable
internal fun RecordEditorDestination(
    onBack: () -> Unit,
    onSaved: () -> Unit,
    viewModel: RecordEditorViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val currentOnSaved by rememberUpdatedState(onSaved)
    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            if (event is RecordEditorEvent.Saved) {
                currentOnSaved()
            }
        }
    }
    RecordEditorScreen(
        state = state,
        actions =
            RecordEditorActions(
                onBack = onBack,
                onTypeSelected = viewModel::onTypeSelected,
                onKeypadKey = viewModel::onKeypadKey,
                onCategorySelected = viewModel::onCategorySelected,
                onDateTimeSelected = viewModel::onDateTimeSelected,
                onNoteChanged = viewModel::onNoteChanged,
                onToggleReveal = viewModel::toggleRevealMoney,
                onSave = viewModel::save,
            ),
        categoryManagementContent = { onClose ->
            CategoryManagementDestination(
                onBack = onClose,
                initialType = state.type,
            )
        },
    )
}
