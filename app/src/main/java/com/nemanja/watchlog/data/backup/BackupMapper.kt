package com.nemanja.watchlog.data.backup

import com.nemanja.watchlog.data.local.entity.CollectionEntity
import com.nemanja.watchlog.data.local.entity.CollectionMovieEntity
import com.nemanja.watchlog.data.local.entity.CollectionShowEntity
import com.nemanja.watchlog.data.local.entity.FavoriteEntity
import com.nemanja.watchlog.data.local.entity.MovieEntity
import com.nemanja.watchlog.data.local.entity.RankingEntity
import com.nemanja.watchlog.data.local.entity.RankingEntryEntity
import com.nemanja.watchlog.data.local.entity.RatingEntity
import com.nemanja.watchlog.data.local.entity.ReviewEntity
import com.nemanja.watchlog.data.local.entity.TvEpisodeWatchEntity
import com.nemanja.watchlog.data.local.entity.TvFavoriteEntity
import com.nemanja.watchlog.data.local.entity.TvShowEntity
import com.nemanja.watchlog.data.local.entity.TvShowNoteEntity
import com.nemanja.watchlog.data.local.entity.TvWatchlistEntity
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
    val collectionMovies: List<CollectionMovieEntity>,
    val shows: List<TvShowEntity> = emptyList(),
    val showWatchlist: List<TvWatchlistEntity> = emptyList(),
    val showFavorites: List<TvFavoriteEntity> = emptyList(),
    val episodeWatches: List<TvEpisodeWatchEntity> = emptyList(),
    val showNotes: List<TvShowNoteEntity> = emptyList(),
    val collectionShows: List<CollectionShowEntity> = emptyList(),
    val rankings: List<RankingEntity> = emptyList(),
    val rankingEntries: List<RankingEntryEntity> = emptyList()
)

fun BackupSnapshot.toBackupFile(exportedAt: Long): BackupFile {
    val ratingsByEntry = ratings.associateBy { it.watchEntryId }
    val reviewsByEntry = reviews.associateBy { it.watchEntryId }
    val sessionsByEntry = sessions.associateBy { it.watchEntryId }
    val moviesByCollection = collectionMovies.groupBy { it.collectionId }
    val showsByCollection = collectionShows.groupBy { it.collectionId }
    val entriesByRanking = rankingEntries.groupBy { it.rankingId }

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
                session = sessionsByEntry[entry.id]?.let { BackupSession(it.startAt, it.endAt) },
                legacy = entry.isLegacy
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
                movies = moviesByCollection[collection.id].orEmpty().map { BackupSavedMovie(it.movieId, it.addedAt) },
                shows = showsByCollection[collection.id].orEmpty().map { BackupSavedShow(it.showId, it.addedAt) }
            )
        },
        shows = shows.map {
            BackupShow(
                tmdbId = it.tmdbId,
                name = it.name,
                posterPath = it.posterPath,
                backdropPath = it.backdropPath,
                firstAirDate = it.firstAirDate,
                voteAverage = it.voteAverage,
                genreIds = it.genreIds,
                cachedAt = it.cachedAt,
                originalLanguage = it.originalLanguage,
                episodeRuntime = it.episodeRuntime,
                seasonCounts = it.seasonCounts,
                lastAiredSeason = it.lastAiredSeason,
                lastAiredEpisode = it.lastAiredEpisode
            )
        },
        showWatchlist = showWatchlist.map { BackupSavedShow(it.showId, it.addedAt) },
        showFavorites = showFavorites.map { BackupSavedShow(it.showId, it.addedAt) },
        episodeWatches = episodeWatches.map { BackupEpisodeWatch(it.showId, it.seasonNumber, it.episodeNumber, it.watchedAt, it.isLegacy) },
        showNotes = showNotes.map { BackupShowNote(it.showId, it.rating, it.review, it.updatedAt) },
        rankings = rankings.map { ranking ->
            BackupRanking(
                id = ranking.id,
                name = ranking.name,
                description = ranking.description,
                size = ranking.size,
                kind = ranking.kind,
                createdAt = ranking.createdAt,
                entries = entriesByRanking[ranking.id].orEmpty().sortedBy { it.position }.map {
                    BackupRankingEntry(it.mediaType, it.mediaId, it.title, it.posterPath, it.year, it.position, it.addedAt)
                }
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
        WatchEntryEntity(
            id = it.id, movieId = it.movieId, watchedAt = it.watchedAt, notes = it.notes, createdAt = it.createdAt,
            isLegacy = it.legacy
        )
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
    },
    shows = shows.map {
        TvShowEntity(
            tmdbId = it.tmdbId,
            name = it.name,
            posterPath = it.posterPath,
            backdropPath = it.backdropPath,
            firstAirDate = it.firstAirDate,
            voteAverage = it.voteAverage,
            genreIds = it.genreIds,
            cachedAt = it.cachedAt,
            originalLanguage = it.originalLanguage,
            episodeRuntime = it.episodeRuntime,
            seasonCounts = it.seasonCounts,
            lastAiredSeason = it.lastAiredSeason,
            lastAiredEpisode = it.lastAiredEpisode
        )
    },
    showWatchlist = showWatchlist.map { TvWatchlistEntity(showId = it.showId, addedAt = it.addedAt) },
    showFavorites = showFavorites.map { TvFavoriteEntity(showId = it.showId, addedAt = it.addedAt) },
    episodeWatches = episodeWatches.map { TvEpisodeWatchEntity(it.showId, it.seasonNumber, it.episodeNumber, it.watchedAt, it.legacy) },
    showNotes = showNotes.map { TvShowNoteEntity(showId = it.showId, rating = it.rating, review = it.review, updatedAt = it.updatedAt) },
    collectionShows = collections.flatMap { collection ->
        collection.shows.map { CollectionShowEntity(collectionId = collection.id, showId = it.showId, addedAt = it.addedAt) }
    },
    rankings = rankings.map {
        RankingEntity(id = it.id, name = it.name, description = it.description, size = it.size, kind = it.kind, createdAt = it.createdAt)
    },
    rankingEntries = rankings.flatMap { ranking ->
        ranking.entries.map {
            RankingEntryEntity(
                rankingId = ranking.id, mediaType = it.mediaType, mediaId = it.mediaId, title = it.title,
                posterPath = it.posterPath, year = it.year, position = it.position, addedAt = it.addedAt
            )
        }
    }
)
