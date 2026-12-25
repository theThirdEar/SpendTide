@file:Suppress("FunctionNaming")

package com.spendtide.app.ui.categories

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
internal fun CategoryManagementDestination(
    onBack: () -> Unit,
    viewModel: CategoryManagementViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    CategoryManagementScreen(
        state = state,
        actions =
            CategoryManagementActions(
                onBack = onBack,
                onSelectType = viewModel::selectType,
                onMoveUp = viewModel::moveUp,
                onMoveDown = viewModel::moveDown,
                onMoveTo = viewModel::moveTo,
                onCreate = viewModel::create,
                onRename = viewModel::rename,
                onIconChanged = viewModel::changeIcon,
                onArchive = viewModel::archive,
                onRestore = viewModel::restore,
                onDelete = viewModel::delete,
                onDismissError = viewModel::dismissError,
            ),
    )
}
