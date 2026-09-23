package com.nemanja.watchlog.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Optional detailed timing for a watch entry (start/end timestamps), used to
 * compute total watch time. A WatchEntry can exist without a session when the
 * user just marks a movie watched without logging session times.
 */
@Entity(
    tableName = "watch_sessions",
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
data class WatchSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val watchEntryId: Long,
    val startAt: Long?,
    val endAt: Long?
)
