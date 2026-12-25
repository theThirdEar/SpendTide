package com.spendtide.app.domain.record

import com.spendtide.app.core.Money
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class RecordRulesTest {
    @Test
    fun amountMustBeWithinMinorUnitRange() {
        assertTrue(RecordRules.isValidAmount(1))
        assertTrue(RecordRules.isValidAmount(Money.MAX_MINOR))
        assertFalse(RecordRules.isValidAmount(0))
        assertFalse(RecordRules.isValidAmount(-1))
        assertFalse(RecordRules.isValidAmount(Money.MAX_MINOR + 1))
    }

    @Test
    fun noteLimitCountsCodePoints() {
        assertTrue(RecordRules.isValidNote("a".repeat(200)))
        assertFalse(RecordRules.isValidNote("a".repeat(201)))
        assertTrue(RecordRules.isValidNote("\uD83D\uDE00".repeat(200)))
        assertFalse(RecordRules.isValidNote("\uD83D\uDE00".repeat(201)))
    }

    @Test
    fun timeRangeIncludesBothBoundaries() {
        assertTrue(RecordRules.isValidTime(Instant.parse("1970-01-01T00:00:00Z")))
        assertTrue(RecordRules.isValidTime(Instant.parse("2100-12-31T23:59:59Z")))
        assertFalse(RecordRules.isValidTime(Instant.parse("1969-12-31T23:59:59Z")))
        assertFalse(RecordRules.isValidTime(Instant.parse("2101-01-01T00:00:00Z")))
    }
}
