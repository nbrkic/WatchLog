package com.nemanja.watchlog.data.backup

import com.nemanja.watchlog.data.local.entity.CollectionEntity
import com.nemanja.watchlog.data.local.entity.CollectionMovieEntity
import com.nemanja.watchlog.data.local.entity.FavoriteEntity
import com.nemanja.watchlog.data.local.entity.MovieEntity
import com.nemanja.watchlog.data.local.entity.RatingEntity
import com.nemanja.watchlog.data.local.entity.ReviewEntity
import com.nemanja.watchlog.data.local.entity.WatchEntryEntity
import com.nemanja.watchlog.data.local.entity.WatchSessionEntity
import com.nemanja.watchlog.data.local.entity.WatchlistEntryEntity
import org.junit.Assert.assertEquals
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
        ratings = listOf(RatingEntity(id = 1, watchEntryId = 10, value = 9, updatedAt = 5_500)),
        reviews = listOf(ReviewEntity(id = 1, watchEntryId = 10, text = "Sjajno", updatedAt = 5_600)),
        sessions = listOf(WatchSessionEntity(id = 1, watchEntryId = 11, startAt = 8_000, endAt = 8_900)),
        watchlist = listOf(WatchlistEntryEntity(id = 1, movieId = 3, addedAt = 1_000)),
        favorites = listOf(FavoriteEntity(id = 1, movieId = 1, addedAt = 2_000)),
        collections = listOf(CollectionEntity(id = 4, name = "Sci-Fi", description = "najbolji", createdAt = 3_000)),
        collectionMovies = listOf(CollectionMovieEntity(id = 1, collectionId = 4, movieId = 1, addedAt = 3_100))
    )

    /** Ids of rows that get regenerated on restore are irrelevant, so compare with them zeroed out. */
    private fun normalized(s: BackupSnapshot) = s.copy(
        ratings = s.ratings.map { it.copy(id = 0) },
        reviews = s.reviews.map { it.copy(id = 0) },
        sessions = s.sessions.map { it.copy(id = 0) },
        watchlist = s.watchlist.map { it.copy(id = 0) },
        favorites = s.favorites.map { it.copy(id = 0) },
        collectionMovies = s.collectionMovies.map { it.copy(id = 0) }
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
        listOf(0, 11, -3).forEach { badValue ->
            val broken = base.copy(ratings = listOf(RatingEntity(watchEntryId = 10, value = badValue, updatedAt = 1)))
            val error = assertThrows(BackupFormatException::class.java) { BackupCodec.decode(BackupCodec.encode(broken.toBackupFile(1L))) }
            assertEquals(BackupProblem.RATING_OUT_OF_RANGE, error.problem)
        }
    }
}
