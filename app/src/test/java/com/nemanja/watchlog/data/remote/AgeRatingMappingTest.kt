package com.nemanja.watchlog.data.remote

import com.nemanja.watchlog.data.remote.dto.MovieDetailsDto
import com.nemanja.watchlog.data.remote.dto.TvShowDetailsDto
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AgeRatingMappingTest {

    // The same settings the app's network layer uses (NetworkModule.provideJson).
    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
    }

    private fun movie(releaseDates: String) =
        json.decodeFromString<MovieDetailsDto>("""{"id":1,"title":"A","release_dates":{"results":$releaseDates}}""").toDomain()

    @Test
    fun `a movie's rating per country is the one it had in cinemas`() {
        val movie = movie(
            """[{"iso_3166_1":"US","release_dates":[{"type":1,"certification":"PG"},{"type":3,"certification":"PG-13"},{"type":4,"certification":"R"}]},
                {"iso_3166_1":"DE","release_dates":[{"type":3,"certification":"12"}]}]"""
        )
        assertEquals(mapOf("US" to "PG-13", "DE" to "12"), movie.ageRatings)
    }

    @Test
    fun `an unrated release is skipped for a rated one, and a country that never rated it is left out`() {
        val movie = movie(
            """[{"iso_3166_1":"GB","release_dates":[{"type":3,"certification":""},{"type":5,"certification":" 15 "}]},
                {"iso_3166_1":"RS","release_dates":[{"type":3,"certification":""}]},
                {"iso_3166_1":"HR","release_dates":[]}]"""
        )
        assertEquals(mapOf("GB" to "15"), movie.ageRatings)
    }

    @Test
    fun `no release dates at all is no ratings`() {
        assertEquals(emptyMap<String, String>(), json.decodeFromString<MovieDetailsDto>("""{"id":1,"title":"A"}""").toDomain().ageRatings)
        assertEquals(emptyMap<String, String>(), movie("[]").ageRatings)
    }

    @Test
    fun `a show's rating per country is read, without the empty ones`() {
        val show = json.decodeFromString<TvShowDetailsDto>(
            """{"id":1396,"name":"Breaking Bad","content_ratings":{"results":[
                {"iso_3166_1":"US","rating":"TV-MA"},{"iso_3166_1":"GB","rating":"18"},{"iso_3166_1":"RS","rating":""},{"iso_3166_1":"DE","rating":null}]}}"""
        ).toDomain()
        assertEquals(mapOf("US" to "TV-MA", "GB" to "18"), show.ageRatings)
        assertNull(show.ageRatings["RS"])
    }
}
