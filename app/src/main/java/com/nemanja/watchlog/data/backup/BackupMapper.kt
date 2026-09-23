package com.nemanja.watchlog.data.backup

import com.nemanja.watchlog.data.local.entity.CollectionEntity
import com.nemanja.watchlog.data.local.entity.CollectionMovieEntity
import com.nemanja.watchlog.data.local.entity.FavoriteEntity
import com.nemanja.watchlog.data.local.entity.MovieEntity
import com.nemanja.watchlog.data.local.entity.RatingEntity
import com.nemanja.watchlog.data.local.entity.ReviewEntity
import com.nemanja.watchlog.data.local.entity.WatchEntryEntity
import com.nemanja.watchlog.data.local.entity.WatchSessionEntity
import com.nemanja.watchlog.data.local.entity.WatchlistEntryEntity

/** Every personal-data table, as Room entities — the seam between the database and the backup file. */
data class BackupSnapshot(
    val movies: List<MovieEntity>,
    val watchEntries: List<WatchEntryEntity>,
    val ratings: List<RatingEntity>,
    val reviews: List<ReviewEntity>,
    val sessions: List<WatchSessionEntity>,
    val watchlist: List<WatchlistEntryEntity>,
    val favorites: List<FavoriteEntity>,
    val collections: List<CollectionEntity>,
    val collectionMovies: List<CollectionMovieEntity>
)

fun BackupSnapshot.toBackupFile(exportedAt: Long): BackupFile {
    val ratingsByEntry = ratings.associateBy { it.watchEntryId }
    val reviewsByEntry = reviews.associateBy { it.watchEntryId }
    val sessionsByEntry = sessions.associateBy { it.watchEntryId }
    val moviesByCollection = collectionMovies.groupBy { it.collectionId }

    return BackupFile(
        exportedAt = exportedAt,
        movies = movies.map {
            BackupMovie(
                tmdbId = it.tmdbId,
                title = it.title,
                posterPath = it.posterPath,
                backdropPath = it.backdropPath,
                releaseDate = it.releaseDate,
                voteAverage = it.voteAverage,
                genreIds = it.genreIds,
                cachedAt = it.cachedAt,
                runtime = it.runtime,
                originalLanguage = it.originalLanguage
            )
        },
        watchEntries = watchEntries.map { entry ->
            BackupWatchEntry(
                id = entry.id,
                movieId = entry.movieId,
                watchedAt = entry.watchedAt,
                notes = entry.notes,
                createdAt = entry.createdAt,
                rating = ratingsByEntry[entry.id]?.let { BackupRating(it.value, it.updatedAt) },
                review = reviewsByEntry[entry.id]?.let { BackupReview(it.text, it.updatedAt) },
                session = sessionsByEntry[entry.id]?.let { BackupSession(it.startAt, it.endAt) }
            )
        },
        watchlist = watchlist.map { BackupSavedMovie(it.movieId, it.addedAt) },
        favorites = favorites.map { BackupSavedMovie(it.movieId, it.addedAt) },
        collections = collections.map { collection ->
            BackupCollection(
                id = collection.id,
                name = collection.name,
                description = collection.description,
                createdAt = collection.createdAt,
                movies = moviesByCollection[collection.id].orEmpty().map { BackupSavedMovie(it.movieId, it.addedAt) }
            )
        }
    )
}

/**
 * Watch entries and collections keep their original ids (other rows point at them); every other
 * row gets a fresh generated id on insert, so those ids are left at 0.
 */
fun BackupFile.toSnapshot(): BackupSnapshot = BackupSnapshot(
    movies = movies.map {
        MovieEntity(
            tmdbId = it.tmdbId,
            title = it.title,
            posterPath = it.posterPath,
            backdropPath = it.backdropPath,
            releaseDate = it.releaseDate,
            voteAverage = it.voteAverage,
            genreIds = it.genreIds,
            cachedAt = it.cachedAt,
            runtime = it.runtime,
            originalLanguage = it.originalLanguage
        )
    },
    watchEntries = watchEntries.map {
        WatchEntryEntity(id = it.id, movieId = it.movieId, watchedAt = it.watchedAt, notes = it.notes, createdAt = it.createdAt)
    },
    ratings = watchEntries.mapNotNull { entry ->
        entry.rating?.let { RatingEntity(watchEntryId = entry.id, value = it.value, updatedAt = it.updatedAt) }
    },
    reviews = watchEntries.mapNotNull { entry ->
        entry.review?.let { ReviewEntity(watchEntryId = entry.id, text = it.text, updatedAt = it.updatedAt) }
    },
    sessions = watchEntries.mapNotNull { entry ->
        entry.session?.let { WatchSessionEntity(watchEntryId = entry.id, startAt = it.startAt, endAt = it.endAt) }
    },
    watchlist = watchlist.map { WatchlistEntryEntity(movieId = it.movieId, addedAt = it.addedAt) },
    favorites = favorites.map { FavoriteEntity(movieId = it.movieId, addedAt = it.addedAt) },
    collections = collections.map {
        CollectionEntity(id = it.id, name = it.name, description = it.description, createdAt = it.createdAt)
    },
    collectionMovies = collections.flatMap { collection ->
        collection.movies.map { CollectionMovieEntity(collectionId = collection.id, movieId = it.movieId, addedAt = it.addedAt) }
    }
)
