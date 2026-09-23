package com.nemanja.watchlog.domain.model

/** Lightweight movie shape used in lists (search results, popular, trending, ...). */
data class Movie(
    val id: Int,
    val title: String,
    val originalTitle: String,
    val overview: String,
    val posterPath: String?,
    val backdropPath: String?,
    val releaseDate: String?,
    val voteAverage: Double,
    val voteCount: Int,
    val genreIds: List<Int>,
    val popularity: Double
)

data class Genre(val id: Int, val name: String)

data class CastMember(
    val id: Int,
    val name: String,
    val character: String?,
    val profilePath: String?
)

data class MovieDetails(
    val id: Int,
    val title: String,
    val originalTitle: String,
    val overview: String,
    val tagline: String?,
    val posterPath: String?,
    val backdropPath: String?,
    val releaseDate: String?,
    val runtime: Int?,
    val genres: List<Genre>,
    val voteAverage: Double,
    val voteCount: Int,
    val director: String?,
    val cast: List<CastMember>,
    val productionCompanies: List<String>,
    val trailerKey: String?,
    val similarMovies: List<Movie>
)

data class PagedResult<T>(
    val items: List<T>,
    val page: Int,
    val totalPages: Int
)

enum class TrendingTimeWindow(val apiValue: String) {
    DAY("day"),
    WEEK("week")
}
