package com.spendtide.app.core

import java.math.BigDecimal
import java.text.NumberFormat
import java.util.Currency
import java.util.Locale

@JvmInline
value class Money(
    val minor: Long,
) {
    fun format(locale: Locale): String {
        val formatter = NumberFormat.getCurrencyInstance(locale)
        formatter.currency = Currency.getInstance(CNY_CURRENCY_CODE)
        return formatter.format(BigDecimal.valueOf(minor, MINOR_SCALE_DIGITS))
    }

    companion object {
        const val CNY_CURRENCY_CODE = "CNY"
        const val MASK = "••••"
        const val MAX_MINOR = 9_999_999_999L
        private const val MINOR_SCALE_DIGITS = 2
    }
}
