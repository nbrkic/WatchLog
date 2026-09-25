package com.nemanja.watchlog.data.backup

import kotlinx.serialization.Serializable

const val BACKUP_APP_NAME = "WatchLog"
/**
 * 1 = movies only. 2 = adds shows (with their watchlist, favorites, watched episodes, notes and collection
 * membership). A version-1 file says nothing about shows, so restoring one leaves the shows alone.
 * 3 = ratings are half-point decimals (8.5); older files hold whole numbers, which read as the same ratings.
 * 4 = watches can be legacy (watched a while ago, no date): a `legacy` flag on watch entries and episode watches.
 * 5 = the user's rankings, with their entries. A file older than that says nothing about rankings, so restoring
 * one leaves the rankings alone.
 */
const val BACKUP_FORMAT_VERSION = 5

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
    val collections: List<BackupCollection> = emptyList(),
    val shows: List<BackupShow> = emptyList(),
    val showWatchlist: List<BackupSavedShow> = emptyList(),
    val showFavorites: List<BackupSavedShow> = emptyList(),
    val episodeWatches: List<BackupEpisodeWatch> = emptyList(),
    val showNotes: List<BackupShowNote> = emptyList(),
    val rankings: List<BackupRanking> = emptyList()
) {
    /** False for files made before shows existed: they must not wipe the shows on this device. */
    val includesShows: Boolean get() = formatVersion >= 2

    /** False for files made before rankings existed: they must not wipe the rankings on this device. */
    val includesRankings: Boolean get() = formatVersion >= 5
}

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
    val session: BackupSession? = null,
    /** Watched a while ago, date unknown; [watchedAt] is then meaningless. */
    val legacy: Boolean = false
)

@Serializable
data class BackupRating(val value: Double, val updatedAt: Long)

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
    val movies: List<BackupSavedMovie> = emptyList(),
    val shows: List<BackupSavedShow> = emptyList()
)

@Serializable
data class BackupShow(
    val tmdbId: Int,
    val name: String,
    val posterPath: String? = null,
    val backdropPath: String? = null,
    val firstAirDate: String? = null,
    val voteAverage: Double = 0.0,
    val genreIds: List<Int> = emptyList(),
    val cachedAt: Long = 0,
    val originalLanguage: String? = null,
    val episodeRuntime: Int? = null,
    val seasonCounts: String? = null,
    val lastAiredSeason: Int? = null,
    val lastAiredEpisode: Int? = null
)

@Serializable
data class BackupSavedShow(val showId: Int, val addedAt: Long)

@Serializable
data class BackupEpisodeWatch(
    val showId: Int,
    val seasonNumber: Int,
    val episodeNumber: Int,
    val watchedAt: Long,
    val legacy: Boolean = false
)

@Serializable
data class BackupShowNote(val showId: Int, val rating: Double? = null, val review: String? = null, val updatedAt: Long = 0)


@Serializable
data class BackupRanking(
    val id: Long,
    val name: String,
    val description: String? = null,
    val size: Int,
    val kind: String = "MIXED",
    val createdAt: Long = 0,
    val entries: List<BackupRankingEntry> = emptyList()
)

@Serializable
data class BackupRankingEntry(
    val mediaType: String,
    val mediaId: Int,
    val title: String,
    val posterPath: String? = null,
    val year: String? = null,
    val position: Int,
    val addedAt: Long = 0
)
