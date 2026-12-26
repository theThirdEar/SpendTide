package com.spendtide.app.ui.editor

import androidx.lifecycle.SavedStateHandle
import com.spendtide.app.core.AmountInput
import com.spendtide.app.domain.backup.LedgerCategory
import com.spendtide.app.domain.backup.LedgerRecord
import com.spendtide.app.domain.category.CategoryType
import com.spendtide.app.domain.preferences.UserPreferences
import java.time.Clock
import java.time.Instant
import java.time.ZoneId

private val DRAFT_KEYS =
    listOf(
        RecordEditorViewModel.TYPE_KEY,
        RecordEditorViewModel.AMOUNT_KEY,
        RecordEditorViewModel.CATEGORY_KEY,
        RecordEditorViewModel.OCCURRED_AT_KEY,
        RecordEditorViewModel.NOTE_KEY,
    )

internal data class RecordEditorInitialRequest(
    val recordId: String?,
    val record: LedgerRecord?,
    val categories: List<LedgerCategory>,
    val preferences: UserPreferences,
    val savedStateHandle: SavedStateHandle,
    val clock: Clock,
    val zone: ZoneId,
)

internal fun availableRecordEditorCategories(
    type: CategoryType,
    categories: List<LedgerCategory>,
    originalRecord: LedgerRecord?,
): List<LedgerCategory> =
    categories
        .filter { category ->
            category.type == type &&
                (
                    category.archivedAt == null ||
                        (
                            originalRecord != null &&
                                originalRecord.categoryId == category.id &&
                                originalRecord.type == type
                        )
                )
        }.sortedWith(compareBy({ it.sortOrder }, { it.id }))

internal fun preferredRecordEditorCategoryId(
    type: CategoryType,
    categories: List<LedgerCategory>,
    preferences: UserPreferences,
): String? {
    val active = availableRecordEditorCategories(type, categories, originalRecord = null)
    val remembered =
        if (type == CategoryType.EXPENSE) {
            preferences.lastExpenseCategoryId
        } else {
            preferences.lastIncomeCategoryId
        }
    val rememberedCategory = active.firstOrNull { it.id == remembered }
    val systemCategory = active.firstOrNull { it.isSystem }
    return (rememberedCategory ?: systemCategory ?: active.firstOrNull())?.id
}

internal fun buildInitialRecordEditorState(request: RecordEditorInitialRequest): RecordEditorUiState {
    val handle = request.savedStateHandle
    val record = request.record
    val hasDraft = DRAFT_KEYS.any(handle::contains)
    val type = draftType(handle, record, hasDraft)
    val amount = draftAmount(handle, record, hasDraft)
    val occurredAt = draftOccurredAt(handle, record, hasDraft, request.clock.instant())
    val note = draftNote(handle, record, hasDraft)
    val requestedCategoryId = draftCategoryId(handle, record, hasDraft)
    val categories = availableRecordEditorCategories(type, request.categories, record)
    val requestedAvailable =
        requestedCategoryId != null && categories.any { category -> category.id == requestedCategoryId }
    val preferredCategoryId =
        preferredRecordEditorCategoryId(type, request.categories, request.preferences)
    val selectedCategoryId = if (requestedAvailable) requestedCategoryId else preferredCategoryId
    val categoryNotice =
        when {
            requestedCategoryId == null || requestedAvailable -> null
            preferredCategoryId != null -> RecordEditorCategoryNotice.FALLBACK
            else -> RecordEditorCategoryNotice.CLEARED
        }
    return RecordEditorUiState(
        isEditing = request.recordId != null,
        isLoading = false,
        type = type,
        amount = amount,
        selectedCategoryId = selectedCategoryId,
        categories = categories,
        categoryNotice = categoryNotice,
        occurredAt = occurredAt,
        note = note,
        hideMoney = request.preferences.hideMoney,
        revealMoney = false,
        zone = request.zone,
    )
}

private fun draftType(
    handle: SavedStateHandle,
    record: LedgerRecord?,
    hasDraft: Boolean,
): CategoryType {
    val stored =
        if (hasDraft) {
            handle
                .get<String>(RecordEditorViewModel.TYPE_KEY)
                ?.let { value -> runCatching { CategoryType.valueOf(value) }.getOrNull() }
        } else {
            null
        }
    return stored ?: record?.type ?: CategoryType.EXPENSE
}

private fun draftAmount(
    handle: SavedStateHandle,
    record: LedgerRecord?,
    hasDraft: Boolean,
): AmountInput =
    if (hasDraft) {
        AmountInput(handle.get<String>(RecordEditorViewModel.AMOUNT_KEY).orEmpty())
    } else {
        record?.let { AmountInput.fromMinor(it.amountMinor) } ?: AmountInput()
    }

private fun draftOccurredAt(
    handle: SavedStateHandle,
    record: LedgerRecord?,
    hasDraft: Boolean,
    fallback: Instant,
): Instant =
    if (hasDraft) {
        handle
            .get<Long>(RecordEditorViewModel.OCCURRED_AT_KEY)
            ?.let { Instant.ofEpochMilli(it) } ?: fallback
    } else {
        record?.occurredAt ?: fallback
    }

private fun draftNote(
    handle: SavedStateHandle,
    record: LedgerRecord?,
    hasDraft: Boolean,
): String =
    if (hasDraft) {
        handle.get<String>(RecordEditorViewModel.NOTE_KEY).orEmpty()
    } else {
        record?.note.orEmpty()
    }

private fun draftCategoryId(
    handle: SavedStateHandle,
    record: LedgerRecord?,
    hasDraft: Boolean,
): String? =
    if (hasDraft) {
        handle.get<String>(RecordEditorViewModel.CATEGORY_KEY)
    } else {
        record?.categoryId
    }

internal fun persistRecordEditorDraft(
    savedStateHandle: SavedStateHandle,
    state: RecordEditorUiState,
) {
    savedStateHandle[RecordEditorViewModel.TYPE_KEY] = state.type.name
    savedStateHandle[RecordEditorViewModel.AMOUNT_KEY] = state.amount.text
    if (state.selectedCategoryId == null) {
        savedStateHandle.remove<String>(RecordEditorViewModel.CATEGORY_KEY)
    } else {
        savedStateHandle[RecordEditorViewModel.CATEGORY_KEY] = state.selectedCategoryId
    }
    savedStateHandle[RecordEditorViewModel.OCCURRED_AT_KEY] = state.occurredAt.toEpochMilli()
    savedStateHandle[RecordEditorViewModel.NOTE_KEY] = state.note
}

internal fun RecordEditorUiState.isReadyForEditing(): Boolean = !isLoading && loadError == null && !isSaving
