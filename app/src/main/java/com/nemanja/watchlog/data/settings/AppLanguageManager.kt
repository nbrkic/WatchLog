package com.nemanja.watchlog.data.settings

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import com.nemanja.watchlog.domain.model.AppLanguage
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Per-app language via AppCompat: on Android 13+ it delegates to the platform's LocaleManager (so the
 * choice also shows up in system Settings), on older versions AppCompat recreates the activity and
 * persists the choice itself (see AppLocalesMetadataHolderService in the manifest). The platform is
 * the single source of truth — nothing about the language is stored in our own database.
 */
@Singleton
class AppLanguageManager @Inject constructor() {

    fun current(): AppLanguage {
        val locales = AppCompatDelegate.getApplicationLocales()
        if (locales.isEmpty) return AppLanguage.SYSTEM
        return when (locales[0]?.language) {
            "sr" -> AppLanguage.SERBIAN
            "en" -> AppLanguage.ENGLISH
            else -> AppLanguage.SYSTEM
        }
    }

    /** Recreates the running activity when the language actually changes. Must be called on the main thread. */
    fun set(language: AppLanguage) {
        val tags = when (language) {
            AppLanguage.SYSTEM -> ""
            AppLanguage.ENGLISH -> "en"
            // Latin script on purpose: the Serbian UI text is Latin, and this also makes java.time /
            // NumberFormat pick Latin-script month names rather than Cyrillic.
            AppLanguage.SERBIAN -> "sr-Latn"
        }
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tags))
    }
}
