package com.nemanja.watchlog.domain.recommendation

import com.nemanja.watchlog.domain.model.FavoriteItem
import com.nemanja.watchlog.domain.model.Movie
import com.nemanja.watchlog.domain.model.WatchedEntry
import com.nemanja.watchlog.domain.model.WatchlistItem

internal fun movie(
    id: Int,
    genres: List<Int> = emptyList(),
    tmdbRating: Double = 7.0,
    votes: Int = 1000,
    popularity: Double = 50.0,
    language: String? = "en",
    releaseDate: String? = "2010-05-01"
) = Movie(
    id = id,
    title = "Movie $id",
    originalTitle = "Movie $id",
    overview = "",
    posterPath = "/p$id.jpg",
    backdropPath = null,
    releaseDate = releaseDate,
    voteAverage = tmdbRating,
    voteCount = votes,
    genreIds = genres,
    popularity = popularity,
    originalLanguage = language
)

internal fun watched(movie: Movie, rating: Int?, at: Long = 1_000L, entryId: Long = movie.id.toLong() * 100 + at) =
    WatchedEntry(id = entryId, movie = movie, watchedAt = at, notes = null, rating = rating?.toDouble(), review = null)

internal fun favorite(movie: Movie) = FavoriteItem(movie = movie, addedAt = 0L)

internal fun watchlisted(movie: Movie) = WatchlistItem(movie = movie, addedAt = 0L)

internal fun candidate(movie: Movie, vararg sources: CandidateSource) = Candidate(movie, sources.toSet())
