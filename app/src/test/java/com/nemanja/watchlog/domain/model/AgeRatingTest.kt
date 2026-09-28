package com.nemanja.watchlog.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AgeRatingTest {

    private val all = mapOf("US" to "PG-13", "GB" to "12A", "DE" to "12", "RS" to "12")

    @Test
    fun `the users own country comes first when it has rated the title`() {
        assertEquals(AgeRating("RS", "12"), chooseAgeRating(all, "RS"))
        assertEquals(AgeRating("GB", "12A"), chooseAgeRating(all, "gb"))
    }

    @Test
    fun `without a rating from their own country the US one is used`() {
        assertEquals(AgeRating("US", "PG-13"), chooseAgeRating(mapOf("US" to "PG-13", "GB" to "12A"), "RS"))
        assertEquals(AgeRating("US", "PG-13"), chooseAgeRating(all, null))
        assertEquals(AgeRating("US", "PG-13"), chooseAgeRating(all, ""))
    }

    @Test
    fun `then the UK, and past that there is no rating rather than a guess at some other system`() {
        assertEquals(AgeRating("GB", "15"), chooseAgeRating(mapOf("GB" to "15", "DE" to "16"), "RS"))
        assertNull(chooseAgeRating(mapOf("DE" to "16", "FR" to "16"), "RS"))
        assertNull(chooseAgeRating(emptyMap(), "US"))
    }

    @Test
    fun `an empty rating or one that only says not rated is skipped`() {
        assertEquals(AgeRating("GB", "18"), chooseAgeRating(mapOf("US" to "NR", "GB" to "18"), "RS"))
        assertEquals(AgeRating("GB", "18"), chooseAgeRating(mapOf("US" to " ", "GB" to "18"), null))
        assertEquals(AgeRating("GB", "18"), chooseAgeRating(mapOf("US" to "Not Rated", "GB" to "18"), null))
        assertNull(chooseAgeRating(mapOf("US" to "unrated"), null))
    }

    @Test
    fun `the label is bare for the users country and the US, and names the country for any other`() {
        assertEquals("PG-13", AgeRating("US", "PG-13").label("RS"))
        assertEquals("12", AgeRating("RS", "12").label("rs"))
        assertEquals("GB 12A", AgeRating("GB", "12A").label("RS"))
        assertEquals("GB 12A", AgeRating("GB", "12A").label(null))
    }
}
