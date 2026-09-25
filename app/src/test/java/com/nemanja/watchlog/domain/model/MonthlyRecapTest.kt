package com.nemanja.watchlog.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset

class MonthlyRecapTest {

    private val zone = ZoneOffset.UTC
    private val september = YearMonth.of(2026, 9)

    private fun at(year: Int, month: Int, day: Int, hour: Int = 20) =
        LocalDate.of(year, month, day).atTime(hour, 0).toInstant(zone).toEpochMilli()

    private fun sep(day: Int, hour: Int = 20) = at(2026, 9, day, hour)

    private fun movie(id: Int, runtime: Int? = 100, genres: List<Int> = emptyList()) = Movie(
        id = id, title = "Movie $id", originalTitle = "Movie $id", overview = "", posterPath = null, backdropPath = null,
        releaseDate = null, voteAverage = 0.0, voteCount = 0, genreIds = genres, popularity = 0.0, runtime = runtime
    )

    private fun show(id: Int, genres: List<Int> = emptyList()) = TvShow(
        id = id, name = "Show $id", originalName = "Show $id", overview = "", posterPath = null, backdropPath = null,
        firstAirDate = null, voteAverage = 0.0, voteCount = 0, genreIds = genres, popularity = 0.0
    )

    private var nextId = 1L

    private fun watch(movie: Movie, at: Long, rating: Double? = null, session: WatchSession? = null) =
        WatchedEntry(id = nextId++, movie = movie, watchedAt = at, notes = null, rating = rating, review = null, session = session)

    private fun episode(show: TvShow, season: Int, number: Int, at: Long, runtime: Int? = 45) =
        EpisodeWatch(show, EpisodeRef(season, number), at, runtime)

    private fun recap(movies: List<WatchedEntry> = emptyList(), episodes: List<EpisodeWatch> = emptyList(), ratings: Map<Int, Double> = emptyMap()) =
        buildRecap(september, movies, episodes, ratings, zone)

    @Test
    fun `only the watches of that month are counted`() {
        val result = recap(
            movies = listOf(watch(movie(1), sep(3)), watch(movie(2), at(2026, 8, 31, 23)), watch(movie(3), at(2026, 10, 1, 0))),
            episodes = listOf(episode(show(5), 1, 1, sep(4)), episode(show(5), 1, 2, at(2026, 10, 2)))
        )
        assertEquals(1, result.movieWatches)
        assertEquals(1, result.episodeCount)
    }

    @Test
    fun `the month is decided in the given time zone`() {
        // 23:30 UTC on 30 September is already 1 October in UTC+2.
        val lateEvening = at(2026, 9, 30, 23) + 30 * 60_000L
        val plusTwo = ZoneOffset.ofHours(2)
        assertEquals(1, buildRecap(september, listOf(watch(movie(1), lateEvening)), emptyList(), zone = zone).movieWatches)
        assertEquals(0, buildRecap(september, listOf(watch(movie(1), lateEvening)), emptyList(), zone = plusTwo).movieWatches)
    }

    @Test
    fun `an empty month is empty`() {
        val result = recap()
        assertTrue(result.isEmpty)
        assertEquals(0, result.totalMinutes)
        assertEquals(0, result.activeDays)
        assertNull(result.busiestDay)
        assertNull(result.averageMovieRating)
        assertEquals(List(7) { 0 }, result.weekdayCounts)
    }

    @Test
    fun `watch time adds movie runtimes and episode lengths`() {
        val result = recap(
            movies = listOf(watch(movie(1, runtime = 120), sep(3)), watch(movie(2, runtime = 90), sep(4))),
            episodes = listOf(episode(show(5), 1, 1, sep(5), runtime = 50), episode(show(5), 1, 2, sep(5), runtime = 50))
        )
        assertEquals(210, result.movieMinutes)
        assertEquals(100, result.episodeMinutes)
        assertEquals(310, result.totalMinutes)
    }

