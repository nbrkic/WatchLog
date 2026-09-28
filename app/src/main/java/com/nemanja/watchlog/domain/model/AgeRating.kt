package com.nemanja.watchlog.domain.model

/** The age rating a country gave a title: US "PG-13", "TV-MA"; GB "12A", "15"; DE "16". */
data class AgeRating(val country: String, val value: String)

/** Values that only say nobody rated it, which is not something to show as if it were a rating. */
private val NOT_A_RATING = setOf("NR", "UR", "NOT RATED", "UNRATED")

/**
 * The one age rating to show for a title, out of everything TMDB has per country (ISO 3166-1 code to rating). The
 * user's own country comes first when it has rated the title (Serbia mostly has not), then the US, whose ratings
 * (PG-13, R, TV-MA) nearly every title has and most people know, then the UK. Any other country's system would be a
 * guess at what the user understands, so without one of these there is simply no rating.
 */
fun chooseAgeRating(byCountry: Map<String, String>, region: String?): AgeRating? {
    val preferred = listOfNotNull(region?.uppercase()?.takeIf { it.isNotBlank() }, "US", "GB").distinct()
    return preferred.firstNotNullOfOrNull { country ->
        byCountry[country]?.trim()?.takeIf { it.isNotEmpty() && it.uppercase() !in NOT_A_RATING }?.let { AgeRating(country, it) }
    }
}

/** The rating as written on screen: bare for the user's country and the US, with the country in front of any other ("GB 12A"). */
fun AgeRating.label(region: String?): String =
    if (country == "US" || country == region?.uppercase()) value else "$country $value"
