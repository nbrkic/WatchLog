package com.nemanja.watchlog.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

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
    val createdAt: Long
)
