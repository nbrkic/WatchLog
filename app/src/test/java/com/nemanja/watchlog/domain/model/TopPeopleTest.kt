package com.nemanja.watchlog.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TopPeopleTest {

    private fun credit(movieId: Int, personId: Int, name: String, role: PersonRole = PersonRole.DIRECTOR, order: Int = 0) =
        MoviePerson(movieId, Person(personId, name), role, order)

    private fun byMovie(vararg credits: MoviePerson) = credits.groupBy { it.movieId }

    @Test
    fun `people are ranked by how many of the movies they appear in`() {
        val people = byMovie(
            credit(1, 10, "Nolan"), credit(2, 10, "Nolan"), credit(3, 10, "Nolan"),
            credit(1, 20, "Villeneuve"), credit(2, 20, "Villeneuve"),
            credit(3, 30, "Scott")
        )
        val top = topPeople(setOf(1, 2, 3), people, PersonRole.DIRECTOR, limit = 5)
        assertEquals(listOf("Nolan" to 3, "Villeneuve" to 2, "Scott" to 1), top.map { it.person.name to it.movieCount })
    }

    @Test
    fun `only the given movies count`() {
        val people = byMovie(credit(1, 10, "Nolan"), credit(2, 10, "Nolan"), credit(3, 20, "Scott"))
        val top = topPeople(setOf(1), people, PersonRole.DIRECTOR, limit = 5)
        assertEquals(listOf("Nolan" to 1), top.map { it.person.name to it.movieCount })
    }

    @Test
    fun `directors and actors are counted separately`() {
        val people = byMovie(
            credit(1, 10, "Nolan", PersonRole.DIRECTOR),
            credit(1, 50, "Bale", PersonRole.ACTOR),
            credit(2, 50, "Bale", PersonRole.ACTOR)
        )
        assertEquals(listOf("Nolan"), topPeople(setOf(1, 2), people, PersonRole.DIRECTOR, 5).map { it.person.name })
        assertEquals(listOf("Bale" to 2), topPeople(setOf(1, 2), people, PersonRole.ACTOR, 5).map { it.person.name to it.movieCount })
    }

    @Test
    fun `a person listed twice on the same movie still counts once`() {
        val people = byMovie(credit(1, 10, "Nolan"), credit(1, 10, "Nolan", order = 1))
        assertEquals(1, topPeople(setOf(1), people, PersonRole.DIRECTOR, 5).single().movieCount)
    }

    @Test
    fun `minMovies drops people who only appear once`() {
        val people = byMovie(credit(1, 10, "Nolan"), credit(2, 10, "Nolan"), credit(1, 20, "Scott"))
        val top = topPeople(setOf(1, 2), people, PersonRole.DIRECTOR, limit = 5, minMovies = 2)
        assertEquals(listOf("Nolan"), top.map { it.person.name })
    }

    @Test
    fun `limit caps the list and ties fall back to name so the order is stable`() {
        val people = byMovie(credit(1, 1, "Zed"), credit(1, 2, "Amy"), credit(1, 3, "Bob"))
        val top = topPeople(setOf(1), people, PersonRole.DIRECTOR, limit = 2)
        assertEquals(listOf("Amy", "Bob"), top.map { it.person.name })
    }

    @Test
    fun `no credits or no movies gives an empty list`() {
        assertTrue(topPeople(setOf(1), emptyMap(), PersonRole.DIRECTOR, 5).isEmpty())
        assertTrue(topPeople(emptySet(), byMovie(credit(1, 10, "Nolan")), PersonRole.DIRECTOR, 5).isEmpty())
    }
}
