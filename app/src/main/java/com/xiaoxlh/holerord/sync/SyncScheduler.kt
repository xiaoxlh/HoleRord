package com.xiaoxlh.holerord.sync

import android.app.job.JobInfo
import android.app.job.JobScheduler
import android.content.ComponentName
import android.content.Context

object SyncScheduler {

    private const val JOB_ID = 5757

    fun schedule(context: Context, intervalMinutes: Int) {
        val scheduler = context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as JobScheduler
        if (intervalMinutes <= 0) {
            scheduler.cancel(JOB_ID)
            return
        }
        val periodMs = intervalMinutes.coerceAtLeast(15) * 60_000L
        val info = JobInfo.Builder(JOB_ID, ComponentName(context, MailSyncJobService::class.java))
            .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
            .setPeriodic(periodMs)
            .setPersisted(true)
            .build()
        scheduler.schedule(info)
    }
}
