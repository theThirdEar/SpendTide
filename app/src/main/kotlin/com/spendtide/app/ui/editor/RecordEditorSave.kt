package com.spendtide.app.ui.editor

import com.spendtide.app.domain.category.CategoryType
import com.spendtide.app.domain.preferences.UserPreferencesRepository
import com.spendtide.app.domain.record.RecordRepository
import com.spendtide.app.domain.record.RecordRuleError
import com.spendtide.app.domain.record.RecordRuleException
import com.spendtide.app.domain.record.RecordRules
import kotlinx.coroutines.CancellationException
import java.time.Instant

internal data class RecordEditorSaveRequest(
    val recordId: String?,
    val type: CategoryType,
    val categoryId: String,
    val amountMinor: Long,
    val note: String,
    val occurredAt: Instant,
)

internal data class RecordEditorValidation(
    val state: RecordEditorUiState,
    val amountMinor: Long?,
    val valid: Boolean,
)

internal sealed interface RecordEditorSaveOutcome {
    data object Saved : RecordEditorSaveOutcome

    data class RuleFailure(
        val rule: RecordRuleError,
    ) : RecordEditorSaveOutcome

    data object Failed : RecordEditorSaveOutcome
}

internal fun validateRecordEditorState(state: RecordEditorUiState): RecordEditorValidation {
    val amountMinor = state.amount.toMinorOrNull()
    val selectedCategory = state.categories.firstOrNull { it.id == state.selectedCategoryId }
    val amountError =
        if (amountMinor == null || !RecordRules.isValidAmount(amountMinor)) {
            RecordEditorError.AMOUNT_INVALID
        } else {
            null
        }
    val categoryError =
        if (selectedCategory == null || selectedCategory.type != state.type) {
            RecordEditorError.CATEGORY_REQUIRED
        } else {
            null
        }
    val noteError = if (RecordRules.isValidNote(state.note)) null else RecordEditorError.NOTE_TOO_LONG
    val timeError =
        if (RecordRules.isValidTime(state.occurredAt)) {
            null
        } else {
            RecordEditorError.TIME_OUT_OF_RANGE
        }
    val valid = amountError == null && categoryError == null && noteError == null && timeError == null
    val nextState =
        state.copy(
            amountError = amountError,
            categoryError = categoryError,
            noteError = noteError,
            timeError = timeError,
            saveError = null,
        )
    return RecordEditorValidation(nextState, amountMinor, valid)
}

internal suspend fun executeRecordEditorSave(
    recordRepository: RecordRepository,
    userPreferencesRepository: UserPreferencesRepository,
    request: RecordEditorSaveRequest,
): RecordEditorSaveOutcome =
    try {
        userPreferencesRepository.setLastCategory(request.type, request.categoryId)
        if (request.recordId != null) {
            recordRepository.update(
                id = request.recordId,
                categoryId = request.categoryId,
                amountMinor = request.amountMinor,
                note = request.note,
                occurredAt = request.occurredAt,
            )
        } else {
            recordRepository.create(
                categoryId = request.categoryId,
                amountMinor = request.amountMinor,
                note = request.note,
                occurredAt = request.occurredAt,
            )
        }
        RecordEditorSaveOutcome.Saved
    } catch (error: CancellationException) {
        throw error
    } catch (error: RecordRuleException) {
        RecordEditorSaveOutcome.RuleFailure(error.rule)
    } catch (_: Exception) {
        RecordEditorSaveOutcome.Failed
    }

internal fun recordEditorStateWithRuleError(
    state: RecordEditorUiState,
    rule: RecordRuleError,
): RecordEditorUiState {
    val cleared = state.copy(isSaving = false, saveError = null)
    return when (rule) {
        RecordRuleError.INVALID_AMOUNT -> cleared.copy(amountError = RecordEditorError.AMOUNT_INVALID)
        RecordRuleError.INVALID_NOTE -> cleared.copy(noteError = RecordEditorError.NOTE_TOO_LONG)
        RecordRuleError.INVALID_TIME -> cleared.copy(timeError = RecordEditorError.TIME_OUT_OF_RANGE)
        RecordRuleError.CATEGORY_NOT_FOUND -> cleared.copy(categoryError = RecordEditorError.CATEGORY_REQUIRED)
        RecordRuleError.NOT_FOUND -> cleared.copy(saveError = RecordEditorError.RECORD_NOT_FOUND)
    }
}
