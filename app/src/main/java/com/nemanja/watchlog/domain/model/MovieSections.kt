package com.nemanja.watchlog.domain.model

/**
 * TMDB's lists overlap (a film opening this week is both "now playing" and "upcoming", a trending
 * film is usually also popular). For stacked rows on one screen each movie should show up once, in the
 * first row that has it: the sections keep their order and only later repeats are dropped.
 */
fun removeRepeatsAcross(sections: List<List<Movie>>): List<List<Movie>> {
    val seen = HashSet<Int>()
    return sections.map { movies -> movies.filter { seen.add(it.id) } }
}
