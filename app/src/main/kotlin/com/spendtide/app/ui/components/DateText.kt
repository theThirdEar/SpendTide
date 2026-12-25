package com.spendtide.app.ui.components

import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

internal fun formatMonthTitle(
    month: YearMonth,
    locale: Locale,
): String {
    val pattern = if (locale.language == "zh") "yyyy年M月" else "MMMM yyyy"
    return DateTimeFormatter.ofPattern(pattern, locale).format(month)
}

internal fun formatYearTitle(
    year: Int,
    locale: Locale,
): String = if (locale.language == "zh") "${year}年" else year.toString()

internal fun formatDayTitle(
    date: LocalDate,
    locale: Locale,
): String {
    val pattern = if (locale.language == "zh") "M月d日 EEE" else "EEE, MMM d"
    return DateTimeFormatter.ofPattern(pattern, locale).format(date)
}

internal fun formatDate(
    date: LocalDate,
    locale: Locale,
): String = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale).format(date)

internal fun formatTime(
    instant: Instant,
    zone: ZoneId,
    locale: Locale,
): String =
    DateTimeFormatter
        .ofPattern("HH:mm", locale)
        .format(instant.atZone(zone))

internal fun formatDateTime(
    instant: Instant,
    zone: ZoneId,
    locale: Locale,
): String =
    DateTimeFormatter
        .ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT)
        .withLocale(locale)
        .format(instant.atZone(zone))
