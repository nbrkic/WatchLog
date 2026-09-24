package com.nemanja.watchlog.domain.repository

import com.nemanja.watchlog.domain.model.DiscoverFilters
import com.nemanja.watchlog.domain.model.Genre
import com.nemanja.watchlog.domain.model.PagedResult
import com.nemanja.watchlog.domain.model.TrendingTimeWindow
import com.nemanja.watchlog.domain.model.TvCategory
import com.nemanja.watchlog.domain.model.TvEpisode
import com.nemanja.watchlog.domain.model.TvShow
import com.nemanja.watchlog.domain.model.TvShowDetails

/** TMDB-backed show discovery and metadata. Like movies, the catalog is never stored locally. */
interface TvRepository {
    suspend fun searchShows(query: String, page: Int = 1): Result<PagedResult<TvShow>>
    suspend fun getShowDetails(showId: Int): Result<TvShowDetails>

    /** Every episode of one season, in order. */
    suspend fun getSeason(showId: Int, seasonNumber: Int): Result<List<TvEpisode>>

    /** One page of any of the public lists that have a "see all" screen. */
    suspend fun getCategoryPage(category: TvCategory, page: Int = 1): Result<PagedResult<TvShow>>
    suspend fun getTrendingShows(timeWindow: TrendingTimeWindow, page: Int = 1): Result<PagedResult<TvShow>>
    suspend fun getPopularShows(page: Int = 1): Result<PagedResult<TvShow>>
    suspend fun getTopRatedShows(page: Int = 1): Result<PagedResult<TvShow>>

    /** Shows that premiered in the last few months, most popular first. */
    suspend fun getNewShows(page: Int = 1): Result<PagedResult<TvShow>>

    /** Shows that premiere in the coming months, most anticipated first. */
    suspend fun getUpcomingShows(page: Int = 1): Result<PagedResult<TvShow>>

    /** Runtime and release-status filters do not apply to shows and are ignored. */
    suspend fun discoverShows(filters: DiscoverFilters, page: Int = 1): Result<PagedResult<TvShow>>

    suspend fun getGenres(): Result<List<Genre>>
}
