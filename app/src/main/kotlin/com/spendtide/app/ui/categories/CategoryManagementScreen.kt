@file:Suppress("FunctionNaming", "MagicNumber", "LongMethod", "LongParameterList")

package com.spendtide.app.ui.categories

import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.spendtide.app.R
import com.spendtide.app.domain.backup.LedgerCategory
import com.spendtide.app.domain.category.CategoryType
import com.spendtide.app.ui.components.CategoryBadge
import com.spendtide.app.ui.components.categoryDisplayName
import com.spendtide.app.ui.icons.SpendTideIcons
import com.spendtide.app.ui.theme.SpendTideShapes
import kotlin.math.roundToInt

private val CATEGORY_ROW_HEIGHT = 72.dp
private val CATEGORY_ROW_HEIGHT_LARGE_FONT = 112.dp
private const val LARGE_FONT_SCALE = 1.3f

@Composable
internal fun CategoryManagementScreen(
    state: CategoryManagementUiState,
    actions: CategoryManagementActions,
) {
    var createOpen by rememberSaveable { mutableStateOf(false) }
    var renameTargetId by rememberSaveable { mutableStateOf<String?>(null) }
    var iconTargetId by rememberSaveable { mutableStateOf<String?>(null) }
    var deleteTargetId by rememberSaveable { mutableStateOf<String?>(null) }
    val renameTarget = (state.active + state.archived).firstOrNull { it.id == renameTargetId }
    val iconTarget = (state.active + state.archived).firstOrNull { it.id == iconTargetId }
    val deleteTarget = (state.active + state.archived).firstOrNull { it.id == deleteTargetId }

    Column(modifier = Modifier.fillMaxSize()) {
        CategoryTopBar(
            actions = actions,
            onCreateRequest = { createOpen = true },
        )
        CategoryTypeTabs(
            selectedType = state.selectedType,
            onSelectType = actions.onSelectType,
        )
        if (state.error != null) {
            CategoryErrorBanner(
                error = state.error,
                onDismiss = actions.onDismissError,
            )
        }
        when {
            state.isLoading -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }
            }

            else -> {
                CategoryManagementList(
                    state = state,
                    actions = actions,
                    onRenameRequest = { target ->
                        renameTargetId = target.id
                    },
                    onIconRequest = { target ->
                        iconTargetId = target.id
                    },
                    onDeleteRequest = { target ->
                        deleteTargetId = target.id
                    },
                )
            }
        }
    }

    if (createOpen) {
        CategoryNameDialog(
            title = stringResource(R.string.categories_add),
            initialName = "",
            allowEmpty = false,
            emptyHint = null,
            onDismiss = { createOpen = false },
            onSave = { name ->
                if (name != null) actions.onCreate(name)
                createOpen = false
            },
        )
    }
    if (renameTarget != null) {
        val defaultName = categoryDisplayName(renameTarget.copy(name = null))
        CategoryNameDialog(
            title = stringResource(R.string.categories_rename),
            initialName = renameTarget.name.orEmpty(),
            allowEmpty = renameTarget.builtinKey != null,
            emptyHint =
                if (renameTarget.builtinKey != null) {
                    stringResource(R.string.categories_default_name_hint, defaultName)
                } else {
                    null
                },
            onDismiss = { renameTargetId = null },
            onSave = { name ->
                actions.onRename(renameTarget.id, name)
                renameTargetId = null
            },
        )
    }
    if (iconTarget != null) {
        CategoryIconDialog(
            currentIconKey = iconTarget.iconKey,
            onDismiss = { iconTargetId = null },
            onSelect = { iconKey ->
                actions.onIconChanged(iconTarget.id, iconKey)
                iconTargetId = null
            },
        )
    }
    if (deleteTarget != null) {
        CategoryDeleteDialog(
            onDismiss = { deleteTargetId = null },
            onConfirm = {
                actions.onDelete(deleteTarget.id)
                deleteTargetId = null
            },
        )
    }
}

@Composable
private fun CategoryTopBar(
    actions: CategoryManagementActions,
    onCreateRequest: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 4.dp, end = 8.dp, top = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(
            onClick = actions.onBack,
            modifier = Modifier.testTag("categories-back"),
        ) {
            Icon(
                imageVector = SpendTideIcons.arrowBack,
                contentDescription = stringResource(R.string.action_back),
            )
        }
        Text(
            text = stringResource(R.string.categories_title),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.weight(1f),
        )
        IconButton(
            onClick = onCreateRequest,
            modifier = Modifier.testTag("categories-add"),
        ) {
            Icon(
                imageVector = SpendTideIcons.add,
                contentDescription = stringResource(R.string.categories_add),
            )
        }
    }
}

