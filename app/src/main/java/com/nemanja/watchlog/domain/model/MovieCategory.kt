package com.nemanja.watchlog.domain.model

import java.time.LocalDate

/** The public TMDB lists that have their own "see all" screen. */
enum class MovieCategory {
    TRENDING_DAY,
    TRENDING_WEEK,
    POPULAR,
    TOP_RATED,
    NOW_PLAYING,
    UPCOMING
}

enum class UpcomingSort { SOONEST, MOST_ANTICIPATED }

/**
 * "Soonest" puts the nearest release first (ties: the more popular film, then id, so the order is
 * stable); "most anticipated" is plain popularity. A film without a usable date goes last when sorting by date.
 */
fun sortUpcoming(movies: List<Movie>, sort: UpcomingSort): List<Movie> = when (sort) {
    UpcomingSort.SOONEST -> movies.sortedWith(
        compareBy<Movie> { parseReleaseDate(it.releaseDate) ?: LocalDate.MAX }
            .thenByDescending { it.popularity }
            .thenBy { it.id }
    )

    UpcomingSort.MOST_ANTICIPATED -> movies.sortedWith(compareByDescending<Movie> { it.popularity }.thenBy { it.id })
}
