package com.spendtide.app.ui.detail

import com.spendtide.app.domain.backup.LedgerCategory
import com.spendtide.app.domain.backup.LedgerRecord
import java.time.ZoneId

internal data class RecordDetailUiState(
    val record: LedgerRecord? = null,
    val category: LedgerCategory? = null,
    val isLoading: Boolean = true,
    val hideMoney: Boolean = false,
    val revealMoney: Boolean = false,
    val isDeleting: Boolean = false,
    val deleteFailed: Boolean = false,
    val zone: ZoneId = ZoneId.systemDefault(),
)

internal data class RecordDetailActions(
    val onBack: () -> Unit = {},
    val onEdit: () -> Unit = {},
    val onDelete: () -> Unit = {},
    val onToggleReveal: () -> Unit = {},
)

internal sealed interface RecordDetailEvent {
    data object Deleted : RecordDetailEvent
}
