package com.nemanja.watchlog.data.repository

import com.nemanja.watchlog.data.local.dao.UserPreferenceDao
import com.nemanja.watchlog.data.local.entity.UserPreferenceEntity
import com.nemanja.watchlog.domain.model.ThemeMode
import com.nemanja.watchlog.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class SettingsRepositoryImpl @Inject constructor(
    private val dao: UserPreferenceDao
) : SettingsRepository {

    override val themeMode: Flow<ThemeMode> =
        dao.observe().map { it.toThemeMode() }.distinctUntilChanged()

    override suspend fun currentThemeMode(): ThemeMode = dao.observe().first().toThemeMode()

    override suspend fun setThemeMode(mode: ThemeMode) {
        val current = dao.observe().first() ?: UserPreferenceEntity()
        dao.upsert(current.copy(themeMode = mode.name))
    }

    private fun UserPreferenceEntity?.toThemeMode(): ThemeMode =
        this?.let { runCatching { ThemeMode.valueOf(it.themeMode) }.getOrNull() } ?: ThemeMode.SYSTEM
}
