package com.nemanja.watchlog.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "reviews",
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
data class ReviewEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val watchEntryId: Long,
    val text: String,
    val updatedAt: Long
)
