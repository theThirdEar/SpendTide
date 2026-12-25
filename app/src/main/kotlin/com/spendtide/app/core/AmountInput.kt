package com.spendtide.app.core

private const val DECIMAL_SEPARATOR = '.'
private const val MINOR_SCALE = 100L
private const val MAX_INTEGER_DIGITS = 8
private const val MAX_FRACTION_DIGITS = 2

data class AmountInput(
    val text: String = "",
) {
    fun appendDigit(digit: Char): AmountInput {
        require(digit in '0'..'9') { "digit must be 0-9" }
        val decimalIndex = text.indexOf(DECIMAL_SEPARATOR)
        val nextText =
            when {
                decimalIndex >= 0 -> {
                    val fractionLength = text.length - decimalIndex - 1
                    if (fractionLength < MAX_FRACTION_DIGITS) text + digit else text
                }

                text == "0" -> {
                    if (digit == '0') text else digit.toString()
                }

                text.length < MAX_INTEGER_DIGITS -> {
                    text + digit
                }

                else -> {
                    text
                }
            }
        return if (nextText == text) this else AmountInput(nextText)
    }

    fun appendDecimal(): AmountInput {
        if (text.contains(DECIMAL_SEPARATOR)) return this
        return if (text.isEmpty()) AmountInput("0$DECIMAL_SEPARATOR") else AmountInput("$text$DECIMAL_SEPARATOR")
    }

    fun backspace(): AmountInput = if (text.isEmpty()) this else AmountInput(text.dropLast(1))

    fun clear(): AmountInput = AmountInput()

    fun toMinorOrNull(): Long? {
        val parts = text.split(DECIMAL_SEPARATOR, limit = 2)
        val integerPart = parts[0]
        val fractionPart = parts.getOrElse(1) { "" }
        val valid =
            text.isNotEmpty() &&
                integerPart.length <= MAX_INTEGER_DIGITS &&
                fractionPart.length <= MAX_FRACTION_DIGITS &&
                integerPart.all { it in '0'..'9' } &&
                fractionPart.all { it in '0'..'9' }
        return if (!valid) {
            null
        } else {
            val whole = integerPart.toLongOrNull()
            val fraction = fractionPart.padEnd(MAX_FRACTION_DIGITS, '0').toLongOrNull()
            if (whole == null || fraction == null) {
                null
            } else {
                (whole * MINOR_SCALE + fraction).takeIf { it <= Money.MAX_MINOR }
            }
        }
    }

    companion object {
        fun fromMinor(minor: Long): AmountInput {
            require(minor in 0..Money.MAX_MINOR) { "minor must be within 0..${Money.MAX_MINOR}" }
            val whole = minor / MINOR_SCALE
            val fraction = (minor % MINOR_SCALE).toString().padStart(MAX_FRACTION_DIGITS, '0')
            return AmountInput("$whole$DECIMAL_SEPARATOR$fraction")
        }
    }
}
