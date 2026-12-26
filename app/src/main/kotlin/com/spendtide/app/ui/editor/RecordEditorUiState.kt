package com.spendtide.app.ui.editor

import androidx.annotation.StringRes
import com.spendtide.app.R
import com.spendtide.app.core.AmountInput
import com.spendtide.app.domain.backup.LedgerCategory
import com.spendtide.app.domain.category.CategoryType
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

internal enum class RecordEditorError {
    AMOUNT_INVALID,
    CATEGORY_REQUIRED,
    NOTE_TOO_LONG,
    TIME_OUT_OF_RANGE,
    LOAD_FAILED,
    RECORD_NOT_FOUND,
    SAVE_FAILED,
}

internal enum class RecordEditorCategoryNotice {
    FALLBACK,
    CLEARED,
}

@get:StringRes
internal val RecordEditorCategoryNotice.messageRes: Int
    get() =
        when (this) {
            RecordEditorCategoryNotice.FALLBACK -> R.string.editor_category_notice_fallback
            RecordEditorCategoryNotice.CLEARED -> R.string.editor_category_notice_cleared
        }

@get:StringRes
internal val RecordEditorError.messageRes: Int
    get() =
        when (this) {
            RecordEditorError.AMOUNT_INVALID -> R.string.editor_error_amount
            RecordEditorError.CATEGORY_REQUIRED -> R.string.editor_error_category
            RecordEditorError.NOTE_TOO_LONG -> R.string.editor_error_note
            RecordEditorError.TIME_OUT_OF_RANGE -> R.string.editor_error_time
            RecordEditorError.LOAD_FAILED -> R.string.editor_error_load
            RecordEditorError.RECORD_NOT_FOUND -> R.string.editor_error_not_found
            RecordEditorError.SAVE_FAILED -> R.string.editor_error_save
        }

internal sealed interface RecordEditorEvent {
    data object Saved : RecordEditorEvent
}

internal sealed interface RecordEditorKeypadKey {
    data class Digit(
        val value: Char,
    ) : RecordEditorKeypadKey

    data object Decimal : RecordEditorKeypadKey

    data object Backspace : RecordEditorKeypadKey

    data object Clear : RecordEditorKeypadKey
}

internal data class RecordEditorActions(
    val onBack: () -> Unit = {},
    val onTypeSelected: (CategoryType) -> Unit = {},
    val onKeypadKey: (RecordEditorKeypadKey) -> Unit = {},
    val onCategorySelected: (String) -> Unit = {},
    val onDateTimeSelected: (LocalDate, LocalTime) -> Unit = { _, _ -> },
    val onNoteChanged: (String) -> Unit = {},
    val onToggleReveal: () -> Unit = {},
    val onSave: () -> Unit = {},
)

internal data class RecordEditorUiState(
    val isEditing: Boolean = false,
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val type: CategoryType = CategoryType.EXPENSE,
    val amount: AmountInput = AmountInput(),
    val selectedCategoryId: String? = null,
    val categories: List<LedgerCategory> = emptyList(),
    val occurredAt: Instant = Instant.EPOCH,
    val note: String = "",
    val hideMoney: Boolean = false,
    val revealMoney: Boolean = false,
    val zone: ZoneId = ZoneId.systemDefault(),
    val amountError: RecordEditorError? = null,
    val categoryError: RecordEditorError? = null,
    val categoryNotice: RecordEditorCategoryNotice? = null,
    val noteError: RecordEditorError? = null,
    val timeError: RecordEditorError? = null,
    val loadError: RecordEditorError? = null,
    val saveError: RecordEditorError? = null,
)
