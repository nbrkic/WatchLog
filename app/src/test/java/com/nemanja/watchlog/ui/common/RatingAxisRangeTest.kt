package com.nemanja.watchlog.ui.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RatingAxisRangeTest {

    @Test
    fun `the range pads the data by half a point`() {
        assertEquals(6.5 to 8.5, ratingAxisRange(listOf(7.0, 8.0, 7.5)))
    }

    @Test
    fun `it never leaves 1 to 10`() {
        assertEquals(1.0 to 10.0, ratingAxisRange(listOf(1.0, 10.0)))
        val (low, high) = ratingAxisRange(listOf(1.0, 1.2))
        assertTrue(low >= 1.0 && high <= 10.0)
    }

    @Test
    fun `a flat series still gets a range with room around it`() {
        val (low, high) = ratingAxisRange(listOf(8.0, 8.0, 8.0))
        assertTrue(high - low >= 1.0)
        assertTrue(8.0 in low..high)
        assertTrue(low >= 1.0 && high <= 10.0)
    }

    @Test
    fun `a flat series at the very top or bottom stays inside the scale`() {
        val top = ratingAxisRange(listOf(10.0, 10.0))
        assertTrue(top.second <= 10.0 && 10.0 in top.first..top.second && top.second - top.first >= 1.0)
        val bottom = ratingAxisRange(listOf(1.0, 1.0))
        assertTrue(bottom.first >= 1.0 && 1.0 in bottom.first..bottom.second && bottom.second - bottom.first >= 1.0)
    }
}
