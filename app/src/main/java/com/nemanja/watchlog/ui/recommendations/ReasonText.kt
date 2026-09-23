package com.nemanja.watchlog.ui.recommendations

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.nemanja.watchlog.R
import com.nemanja.watchlog.domain.recommendation.Recommendation
import com.nemanja.watchlog.domain.recommendation.RecommendationReason
import com.nemanja.watchlog.ui.common.languageLabel
import java.util.Locale

@Composable
fun RecommendationReason.toDisplayText(): String = when (this) {
    is RecommendationReason.SimilarToRated ->
        if (rating != null) stringResource(R.string.reason_similar_rated, title, rating)
        else stringResource(R.string.reason_similar_liked, title)

    is RecommendationReason.LikedGenres -> stringResource(R.string.reason_liked_genres, genreNames.joinToString(", "))
    RecommendationReason.SimilarToFavorites -> stringResource(R.string.reason_similar_favorites)
    is RecommendationReason.HighlyRated ->
        stringResource(R.string.reason_highly_rated, String.format(Locale.US, "%.1f", tmdbRating))

    is RecommendationReason.LikedLanguage -> stringResource(R.string.reason_liked_language, languageLabel(languageCode))
    is RecommendationReason.FromFilmmaker -> stringResource(R.string.reason_filmmaker, name)
    is RecommendationReason.StarsActor -> stringResource(R.string.reason_actor, name)
    RecommendationReason.Trending -> stringResource(R.string.reason_trending)
}

// `map` is inline, so composable calls are allowed in its lambda (unlike joinToString's transform).
@Composable
fun Recommendation.reasonLine(): String = reasons.map { it.toDisplayText() }.joinToString(" · ")
