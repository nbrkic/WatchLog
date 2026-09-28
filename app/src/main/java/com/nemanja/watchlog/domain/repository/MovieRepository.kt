package com.nemanja.watchlog.domain.repository

import com.nemanja.watchlog.domain.model.DiscoverFilters
import com.nemanja.watchlog.domain.model.Franchise
import com.nemanja.watchlog.domain.model.Genre
import com.nemanja.watchlog.domain.model.Movie
import com.nemanja.watchlog.domain.model.MovieCategory
import com.nemanja.watchlog.domain.model.MovieDetails
import com.nemanja.watchlog.domain.model.PagedResult
import com.nemanja.watchlog.domain.model.PersonRole
import com.nemanja.watchlog.domain.model.TrendingTimeWindow

/** TMDB-backed movie discovery and metadata. Never persists the full catalog locally. */
interface MovieRepository {
    suspend fun searchMovies(query: String, page: Int = 1): Result<PagedResult<Movie>>
    suspend fun getMovieDetails(movieId: Int): Result<MovieDetails>

    /** Every film of a franchise (what [MovieDetails.franchise] points at). */
    suspend fun getFranchise(franchiseId: Int): Result<Franchise>
    suspend fun getPopularMovies(page: Int = 1): Result<PagedResult<Movie>>
    suspend fun getTopRatedMovies(page: Int = 1): Result<PagedResult<Movie>>
    /** One page of any of the public lists that have a "see all" screen. */
    suspend fun getCategoryPage(category: MovieCategory, page: Int = 1): Result<PagedResult<Movie>>

    /** Films that have not been released yet (by the date shown in the app), soonest first. */
    suspend fun getUpcomingMovies(page: Int = 1): Result<PagedResult<Movie>>
    suspend fun getNowPlayingMovies(page: Int = 1): Result<PagedResult<Movie>>
    suspend fun getTrendingMovies(timeWindow: TrendingTimeWindow, page: Int = 1): Result<PagedResult<Movie>>
    suspend fun discoverMovies(filters: DiscoverFilters, page: Int = 1): Result<PagedResult<Movie>>
    /**
     * The person's best-rated films (with enough votes to mean something). A director query matches any
     * crew job on TMDB (writer, producer, ...), so treat it as "films this filmmaker worked on".
     */
    suspend fun discoverByPerson(personId: Int, role: PersonRole): Result<PagedResult<Movie>>

    suspend fun getGenres(): Result<List<Genre>>
}
