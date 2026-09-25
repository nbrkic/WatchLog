package com.nemanja.watchlog.data.recap

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.YearMonth
import javax.inject.Inject
import javax.inject.Singleton

/**
 * The few small facts about recaps that are not watch data: whether to send the monthly notification, the
 * newest recap the user has opened (for the "new" dot) and the last month that was announced (so it is announced
 * once). Kept in plain preferences: they are about the app, not about anything the user watched, and the
 * background check reads them without opening the database first.
 */
@Singleton
class RecapPreferences @Inject constructor(
    @ApplicationContext context: Context
) {
    private val prefs = context.getSharedPreferences("recap", Context.MODE_PRIVATE)

    private val _notificationsEnabled = MutableStateFlow(prefs.getBoolean(KEY_NOTIFICATIONS, true))
    val notificationsEnabled: StateFlow<Boolean> = _notificationsEnabled.asStateFlow()

    private val _lastSeen = MutableStateFlow(readMonth(KEY_LAST_SEEN))
    val lastSeen: StateFlow<YearMonth?> = _lastSeen.asStateFlow()

    /** The last month a "your recap is ready" notification was sent (or decided against) for. */
    var lastNotified: YearMonth?
        get() = readMonth(KEY_LAST_NOTIFIED)
        set(value) {
            prefs.edit().putString(KEY_LAST_NOTIFIED, value?.toString()).apply()
        }

    fun setNotificationsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_NOTIFICATIONS, enabled).apply()
        _notificationsEnabled.value = enabled
    }

    /** Opening a recap marks it (and every older one) as seen; opening an older one later changes nothing. */
    fun markSeen(month: YearMonth) {
        val current = _lastSeen.value
        if (current != null && !month.isAfter(current)) return
        prefs.edit().putString(KEY_LAST_SEEN, month.toString()).apply()
        _lastSeen.value = month
    }

    private fun readMonth(key: String): YearMonth? =
        prefs.getString(key, null)?.let { runCatching { YearMonth.parse(it) }.getOrNull() }

    private companion object {
        const val KEY_NOTIFICATIONS = "notifications_enabled"
        const val KEY_LAST_SEEN = "last_seen_month"
        const val KEY_LAST_NOTIFIED = "last_notified_month"
    }
}
