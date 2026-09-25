package com.nemanja.watchlog.domain.model

import com.nemanja.watchlog.domain.repository.TvProgressRepository
import com.nemanja.watchlog.domain.repository.WatchedRepository
import com.nemanja.watchlog.domain.usecase.ObserveStreakUseCase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZoneOffset

/** A legacy watch is in the watched list but has no date: it must never count toward anything that needs one. */
class LegacyWatchTest {

    private val zone = ZoneOffset.UTC
    private val september = YearMonth.of(2026, 9)

    private fun at(year: Int, month: Int, day: Int, hour: Int = 20) =
        LocalDate.of(year, month, day).atTime(hour, 0).toInstant(zone).toEpochMilli()

    private fun movie(id: Int, runtime: Int? = 100) = Movie(
        id = id, title = "Movie $id", originalTitle = "Movie $id", overview = "", posterPath = null, backdropPath = null,
        releaseDate = null, voteAverage = 0.0, voteCount = 0, genreIds = emptyList(), popularity = 0.0, runtime = runtime
    )

    private var nextId = 1L

    private fun dated(movieId: Int, watchedAt: Long, rating: Double? = null, recordedAt: Long = 0L) =
        WatchedEntry(nextId++, movie(movieId), watchedAt, null, rating, null, recordedAt = recordedAt)

    private fun legacy(movieId: Int, rating: Double? = null, recordedAt: Long = 0L) =
        WatchedEntry(nextId++, movie(movieId), null, null, rating, null, recordedAt = recordedAt)

    // --- the entry itself ---

    @Test
    fun `an entry without a date is a legacy watch`() {
        assertTrue(legacy(1).isLegacy)
        assertFalse(dated(1, at(2026, 9, 1)).isLegacy)
    }

    @Test
    fun `a legacy watch still adds its runtime to the total watch time`() {
        assertEquals(100, legacy(1).watchMinutes)
    }

    // --- the form ---

    @Test
    fun `a legacy draft stores no session even when times were entered`() {
        val draft = WatchEntryDraft(
            watchedOn = LocalDate.of(2026, 9, 20),
            sessionStart = LocalTime.of(20, 0),
            sessionEnd = LocalTime.of(22, 0),
            isLegacy = true
        )
        assertNull(draft.session(zone))
    }

    @Test
    fun `editing a legacy watch starts the form as legacy on today`() {
        val draft = WatchEntryDraft.from(legacy(1, rating = 8.0), zone)
        assertTrue(draft.isLegacy)
        assertEquals(LocalDate.now(zone), draft.watchedOn)
        assertEquals(8.0, draft.rating!!, 0.0)
    }

    @Test
    fun `editing a dated watch starts the form as a normal one`() {
        val draft = WatchEntryDraft.from(dated(1, at(2026, 9, 20)), zone)
        assertFalse(draft.isLegacy)
        assertEquals(LocalDate.of(2026, 9, 20), draft.watchedOn)
    }

    // --- order in the lists ---

    @Test
    fun `newest first puts legacy watches after everything dated, the latest added first`() {
        val entries = listOf(
            legacy(1, recordedAt = 100), dated(2, at(2026, 9, 1)), legacy(3, recordedAt = 300), dated(4, at(2026, 9, 10))
        )
        assertEquals(listOf(4, 2, 3, 1), entries.sortedWith(NewestFirst).map { it.movie.id })
    }

    @Test
    fun `oldest first puts legacy watches before everything dated, the earliest added first`() {
        val entries = listOf(
            legacy(1, recordedAt = 100), dated(2, at(2026, 9, 1)), legacy(3, recordedAt = 300), dated(4, at(2026, 9, 10))
        )
        assertEquals(listOf(1, 3, 2, 4), entries.sortedWith(OldestFirst).map { it.movie.id })
    }

    // --- what a legacy watch must stay out of ---

    @Test
    fun `no day has a legacy watch`() {
        val day = LocalDate.of(2026, 9, 24)
        val result = watchesOn(day, listOf(legacy(1), dated(2, at(2026, 9, 24))), emptyList(), zone)
        assertEquals(listOf(2), result.items.map { (it as DayItem.MovieWatch).entry.movie.id })
    }

