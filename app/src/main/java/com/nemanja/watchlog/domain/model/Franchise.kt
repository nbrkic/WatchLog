package com.nemanja.watchlog.domain.model

/** The franchise TMDB says a movie belongs to (TMDB calls it a "collection"); just enough to fetch the rest of it. */
data class FranchiseRef(val id: Int, val name: String)

/** A franchise with all its films, in whatever order TMDB lists them. */
data class Franchise(val id: Int, val name: String, val parts: List<Movie>)

/** One film of a franchise; [isCurrent] marks the film whose details are open. */
data class FranchiseEntry(val movie: Movie, val isCurrent: Boolean)

/**
 * The films of a franchise in the order they came out. TMDB has no story order (Star Wars' prequels are released
 * after the originals), so release date is the one honest ordering: what comes before the open film is what was
 * released earlier, what comes after is what was released later.
 */
data class FranchiseTimeline(val name: String, val entries: List<FranchiseEntry>) {
    /** How many of the franchise's films the user has watched (the open one included). */
    fun watchedCount(watchedMovieIds: Set<Int>): Int = entries.count { it.movie.id in watchedMovieIds }
}

/** Films without a known date (announced, not scheduled) come last; the id keeps two films of one day in a fixed order. */
private fun Movie.releaseOrderKey(): Long = parseReleaseDate(releaseDate)?.toEpochDay() ?: Long.MAX_VALUE

/**
 * The franchise as a timeline around [currentMovieId], or null when there is nothing to show: a franchise that
 * holds only the open film has no prequels or sequels.
 */
fun Franchise.timeline(currentMovieId: Int): FranchiseTimeline? {
    val ordered = parts.distinctBy { it.id }.sortedWith(compareBy<Movie>({ it.releaseOrderKey() }, { it.id }))
    if (ordered.none { it.id != currentMovieId }) return null
    return FranchiseTimeline(name, ordered.map { FranchiseEntry(movie = it, isCurrent = it.id == currentMovieId) })
}
