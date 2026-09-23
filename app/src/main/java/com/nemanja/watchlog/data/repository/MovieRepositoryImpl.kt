package com.nemanja.watchlog.data.repository

import com.nemanja.watchlog.data.remote.TmdbApiService
import com.nemanja.watchlog.data.remote.toDomain
import com.nemanja.watchlog.domain.model.Genre
import com.nemanja.watchlog.domain.model.Movie
import com.nemanja.watchlog.domain.model.MovieDetails
import com.nemanja.watchlog.domain.model.PagedResult
import com.nemanja.watchlog.domain.model.TrendingTimeWindow
import com.nemanja.watchlog.domain.repository.MovieRepository
import javax.inject.Inject

class MovieRepositoryImpl @Inject constructor(
    private val api: TmdbApiService
) : MovieRepository {

    override suspend fun searchMovies(query: String, page: Int): Result<PagedResult<Movie>> =
        runCatching { api.searchMovies(query = query, page = page).toDomain { it.toDomain() } }

    override suspend fun getMovieDetails(movieId: Int): Result<MovieDetails> =
        runCatching { api.getMovieDetails(movieId).toDomain() }

    override suspend fun getPopularMovies(page: Int): Result<PagedResult<Movie>> =
        runCatching { api.getPopularMovies(page).toDomain { it.toDomain() } }

    override suspend fun getTopRatedMovies(page: Int): Result<PagedResult<Movie>> =
        runCatching { api.getTopRatedMovies(page).toDomain { it.toDomain() } }

    override suspend fun getUpcomingMovies(page: Int): Result<PagedResult<Movie>> =
        runCatching { api.getUpcomingMovies(page).toDomain { it.toDomain() } }

    override suspend fun getNowPlayingMovies(page: Int): Result<PagedResult<Movie>> =
        runCatching { api.getNowPlayingMovies(page).toDomain { it.toDomain() } }

    override suspend fun getTrendingMovies(
        timeWindow: TrendingTimeWindow,
        page: Int
    ): Result<PagedResult<Movie>> =
        runCatching { api.getTrendingMovies(timeWindow.apiValue, page).toDomain { it.toDomain() } }

    override suspend fun getGenres(): Result<List<Genre>> =
        runCatching { api.getGenres().genres.map { it.toDomain() } }
}
