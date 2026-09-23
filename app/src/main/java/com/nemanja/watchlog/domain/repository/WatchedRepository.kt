package com.nemanja.watchlog.domain.repository

import com.nemanja.watchlog.domain.model.Movie
import com.nemanja.watchlog.domain.model.WatchEntryDraft
import com.nemanja.watchlog.domain.model.WatchedEntry
import kotlinx.coroutines.flow.Flow

interface WatchedRepository {
    fun observeHistory(): Flow<List<WatchedEntry>>

    /** Every time the user watched this one movie, newest first. */
    fun observeEntriesForMovie(movieId: Int): Flow<List<WatchedEntry>>

    /**
     * Logs a new watch (or rewatch) together with its rating, review and optional session, and takes the
     * movie off the watchlist — all in one transaction.
     */
    suspend fun addWatchEntry(movie: Movie, draft: WatchEntryDraft)

    /** Rewrites date, rating, review and session of an existing watch in one transaction. */
    suspend fun updateWatchEntry(watchEntryId: Long, draft: WatchEntryDraft)

    suspend fun deleteWatchEntry(watchEntryId: Long)
}
