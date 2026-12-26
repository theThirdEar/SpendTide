@file:Suppress("FunctionNaming")

package com.spendtide.app.ui.categories

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.spendtide.app.domain.category.CategoryType

@Composable
internal fun CategoryManagementDestination(
    onBack: () -> Unit,
    initialType: CategoryType? = null,
    viewModel: CategoryManagementViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(initialType) {
        if (initialType != null) {
            viewModel.selectType(initialType)
        }
    }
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
