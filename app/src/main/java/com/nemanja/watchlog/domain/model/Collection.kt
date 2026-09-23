package com.nemanja.watchlog.domain.model

data class Collection(
    val id: Long,
    val name: String,
    val description: String?,
    val createdAt: Long,
    val movieCount: Int
)

data class CollectionWithMovies(
    val collection: Collection,
    val movies: List<Movie>
)
