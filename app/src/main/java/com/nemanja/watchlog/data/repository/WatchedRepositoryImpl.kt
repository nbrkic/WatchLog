package com.nemanja.watchlog.data.repository

import androidx.room.withTransaction
import com.nemanja.watchlog.data.local.WatchLogDatabase
import com.nemanja.watchlog.data.local.dao.MovieDao
import com.nemanja.watchlog.data.local.dao.RatingDao
import com.nemanja.watchlog.data.local.dao.ReviewDao
import com.nemanja.watchlog.data.local.dao.WatchEntryDao
import com.nemanja.watchlog.data.local.dao.WatchEntryWithDetails
import com.nemanja.watchlog.data.local.dao.WatchSessionDao
import com.nemanja.watchlog.data.local.dao.WatchlistDao
import com.nemanja.watchlog.data.local.entity.LEGACY_WATCHED_AT
import com.nemanja.watchlog.data.local.entity.RatingEntity
import com.nemanja.watchlog.data.local.entity.ReviewEntity
import com.nemanja.watchlog.data.local.entity.WatchEntryEntity
import com.nemanja.watchlog.data.local.entity.WatchSessionEntity
import com.nemanja.watchlog.data.local.toDomain
import com.nemanja.watchlog.data.local.toEntity
import com.nemanja.watchlog.domain.model.Movie
import com.nemanja.watchlog.domain.model.WatchEntryDraft
import com.nemanja.watchlog.domain.model.WatchSession
import com.nemanja.watchlog.domain.model.WatchedEntry
import com.nemanja.watchlog.domain.repository.WatchedRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class WatchedRepositoryImpl @Inject constructor(
    private val database: WatchLogDatabase,
    private val watchEntryDao: WatchEntryDao,
    private val movieDao: MovieDao,
    private val ratingDao: RatingDao,
    private val reviewDao: ReviewDao,
    private val sessionDao: WatchSessionDao,
    private val watchlistDao: WatchlistDao
) : WatchedRepository {

    override fun observeHistory(): Flow<List<WatchedEntry>> =
        watchEntryDao.observeAllWithDetails().map { list -> list.map { it.toDomain() } }

    override fun observeEntriesForMovie(movieId: Int): Flow<List<WatchedEntry>> =
        watchEntryDao.observeWithDetailsForMovie(movieId).map { list -> list.map { it.toDomain() } }

    override suspend fun addWatchEntry(movie: Movie, draft: WatchEntryDraft) {
        database.withTransaction {
            movieDao.upsert(movie.toEntity())
            val now = System.currentTimeMillis()
            val watchEntryId = watchEntryDao.insert(
                WatchEntryEntity(
                    movieId = movie.id,
                    watchedAt = if (draft.isLegacy) LEGACY_WATCHED_AT else draft.watchedAt(),
                    notes = draft.notes.cleaned(),
                    createdAt = now,
                    isLegacy = draft.isLegacy
                )
            )
            saveDetails(watchEntryId, draft, now)
            watchlistDao.deleteByMovieId(movie.id)
        }
    }

    override suspend fun updateWatchEntry(watchEntryId: Long, draft: WatchEntryDraft) {
        database.withTransaction {
            val existing = watchEntryDao.getById(watchEntryId) ?: return@withTransaction
            // A legacy entry has no time of its own to keep when it is given a date.
            val original = existing.watchedAt.takeUnless { existing.isLegacy }
            val storedAt = if (draft.isLegacy) LEGACY_WATCHED_AT else draft.watchedAt(original = original)
            watchEntryDao.updateWhenAndNotes(watchEntryId, storedAt, draft.notes.cleaned(), draft.isLegacy)
            saveDetails(watchEntryId, draft, System.currentTimeMillis())
        }
    }

    override suspend fun deleteWatchEntry(watchEntryId: Long) {
        watchEntryDao.deleteById(watchEntryId)
    }

    /** Writes or clears rating, review and session so the stored state always matches the form. */
    private suspend fun saveDetails(watchEntryId: Long, draft: WatchEntryDraft, now: Long) {
        if (draft.rating != null) {
            ratingDao.upsert(RatingEntity(watchEntryId = watchEntryId, value = draft.rating, updatedAt = now))
        } else {
            ratingDao.deleteForWatchEntry(watchEntryId)
        }

        if (!draft.review.isNullOrBlank()) {
            reviewDao.upsert(ReviewEntity(watchEntryId = watchEntryId, text = draft.review.trim(), updatedAt = now))
        } else {
            reviewDao.deleteForWatchEntry(watchEntryId)
        }

        val session = draft.session()
        if (session != null) {
            sessionDao.upsert(WatchSessionEntity(watchEntryId = watchEntryId, startAt = session.startAt, endAt = session.endAt))
        } else {
            sessionDao.deleteForWatchEntry(watchEntryId)
        }
    }
}

private fun String?.cleaned(): String? = this?.trim()?.takeIf { it.isNotEmpty() }

private fun WatchEntryWithDetails.toDomain(): WatchedEntry = WatchedEntry(
    id = entry.id,
    movie = movie.toDomain(),
    watchedAt = entry.watchedAt.takeUnless { entry.isLegacy },
    notes = entry.notes,
    rating = rating?.value,
    review = review?.text,
    session = session?.let { WatchSession(startAt = it.startAt, endAt = it.endAt) },
    recordedAt = entry.createdAt
)
