@file:Suppress("FunctionNaming")

package com.spendtide.app.ui.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.spendtide.app.R
import com.spendtide.app.domain.category.CategoryType
import com.spendtide.app.ui.components.CategoryBadge
import com.spendtide.app.ui.components.MoneyText
import com.spendtide.app.ui.components.categoryDisplayName
import com.spendtide.app.ui.icons.SpendTideIcons

@Composable
internal fun RecordEditorTypeTabs(
    type: CategoryType,
    onTypeSelected: (CategoryType) -> Unit,
) {
    TabRow(selectedTabIndex = if (type == CategoryType.EXPENSE) 0 else 1) {
        Tab(
            selected = type == CategoryType.EXPENSE,
            onClick = { onTypeSelected(CategoryType.EXPENSE) },
            text = { Text(stringResource(R.string.editor_type_expense)) },
        )
        Tab(
            selected = type == CategoryType.INCOME,
            onClick = { onTypeSelected(CategoryType.INCOME) },
            text = { Text(stringResource(R.string.editor_type_income)) },
        )
    }
}

@Composable
internal fun RecordEditorAmountHeader(
    state: RecordEditorUiState,
    actions: RecordEditorActions,
) {
    val selectedCategory = state.categories.firstOrNull { it.id == state.selectedCategoryId }
    val visible = !state.hideMoney || state.revealMoney
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CategoryBadge(category = selectedCategory, size = 40.dp)
            Spacer(Modifier.width(8.dp))
            Text(
                text = categoryDisplayName(selectedCategory),
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MoneyText(
                display = "¥" + state.amount.text.ifEmpty { "0" },
                visible = visible,
                modifier = Modifier.testTag("editor-amount"),
                style = MaterialTheme.typography.headlineMedium,
            )
            if (state.hideMoney) {
                val labelRes =
                    if (state.revealMoney) {
                        R.string.action_hide_amounts
                    } else {
                        R.string.action_show_amounts
                    }
                IconButton(onClick = actions.onToggleReveal) {
                    Icon(
                        imageVector =
                            if (state.revealMoney) SpendTideIcons.visibilityOff else SpendTideIcons.visibility,
                        contentDescription = stringResource(labelRes),
                    )
                }
            }
        }
        state.amountError?.let { error ->
            RecordEditorErrorText(error)
        }
    }
}
