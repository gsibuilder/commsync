package com.example.background

import android.app.job.JobScheduler
import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BackgroundSyncTest {

    @Test
    fun testSchedulePeriodicSync() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        BackgroundSyncScheduler.schedulePeriodicSync(context)

        val scheduler = context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as JobScheduler
        val pendingJob = scheduler.getPendingJob(1001)
        assertNotNull("Scheduled job should not be null", pendingJob)
        assertEquals(1001, pendingJob?.id)
    }

    @Test
    fun testBootCompletedReceiverTriggersSchedule() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val receiver = BootCompletedReceiver()
        val intent = Intent(Intent.ACTION_BOOT_COMPLETED)

        receiver.onReceive(context, intent)

        val scheduler = context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as JobScheduler
        val pendingJob = scheduler.getPendingJob(1001)
        assertNotNull("Scheduled job should be created upon boot completed broadcast", pendingJob)
    }
}
