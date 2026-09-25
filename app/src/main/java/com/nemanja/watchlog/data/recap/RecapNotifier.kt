package com.nemanja.watchlog.data.recap

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.os.Build
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.nemanja.watchlog.MainActivity
import com.nemanja.watchlog.R
import com.nemanja.watchlog.domain.model.MonthlyRecap
import com.nemanja.watchlog.ui.common.formatWatchMinutes
import com.nemanja.watchlog.ui.common.monthName
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.YearMonth
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

/** Posts the "your recap is ready" notification; tapping it opens that month's recap. */
@Singleton
class RecapNotifier @Inject constructor(
    @ApplicationContext private val context: Context
) {

    /** False when the user denied the permission (Android 13+) or switched the app's notifications off. */
    fun canNotify(): Boolean = NotificationManagerCompat.from(context).areNotificationsEnabled()

    /** Whether the system would still ask for permission (Android 13+ and not yet granted). */
    fun needsPermission(): Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED

    @SuppressLint("MissingPermission") // areNotificationsEnabled() is checked first.
    fun notify(recap: MonthlyRecap) {
        if (!canNotify()) return
        val localized = localizedContext()
        ensureChannel(localized)

        val open = Intent(context, MainActivity::class.java).apply {
            putExtra(EXTRA_RECAP_MONTH, recap.month.toString())
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pending = PendingIntent.getActivity(
            context,
            recap.month.hashCode(),
            open,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val locale = localized.resources.configuration.locales[0]
        val notification = NotificationCompat.Builder(localized, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_recap)
            .setContentTitle(localized.getString(R.string.recap_notification_title, recap.month.monthName(locale)))
            .setContentText(summary(localized, recap))
            .setContentIntent(pending)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_RECOMMENDATION)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        NotificationManagerCompat.from(context).notify(NOTIFICATION_ID_BASE + recap.month.hashCode(), notification)
    }

    /** "12 movies · 30 episodes · 41h 20min", leaving out what there is none of. */
    private fun summary(localized: Context, recap: MonthlyRecap): String {
        val parts = buildList {
            if (recap.movieWatches > 0) {
                add(localized.resources.getQuantityString(R.plurals.collections_movie_count, recap.movieWatches, recap.movieWatches))
            }
            if (recap.episodeCount > 0) {
                add(localized.resources.getQuantityString(R.plurals.tv_episode_count, recap.episodeCount, recap.episodeCount))
            }
            if (recap.totalMinutes > 0) add(formatWatchMinutes(recap.totalMinutes))
        }
        return parts.joinToString(" · ")
    }

    private fun ensureChannel(localized: Context) {
        val manager = context.getSystemService(NotificationManager::class.java)
        val channel = NotificationChannel(
            CHANNEL_ID,
            localized.getString(R.string.recap_channel_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply { description = localized.getString(R.string.recap_channel_description) }
        // Creating an existing channel only refreshes its name and description, so the language can follow the app.
        manager.createNotificationChannel(channel)
    }

    /**
     * The app's own language, not the phone's: a background component's context does not follow the per-app
     * language on older Android versions, so the chosen locale is applied by hand.
     */
    private fun localizedContext(): Context {
        val chosen: Locale = AppCompatDelegate.getApplicationLocales()[0] ?: return context
        val configuration = Configuration(context.resources.configuration).apply { setLocale(chosen) }
        return context.createConfigurationContext(configuration)
    }

    companion object {
        const val EXTRA_RECAP_MONTH = "recap_month"
        private const val CHANNEL_ID = "monthly_recap"
        private const val NOTIFICATION_ID_BASE = 4200

        fun monthFrom(intent: Intent?): YearMonth? =
            intent?.getStringExtra(EXTRA_RECAP_MONTH)?.let { runCatching { YearMonth.parse(it) }.getOrNull() }
    }
}
