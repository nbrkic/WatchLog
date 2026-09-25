package com.nemanja.watchlog.data.backup

import com.nemanja.watchlog.data.local.entity.CollectionEntity
import com.nemanja.watchlog.data.local.entity.CollectionMovieEntity
import com.nemanja.watchlog.data.local.entity.CollectionShowEntity
import com.nemanja.watchlog.data.local.entity.FavoriteEntity
import com.nemanja.watchlog.data.local.entity.MovieEntity
import com.nemanja.watchlog.data.local.entity.RankingEntity
import com.nemanja.watchlog.data.local.entity.RankingEntryEntity
import com.nemanja.watchlog.data.local.entity.RatingEntity
import com.nemanja.watchlog.data.local.entity.ReviewEntity
import com.nemanja.watchlog.data.local.entity.TvEpisodeWatchEntity
import com.nemanja.watchlog.data.local.entity.TvFavoriteEntity
import com.nemanja.watchlog.data.local.entity.TvShowEntity
import com.nemanja.watchlog.data.local.entity.TvShowNoteEntity
import com.nemanja.watchlog.data.local.entity.TvWatchlistEntity
import com.nemanja.watchlog.data.local.entity.WatchEntryEntity
import com.nemanja.watchlog.data.local.entity.WatchSessionEntity
import com.nemanja.watchlog.data.local.entity.WatchlistEntryEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.assertThrows
import org.junit.Test

class BackupCodecTest {

    private fun movie(id: Int, runtime: Int? = null, language: String? = null) = MovieEntity(
        tmdbId = id, title = "Movie $id", posterPath = "/p$id.jpg", backdropPath = null,
        releaseDate = "2010-01-01", voteAverage = 7.5, genreIds = listOf(28, 878), cachedAt = 111L,
        runtime = runtime, originalLanguage = language
    )

    private fun snapshot() = BackupSnapshot(
        movies = listOf(movie(1, runtime = 136, language = "en"), movie(2), movie(3)),
        watchEntries = listOf(
            WatchEntryEntity(id = 10, movieId = 1, watchedAt = 5_000, notes = "odlican", createdAt = 5_001),
            WatchEntryEntity(id = 11, movieId = 1, watchedAt = 9_000, notes = null, createdAt = 9_001),
            WatchEntryEntity(id = 12, movieId = 2, watchedAt = 7_000, notes = null, createdAt = 7_001)
        ),
        ratings = listOf(RatingEntity(id = 1, watchEntryId = 10, value = 9.0, updatedAt = 5_500)),
        reviews = listOf(ReviewEntity(id = 1, watchEntryId = 10, text = "Sjajno", updatedAt = 5_600)),
        sessions = listOf(WatchSessionEntity(id = 1, watchEntryId = 11, startAt = 8_000, endAt = 8_900)),
        watchlist = listOf(WatchlistEntryEntity(id = 1, movieId = 3, addedAt = 1_000)),
        favorites = listOf(FavoriteEntity(id = 1, movieId = 1, addedAt = 2_000)),
        collections = listOf(CollectionEntity(id = 4, name = "Sci-Fi", description = "najbolji", createdAt = 3_000)),
        collectionMovies = listOf(CollectionMovieEntity(id = 1, collectionId = 4, movieId = 1, addedAt = 3_100))
    )

    private fun show(id: Int, structure: Boolean = false) = TvShowEntity(
        tmdbId = id, name = "Show $id", posterPath = "/s$id.jpg", backdropPath = null, firstAirDate = "2008-01-20",
        voteAverage = 8.9, genreIds = listOf(18, 80), cachedAt = 222L, originalLanguage = "en",
        episodeRuntime = if (structure) 47 else null,
        seasonCounts = if (structure) "1:7,2:13" else null,
        lastAiredSeason = if (structure) 2 else null,
        lastAiredEpisode = if (structure) 13 else null
    )