    @Test
    fun `no month's recap has a legacy watch`() {
        val recap = buildRecap(september, listOf(legacy(1, rating = 10.0), dated(2, at(2026, 9, 3), rating = 6.0)), emptyList(), zone = zone)
        assertEquals(1, recap.movieWatches)
        assertEquals(listOf(2), recap.movies.map { it.movie.id })
        assertEquals(6.0, recap.averageMovieRating!!, 0.0)
        assertEquals(100, recap.movieMinutes)
    }

    @Test
    fun `a legacy watch does not make a month appear in the recap list`() {
        val months = availableRecapMonths(listOf(legacy(1)), emptyList(), september, zone)
        assertTrue(months.isEmpty())
    }

    @Test
    fun `statistics per year and per month leave legacy watches out`() {
        val history = listOf(legacy(1, rating = 10.0), dated(2, at(2026, 9, 3), rating = 6.0), dated(3, at(2025, 1, 3)))
        assertEquals(listOf(2025 to 1, 2026 to 1), watchesPerYear(history, zone))
        assertEquals(listOf(september to 6.0), monthlyAverageRatings(history, listOf(september), zone))
    }

    @Test
    fun `among equally rated watches a legacy one counts as the oldest`() {
        val history = listOf(legacy(1, rating = 8.0), dated(2, at(2026, 9, 3), rating = 8.0))
        assertEquals(2, highestRated(history)?.movie?.id)
        assertEquals(2, lowestRated(history)?.movie?.id)
    }

    // --- the streak ---

    private fun repositories(history: List<WatchedEntry>): Pair<WatchedRepository, TvProgressRepository> {
        val watched = object : WatchedRepository {
            override fun observeHistory(): Flow<List<WatchedEntry>> = flowOf(history)
            override fun observeEntriesForMovie(movieId: Int): Flow<List<WatchedEntry>> = flowOf(emptyList())
            override suspend fun addWatchEntry(movie: Movie, draft: WatchEntryDraft) = Unit
            override suspend fun updateWatchEntry(watchEntryId: Long, draft: WatchEntryDraft) = Unit
            override suspend fun deleteWatchEntry(watchEntryId: Long) = Unit
        }
        val tv = object : TvProgressRepository {
            override fun observeWatchedEpisodes(showId: Int): Flow<EpisodeWatches> = flowOf(EpisodeWatches())
            override fun observeLibrary(): Flow<List<TvLibraryItem>> = flowOf(emptyList())
            override fun observeEpisodeWatches(): Flow<List<EpisodeWatch>> = flowOf(emptyList())
            override fun observeWatchTimes(): Flow<List<Long>> = flowOf(emptyList())
            override fun observeNote(showId: Int): Flow<TvShowNote?> = flowOf(null)
            override suspend fun refreshCache(details: TvShowDetails) = Unit
            override suspend fun setEpisodesWatched(details: TvShowDetails, episodes: kotlin.collections.Collection<EpisodeRef>, watched: Boolean, legacy: Boolean) = Unit
            override suspend fun setEpisodeWatchedAt(details: TvShowDetails, episode: EpisodeRef, watchedAt: Long) = Unit
            override suspend fun saveNote(details: TvShowDetails, rating: Double?, review: String?) = Unit
        }
        return watched to tv
    }

    private fun streakOf(history: List<WatchedEntry>): StreakState = runBlocking {
        val (watched, tv) = repositories(history)
        ObserveStreakUseCase(watched, tv).invoke(ZoneId.systemDefault()).first()
    }

    @Test
    fun `a legacy watch is not a day of the streak`() {
        assertEquals(0, streakOf(listOf(legacy(1), legacy(2))).current)
    }

    @Test
    fun `a legacy watch does not extend or replace a real one`() {
        val zone = ZoneId.systemDefault()
        val todayNoon = LocalDate.now(zone).atTime(12, 0).atZone(zone).toInstant().toEpochMilli()
        val streak = streakOf(listOf(legacy(1), dated(2, todayNoon)))
        assertEquals(1, streak.current)
        assertEquals(1, streak.watchedDays.size)
    }
}
