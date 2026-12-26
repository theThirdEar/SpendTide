@file:Suppress("FunctionNaming")

package com.spendtide.app.ui.bills

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.res.stringResource
import com.spendtide.app.R
import com.spendtide.app.domain.backup.LedgerRecord
import com.spendtide.app.domain.preferences.UserPreferencesRepository
import com.spendtide.app.domain.record.RecordRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

internal data class DeletedRecordSnapshot(
    val record: LedgerRecord,
    val wasMarked: Boolean,
)

internal sealed interface RecordActionEvent {
    data class RecordDeleted(
        val snapshot: DeletedRecordSnapshot,
    ) : RecordActionEvent

    data object DeleteFailed : RecordActionEvent

    data object UndoFailed : RecordActionEvent
}

/**
 * Serializes direct record actions (delete, undo, mark) from list rows so a delete and an
 * immediate undo can never interleave. Every action holds [mutex] until it completes.
 */
internal class RecordRowActionsController(
    private val recordRepository: RecordRepository,
    private val userPreferencesRepository: UserPreferencesRepository,
    private val scope: CoroutineScope,
) {
    private val mutex = Mutex()
    private val eventChannel = Channel<RecordActionEvent>(Channel.BUFFERED)
    val events: Flow<RecordActionEvent> = eventChannel.receiveAsFlow()

    fun delete(recordId: String) {
        scope.launch {
            mutex.withLock {
                val record: LedgerRecord
                val wasMarked: Boolean
                try {
                    record = recordRepository.getById(recordId) ?: return@withLock
                    wasMarked = recordId in userPreferencesRepository.current().markedRecordIds
                } catch (error: CancellationException) {
                    throw error
                } catch (_: Exception) {
                    eventChannel.send(RecordActionEvent.DeleteFailed)
                    return@withLock
                }
                try {
                    recordRepository.delete(recordId)
                } catch (error: CancellationException) {
                    throw error
                } catch (_: Exception) {
                    eventChannel.send(RecordActionEvent.DeleteFailed)
                    return@withLock
                }
                if (wasMarked) {
                    try {
                        val marked = userPreferencesRepository.current().markedRecordIds
                        userPreferencesRepository.setMarkedRecordIds(marked - recordId)
                    } catch (_: Exception) {
                        currentCoroutineContext().ensureActive()
                        // The record is already gone; a stale mark is hidden and undone on restore.
                    }
                }
                eventChannel.send(
                    RecordActionEvent.RecordDeleted(
                        DeletedRecordSnapshot(record = record, wasMarked = wasMarked),
                    ),
                )
            }
        }
    }

    fun undo(snapshot: DeletedRecordSnapshot) {
        scope.launch {
            mutex.withLock {
                try {
                    recordRepository.restore(snapshot.record)
                } catch (error: CancellationException) {
                    throw error
                } catch (_: Exception) {
                    eventChannel.send(RecordActionEvent.UndoFailed)
                    return@withLock
                }
                try {
                    val marked = userPreferencesRepository.current().markedRecordIds
                    val restoredMarks =
                        if (snapshot.wasMarked) {
                            marked + snapshot.record.id
                        } else {
                            marked - snapshot.record.id
                        }
                    if (restoredMarks != marked) {
                        userPreferencesRepository.setMarkedRecordIds(restoredMarks)
                    }
                } catch (error: CancellationException) {
                    throw error
                } catch (_: Exception) {
                    // The record itself is restored; a failed mark restoration must not be
                    // reported as an undo failure.
                }
            }
        }
    }

    fun toggleMarked(recordId: String) {
        scope.launch {
            mutex.withLock {
                try {
                    val marked = userPreferencesRepository.current().markedRecordIds
                    if (recordId in marked) {
                        userPreferencesRepository.setMarkedRecordIds(marked - recordId)
                    } else if (recordRepository.getById(recordId) != null) {
                        userPreferencesRepository.setMarkedRecordIds(marked + recordId)
                    }
                } catch (error: CancellationException) {
                    throw error
                } catch (_: Exception) {
                    // Marking is a convenience action; a storage failure must not crash the
                    // screen. The row keeps its previous state.
                }
            }
        }
    }
}

@Composable
internal fun RecordActionSnackbarEffect(
    events: Flow<RecordActionEvent>,
    snackbarHostState: SnackbarHostState,
    onUndoDelete: (DeletedRecordSnapshot) -> Unit,
) {
    val deletedMessage = stringResource(R.string.record_deleted_message)
    val undoLabel = stringResource(R.string.record_action_undo)
    val deleteFailedMessage = stringResource(R.string.detail_delete_failed)
    val restoreFailedMessage = stringResource(R.string.record_restore_failed)
    val currentOnUndoDelete by rememberUpdatedState(onUndoDelete)
    LaunchedEffect(events, snackbarHostState, deletedMessage, undoLabel, deleteFailedMessage, restoreFailedMessage) {
        events.collectLatest { event ->
            when (event) {
                is RecordActionEvent.RecordDeleted -> {
                    val result =
                        snackbarHostState.showSnackbar(
                            message = deletedMessage,
                            actionLabel = undoLabel,
                            duration = SnackbarDuration.Long,
                        )
                    if (result == SnackbarResult.ActionPerformed) {
                        currentOnUndoDelete(event.snapshot)
                    }
                }

                RecordActionEvent.DeleteFailed -> {
                    snackbarHostState.showSnackbar(message = deleteFailedMessage)
                }

                RecordActionEvent.UndoFailed -> {
                    snackbarHostState.showSnackbar(message = restoreFailedMessage)
                }
            }
        }
    }
}
