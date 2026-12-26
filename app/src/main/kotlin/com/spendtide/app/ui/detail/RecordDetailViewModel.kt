package com.spendtide.app.ui.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.spendtide.app.domain.backup.LedgerRecord
import com.spendtide.app.domain.category.CategoryRepository
import com.spendtide.app.domain.preferences.UserPreferencesRepository
import com.spendtide.app.domain.record.RecordRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.ZoneId
import javax.inject.Inject

private const val STOP_TIMEOUT_MS = 5_000L

@HiltViewModel
internal class RecordDetailViewModel
    @Inject
    constructor(
        private val recordRepository: RecordRepository,
        categoryRepository: CategoryRepository,
        private val userPreferencesRepository: UserPreferencesRepository,
        savedStateHandle: SavedStateHandle,
        private val zone: ZoneId,
    ) : ViewModel() {
        private val recordId: String? = savedStateHandle.get(RECORD_ID_KEY)
        private val transient = MutableStateFlow(TransientState())
        val uiState: StateFlow<RecordDetailUiState> =
            combine(
                recordId?.let { recordRepository.observeById(it) } ?: flowOf<LedgerRecord?>(null),
                categoryRepository.observeAll(),
                userPreferencesRepository.preferences,
                transient,
            ) { record, categories, preferences, transientState ->
                RecordDetailUiState(
                    record = record,
                    category = record?.let { item -> categories.firstOrNull { it.id == item.categoryId } },
                    isLoading = false,
                    hideMoney = preferences.hideMoney,
                    revealMoney = preferences.hideMoney && transientState.revealMoney,
                    isDeleting = transientState.isDeleting,
                    deleteFailed = transientState.deleteFailed,
                    zone = zone,
                )
            }.stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = RecordDetailUiState(isLoading = true, zone = zone),
            )

        private val _events = Channel<RecordDetailEvent>(Channel.BUFFERED)
        val events: Flow<RecordDetailEvent> = _events.receiveAsFlow()

        init {
            viewModelScope.launch {
                userPreferencesRepository.preferences
                    .map { it.hideMoney }
                    .distinctUntilChanged()
                    .collect { hidden ->
                        transient.update { current ->
                            if (!hidden || current.revealMoney) {
                                current.copy(revealMoney = false)
                            } else {
                                current
                            }
                        }
                    }
            }
        }

        fun toggleRevealMoney() {
            if (!uiState.value.hideMoney) return
            transient.update { it.copy(revealMoney = !it.revealMoney) }
        }

        fun delete() {
            val id = recordId ?: return
            if (transient.value.isDeleting) return
            transient.update { it.copy(isDeleting = true, deleteFailed = false) }
            viewModelScope.launch {
                try {
                    recordRepository.delete(id)
                    removeRecordMark(id)
                    transient.update { it.copy(isDeleting = false) }
                    _events.send(RecordDetailEvent.Deleted)
                } catch (error: CancellationException) {
                    throw error
                } catch (_: Exception) {
                    transient.update { it.copy(isDeleting = false, deleteFailed = true) }
                }
            }
        }

        private suspend fun removeRecordMark(id: String) {
            try {
                val marked = userPreferencesRepository.current().markedRecordIds
                if (id in marked) {
                    userPreferencesRepository.setMarkedRecordIds(marked - id)
                }
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                // The record is already deleted; a stale preference id is harmless and is
                // hidden by the UI. Do not report the successful deletion as failed.
            }
        }

        private data class TransientState(
            val revealMoney: Boolean = false,
            val isDeleting: Boolean = false,
            val deleteFailed: Boolean = false,
        )

        internal companion object {
            const val RECORD_ID_KEY = "recordId"
        }
    }
