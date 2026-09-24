package com.nemanja.watchlog.domain.model

/**
 * TMDB's lists overlap (a film opening this week is both "now playing" and "upcoming", a trending
 * film is usually also popular). For stacked rows on one screen each movie should show up once, in the
 * first row that has it: the sections keep their order and only later repeats are dropped.
 */
fun removeRepeatsAcross(sections: List<List<Movie>>): List<List<Movie>> = removeRepeatsAcross(sections) { it.id }

/** The same for any kind of item, given how to read its id (shows use it too). */
fun <T> removeRepeatsAcross(sections: List<List<T>>, idOf: (T) -> Int): List<List<T>> {
    val seen = HashSet<Int>()
    return sections.map { items -> items.filter { seen.add(idOf(it)) } }
}
