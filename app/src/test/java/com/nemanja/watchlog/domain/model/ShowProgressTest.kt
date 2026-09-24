package com.nemanja.watchlog.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ShowProgressTest {

    // Three seasons of 3, 2 and 4 episodes; the show has aired through season 2 episode 2.
    private val structure = ShowStructure(
        seasonEpisodeCounts = mapOf(1 to 3, 2 to 2, 3 to 4),
        lastAired = EpisodeRef(2, 2)
    )

    @Test
    fun `episodes are ordered by season then episode`() {
        assertTrue(EpisodeRef(1, 9) < EpisodeRef(2, 1))
        assertTrue(EpisodeRef(2, 1) < EpisodeRef(2, 2))
    }

    @Test
    fun `aired episodes stop at the last one that aired`() {
        assertEquals(
            listOf(EpisodeRef(1, 1), EpisodeRef(1, 2), EpisodeRef(1, 3), EpisodeRef(2, 1), EpisodeRef(2, 2)),
            structure.airedEpisodes
        )
    }

    @Test
    fun `a show that has not aired anything has no aired episodes`() {
        assertTrue(ShowStructure(mapOf(1 to 8), lastAired = null).airedEpisodes.isEmpty())
    }

    @Test
    fun `aired episodes of one season`() {
        assertEquals(listOf(EpisodeRef(2, 1), EpisodeRef(2, 2)), structure.airedIn(2))
        assertTrue(structure.airedIn(3).isEmpty())
    }

    @Test
    fun `nothing watched starts at the first episode`() {
        val progress = computeProgress(structure, emptySet())
        assertEquals(0, progress.watched)
        assertEquals(5, progress.aired)
        assertEquals(EpisodeRef(1, 1), progress.next)
        assertFalse(progress.isStarted)
        assertFalse(progress.isCompleted)
    }

    @Test
    fun `next is the first gap, not the last watched plus one`() {
        val progress = computeProgress(structure, setOf(EpisodeRef(1, 1), EpisodeRef(1, 3)))
        assertEquals(2, progress.watched)
        assertEquals(EpisodeRef(1, 2), progress.next)
        assertTrue(progress.isStarted)
    }

    @Test
    fun `watching everything that aired completes the show`() {
        val progress = computeProgress(structure, structure.airedEpisodes.toSet())
        assertEquals(5, progress.watched)
        assertNull(progress.next)
        assertTrue(progress.isCompleted)
        assertEquals(1f, progress.fraction, 0f)
    }

    @Test
    fun `episodes that have not aired or do not exist do not count`() {
        val progress = computeProgress(structure, setOf(EpisodeRef(1, 1), EpisodeRef(3, 1), EpisodeRef(0, 4)))
        assertEquals(1, progress.watched)
        assertEquals(5, progress.aired)
    }

    @Test
    fun `without a structure the watched episodes are only counted`() {
        val progress = computeProgress(null, setOf(EpisodeRef(1, 1), EpisodeRef(1, 2)))
        assertEquals(2, progress.watched)
        assertEquals(0, progress.aired)
        assertNull(progress.next)
        assertFalse(progress.isCompleted)
        assertEquals(0f, progress.fraction, 0f)
    }

    @Test
    fun `season counts survive being stored and read back`() {
        val counts = mapOf(2 to 13, 1 to 7, 3 to 10)
        assertEquals("1:7,2:13,3:10", encodeSeasonCounts(counts))
        assertEquals(counts, decodeSeasonCounts(encodeSeasonCounts(counts)))
    }

    @Test
    fun `reading season counts tolerates empty and damaged input`() {
        assertTrue(decodeSeasonCounts(null).isEmpty())
        assertTrue(decodeSeasonCounts("").isEmpty())
        assertEquals(mapOf(1 to 7), decodeSeasonCounts("1:7,oops,2:,x:3"))
    }
}
