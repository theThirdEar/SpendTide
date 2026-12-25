package com.spendtide.app.domain.bills

import com.spendtide.app.domain.backup.LedgerRecord
import com.spendtide.app.domain.category.CategoryType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZoneOffset

class BillsCalculatorTest {
    @Test
    fun totalsAndGroupsUseTheSelectedMonthAndLocalDates() {
        val zone = ZoneId.of("Asia/Shanghai")
        val selectedMonth = YearMonth.of(2026, 12)
        val monthRecords =
            listOf(
                record("income", CategoryType.INCOME, 10_000, "2026-11-30T16:30:00Z"),
                record("expense", CategoryType.EXPENSE, 2_500, "2026-12-01T10:00:00Z"),
                record("other-expense", CategoryType.EXPENSE, 500, "2026-12-01T11:00:00Z"),
                record("november", CategoryType.EXPENSE, 9_999, "2026-11-30T10:00:00Z"),
            )
        val todayRecords =
            listOf(
                record("today-expense", CategoryType.EXPENSE, 700, "2026-12-24T01:00:00Z"),
                record("today-income", CategoryType.INCOME, 300, "2026-12-24T02:00:00Z"),
                record("yesterday", CategoryType.EXPENSE, 400, "2026-12-23T10:00:00Z"),
            )

        val summary =
            BillsCalculator.calculate(
                BillsCalculationInput(
                    monthRecords = monthRecords,
                    todayRecords = todayRecords,
                    selectedMonth = selectedMonth,
                    today = LocalDate.of(2026, 12, 24),
                    monthlyBudgetMinor = 50_000,
                    zone = zone,
                ),
            )

        assertEquals(10_000L, summary.monthIncomeMinor)
        assertEquals(3_000L, summary.monthExpenseMinor)
        assertEquals(47_000L, summary.budgetRemainingMinor)
        assertEquals(300L, summary.todayIncomeMinor)
        assertEquals(700L, summary.todayExpenseMinor)
        assertEquals(listOf(LocalDate.of(2026, 12, 1)), summary.dayGroups.map { it.date })
        assertEquals(
            listOf("other-expense", "expense", "income"),
            summary.dayGroups
                .single()
                .records
                .map { it.id },
        )
    }

    @Test
    fun budgetCanBeUnsetOrOverspent() {
        val monthRecords =
            listOf(record("expense", CategoryType.EXPENSE, 3_000, "2026-12-01T10:00:00Z"))

        val unset =
            BillsCalculator.calculate(
                BillsCalculationInput(
                    monthRecords = monthRecords,
                    todayRecords = emptyList(),
                    selectedMonth = YearMonth.of(2026, 12),
                    today = LocalDate.of(2026, 12, 24),
                    monthlyBudgetMinor = null,
                    zone = ZoneOffset.UTC,
                ),
            )
        val overspent =
            BillsCalculator.calculate(
                BillsCalculationInput(
                    monthRecords = monthRecords,
                    todayRecords = emptyList(),
                    selectedMonth = YearMonth.of(2026, 12),
                    today = LocalDate.of(2026, 12, 24),
                    monthlyBudgetMinor = 2_000,
                    zone = ZoneOffset.UTC,
                ),
            )

        assertNull(unset.budgetRemainingMinor)
        assertEquals(-1_000L, overspent.budgetRemainingMinor)
    }

    @Test
    fun emptyInputProducesZeroTotalsAndNoGroups() {
        val summary =
            BillsCalculator.calculate(
                BillsCalculationInput(
                    monthRecords = emptyList(),
                    todayRecords = emptyList(),
                    selectedMonth = YearMonth.of(2026, 12),
                    today = LocalDate.of(2026, 12, 24),
                    monthlyBudgetMinor = 1_000,
                    zone = ZoneOffset.UTC,
                ),
            )

        assertEquals(0L, summary.monthIncomeMinor)
        assertEquals(0L, summary.monthExpenseMinor)
        assertEquals(1_000L, summary.budgetRemainingMinor)
        assertEquals(emptyList<BillsDayGroup>(), summary.dayGroups)
    }

    private fun record(
        id: String,
        type: CategoryType,
        amountMinor: Long,
        occurredAt: String,
    ): LedgerRecord =
        LedgerRecord(
            id = id,
            categoryId = "category",
            type = type,
            amountMinor = amountMinor,
            note = "",
            occurredAt = Instant.parse(occurredAt),
        )
}