    /** A snapshot that also holds shows: a watched one with structure, a saved one without. */
    private fun snapshotWithShows() = snapshot().copy(
        shows = listOf(show(100, structure = true), show(200)),
        showWatchlist = listOf(TvWatchlistEntity(id = 1, showId = 200, addedAt = 1_500)),
        showFavorites = listOf(TvFavoriteEntity(id = 1, showId = 100, addedAt = 2_500)),
        episodeWatches = listOf(
            TvEpisodeWatchEntity(showId = 100, seasonNumber = 1, episodeNumber = 1, watchedAt = 6_000),
            TvEpisodeWatchEntity(showId = 100, seasonNumber = 1, episodeNumber = 2, watchedAt = 6_100)
        ),
        showNotes = listOf(TvShowNoteEntity(showId = 100, rating = 9.0, review = "Odlicna", updatedAt = 6_200)),
        collectionShows = listOf(CollectionShowEntity(id = 1, collectionId = 4, showId = 100, addedAt = 3_200))
    )

    /** Ids of rows that get regenerated on restore are irrelevant, so compare with them zeroed out. */
    private fun normalized(s: BackupSnapshot) = s.copy(
        showWatchlist = s.showWatchlist.map { it.copy(id = 0) },
        showFavorites = s.showFavorites.map { it.copy(id = 0) },
        collectionShows = s.collectionShows.map { it.copy(id = 0) },
        ratings = s.ratings.map { it.copy(id = 0) },
        reviews = s.reviews.map { it.copy(id = 0) },
        sessions = s.sessions.map { it.copy(id = 0) },
        watchlist = s.watchlist.map { it.copy(id = 0) },
        favorites = s.favorites.map { it.copy(id = 0) },
        collectionMovies = s.collectionMovies.map { it.copy(id = 0) },
        rankingEntries = s.rankingEntries.map { it.copy(id = 0) }
    )

    @Test
    fun `a full snapshot survives export then import unchanged`() {
        val original = snapshot()
        val json = BackupCodec.encode(original.toBackupFile(exportedAt = 42L))
        val restored = BackupCodec.decode(json).toSnapshot()
        assertEquals(normalized(original), normalized(restored))
    }

    @Test
    fun `runtime and language stay null when unknown and keep their value when known`() {
        val restored = BackupCodec.decode(BackupCodec.encode(snapshot().toBackupFile(1L))).toSnapshot()
        assertEquals(136, restored.movies.first { it.tmdbId == 1 }.runtime)
        assertEquals("en", restored.movies.first { it.tmdbId == 1 }.originalLanguage)
        assertEquals(null, restored.movies.first { it.tmdbId == 2 }.runtime)
    }

    @Test
    fun `rewatches of the same movie stay separate entries with their own ratings`() {
        val restored = BackupCodec.decode(BackupCodec.encode(snapshot().toBackupFile(1L))).toSnapshot()
        assertEquals(listOf(10L, 11L, 12L), restored.watchEntries.map { it.id })
        assertEquals(listOf(10L), restored.ratings.map { it.watchEntryId })
        assertEquals(listOf(11L), restored.sessions.map { it.watchEntryId })
    }

    @Test
    fun `collection membership is restored under the original collection id`() {
        val restored = BackupCodec.decode(BackupCodec.encode(snapshot().toBackupFile(1L))).toSnapshot()
        assertEquals(4L, restored.collections.single().id)
        assertEquals(4L, restored.collectionMovies.single().collectionId)
        assertEquals(1, restored.collectionMovies.single().movieId)
    }

    @Test
    fun `an empty database exports and imports as empty`() {
        val empty = BackupSnapshot(emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList())
        val restored = BackupCodec.decode(BackupCodec.encode(empty.toBackupFile(1L))).toSnapshot()
        assertEquals(empty, restored)
    }

    @Test
    fun `shows with their episodes notes and collection membership survive export then import`() {
        val original = snapshotWithShows()
        val restored = BackupCodec.decode(BackupCodec.encode(original.toBackupFile(1L))).toSnapshot()
        assertEquals(normalized(original), normalized(restored))
        // The season structure is what progress is computed from, so it has to come back exactly.
        assertEquals("1:7,2:13", restored.shows.first { it.tmdbId == 100 }.seasonCounts)
        assertEquals(null, restored.shows.first { it.tmdbId == 200 }.seasonCounts)
    }

    @Test
    fun `a file made before shows existed does not claim to know about shows`() {
        val v1 = """{"app":"WatchLog","formatVersion":1,"exportedAt":1,"movies":[]}"""
        assertFalse(BackupCodec.decode(v1).includesShows)
        assertTrue(BackupCodec.decode(BackupCodec.encode(snapshot().toBackupFile(1L))).includesShows)
    }

