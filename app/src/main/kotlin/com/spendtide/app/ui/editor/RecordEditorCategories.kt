@file:Suppress("FunctionNaming")

package com.spendtide.app.ui.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spendtide.app.R
import com.spendtide.app.domain.backup.LedgerCategory
import com.spendtide.app.ui.components.CategoryBadge
import com.spendtide.app.ui.components.categoryDisplayName
import com.spendtide.app.ui.icons.SpendTideIcons
import com.spendtide.app.ui.theme.SpendTideShapes

private const val CATEGORY_ROWS = 2
private const val LARGE_FONT_SCALE_1_3 = 1.3f
private const val LARGE_FONT_SCALE_1_8 = 1.8f
private const val CATEGORY_COLUMNS_DEFAULT = 5
private const val CATEGORY_COLUMNS_LARGE = 4
private const val CATEGORY_COLUMNS_EXTRA_LARGE = 3
private const val CATEGORY_LABEL_MAX_LINES_DEFAULT = 1
private const val CATEGORY_LABEL_MAX_LINES_LARGE = 2
private val CATEGORY_PAGER_HEIGHT_DEFAULT = 160.dp
private val CATEGORY_PAGER_HEIGHT_LARGE_FONT = 240.dp

@Composable
internal fun RecordEditorCategorySection(
    categories: List<LedgerCategory>,
    selectedCategoryId: String?,
    onCategorySelected: (String) -> Unit,
    onManageCategories: () -> Unit,
) {
    val largeFont = LocalDensity.current.fontScale >= LARGE_FONT_SCALE_1_3
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = if (largeFont) 4.dp else 8.dp, top = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CategorySectionLabel(modifier = Modifier.weight(1f))
            if (largeFont) {
                IconButton(
                    onClick = onManageCategories,
                    modifier = Modifier.testTag("editor-manage-categories"),
                ) {
                    Icon(
                        imageVector = SpendTideIcons.edit,
                        contentDescription = stringResource(R.string.editor_categories_manage),
                    )
                }
            } else {
                ManageCategoriesButton(onClick = onManageCategories)
            }
        }
        RecordEditorCategoryPager(
            categories = categories,
            selectedCategoryId = selectedCategoryId,
            onCategorySelected = onCategorySelected,
        )
    }
}

@Composable
private fun CategorySectionLabel(modifier: Modifier = Modifier) {
    Text(
        text = stringResource(R.string.editor_categories_label),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier,
    )
}

@Composable
private fun ManageCategoriesButton(onClick: () -> Unit) {
    TextButton(
        onClick = onClick,
        modifier = Modifier.testTag("editor-manage-categories"),
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
    ) {
        Icon(
            imageVector = SpendTideIcons.edit,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(4.dp))
        Text(stringResource(R.string.editor_categories_manage))
    }
}

@Composable
internal fun RecordEditorCategoryNoticeText(
    notice: RecordEditorCategoryNotice,
    modifier: Modifier = Modifier,
) {
    Text(
        text = stringResource(notice.messageRes),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.testTag("editor-category-notice"),
    )
}

@Composable
internal fun RecordEditorCategoryPager(
    categories: List<LedgerCategory>,
    selectedCategoryId: String?,
    onCategorySelected: (String) -> Unit,
) {
    if (categories.isEmpty()) {
        Text(
            text = stringResource(R.string.editor_categories_empty),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
        )
        return
    }
    val fontScale = LocalDensity.current.fontScale
    val columns =
        when {
            fontScale >= LARGE_FONT_SCALE_1_8 -> CATEGORY_COLUMNS_EXTRA_LARGE
            fontScale >= LARGE_FONT_SCALE_1_3 -> CATEGORY_COLUMNS_LARGE
            else -> CATEGORY_COLUMNS_DEFAULT
        }
    val pageSize = columns * CATEGORY_ROWS
    val pagerHeight =
        if (fontScale >= LARGE_FONT_SCALE_1_3) {
            CATEGORY_PAGER_HEIGHT_LARGE_FONT
        } else {
            CATEGORY_PAGER_HEIGHT_DEFAULT
        }
    val pages = remember(categories, pageSize) { categories.chunked(pageSize) }
    val selectedIndex = categories.indexOfFirst { it.id == selectedCategoryId }
    val initialPage = if (selectedIndex >= 0) selectedIndex / pageSize else 0
    key(categories, pageSize) {
        val pagerState =
            rememberPagerState(
                initialPage = initialPage,
                pageCount = { pages.size },
            )
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxWidth().height(pagerHeight).testTag("editor-category-pager"),
                pageSpacing = 8.dp,
            ) { pageIndex ->
                CategoryPage(
                    items = pages[pageIndex],
                    columns = columns,
                    selectedCategoryId = selectedCategoryId,
                    onCategorySelected = onCategorySelected,
                )
            }
            if (pages.size > 1) {
                CategoryPageIndicator(pageCount = pages.size, currentPage = pagerState.currentPage)
            }
        }
    }
}

@Composable
private fun CategoryPage(
    items: List<LedgerCategory>,
    columns: Int,
    selectedCategoryId: String?,
    onCategorySelected: (String) -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        repeat(CATEGORY_ROWS) { rowIndex ->
            Row(modifier = Modifier.fillMaxWidth().weight(1f)) {
                repeat(columns) { columnIndex ->
                    val index = rowIndex * columns + columnIndex
                    if (index < items.size) {
                        val category = items[index]
                        CategoryCell(
                            category = category,
                            selected = category.id == selectedCategoryId,
                            onClick = { onCategorySelected(category.id) },
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                        )
                    } else {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryCell(
    category: LedgerCategory,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier,
) {
    val background = if (selected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent
    val displayName = categoryDisplayName(category)
    val maxLines =
        if (LocalDensity.current.fontScale >= LARGE_FONT_SCALE_1_3 || displayName.contains(' ')) {
            CATEGORY_LABEL_MAX_LINES_LARGE
        } else {
            CATEGORY_LABEL_MAX_LINES_DEFAULT
        }
    Column(
        modifier =
            modifier
                .padding(4.dp)
                .clip(SpendTideShapes.badge)
                .background(background)
                .selectable(
                    selected = selected,
                    onClick = onClick,
                    role = Role.RadioButton,
                ).testTag("editor-category-${category.id}"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        CategoryBadgeWithSelection(category = category, selected = selected)
        Spacer(Modifier.height(4.dp))
        Text(
            text = displayName,
            style = MaterialTheme.typography.labelSmall,
            color =
                if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
            maxLines = maxLines,
            textAlign = TextAlign.Center,
            overflow = TextOverflow.Ellipsis,
            autoSize =
                TextAutoSize.StepBased(
                    minFontSize = 9.sp,
                    maxFontSize = MaterialTheme.typography.labelSmall.fontSize,
                    stepSize = 0.5.sp,
                ),
        )
    }
}

@Composable
private fun CategoryBadgeWithSelection(
    category: LedgerCategory,
    selected: Boolean,
) {
    Box(modifier = Modifier.size(40.dp), contentAlignment = Alignment.Center) {
        CategoryBadge(category = category, size = 36.dp)
        if (selected) {
            Box(
                modifier =
                    Modifier
                        .align(Alignment.TopEnd)
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = SpendTideIcons.check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(10.dp),
                )
            }
        }
    }
}

@Composable
private fun CategoryPageIndicator(
    pageCount: Int,
    currentPage: Int,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(pageCount) { page ->
            Box(
                modifier =
                    Modifier
                        .padding(horizontal = 3.dp)
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(
                            if (page == currentPage) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            },
                        ),
            )
        }
    }
}
