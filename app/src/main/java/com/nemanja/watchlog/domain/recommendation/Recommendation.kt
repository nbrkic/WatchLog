package com.nemanja.watchlog.domain.recommendation

import com.nemanja.watchlog.domain.model.Movie
import com.nemanja.watchlog.domain.model.Person

data class Recommendation(
    val movie: Movie,
    val score: Double,
    val reasons: List<RecommendationReason>
)

/** Why a movie was recommended. Kept structural (no display text) so the UI layer owns wording and language. */
sealed interface RecommendationReason {
    data class SimilarToRated(val title: String, val rating: Double?) : RecommendationReason
    data class LikedGenres(val genreNames: List<String>) : RecommendationReason
    data object SimilarToFavorites : RecommendationReason
    data class HighlyRated(val tmdbRating: Double) : RecommendationReason
    data class LikedLanguage(val languageCode: String) : RecommendationReason
    /** Someone who worked on the movie (TMDB crew matches are broader than director) and whose films the user likes. */
    data class FromFilmmaker(val name: String) : RecommendationReason
    data class StarsActor(val name: String) : RecommendationReason
    data object Trending : RecommendationReason
}

/** A movie the user already rated/favorited highly, used to seed TMDB's "similar movies" lookups. */
data class Seed(val movieId: Int, val title: String, val rating: Double?, val affinity: Double)

sealed interface CandidateSource {
    data class SimilarTo(val seed: Seed) : CandidateSource
    data object GenreDiscovery : CandidateSource
    data object LanguageDiscovery : CandidateSource
    data class DirectorDiscovery(val person: Person) : CandidateSource
    data class ActorDiscovery(val person: Person) : CandidateSource
}

data class Candidate(val movie: Movie, val sources: Set<CandidateSource>)

sealed interface RecommendationsResult {
    /** Not enough watch/rating/favorite history yet to say anything meaningful. */
    data object NotEnoughData : RecommendationsResult
    data class Ready(val items: List<Recommendation>) : RecommendationsResult
}
