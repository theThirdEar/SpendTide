package com.spendtide.app.ui.editor

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.spendtide.app.domain.backup.LedgerCategory
import com.spendtide.app.domain.backup.LedgerRecord
import com.spendtide.app.domain.category.CategoryRepository
import com.spendtide.app.domain.category.CategoryType
import com.spendtide.app.domain.preferences.UserPreferences
import com.spendtide.app.domain.preferences.UserPreferencesRepository
import com.spendtide.app.domain.record.RecordRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import javax.inject.Inject

@HiltViewModel
internal class RecordEditorViewModel
    @Inject
    constructor(
        private val recordRepository: RecordRepository,
        private val categoryRepository: CategoryRepository,
        private val userPreferencesRepository: UserPreferencesRepository,
        private val clock: Clock,
        private val zone: ZoneId,
        private val savedStateHandle: SavedStateHandle,
    ) : ViewModel() {
        private val recordId: String? = savedStateHandle.get<String>(RECORD_ID_KEY)
        private val _uiState =
            MutableStateFlow(
                RecordEditorUiState(
                    isEditing = recordId != null,
                    isLoading = true,
                    zone = zone,
                ),
            )
        val uiState: StateFlow<RecordEditorUiState> = _uiState.asStateFlow()

        private val _events = Channel<RecordEditorEvent>(Channel.BUFFERED)
        val events: Flow<RecordEditorEvent> = _events.receiveAsFlow()

        private var allCategories: List<LedgerCategory> = emptyList()
        private var originalRecord: LedgerRecord? = null
        private var preferences: UserPreferences = UserPreferences()

        init {
            viewModelScope.launch {
                val loaded =
                    try {
                        loadEditor()
                    } catch (error: CancellationException) {
                        throw error
                    } catch (_: Exception) {
                        _uiState.update { it.copy(isLoading = false, loadError = RecordEditorError.LOAD_FAILED) }
                        false
                    }
                if (loaded) {
                    categoryRepository.observeAll().collect { categories ->
                        onCategoryCatalogChanged(categories)
                    }
                }
            }
        }

        private suspend fun loadEditor(): Boolean {
            val loadedPreferences = userPreferencesRepository.current()
            val categories = categoryRepository.getAll()
            val record = recordId?.let { recordRepository.getById(it) }
            if (recordId != null && record == null) {
                _uiState.value =
                    RecordEditorUiState(
                        isEditing = true,
                        isLoading = false,
                        loadError = RecordEditorError.RECORD_NOT_FOUND,
                        hideMoney = loadedPreferences.hideMoney,
                        zone = zone,
                    )
                return false
            }
            preferences = loadedPreferences
            allCategories = categories
            originalRecord = record
            _uiState.value =
                buildInitialRecordEditorState(
                    RecordEditorInitialRequest(
                        recordId = recordId,
                        record = record,
                        categories = categories,
                        preferences = loadedPreferences,
                        savedStateHandle = savedStateHandle,
                        clock = clock,
                        zone = zone,
                    ),
                )
            return true
        }

        private fun onCategoryCatalogChanged(categories: List<LedgerCategory>) {
            allCategories = categories
            val state = _uiState.value
            if (state.isLoading || state.loadError != null) return
            val refreshed =
                refreshRecordEditorCategories(
                    state = state,
                    categories = categories,
                    originalRecord = originalRecord,
                    preferences = preferences,
                )
            if (refreshed.state == state) return
            _uiState.value = refreshed.state
            persistRecordEditorDraft(savedStateHandle, refreshed.state)
        }

        fun onTypeSelected(type: CategoryType) {
            val state = _uiState.value
            if (!state.isReadyForEditing() || state.type == type) return
            val categories = availableRecordEditorCategories(type, allCategories, originalRecord)
            val selectedCategoryId = preferredRecordEditorCategoryId(type, allCategories, preferences)
            val next =
                state.copy(
                    type = type,
                    categories = categories,
                    selectedCategoryId = selectedCategoryId,
                    categoryError = null,
                    categoryNotice = null,
                    saveError = null,
                )
            _uiState.value = next
            persistRecordEditorDraft(savedStateHandle, next)
        }

        fun onKeypadKey(key: RecordEditorKeypadKey) {
            val state = _uiState.value
            if (!state.isReadyForEditing()) return
            val amount =
                when (key) {
                    is RecordEditorKeypadKey.Digit -> state.amount.appendDigit(key.value)
                    RecordEditorKeypadKey.Decimal -> state.amount.appendDecimal()
                    RecordEditorKeypadKey.Backspace -> state.amount.backspace()
                    RecordEditorKeypadKey.Clear -> state.amount.clear()
                }
            val next = state.copy(amount = amount, amountError = null, saveError = null)
            _uiState.value = next
            persistRecordEditorDraft(savedStateHandle, next)
        }

        fun onCategorySelected(id: String) {
            val state = _uiState.value
            if (!state.isReadyForEditing() || state.categories.none { it.id == id }) return
            val next =
                state.copy(
                    selectedCategoryId = id,
                    categoryError = null,
                    categoryNotice = null,
                    saveError = null,
                )
            _uiState.value = next
            persistRecordEditorDraft(savedStateHandle, next)
        }

        fun onDateTimeSelected(
            date: LocalDate,
            time: LocalTime,
        ) {
            val state = _uiState.value
            if (!state.isReadyForEditing()) return
            val occurredAt = LocalDateTime.of(date, time).atZone(zone).toInstant()
            val next = state.copy(occurredAt = occurredAt, timeError = null, saveError = null)
            _uiState.value = next
            persistRecordEditorDraft(savedStateHandle, next)
        }

        fun onNoteChanged(note: String) {
            val state = _uiState.value
            if (!state.isReadyForEditing()) return
            val next = state.copy(note = note, noteError = null, saveError = null)
            _uiState.value = next
            persistRecordEditorDraft(savedStateHandle, next)
        }

        fun toggleRevealMoney() {
            val state = _uiState.value
            if (!state.isReadyForEditing() || !state.hideMoney) return
            val next = state.copy(revealMoney = !state.revealMoney)
            _uiState.value = next
            persistRecordEditorDraft(savedStateHandle, next)
        }

        fun save() {
            val state = _uiState.value
            if (!state.isReadyForEditing()) return
            val validation = validateRecordEditorState(state)
            if (!validation.valid) {
                _uiState.value = validation.state
                return
            }
            val amountMinor = validation.amountMinor
            if (amountMinor != null && state.selectedCategoryId != null) {
                _uiState.value = validation.state.copy(isSaving = true, saveError = null)
                viewModelScope.launch {
                    val prepared = refreshCategoriesBeforeSave()
                    if (prepared == null) return@launch
                    val categoryId = prepared.selectedCategoryId
                    if (categoryId == null) {
                        _uiState.update {
                            it.copy(isSaving = false, categoryError = RecordEditorError.CATEGORY_REQUIRED)
                        }
                        return@launch
                    }
                    val outcome =
                        executeRecordEditorSave(
                            recordRepository = recordRepository,
                            userPreferencesRepository = userPreferencesRepository,
                            request =
                                RecordEditorSaveRequest(
                                    recordId = recordId,
                                    type = prepared.type,
                                    categoryId = categoryId,
                                    amountMinor = amountMinor,
                                    note = prepared.note,
                                    occurredAt = prepared.occurredAt,
                                ),
                        )
                    when (outcome) {
                        RecordEditorSaveOutcome.Saved -> {
                            _uiState.update { it.copy(isSaving = false) }
                            _events.send(RecordEditorEvent.Saved)
                        }

                        is RecordEditorSaveOutcome.RuleFailure -> {
                            _uiState.value = recordEditorStateWithRuleError(_uiState.value, outcome.rule)
                        }

                        RecordEditorSaveOutcome.Failed -> {
                            _uiState.update {
                                it.copy(isSaving = false, saveError = RecordEditorError.SAVE_FAILED)
                            }
                        }
                    }
                }
            }
        }

        private suspend fun refreshCategoriesBeforeSave(): RecordEditorUiState? {
            val latestCategories =
                try {
                    categoryRepository.getAll()
                } catch (error: CancellationException) {
                    throw error
                } catch (_: Exception) {
                    null
                }
            var selectionBlocked = false
            if (latestCategories != null) {
                allCategories = latestCategories
                val current = _uiState.value
                val refreshed =
                    refreshRecordEditorCategories(
                        state = current,
                        categories = latestCategories,
                        originalRecord = originalRecord,
                        preferences = preferences,
                    )
                if (refreshed.state != current) {
                    _uiState.value = refreshed.state
                    persistRecordEditorDraft(savedStateHandle, refreshed.state)
                }
                if (!refreshed.selectionStillAvailable) {
                    _uiState.update { it.copy(isSaving = false) }
                    selectionBlocked = true
                }
            }
            if (selectionBlocked) return null
            val current = _uiState.value
            val revalidation = validateRecordEditorState(current)
            return if (revalidation.valid) {
                current
            } else {
                _uiState.value = revalidation.state.copy(isSaving = false)
                null
            }
        }

        internal companion object {
            const val RECORD_ID_KEY = "recordId"
            const val TYPE_KEY = "editor.type"
            const val AMOUNT_KEY = "editor.amount"
            const val CATEGORY_KEY = "editor.categoryId"
            const val OCCURRED_AT_KEY = "editor.occurredAtMillis"
            const val NOTE_KEY = "editor.note"
        }
    }
