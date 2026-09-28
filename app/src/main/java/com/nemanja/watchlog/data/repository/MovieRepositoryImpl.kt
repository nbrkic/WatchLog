package com.nemanja.watchlog.data.repository

import com.nemanja.watchlog.data.remote.TmdbApiService
import com.nemanja.watchlog.data.remote.apiCall
import com.nemanja.watchlog.data.remote.toDomain
import com.nemanja.watchlog.domain.model.DiscoverFilters
import com.nemanja.watchlog.domain.model.DiscoverSort
import com.nemanja.watchlog.domain.model.Franchise
import com.nemanja.watchlog.domain.model.Genre
import com.nemanja.watchlog.domain.model.Movie
import com.nemanja.watchlog.domain.model.MovieCategory
import com.nemanja.watchlog.domain.model.MovieDetails
import com.nemanja.watchlog.domain.model.PagedResult
import com.nemanja.watchlog.domain.model.PersonRole
import com.nemanja.watchlog.domain.model.TrendingTimeWindow
import com.nemanja.watchlog.domain.model.apiSort
import com.nemanja.watchlog.domain.model.releaseWindow
import com.nemanja.watchlog.domain.model.upcomingRange
import com.nemanja.watchlog.domain.repository.MovieRepository
import java.time.LocalDate
import javax.inject.Inject

/** Below this many votes a TMDB average rating is noise (a 10.0 from three voters). */
private const val MIN_VOTES_FOR_RATING_FILTERS = 200

class MovieRepositoryImpl @Inject constructor(
    private val api: TmdbApiService
) : MovieRepository {

    override suspend fun searchMovies(query: String, page: Int): Result<PagedResult<Movie>> =
        apiCall { api.searchMovies(query = query, page = page).toDomain { it.toDomain() } }

    override suspend fun getMovieDetails(movieId: Int): Result<MovieDetails> =
        apiCall { api.getMovieDetails(movieId).toDomain() }

    override suspend fun getFranchise(franchiseId: Int): Result<Franchise> =
        apiCall { api.getCollection(franchiseId).toDomain() }

    override suspend fun getPopularMovies(page: Int): Result<PagedResult<Movie>> =
        apiCall { api.getPopularMovies(page).toDomain { it.toDomain() } }

    override suspend fun getTopRatedMovies(page: Int): Result<PagedResult<Movie>> =
        apiCall { api.getTopRatedMovies(page).toDomain { it.toDomain() } }

    override suspend fun getCategoryPage(category: MovieCategory, page: Int): Result<PagedResult<Movie>> = when (category) {
        MovieCategory.TRENDING_DAY -> getTrendingMovies(TrendingTimeWindow.DAY, page)
        MovieCategory.TRENDING_WEEK -> getTrendingMovies(TrendingTimeWindow.WEEK, page)
        MovieCategory.POPULAR -> getPopularMovies(page)
        MovieCategory.TOP_RATED -> getTopRatedMovies(page)
        MovieCategory.NOW_PLAYING -> getNowPlayingMovies(page)
        MovieCategory.UPCOMING -> getUpcomingMovies(page)
    }

    override suspend fun getUpcomingMovies(page: Int): Result<PagedResult<Movie>> =
        apiCall {
            // TMDB's own /movie/upcoming filters by regional release dates, so it also returns films that
            // already came out (re-releases, earlier premieres elsewhere). Filter on the date we display instead.
            val range = upcomingRange(LocalDate.now())
            val result = api.discoverMovies(
                page = page,
                sortBy = DiscoverSort.POPULARITY.apiValue,
                releasedFrom = range.start.toString(),
                releasedBefore = range.endInclusive.toString()
            ).toDomain { it.toDomain() }
            // The most anticipated films are fetched; they are shown soonest first.
            result.copy(items = result.items.filter { it.posterPath != null }.sortedBy { it.releaseDate })
        }

    override suspend fun getNowPlayingMovies(page: Int): Result<PagedResult<Movie>> =
        apiCall { api.getNowPlayingMovies(page).toDomain { it.toDomain() } }

    override suspend fun getTrendingMovies(
        timeWindow: TrendingTimeWindow,
        page: Int
    ): Result<PagedResult<Movie>> =
        apiCall { api.getTrendingMovies(timeWindow.apiValue, page).toDomain { it.toDomain() } }

    override suspend fun discoverMovies(filters: DiscoverFilters, page: Int): Result<PagedResult<Movie>> =
        apiCall {
            val needsVoteFloor = filters.minRating != null || filters.sort == DiscoverSort.RATING
            val window = filters.releaseWindow(LocalDate.now())
            api.discoverMovies(
                page = page,
                withGenres = filters.genreIds.takeIf { it.isNotEmpty() }?.joinToString(","),
                releaseYear = filters.year,
                sortBy = filters.apiSort,
                minRating = filters.minRating?.toDouble(),
                originalLanguage = filters.originalLanguage,
                minRuntime = filters.minRuntime,
                maxRuntime = filters.maxRuntime,
                minVotes = if (needsVoteFloor) MIN_VOTES_FOR_RATING_FILTERS else null,
                releasedFrom = window.from?.toString(),
                releasedBefore = window.until?.toString()
            ).toDomain { it.toDomain() }
        }

    override suspend fun discoverByPerson(personId: Int, role: PersonRole): Result<PagedResult<Movie>> =
        apiCall {
            api.discoverMovies(
                sortBy = DiscoverSort.RATING.apiValue,
                minVotes = MIN_VOTES_FOR_RATING_FILTERS,
                withCrew = personId.takeIf { role == PersonRole.DIRECTOR },
                withCast = personId.takeIf { role == PersonRole.ACTOR }
            ).toDomain { it.toDomain() }
        }

    override suspend fun getGenres(): Result<List<Genre>> =
        apiCall { api.getGenres().genres.map { it.toDomain() } }
}
