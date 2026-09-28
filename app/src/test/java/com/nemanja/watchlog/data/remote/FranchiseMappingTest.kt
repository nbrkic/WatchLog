package com.nemanja.watchlog.data.remote

import com.nemanja.watchlog.data.remote.dto.CollectionDetailsDto
import com.nemanja.watchlog.data.remote.dto.MovieDetailsDto
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FranchiseMappingTest {

    // The same settings the app's network layer uses (NetworkModule.provideJson).
    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
    }

    @Test
    fun `movie details carry the franchise they belong to`() {
        val details = json.decodeFromString<MovieDetailsDto>(
            """{"id":862,"title":"Toy Story","belongs_to_collection":
                {"id":10194,"name":"Toy Story Collection","poster_path":"/p.jpg","backdrop_path":null}}"""
        ).toDomain()
        assertEquals(10194, details.franchise?.id)
        assertEquals("Toy Story Collection", details.franchise?.name)
    }

    @Test
    fun `a movie that belongs to no franchise has none, whether TMDB says null or leaves it out`() {
        val explicitNull = json.decodeFromString<MovieDetailsDto>("""{"id":1,"title":"A","belongs_to_collection":null}""").toDomain()
        val missing = json.decodeFromString<MovieDetailsDto>("""{"id":2,"title":"B"}""").toDomain()
        assertNull(explicitNull.franchise)
        assertNull(missing.franchise)
    }

    @Test
    fun `a franchise reads all its parts, including ones with no date or poster yet`() {
        val franchise = json.decodeFromString<CollectionDetailsDto>(
            """{"id":10194,"name":"Toy Story Collection","overview":"...","parts":[
                {"id":862,"title":"Toy Story","release_date":"1995-10-30","poster_path":"/a.jpg","vote_average":7.97,"genre_ids":[16,35]},
                {"id":863,"title":"Toy Story 2","release_date":"1999-10-30","poster_path":"/b.jpg"},
                {"id":1,"title":"Toy Story 5","release_date":"","poster_path":null}]}"""
        ).toDomain()
        assertEquals("Toy Story Collection", franchise.name)
        assertEquals(listOf(862, 863, 1), franchise.parts.map { it.id })
        assertEquals("1995-10-30", franchise.parts.first().releaseDate)
        assertNull(franchise.parts.last().posterPath)
    }
}
