package com.nemanja.watchlog.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Personal rating (0.5-10 in half points), tied to a specific watch entry so rewatches can be
 * rated independently and rating trends over time can use the watch date.
 * Always kept separate from TMDB's own rating.
 */
@Entity(
    tableName = "ratings",
    foreignKeys = [
        ForeignKey(
            entity = WatchEntryEntity::class,
            parentColumns = ["id"],
            childColumns = ["watchEntryId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("watchEntryId", unique = true)]
)
data class RatingEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val watchEntryId: Long,
    val value: Double,
    val updatedAt: Long
)
