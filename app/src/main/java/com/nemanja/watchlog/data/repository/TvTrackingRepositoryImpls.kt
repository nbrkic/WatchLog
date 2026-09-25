package com.nemanja.watchlog.data.repository

import androidx.room.withTransaction
import com.nemanja.watchlog.data.local.WatchLogDatabase
import com.nemanja.watchlog.data.local.dao.TvFavoriteDao
import com.nemanja.watchlog.data.local.dao.TvProgressDao
import com.nemanja.watchlog.data.local.dao.TvShowDao
import com.nemanja.watchlog.data.local.dao.TvShowNoteDao
import com.nemanja.watchlog.data.local.dao.TvWatchlistDao
import com.nemanja.watchlog.data.local.entity.LEGACY_WATCHED_AT
import com.nemanja.watchlog.data.local.entity.TvEpisodeWatchEntity
import com.nemanja.watchlog.data.local.entity.TvFavoriteEntity
import com.nemanja.watchlog.data.local.entity.TvShowNoteEntity
import com.nemanja.watchlog.data.local.entity.TvWatchlistEntity
import com.nemanja.watchlog.data.local.structure
import com.nemanja.watchlog.data.local.toDomain
import com.nemanja.watchlog.data.local.toEntity
import com.nemanja.watchlog.domain.model.EpisodeRef
import com.nemanja.watchlog.domain.model.EpisodeWatch
import com.nemanja.watchlog.domain.model.EpisodeWatches
import com.nemanja.watchlog.domain.model.TvFavoriteItem
import com.nemanja.watchlog.domain.model.TvLibraryItem
import com.nemanja.watchlog.domain.model.TvShow
import com.nemanja.watchlog.domain.model.TvShowDetails
import com.nemanja.watchlog.domain.model.TvShowNote
import com.nemanja.watchlog.domain.model.TvWatchlistItem
import com.nemanja.watchlog.domain.repository.TvFavoriteRepository
import com.nemanja.watchlog.domain.repository.TvProgressRepository
import com.nemanja.watchlog.domain.repository.TvWatchlistRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class TvWatchlistRepositoryImpl @Inject constructor(
    private val watchlistDao: TvWatchlistDao,
    private val showDao: TvShowDao
) : TvWatchlistRepository {

    override fun observeWatchlist(): Flow<List<TvWatchlistItem>> =
        watchlistDao.observeAllWithShows().map { entries ->
            entries.map { TvWatchlistItem(show = it.show.toDomain(), addedAt = it.entry.addedAt) }
        }

    override fun observeIsInWatchlist(showId: Int): Flow<Boolean> = watchlistDao.observeIsInWatchlist(showId)

    override suspend fun addToWatchlist(show: TvShow) {
        showDao.upsert(show.toEntity())
        watchlistDao.insert(TvWatchlistEntity(showId = show.id, addedAt = System.currentTimeMillis()))
    }

    override suspend fun removeFromWatchlist(showId: Int) {
        watchlistDao.deleteByShowId(showId)
    }
}

class TvFavoriteRepositoryImpl @Inject constructor(
    private val favoriteDao: TvFavoriteDao,
    private val showDao: TvShowDao
) : TvFavoriteRepository {

    override fun observeFavorites(): Flow<List<TvFavoriteItem>> =
        favoriteDao.observeAllWithShows().map { entries ->
            entries.map { TvFavoriteItem(show = it.show.toDomain(), addedAt = it.entry.addedAt) }
        }

    override fun observeIsFavorite(showId: Int): Flow<Boolean> = favoriteDao.observeIsFavorite(showId)

    override suspend fun addFavorite(show: TvShow) {
        showDao.upsert(show.toEntity())
        favoriteDao.insert(TvFavoriteEntity(showId = show.id, addedAt = System.currentTimeMillis()))
    }

    override suspend fun removeFavorite(showId: Int) {
        favoriteDao.deleteByShowId(showId)
    }
}

