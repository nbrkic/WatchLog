package com.nemanja.watchlog.domain.model

import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId

private fun WatchedEntry.month(zone: ZoneId): YearMonth = YearMonth.from(Instant.ofEpochMilli(watchedAt).atZone(zone))

/**
 * The average rating given in each of [months], oldest first. Months with no rated watch are left out
 * rather than counted as zero, so a trend line only ever connects real data.
 */
fun monthlyAverageRatings(
    history: List<WatchedEntry>,
    months: List<YearMonth>,
    zone: ZoneId = ZoneId.systemDefault()
): List<Pair<YearMonth, Double>> {
    val ratingsByMonth = history
        .filter { it.rating != null }
        .groupBy({ it.month(zone) }, { it.rating!! })
    return months.mapNotNull { month -> ratingsByMonth[month]?.let { month to it.average() } }
}

/** How many watches (rewatches included) fall in each calendar year, oldest year first. */
fun watchesPerYear(history: List<WatchedEntry>, zone: ZoneId = ZoneId.systemDefault()): List<Pair<Int, Int>> =
    history
        .groupingBy { Instant.ofEpochMilli(it.watchedAt).atZone(zone).year }
        .eachCount()
        .entries
        .sortedBy { it.key }
        .map { it.key to it.value }

/** The best-rated watch; among equal ratings the most recent one. Null when nothing has been rated. */
fun highestRated(history: List<WatchedEntry>): WatchedEntry? =
    history.filter { it.rating != null }.maxWithOrNull(compareBy<WatchedEntry> { it.rating }.thenBy { it.watchedAt })

/** The worst-rated watch; among equal ratings the most recent one. Null when nothing has been rated. */
fun lowestRated(history: List<WatchedEntry>): WatchedEntry? =
    history.filter { it.rating != null }.minWithOrNull(compareBy<WatchedEntry> { it.rating }.thenByDescending { it.watchedAt })
