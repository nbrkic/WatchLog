package com.nemanja.watchlog.domain.repository

import com.nemanja.watchlog.domain.model.EpisodeRef
import com.nemanja.watchlog.domain.model.EpisodeWatch
import com.nemanja.watchlog.domain.model.EpisodeWatches
import com.nemanja.watchlog.domain.model.TvFavoriteItem
import com.nemanja.watchlog.domain.model.TvLibraryItem
import com.nemanja.watchlog.domain.model.TvShow
import com.nemanja.watchlog.domain.model.TvShowDetails
import com.nemanja.watchlog.domain.model.TvShowNote
import com.nemanja.watchlog.domain.model.TvWatchlistItem
import kotlinx.coroutines.flow.Flow

interface TvWatchlistRepository {
    fun observeWatchlist(): Flow<List<TvWatchlistItem>>
    fun observeIsInWatchlist(showId: Int): Flow<Boolean>
    suspend fun addToWatchlist(show: TvShow)
    suspend fun removeFromWatchlist(showId: Int)
}

interface TvFavoriteRepository {
    fun observeFavorites(): Flow<List<TvFavoriteItem>>
    fun observeIsFavorite(showId: Int): Flow<Boolean>
    suspend fun addFavorite(show: TvShow)
    suspend fun removeFavorite(showId: Int)
}

/** Which episodes of which shows were watched, and the user's rating and review of a show. */
interface TvProgressRepository {
    /** The watched episodes of one show: those with a date (and when, epoch millis) and the legacy ones without. */
    fun observeWatchedEpisodes(showId: Int): Flow<EpisodeWatches>

    /** Every show with at least one watched episode, most recently watched first. */
    fun observeLibrary(): Flow<List<TvLibraryItem>>

    /** Every watched episode of every show, with its show and the moment it was watched; feeds the day view. */
    fun observeEpisodeWatches(): Flow<List<EpisodeWatch>>

    /** When each watched episode was marked, epoch millis; feeds the streak. */
    fun observeWatchTimes(): Flow<List<Long>>

    fun observeNote(showId: Int): Flow<TvShowNote?>

    /** Brings a kept show's cached season structure up to date when its details load; does nothing for other shows. */
    suspend fun refreshCache(details: TvShowDetails)

    /**
     * Marks [episodes] watched (now) or not, in one transaction. Watching anything takes the show off the
     * watchlist. An episode that is already marked keeps its original date. With [legacy] the episodes are marked as
     * watched a while ago, with no date (they do not count toward the streak); ignored when unmarking.
     */
    suspend fun setEpisodesWatched(
        details: TvShowDetails,
        episodes: Collection<EpisodeRef>,
        watched: Boolean,
        legacy: Boolean = false
    )

    /** Marks one episode watched at [watchedAt], or moves the date of one that already is. Takes the show off the watchlist. */
    suspend fun setEpisodeWatchedAt(details: TvShowDetails, episode: EpisodeRef, watchedAt: Long)

    /** Saves the user's rating and review; with neither, the note is removed. */
    suspend fun saveNote(details: TvShowDetails, rating: Double?, review: String?)
}
