package com.example

import android.app.Application
import com.example.background.BackgroundSyncScheduler

class CommSyncApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        BackgroundSyncScheduler.schedulePeriodicSync(this)
    }
}
