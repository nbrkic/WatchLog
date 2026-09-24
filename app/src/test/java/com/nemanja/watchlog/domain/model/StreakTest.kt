package com.nemanja.watchlog.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class StreakTest {

    private val today = LocalDate.of(2026, 9, 24)

    private fun days(vararg offsetsFromToday: Int) = offsetsFromToday.mapTo(HashSet()) { today.minusDays(it.toLong()) }

    @Test
    fun `no watches means no streak`() {
        val state = computeStreak(emptySet(), today)
        assertEquals(0, state.current)
        assertEquals(0, state.best)
        assertFalse(state.watchedToday)
        assertNull(state.level)
    }

    @Test
    fun `watching today starts a streak of one`() {
        val state = computeStreak(days(0), today)
        assertEquals(1, state.current)
        assertTrue(state.watchedToday)
        assertEquals(StreakLevel.SPARK, state.level)
    }

    @Test
    fun `consecutive days count up to today`() {
        val state = computeStreak(days(0, 1, 2, 3), today)
        assertEquals(4, state.current)
        assertEquals(4, state.best)
        assertEquals(StreakLevel.FLAME, state.level)
    }

    @Test
    fun `several watches on the same day count once`() {
        // A set of days cannot hold the same day twice, which is exactly what makes a rewatch or a double bill one day.
        assertEquals(2, computeStreak(days(0, 0, 1), today).current)
    }

    @Test
    fun `the streak stays alive through today until the day is over`() {
        val state = computeStreak(days(1, 2, 3), today)
        assertEquals(3, state.current)
        assertFalse(state.watchedToday)
    }

    @Test
    fun `missing a whole day resets the current streak but keeps the best one`() {
        // Watched 5 days in a row, then skipped yesterday and the day before.
        val state = computeStreak(days(3, 4, 5, 6, 7), today)
        assertEquals(0, state.current)
        assertEquals(5, state.best)
        assertNull(state.level)
        assertEquals(StreakLevel.FLAME, state.bestLevel)
    }

    @Test
    fun `a gap splits the history into runs and the current one is the newest`() {
        // today, yesterday | gap | 10..14 days ago (5 days)
        val state = computeStreak(days(0, 1, 10, 11, 12, 13, 14), today)
        assertEquals(2, state.current)
        assertEquals(5, state.best)
    }

    @Test
    fun `days after today are ignored`() {
        val state = computeStreak(setOf(today.plusDays(1), today.plusDays(2)), today)
        assertEquals(0, state.current)
        assertEquals(0, state.best)
        assertTrue(state.watchedDays.isEmpty())
    }

    @Test
    fun `the levels start at 1, 3, 7, 14 and 30 days`() {
        assertNull(levelFor(0))
        assertEquals(StreakLevel.SPARK, levelFor(1))
        assertEquals(StreakLevel.SPARK, levelFor(2))
        assertEquals(StreakLevel.FLAME, levelFor(3))
        assertEquals(StreakLevel.BLAZE, levelFor(7))
        assertEquals(StreakLevel.INFERNO, levelFor(14))
        assertEquals(StreakLevel.INFERNO, levelFor(29))
        assertEquals(StreakLevel.LEGEND, levelFor(30))
        assertEquals(StreakLevel.LEGEND, levelFor(400))
        assertEquals(5, StreakLevel.entries.size)
    }

    @Test
    fun `the next level is the first one not yet reached, and none above the top`() {
        assertEquals(StreakLevel.SPARK, nextLevelFor(0))
        assertEquals(StreakLevel.FLAME, nextLevelFor(1))
        assertEquals(StreakLevel.BLAZE, nextLevelFor(6))
        assertEquals(StreakLevel.LEGEND, nextLevelFor(14))
        assertNull(nextLevelFor(30))
    }
}
