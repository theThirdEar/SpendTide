package com.spendtide.app.ui.bills

import com.spendtide.app.domain.backup.LedgerCategory
import com.spendtide.app.domain.bills.BillsDayGroup
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

internal data class BillsUiState(
    val selectedMonth: YearMonth,
    val today: LocalDate,
    val monthIncomeMinor: Long = 0L,
    val monthExpenseMinor: Long = 0L,
    val todayIncomeMinor: Long = 0L,
    val todayExpenseMinor: Long = 0L,
    val budgetRemainingMinor: Long? = null,
    val categories: Map<String, LedgerCategory> = emptyMap(),
    val dayGroups: List<BillsDayGroup> = emptyList(),
    val markedRecordIds: Set<String> = emptySet(),
    val hideMoney: Boolean = false,
    val revealMoney: Boolean = false,
    val isLoading: Boolean = true,
    val zone: ZoneId = ZoneId.systemDefault(),
)

internal data class BillsActions(
    val onPreviousMonth: () -> Unit = {},
    val onNextMonth: () -> Unit = {},
    val onGoToCurrentMonth: () -> Unit = {},
    val onToggleReveal: () -> Unit = {},
    val onAddRecord: () -> Unit = {},
    val onSearch: () -> Unit = {},
    val onOpenRecord: (String) -> Unit = {},
    val onDeleteRecord: (String) -> Unit = {},
    val onToggleMarked: (String) -> Unit = {},
    val onUndoDelete: (DeletedRecordSnapshot) -> Unit = {},
    val onOpenSettings: () -> Unit = {},
)