    @Test
    fun `a logged session counts instead of the runtime`() {
        val session = WatchSession(startAt = sep(3, 20), endAt = sep(3, 20) + 95 * 60_000L)
        val result = recap(movies = listOf(watch(movie(1, runtime = 120), sep(3), session = session)))
        assertEquals(95, result.movieMinutes)
    }

    @Test
    fun `titles with no known length add nothing and are counted`() {
        val result = recap(
            movies = listOf(watch(movie(1, runtime = null), sep(3)), watch(movie(2, runtime = 100), sep(4))),
            episodes = listOf(episode(show(5), 1, 1, sep(5), runtime = null))
        )
        assertEquals(100, result.totalMinutes)
        assertEquals(2, result.titlesWithoutRuntime)
    }

    @Test
    fun `a rewatched movie is one title but two watches with both times counted`() {
        val result = recap(movies = listOf(watch(movie(1, runtime = 100), sep(3)), watch(movie(1, runtime = 100), sep(20))))
        assertEquals(1, result.movies.size)
        assertEquals(2, result.movies.single().watches)
        assertEquals(2, result.movieWatches)
        assertEquals(200, result.movieMinutes)
    }

    @Test
    fun `movies are in the order they were first watched`() {
        val result = recap(movies = listOf(watch(movie(2), sep(10)), watch(movie(1), sep(3)), watch(movie(3), sep(7))))
        assertEquals(listOf(1, 3, 2), result.movies.map { it.movie.id })
    }

    @Test
    fun `episodes of one show are one entry, and the show with the most episodes comes first`() {
        val a = show(1)
        val b = show(2)
        val result = recap(
            episodes = listOf(
                episode(a, 1, 2, sep(3)), episode(a, 1, 1, sep(3)),
                episode(b, 1, 1, sep(4)), episode(b, 1, 2, sep(4)), episode(b, 1, 3, sep(4))
            )
        )
        assertEquals(listOf(2, 1), result.shows.map { it.show.id })
        assertEquals(listOf(EpisodeRef(1, 1), EpisodeRef(1, 2)), result.shows.last().episodes)
        assertEquals(5, result.episodeCount)
        assertEquals(2, result.mostWatchedShow?.show?.id)
    }

    @Test
    fun `active days, the longest run and the busiest day`() {
        val result = recap(
            movies = listOf(watch(movie(1), sep(1)), watch(movie(2), sep(2)), watch(movie(3), sep(3)), watch(movie(4), sep(10))),
            episodes = listOf(episode(show(5), 1, 1, sep(10)), episode(show(5), 1, 2, sep(10)), episode(show(5), 1, 3, sep(20)))
        )
        assertEquals(5, result.activeDays)
        assertEquals(3, result.longestRun)
        assertEquals(BusiestDay(LocalDate.of(2026, 9, 10), 3), result.busiestDay)
    }

    @Test
    fun `equally busy days pick the earlier one`() {
        val result = recap(movies = listOf(watch(movie(1), sep(20)), watch(movie(2), sep(5))))
        assertEquals(LocalDate.of(2026, 9, 5), result.busiestDay?.date)
    }

    @Test
    fun `weekday counts start on monday`() {
        // 2026-09-07 is a Monday, 2026-09-13 a Sunday.
        val result = recap(
            movies = listOf(watch(movie(1), sep(7)), watch(movie(2), sep(13))),
            episodes = listOf(episode(show(5), 1, 1, sep(7)))
        )
        assertEquals(listOf(2, 0, 0, 0, 0, 0, 1), result.weekdayCounts)
    }

    @Test
    fun `the average and the top rated movie come from the ratings of that month`() {
        val result = recap(
            movies = listOf(
                watch(movie(1), sep(3), rating = 9.0), watch(movie(2), sep(4), rating = 7.0),
                watch(movie(3), sep(5), rating = 9.0), watch(movie(4), sep(6), rating = null)
            )
        )
        assertEquals(8.333, result.averageMovieRating!!, 0.001)
        // Two movies share the top rating: the one watched later wins.
        assertEquals(3, result.topRatedMovie?.movie?.id)
    }

