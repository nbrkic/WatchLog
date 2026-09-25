package com.nemanja.watchlog.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import java.util.Locale

/** "2h 15min" / "45min" — the same in every supported language, so it isn't a string resource. */
fun formatWatchMinutes(totalMinutes: Int): String {
    val hours = totalMinutes / 60
    val minutes = totalMinutes % 60
    return if (hours > 0) "${hours}h ${minutes}min" else "${minutes}min"
}

/** Date and time formatters for the language the app is showing right now (they update on a language change). */
@Composable
fun rememberDateFormatter(): DateTimeFormatter {
    val locale = LocalConfiguration.current.locales[0]
    return remember(locale) { DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale) }
}

@Composable
fun rememberTimeFormatter(): DateTimeFormatter {
    val locale = LocalConfiguration.current.locales[0]
    return remember(locale) { DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(locale) }
}

/** "September" / "septembar" - the month's own name for the language, capitalized. */
fun YearMonth.monthName(locale: Locale): String =
    month.getDisplayName(TextStyle.FULL_STANDALONE, locale).replaceFirstChar { it.titlecase(locale) }

/** "September 2026". */
fun YearMonth.monthAndYear(locale: Locale): String = "${monthName(locale)} $year"

fun DateTimeFormatter.formatMillis(epochMillis: Long): String =
    format(Instant.ofEpochMilli(epochMillis).atZone(ZoneId.systemDefault()))
