package com.nemanja.watchlog.ui.common

/** Languages offered in filters, as (TMDB ISO 639-1 code, Serbian label); a null code means "any". */
val filterLanguages: List<Pair<String?, String>> = listOf(
    null to "Bilo koji",
    "en" to "Engleski",
    "sr" to "Srpski",
    "hr" to "Hrvatski",
    "de" to "Nemački",
    "fr" to "Francuski",
    "es" to "Španski",
    "it" to "Italijanski",
    "ja" to "Japanski",
    "ko" to "Korejski"
)

fun languageLabel(code: String): String =
    filterLanguages.firstOrNull { it.first == code }?.second ?: code.uppercase()
