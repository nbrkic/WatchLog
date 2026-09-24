package com.nemanja.watchlog.domain.recommendation

import com.nemanja.watchlog.domain.model.FavoriteItem
import com.nemanja.watchlog.domain.model.WatchedEntry
import com.nemanja.watchlog.domain.model.WatchlistItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TasteProfileBuilderTest {

    private fun build(
        watched: List<WatchedEntry> = emptyList(),
        favorites: List<FavoriteItem> = emptyList(),
        watchlist: List<WatchlistItem> = emptyList()
    ) = TasteProfileBuilder.build(watched, favorites, watchlist)

    @Test
    fun `high rating leans toward a genre and low rating leans away from it`() {
        val profile = build(
            watched = listOf(
                watched(movie(1, genres = listOf(10)), rating = 10),
                watched(movie(2, genres = listOf(20)), rating = 2)
            )
        )
        assertTrue(profile.genreScores.getValue(10) > 0)
        assertTrue(profile.genreScores.getValue(20) < 0)
        assertEquals(listOf(10), profile.topGenreIds(5))
    }

    @Test
    fun `rating of 5_5 would be neutral and 10 maps to full positive affinity`() {
        val profile = build(watched = listOf(watched(movie(1, genres = listOf(10)), rating = 10)))
        assertEquals(1.0, profile.genreScores.getValue(10), 1e-9)
    }

    @Test
    fun `unrated watch is a mild positive`() {
        val profile = build(watched = listOf(watched(movie(1, genres = listOf(10)), rating = null)))
        assertEquals(0.25, profile.genreScores.getValue(10), 1e-9)
    }

    @Test
    fun `multi-genre movie spreads its affinity across its genres`() {
        val profile = build(watched = listOf(watched(movie(1, genres = listOf(10, 20)), rating = 10)))
        assertEquals(0.5, profile.genreScores.getValue(10), 1e-9)
        assertEquals(0.5, profile.genreScores.getValue(20), 1e-9)
    }

    @Test
    fun `rewatch bonus is capped`() {
        val m = movie(1, genres = listOf(10))
        val profile = build(watched = (1..9).map { watched(m, rating = 10, at = it * 1000L) })
        // 1.0 base + capped 0.45 rewatch bonus
        assertEquals(1.45, profile.genreScores.getValue(10), 1e-9)
    }

    @Test
    fun `latest rating wins when a movie is rewatched and re-rated`() {
        val m = movie(1, genres = listOf(10))
        val profile = build(
            watched = listOf(
                watched(m, rating = 2, at = 1_000L),
                watched(m, rating = 10, at = 9_000L)
            )
        )
        // latest = 10 -> +1.0, plus one rewatch (+0.15)
        assertEquals(1.15, profile.genreScores.getValue(10), 1e-9)
    }

    @Test
    fun `favorite adds a bonus and a favorite-only movie still counts as a signal`() {
        val watchedAndFav = movie(1, genres = listOf(10))
        val favOnly = movie(2, genres = listOf(20))
        val profile = build(
            watched = listOf(watched(watchedAndFav, rating = 8)),
            favorites = listOf(favorite(watchedAndFav), favorite(favOnly))
        )
        assertTrue(profile.genreScores.getValue(20) > 0)
        assertEquals(2, profile.signalCount)
        assertEquals(listOf(setOf(10), setOf(20)), profile.favoriteGenreSets)
    }

    @Test
    fun `watchlist-only movie is a small positive but a watched movie ignores its watchlist row`() {
        val a = movie(1, genres = listOf(10))
        val b = movie(2, genres = listOf(20))
        val profile = build(
            watched = listOf(watched(a, rating = 10)),
            watchlist = listOf(watchlisted(a), watchlisted(b))
        )
        assertEquals(1.0, profile.genreScores.getValue(10), 1e-9)
        assertEquals(0.3, profile.genreScores.getValue(20), 1e-9)
    }

    @Test
    fun `everything the user already has is excluded from recommendations`() {
        val profile = build(
            watched = listOf(watched(movie(1), rating = 7)),
            favorites = listOf(favorite(movie(2))),
            watchlist = listOf(watchlisted(movie(3)))
        )
        assertEquals(setOf(1, 2, 3), profile.excludedMovieIds)
    }

    @Test
    fun `seeds are only clearly-liked movies, best first, at most three`() {
        val movies = (1..5).map { movie(it, genres = listOf(10)) }
        val profile = build(
            watched = listOf(
                watched(movies[0], rating = 10),
                watched(movies[1], rating = 9),
                watched(movies[2], rating = 8),
                watched(movies[3], rating = 7),
                watched(movies[4], rating = 3)
            )
        )
        assertEquals(listOf(1, 2, 3), profile.seeds.map { it.movieId })
        assertEquals(10.0, profile.seeds.first().rating)
    }

    @Test
    fun `seed affinity is clamped to one even with favorite and rewatch bonuses`() {
        val m = movie(1)
        val profile = build(
            watched = listOf(watched(m, rating = 10, at = 1_000L), watched(m, rating = 10, at = 2_000L)),
            favorites = listOf(favorite(m))
        )
        assertEquals(1.0, profile.seeds.single().affinity, 1e-9)
    }

    @Test
    fun `language and decade preferences follow affinity`() {
        val profile = build(
            watched = listOf(
                watched(movie(1, language = "sr", releaseDate = "1998-01-01"), rating = 10),
                watched(movie(2, language = "en", releaseDate = "2015-01-01"), rating = 2)
            )
        )
        assertEquals("sr", profile.topLanguage())
        assertTrue(profile.decadeScores.getValue(1990) > 0)
        assertTrue(profile.decadeScores.getValue(2010) < 0)
    }

    @Test
    fun `liked average tmdb rating only counts movies the user liked`() {
        val profile = build(
            watched = listOf(
                watched(movie(1, tmdbRating = 8.0), rating = 10),
                watched(movie(2, tmdbRating = 6.0), rating = 9),
                watched(movie(3, tmdbRating = 3.0), rating = 1)
            )
        )
        assertEquals(7.0, profile.likedAverageTmdbRating!!, 1e-9)
    }

    @Test
    fun `fewer than three signals is not meaningful`() {
        val two = build(watched = listOf(watched(movie(1), rating = 9), watched(movie(2), rating = 9)))
        val three = build(watched = (1..3).map { watched(movie(it), rating = 9) })
        assertFalse(two.isMeaningful)
        assertTrue(three.isMeaningful)
    }

    @Test
    fun `empty history yields an empty profile`() {
        val profile = build()
        assertFalse(profile.isMeaningful)
        assertNull(profile.likedAverageTmdbRating)
        assertNull(profile.topLanguage())
        assertTrue(profile.seeds.isEmpty())
    }
}
