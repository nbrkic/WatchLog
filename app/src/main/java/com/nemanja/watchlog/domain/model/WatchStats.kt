package com.nemanja.watchlog.domain.model

import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId

/**
 * The average rating given in each of [months], oldest first. Months with no rated watch are left out
 * rather than counted as zero, so a trend line only ever connects real data. A legacy watch has no date, so it
 * belongs to no month and does not take part.
 */
fun monthlyAverageRatings(
    history: List<WatchedEntry>,
    months: List<YearMonth>,
    zone: ZoneId = ZoneId.systemDefault()
): List<Pair<YearMonth, Double>> {
    val ratingsByMonth = history
        .mapNotNull { entry ->
            val at = entry.watchedAt
            val rating = entry.rating
            if (at == null || rating == null) null else YearMonth.from(Instant.ofEpochMilli(at).atZone(zone)) to rating
        }
        .groupBy({ it.first }, { it.second })
    return months.mapNotNull { month -> ratingsByMonth[month]?.let { month to it.average() } }
}

/** How many watches (rewatches included) fall in each calendar year, oldest year first. Legacy watches have no year. */
fun watchesPerYear(history: List<WatchedEntry>, zone: ZoneId = ZoneId.systemDefault()): List<Pair<Int, Int>> =
    history
        .mapNotNull { it.watchedAt }
        .groupingBy { Instant.ofEpochMilli(it).atZone(zone).year }
        .eachCount()
        .entries
        .sortedBy { it.key }
        .map { it.key to it.value }

/** The best-rated watch; among equal ratings the most recent one (a legacy watch counts as the oldest). */
fun highestRated(history: List<WatchedEntry>): WatchedEntry? =
    history.filter { it.rating != null }.maxWithOrNull(compareBy<WatchedEntry> { it.rating }.thenBy { it.watchedAt ?: Long.MIN_VALUE })

/** The worst-rated watch; among equal ratings the most recent one (a legacy watch counts as the oldest). */
fun lowestRated(history: List<WatchedEntry>): WatchedEntry? =
    history.filter { it.rating != null }.minWithOrNull(compareBy<WatchedEntry> { it.rating }.thenByDescending { it.watchedAt ?: Long.MIN_VALUE })
