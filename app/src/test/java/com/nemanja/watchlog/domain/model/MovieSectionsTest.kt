package com.nemanja.watchlog.domain.model

import com.nemanja.watchlog.domain.recommendation.movie
import org.junit.Assert.assertEquals
import org.junit.Test

class MovieSectionsTest {

    private fun ids(vararg ids: Int) = ids.map { movie(it) }

    private fun List<List<Movie>>.ids() = map { section -> section.map { it.id } }

    @Test
    fun `a movie stays in the first section that has it and is dropped from later ones`() {
        val nowPlaying = ids(1, 2, 3)
        val upcoming = ids(3, 4, 2, 5)
        val topRated = ids(5, 6, 1)

        assertEquals(
            listOf(listOf(1, 2, 3), listOf(4, 5), listOf(6)),
            removeRepeatsAcross(listOf(nowPlaying, upcoming, topRated)).ids()
        )
    }

    @Test
    fun `order inside each section is preserved`() {
        assertEquals(
            listOf(listOf(9, 7, 8), listOf(5)),
            removeRepeatsAcross(listOf(ids(9, 7, 8), ids(7, 5, 9))).ids()
        )
    }

    @Test
    fun `a repeat inside a single section is dropped too`() {
        assertEquals(listOf(listOf(1, 2)), removeRepeatsAcross(listOf(ids(1, 2, 1, 2))).ids())
    }

    @Test
    fun `a section can end up empty and the section count never changes`() {
        val result = removeRepeatsAcross(listOf(ids(1, 2), ids(2, 1), ids(1)))
        assertEquals(listOf(listOf(1, 2), emptyList<Int>(), emptyList<Int>()), result.ids())
    }

    @Test
    fun `no sections gives no sections`() {
        assertEquals(emptyList<List<Movie>>(), removeRepeatsAcross(emptyList()))
    }
}
