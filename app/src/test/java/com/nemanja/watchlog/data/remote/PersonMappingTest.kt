package com.nemanja.watchlog.data.remote

import com.nemanja.watchlog.data.remote.dto.PersonDetailsDto
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PersonMappingTest {

    // The same settings the app's network layer uses (NetworkModule.provideJson).
    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
    }

    private val person = """{
        "id":6193,"name":"Leonardo DiCaprio","profile_path":"/p.jpg","birthday":"1974-11-11","deathday":null,
        "place_of_birth":"Los Angeles, California, USA","biography":"...",
        "movie_credits":{"cast":[
            {"id":27205,"title":"Inception","release_date":"2010-07-15","vote_count":37000,"character":"Cobb","poster_path":"/i.jpg","genre_ids":[28]},
            {"id":27205,"title":"Inception","release_date":"2010-07-15","vote_count":37000,"character":"Dream Cobb"},
            {"id":99,"title":"Untitled Project","release_date":"","character":""}],
         "crew":[
            {"id":5,"title":"Producer credit","job":"Producer","release_date":"2001-01-01"},
            {"id":6,"title":"Directed One","job":"Director","release_date":"2015-05-05","vote_count":900},
            {"id":6,"title":"Directed One","job":"Director","release_date":"2015-05-05","vote_count":900},
            {"id":7,"title":"Directed Two","job":"Director","release_date":""},
            {"id":8,"title":"Wrote It","job":"Writer","release_date":"2018-08-08"}]},
        "tv_credits":{"cast":[
            {"id":1,"name":"Show","first_air_date":"2008-01-20","character":"Lead","genre_ids":[18]},
            {"id":2,"name":"Late Night","first_air_date":"1993-09-13","character":"Self","genre_ids":[10767]}]}
    }"""

    private fun details() = json.decodeFromString<PersonDetailsDto>(person).toDomain()

    @Test
    fun `who the person is is read, and a person who is alive has no death date`() {
        val d = details()
        assertEquals("Leonardo DiCaprio", d.name)
        assertEquals("1974-11-11", d.birthday)
        assertEquals("Los Angeles, California, USA", d.placeOfBirth)
        assertNull(d.deathday)
    }

    @Test
    fun `only acting credits are read and a film with two parts is one row`() {
        val movies = details().movieCredits
        assertEquals(listOf(27205, 99), movies.map { it.movie.id })
        assertEquals("Cobb / Dream Cobb", movies.first().character)
    }

    @Test
    fun `an empty release date or part is treated as unknown`() {
        val untitled = details().movieCredits.first { it.movie.id == 99 }
        assertNull(untitled.movie.releaseDate)
        assertNull(untitled.character)
    }

    @Test
    fun `the films a person directed are the crew credits with the job Director, once each and without a part`() {
        val directed = details().directedMovies
        assertEquals(listOf(6, 7), directed.map { it.movie.id })
        assertNull(directed.first().character)
        assertNull(directed.last().movie.releaseDate)
    }

    @Test
    fun `producing or writing a film does not make it one the person directed`() {
        assertEquals(emptyList<Int>(), json.decodeFromString<PersonDetailsDto>(
            """{"id":1,"name":"P","movie_credits":{"cast":[],"crew":[{"id":5,"title":"T","job":"Producer"},{"id":6,"title":"U","job":"Writer"}]}}"""
        ).toDomain().directedMovies.map { it.movie.id })
    }

    @Test
    fun `guest appearances on talk shows are left out of the shows`() {
        assertEquals(listOf(1), details().showCredits.map { it.show.id })
    }

    @Test
    fun `a person with no credits at all reads as empty rather than failing`() {
        val d = json.decodeFromString<PersonDetailsDto>("""{"id":1,"name":"Nobody"}""").toDomain()
        assertEquals(emptyList<Any>(), d.movieCredits)
        assertEquals(emptyList<Any>(), d.showCredits)
    }
}
