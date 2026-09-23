package com.nemanja.watchlog.domain.repository

import com.nemanja.watchlog.domain.model.ThemeMode
import kotlinx.coroutines.flow.Flow

interface SettingsRepository {
    val themeMode: Flow<ThemeMode>
    suspend fun currentThemeMode(): ThemeMode
    suspend fun setThemeMode(mode: ThemeMode)
}
