package com.nemanja.watchlog.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import com.nemanja.watchlog.R
import java.util.Locale

/** TMDB ISO 639-1 codes offered in filters; a null code means "any language". */
val filterLanguageCodes: List<String?> = listOf(null, "en", "sr", "hr", "de", "fr", "es", "it", "ja", "ko")

/** The language's name in the app's current language (e.g. "Serbian" / "Srpski"); null is the "any" option. */
@Composable
fun languageLabel(code: String?): String {
    if (code == null) return stringResource(R.string.discover_any_language)
    val locale = LocalConfiguration.current.locales[0]
    val name = Locale.forLanguageTag(code).getDisplayLanguage(locale)
    return name.replaceFirstChar { it.titlecase(locale) }.ifBlank { code.uppercase() }
}
