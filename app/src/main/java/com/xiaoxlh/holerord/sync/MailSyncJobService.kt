package com.xiaoxlh.holerord.sync

import android.app.job.JobParameters
import android.app.job.JobService
import com.xiaoxlh.holerord.HoleRordApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class MailSyncJobService : JobService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var runningJob: Job? = null

    override fun onStartJob(params: JobParameters): Boolean {
        val app = application as? HoleRordApp ?: return false
        runningJob = scope.launch {
            var reschedule = false
            try {
                val repo = app.repository
                val settings = repo.settings.value
                val accounts = repo.getAccounts().filter { !it.isDemo }
                for (account in accounts) {
                    val newUnread = runCatching {
                        repo.syncFolderMessages(account, "INBOX")
                    }.onFailure {
                        reschedule = true
                    }.getOrDefault(emptyList())

                    if (settings.notificationsEnabled && newUnread.isNotEmpty()) {
                        app.notifier.notifyNewMessages(newUnread)
                    }
                }
            } finally {
                jobFinished(params, reschedule)
            }
        }
        return true
    }

    override fun onStopJob(params: JobParameters): Boolean {
        runningJob?.cancel()
        return true
    }
}