class TvProgressRepositoryImpl @Inject constructor(
    private val database: WatchLogDatabase,
    private val showDao: TvShowDao,
    private val progressDao: TvProgressDao,
    private val noteDao: TvShowNoteDao,
    private val watchlistDao: TvWatchlistDao
) : TvProgressRepository {

    override fun observeWatchedEpisodes(showId: Int): Flow<EpisodeWatches> =
        progressDao.observeForShow(showId).map { rows ->
            EpisodeWatches(
                dated = rows.filter { !it.isLegacy }.associate { EpisodeRef(it.seasonNumber, it.episodeNumber) to it.watchedAt },
                legacy = rows.filter { it.isLegacy }.mapTo(HashSet()) { EpisodeRef(it.seasonNumber, it.episodeNumber) }
            )
        }

    override fun observeLibrary(): Flow<List<TvLibraryItem>> =
        combine(showDao.observeStartedShows(), progressDao.observeAll(), noteDao.observeAll()) { shows, watches, notes ->
            val watchesByShow = watches.groupBy { it.showId }
            val notesByShow = notes.associateBy { it.showId }
            shows.map { show ->
                val rows = watchesByShow[show.tmdbId].orEmpty()
                TvLibraryItem(
                    show = show.toDomain(),
                    structure = show.structure(),
                    watched = rows.mapTo(HashSet()) { EpisodeRef(it.seasonNumber, it.episodeNumber) },
                    // A legacy watch is watched (it counts for progress) but has no moment to be "last".
                    lastWatchedAt = rows.filter { !it.isLegacy }.maxOfOrNull { it.watchedAt } ?: 0L,
                    note = notesByShow[show.tmdbId]?.let { TvShowNote(it.rating, it.review) },
                    episodeRuntime = show.episodeRuntime
                )
            }.sortedByDescending { it.lastWatchedAt }
        }

    override fun observeEpisodeWatches(): Flow<List<EpisodeWatch>> =
        combine(showDao.observeStartedShows(), progressDao.observeAll()) { shows, rows ->
            val showsById = shows.associateBy { it.tmdbId }
            // Legacy watches have no date, so no day or month has them.
            rows.filter { !it.isLegacy }.mapNotNull { row ->
                showsById[row.showId]?.let {
                    EpisodeWatch(it.toDomain(), EpisodeRef(row.seasonNumber, row.episodeNumber), row.watchedAt, it.episodeRuntime)
                }
            }
        }

    override fun observeWatchTimes(): Flow<List<Long>> = progressDao.observeWatchTimes()

    override fun observeNote(showId: Int): Flow<TvShowNote?> =
        noteDao.observe(showId).map { note -> note?.let { TvShowNote(it.rating, it.review) } }

    override suspend fun refreshCache(details: TvShowDetails) {
        if (showDao.exists(details.id)) showDao.upsert(details.toEntity())
    }

    override suspend fun setEpisodesWatched(
        details: TvShowDetails,
        episodes: Collection<EpisodeRef>,
        watched: Boolean,
        legacy: Boolean
    ) {
        if (episodes.isEmpty()) return
        database.withTransaction {
            showDao.upsert(details.toEntity())
            if (watched) {
                val now = System.currentTimeMillis()
                progressDao.insertAll(
                    episodes.map {
                        TvEpisodeWatchEntity(
                            details.id, it.season, it.episode,
                            watchedAt = if (legacy) LEGACY_WATCHED_AT else now,
                            isLegacy = legacy
                        )
                    }
                )
                watchlistDao.deleteByShowId(details.id)
            } else {
                episodes.forEach { progressDao.delete(details.id, it.season, it.episode) }
            }
        }
    }

    override suspend fun setEpisodeWatchedAt(details: TvShowDetails, episode: EpisodeRef, watchedAt: Long) {
        database.withTransaction {
            showDao.upsert(details.toEntity())
            progressDao.upsert(TvEpisodeWatchEntity(details.id, episode.season, episode.episode, watchedAt))
            watchlistDao.deleteByShowId(details.id)
        }
    }

    override suspend fun saveNote(details: TvShowDetails, rating: Double?, review: String?) {
        val cleanedReview = review?.trim()?.takeIf { it.isNotEmpty() }
        database.withTransaction {
            showDao.upsert(details.toEntity())
            if (rating == null && cleanedReview == null) {
                noteDao.delete(details.id)
            } else {
                noteDao.upsert(
                    TvShowNoteEntity(showId = details.id, rating = rating, review = cleanedReview, updatedAt = System.currentTimeMillis())
                )
            }
        }
    }
}
