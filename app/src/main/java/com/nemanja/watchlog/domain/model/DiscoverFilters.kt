package com.nemanja.watchlog.domain.model

enum class DiscoverSort(val apiValue: String) {
    POPULARITY("popularity.desc"),
    RATING("vote_average.desc"),
    RELEASE_DATE("primary_release_date.desc")
}

data class DiscoverFilters(
    val genreIds: Set<Int> = emptySet(),
    val year: Int? = null,
    val minRating: Int? = null,
    val sort: DiscoverSort = DiscoverSort.POPULARITY,
    val originalLanguage: String? = null,
    val minRuntime: Int? = null,
    val maxRuntime: Int? = null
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
            (minRuntime ?: maxRuntime)
        ).size
}
