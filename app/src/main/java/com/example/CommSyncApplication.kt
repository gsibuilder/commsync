package com.example

import android.app.Application
import com.example.background.BackgroundSyncScheduler
import com.example.data.CommRepository
import com.example.network.NetworkSyncManager

class CommSyncApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        BackgroundSyncScheduler.schedulePeriodicSync(this)
        CommRepository.initDeviceData(this)
        NetworkSyncManager.connectWebSocket(this)
    }
}