@Composable
private fun CategoryTypeTabs(
    selectedType: CategoryType,
    onSelectType: (CategoryType) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        CategoryType.entries.forEach { type ->
            FilterChip(
                selected = selectedType == type,
                onClick = { onSelectType(type) },
                label = {
                    Text(
                        stringResource(
                            if (type == CategoryType.EXPENSE) {
                                R.string.editor_type_expense
                            } else {
                                R.string.editor_type_income
                            },
                        ),
                    )
                },
                modifier =
                    Modifier.testTag(
                        if (type == CategoryType.EXPENSE) {
                            "categories-tab-expense"
                        } else {
                            "categories-tab-income"
                        },
                    ),
            )
        }
    }
}

@Composable
private fun CategoryErrorBanner(
    error: CategoryManagementError,
    onDismiss: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp).testTag("categories-error"),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
    ) {
        Row(
            modifier = Modifier.padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = categoryErrorMessage(error),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = onDismiss) {
                Icon(
                    imageVector = SpendTideIcons.close,
                    contentDescription = stringResource(R.string.action_close),
                )
            }
        }
    }
}

@Composable
private fun categoryErrorMessage(error: CategoryManagementError): String =
    stringResource(
        when (error) {
            CategoryManagementError.NOT_FOUND -> R.string.categories_error_not_found
            CategoryManagementError.INVALID_NAME -> R.string.categories_error_invalid_name
            CategoryManagementError.NAME_CONFLICT -> R.string.categories_error_name_conflict
            CategoryManagementError.INVALID_ICON -> R.string.categories_error_invalid_icon
            CategoryManagementError.PROTECTED -> R.string.categories_error_protected
            CategoryManagementError.IN_USE -> R.string.categories_error_in_use
            CategoryManagementError.SORT_ORDER_LIMIT -> R.string.categories_error_sort_order
            CategoryManagementError.INVALID_ORDER -> R.string.categories_error_invalid_order
            CategoryManagementError.UNKNOWN -> R.string.categories_error_unknown
        },
    )

@Composable
private fun CategoryManagementList(
    state: CategoryManagementUiState,
    actions: CategoryManagementActions,
    onRenameRequest: (LedgerCategory) -> Unit,
    onIconRequest: (LedgerCategory) -> Unit,
    onDeleteRequest: (LedgerCategory) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 32.dp),
    ) {
        if (state.active.isNotEmpty()) {
            item(key = "categories-drag-hint") {
                Text(
                    text = stringResource(R.string.categories_drag_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
            }
            itemsIndexed(
                items = state.active,
                key = { _, category -> category.id },
            ) { index, category ->
                CategoryRow(
                    category = category,
                    index = index,
                    activeCount = state.active.size,
                    actions = actions,
                    onRenameRequest = onRenameRequest,
                    onIconRequest = onIconRequest,
                    onDeleteRequest = onDeleteRequest,
                )
            }
        } else {
            item(key = "categories-empty") {
                Text(
                    text = stringResource(R.string.categories_empty),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 24.dp),
                )
            }
        }
        if (state.archived.isNotEmpty()) {
            item(key = "categories-archived-header") {
                Text(
                    text = stringResource(R.string.categories_archived_header, state.archived.size),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 16.dp, bottom = 4.dp),
                )
            }
            items(
                items = state.archived,
                key = { category -> "archived-${category.id}" },
            ) { category ->
                CategoryRow(
                    category = category,
                    index = -1,
                    activeCount = 0,
                    actions = actions,
                    onRenameRequest = onRenameRequest,
                    onIconRequest = onIconRequest,
                    onDeleteRequest = onDeleteRequest,
                )
            }
        }
    }
}

