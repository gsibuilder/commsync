package com.example.background

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import com.example.data.CommRepository
import com.example.network.ServerSimulator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Silent background sync service managed by Android's JobScheduler.
 * Runs periodically in the background without posting any user notifications.
 */
class CommSyncJobService : JobService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var syncJob: Job? = null

    override fun onStartJob(params: JobParameters?): Boolean {
        syncJob = serviceScope.launch {
            try {
                if (ServerSimulator.isConnected.value) {
                    CommRepository.syncAll()
                }
            } finally {
                jobFinished(params, false)
            }
        }
        return true
    }

    override fun onStopJob(params: JobParameters?): Boolean {
        syncJob?.cancel()
        return true
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
    }
}

object BackgroundSyncScheduler {
    private const val SYNC_JOB_ID = 1001
    private const val PERIODIC_INTERVAL_MS = 15L * 60L * 1000L // 15 minutes (Android minimum)

    fun schedulePeriodicSync(context: Context) {
        val scheduler = context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler
            ?: return

        if (scheduler.getPendingJob(SYNC_JOB_ID) != null) {
            return
        }

        val componentName = ComponentName(context, CommSyncJobService::class.java)
        val jobInfo = JobInfo.Builder(SYNC_JOB_ID, componentName)
            .setPeriodic(PERIODIC_INTERVAL_MS)
            .setPersisted(true)
            .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
            .build()

        scheduler.schedule(jobInfo)
    }

    fun cancelSync(context: Context) {
        val scheduler = context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler
            ?: return
        scheduler.cancel(SYNC_JOB_ID)
    }
}
