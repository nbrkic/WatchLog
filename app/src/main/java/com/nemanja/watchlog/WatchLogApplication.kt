package com.nemanja.watchlog

import android.app.Application
import com.nemanja.watchlog.data.recap.RecapWorker
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class WatchLogApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        // The twice-daily check that announces a finished month's recap; scheduling it again is a no-op.
        RecapWorker.schedule(this)
    }
}
