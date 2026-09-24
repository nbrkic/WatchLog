package com.nemanja.watchlog.domain.model

import com.nemanja.watchlog.domain.recommendation.movie
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

class WatchEntryDraftTest {

    private val zone = ZoneId.of("Europe/Belgrade")
    private val day = LocalDate.of(2026, 9, 20)
    private val now = LocalDate.of(2026, 9, 23).atTime(21, 30).atZone(zone).toInstant()

    private fun millis(date: LocalDate, hour: Int, minute: Int = 0) =
        date.atTime(hour, minute).atZone(zone).toInstant().toEpochMilli()

    private fun draft(
        on: LocalDate = day,
        start: LocalTime? = null,
        end: LocalTime? = null
    ) = WatchEntryDraft(watchedOn = on, sessionStart = start, sessionEnd = end)

    // --- which timestamp gets stored ---

    @Test
    fun `logging for today stores the current moment`() {
        val today = now.atZone(zone).toLocalDate()
        assertEquals(now.toEpochMilli(), draft(on = today).watchedAt(zone = zone, now = now))
    }

    @Test
    fun `logging for another day stores noon of that day`() {
        assertEquals(millis(day, 12), draft().watchedAt(zone = zone, now = now))
    }

    @Test
    fun `editing without changing the date keeps the original timestamp`() {
        val original = millis(day, 18, 45)
        assertEquals(original, draft().watchedAt(original = original, zone = zone, now = now))
    }

    @Test
    fun `changing the date discards the original timestamp`() {
        val original = millis(day, 18, 45)
        val moved = draft(on = day.minusDays(2))
        assertEquals(millis(day.minusDays(2), 12), moved.watchedAt(original = original, zone = zone, now = now))
    }

    @Test
    fun `a session start decides the timestamp`() {
        val d = draft(start = LocalTime.of(20, 15))
        assertEquals(millis(day, 20, 15), d.watchedAt(original = millis(day, 9), zone = zone, now = now))
    }

    // --- the session ---

    @Test
    fun `no start means no session even if an end was picked`() {
        assertNull(draft(end = LocalTime.of(22, 0)).session(zone))
    }

    @Test
    fun `a start alone is a session with an unknown end`() {
        val session = draft(start = LocalTime.of(20, 0)).session(zone)!!
        assertEquals(millis(day, 20), session.startAt)
        assertNull(session.endAt)
        assertNull(session.durationMinutes)
    }

    @Test
    fun `start and end on the same evening give the duration`() {
        val session = draft(start = LocalTime.of(20, 0), end = LocalTime.of(22, 15)).session(zone)!!
        assertEquals(135, session.durationMinutes)
    }

    @Test
    fun `an end before the start means the movie ran past midnight`() {
        val session = draft(start = LocalTime.of(23, 0), end = LocalTime.of(1, 30)).session(zone)!!
        assertEquals(millis(day.plusDays(1), 1, 30), session.endAt)
        assertEquals(150, session.durationMinutes)
    }

    @Test
    fun `an end equal to the start is dropped`() {
        val session = draft(start = LocalTime.of(20, 0), end = LocalTime.of(20, 0)).session(zone)!!
        assertNull(session.endAt)
    }

    // --- turning a stored entry back into a form ---

    @Test
    fun `editing an entry and saving it unchanged reproduces the same values`() {
        val session = WatchSession(startAt = millis(day, 23), endAt = millis(day.plusDays(1), 1))
        val entry = WatchedEntry(
            id = 1, movie = movie(1), watchedAt = session.startAt!!, notes = null,
            rating = 8.0, review = "Great", session = session
        )
        val draft = WatchEntryDraft.from(entry, zone)

        assertEquals(day, draft.watchedOn)
        assertEquals(8.0, draft.rating)
        assertEquals("Great", draft.review)
        assertEquals(entry.watchedAt, draft.watchedAt(original = entry.watchedAt, zone = zone, now = now))
        assertEquals(session, draft.session(zone))
    }

    @Test
    fun `an entry without a session round-trips to a draft without one`() {
        val at = millis(day, 18, 10)
        val entry = WatchedEntry(id = 2, movie = movie(2), watchedAt = at, notes = null, rating = null, review = null)
        val draft = WatchEntryDraft.from(entry, zone)

        assertNull(draft.sessionStart)
        assertNull(draft.session(zone))
        assertEquals(at, draft.watchedAt(original = at, zone = zone, now = now))
    }

    @Test
    fun `forToday starts on the current date with nothing filled in`() {
        val d = WatchEntryDraft.forToday(zone)
        assertEquals(Instant.now().atZone(zone).toLocalDate(), d.watchedOn)
        assertNull(d.rating)
        assertNull(d.sessionStart)
    }

    // --- what a watch counts for in "total watch time" ---

    private fun entry(runtime: Int?, session: WatchSession?) = WatchedEntry(
        id = 1, movie = movie(1).copy(runtime = runtime), watchedAt = 0, notes = null,
        rating = null, review = null, session = session
    )

    @Test
    fun `watch time prefers the logged session over the runtime`() {
        val session = WatchSession(startAt = 0, endAt = 100 * 60_000L)
        assertEquals(100, entry(runtime = 136, session = session).watchMinutes)
    }

    @Test
    fun `watch time falls back to the runtime without a usable session`() {
        assertEquals(136, entry(runtime = 136, session = null).watchMinutes)
        assertEquals(136, entry(runtime = 136, session = WatchSession(startAt = 5, endAt = null)).watchMinutes)
        // An end before the start is bad data (e.g. from an import), not a negative duration.
        assertEquals(136, entry(runtime = 136, session = WatchSession(startAt = 100_000, endAt = 50_000)).watchMinutes)
    }

    @Test
    fun `watch time is zero when neither a session nor a runtime is known`() {
        assertEquals(0, entry(runtime = null, session = null).watchMinutes)
    }
}
