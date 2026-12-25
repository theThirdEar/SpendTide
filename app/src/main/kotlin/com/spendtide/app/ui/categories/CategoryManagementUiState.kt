package com.spendtide.app.ui.categories

import com.spendtide.app.domain.backup.LedgerCategory
import com.spendtide.app.domain.category.CategoryType

internal enum class CategoryManagementError {
    NOT_FOUND,
    INVALID_NAME,
    NAME_CONFLICT,
    INVALID_ICON,
    PROTECTED,
    IN_USE,
    SORT_ORDER_LIMIT,
    INVALID_ORDER,
    UNKNOWN,
}

internal data class CategoryManagementUiState(
    val selectedType: CategoryType = CategoryType.EXPENSE,
    val active: List<LedgerCategory> = emptyList(),
    val archived: List<LedgerCategory> = emptyList(),
    val isLoading: Boolean = true,
    val error: CategoryManagementError? = null,
)

internal data class CategoryManagementActions(
    val onBack: () -> Unit = {},
    val onSelectType: (CategoryType) -> Unit = {},
    val onMoveUp: (String) -> Unit = {},
    val onMoveDown: (String) -> Unit = {},
    val onMoveTo: (String, Int) -> Unit = { _, _ -> },
    val onCreate: (String) -> Unit = {},
    val onRename: (String, String?) -> Unit = { _, _ -> },
    val onIconChanged: (String, String) -> Unit = { _, _ -> },
    val onArchive: (String) -> Unit = {},
    val onRestore: (String) -> Unit = {},
    val onDelete: (String) -> Unit = {},
    val onDismissError: () -> Unit = {},
)
