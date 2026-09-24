package com.nemanja.watchlog.data.repository

import com.nemanja.watchlog.data.remote.TmdbApiService
import com.nemanja.watchlog.data.remote.apiCall
import com.nemanja.watchlog.data.remote.toDomain
import com.nemanja.watchlog.domain.model.DiscoverFilters
import com.nemanja.watchlog.domain.model.DiscoverSort
import com.nemanja.watchlog.domain.model.Genre
import com.nemanja.watchlog.domain.model.PagedResult
import com.nemanja.watchlog.domain.model.TrendingTimeWindow
import com.nemanja.watchlog.domain.model.TvCategory
import com.nemanja.watchlog.domain.model.TvEpisode
import com.nemanja.watchlog.domain.model.TvShow
import com.nemanja.watchlog.domain.model.TvShowDetails
import com.nemanja.watchlog.domain.model.UPCOMING_WINDOW_DAYS
import com.nemanja.watchlog.domain.repository.TvRepository
import java.time.LocalDate
import javax.inject.Inject

/** Shows have far fewer votes than films: below this a TMDB average is still just a handful of opinions. */
private const val MIN_VOTES_FOR_RATING_FILTERS = 100

/** "New" means premiered within this many days. */
private const val NEW_WINDOW_DAYS = 90L

class TvRepositoryImpl @Inject constructor(
    private val api: TmdbApiService
) : TvRepository {

    override suspend fun searchShows(query: String, page: Int): Result<PagedResult<TvShow>> =
        apiCall { api.searchShows(query = query, page = page).toDomain { it.toDomain() } }

    override suspend fun getShowDetails(showId: Int): Result<TvShowDetails> =
        apiCall { api.getShowDetails(showId).toDomain() }

    override suspend fun getSeason(showId: Int, seasonNumber: Int): Result<List<TvEpisode>> =
        apiCall { api.getSeason(showId, seasonNumber).episodes.map { it.toDomain() }.sortedBy { it.episodeNumber } }

    override suspend fun getCategoryPage(category: TvCategory, page: Int): Result<PagedResult<TvShow>> = when (category) {
        TvCategory.TRENDING_DAY -> getTrendingShows(TrendingTimeWindow.DAY, page)
        TvCategory.TRENDING_WEEK -> getTrendingShows(TrendingTimeWindow.WEEK, page)
        TvCategory.POPULAR -> getPopularShows(page)
        TvCategory.TOP_RATED -> getTopRatedShows(page)
        TvCategory.NEW -> getNewShows(page)
        TvCategory.UPCOMING -> getUpcomingShows(page)
    }

    override suspend fun getTrendingShows(timeWindow: TrendingTimeWindow, page: Int): Result<PagedResult<TvShow>> =
        apiCall { api.getTrendingShows(timeWindow.apiValue, page).toDomain { it.toDomain() } }

    override suspend fun getPopularShows(page: Int): Result<PagedResult<TvShow>> =
        apiCall { api.getPopularShows(page).toDomain { it.toDomain() } }

    override suspend fun getTopRatedShows(page: Int): Result<PagedResult<TvShow>> =
        apiCall { api.getTopRatedShows(page).toDomain { it.toDomain() } }

    override suspend fun getNewShows(page: Int): Result<PagedResult<TvShow>> =
        apiCall {
            val today = LocalDate.now()
            api.discoverShows(
                page = page,
                sortBy = DiscoverSort.POPULARITY.apiValue,
                airedFrom = today.minusDays(NEW_WINDOW_DAYS).toString(),
                airedBefore = today.toString()
            ).toDomain { it.toDomain() }.withoutPosterless()
        }

    override suspend fun getUpcomingShows(page: Int): Result<PagedResult<TvShow>> =
        apiCall {
            val today = LocalDate.now()
            api.discoverShows(
                page = page,
                sortBy = DiscoverSort.POPULARITY.apiValue,
                airedFrom = today.plusDays(1).toString(),
                airedBefore = today.plusDays(UPCOMING_WINDOW_DAYS).toString()
            ).toDomain { it.toDomain() }.withoutPosterless()
        }

    override suspend fun discoverShows(filters: DiscoverFilters, page: Int): Result<PagedResult<TvShow>> =
        apiCall {
            val needsVoteFloor = filters.minRating != null || filters.sort == DiscoverSort.RATING
            api.discoverShows(
                page = page,
                withGenres = filters.genreIds.takeIf { it.isNotEmpty() }?.joinToString(","),
                firstAirYear = filters.year,
                sortBy = when (filters.sort) {
                    DiscoverSort.POPULARITY -> "popularity.desc"
                    DiscoverSort.RATING -> "vote_average.desc"
                    DiscoverSort.RELEASE_DATE -> "first_air_date.desc"
                },
                minRating = filters.minRating?.toDouble(),
                originalLanguage = filters.originalLanguage,
                minVotes = if (needsVoteFloor) MIN_VOTES_FOR_RATING_FILTERS else null,
                // Sorting by air date would otherwise start with shows that have not premiered yet.
                airedBefore = if (filters.sort == DiscoverSort.RELEASE_DATE) LocalDate.now().toString() else null
            ).toDomain { it.toDomain() }
        }

    override suspend fun getGenres(): Result<List<Genre>> =
        apiCall { api.getShowGenres().genres.map { it.toDomain() } }

    /** Placeholder entries with no poster would show as blank cards in a carousel. */
    private fun PagedResult<TvShow>.withoutPosterless() = copy(items = items.filter { it.posterPath != null })
}
