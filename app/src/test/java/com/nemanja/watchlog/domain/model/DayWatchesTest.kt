package com.nemanja.watchlog.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset

class DayWatchesTest {

    private val zone = ZoneOffset.UTC
    private val day = LocalDate.of(2026, 9, 24)

    private fun at(date: LocalDate, hour: Int) = date.atTime(hour, 0).toInstant(zone).toEpochMilli()

    private fun movie(id: Int, title: String = "Movie $id") = Movie(
        id = id, title = title, originalTitle = title, overview = "", posterPath = null, backdropPath = null,
        releaseDate = null, voteAverage = 0.0, voteCount = 0, genreIds = emptyList(), popularity = 0.0
    )

    private fun show(id: Int, name: String = "Show $id") = TvShow(
        id = id, name = name, originalName = name, overview = "", posterPath = null, backdropPath = null,
        firstAirDate = null, voteAverage = 0.0, voteCount = 0, genreIds = emptyList(), popularity = 0.0
    )

    private fun watched(entryId: Long, movieId: Int, watchedAt: Long) =
        WatchedEntry(id = entryId, movie = movie(movieId), watchedAt = watchedAt, notes = null, rating = null, review = null)

    private fun episode(showId: Int, season: Int, number: Int, watchedAt: Long) =
        EpisodeWatch(show(showId), EpisodeRef(season, number), watchedAt)

    @Test
    fun `only what was watched on that day is included`() {
        val result = watchesOn(
            day,
            movies = listOf(watched(1, 10, at(day, 20)), watched(2, 11, at(day.minusDays(1), 20))),
            episodes = listOf(episode(5, 1, 1, at(day, 21)), episode(5, 1, 2, at(day.plusDays(1), 9))),
            zone = zone
        )
        assertEquals(1, result.movieCount)
        assertEquals(1, result.episodeCount)
    }

    @Test
    fun `a day with nothing watched is empty`() {
        val result = watchesOn(day, emptyList(), emptyList(), zone)
        assertTrue(result.items.isEmpty())
        assertEquals(0, result.movieCount)
        assertEquals(0, result.episodeCount)
    }

    @Test
    fun `movies and shows are mixed in the order they were watched`() {
        val result = watchesOn(
            day,
            movies = listOf(watched(1, 10, at(day, 22))),
            episodes = listOf(episode(5, 1, 1, at(day, 19)), episode(6, 3, 4, at(day, 23))),
            zone = zone
        )
        assertEquals(
            listOf("show-5", "movie-10", "show-6"),
            result.items.map {
                when (it) {
                    is DayItem.MovieWatch -> "movie-${it.entry.movie.id}"
                    is DayItem.ShowWatch -> "show-${it.show.id}"
                }
            }
        )
    }

    @Test
    fun `several episodes of one show are one entry in watching order`() {
        val result = watchesOn(
            day,
            movies = emptyList(),
            episodes = listOf(episode(5, 1, 3, at(day, 22)), episode(5, 1, 1, at(day, 20)), episode(5, 1, 2, at(day, 21))),
            zone = zone
        )
        val entry = result.items.single() as DayItem.ShowWatch
        assertEquals(listOf(EpisodeRef(1, 1), EpisodeRef(1, 2), EpisodeRef(1, 3)), entry.episodes)
        assertEquals(at(day, 20), entry.at)
        assertEquals(3, result.episodeCount)
    }

    @Test
    fun `a movie watched twice that day is two entries`() {
        val result = watchesOn(day, listOf(watched(1, 10, at(day, 10)), watched(2, 10, at(day, 20))), emptyList(), zone)
        assertEquals(2, result.movieCount)
    }

    @Test
    fun `the day is decided in the given time zone`() {
        // 23:30 UTC on the 23rd is already the 24th in UTC+2.
        val lateEvening = day.minusDays(1).atTime(23, 30).toInstant(zone).toEpochMilli()
        val plusTwo = ZoneOffset.ofHours(2)
        assertEquals(1, watchesOn(day, listOf(watched(1, 10, lateEvening)), emptyList(), plusTwo).movieCount)
        assertEquals(0, watchesOn(day, listOf(watched(1, 10, lateEvening)), emptyList(), zone).movieCount)
    }

    @Test
    fun `episodes group into runs of consecutive numbers per season`() {
        val runs = episodeRuns(
            listOf(EpisodeRef(1, 5), EpisodeRef(1, 1), EpisodeRef(1, 2), EpisodeRef(1, 3), EpisodeRef(2, 1), EpisodeRef(2, 2), EpisodeRef(1, 3))
        )
        assertEquals(listOf(EpisodeRun(1, 1, 3), EpisodeRun(1, 5, 5), EpisodeRun(2, 1, 2)), runs)
    }

    @Test
    fun `the last episode of a season and the first of the next are not one run`() {
        assertEquals(
            listOf(EpisodeRun(1, 10, 10), EpisodeRun(2, 11, 11)),
            episodeRuns(listOf(EpisodeRef(1, 10), EpisodeRef(2, 11)))
        )
    }
}