@Composable
private fun CategoryRow(
    category: LedgerCategory,
    index: Int,
    activeCount: Int,
    actions: CategoryManagementActions,
    onRenameRequest: (LedgerCategory) -> Unit,
    onIconRequest: (LedgerCategory) -> Unit,
    onDeleteRequest: (LedgerCategory) -> Unit,
) {
    val active = category.archivedAt == null
    val name = categoryDisplayName(category)
    var menuOpen by remember { mutableStateOf(false) }
    var dragging by remember { mutableStateOf(false) }
    var dragOffset by remember { mutableStateOf(0f) }
    val largeFont = LocalDensity.current.fontScale >= LARGE_FONT_SCALE
    val rowHeight = if (largeFont) CATEGORY_ROW_HEIGHT_LARGE_FONT else CATEGORY_ROW_HEIGHT
    val rowHeightPx = with(LocalDensity.current) { rowHeight.toPx() }
    val dragModifier =
        if (active) {
            Modifier.pointerInput(category.id, index, activeCount) {
                detectDragGesturesAfterLongPress(
                    onDragStart = {
                        dragging = true
                        dragOffset = 0f
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        dragOffset += dragAmount.y
                    },
                    onDragEnd = {
                        val target =
                            (index + (dragOffset / rowHeightPx).roundToInt())
                                .coerceIn(0, (activeCount - 1).coerceAtLeast(0))
                        if (target != index) actions.onMoveTo(category.id, target)
                        dragging = false
                        dragOffset = 0f
                    },
                    onDragCancel = {
                        dragging = false
                        dragOffset = 0f
                    },
                )
            }
        } else {
            Modifier
        }

    Box(
        modifier =
            Modifier
                .fillMaxWidth()
                .height(rowHeight)
                .zIndex(if (dragging) 1f else 0f)
                .graphicsLayer { translationY = if (dragging) dragOffset else 0f }
                .then(dragModifier)
                .testTag("categories-row-${category.id}"),
    ) {
        Surface(
            modifier = Modifier.fillMaxSize().padding(vertical = 4.dp),
            shape = SpendTideShapes.row,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
            Row(
                modifier = Modifier.fillMaxSize().padding(start = 8.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CategoryBadge(category = category, size = 40.dp)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = if (largeFont) 2 else 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (active) {
                    IconButton(
                        onClick = { actions.onMoveUp(category.id) },
                        enabled = index > 0,
                        modifier = Modifier.testTag("categories-up-${category.id}"),
                    ) {
                        Icon(
                            imageVector = SpendTideIcons.chevronLeft,
                            contentDescription = stringResource(R.string.categories_move_up, name),
                            modifier = Modifier.rotate(90f),
                        )
                    }
                    IconButton(
                        onClick = { actions.onMoveDown(category.id) },
                        enabled = index < activeCount - 1,
                        modifier = Modifier.testTag("categories-down-${category.id}"),
                    ) {
                        Icon(
                            imageVector = SpendTideIcons.chevronLeft,
                            contentDescription = stringResource(R.string.categories_move_down, name),
                            modifier = Modifier.rotate(-90f),
                        )
                    }
                }
                Box {
                    IconButton(
                        onClick = { menuOpen = true },
                        modifier = Modifier.testTag("categories-more-${category.id}"),
                    ) {
                        Icon(
                            imageVector = SpendTideIcons.more,
                            contentDescription = stringResource(R.string.categories_more, name),
                        )
                    }
                    CategoryMenu(
                        category = category,
                        active = active,
                        expanded = menuOpen,
                        onDismiss = { menuOpen = false },
                        onRename = {
                            menuOpen = false
                            onRenameRequest(category)
                        },
                        onChangeIcon = {
                            menuOpen = false
                            onIconRequest(category)
                        },
                        onResetName = {
                            menuOpen = false
                            actions.onRename(category.id, null)
                        },
                        onArchive = {
                            menuOpen = false
                            actions.onArchive(category.id)
                        },
                        onRestore = {
                            menuOpen = false
                            actions.onRestore(category.id)
                        },
                        onDelete = {
                            menuOpen = false
                            onDeleteRequest(category)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun CategoryMenu(
    category: LedgerCategory,
    active: Boolean,
    expanded: Boolean,
    onDismiss: () -> Unit,
    onRename: () -> Unit,
    onChangeIcon: () -> Unit,
    onResetName: () -> Unit,
    onArchive: () -> Unit,
    onRestore: () -> Unit,
    onDelete: () -> Unit,
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
    ) {
        DropdownMenuItem(
            text = { Text(stringResource(R.string.categories_rename)) },
            leadingIcon = { MenuIcon(SpendTideIcons.edit) },
            onClick = onRename,
        )
        DropdownMenuItem(
            text = { Text(stringResource(R.string.categories_change_icon)) },
            leadingIcon = { MenuIcon(SpendTideIcons.image) },
            onClick = onChangeIcon,
        )
        if (category.builtinKey != null && category.name != null) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.categories_reset_name)) },
                leadingIcon = { MenuIcon(SpendTideIcons.refresh) },
                onClick = onResetName,
            )
        }
        if (active && !category.isSystem) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.categories_archive)) },
                leadingIcon = { MenuIcon(SpendTideIcons.archive) },
                onClick = onArchive,
            )
        }
        if (!active) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.categories_restore)) },
                leadingIcon = { MenuIcon(SpendTideIcons.exportData) },
                onClick = onRestore,
            )
        }
        if (category.builtinKey == null) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.action_delete)) },
                leadingIcon = { MenuIcon(SpendTideIcons.delete) },
                colors =
                    MenuDefaults.itemColors(
                        textColor = MaterialTheme.colorScheme.error,
                        leadingIconColor = MaterialTheme.colorScheme.error,
                    ),
                onClick = onDelete,
            )
        }
    }
}

@Composable
private fun MenuIcon(icon: ImageVector) {
    Icon(
        imageVector = icon,
        contentDescription = null,
        tint = LocalContentColor.current,
    )
}
