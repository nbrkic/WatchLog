package com.nemanja.watchlog.domain.model

import java.time.LocalDate

enum class DiscoverSort(val apiValue: String) {
    POPULARITY("popularity.desc"),
    RATING("vote_average.desc"),
    RELEASE_DATE("primary_release_date.desc")
}

enum class ReleaseStatus { ANY, RELEASED, UPCOMING }

data class DiscoverFilters(
    val genreIds: Set<Int> = emptySet(),
    val year: Int? = null,
    val minRating: Int? = null,
    val sort: DiscoverSort = DiscoverSort.POPULARITY,
    val originalLanguage: String? = null,
    val minRuntime: Int? = null,
    val maxRuntime: Int? = null,
    val releaseStatus: ReleaseStatus = ReleaseStatus.ANY
) {
    /** True when anything differs from the plain "most popular" default. */
    val isActive: Boolean get() = this != DiscoverFilters()

    val activeCount: Int
        get() = listOfNotNull(
            genreIds.takeIf { it.isNotEmpty() },
            year,
            minRating,
            sort.takeIf { it != DiscoverSort.POPULARITY },
            originalLanguage,
            (minRuntime ?: maxRuntime),
            releaseStatus.takeIf { it != ReleaseStatus.ANY }
        ).size
}

/** Release-date bounds to send to TMDB; either side can be open. */
data class ReleaseWindow(val from: LocalDate?, val until: LocalDate?)

/**
 * "Released" and sorting by release date must never include films that are not out yet (they would sort
 * first); "coming soon" starts tomorrow.
 */
fun DiscoverFilters.releaseWindow(today: LocalDate): ReleaseWindow = when {
    releaseStatus == ReleaseStatus.UPCOMING -> ReleaseWindow(from = today.plusDays(1), until = null)
    releaseStatus == ReleaseStatus.RELEASED || sort == DiscoverSort.RELEASE_DATE -> ReleaseWindow(from = null, until = today)
    else -> ReleaseWindow(from = null, until = null)
}

/** Among films still to come, "by release date" means the nearest first, not the farthest away. */
val DiscoverFilters.apiSort: String
    get() = if (releaseStatus == ReleaseStatus.UPCOMING && sort == DiscoverSort.RELEASE_DATE) "primary_release_date.asc" else sort.apiValue

