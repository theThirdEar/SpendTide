@file:Suppress("FunctionNaming")
@file:OptIn(ExperimentalMaterial3Api::class)

package com.spendtide.app.ui.editor

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.spendtide.app.R
import com.spendtide.app.domain.backup.LedgerCategory
import com.spendtide.app.ui.icons.SpendTideIcons
import java.time.LocalDate

private const val CATEGORY_SHEET_HEIGHT_FRACTION = 0.92f

@Composable
internal fun RecordEditorScreen(
    state: RecordEditorUiState,
    actions: RecordEditorActions,
    categoryManagementContent: @Composable (onClose: () -> Unit) -> Unit = {},
) {
    var noteDialogOpen by rememberSaveable { mutableStateOf(false) }
    var dateDialogOpen by rememberSaveable { mutableStateOf(false) }
    var timeDialogOpen by rememberSaveable { mutableStateOf(false) }
    var categorySheetOpen by rememberSaveable { mutableStateOf(false) }
    var pendingDateEpochDay by rememberSaveable { mutableStateOf<Long?>(null) }
    val currentZoned = state.occurredAt.atZone(state.zone)
    RecordEditorBody(
        state = state,
        actions = actions,
        onNoteClick = { noteDialogOpen = true },
        onDateTimeClick = { dateDialogOpen = true },
        onManageCategories = { categorySheetOpen = true },
    )
    if (categorySheetOpen) {
        RecordEditorCategorySheet(
            onDismiss = { categorySheetOpen = false },
            content = categoryManagementContent,
        )
    }
    if (noteDialogOpen) {
        RecordEditorNoteDialog(
            initialNote = state.note,
            onDismiss = { noteDialogOpen = false },
            onConfirm = { note ->
                actions.onNoteChanged(note)
                noteDialogOpen = false
            },
        )
    }
    if (dateDialogOpen) {
        RecordEditorDatePickerDialog(
            initialDate = currentZoned.toLocalDate(),
            onDismiss = { dateDialogOpen = false },
            onConfirm = { date ->
                pendingDateEpochDay = date.toEpochDay()
                dateDialogOpen = false
                timeDialogOpen = true
            },
        )
    }
    if (timeDialogOpen) {
        RecordEditorTimePickerDialog(
            initialTime = currentZoned.toLocalTime(),
            onDismiss = {
                timeDialogOpen = false
                pendingDateEpochDay = null
            },
            onConfirm = { time ->
                val date = pendingDateEpochDay?.let { epochDay -> LocalDate.ofEpochDay(epochDay) }
                if (date != null) {
                    actions.onDateTimeSelected(date, time)
                }
                timeDialogOpen = false
                pendingDateEpochDay = null
            },
        )
    }
}

@Composable
private fun RecordEditorCategorySheet(
    onDismiss: () -> Unit,
    content: @Composable (onClose: () -> Unit) -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(CATEGORY_SHEET_HEIGHT_FRACTION)
                    .testTag("editor-categories-sheet"),
        ) {
            content(onDismiss)
        }
    }
}

@Composable
private fun RecordEditorBody(
    state: RecordEditorUiState,
    actions: RecordEditorActions,
    onNoteClick: () -> Unit,
    onDateTimeClick: () -> Unit,
    onManageCategories: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        RecordEditorTopBar(isEditing = state.isEditing, onBack = actions.onBack)
        val loadError = state.loadError
        when {
            state.isLoading -> {
                RecordEditorLoading(modifier = Modifier.fillMaxWidth().weight(1f))
            }

            loadError != null -> {
                RecordEditorLoadError(
                    error = loadError,
                    modifier = Modifier.fillMaxWidth().weight(1f),
                )
            }

            else -> {
                RecordEditorForm(
                    state = state,
                    actions = actions,
                    onNoteClick = onNoteClick,
                    onDateTimeClick = onDateTimeClick,
                    onManageCategories = onManageCategories,
                    modifier = Modifier.fillMaxWidth().weight(1f),
                )
            }
        }
    }
}

@Composable
@Suppress("LongParameterList")
private fun RecordEditorForm(
    state: RecordEditorUiState,
    actions: RecordEditorActions,
    onNoteClick: () -> Unit,
    onDateTimeClick: () -> Unit,
    onManageCategories: () -> Unit,
    modifier: Modifier,
) {
    Column(modifier = modifier) {
        RecordEditorTypeTabs(
            type = state.type,
            onTypeSelected = actions.onTypeSelected,
        )
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
        ) {
            RecordEditorAmountHeader(state = state, actions = actions)
            RecordEditorCategoryBlock(
                categories = state.categories,
                selectedCategoryId = state.selectedCategoryId,
                categoryNotice = state.categoryNotice,
                onCategorySelected = actions.onCategorySelected,
                onManageCategories = onManageCategories,
            )
            state.categoryError?.let { error ->
                RecordEditorErrorText(
                    error = error,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
            RecordEditorDetailsRow(
                note = state.note,
                occurredAt = state.occurredAt,
                zone = state.zone,
                onNoteClick = onNoteClick,
                onDateTimeClick = onDateTimeClick,
            )
            state.noteError?.let { error ->
                RecordEditorErrorText(
                    error = error,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
            state.timeError?.let { error ->
                RecordEditorErrorText(
                    error = error,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
        }
        state.saveError?.let { error ->
            RecordEditorErrorText(
                error = error,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            )
        }
        RecordEditorKeypad(
            enabled = !state.isSaving,
            actions = actions,
        )
    }
}

@Composable
private fun RecordEditorCategoryBlock(
    categories: List<LedgerCategory>,
    selectedCategoryId: String?,
    categoryNotice: RecordEditorCategoryNotice?,
    onCategorySelected: (String) -> Unit,
    onManageCategories: () -> Unit,
) {
    RecordEditorCategorySection(
        categories = categories,
        selectedCategoryId = selectedCategoryId,
        onCategorySelected = onCategorySelected,
        onManageCategories = onManageCategories,
    )
    categoryNotice?.let { notice ->
        RecordEditorCategoryNoticeText(
            notice = notice,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp),
        )
    }
}

@Composable
private fun RecordEditorTopBar(
    isEditing: Boolean,
    onBack: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(start = 4.dp, end = 16.dp, top = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack) {
            Icon(
                imageVector = SpendTideIcons.arrowBack,
                contentDescription = stringResource(R.string.action_back),
            )
        }
        Text(
            text =
                stringResource(
                    if (isEditing) R.string.editor_title_edit else R.string.editor_title_add,
                ),
            style = MaterialTheme.typography.titleLarge,
        )
    }
}

@Composable
private fun RecordEditorLoading(modifier: Modifier) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
    }
}

@Composable
private fun RecordEditorLoadError(
    error: RecordEditorError,
    modifier: Modifier,
) {
    Box(
        modifier = modifier.padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = stringResource(error.messageRes),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}
