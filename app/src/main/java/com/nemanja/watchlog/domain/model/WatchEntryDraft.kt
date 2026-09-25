package com.nemanja.watchlog.domain.model

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

/**
 * What the "log a watch" form edits: a calendar date, times of day and free text. Turning that into
 * stored timestamps lives here (pure, testable) rather than in the UI or the database layer.
 */
data class WatchEntryDraft(
    val watchedOn: LocalDate,
    val rating: Double? = null,
    val review: String? = null,
    val notes: String? = null,
    val sessionStart: LocalTime? = null,
    val sessionEnd: LocalTime? = null,
    /** A legacy watch: watched a while ago, date unknown. Then [watchedOn] and the session are not used at all. */
    val isLegacy: Boolean = false
) {

    /**
     * The timestamp to store for this watch. Precedence: an explicit session start, then the entry's
     * original timestamp if the date didn't change (so editing a rating doesn't reshuffle history),
     * then "right now" for today, and noon for any other day (no time was given, so avoid midnight
     * edge cases around time zones).
     */
    fun watchedAt(
        original: Long? = null,
        zone: ZoneId = ZoneId.systemDefault(),
        now: Instant = Instant.now()
    ): Long = when {
        sessionStart != null -> watchedOn.atTime(sessionStart).atZone(zone).toInstant().toEpochMilli()
        original != null && Instant.ofEpochMilli(original).atZone(zone).toLocalDate() == watchedOn -> original
        watchedOn == now.atZone(zone).toLocalDate() -> now.toEpochMilli()
        else -> watchedOn.atTime(LocalTime.NOON).atZone(zone).toInstant().toEpochMilli()
    }

    /**
     * A session needs a start. An end that is earlier than the start means the movie ran past midnight;
     * an end equal to the start carries no information and is dropped.
     */
    fun session(zone: ZoneId = ZoneId.systemDefault()): WatchSession? {
        if (isLegacy) return null
        val start = sessionStart ?: return null
        val startAt = watchedOn.atTime(start).atZone(zone).toInstant().toEpochMilli()
        val end = sessionEnd
        val endAt = when {
            end == null || end == start -> null
            end.isAfter(start) -> watchedOn.atTime(end).atZone(zone).toInstant().toEpochMilli()
            else -> watchedOn.plusDays(1).atTime(end).atZone(zone).toInstant().toEpochMilli()
        }
        return WatchSession(startAt, endAt)
    }

    companion object {
        fun forToday(zone: ZoneId = ZoneId.systemDefault()) = WatchEntryDraft(watchedOn = LocalDate.now(zone))

        fun from(entry: WatchedEntry, zone: ZoneId = ZoneId.systemDefault()) = WatchEntryDraft(
            // A legacy watch has no date; the form starts on today in case the user gives it one.
            watchedOn = entry.watchedAt?.let { Instant.ofEpochMilli(it).atZone(zone).toLocalDate() } ?: LocalDate.now(zone),
            isLegacy = entry.isLegacy,
            rating = entry.rating,
            review = entry.review,
            notes = entry.notes,
            sessionStart = entry.session?.startAt?.let { Instant.ofEpochMilli(it).atZone(zone).toLocalTime() },
            sessionEnd = entry.session?.endAt?.let { Instant.ofEpochMilli(it).atZone(zone).toLocalTime() }
        )
    }
}
