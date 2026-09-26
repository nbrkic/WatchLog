package com.nemanja.watchlog.ui.streak

import androidx.compose.ui.graphics.vector.VectorPath
import com.nemanja.watchlog.domain.model.StreakLevel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StreakFlamesTest {

    private fun paths(level: StreakLevel?) = level.flameIcon().root.filterIsInstance<VectorPath>()

    @Test
    fun `every level and the no-streak state has a flame that parses into a drawn path`() {
        (StreakLevel.entries + null).forEach { level ->
            val drawn = paths(level)
            assertEquals("$level", 1, drawn.size)
            assertTrue("$level", drawn.single().pathData.size > 4)
        }
    }

    @Test
    fun `each level has its own shape`() {
        val shapes = StreakLevel.entries.map { paths(it).single().pathData }
        assertEquals(StreakLevel.entries.size, shapes.distinct().size)
    }

    @Test
    fun `flames are filled and the no-streak one is a stroked outline`() {
        StreakLevel.entries.forEach { level ->
            assertNotNull("$level", paths(level).single().fill)
            assertEquals("$level", null, paths(level).single().stroke)
        }
        val outline = paths(null).single()
        assertEquals(null, outline.fill)
        assertNotNull(outline.stroke)
    }
}
