package com.nemanja.watchlog.data.backup

import com.nemanja.watchlog.domain.model.BackupSummary
import com.nemanja.watchlog.domain.model.isValidRating
import kotlinx.serialization.json.Json

/** What is wrong with a backup file; the UI maps each one to a message in the user's language. */
enum class BackupProblem {
    INVALID_FILE,
    NOT_WATCHLOG,
    TOO_NEW,
    DUPLICATE_ENTRIES,
    ENTRY_MISSING_MOVIE,
    RATING_OUT_OF_RANGE,
    SAVED_MOVIE_MISSING,
    DUPLICATE_COLLECTIONS,
    COLLECTION_MOVIE_MISSING,
    SAVED_SHOW_MISSING,
    COLLECTION_SHOW_MISSING
}

/** Thrown for anything wrong with a backup file. [problem] is what gets translated for the user. */
class BackupFormatException(val problem: BackupProblem) : Exception(problem.name)

object BackupCodec {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun encode(file: BackupFile): String = json.encodeToString(BackupFile.serializer(), file)

    /**
     * Decodes and fully validates a backup before anyone touches the database, so a bad file can
     * never leave the user with half-restored or deleted data.
     */
    fun decode(text: String): BackupFile {
        val file = try {
            json.decodeFromString(BackupFile.serializer(), text)
        } catch (e: IllegalArgumentException) {
            // kotlinx.serialization's SerializationException is an IllegalArgumentException.
            throw BackupFormatException(BackupProblem.INVALID_FILE)
        }
        validate(file)
        return file
    }

    private fun validate(file: BackupFile) {
        if (file.app != BACKUP_APP_NAME) throw BackupFormatException(BackupProblem.NOT_WATCHLOG)
        if (file.formatVersion > BACKUP_FORMAT_VERSION) throw BackupFormatException(BackupProblem.TOO_NEW)
        if (file.formatVersion < 1) throw BackupFormatException(BackupProblem.INVALID_FILE)

        val movieIds = file.movies.mapTo(HashSet()) { it.tmdbId }

        val entryIds = HashSet<Long>()
        file.watchEntries.forEach { entry ->
            if (!entryIds.add(entry.id)) throw BackupFormatException(BackupProblem.DUPLICATE_ENTRIES)
            if (entry.movieId !in movieIds) throw BackupFormatException(BackupProblem.ENTRY_MISSING_MOVIE)
            entry.rating?.let {
                if (!isValidRating(it.value)) throw BackupFormatException(BackupProblem.RATING_OUT_OF_RANGE)
            }
        }

        (file.watchlist + file.favorites).forEach {
            if (it.movieId !in movieIds) throw BackupFormatException(BackupProblem.SAVED_MOVIE_MISSING)
        }

        val collectionIds = HashSet<Long>()
        file.collections.forEach { collection ->
            if (!collectionIds.add(collection.id)) throw BackupFormatException(BackupProblem.DUPLICATE_COLLECTIONS)
            collection.movies.forEach {
                if (it.movieId !in movieIds) throw BackupFormatException(BackupProblem.COLLECTION_MOVIE_MISSING)
            }
        }

        val showIds = file.shows.mapTo(HashSet()) { it.tmdbId }
        (file.showWatchlist + file.showFavorites).forEach {
            if (it.showId !in showIds) throw BackupFormatException(BackupProblem.SAVED_SHOW_MISSING)
        }
        file.episodeWatches.forEach {
            if (it.showId !in showIds) throw BackupFormatException(BackupProblem.SAVED_SHOW_MISSING)
        }
        file.showNotes.forEach { note ->
            if (note.showId !in showIds) throw BackupFormatException(BackupProblem.SAVED_SHOW_MISSING)
            note.rating?.let { if (!isValidRating(it)) throw BackupFormatException(BackupProblem.RATING_OUT_OF_RANGE) }
        }
        file.collections.forEach { collection ->
            collection.shows.forEach {
                if (it.showId !in showIds) throw BackupFormatException(BackupProblem.COLLECTION_SHOW_MISSING)
            }
        }
    }
}

fun BackupFile.summary() = BackupSummary(
    movies = movies.size,
    watchEntries = watchEntries.size,
    watchlist = watchlist.size,
    favorites = favorites.size,
    collections = collections.size,
    shows = shows.size,
    episodes = episodeWatches.size
)
