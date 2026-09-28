package com.nemanja.watchlog.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class PersonDetailsTest {

    private fun movie(id: Int, date: String?, votes: Int = 100) = Movie(
        id = id, title = "Movie $id", originalTitle = "Movie $id", overview = "", posterPath = null, backdropPath = null,
        releaseDate = date, voteAverage = 7.0, voteCount = votes, genreIds = emptyList(), popularity = 1.0
    )

    private fun show(id: Int, date: String?, votes: Int = 100, genres: List<Int> = emptyList()) = TvShow(
        id = id, name = "Show $id", originalName = "Show $id", overview = "", posterPath = null, backdropPath = null,
        firstAirDate = date, voteAverage = 8.0, voteCount = votes, genreIds = genres, popularity = 1.0
    )

    private fun credit(id: Int, date: String?, votes: Int = 100, role: String? = "Role") = MovieCredit(movie(id, date, votes), role)

    // --- roles ---

    @Test
    fun `a film the actor plays two parts in is one row with both parts`() {
        val merged = mergeMovieCredits(listOf(credit(1, "2000-01-01", role = "Hero"), credit(2, "2001-01-01"), credit(1, "2000-01-01", role = "Villain")))
        assertEquals(listOf(1, 2), merged.map { it.movie.id })
        assertEquals("Hero / Villain", merged.first().character)
    }

    @Test
    fun `the same part listed twice is written once, and an empty part is no part`() {
        val merged = mergeMovieCredits(listOf(credit(1, null, role = "Cobb"), credit(1, null, role = " Cobb "), credit(2, null, role = ""), credit(3, null, role = null)))
        assertEquals("Cobb", merged.first { it.movie.id == 1 }.character)
        assertNull(merged.first { it.movie.id == 2 }.character)
        assertNull(merged.first { it.movie.id == 3 }.character)
    }

    @Test
    fun `talk shows and news programmes are guest appearances, not acting`() {
        val credits = listOf(
            ShowCredit(show(1, "2008-01-01"), "Walter"),
            ShowCredit(show(2, "1975-10-11", genres = listOf(10767)), "Self"),
            ShowCredit(show(3, "2015-01-01", genres = listOf(35, 10763)), "Self"),
            ShowCredit(show(4, "2019-01-01", genres = listOf(18, 80)), "Detective")
        )
        assertEquals(listOf(1, 4), mergeShowCredits(credits).map { it.show.id })
    }

    @Test
    fun `a credit as oneself is a guest appearance whatever the genre, but a name that only starts with those letters is not`() {
        val credits = listOf(
            ShowCredit(show(1, "2011-02-27", genres = listOf(10764)), "Self"),
            ShowCredit(show(2, "2005-01-01"), "Self - Guest"),
            ShowCredit(show(3, "2005-01-01"), "self (archive footage)"),
            ShowCredit(show(4, "2013-03-03"), "Harry Selfridge"),
            ShowCredit(show(5, "2013-03-03"), "Selfridge"),
            ShowCredit(show(6, "2013-03-03"), null)
        )
        assertEquals(listOf(4, 5, 6), mergeShowCredits(credits).map { it.show.id })
    }

    // --- order ---

    @Test
    fun `newest first puts what has no date yet on top, then the latest release downwards`() {
        val credits = listOf(credit(1, "2001-05-05"), credit(2, null), credit(3, "2019-07-19"), credit(4, ""), credit(5, "2010-07-15"))
        assertEquals(listOf(2, 4, 3, 5, 1), credits.inOrder(FilmographySort.NEWEST).map { it.movie.id })
    }

    @Test
    fun `best known puts the most voted first`() {
        val credits = listOf(credit(1, "2001-05-05", votes = 50), credit(2, "2019-07-19", votes = 9000), credit(3, "2010-07-15", votes = 700))
        assertEquals(listOf(2, 3, 1), credits.inOrder(FilmographySort.BEST_KNOWN).map { it.movie.id })
    }

    @Test
    fun `ties never reorder between runs`() {
        val a = listOf(credit(9, "2020-01-01", 5), credit(8, "2020-01-01", 5))
        val b = a.reversed()
        assertEquals(a.inOrder(FilmographySort.NEWEST).map { it.movie.id }, b.inOrder(FilmographySort.NEWEST).map { it.movie.id })
        assertEquals(a.inOrder(FilmographySort.BEST_KNOWN).map { it.movie.id }, b.inOrder(FilmographySort.BEST_KNOWN).map { it.movie.id })
    }

    @Test
    fun `shows are ordered the same way`() {
        val credits = listOf(ShowCredit(show(1, "2008-01-01", 100), null), ShowCredit(show(2, "2020-01-01", 10), null), ShowCredit(show(3, null, 1), null))
        assertEquals(listOf(3, 2, 1), credits.inOrder(FilmographySort.NEWEST).map { it.show.id })
        assertEquals(listOf(1, 2, 3), credits.inOrder(FilmographySort.BEST_KNOWN).map { it.show.id })
    }

    // --- age ---

    @Test
    fun `age counts whole years and only after the birthday`() {
        val today = LocalDate.of(2026, 9, 28)
        assertEquals(51, ageOn(LocalDate.of(1974, 11, 11), today))
        assertEquals(52, ageOn(LocalDate.of(1974, 9, 28), today))
        assertEquals(51, ageOn(LocalDate.of(1974, 9, 29), today))
    }

    @Test
    fun `no birthday or one in the future has no age`() {
        val today = LocalDate.of(2026, 9, 28)
        assertNull(ageOn(null, today))
        assertNull(ageOn(LocalDate.of(2027, 1, 1), today))
    }
}
