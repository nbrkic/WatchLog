package com.nemanja.watchlog.domain.model

import com.nemanja.watchlog.domain.recommendation.movie
import org.junit.Assert.assertEquals
import org.junit.Test

class SortUpcomingTest {

    private fun film(id: Int, date: String?, popularity: Double) =
        movie(id, popularity = popularity, releaseDate = date)

    private val films = listOf(
        film(1, "2026-11-20", popularity = 90.0),
        film(2, "2026-10-01", popularity = 10.0),
        film(3, "2026-10-01", popularity = 50.0),
        film(4, null, popularity = 500.0),
        film(5, "", popularity = 400.0),
        film(6, "2027-01-05", popularity = 70.0)
    )

    @Test
    fun `soonest first, ties go to the more popular film, undated films last`() {
        val ids = sortUpcoming(films, UpcomingSort.SOONEST).map { it.id }
        assertEquals(listOf(3, 2, 1, 6, 4, 5), ids)
    }

    @Test
    fun `most anticipated is plain popularity`() {
        val ids = sortUpcoming(films, UpcomingSort.MOST_ANTICIPATED).map { it.id }
        assertEquals(listOf(4, 5, 1, 6, 3, 2), ids)
    }

    @Test
    fun `sorting does not modify the input and handles an empty list`() {
        val before = films.map { it.id }
        sortUpcoming(films, UpcomingSort.SOONEST)
        assertEquals(before, films.map { it.id })
        assertEquals(emptyList<Movie>(), sortUpcoming(emptyList(), UpcomingSort.SOONEST))
    }
}
