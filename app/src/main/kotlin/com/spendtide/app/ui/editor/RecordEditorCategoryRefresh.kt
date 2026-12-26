package com.spendtide.app.ui.editor

import com.spendtide.app.domain.backup.LedgerCategory
import com.spendtide.app.domain.backup.LedgerRecord
import com.spendtide.app.domain.preferences.UserPreferences

internal data class RecordEditorCategoryRefresh(
    val state: RecordEditorUiState,
    val selectionStillAvailable: Boolean,
)

internal fun refreshRecordEditorCategories(
    state: RecordEditorUiState,
    categories: List<LedgerCategory>,
    originalRecord: LedgerRecord?,
    preferences: UserPreferences,
): RecordEditorCategoryRefresh {
    val available = availableRecordEditorCategories(state.type, categories, originalRecord)
    val selectedId = state.selectedCategoryId
    val selectedAvailable = selectedId != null && available.any { category -> category.id == selectedId }
    if (selectedAvailable) {
        return RecordEditorCategoryRefresh(
            state = state.copy(categories = available, categoryError = null),
            selectionStillAvailable = true,
        )
    }
    val fallback = preferredRecordEditorCategoryId(state.type, categories, preferences)
    val notice =
        when {
            selectedId == null -> null
            fallback != null -> RecordEditorCategoryNotice.FALLBACK
            else -> RecordEditorCategoryNotice.CLEARED
        }
    return RecordEditorCategoryRefresh(
        state =
            state.copy(
                categories = available,
                selectedCategoryId = fallback,
                categoryError = if (fallback == null) state.categoryError else null,
                categoryNotice = notice,
            ),
        selectionStillAvailable = false,
    )
}
