package com.nemanja.watchlog.domain.model

enum class ThemeMode { SYSTEM, LIGHT, DARK }

/** SYSTEM = follow the device language; otherwise the app overrides it. */
enum class AppLanguage { SYSTEM, ENGLISH, SERBIAN }

/** What a backup file contains (or what a restore just loaded), for showing the user before/after. */
data class BackupSummary(
    val movies: Int,
    val watchEntries: Int,
    val watchlist: Int,
    val favorites: Int,
    val collections: Int,
    val shows: Int = 0,
    val episodes: Int = 0,
    val rankings: Int = 0
)
