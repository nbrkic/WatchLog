package com.nemanja.watchlog.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset

class TvStatsTest {

    private val zone = ZoneOffset.UTC

    private fun millis(year: Int, month: Int, day: Int) =
        LocalDate.of(year, month, day).atTime(12, 0).toInstant(zone).toEpochMilli()

    private fun show(id: Int) = TvShow(
        id = id, name = "Show $id", originalName = "Show $id", overview = "", posterPath = null, backdropPath = null,
        firstAirDate = "2010-01-01", voteAverage = 8.0, voteCount = 100, genreIds = emptyList(), popularity = 1.0
    )

    private fun item(
        id: Int,
        episodes: Int = 1,
        runtime: Int? = null,
        rating: Int? = null,
        lastWatchedAt: Long = 0L
    ) = TvLibraryItem(
        show = show(id),
        structure = null,
        watched = (1..episodes).map { EpisodeRef(1, it) }.toSet(),
        lastWatchedAt = lastWatchedAt,
        note = rating?.let { TvShowNote(it.toDouble(), null) },
        episodeRuntime = runtime
    )

    @Test
    fun `watch time is watched episodes times the typical episode length`() {
        assertEquals(47 * 10, item(1, episodes = 10, runtime = 47).watchMinutes())
    }

    @Test
    fun `a show without a known episode length adds no watch time`() {
        assertEquals(0, item(1, episodes = 10, runtime = null).watchMinutes())
    }

    @Test
    fun `episodes per month covers the last months with zeros for quiet ones`() {
        val times = listOf(millis(2026, 9, 1), millis(2026, 9, 20), millis(2026, 7, 5))
        val result = episodesPerMonth(times, now = YearMonth.of(2026, 9), months = 3, zone = zone)
        assertEquals(
            listOf(YearMonth.of(2026, 7) to 1, YearMonth.of(2026, 8) to 0, YearMonth.of(2026, 9) to 2),
            result
        )
    }

    @Test
    fun `episodes older than the window are not counted`() {
        val result = episodesPerMonth(listOf(millis(2020, 1, 1)), now = YearMonth.of(2026, 9), months = 12, zone = zone)
        assertEquals(12, result.size)
        assertEquals(0, result.sumOf { it.second })
    }

    @Test
    fun `episodes per year are counted and ordered oldest first`() {
        val times = listOf(millis(2026, 1, 1), millis(2024, 6, 1), millis(2026, 2, 1), millis(2026, 3, 1))
        assertEquals(listOf(2024 to 1, 2026 to 3), episodesPerYear(times, zone))
    }

    @Test
    fun `highest and lowest rated shows ignore unrated ones`() {
        val library = listOf(item(1, rating = 7), item(2, rating = 9), item(3, rating = 4), item(4, rating = null))
        assertEquals(2, highestRatedShow(library)?.show?.id)
        assertEquals(3, lowestRatedShow(library)?.show?.id)
    }

    @Test
    fun `nothing rated means no highest or lowest`() {
        val library = listOf(item(1), item(2))
        assertNull(highestRatedShow(library))
        assertNull(lowestRatedShow(library))
    }

    @Test
    fun `equal ratings are broken by which show was watched most recently`() {
        val library = listOf(item(1, rating = 8, lastWatchedAt = 100), item(2, rating = 8, lastWatchedAt = 200))
        assertEquals(2, highestRatedShow(library)?.show?.id)
        assertEquals(2, lowestRatedShow(library)?.show?.id)
    }
}
