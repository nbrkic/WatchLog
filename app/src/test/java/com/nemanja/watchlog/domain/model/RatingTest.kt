package com.nemanja.watchlog.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RatingTest {

    @Test
    fun `the slider snaps to half points`() {
        assertEquals(8.5, ratingFromSlider(8.5f)!!, 0.0)
        assertEquals(8.5, ratingFromSlider(8.4f)!!, 0.0)
        assertEquals(8.0, ratingFromSlider(8.2f)!!, 0.0)
        assertEquals(10.0, ratingFromSlider(10f)!!, 0.0)
    }

    @Test
    fun `the leftmost position means no rating`() {
        assertNull(ratingFromSlider(0f))
        assertNull(ratingFromSlider(0.2f))
        assertEquals(0.5, ratingFromSlider(0.5f)!!, 0.0)
    }

    @Test
    fun `a float just under a whole number is rounded, not cut down to the number below`() {
        // Slider steps come out as fractions of the range; 2 can arrive as 1.9999999. Truncating skipped it.
        listOf(2, 4, 6, 8).forEach { whole ->
            val justUnder = Math.nextDown(whole.toFloat())
            assertEquals(whole.toDouble(), ratingFromSlider(justUnder)!!, 0.0)
        }
    }

    @Test
    fun `every slider step from 0_5 to 10 is reachable`() {
        val steps = (1..20).map { it / 2.0 }
        // A slider over 0..10 with 19 steps produces multiples of 0.5, each maybe a hair off after float math.
        val produced = (1..20).map { ratingFromSlider(it * 0.5f * 0.99999994f)!! }
        assertEquals(steps, produced)
    }

    @Test
    fun `only half point ratings from 0_5 to 10 are valid`() {
        listOf(0.5, 1.0, 7.5, 8.5, 10.0).forEach { assertTrue("$it", isValidRating(it)) }
        listOf(0.0, 0.25, 8.3, 10.5, 11.0, -1.0).forEach { assertFalse("$it", isValidRating(it)) }
    }

    @Test
    fun `whole ratings are shown without a decimal and half ratings with one`() {
        assertEquals("8", formatRating(8.0))
        assertEquals("8.5", formatRating(8.5))
        assertEquals("0.5", formatRating(0.5))
        assertEquals("10", formatRating(10.0))
    }

    @Test
    fun `a half rating is counted with the number above it`() {
        val distribution = ratingDistribution(listOf(8.0, 8.5, 9.0, 0.5, 10.0)).toMap()
        assertEquals(1, distribution["1"])
        assertEquals(1, distribution["8"])
        assertEquals(2, distribution["9"])
        assertEquals(1, distribution["10"])
        assertEquals(5, distribution.values.sum())
    }

    @Test
    fun `the distribution always has the ten bars`() {
        assertEquals((1..10).map { it.toString() }, ratingDistribution(emptyList()).map { it.first })
    }
}
