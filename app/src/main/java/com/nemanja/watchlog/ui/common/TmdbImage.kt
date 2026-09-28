package com.nemanja.watchlog.ui.common

private const val TMDB_IMAGE_BASE_URL = "https://image.tmdb.org/t/p/"

enum class TmdbImageSize(val apiValue: String) {
    POSTER_SMALL("w185"),
    POSTER_MEDIUM("w342"),
    POSTER_LARGE("w500"),
    BACKDROP("w780"),
    PROFILE("w185"),

    /** A person's photo big enough for a header; TMDB's profile sizes are w45, w185, h632 and original. */
    PROFILE_LARGE("h632")
}

fun tmdbImageUrl(path: String?, size: TmdbImageSize): String? =
    path?.let { "$TMDB_IMAGE_BASE_URL${size.apiValue}$it" }
