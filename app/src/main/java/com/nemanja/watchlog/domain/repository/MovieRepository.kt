package com.nemanja.watchlog.domain.repository

import com.nemanja.watchlog.domain.model.DiscoverFilters
import com.nemanja.watchlog.domain.model.Genre
import com.nemanja.watchlog.domain.model.Movie
import com.nemanja.watchlog.domain.model.MovieDetails
import com.nemanja.watchlog.domain.model.PagedResult
import com.nemanja.watchlog.domain.model.TrendingTimeWindow

/** TMDB-backed movie discovery and metadata. Never persists the full catalog locally. */
interface MovieRepository {
    suspend fun searchMovies(query: String, page: Int = 1): Result<PagedResult<Movie>>
    suspend fun getMovieDetails(movieId: Int): Result<MovieDetails>
    suspend fun getPopularMovies(page: Int = 1): Result<PagedResult<Movie>>
    suspend fun getTopRatedMovies(page: Int = 1): Result<PagedResult<Movie>>
    suspend fun getUpcomingMovies(page: Int = 1): Result<PagedResult<Movie>>
    suspend fun getNowPlayingMovies(page: Int = 1): Result<PagedResult<Movie>>
    suspend fun getTrendingMovies(timeWindow: TrendingTimeWindow, page: Int = 1): Result<PagedResult<Movie>>
    suspend fun discoverMovies(filters: DiscoverFilters, page: Int = 1): Result<PagedResult<Movie>>
    suspend fun getGenres(): Result<List<Genre>>
}
