package com.nemanja.watchlog.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class DiscoverFiltersTest {

    private val today = LocalDate.of(2026, 9, 23)

    @Test
    fun `the release status counts as an active filter`() {
        val plain = DiscoverFilters()
        assertFalse(plain.isActive)
        assertEquals(0, plain.activeCount)

        val upcoming = DiscoverFilters(releaseStatus = ReleaseStatus.UPCOMING)
        assertTrue(upcoming.isActive)
        assertEquals(1, upcoming.activeCount)
    }

    @Test
    fun `with no status and the default sort there is no date window`() {
        assertEquals(ReleaseWindow(null, null), DiscoverFilters().releaseWindow(today))
    }

    @Test
    fun `released films end today`() {
        val window = DiscoverFilters(releaseStatus = ReleaseStatus.RELEASED).releaseWindow(today)
        assertNull(window.from)
        assertEquals(today, window.until)
    }

    @Test
    fun `coming soon starts tomorrow and is open ended`() {
        val window = DiscoverFilters(releaseStatus = ReleaseStatus.UPCOMING).releaseWindow(today)
        assertEquals(today.plusDays(1), window.from)
        assertNull(window.until)
    }

    @Test
    fun `sorting by release date alone never lists films that are not out yet`() {
        val window = DiscoverFilters(sort = DiscoverSort.RELEASE_DATE).releaseWindow(today)
        assertEquals(today, window.until)
    }

    @Test
    fun `coming soon wins over the release-date ceiling and sorts nearest first`() {
        val filters = DiscoverFilters(sort = DiscoverSort.RELEASE_DATE, releaseStatus = ReleaseStatus.UPCOMING)
        val window = filters.releaseWindow(today)
        assertEquals(today.plusDays(1), window.from)
        assertNull(window.until)
        assertEquals("primary_release_date.asc", filters.apiSort)
    }

    @Test
    fun `other sorts keep their own api value`() {
        assertEquals("popularity.desc", DiscoverFilters().apiSort)
        assertEquals("vote_average.desc", DiscoverFilters(sort = DiscoverSort.RATING, releaseStatus = ReleaseStatus.UPCOMING).apiSort)
        assertEquals("primary_release_date.desc", DiscoverFilters(sort = DiscoverSort.RELEASE_DATE).apiSort)
    }
}
