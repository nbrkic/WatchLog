package com.nemanja.watchlog.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** A show on one of the user's collections; the counterpart of [CollectionMovieEntity], so a collection can hold both. */
@Entity(
    tableName = "collection_shows",
    foreignKeys = [
        ForeignKey(
            entity = CollectionEntity::class,
            parentColumns = ["id"],
            childColumns = ["collectionId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = TvShowEntity::class,
            parentColumns = ["tmdbId"],
            childColumns = ["showId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["collectionId", "showId"], unique = true),
        Index("showId")
    ]
)
data class CollectionShowEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val collectionId: Long,
    val showId: Int,
    val addedAt: Long
)
