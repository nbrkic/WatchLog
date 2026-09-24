package com.nemanja.watchlog.domain.model

import com.nemanja.watchlog.domain.recommendation.movie
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset

class WatchStatsTest {

    private val zone = ZoneOffset.UTC

    private fun at(year: Int, month: Int, day: Int) =
        LocalDate.of(year, month, day).atStartOfDay(zone).toInstant().toEpochMilli()

    private var nextId = 1L

    private fun watch(movieId: Int, on: Long, rating: Int?) =
        WatchedEntry(id = nextId++, movie = movie(movieId), watchedAt = on, notes = null, rating = rating?.toDouble(), review = null)

    private val months = listOf(YearMonth.of(2026, 7), YearMonth.of(2026, 8), YearMonth.of(2026, 9))

    // --- monthly average rating ---

    @Test
    fun `ratings in the same month are averaged`() {
        val history = listOf(watch(1, at(2026, 8, 3), 8), watch(2, at(2026, 8, 20), 5))
        assertEquals(listOf(YearMonth.of(2026, 8) to 6.5), monthlyAverageRatings(history, months, zone))
    }

    @Test
    fun `months without a rated watch are left out, not counted as zero`() {
        val history = listOf(
            watch(1, at(2026, 7, 1), 9),
            watch(2, at(2026, 8, 1), null), // watched but never rated
            watch(3, at(2026, 9, 1), 7)
        )
        assertEquals(
            listOf(YearMonth.of(2026, 7) to 9.0, YearMonth.of(2026, 9) to 7.0),
            monthlyAverageRatings(history, months, zone)
        )
    }

    @Test
    fun `watches outside the requested months are ignored and the order follows the months`() {
        val history = listOf(watch(1, at(2025, 1, 1), 10), watch(2, at(2026, 9, 9), 6), watch(3, at(2026, 7, 9), 4))
        assertEquals(
            listOf(YearMonth.of(2026, 7) to 4.0, YearMonth.of(2026, 9) to 6.0),
            monthlyAverageRatings(history, months, zone)
        )
    }

    @Test
    fun `the calendar month depends on the time zone`() {
        val lateOnTheThirtyFirst = LocalDate.of(2026, 8, 31).atTime(23, 30).atZone(zone).toInstant().toEpochMilli()
        val history = listOf(watch(1, lateOnTheThirtyFirst, 8))
        val ahead = ZoneOffset.ofHours(2) // already September 1st there
        assertEquals(listOf(YearMonth.of(2026, 9) to 8.0), monthlyAverageRatings(history, months, ahead))
        assertEquals(listOf(YearMonth.of(2026, 8) to 8.0), monthlyAverageRatings(history, months, zone))
    }

    // --- per year ---

    @Test
    fun `watches per year are counted with rewatches and sorted oldest first`() {
        val history = listOf(
            watch(1, at(2026, 2, 1), 5), watch(1, at(2026, 9, 1), 5), watch(2, at(2024, 5, 5), null), watch(3, at(2026, 1, 1), 9)
        )
        assertEquals(listOf(2024 to 1, 2026 to 3), watchesPerYear(history, zone))
    }

    @Test
    fun `no history gives no years`() {
        assertEquals(emptyList<Pair<Int, Int>>(), watchesPerYear(emptyList(), zone))
    }

    // --- highest and lowest ---

    @Test
    fun `highest and lowest pick by rating`() {
        val history = listOf(watch(1, at(2026, 1, 1), 7), watch(2, at(2026, 1, 2), 10), watch(3, at(2026, 1, 3), 2), watch(4, at(2026, 1, 4), null))
        assertEquals(2, highestRated(history)!!.movie.id)
        assertEquals(3, lowestRated(history)!!.movie.id)
    }

    @Test
    fun `equal ratings resolve to the most recent watch`() {
        val history = listOf(watch(1, at(2026, 1, 1), 9), watch(2, at(2026, 6, 1), 9), watch(3, at(2026, 3, 1), 3), watch(4, at(2026, 8, 1), 3))
        assertEquals(2, highestRated(history)!!.movie.id)
        assertEquals(4, lowestRated(history)!!.movie.id)
    }

    @Test
    fun `nothing rated means no highest or lowest`() {
        val history = listOf(watch(1, at(2026, 1, 1), null))
        assertNull(highestRated(history))
        assertNull(lowestRated(history))
        assertNull(highestRated(emptyList()))
    }
}
