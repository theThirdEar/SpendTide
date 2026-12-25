package com.spendtide.app.core

import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.Year
import java.time.YearMonth
import java.time.ZoneId

data class InstantRange(
    val startInclusive: Instant,
    val endExclusive: Instant,
)

object DateRanges {
    fun month(
        month: YearMonth,
        zone: ZoneId,
    ): InstantRange {
        val start = month.atDay(1).atStartOfDay(zone).toInstant()
        val end =
            month
                .plusMonths(1)
                .atDay(1)
                .atStartOfDay(zone)
                .toInstant()
        return InstantRange(start, end)
    }

    fun year(
        year: Year,
        zone: ZoneId,
    ): InstantRange {
        val start = year.atDay(1).atStartOfDay(zone).toInstant()
        val end =
            year
                .plusYears(1)
                .atDay(1)
                .atStartOfDay(zone)
                .toInstant()
        return InstantRange(start, end)
    }

    fun day(
        date: LocalDate,
        zone: ZoneId,
    ): InstantRange {
        val start = date.atStartOfDay(zone).toInstant()
        val end = date.plusDays(1).atStartOfDay(zone).toInstant()
        return InstantRange(start, end)
    }

    fun dateOf(
        instant: Instant,
        zone: ZoneId,
    ): LocalDate = instant.atZone(zone).toLocalDate()

    fun monthOf(
        instant: Instant,
        zone: ZoneId,
    ): YearMonth = YearMonth.from(instant.atZone(zone))

    fun today(
        clock: Clock,
        zone: ZoneId,
    ): LocalDate = dateOf(clock.instant(), zone)
}
