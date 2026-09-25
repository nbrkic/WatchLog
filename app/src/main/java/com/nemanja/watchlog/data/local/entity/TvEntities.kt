package com.nemanja.watchlog.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Lightweight local cache of a TMDB show, the counterpart of [MovieEntity]. Shows live in their own tables
 * because TMDB numbers movies and shows separately: the same id can be both a film and a series.
 *
 * The season structure ([seasonCounts], [lastAiredSeason], [lastAiredEpisode]) is only known once a show's
 * details were opened; it is what lets the library compute progress without asking TMDB again.
 */
@Entity(tableName = "tv_shows")
data class TvShowEntity(
    @PrimaryKey val tmdbId: Int,
    val name: String,
    val posterPath: String?,
    val backdropPath: String?,
    val firstAirDate: String?,
    val voteAverage: Double,
    val genreIds: List<Int>,
    val cachedAt: Long,
    val originalLanguage: String? = null,
    val episodeRuntime: Int? = null,
    /** "1:7,2:13" - regular seasons and their episode counts. */
    val seasonCounts: String? = null,
    val lastAiredSeason: Int? = null,
    val lastAiredEpisode: Int? = null
)

@Entity(
    tableName = "tv_watchlist",
    foreignKeys = [
        ForeignKey(
            entity = TvShowEntity::class,
            parentColumns = ["tmdbId"],
            childColumns = ["showId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("showId", unique = true)]
)
data class TvWatchlistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val showId: Int,
    val addedAt: Long
)

@Entity(
    tableName = "tv_favorites",
    foreignKeys = [
        ForeignKey(
            entity = TvShowEntity::class,
            parentColumns = ["tmdbId"],
            childColumns = ["showId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("showId", unique = true)]
)
data class TvFavoriteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val showId: Int,
    val addedAt: Long
)

/** One row per watched episode; watching it again is not tracked, unwatching just removes the row. */
@Entity(
    tableName = "tv_episode_watches",
    primaryKeys = ["showId", "seasonNumber", "episodeNumber"],
    foreignKeys = [
        ForeignKey(
            entity = TvShowEntity::class,
            parentColumns = ["tmdbId"],
            childColumns = ["showId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class TvEpisodeWatchEntity(
    val showId: Int,
    val seasonNumber: Int,
    val episodeNumber: Int,
    val watchedAt: Long,
    /** Watched a while ago, date unknown; [watchedAt] then holds [LEGACY_WATCHED_AT] and means nothing. */
    @ColumnInfo(defaultValue = "0") val isLegacy: Boolean = false
)

/** The user's own verdict on a show as a whole: a 0.5-10 rating and/or a review, both optional. */
@Entity(
    tableName = "tv_show_notes",
    foreignKeys = [
        ForeignKey(
            entity = TvShowEntity::class,
            parentColumns = ["tmdbId"],
            childColumns = ["showId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class TvShowNoteEntity(
    @PrimaryKey val showId: Int,
    val rating: Double?,
    val review: String?,
    val updatedAt: Long
)
