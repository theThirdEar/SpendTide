package com.spendtide.app.core

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.Year
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZoneOffset

class DateRangesTest {
    @Test
    fun monthRangeIsHalfOpenInTheRequestedZone() {
        val range = DateRanges.month(YearMonth.of(2026, 12), ZoneOffset.UTC)

        assertEquals(Instant.parse("2026-12-01T00:00:00Z"), range.startInclusive)
        assertEquals(Instant.parse("2027-01-01T00:00:00Z"), range.endExclusive)
    }

    @Test
    fun monthRangeHonorsDaylightSavingTransitions() {
        val zone = ZoneId.of("America/New_York")

        val march = DateRanges.month(YearMonth.of(2026, 3), zone)
        val dstDay = DateRanges.day(LocalDate.of(2026, 3, 8), zone)

        assertEquals(Instant.parse("2026-03-01T05:00:00Z"), march.startInclusive)
        assertEquals(Instant.parse("2026-04-01T04:00:00Z"), march.endExclusive)
        assertEquals(Instant.parse("2026-03-08T05:00:00Z"), dstDay.startInclusive)
        assertEquals(Instant.parse("2026-03-09T04:00:00Z"), dstDay.endExclusive)
        assertEquals(Duration.ofHours(23), Duration.between(dstDay.startInclusive, dstDay.endExclusive))
    }

    @Test
    fun localDateAndMonthCrossUtcBoundaryInShanghai() {
        val instant = Instant.parse("2026-12-31T20:00:00Z")
        val zone = ZoneId.of("Asia/Shanghai")

        assertEquals(LocalDate.of(2027, 1, 1), DateRanges.dateOf(instant, zone))
        assertEquals(YearMonth.of(2027, 1), DateRanges.monthOf(instant, zone))
    }

    @Test
    fun todayUsesTheInjectedClockAndZone() {
        val clock = Clock.fixed(Instant.parse("2026-12-24T16:30:00Z"), ZoneOffset.UTC)

        assertEquals(LocalDate.of(2026, 12, 25), DateRanges.today(clock, ZoneId.of("Asia/Shanghai")))
        assertEquals(LocalDate.of(2026, 12, 24), DateRanges.today(clock, ZoneOffset.UTC))
    }

    @Test
    fun yearRangeIsHalfOpenAndHonorsTheZone() {
        val range = DateRanges.year(Year.of(2026), ZoneId.of("Asia/Shanghai"))

        assertEquals(Instant.parse("2025-12-31T16:00:00Z"), range.startInclusive)
        assertEquals(Instant.parse("2026-12-31T16:00:00Z"), range.endExclusive)
    }
}