    @Test
    fun `show rows pointing at a missing show are rejected`() {
        val base = snapshotWithShows()
        listOf(
            base.copy(showWatchlist = listOf(TvWatchlistEntity(showId = 999, addedAt = 1))),
            base.copy(showFavorites = listOf(TvFavoriteEntity(showId = 999, addedAt = 1))),
            base.copy(episodeWatches = listOf(TvEpisodeWatchEntity(showId = 999, seasonNumber = 1, episodeNumber = 1, watchedAt = 1))),
            base.copy(showNotes = listOf(TvShowNoteEntity(showId = 999, rating = 5.0, review = null, updatedAt = 1)))
        ).forEach { broken ->
            val error = assertThrows(BackupFormatException::class.java) { BackupCodec.decode(BackupCodec.encode(broken.toBackupFile(1L))) }
            assertEquals(BackupProblem.SAVED_SHOW_MISSING, error.problem)
        }
        val badCollection = base.copy(collectionShows = listOf(CollectionShowEntity(collectionId = 4, showId = 999, addedAt = 1)))
        val error = assertThrows(BackupFormatException::class.java) { BackupCodec.decode(BackupCodec.encode(badCollection.toBackupFile(1L))) }
        assertEquals(BackupProblem.COLLECTION_SHOW_MISSING, error.problem)
    }

    @Test
    fun `a show rating outside 1 to 10 is rejected`() {
        val base = snapshotWithShows()
        listOf(0.0, 11.0, 8.3, 0.25).forEach { badValue ->
            val broken = base.copy(showNotes = listOf(TvShowNoteEntity(showId = 100, rating = badValue, review = null, updatedAt = 1)))
            val error = assertThrows(BackupFormatException::class.java) { BackupCodec.decode(BackupCodec.encode(broken.toBackupFile(1L))) }
            assertEquals(BackupProblem.RATING_OUT_OF_RANGE, error.problem)
        }
    }

    @Test
    fun `a half point rating survives export then import`() {
        val original = snapshotWithShows().copy(
            ratings = listOf(RatingEntity(id = 1, watchEntryId = 10, value = 8.5, updatedAt = 5_500)),
            showNotes = listOf(TvShowNoteEntity(showId = 100, rating = 7.5, review = null, updatedAt = 6_200))
        )
        val restored = BackupCodec.decode(BackupCodec.encode(original.toBackupFile(1L))).toSnapshot()
        assertEquals(8.5, restored.ratings.single().value, 0.0)
        assertEquals(7.5, restored.showNotes.single().rating!!, 0.0)
    }

    @Test
    fun `a file from before half points still reads its whole number ratings`() {
        val json = """{"app":"WatchLog","formatVersion":2,"exportedAt":1,
            "movies":[{"tmdbId":1,"title":"A"}],
            "watchEntries":[{"id":1,"movieId":1,"watchedAt":1,"createdAt":1,"rating":{"value":8,"updatedAt":1}}]}"""
        assertEquals(8.0, BackupCodec.decode(json).toSnapshot().ratings.single().value, 0.0)
    }

    @Test
    fun `legacy watches of movies and episodes survive export then import`() {
        val original = snapshotWithShows().copy(
            watchEntries = snapshotWithShows().watchEntries + WatchEntryEntity(
                id = 20, movieId = 3, watchedAt = 0, notes = null, createdAt = 8_000, isLegacy = true
            ),
            episodeWatches = snapshotWithShows().episodeWatches + TvEpisodeWatchEntity(
                showId = 100, seasonNumber = 2, episodeNumber = 1, watchedAt = 0, isLegacy = true
            )
        )
        val restored = BackupCodec.decode(BackupCodec.encode(original.toBackupFile(1L))).toSnapshot()
        assertEquals(listOf(20L), restored.watchEntries.filter { it.isLegacy }.map { it.id })
        assertEquals(1, restored.episodeWatches.count { it.isLegacy })
        assertEquals(false, restored.watchEntries.first { it.id == 10L }.isLegacy)
        assertEquals(normalized(original), normalized(restored))
    }

