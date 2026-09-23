package com.nemanja.watchlog.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey

/**
 * A director or top-billed actor of a movie the user has kept. Derived cache data: it is refilled from
 * TMDB when missing, so it is not part of the backup file. Removed together with its movie (cascade).
 */
@Entity(
    tableName = "movie_people",
    primaryKeys = ["movieId", "personId", "role"],
    foreignKeys = [
        ForeignKey(
            entity = MovieEntity::class,
            parentColumns = ["tmdbId"],
            childColumns = ["movieId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class MoviePersonEntity(
    val movieId: Int,
    val personId: Int,
    val name: String,
    /** [com.nemanja.watchlog.domain.model.PersonRole] name. */
    val role: String,
    val billingOrder: Int
)
