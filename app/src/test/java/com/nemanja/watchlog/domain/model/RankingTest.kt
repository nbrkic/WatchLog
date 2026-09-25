package com.nemanja.watchlog.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RankingTest {

    private fun item(id: Int, type: RankedType = RankedType.MOVIE) = RankableItem(type, id, "Title $id", null, "2010")

    private fun entries(vararg items: RankableItem) = items.mapIndexed { i, it -> RankingEntry(id = i + 1L, item = it, position = i) }

    // --- adding ---

    @Test
    fun `a title can be added while there is room`() {
        assertNull(addBlocker(RankingKind.MIXED, 3, entries(item(1)), item(2)))
    }

    @Test
    fun `a full ranking takes nothing more`() {
        assertEquals(AddBlock.FULL, addBlocker(RankingKind.MIXED, 2, entries(item(1), item(2)), item(3)))
    }

    @Test
    fun `the same title twice is refused, but a movie and a show with the same id are two titles`() {
        assertEquals(AddBlock.DUPLICATE, addBlocker(RankingKind.MIXED, 5, entries(item(1)), item(1)))
        assertNull(addBlocker(RankingKind.MIXED, 5, entries(item(1)), item(1, RankedType.SHOW)))
    }

    @Test
    fun `a movies only ranking refuses shows and the reverse`() {
        assertEquals(AddBlock.WRONG_KIND, addBlocker(RankingKind.MOVIES, 5, emptyList(), item(1, RankedType.SHOW)))
        assertEquals(AddBlock.WRONG_KIND, addBlocker(RankingKind.SHOWS, 5, emptyList(), item(1)))
        assertNull(addBlocker(RankingKind.MOVIES, 5, emptyList(), item(1)))
    }

    @Test
    fun `the kind is checked before fullness so the reason is the useful one`() {
        assertEquals(AddBlock.WRONG_KIND, addBlocker(RankingKind.MOVIES, 1, entries(item(1)), item(2, RankedType.SHOW)))
    }

    // --- kinds ---

    @Test
    fun `an empty ranking can become any kind`() {
        assertEquals(RankingKind.entries, allowedKinds(emptyList()))
    }

    @Test
    fun `a ranking of movies can be mixed or movies only`() {
        assertEquals(listOf(RankingKind.MIXED, RankingKind.MOVIES), allowedKinds(entries(item(1), item(2))))
    }

    @Test
    fun `a ranking of both can only stay mixed`() {
        assertEquals(listOf(RankingKind.MIXED), allowedKinds(entries(item(1), item(2, RankedType.SHOW))))
    }

    // --- size ---

    @Test
    fun `size stays within the limits`() {
        assertEquals(MIN_RANKING_SIZE, coerceRankingSize(0, 0))
        assertEquals(MAX_RANKING_SIZE, coerceRankingSize(10_000, 0))
        assertEquals(10, coerceRankingSize(10, 3))
    }

    @Test
    fun `size never drops below what is already in the ranking`() {
        assertEquals(7, coerceRankingSize(3, 7))
    }

    // --- moving ---

    @Test
    fun `an element moves down, up and to the ends`() {
        val list = listOf("a", "b", "c", "d")
        assertEquals(listOf("b", "c", "a", "d"), list.moved(0, 2))
        assertEquals(listOf("a", "d", "b", "c"), list.moved(3, 1))
        assertEquals(listOf("d", "a", "b", "c"), list.moved(3, 0))
        assertEquals(listOf("b", "c", "d", "a"), list.moved(0, 3))
    }

    @Test
    fun `a move that goes nowhere or outside changes nothing`() {
        val list = listOf("a", "b", "c")
        assertEquals(list, list.moved(1, 1))
        assertEquals(list, list.moved(-1, 1))
        assertEquals(list, list.moved(0, 3))
    }

    @Test
    fun `the stored order follows the list the user arranged`() {
        assertEquals(listOf(3L, 1L, 2L), reconcileOrder(existing = listOf(1, 2, 3), ordered = listOf(3, 1, 2)))
    }

    @Test
    fun `an entry the arranged list forgot is kept, after the arranged ones`() {
        assertEquals(listOf(2L, 1L, 3L), reconcileOrder(existing = listOf(1, 2, 3), ordered = listOf(2, 1)))
    }

    @Test
    fun `an id that is not in the ranking is ignored`() {
        assertEquals(listOf(2L, 1L), reconcileOrder(existing = listOf(1, 2), ordered = listOf(2, 99, 1)))
    }

    // --- items ---

    @Test
    fun `a movie and a show become rankable with their year`() {
        val movie = Movie(
            id = 1, title = "M", originalTitle = "M", overview = "", posterPath = "/m.jpg", backdropPath = null,
            releaseDate = "1999-03-31", voteAverage = 0.0, voteCount = 0, genreIds = emptyList(), popularity = 0.0
        )
        val show = TvShow(
            id = 2, name = "S", originalName = "S", overview = "", posterPath = null, backdropPath = null,
            firstAirDate = "2008-01-20", voteAverage = 0.0, voteCount = 0, genreIds = emptyList(), popularity = 0.0
        )
        assertEquals(RankableItem(RankedType.MOVIE, 1, "M", "/m.jpg", "1999"), movie.toRankable())
        assertEquals(RankableItem(RankedType.SHOW, 2, "S", null, "2008"), show.toRankable())
    }

    @Test
    fun `an unknown or broken date gives no year`() {
        val movie = Movie(
            id = 1, title = "M", originalTitle = "M", overview = "", posterPath = null, backdropPath = null,
            releaseDate = null, voteAverage = 0.0, voteCount = 0, genreIds = emptyList(), popularity = 0.0
        )
        assertNull(movie.toRankable().year)
        assertNull(movie.copy(releaseDate = "").toRankable().year)
        assertNull(movie.copy(releaseDate = "abcd-01-01").toRankable().year)
    }

    @Test
    fun `fullness follows the size`() {
        val ranking = Ranking(1, "Top", null, 2, RankingKind.MIXED, 0, entryCount = 2, coverPath = null)
        assertTrue(ranking.isFull)
        assertFalse(ranking.copy(entryCount = 1).isFull)
    }

    // --- searching and suggestions ---

    @Test
    fun `a search looks in the only catalog a ranking accepts, or in the one picked when it takes both`() {
        assertEquals(RankedType.MOVIE, RankingKind.MOVIES.searchType(RankedType.SHOW))
        assertEquals(RankedType.SHOW, RankingKind.SHOWS.searchType(RankedType.MOVIE))
        assertEquals(RankedType.SHOW, RankingKind.MIXED.searchType(RankedType.SHOW))
        assertEquals(RankedType.MOVIE, RankingKind.MIXED.searchType(RankedType.MOVIE))
    }

    @Test
    fun `suggestions put favorites first and then the best rated, without repeats`() {
        val suggestions = rankingSuggestions(
            kind = RankingKind.MIXED,
            entries = emptyList(),
            favorites = listOf(item(3), item(1, RankedType.SHOW)),
            rated = listOf(item(1) to 7.0, item(3) to 9.5, item(2) to 9.0, item(4) to 8.0)
        )
        assertEquals(listOf(item(3), item(1, RankedType.SHOW), item(2), item(4), item(1)), suggestions)
    }

    @Test
    fun `suggestions leave out what is already ranked and what the ranking does not take`() {
        val suggestions = rankingSuggestions(
            kind = RankingKind.MOVIES,
            entries = entries(item(1)),
            favorites = listOf(item(1), item(2, RankedType.SHOW), item(3)),
            rated = listOf(item(4, RankedType.SHOW) to 10.0, item(5) to 6.0)
        )
        assertEquals(listOf(item(3), item(5)), suggestions)
    }

    @Test
    fun `suggestions stop at the limit`() {
        val favorites = (1..50).map { item(it) }
        assertEquals(30, rankingSuggestions(RankingKind.MIXED, emptyList(), favorites, emptyList()).size)
        assertEquals(5, rankingSuggestions(RankingKind.MIXED, emptyList(), favorites, emptyList(), limit = 5).size)
    }
}
