package com.nemanja.watchlog.domain.model

import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId

/**
 * Minutes spent on a show: every episode marked watched, at the show's typical episode length. A show whose
 * length TMDB never gave (or whose details were never opened) adds nothing rather than a guess.
 */
fun TvLibraryItem.watchMinutes(): Int = watched.size * (episodeRuntime ?: 0)

/** How many episodes were watched in each of the last [months] months, ending at [now], oldest first. */
fun episodesPerMonth(
    watchTimes: List<Long>,
    now: YearMonth,
    months: Int = 12,
    zone: ZoneId = ZoneId.systemDefault()
): List<Pair<YearMonth, Int>> {
    val counts = watchTimes
        .groupingBy { YearMonth.from(Instant.ofEpochMilli(it).atZone(zone)) }
        .eachCount()
    return (months - 1 downTo 0).map { offset ->
        val month = now.minusMonths(offset.toLong())
        month to (counts[month] ?: 0)
    }
}

/** How many episodes were watched in each calendar year, oldest year first. */
fun episodesPerYear(watchTimes: List<Long>, zone: ZoneId = ZoneId.systemDefault()): List<Pair<Int, Int>> =
    watchTimes
        .groupingBy { Instant.ofEpochMilli(it).atZone(zone).year }
        .eachCount()
        .entries
        .sortedBy { it.key }
        .map { it.key to it.value }

/** The show the user rated highest; among equal ratings the one watched most recently. Null when none is rated. */
fun highestRatedShow(items: List<TvLibraryItem>): TvLibraryItem? =
    items.filter { it.note?.rating != null }
        .maxWithOrNull(compareBy<TvLibraryItem> { it.note?.rating }.thenBy { it.lastWatchedAt })

/** The show the user rated lowest; among equal ratings the one watched most recently. Null when none is rated. */
fun lowestRatedShow(items: List<TvLibraryItem>): TvLibraryItem? =
    items.filter { it.note?.rating != null }
        .minWithOrNull(compareBy<TvLibraryItem> { it.note?.rating }.thenByDescending { it.lastWatchedAt })
