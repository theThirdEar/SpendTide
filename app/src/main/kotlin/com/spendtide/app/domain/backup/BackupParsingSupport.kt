package com.spendtide.app.domain.backup

import com.spendtide.app.domain.category.CategoryType
import java.time.Instant
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.util.Locale
import java.util.UUID

internal const val MAX_AMOUNT_MINOR = 9_999_999_999L
internal const val MAX_SORT_ORDER = 1_000_000

internal val MIN_RECORD_INSTANT: Instant = Instant.parse("1970-01-01T00:00:00Z")
internal val MAX_RECORD_INSTANT: Instant = Instant.parse("2100-12-31T23:59:59Z")

private val UUID_PATTERN =
    Regex("[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}")

internal class ImportRejectedException(
    val code: ImportFailureCode,
    message: String,
) : Exception(message)

internal class InvalidRowException(
    message: String,
) : Exception(message)

internal fun reject(
    code: ImportFailureCode,
    message: String,
): Nothing = throw ImportRejectedException(code, message)

internal fun invalidRow(message: String): Nothing = throw InvalidRowException(message)

internal fun parseOffsetInstant(value: String): Instant? =
    try {
        OffsetDateTime.parse(value, DateTimeFormatter.ISO_OFFSET_DATE_TIME).toInstant()
    } catch (_: DateTimeParseException) {
        null
    }

internal fun normalizeUuid(value: String): String? =
    if (UUID_PATTERN.matches(value)) {
        UUID.fromString(value).toString()
    } else {
        null
    }

internal fun codePointLength(value: String): Int = value.codePointCount(0, value.length)

internal fun truncateToCodePoints(
    value: String,
    maxCodePoints: Int,
): String {
    if (codePointLength(value) <= maxCodePoints) return value
    val end = value.offsetByCodePoints(0, maxCodePoints)
    return value.substring(0, end)
}

internal fun normalizeName(value: String): String = value.trim().lowercase(Locale.ROOT)

internal fun parseCategoryType(value: String): CategoryType? =
    when (value) {
        "EXPENSE" -> CategoryType.EXPENSE
        "INCOME" -> CategoryType.INCOME
        else -> null
    }
