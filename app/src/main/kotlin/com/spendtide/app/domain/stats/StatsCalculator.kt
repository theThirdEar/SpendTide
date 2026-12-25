@file:Suppress("MagicNumber")

package com.spendtide.app.domain.stats

import com.spendtide.app.domain.backup.LedgerRecord
import com.spendtide.app.domain.category.CategoryType
import java.time.YearMonth
import java.time.ZoneId
import kotlin.math.roundToInt

enum class StatsInterval {
    MONTH,
    YEAR,
}

data class StatsCategorySlice(
    val categoryId: String,
    val amountMinor: Long,
    val recordCount: Int,
    val shareBasisPoints: Int,
)

data class StatsTrendPoint(
    val index: Int,
    val amountMinor: Long,
)

data class StatsCalculationInput(
    val records: List<LedgerRecord>,
    val interval: StatsInterval,
    val anchorMonth: YearMonth,
    val type: CategoryType,
    val zone: ZoneId,
)

data class StatsSummary(
    val totalMinor: Long,
    val recordCount: Int,
    val categorySlices: List<StatsCategorySlice>,
    val trend: List<StatsTrendPoint>,
)

object StatsCalculator {
    fun calculate(input: StatsCalculationInput): StatsSummary {
        val selected =
            input.records.filter { record ->
                record.type == input.type && isInPeriod(record, input)
            }
        val total = selected.sumOf { it.amountMinor }
        val slices =
            selected
                .groupBy { it.categoryId }
                .map { (categoryId, records) ->
                    val amount = records.sumOf { it.amountMinor }
                    StatsCategorySlice(
                        categoryId = categoryId,
                        amountMinor = amount,
                        recordCount = records.size,
                        shareBasisPoints = shareBasisPoints(amount, total),
                    )
                }.sortedWith(
                    compareByDescending<StatsCategorySlice> { it.amountMinor }
                        .thenBy { it.categoryId },
                )
        val bucketCount =
            when (input.interval) {
                StatsInterval.MONTH -> input.anchorMonth.lengthOfMonth()
                StatsInterval.YEAR -> 12
            }
        val trendAmounts = LongArray(bucketCount)
        selected.forEach { record ->
            val dateTime = record.occurredAt.atZone(input.zone)
            val index =
                when (input.interval) {
                    StatsInterval.MONTH -> dateTime.dayOfMonth - 1
                    StatsInterval.YEAR -> dateTime.monthValue - 1
                }
            trendAmounts[index] += record.amountMinor
        }
        return StatsSummary(
            totalMinor = total,
            recordCount = selected.size,
            categorySlices = slices,
            trend =
                trendAmounts.mapIndexed { index, amount ->
                    StatsTrendPoint(index = index, amountMinor = amount)
                },
        )
    }

    private fun isInPeriod(
        record: LedgerRecord,
        input: StatsCalculationInput,
    ): Boolean {
        val dateTime = record.occurredAt.atZone(input.zone)
        return when (input.interval) {
            StatsInterval.MONTH -> YearMonth.from(dateTime) == input.anchorMonth
            StatsInterval.YEAR -> dateTime.year == input.anchorMonth.year
        }
    }

    private fun shareBasisPoints(
        amount: Long,
        total: Long,
    ): Int =
        if (total == 0L) {
            0
        } else {
            ((amount.toDouble() * 10_000.0) / total).roundToInt().coerceIn(0, 10_000)
        }
}
