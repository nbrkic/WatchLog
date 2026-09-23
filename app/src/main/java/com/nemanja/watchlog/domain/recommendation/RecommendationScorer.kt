package com.nemanja.watchlog.domain.recommendation

import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.min

/**
 * Deterministic, local scoring: no network, no randomness, no AI — the same inputs always produce
 * the same ranking. Every component is normalized to roughly [-1, 1] / [0, 1] and blended with
 * fixed weights that sum to 1.
 */
object RecommendationScorer {
    private const val W_GENRE = 0.22
    private const val W_SIMILAR = 0.18
    private const val W_FAVORITES = 0.09
    private const val W_RATING_SIMILARITY = 0.09
    private const val W_QUALITY = 0.09
    private const val W_LANGUAGE = 0.08
    private const val W_ERA = 0.04
    private const val W_POPULARITY = 0.07
    private const val W_DIRECTOR = 0.08
    private const val W_ACTOR = 0.06

    /**
     * Person affinity that counts as a full match. One loved movie (10/10) is 1.0, so a single film is
     * enough to trust a director; an actor has to recur (or be loved *and* favorited).
     */
    private const val DIRECTOR_FULL_AFFINITY = 1.0
    private const val ACTOR_FULL_AFFINITY = 2.0
    private const val PERSON_REASON_THRESHOLD = 0.3

    /** TMDB averages from fewer votes than this are progressively discounted. */
    private const val CONFIDENT_VOTE_COUNT = 100.0
    private const val MAX_REASONS = 2

    fun score(
        candidates: List<Candidate>,
        profile: TasteProfile,
        genreNames: Map<Int, String>
    ): List<Recommendation> {
        val pool = candidates.filter { it.movie.id !in profile.excludedMovieIds }
        if (pool.isEmpty()) return emptyList()

        val maxPopularity = pool.maxOf { it.movie.popularity }.coerceAtLeast(1.0)
        val genreScale = profile.genreScores.scale()
        val languageScale = profile.languageScores.scale()
        val decadeScale = profile.decadeScores.scale()

        return pool
            .map { candidate -> scoreOne(candidate, profile, genreNames, maxPopularity, genreScale, languageScale, decadeScale) }
            .sortedWith(
                compareByDescending<Recommendation> { it.score }
                    .thenByDescending { it.movie.voteAverage }
                    .thenBy { it.movie.id }
            )
    }

