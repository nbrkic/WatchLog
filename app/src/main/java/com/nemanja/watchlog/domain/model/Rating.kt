package com.nemanja.watchlog.domain.model

import java.util.Locale
import kotlin.math.ceil
import kotlin.math.roundToInt

/** The user's own ratings go from 0.5 to 10 in steps of half a point; "no rating" is the absence of a value. */
const val MIN_RATING = 0.5
const val MAX_RATING = 10.0

/**
 * What a rating slider at [position] (0 to 10) means: the nearest half point, and the leftmost position means
 * "no rating". Rounding, not truncating: a slider step of 2 arrives as 1.9999999 and must not turn into 1.
 */
fun ratingFromSlider(position: Float): Double? = ((position * 2).roundToInt() / 2.0).takeIf { it >= MIN_RATING }

/** True for 0.5, 1, 1.5, ... 10 - anything else in a file or a form is not a rating this app can have made. */
fun isValidRating(value: Double): Boolean = value in MIN_RATING..MAX_RATING && (value * 2) % 1.0 == 0.0

/** "8" for a whole rating and "8.5" for a half one; always a dot, like every TMDB rating in the app. */
fun formatRating(rating: Double): String =
    if (rating % 1.0 == 0.0) rating.toInt().toString() else String.format(Locale.US, "%.1f", rating)

/**
 * How many ratings fall on each whole number from 1 to 10, as (label, count). A half rating is counted with the
 * number above it: 8.5 is one of the 9s, so every rating lands in exactly one bar.
 */
fun ratingDistribution(ratings: List<Double>): List<Pair<String, Int>> =
    (1..10).map { bar -> bar.toString() to ratings.count { ceil(it).toInt() == bar } }
