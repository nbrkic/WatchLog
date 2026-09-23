package com.nemanja.watchlog.data.local

import com.nemanja.watchlog.data.local.entity.MovieEntity
import com.nemanja.watchlog.domain.model.Movie

fun Movie.toEntity(cachedAt: Long = System.currentTimeMillis()): MovieEntity = MovieEntity(
    tmdbId = id,
    title = title,
    posterPath = posterPath,
    backdropPath = backdropPath,
    releaseDate = releaseDate,
    voteAverage = voteAverage,
    genreIds = genreIds,
    cachedAt = cachedAt,
    runtime = runtime,
    originalLanguage = originalLanguage
)

/** Reconstructs a Movie from the lightweight cache. Fields the cache doesn't keep (overview, vote count, popularity) come back empty/zero — fine for list rendering, the source of truth for full detail is always TMDB. */
fun MovieEntity.toDomain(): Movie = Movie(
    id = tmdbId,
    title = title,
    originalTitle = title,
    overview = "",
    posterPath = posterPath,
    backdropPath = backdropPath,
    releaseDate = releaseDate,
    voteAverage = voteAverage,
    voteCount = 0,
    genreIds = genreIds,
    popularity = 0.0,
    runtime = runtime,
    originalLanguage = originalLanguage
)
