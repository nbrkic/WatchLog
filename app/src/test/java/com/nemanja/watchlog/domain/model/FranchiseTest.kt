package com.nemanja.watchlog.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FranchiseTest {

    private fun movie(id: Int, releaseDate: String?) = Movie(
        id = id, title = "Movie $id", originalTitle = "Movie $id", overview = "", posterPath = null, backdropPath = null,
        releaseDate = releaseDate, voteAverage = 7.0, voteCount = 100, genreIds = emptyList(), popularity = 1.0
    )

    private fun franchise(vararg parts: Movie) = Franchise(id = 1, name = "Toy Story Collection", parts = parts.toList())

    @Test
    fun `films are listed in the order they came out, whatever order TMDB sent them in`() {
        val timeline = franchise(movie(3, "2010-06-16"), movie(1, "1995-11-22"), movie(2, "1999-11-24")).timeline(2)!!
        assertEquals(listOf(1, 2, 3), timeline.entries.map { it.movie.id })
    }

    @Test
    fun `only the open film is marked as current`() {
        val timeline = franchise(movie(1, "1995-11-22"), movie(2, "1999-11-24"), movie(3, "2010-06-16")).timeline(2)!!
        assertEquals(listOf(false, true, false), timeline.entries.map { it.isCurrent })
    }

    @Test
    fun `a film with no date comes last, and an empty date counts as no date`() {
        val timeline = franchise(movie(4, null), movie(2, "2012-01-01"), movie(3, ""), movie(1, "2001-01-01")).timeline(1)!!
        assertEquals(listOf(1, 2, 3, 4), timeline.entries.map { it.movie.id })
    }

    @Test
    fun `two films from the same day keep a fixed order`() {
        val a = franchise(movie(9, "2020-05-05"), movie(8, "2020-05-05")).timeline(8)!!
        val b = franchise(movie(8, "2020-05-05"), movie(9, "2020-05-05")).timeline(8)!!
        assertEquals(a.entries.map { it.movie.id }, b.entries.map { it.movie.id })
    }

    @Test
    fun `a franchise of only the open film has no prequels or sequels to show`() {
        assertNull(franchise(movie(1, "1995-11-22")).timeline(1))
        assertNull(Franchise(1, "Empty", emptyList()).timeline(1))
    }

    @Test
    fun `a film listed twice is shown once`() {
        val timeline = franchise(movie(1, "1995-11-22"), movie(1, "1995-11-22"), movie(2, "1999-11-24")).timeline(1)!!
        assertEquals(listOf(1, 2), timeline.entries.map { it.movie.id })
    }

    @Test
    fun `other films are still shown when TMDB left the open one out of its list`() {
        val timeline = franchise(movie(1, "1995-11-22"), movie(2, "1999-11-24")).timeline(99)!!
        assertEquals(listOf(false, false), timeline.entries.map { it.isCurrent })
    }

    @Test
    fun `watched films are counted, the open one included`() {
        val timeline = franchise(movie(1, "1995-11-22"), movie(2, "1999-11-24"), movie(3, "2010-06-16")).timeline(2)!!
        assertEquals(2, timeline.watchedCount(setOf(1, 2, 77)))
        assertEquals(0, timeline.watchedCount(emptySet()))
    }
}
