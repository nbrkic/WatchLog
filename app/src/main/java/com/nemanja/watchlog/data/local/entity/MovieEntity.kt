package com.nemanja.watchlog.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Lightweight local cache of a TMDB movie, just enough to render lists offline.
 * Not a mirror of the TMDB catalog — only movies the user has interacted with
 * (watched, watchlisted, favorited, collected) get a row here.
 */
@Entity(tableName = "movies")
data class MovieEntity(
    @PrimaryKey val tmdbId: Int,
    val title: String,
    val posterPath: String?,
    val backdropPath: String?,
    val releaseDate: String?,
    val voteAverage: Double,
    val genreIds: List<Int>,
    val cachedAt: Long,
    val runtime: Int? = null,
    val originalLanguage: String? = null
)
