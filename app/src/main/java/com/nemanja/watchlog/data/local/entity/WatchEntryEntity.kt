package com.nemanja.watchlog.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * What [WatchEntryEntity.watchedAt] holds for a legacy watch, next to `isLegacy = true`. The column is not
 * nullable (and rebuilding a table other tables cascade from is not worth it), so a legacy watch stores this and
 * everything that reads a date has to look at the flag first - which the domain model does for it.
 */
const val LEGACY_WATCHED_AT = 0L

/**
 * One row per time the user watched a movie. Multiple rows for the same
 * movieId represent rewatches — rewatch count is derived (COUNT), not stored.
 */
@Entity(
    tableName = "watch_entries",
    foreignKeys = [
        ForeignKey(
            entity = MovieEntity::class,
            parentColumns = ["tmdbId"],
            childColumns = ["movieId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("movieId")]
)
data class WatchEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val movieId: Int,
    val watchedAt: Long,
    val notes: String? = null,
    val createdAt: Long,
    /** Watched a while ago, date unknown: in the watched list, but with no date; see [LEGACY_WATCHED_AT]. */
    @ColumnInfo(defaultValue = "0") val isLegacy: Boolean = false
)
