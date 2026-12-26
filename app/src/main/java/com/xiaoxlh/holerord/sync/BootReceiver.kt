package com.xiaoxlh.holerord.sync

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.xiaoxlh.holerord.HoleRordApp

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            val app = context.applicationContext as? HoleRordApp ?: return
            SyncScheduler.schedule(context, app.repository.settings.value.syncIntervalMinutes)
        }
    }
}
