@file:Suppress("FunctionNaming")

package com.spendtide.app.ui.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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

private const val CATEGORY_PAGE_SIZE = 10
private const val CATEGORY_COLUMNS = 5
private const val CATEGORY_ROWS = 2
private val CATEGORY_PAGER_HEIGHT = 160.dp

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
    val pages = remember(categories) { categories.chunked(CATEGORY_PAGE_SIZE) }
    val selectedIndex = categories.indexOfFirst { it.id == selectedCategoryId }
    val initialPage = if (selectedIndex >= 0) selectedIndex / CATEGORY_PAGE_SIZE else 0
    key(categories) {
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
                modifier = Modifier.fillMaxWidth().height(CATEGORY_PAGER_HEIGHT),
                pageSpacing = 8.dp,
            ) { pageIndex ->
                CategoryPage(
                    items = pages[pageIndex],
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
    selectedCategoryId: String?,
    onCategorySelected: (String) -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        repeat(CATEGORY_ROWS) { rowIndex ->
            Row(modifier = Modifier.fillMaxWidth().weight(1f)) {
                repeat(CATEGORY_COLUMNS) { columnIndex ->
                    val index = rowIndex * CATEGORY_COLUMNS + columnIndex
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
    val maxLines = if (displayName.contains(' ')) 2 else 1
    Column(
        modifier =
            modifier
                .padding(4.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(background)
                .selectable(
                    selected = selected,
                    onClick = onClick,
                    role = Role.RadioButton,
                ).testTag("editor-category-${category.id}"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        CategoryBadge(category = category, size = 36.dp)
        Spacer(Modifier.height(2.dp))
        Text(
            text = displayName,
            style = MaterialTheme.typography.labelSmall,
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
