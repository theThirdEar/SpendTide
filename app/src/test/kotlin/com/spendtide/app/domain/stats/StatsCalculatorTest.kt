package com.spendtide.app.domain.stats

import com.spendtide.app.domain.backup.LedgerRecord
import com.spendtide.app.domain.category.CategoryType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZoneOffset

class StatsCalculatorTest {
    private val food = "food"
    private val transport = "transport"
    private val salary = "salary"
    private val zone = ZoneOffset.UTC
    private val december = YearMonth.of(2026, 12)

    @Test
    fun monthlyExpenseProducesTotalCountCategorySharesAndDailyTrend() {
        val records =
            listOf(
                record("food-1", food, CategoryType.EXPENSE, 1_000, "2026-12-01T04:00:00Z"),
                record("food-2", food, CategoryType.EXPENSE, 2_000, "2026-12-01T06:00:00Z"),
                record("transport-1", transport, CategoryType.EXPENSE, 1_000, "2026-12-20T06:00:00Z"),
                record("income", salary, CategoryType.INCOME, 50_000, "2026-12-20T06:00:00Z"),
                record("november", food, CategoryType.EXPENSE, 9_000, "2026-11-30T23:00:00Z"),
            )

        val summary =
            StatsCalculator.calculate(
                StatsCalculationInput(
                    records = records,
                    interval = StatsInterval.MONTH,
                    anchorMonth = december,
                    type = CategoryType.EXPENSE,
                    zone = zone,
                ),
            )

        assertEquals(4_000L, summary.totalMinor)
        assertEquals(3, summary.recordCount)
        assertEquals(listOf(food, transport), summary.categorySlices.map { it.categoryId })
        assertEquals(listOf(3_000L, 1_000L), summary.categorySlices.map { it.amountMinor })
        assertEquals(listOf(2, 1), summary.categorySlices.map { it.recordCount })
        assertEquals(listOf(7_500, 2_500), summary.categorySlices.map { it.shareBasisPoints })
        assertEquals(31, summary.trend.size)
        assertEquals(3_000L, summary.trend[0].amountMinor)
        assertEquals(0L, summary.trend[1].amountMinor)
        assertEquals(1_000L, summary.trend[19].amountMinor)
        assertEquals(4_000L, summary.trend.sumOf { it.amountMinor })
    }

    @Test
    fun yearlyIncomeProducesTwelveMonthlyBucketsAndIncludesOnlyTheSelectedType() {
        val records =
            listOf(
                record("jan", salary, CategoryType.INCOME, 100, "2026-01-10T00:00:00Z"),
                record("dec", salary, CategoryType.INCOME, 200, "2026-12-31T23:59:59Z"),
                record("expense", food, CategoryType.EXPENSE, 300, "2026-12-31T23:59:59Z"),
                record("next-year", salary, CategoryType.INCOME, 400, "2027-01-01T00:00:00Z"),
            )

        val summary =
            StatsCalculator.calculate(
                StatsCalculationInput(
                    records = records,
                    interval = StatsInterval.YEAR,
                    anchorMonth = december,
                    type = CategoryType.INCOME,
                    zone = zone,
                ),
            )

        assertEquals(300L, summary.totalMinor)
        assertEquals(2, summary.recordCount)
        assertEquals(12, summary.trend.size)
        assertEquals(100L, summary.trend[0].amountMinor)
        assertEquals(200L, summary.trend[11].amountMinor)
        assertEquals(300L, summary.trend.sumOf { it.amountMinor })
        assertEquals(listOf(salary), summary.categorySlices.map { it.categoryId })
        assertEquals(10_000, summary.categorySlices.single().shareBasisPoints)
    }

    @Test
    fun emptySelectionHasZeroValuesAndFullTrendBuckets() {
        val summary =
            StatsCalculator.calculate(
                StatsCalculationInput(
                    records = emptyList(),
                    interval = StatsInterval.MONTH,
                    anchorMonth = YearMonth.of(2026, 2),
                    type = CategoryType.EXPENSE,
                    zone = zone,
                ),
            )

        assertEquals(0L, summary.totalMinor)
        assertEquals(0, summary.recordCount)
        assertTrue(summary.categorySlices.isEmpty())
        assertEquals(28, summary.trend.size)
        assertTrue(summary.trend.all { it.amountMinor == 0L })
    }

    @Test
    fun monthAndYearSelectionsUseTheProvidedZoneAcrossNewYear() {
        val shanghai = ZoneId.of("Asia/Shanghai")
        val records =
            listOf(
                record("new-year-local", food, CategoryType.EXPENSE, 100, "2026-12-31T20:00:00Z"),
            )

        val december2026 =
            StatsCalculator.calculate(
                StatsCalculationInput(
                    records = records,
                    interval = StatsInterval.MONTH,
                    anchorMonth = YearMonth.of(2026, 12),
                    type = CategoryType.EXPENSE,
                    zone = shanghai,
                ),
            )
        val january2027 =
            StatsCalculator.calculate(
                StatsCalculationInput(
                    records = records,
                    interval = StatsInterval.MONTH,
                    anchorMonth = YearMonth.of(2027, 1),
                    type = CategoryType.EXPENSE,
                    zone = shanghai,
                ),
            )
        val year2026 =
            StatsCalculator.calculate(
                StatsCalculationInput(
                    records = records,
                    interval = StatsInterval.YEAR,
                    anchorMonth = YearMonth.of(2026, 12),
                    type = CategoryType.EXPENSE,
                    zone = shanghai,
                ),
            )
        val year2027 =
            StatsCalculator.calculate(
                StatsCalculationInput(
                    records = records,
                    interval = StatsInterval.YEAR,
                    anchorMonth = YearMonth.of(2027, 1),
                    type = CategoryType.EXPENSE,
                    zone = shanghai,
                ),
            )

        assertEquals(0L, december2026.totalMinor)
        assertEquals(100L, january2027.totalMinor)
        assertEquals(100L, january2027.trend.first().amountMinor)
        assertEquals(0L, year2026.totalMinor)
        assertEquals(100L, year2027.totalMinor)
        assertEquals(100L, year2027.trend.first().amountMinor)
    }

    @Test
    fun sharesRoundToTheNearestBasisPoint() {
        val records =
            listOf(
                record("a", food, CategoryType.EXPENSE, 1, "2026-12-01T00:00:00Z"),
                record("b", transport, CategoryType.EXPENSE, 2, "2026-12-02T00:00:00Z"),
            )

        val summary =
            StatsCalculator.calculate(
                StatsCalculationInput(
                    records = records,
                    interval = StatsInterval.MONTH,
                    anchorMonth = december,
                    type = CategoryType.EXPENSE,
                    zone = zone,
                ),
            )

        assertEquals(listOf(6_667, 3_333), summary.categorySlices.map { it.shareBasisPoints })
    }

    private fun record(
        id: String,
        categoryId: String,
        type: CategoryType,
        amountMinor: Long,
        occurredAt: String,
    ): LedgerRecord =
        LedgerRecord(
            id = id,
            categoryId = categoryId,
            type = type,
            amountMinor = amountMinor,
            note = "",
            occurredAt = Instant.parse(occurredAt),
        )
}