    private fun scoreOne(
        candidate: Candidate,
        profile: TasteProfile,
        genreNames: Map<Int, String>,
        maxPopularity: Double,
        genreScale: Double,
        languageScale: Double,
        decadeScale: Double
    ): Recommendation {
        val movie = candidate.movie

        val genre = if (movie.genreIds.isEmpty()) 0.0
        else movie.genreIds.sumOf { (profile.genreScores[it] ?: 0.0) / genreScale } / movie.genreIds.size

        val bestSeed = candidate.sources
            .filterIsInstance<CandidateSource.SimilarTo>()
            .map { it.seed }
            .maxByOrNull { it.affinity }
        val similar = bestSeed?.affinity?.coerceIn(0.0, 1.0) ?: 0.0

        val favoritesSimilarity = profile.favoriteGenreSets.maxOfOrNull { jaccard(movie.genreIds.toSet(), it) } ?: 0.0

        val ratingSimilarity = when {
            movie.voteAverage <= 0 -> 0.0
            profile.likedAverageTmdbRating == null -> 0.5
            else -> (1.0 - abs(movie.voteAverage - profile.likedAverageTmdbRating) / 5.0).coerceIn(0.0, 1.0)
        }

        val confidence = min(1.0, movie.voteCount / CONFIDENT_VOTE_COUNT)
        val quality = (movie.voteAverage / 10.0).coerceIn(0.0, 1.0) * confidence

        val language = movie.originalLanguage
            ?.let { (profile.languageScores[it] ?: 0.0) / languageScale }
            ?.coerceIn(-1.0, 1.0) ?: 0.0

        val era = decadeOf(movie.releaseDate)
            ?.let { (profile.decadeScores[it] ?: 0.0) / decadeScale }
            ?.coerceIn(-1.0, 1.0) ?: 0.0

        val popularity = (ln(1.0 + movie.popularity) / ln(1.0 + maxPopularity)).coerceIn(0.0, 1.0)

        // Candidates carry their people through how they were found (a discover-by-person query), since
        // TMDB list endpoints don't return credits and one call per candidate would be far too many.
        val directorMatch = candidate.sources
            .filterIsInstance<CandidateSource.DirectorDiscovery>()
            .map { it.person to ((profile.directorScores[it.person.id] ?: 0.0) / DIRECTOR_FULL_AFFINITY).coerceIn(0.0, 1.0) }
            .maxByOrNull { it.second }
        val actorMatch = candidate.sources
            .filterIsInstance<CandidateSource.ActorDiscovery>()
            .map { it.person to ((profile.actorScores[it.person.id] ?: 0.0) / ACTOR_FULL_AFFINITY).coerceIn(0.0, 1.0) }
            .maxByOrNull { it.second }
        val director = directorMatch?.second ?: 0.0
        val actor = actorMatch?.second ?: 0.0

        val total = W_GENRE * genre +
            W_SIMILAR * similar +
            W_FAVORITES * favoritesSimilarity +
            W_RATING_SIMILARITY * ratingSimilarity +
            W_QUALITY * quality +
            W_LANGUAGE * language +
            W_ERA * era +
            W_POPULARITY * popularity +
            W_DIRECTOR * director +
            W_ACTOR * actor

        val specificReasons = buildList<Pair<Double, RecommendationReason>> {
            if (bestSeed != null && similar > 0) {
                add(W_SIMILAR * similar to RecommendationReason.SimilarToRated(bestSeed.title, bestSeed.rating))
            }
            if (genre > 0.15) {
                val likedNames = movie.genreIds
                    .filter { (profile.genreScores[it] ?: 0.0) > 0 }
                    .sortedByDescending { profile.genreScores[it] }
                    .mapNotNull { genreNames[it] }
                    .take(2)
                if (likedNames.isNotEmpty()) add(W_GENRE * genre to RecommendationReason.LikedGenres(likedNames))
            }
            if (favoritesSimilarity >= 0.5) add(W_FAVORITES * favoritesSimilarity to RecommendationReason.SimilarToFavorites)
            if (movie.voteAverage >= 7.5 && movie.voteCount >= CONFIDENT_VOTE_COUNT) {
                add(W_QUALITY * quality to RecommendationReason.HighlyRated(movie.voteAverage))
            }
            // With a single language in the whole history "you watch this language" tells the user nothing.
            if (language > 0.3 && movie.originalLanguage != null && profile.languageScores.size > 1) {
                add(W_LANGUAGE * language to RecommendationReason.LikedLanguage(movie.originalLanguage))
            }
            if (directorMatch != null && director > PERSON_REASON_THRESHOLD) {
                add(W_DIRECTOR * director to RecommendationReason.FromFilmmaker(directorMatch.first.name))
            }
            if (actorMatch != null && actor > PERSON_REASON_THRESHOLD) {
                add(W_ACTOR * actor to RecommendationReason.StarsActor(actorMatch.first.name))
            }
        }.sortedByDescending { it.first }.take(MAX_REASONS).map { it.second }

        // Trending says nothing about the user's taste, so it only fills a slot no specific reason claimed.
        val reasons = if (specificReasons.size < MAX_REASONS && popularity > 0.85) {
            specificReasons + RecommendationReason.Trending
        } else {
            specificReasons
        }

        return Recommendation(movie = movie, score = total, reasons = reasons)
    }

    private fun <K> Map<K, Double>.scale(): Double =
        values.maxOfOrNull { abs(it) }?.takeIf { it > 0 } ?: 1.0

    private fun jaccard(a: Set<Int>, b: Set<Int>): Double {
        if (a.isEmpty() || b.isEmpty()) return 0.0
        val union = (a union b).size
        return (a intersect b).size.toDouble() / union
    }
}
