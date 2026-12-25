package com.spendtide.app.core

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

class MoneyTest {
    @Test
    fun formatsCnyUsingTheRequestedLocale() {
        assertEquals("¥1,234.56", Money(123_456).format(Locale.SIMPLIFIED_CHINESE))
        assertEquals("CN¥1,234.56", Money(123_456).format(Locale.US))
    }

    @Test
    fun formatsNegativeValuesAndZeroWithoutFloatingPoint() {
        assertEquals("-¥1,234.56", Money(-123_456).format(Locale.SIMPLIFIED_CHINESE))
        assertEquals("¥0.00", Money(0).format(Locale.SIMPLIFIED_CHINESE))
        assertEquals("CN¥99,999,999.99", Money(Money.MAX_MINOR).format(Locale.US))
    }

    @Test
    fun exposesStableMaskForHiddenValues() {
        assertEquals("••••", Money.MASK)
    }
}
