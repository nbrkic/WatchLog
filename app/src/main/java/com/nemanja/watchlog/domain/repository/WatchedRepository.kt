package com.nemanja.watchlog.domain.repository

import com.nemanja.watchlog.domain.model.Movie
import com.nemanja.watchlog.domain.model.WatchedEntry
import kotlinx.coroutines.flow.Flow

interface WatchedRepository {
    fun observeHistory(): Flow<List<WatchedEntry>>

    /** Logs a new watch (or rewatch) with optional rating/review/notes recorded at the same time. */
    suspend fun addWatchEntry(
        movie: Movie,
        watchedAt: Long,
        rating: Int? = null,
        review: String? = null,
        notes: String? = null
    )

    suspend fun updateRating(watchEntryId: Long, value: Int?)
    suspend fun updateReview(watchEntryId: Long, text: String?)
    suspend fun deleteWatchEntry(watchEntryId: Long)
}
