package com.xiaoxlh.holerord

import android.app.Application
import com.xiaoxlh.holerord.data.MailRepository
import com.xiaoxlh.holerord.data.crypto.CredentialVault
import com.xiaoxlh.holerord.data.local.HoleRordDatabase
import com.xiaoxlh.holerord.data.local.SettingsStore
import com.xiaoxlh.holerord.data.remote.ImapSmtpClient
import com.xiaoxlh.holerord.data.remote.OAuth2Manager
import com.xiaoxlh.holerord.sync.MailNotifier
import com.xiaoxlh.holerord.sync.SyncScheduler

class HoleRordApp : Application() {

    lateinit var repository: MailRepository
        private set

    lateinit var notifier: MailNotifier
        private set

    override fun onCreate() {
        super.onCreate()
        val db = HoleRordDatabase(this)
        val vault = CredentialVault(this)
        val settingsStore = SettingsStore(this)
        val client = ImapSmtpClient()
        val oauth2 = OAuth2Manager(vault)
        repository = MailRepository(this, db, vault, settingsStore, client, oauth2)
        notifier = MailNotifier(this).also { it.ensureChannel() }
        SyncScheduler.schedule(this, settingsStore.settings.value.syncIntervalMinutes)
    }
}
