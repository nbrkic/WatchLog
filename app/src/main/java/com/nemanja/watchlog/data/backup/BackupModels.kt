package com.nemanja.watchlog.data.backup

import kotlinx.serialization.Serializable

const val BACKUP_APP_NAME = "WatchLog"
const val BACKUP_FORMAT_VERSION = 1

/**
 * On-disk backup format. Ratings, reviews and watch sessions are nested inside their watch entry
 * (they are 1:1 with it), and collection membership inside its collection, so the file has no
 * dangling foreign keys of its own. Defaults let older/newer files that omit fields still decode.
 */
@Serializable
data class BackupFile(
    val app: String = BACKUP_APP_NAME,
    val formatVersion: Int = BACKUP_FORMAT_VERSION,
    val exportedAt: Long,
    val movies: List<BackupMovie> = emptyList(),
    val watchEntries: List<BackupWatchEntry> = emptyList(),
    val watchlist: List<BackupSavedMovie> = emptyList(),
    val favorites: List<BackupSavedMovie> = emptyList(),
    val collections: List<BackupCollection> = emptyList()
)

@Serializable
data class BackupMovie(
    val tmdbId: Int,
    val title: String,
    val posterPath: String? = null,
    val backdropPath: String? = null,
    val releaseDate: String? = null,
    val voteAverage: Double = 0.0,
    val genreIds: List<Int> = emptyList(),
    val cachedAt: Long = 0,
    val runtime: Int? = null,
    val originalLanguage: String? = null
)

@Serializable
data class BackupWatchEntry(
    val id: Long,
    val movieId: Int,
    val watchedAt: Long,
    val notes: String? = null,
    val createdAt: Long,
    val rating: BackupRating? = null,
    val review: BackupReview? = null,
    val session: BackupSession? = null
)

@Serializable
data class BackupRating(val value: Int, val updatedAt: Long)

@Serializable
data class BackupReview(val text: String, val updatedAt: Long)

@Serializable
data class BackupSession(val startAt: Long? = null, val endAt: Long? = null)

@Serializable
data class BackupSavedMovie(val movieId: Int, val addedAt: Long)

@Serializable
data class BackupCollection(
    val id: Long,
    val name: String,
    val description: String? = null,
    val createdAt: Long,
    val movies: List<BackupSavedMovie> = emptyList()
)
