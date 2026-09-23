package com.nemanja.watchlog.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ReleaseDateTest {

    private val today = LocalDate.of(2026, 9, 23)

    @Test
    fun `a full tmdb date is parsed`() {
        assertEquals(LocalDate.of(2027, 12, 15), parseReleaseDate("2027-12-15"))
    }

    @Test
    fun `unknown or malformed dates are null instead of crashing`() {
        assertNull(parseReleaseDate(null))
        assertNull(parseReleaseDate(""))
        assertNull(parseReleaseDate("2027"))
        assertNull(parseReleaseDate("2027-12"))
        assertNull(parseReleaseDate("2027-13-45"))
        assertNull(parseReleaseDate("not a date"))
    }

    @Test
    fun `a film is unreleased only when its known date is after today`() {
        assertTrue(isUnreleased(today.plusDays(1), today))
        assertFalse(isUnreleased(today, today))
        assertFalse(isUnreleased(today.minusDays(1), today))
        assertFalse(isUnreleased(null, today))
    }

    @Test
    fun `the upcoming range starts tomorrow and ends after the window`() {
        val range = upcomingRange(today)
        assertEquals(LocalDate.of(2026, 9, 24), range.start)
        assertEquals(today.plusDays(UPCOMING_WINDOW_DAYS), range.endInclusive)
        assertFalse(today in range)
        assertTrue(today.plusDays(1) in range)
    }
}
