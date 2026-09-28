package com.nemanja.watchlog.data.remote

import com.nemanja.watchlog.data.remote.dto.CollectionDetailsDto
import com.nemanja.watchlog.data.remote.dto.GenreDto
import com.nemanja.watchlog.data.remote.dto.MovieDetailsDto
import com.nemanja.watchlog.data.remote.dto.MovieDto
import com.nemanja.watchlog.data.remote.dto.PagedResponseDto
import com.nemanja.watchlog.domain.model.CastMember
import com.nemanja.watchlog.domain.model.Franchise
import com.nemanja.watchlog.domain.model.FranchiseRef
import com.nemanja.watchlog.domain.model.Genre
import com.nemanja.watchlog.domain.model.Movie
import com.nemanja.watchlog.domain.model.MovieDetails
import com.nemanja.watchlog.domain.model.PagedResult
import com.nemanja.watchlog.domain.model.Person

fun MovieDto.toDomain(): Movie = Movie(
    id = id,
    title = title,
    originalTitle = originalTitle ?: title,
    overview = overview.orEmpty(),
    posterPath = posterPath,
    backdropPath = backdropPath,
    releaseDate = releaseDate,
    voteAverage = voteAverage,
    voteCount = voteCount,
    genreIds = genreIds,
    popularity = popularity,
    originalLanguage = originalLanguage
)

fun GenreDto.toDomain(): Genre = Genre(id = id, name = name)

fun <T, R> PagedResponseDto<T>.toDomain(mapItem: (T) -> R): PagedResult<R> = PagedResult(
    items = results.map(mapItem),
    page = page,
    totalPages = totalPages
)

fun MovieDetailsDto.toDomain(): MovieDetails {
    val directors = credits?.crew.orEmpty()
        .filter { it.job == "Director" }
        .distinctBy { it.id }
        .map { Person(id = it.id, name = it.name) }
    val cast = credits?.cast
        ?.sortedBy { it.order }
        ?.distinctBy { it.id }
        ?.take(15)
        ?.map { CastMember(id = it.id, name = it.name, character = it.character, profilePath = it.profilePath) }
        .orEmpty()
    val trailerKey = videos?.results
        ?.firstOrNull { it.site == "YouTube" && it.type == "Trailer" && it.official }
        ?.key
        ?: videos?.results?.firstOrNull { it.site == "YouTube" && it.type == "Trailer" }?.key

    return MovieDetails(
        id = id,
        title = title,
        originalTitle = originalTitle ?: title,
        overview = overview.orEmpty(),
        tagline = tagline?.takeIf { it.isNotBlank() },
        posterPath = posterPath,
        backdropPath = backdropPath,
        releaseDate = releaseDate,
        runtime = runtime,
        originalLanguage = originalLanguage,
        genres = genres.map { it.toDomain() },
        voteAverage = voteAverage,
        voteCount = voteCount,
        directors = directors,
        cast = cast,
        productionCompanies = productionCompanies.map { it.name },
        trailerKey = trailerKey,
        similarMovies = similar?.results.orEmpty().distinctBy { it.id }.map { it.toDomain() },
        franchise = belongsToCollection?.let { FranchiseRef(id = it.id, name = it.name) },
        budget = budget.takeIf { it > 0 },
        revenue = revenue.takeIf { it > 0 },
        ageRatings = releaseDates.toAgeRatings()
    )
}

fun CollectionDetailsDto.toDomain(): Franchise = Franchise(id = id, name = name, parts = parts.map { it.toDomain() })
