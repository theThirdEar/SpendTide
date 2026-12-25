package com.spendtide.app.domain.record

import com.spendtide.app.core.Money
import java.time.Instant

internal object RecordRules {
    const val MAX_NOTE_CODE_POINTS = 200

    val minOccurredAt: Instant = Instant.parse("1970-01-01T00:00:00Z")
    val maxOccurredAt: Instant = Instant.parse("2100-12-31T23:59:59Z")

    fun isValidAmount(amountMinor: Long): Boolean = amountMinor in 1..Money.MAX_MINOR

    fun isValidNote(note: String): Boolean = note.codePointCount(0, note.length) <= MAX_NOTE_CODE_POINTS

    fun isValidTime(occurredAt: Instant): Boolean = occurredAt in minOccurredAt..maxOccurredAt
}
