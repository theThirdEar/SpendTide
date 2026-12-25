package com.spendtide.app.domain.bills

import com.spendtide.app.domain.backup.LedgerRecord
import com.spendtide.app.domain.category.CategoryType
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

data class BillsDayGroup(
    val date: LocalDate,
    val records: List<LedgerRecord>,
)

data class BillsSummary(
    val monthIncomeMinor: Long,
    val monthExpenseMinor: Long,
    val todayIncomeMinor: Long,
    val todayExpenseMinor: Long,
    val budgetRemainingMinor: Long?,
    val dayGroups: List<BillsDayGroup>,
)

data class BillsCalculationInput(
    val monthRecords: List<LedgerRecord>,
    val todayRecords: List<LedgerRecord>,
    val selectedMonth: YearMonth,
    val today: LocalDate,
    val monthlyBudgetMinor: Long?,
    val zone: ZoneId,
)

object BillsCalculator {
    fun calculate(input: BillsCalculationInput): BillsSummary {
        val month =
            input.monthRecords.filter { record ->
                YearMonth.from(record.occurredAt.atZone(input.zone)) == input.selectedMonth
            }
        val monthIncome = month.filter { it.type == CategoryType.INCOME }.sumOf { it.amountMinor }
        val monthExpense = month.filter { it.type == CategoryType.EXPENSE }.sumOf { it.amountMinor }
        val todayItems =
            input.todayRecords.filter { record ->
                record.occurredAt.atZone(input.zone).toLocalDate() == input.today
            }
        val todayIncome = todayItems.filter { it.type == CategoryType.INCOME }.sumOf { it.amountMinor }
        val todayExpense = todayItems.filter { it.type == CategoryType.EXPENSE }.sumOf { it.amountMinor }
        val dayGroups =
            month
                .sortedWith(
                    compareByDescending<LedgerRecord> { it.occurredAt }
                        .thenByDescending { it.id },
                ).groupBy { it.occurredAt.atZone(input.zone).toLocalDate() }
                .map { (date, records) -> BillsDayGroup(date, records) }
        return BillsSummary(
            monthIncomeMinor = monthIncome,
            monthExpenseMinor = monthExpense,
            todayIncomeMinor = todayIncome,
            todayExpenseMinor = todayExpense,
            budgetRemainingMinor = input.monthlyBudgetMinor?.minus(monthExpense),
            dayGroups = dayGroups,
        )
    }
}
