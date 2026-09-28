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
    val popularity: Double,
    val runtime: Int? = null,
    val originalLanguage: String? = null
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
    val originalLanguage: String?,
    val genres: List<Genre>,
    val voteAverage: Double,
    val voteCount: Int,
    val directors: List<Person>,
    val cast: List<CastMember>,
    val productionCompanies: List<String>,
    val trailerKey: String?,
    val similarMovies: List<Movie>,
    /** The franchise the film belongs to, if any; its other films are fetched separately. */
    val franchise: FranchiseRef? = null,
    /** The budget in US dollars; null when TMDB does not know it. */
    val budget: Long? = null,
    /** Worldwide box office in US dollars; null when TMDB does not know it (or the film is not out yet). */
    val revenue: Long? = null,
    /** The film's age rating in each country that gave it one (ISO 3166-1 code to rating); see [chooseAgeRating]. */
    val ageRatings: Map<String, String> = emptyMap()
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

data class WatchlistItem(
    val movie: Movie,
    val addedAt: Long
)

data class FavoriteItem(
    val movie: Movie,
    val addedAt: Long
)

fun MovieDetails.toMovie(): Movie = Movie(
    id = id,
    title = title,
    originalTitle = originalTitle,
    overview = overview,
    posterPath = posterPath,
    backdropPath = backdropPath,
    releaseDate = releaseDate,
    voteAverage = voteAverage,
    voteCount = voteCount,
    genreIds = genres.map { it.id },
    popularity = 0.0,
    runtime = runtime,
    originalLanguage = originalLanguage
)