    @Test
    fun `a file from before legacy watches reads every watch as dated`() {
        val json = """{"app":"WatchLog","formatVersion":3,"exportedAt":1,
            "movies":[{"tmdbId":1,"title":"A"}],
            "watchEntries":[{"id":1,"movieId":1,"watchedAt":5000,"createdAt":1}],
            "shows":[{"tmdbId":100,"name":"S"}],
            "episodeWatches":[{"showId":100,"seasonNumber":1,"episodeNumber":1,"watchedAt":6000}]}"""
        val snapshot = BackupCodec.decode(json).toSnapshot()
        assertEquals(false, snapshot.watchEntries.single().isLegacy)
        assertEquals(false, snapshot.episodeWatches.single().isLegacy)
    }

    private fun rankingEntry(type: String, id: Int, position: Int) = RankingEntryEntity(
        rankingId = 7, mediaType = type, mediaId = id, title = "Title $id", posterPath = "/r$id.jpg",
        year = "2010", position = position, addedAt = 4_100L + position
    )

    /** A "top 3" of two movies and a show whose TMDB id equals a movie's, in the order the user ranked them. */
    private fun snapshotWithRanking() = snapshot().copy(
        rankings = listOf(RankingEntity(id = 7, name = "Top 3", description = "omiljeni", size = 3, kind = "MIXED", createdAt = 4_000)),
        rankingEntries = listOf(rankingEntry("MOVIE", 5, 0), rankingEntry("SHOW", 5, 1), rankingEntry("MOVIE", 9, 2))
    )

    private fun rankingProblem(broken: BackupSnapshot): BackupProblem =
        assertThrows(BackupFormatException::class.java) { BackupCodec.decode(BackupCodec.encode(broken.toBackupFile(1L))) }.problem

    @Test
    fun `rankings with their entries survive export then import in the order the user ranked them`() {
        val original = snapshotWithRanking()
        val restored = BackupCodec.decode(BackupCodec.encode(original.toBackupFile(1L))).toSnapshot()
        assertEquals(normalized(original), normalized(restored))
        assertEquals(listOf("MOVIE" to 5, "SHOW" to 5, "MOVIE" to 9), restored.rankingEntries.map { it.mediaType to it.mediaId })
        assertEquals(7L, restored.rankings.single().id)
        assertEquals(7L, restored.rankingEntries.first().rankingId)
    }

    @Test
    fun `a file made before rankings existed does not claim to know about rankings`() {
        val v4 = """{"app":"WatchLog","formatVersion":4,"exportedAt":1,"movies":[]}"""
        val file = BackupCodec.decode(v4)
        assertFalse(file.includesRankings)
        assertTrue(file.toSnapshot().rankings.isEmpty())
        assertTrue(BackupCodec.decode(BackupCodec.encode(snapshot().toBackupFile(1L))).includesRankings)
    }

    @Test
    fun `an empty ranking is a valid ranking`() {
        val original = snapshot().copy(rankings = listOf(RankingEntity(id = 1, name = "Top 10", description = null, size = 10, kind = "MOVIES", createdAt = 1)))
        val restored = BackupCodec.decode(BackupCodec.encode(original.toBackupFile(1L))).toSnapshot()
        assertEquals(original.rankings, restored.rankings)
        assertTrue(restored.rankingEntries.isEmpty())
    }

    @Test
    fun `a ranking that could not have been made by the app is rejected`() {
        val base = snapshotWithRanking()
        val ranking = base.rankings.single()
        listOf(
            base.copy(rankings = listOf(ranking, ranking.copy(name = "Twin"))),
            base.copy(rankings = listOf(ranking.copy(size = 0))),
            base.copy(rankings = listOf(ranking.copy(size = 251))),
            base.copy(rankings = listOf(ranking.copy(size = 2))),
            base.copy(rankings = listOf(ranking.copy(kind = "EVERYTHING"))),
            base.copy(rankingEntries = base.rankingEntries.map { it.copy(mediaType = "BOOK") }),
            base.copy(rankingEntries = base.rankingEntries.map { it.copy(position = -1) }),
            base.copy(rankingEntries = base.rankingEntries + rankingEntry("MOVIE", 5, 3))
        ).forEachIndexed { index, broken ->
            assertEquals("case $index", BackupProblem.RANKING_INVALID, rankingProblem(broken))
        }
    }

    @Test
    fun `summary counts rankings`() {
        val summary = BackupCodec.decode(BackupCodec.encode(snapshotWithRanking().toBackupFile(1L))).summary()
        assertEquals(1, summary.rankings)
        assertEquals(0, BackupCodec.decode(BackupCodec.encode(snapshot().toBackupFile(1L))).summary().rankings)
    }

