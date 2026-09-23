package com.nemanja.watchlog.data.repository

import androidx.room.withTransaction
import com.nemanja.watchlog.data.backup.BackupCodec
import com.nemanja.watchlog.data.backup.BackupSnapshot
import com.nemanja.watchlog.data.backup.summary
import com.nemanja.watchlog.data.backup.toBackupFile
import com.nemanja.watchlog.data.backup.toSnapshot
import com.nemanja.watchlog.data.local.WatchLogDatabase
import com.nemanja.watchlog.data.local.dao.BackupDao
import com.nemanja.watchlog.domain.model.BackupSummary
import com.nemanja.watchlog.domain.repository.BackupRepository
import javax.inject.Inject

class BackupRepositoryImpl @Inject constructor(
    private val database: WatchLogDatabase,
    private val dao: BackupDao
) : BackupRepository {

    override suspend fun exportJson(): String {
        // One transaction so the file is a consistent point-in-time view, not tables read across writes.
        val snapshot = database.withTransaction {
            BackupSnapshot(
                movies = dao.movies(),
                watchEntries = dao.watchEntries(),
                ratings = dao.ratings(),
                reviews = dao.reviews(),
                sessions = dao.sessions(),
                watchlist = dao.watchlist(),
                favorites = dao.favorites(),
                collections = dao.collections(),
                collectionMovies = dao.collectionMovies()
            )
        }
        return BackupCodec.encode(snapshot.toBackupFile(exportedAt = System.currentTimeMillis()))
    }

    override suspend fun inspect(json: String): Result<BackupSummary> =
        runCatching { BackupCodec.decode(json).summary() }

    override suspend fun restore(json: String): Result<BackupSummary> = runCatching {
        // Decode + validate BEFORE the transaction: a bad file must never reach a delete.
        val file = BackupCodec.decode(json)
        val snapshot = file.toSnapshot()
        database.withTransaction {
            wipe()
            dao.insertMovies(snapshot.movies)
            dao.insertCollections(snapshot.collections)
            dao.insertWatchEntries(snapshot.watchEntries)
            dao.insertRatings(snapshot.ratings)
            dao.insertReviews(snapshot.reviews)
            dao.insertSessions(snapshot.sessions)
            dao.insertWatchlist(snapshot.watchlist)
            dao.insertFavorites(snapshot.favorites)
            dao.insertCollectionMovies(snapshot.collectionMovies)
        }
        file.summary()
    }

    override suspend fun clearAll() {
        database.withTransaction { wipe() }
    }

    private suspend fun wipe() {
        dao.deleteRatings()
        dao.deleteReviews()
        dao.deleteSessions()
        dao.deleteWatchEntries()
        dao.deleteWatchlist()
        dao.deleteFavorites()
        dao.deleteCollectionMovies()
        dao.deleteCollections()
        dao.deleteMovies()
    }
}
