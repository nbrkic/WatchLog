package com.nemanja.watchlog.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** A ranking the user made: a named, sized, ordered list of titles ("my top 10 movies of all time"). */
@Entity(tableName = "rankings")
data class RankingEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val description: String?,
    /** How many places it has, whether or not all are filled. */
    val size: Int,
    /** A [com.nemanja.watchlog.domain.model.RankingKind] name. */
    val kind: String,
    val createdAt: Long
)

/**
 * One title in a ranking, at [position] (0-based, dense: no gaps). The title, poster and year are copied in, and
 * there is deliberately no foreign key to the movie or show tables: a ranking must not lose entries when the
 * movie cache is wiped (a restore does that) and does not put titles in the cache just by being ranked.
 */
@Entity(
    tableName = "ranking_entries",
    foreignKeys = [
        ForeignKey(
            entity = RankingEntity::class,
            parentColumns = ["id"],
            childColumns = ["rankingId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index("rankingId"),
        Index(value = ["rankingId", "mediaType", "mediaId"], unique = true)
    ]
)
data class RankingEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val rankingId: Long,
    /** A [com.nemanja.watchlog.domain.model.RankedType] name. */
    val mediaType: String,
    val mediaId: Int,
    val title: String,
    val posterPath: String?,
    val year: String?,
    val position: Int,
    val addedAt: Long
)