    @Test
    fun `unknown fields from a future version are ignored`() {
        val json = """{"app":"WatchLog","formatVersion":1,"exportedAt":1,"somethingNew":{"a":1},"movies":[],"watchEntries":[]}"""
        assertEquals(0, BackupCodec.decode(json).watchEntries.size)
    }

    @Test
    fun `summary counts what the file contains`() {
        val summary = BackupCodec.decode(BackupCodec.encode(snapshot().toBackupFile(1L))).summary()
        assertEquals(3, summary.movies)
        assertEquals(3, summary.watchEntries)
        assertEquals(1, summary.watchlist)
        assertEquals(1, summary.favorites)
        assertEquals(1, summary.collections)
        assertEquals(0, summary.shows)
    }

    @Test
    fun `summary counts shows and watched episodes`() {
        val summary = BackupCodec.decode(BackupCodec.encode(snapshotWithShows().toBackupFile(1L))).summary()
        assertEquals(2, summary.shows)
        assertEquals(2, summary.episodes)
    }

    @Test
    fun `garbage is rejected with a friendly error`() {
        assertThrows(BackupFormatException::class.java) { BackupCodec.decode("not json at all") }
        assertThrows(BackupFormatException::class.java) { BackupCodec.decode("") }
        assertThrows(BackupFormatException::class.java) { BackupCodec.decode("""{"movies": "nope"}""") }
    }

    @Test
    fun `a file from another app is rejected`() {
        val json = """{"app":"SomethingElse","formatVersion":1,"exportedAt":1}"""
        val error = assertThrows(BackupFormatException::class.java) { BackupCodec.decode(json) }
        assertEquals(BackupProblem.NOT_WATCHLOG, error.problem)
    }

    @Test
    fun `a newer format version is rejected instead of half-understood`() {
        val json = """{"app":"WatchLog","formatVersion":${BACKUP_FORMAT_VERSION + 1},"exportedAt":1}"""
        val error = assertThrows(BackupFormatException::class.java) { BackupCodec.decode(json) }
        assertEquals(BackupProblem.TOO_NEW, error.problem)
    }

    @Test
    fun `a watch entry pointing at a missing movie is rejected`() {
        val bad = snapshot().copy(movies = listOf(movie(2), movie(3)))
        val json = BackupCodec.encode(bad.toBackupFile(1L))
        val error = assertThrows(BackupFormatException::class.java) { BackupCodec.decode(json) }
        assertEquals(BackupProblem.ENTRY_MISSING_MOVIE, error.problem)
    }

    @Test
    fun `watchlist favorites and collection rows pointing at a missing movie are rejected`() {
        val base = snapshot()
        listOf(
            base.copy(watchlist = listOf(WatchlistEntryEntity(movieId = 99, addedAt = 1))),
            base.copy(favorites = listOf(FavoriteEntity(movieId = 99, addedAt = 1))),
            base.copy(collectionMovies = listOf(CollectionMovieEntity(collectionId = 4, movieId = 99, addedAt = 1)))
        ).forEach { broken ->
            assertThrows(BackupFormatException::class.java) { BackupCodec.decode(BackupCodec.encode(broken.toBackupFile(1L))) }
        }
    }

    @Test
    fun `duplicate watch entry ids are rejected because they would silently overwrite each other`() {
        val base = snapshot()
        val duplicated = base.copy(watchEntries = base.watchEntries + base.watchEntries.first())
        val error = assertThrows(BackupFormatException::class.java) { BackupCodec.decode(BackupCodec.encode(duplicated.toBackupFile(1L))) }
        assertEquals(BackupProblem.DUPLICATE_ENTRIES, error.problem)
    }

    @Test
    fun `a rating outside 1 to 10 is rejected`() {
        val base = snapshot()
        listOf(0.0, 11.0, -3.0, 8.3).forEach { badValue ->
            val broken = base.copy(ratings = listOf(RatingEntity(watchEntryId = 10, value = badValue, updatedAt = 1)))
            val error = assertThrows(BackupFormatException::class.java) { BackupCodec.decode(BackupCodec.encode(broken.toBackupFile(1L))) }
            assertEquals(BackupProblem.RATING_OUT_OF_RANGE, error.problem)
        }
    }
}
