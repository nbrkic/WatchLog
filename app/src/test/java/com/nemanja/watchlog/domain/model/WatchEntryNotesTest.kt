package com.nemanja.watchlog.domain.model

import com.nemanja.watchlog.domain.recommendation.movie
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.ZoneOffset

class WatchEntryNotesTest {

    @Test
    fun `editing an entry starts from its saved notes`() {
        val entry = WatchedEntry(id = 1, movie = movie(1), watchedAt = 0, notes = "watched with Ana", rating = null, review = null)
        assertEquals("watched with Ana", WatchEntryDraft.from(entry, ZoneOffset.UTC).notes)
    }

    @Test
    fun `an entry without notes gives a draft without notes`() {
        val entry = WatchedEntry(id = 1, movie = movie(1), watchedAt = 0, notes = null, rating = null, review = null)
        assertNull(WatchEntryDraft.from(entry, ZoneOffset.UTC).notes)
    }
}
