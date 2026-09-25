package com.nemanja.watchlog.data.recap

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.nemanja.watchlog.domain.model.recapToNotify
import com.nemanja.watchlog.domain.usecase.ObserveRecapSourceUseCase
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import java.util.concurrent.TimeUnit

/**
 * Runs twice a day and announces last month's recap once it has become final (see [recapToNotify]). Checking
 * often instead of waiting for exactly the 1st means a phone that was off or asleep at midnight still catches up.
 */
class RecapWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface Dependencies {
        fun recapSource(): ObserveRecapSourceUseCase
        fun preferences(): RecapPreferences
        fun notifier(): RecapNotifier
    }

    override suspend fun doWork(): Result {
        val deps = EntryPointAccessors.fromApplication(applicationContext, Dependencies::class.java)
        val preferences = deps.preferences()
        if (!preferences.notificationsEnabled.value) return Result.success()

        val source = deps.recapSource().current()
        val month = recapToNotify(source.today, source.months(), preferences.lastNotified) ?: return Result.success()

        // Decided either way, so a denied permission does not make every later run try again.
        preferences.lastNotified = month
        deps.notifier().notify(source.recap(month))
        return Result.success()
    }

    companion object {
        private const val WORK_NAME = "monthly_recap_check"

        /** Safe to call on every start: an already scheduled check is kept as it is. */
        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<RecapWorker>(12, TimeUnit.HOURS).build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, request)
        }
    }
}
