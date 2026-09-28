package com.nemanja.watchlog.data.remote

import com.nemanja.watchlog.data.remote.dto.MovieDetailsDto
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BoxOfficeMappingTest {

    // The same settings the app's network layer uses (NetworkModule.provideJson).
    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
    }

    private fun details(body: String) = json.decodeFromString<MovieDetailsDto>("""{"id":1,"title":"A"$body}""").toDomain()

    @Test
    fun `budget and box office are read in dollars, past what an Int can hold`() {
        val movie = details(""","budget":356000000,"revenue":2810639100""")
        assertEquals(356_000_000L, movie.budget)
        assertEquals(2_810_639_100L, movie.revenue)
    }

    @Test
    fun `TMDB writes 0 for an unknown figure, which is not shown as if it were one`() {
        val movie = details(""","budget":0,"revenue":0""")
        assertNull(movie.budget)
        assertNull(movie.revenue)
    }

    @Test
    fun `a film can have one figure without the other, and none at all when the fields are missing or null`() {
        val onlyBudget = details(""","budget":250000000,"revenue":0""")
        assertEquals(250_000_000L, onlyBudget.budget)
        assertNull(onlyBudget.revenue)
        assertNull(details("").budget)
        assertNull(details(""","budget":null,"revenue":null""").revenue)
    }
}
