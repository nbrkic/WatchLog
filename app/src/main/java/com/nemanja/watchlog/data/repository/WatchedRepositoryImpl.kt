package com.nemanja.watchlog.data.repository

import androidx.room.withTransaction
import com.nemanja.watchlog.data.local.WatchLogDatabase
import com.nemanja.watchlog.data.local.dao.MovieDao
import com.nemanja.watchlog.data.local.dao.RatingDao
import com.nemanja.watchlog.data.local.dao.ReviewDao
import com.nemanja.watchlog.data.local.dao.WatchEntryDao
import com.nemanja.watchlog.data.local.dao.WatchEntryWithDetails
import com.nemanja.watchlog.data.local.entity.RatingEntity
import com.nemanja.watchlog.data.local.entity.ReviewEntity
import com.nemanja.watchlog.data.local.entity.WatchEntryEntity
import com.nemanja.watchlog.data.local.toDomain
import com.nemanja.watchlog.data.local.toEntity
import com.nemanja.watchlog.domain.model.Movie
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
    private val reviewDao: ReviewDao
) : WatchedRepository {

    override fun observeHistory(): Flow<List<WatchedEntry>> =
        watchEntryDao.observeAllWithDetails().map { list -> list.map { it.toDomain() } }

    override suspend fun addWatchEntry(
        movie: Movie,
        watchedAt: Long,
        rating: Int?,
        review: String?,
        notes: String?
    ) {
        database.withTransaction {
            movieDao.upsert(movie.toEntity())
            val now = System.currentTimeMillis()
            val watchEntryId = watchEntryDao.insert(
                WatchEntryEntity(movieId = movie.id, watchedAt = watchedAt, notes = notes, createdAt = now)
            )
            if (rating != null) {
                ratingDao.upsert(RatingEntity(watchEntryId = watchEntryId, value = rating, updatedAt = now))
            }
            if (!review.isNullOrBlank()) {
                reviewDao.upsert(ReviewEntity(watchEntryId = watchEntryId, text = review, updatedAt = now))
            }
        }
    }

    override suspend fun updateRating(watchEntryId: Long, value: Int?) {
        if (value == null) {
            ratingDao.deleteForWatchEntry(watchEntryId)
        } else {
            ratingDao.upsert(RatingEntity(watchEntryId = watchEntryId, value = value, updatedAt = System.currentTimeMillis()))
        }
    }

    override suspend fun updateReview(watchEntryId: Long, text: String?) {
        if (text.isNullOrBlank()) {
            reviewDao.deleteForWatchEntry(watchEntryId)
        } else {
            reviewDao.upsert(ReviewEntity(watchEntryId = watchEntryId, text = text, updatedAt = System.currentTimeMillis()))
        }
    }

    override suspend fun deleteWatchEntry(watchEntryId: Long) {
        watchEntryDao.deleteById(watchEntryId)
    }
}

private fun WatchEntryWithDetails.toDomain(): WatchedEntry = WatchedEntry(
    id = entry.id,
    movie = movie.toDomain(),
    watchedAt = entry.watchedAt,
    notes = entry.notes,
    rating = rating?.value,
    review = review?.text
)
