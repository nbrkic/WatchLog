package com.nemanja.watchlog.domain.model

data class Collection(
    val id: Long,
    val name: String,
    val description: String?,
    val createdAt: Long,
    val movieCount: Int,
    val showCount: Int = 0
) {
    val itemCount: Int get() = movieCount + showCount
}

/** A collection with everything on it: movies and shows sit on the same shelf. */
data class CollectionWithMovies(
    val collection: Collection,
    val movies: List<Movie>,
    val shows: List<TvShow> = emptyList()
)