    @Test
    fun `nothing rated means no average and no top movie`() {
        val result = recap(movies = listOf(watch(movie(1), sep(3))))
        assertNull(result.averageMovieRating)
        assertNull(result.topRatedMovie)
    }

    @Test
    fun `a show carries the rating the user gave it`() {
        val result = recap(episodes = listOf(episode(show(5), 1, 1, sep(3))), ratings = mapOf(5 to 8.5))
        assertEquals(8.5, result.shows.single().rating!!, 0.0)
    }

    @Test
    fun `genres are counted once per title and kept apart for movies and shows`() {
        val result = recap(
            movies = listOf(
                watch(movie(1, genres = listOf(18, 35)), sep(3)), watch(movie(1, genres = listOf(18, 35)), sep(9)),
                watch(movie(2, genres = listOf(18)), sep(4))
            ),
            episodes = listOf(episode(show(5, genres = listOf(18, 80)), 1, 1, sep(5)), episode(show(5, genres = listOf(18, 80)), 1, 2, sep(6)))
        )
        assertEquals(mapOf(18 to 2, 35 to 1), result.movieGenreCounts)
        assertEquals(mapOf(18 to 1, 80 to 1), result.showGenreCounts)
    }

    @Test
    fun `recap months are the ones with something watched, newest first, up to the current month`() {
        val months = availableRecapMonths(
            movies = listOf(watch(movie(1), at(2026, 7, 2)), watch(movie(2), at(2026, 9, 1)), watch(movie(3), at(2026, 11, 1))),
            episodes = listOf(episode(show(5), 1, 1, at(2026, 8, 5)), episode(show(5), 1, 2, at(2026, 9, 30))),
            currentMonth = september,
            zone = zone
        )
        assertEquals(listOf(YearMonth.of(2026, 9), YearMonth.of(2026, 8), YearMonth.of(2026, 7)), months)
    }

    // --- notification timing ---

    private val withData = listOf(YearMonth.of(2026, 9), YearMonth.of(2026, 8))

    @Test
    fun `on the first of the month last month's recap is announced`() {
        assertEquals(YearMonth.of(2026, 9), recapToNotify(LocalDate.of(2026, 10, 1), withData, lastNotified = YearMonth.of(2026, 8)))
    }

    @Test
    fun `it is announced only once`() {
        assertNull(recapToNotify(LocalDate.of(2026, 10, 1), withData, lastNotified = YearMonth.of(2026, 9)))
        assertNull(recapToNotify(LocalDate.of(2026, 10, 2), withData, lastNotified = YearMonth.of(2026, 9)))
    }

    @Test
    fun `a phone that was off on the first catches up within the first week`() {
        assertEquals(YearMonth.of(2026, 9), recapToNotify(LocalDate.of(2026, 10, 5), withData, lastNotified = null))
        assertNull(recapToNotify(LocalDate.of(2026, 10, 8), withData, lastNotified = null))
    }

    @Test
    fun `an empty last month sends nothing`() {
        assertNull(recapToNotify(LocalDate.of(2026, 11, 1), withData, lastNotified = null))
    }

    @Test
    fun `the first of january announces december of the year before`() {
        assertEquals(YearMonth.of(2026, 12), recapToNotify(LocalDate.of(2027, 1, 1), listOf(YearMonth.of(2026, 12)), lastNotified = null))
    }

    // --- new-recap dot ---

    @Test
    fun `a finished month the user has not opened is new`() {
        assertTrue(hasNewRecap(withData, currentMonth = YearMonth.of(2026, 10), lastSeen = null))
        assertTrue(hasNewRecap(withData, currentMonth = YearMonth.of(2026, 10), lastSeen = YearMonth.of(2026, 8)))
    }

    @Test
    fun `once the newest finished month was opened nothing is new`() {
        assertFalse(hasNewRecap(withData, currentMonth = YearMonth.of(2026, 10), lastSeen = YearMonth.of(2026, 9)))
    }

    @Test
    fun `the month that is still going is never new`() {
        assertFalse(hasNewRecap(listOf(YearMonth.of(2026, 9)), currentMonth = YearMonth.of(2026, 9), lastSeen = null))
    }
}
