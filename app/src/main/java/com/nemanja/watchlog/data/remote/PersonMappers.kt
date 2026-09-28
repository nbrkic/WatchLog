package com.nemanja.watchlog.data.remote

import com.nemanja.watchlog.data.remote.dto.PersonDetailsDto
import com.nemanja.watchlog.data.remote.dto.PersonMovieCreditDto
import com.nemanja.watchlog.data.remote.dto.PersonTvCreditDto
import com.nemanja.watchlog.domain.model.Movie
import com.nemanja.watchlog.domain.model.MovieCredit
import com.nemanja.watchlog.domain.model.PersonDetails
import com.nemanja.watchlog.domain.model.ShowCredit
import com.nemanja.watchlog.domain.model.TvShow
import com.nemanja.watchlog.domain.model.mergeMovieCredits
import com.nemanja.watchlog.domain.model.mergeShowCredits

private fun PersonMovieCreditDto.toMovie(): Movie = Movie(
    id = id,
    title = title,
    originalTitle = originalTitle ?: title,
    overview = overview.orEmpty(),
    posterPath = posterPath,
    backdropPath = backdropPath,
    releaseDate = releaseDate?.takeIf { it.isNotBlank() },
    voteAverage = voteAverage,
    voteCount = voteCount,
    genreIds = genreIds,
    popularity = popularity,
    originalLanguage = originalLanguage
)

private fun PersonTvCreditDto.toShow(): TvShow = TvShow(
    id = id,
    name = name,
    originalName = originalName ?: name,
    overview = overview.orEmpty(),
    posterPath = posterPath,
    backdropPath = backdropPath,
    firstAirDate = firstAirDate?.takeIf { it.isNotBlank() },
    voteAverage = voteAverage,
    voteCount = voteCount,
    genreIds = genreIds,
    popularity = popularity,
    originalLanguage = originalLanguage
)

fun PersonDetailsDto.toDomain(): PersonDetails = PersonDetails(
    id = id,
    name = name,
    profilePath = profilePath,
    birthday = birthday?.takeIf { it.isNotBlank() },
    deathday = deathday?.takeIf { it.isNotBlank() },
    placeOfBirth = placeOfBirth?.takeIf { it.isNotBlank() },
    movieCredits = mergeMovieCredits(movieCredits?.cast.orEmpty().map { MovieCredit(it.toMovie(), it.character) }),
    showCredits = mergeShowCredits(tvCredits?.cast.orEmpty().map { ShowCredit(it.toShow(), it.character) }),
    directedMovies = mergeMovieCredits(
        movieCredits?.crew.orEmpty().filter { it.job == "Director" }.map { MovieCredit(it.toMovie(), character = null) }
    )
)
