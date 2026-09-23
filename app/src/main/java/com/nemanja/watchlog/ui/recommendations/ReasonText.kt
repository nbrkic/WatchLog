package com.nemanja.watchlog.ui.recommendations

import com.nemanja.watchlog.domain.recommendation.Recommendation
import com.nemanja.watchlog.domain.recommendation.RecommendationReason
import com.nemanja.watchlog.ui.common.languageLabel
import java.util.Locale

fun RecommendationReason.toDisplayText(): String = when (this) {
    is RecommendationReason.SimilarToRated ->
        if (rating != null) "Slično filmu „$title” koji si ocenio $rating/10"
        else "Slično filmu „$title” koji ti se sviđa"

    is RecommendationReason.LikedGenres -> "Voliš žanrove: ${genreNames.joinToString(", ")}"
    RecommendationReason.SimilarToFavorites -> "Slično tvojim omiljenim filmovima"
    is RecommendationReason.HighlyRated -> "Visoko ocenjen na TMDB-u (${String.format(Locale.US, "%.1f", tmdbRating)})"
    is RecommendationReason.LikedLanguage -> "Na jeziku koji često gledaš (${languageLabel(languageCode)})"
    RecommendationReason.Trending -> "Trenutno popularno"
}

fun Recommendation.reasonLine(): String = reasons.joinToString(" · ") { it.toDisplayText() }
