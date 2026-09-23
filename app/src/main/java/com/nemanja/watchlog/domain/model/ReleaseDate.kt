package com.nemanja.watchlog.domain.model

import java.time.LocalDate

/** How far ahead "coming soon" looks; beyond this, dates are mostly placeholders that keep moving. */
const val UPCOMING_WINDOW_DAYS = 180L

/**
 * TMDB's `release_date` is a full `YYYY-MM-DD` date, but it is an empty string when unknown and this
 * must never crash a screen, so anything that isn't exactly a valid date is treated as unknown.
 */
fun parseReleaseDate(raw: String?): LocalDate? =
    raw?.takeIf { it.length == 10 }?.let { runCatching { LocalDate.parse(it) }.getOrNull() }

/** True only for a known date after [today]: a film released today counts as out. */
fun isUnreleased(releaseDate: LocalDate?, today: LocalDate = LocalDate.now()): Boolean =
    releaseDate != null && releaseDate.isAfter(today)

/** Films releasing from tomorrow until [UPCOMING_WINDOW_DAYS] from now. */
fun upcomingRange(today: LocalDate): ClosedRange<LocalDate> =
    today.plusDays(1)..today.plusDays(UPCOMING_WINDOW_DAYS)
