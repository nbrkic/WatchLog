package com.nemanja.watchlog.ui.common

import android.content.res.Resources
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.nemanja.watchlog.domain.model.chooseAgeRating
import com.nemanja.watchlog.domain.model.label

/**
 * The country of the phone's own language setting ("RS" for Serbian in Serbia). Not the app's language: choosing
 * Serbian inside the app says nothing about where the user lives, and it has no country anyway.
 */
private fun deviceRegion(): String =
    Resources.getSystem().configuration.locales.let { locales -> if (locales.isEmpty) "" else locales[0].country }

/** The age rating to show for a title ("PG-13", "GB 12A"), or an empty string when there is none worth showing. */
@Composable
fun rememberAgeRatingText(ratings: Map<String, String>): String = remember(ratings) {
    val region = deviceRegion()
    chooseAgeRating(ratings, region)?.label(region).orEmpty()
}
