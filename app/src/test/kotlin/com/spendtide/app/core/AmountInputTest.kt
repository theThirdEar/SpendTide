package com.spendtide.app.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AmountInputTest {
    @Test
    fun digitsAndDecimalProduceExactMinorUnits() {
        val input =
            AmountInput()
                .appendDigit('1')
                .appendDigit('2')
                .appendDecimal()
                .appendDigit('3')
                .appendDigit('4')

        assertEquals("12.34", input.text)
        assertEquals(1_234L, input.toMinorOrNull())
        assertEquals(input, input.appendDigit('5'))
        assertEquals(input, input.appendDecimal())
    }

    @Test
    fun inputIsCappedAtEightIntegerDigitsAndTwoFractionDigits() {
        var input = AmountInput()
        "123456789".forEach { digit -> input = input.appendDigit(digit) }
        assertEquals("12345678", input.text)

        input = input.appendDecimal()
        "999".forEach { digit -> input = input.appendDigit(digit) }
        assertEquals("12345678.99", input.text)
        assertEquals(1_234_567_899L, input.toMinorOrNull())
    }

    @Test
    fun leadingZerosAreReplacedInsteadOfAccumulating() {
        val input =
            AmountInput()
                .appendDigit('0')
                .appendDigit('0')
                .appendDigit('5')

        assertEquals("5", input.text)
    }

    @Test
    fun decimalOnEmptyInputStartsAtZeroAndCanBeCleared() {
        val decimal = AmountInput().appendDecimal()
        assertEquals("0.", decimal.text)
        assertEquals("0", decimal.backspace().text)
        assertEquals("", decimal.clear().text)
    }

    @Test
    fun fromMinorRendersTwoFractionDigitsAndZero() {
        assertEquals("0.50", AmountInput.fromMinor(50).text)
        assertEquals("12.34", AmountInput.fromMinor(1_234).text)
        assertEquals("0.00", AmountInput.fromMinor(0).text)
        assertEquals("99999999.99", AmountInput.fromMinor(9_999_999_999L).text)
    }

    @Test
    fun emptyInputHasNoAmountWhileZeroParsesToZero() {
        assertNull(AmountInput().toMinorOrNull())
        assertEquals(0L, AmountInput().appendDigit('0').toMinorOrNull())
    }
}
