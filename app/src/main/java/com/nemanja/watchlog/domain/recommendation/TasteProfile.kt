package com.nemanja.watchlog.domain.recommendation

import com.nemanja.watchlog.domain.model.FavoriteItem
import com.nemanja.watchlog.domain.model.Movie
import com.nemanja.watchlog.domain.model.WatchedEntry
import com.nemanja.watchlog.domain.model.WatchlistItem
import kotlin.math.abs
import kotlin.math.min

/**
 * What the user's own data says about their taste. Scores are signed: positive = leans toward,
 * negative = leans away (e.g. a genre they keep rating 2/10).
 */
data class TasteProfile(
    val genreScores: Map<Int, Double>,
    val languageScores: Map<String, Double>,
    val decadeScores: Map<Int, Double>,
    val likedAverageTmdbRating: Double?,
    val favoriteGenreSets: List<Set<Int>>,
    val seeds: List<Seed>,
    val excludedMovieIds: Set<Int>,
    val signalCount: Int
) {
    val isMeaningful: Boolean get() = signalCount >= MIN_SIGNALS

    fun topGenreIds(limit: Int): List<Int> =
        genreScores.entries.filter { it.value > 0 }.sortedByDescending { it.value }.take(limit).map { it.key }

    fun topLanguage(): String? =
        languageScores.entries.filter { it.value > 0 }.maxByOrNull { it.value }?.key

    companion object {
        const val MIN_SIGNALS = 3
    }
}

object TasteProfileBuilder {
    private const val UNRATED_WATCH_AFFINITY = 0.25
    private const val REWATCH_BONUS = 0.15
    private const val MAX_REWATCH_BONUS = 0.45
    private const val FAVORITE_BONUS = 0.75
    private const val WATCHLIST_INTEREST = 0.3
    private const val LIKED_THRESHOLD = 0.3
    private const val SEED_MIN_AFFINITY = 0.5
    private const val MAX_SEEDS = 3

    private class MovieSignal(val movie: Movie, var affinity: Double, val rating: Int?)

    fun build(
        watched: List<WatchedEntry>,
        favorites: List<FavoriteItem>,
        watchlist: List<WatchlistItem>
    ): TasteProfile {
        val signals = LinkedHashMap<Int, MovieSignal>()

        watched.groupBy { it.movie.id }.forEach { (id, entries) ->
            val latestRating = entries.filter { it.rating != null }.maxByOrNull { it.watchedAt }?.rating
            // 10 -> +1.0, 5.5 -> 0, 1 -> -1.0. Unrated watches are a mild positive: they chose to watch it.
            val base = if (latestRating != null) (latestRating - 5.5) / 4.5 else UNRATED_WATCH_AFFINITY
            val rewatch = min((entries.size - 1) * REWATCH_BONUS, MAX_REWATCH_BONUS)
            signals[id] = MovieSignal(entries.first().movie, base + rewatch, latestRating)
        }
        favorites.forEach { favorite ->
            val existing = signals[favorite.movie.id]
            if (existing != null) existing.affinity += FAVORITE_BONUS
            else signals[favorite.movie.id] = MovieSignal(favorite.movie, FAVORITE_BONUS, null)
        }
        watchlist.forEach { item ->
            if (item.movie.id !in signals) signals[item.movie.id] = MovieSignal(item.movie, WATCHLIST_INTEREST, null)
        }

        val genreScores = HashMap<Int, Double>()
        val languageScores = HashMap<String, Double>()
        val decadeScores = HashMap<Int, Double>()
        val likedTmdbRatings = mutableListOf<Double>()

        signals.values.forEach { signal ->
            val movie = signal.movie
            if (movie.genreIds.isNotEmpty()) {
                // A multi-genre movie spreads its affinity instead of counting fully toward each genre.
                val share = signal.affinity / movie.genreIds.size
                movie.genreIds.forEach { genreScores.add(it, share) }
            }
            movie.originalLanguage?.let { languageScores.add(it, signal.affinity) }
            decadeOf(movie.releaseDate)?.let { decadeScores.add(it, signal.affinity) }
            if (signal.affinity > LIKED_THRESHOLD && movie.voteAverage > 0) likedTmdbRatings += movie.voteAverage
        }

        val seeds = signals.values
            .filter { it.affinity >= SEED_MIN_AFFINITY }
            .sortedByDescending { it.affinity }
            .take(MAX_SEEDS)
            .map { Seed(it.movie.id, it.movie.title, it.rating, it.affinity.coerceAtMost(1.0)) }

        return TasteProfile(
            genreScores = genreScores,
            languageScores = languageScores,
            decadeScores = decadeScores,
            likedAverageTmdbRating = likedTmdbRatings.takeIf { it.isNotEmpty() }?.average(),
            favoriteGenreSets = favorites.map { it.movie.genreIds.toSet() }.filter { it.isNotEmpty() },
            seeds = seeds,
            excludedMovieIds = signals.keys.toSet(),
            signalCount = signals.values.count { abs(it.affinity) > 1e-9 }
        )
    }
}

internal fun decadeOf(releaseDate: String?): Int? =
    releaseDate?.take(4)?.toIntOrNull()?.takeIf { it >= 1880 }?.let { it / 10 * 10 }

private fun <K> MutableMap<K, Double>.add(key: K, value: Double) {
    this[key] = (this[key] ?: 0.0) + value
}
