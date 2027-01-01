package com.xiaoxlh.holerord.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import com.xiaoxlh.holerord.data.crypto.CredentialVault
import com.xiaoxlh.holerord.data.demo.DemoMailboxSeeder
import com.xiaoxlh.holerord.data.local.HoleRordDatabase
import com.xiaoxlh.holerord.data.local.SettingsStore
import com.xiaoxlh.holerord.data.model.AppSettings
import com.xiaoxlh.holerord.data.model.AuthType
import com.xiaoxlh.holerord.data.model.DraftMessage
import com.xiaoxlh.holerord.data.model.FolderRole
import com.xiaoxlh.holerord.data.model.MailAccount
import com.xiaoxlh.holerord.data.model.MailAttachment
import com.xiaoxlh.holerord.data.model.MailFolder
import com.xiaoxlh.holerord.data.model.MailMessage
import com.xiaoxlh.holerord.data.model.OutgoingAttachment
import com.xiaoxlh.holerord.data.model.StorageCleanAction
import com.xiaoxlh.holerord.data.model.StorageStats
import com.xiaoxlh.holerord.data.remote.ImapSmtpClient
import com.xiaoxlh.holerord.data.remote.OAuth2Manager
import com.xiaoxlh.holerord.data.remote.OAuthTokenBundle
import com.xiaoxlh.holerord.ui.i18n.AppLanguage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import java.io.File
import javax.mail.Flags

class MailRepository(
    private val context: Context,
    private val db: HoleRordDatabase,
    private val vault: CredentialVault,
    private val settingsStore: SettingsStore,
    private val client: ImapSmtpClient,
    val oauth2Manager: OAuth2Manager
) {
    private suspend fun resolveSecret(account: MailAccount): String = when (account.authType) {
        AuthType.XOAUTH2 -> oauth2Manager.getValidAccessToken(account.id)
        AuthType.PASSWORD -> vault.getSecret(account.id) ?: error("Missing credentials for ${account.email}")
    }
    val settings: StateFlow<AppSettings> = settingsStore.settings

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        settingsStore.update(transform)
    }

    suspend fun getAccounts(): List<MailAccount> = withContext(Dispatchers.IO) {
        db.getAccounts()
    }

    suspend fun getFolders(accountId: Long): List<MailFolder> = withContext(Dispatchers.IO) {
        db.getFolders(accountId)
    }

    suspend fun getMessages(accountId: Long, folderRemoteName: String, role: FolderRole): List<MailMessage> =
        withContext(Dispatchers.IO) {
            when (role) {
                FolderRole.STARRED -> db.getStarredMessages(accountId)
                else -> db.getMessages(accountId, folderRemoteName)
            }
        }

    suspend fun getMessage(messageId: Long): MailMessage? = withContext(Dispatchers.IO) {
        db.getMessageById(messageId)
    }

    suspend fun getAttachments(messageId: Long): List<MailAttachment> = withContext(Dispatchers.IO) {
        db.getAttachments(messageId)
    }

    suspend fun getDrafts(accountId: Long): List<DraftMessage> = withContext(Dispatchers.IO) {
        db.getDrafts(accountId)
    }

    suspend fun saveDraft(draft: DraftMessage): Long = withContext(Dispatchers.IO) {
        db.saveDraft(draft)
    }

    suspend fun deleteDraft(draftId: Long) = withContext(Dispatchers.IO) {
        db.deleteDraft(draftId)
    }

    suspend fun createDemoMailbox(language: AppLanguage): MailAccount = withContext(Dispatchers.IO) {
        val existing = db.getAccounts().firstOrNull { it.isDemo }
        if (existing != null) return@withContext existing
        val id = DemoMailboxSeeder.createDemoAccount(db, language)
        db.getAccount(id)!!
    }

    private fun removeDemoAccounts() {
        db.getAccounts().filter { it.isDemo }.forEach {
            vault.removeSecret(it.id)
            db.deleteAccount(it.id)
        }
    }

    suspend fun testAndAddAccount(account: MailAccount, password: String): MailAccount =
        withContext(Dispatchers.IO) {
            client.testConnection(account, password)
            removeDemoAccounts()
            val id = db.insertAccount(account)
            vault.saveSecret(id, password)
            val saved = db.getAccount(id)!!
            runCatching { syncFolders(saved) }
            runCatching { syncFolderMessages(saved, "INBOX") }
            saved
        }

    suspend fun testAndAddOAuthAccount(
        account: MailAccount,
        tokenBundle: OAuthTokenBundle
    ): MailAccount = withContext(Dispatchers.IO) {
        val oauthAccount = account.copy(authType = AuthType.XOAUTH2)
        client.testConnection(oauthAccount, tokenBundle.accessToken)
        removeDemoAccounts()
        val id = db.insertAccount(oauthAccount)
        oauth2Manager.saveTokens(id, tokenBundle)
        val saved = db.getAccount(id)!!
        runCatching { syncFolders(saved) }
        runCatching { syncFolderMessages(saved, "INBOX") }
        saved
    }

    suspend fun setDefaultAccount(accountId: Long) = withContext(Dispatchers.IO) {
        db.setDefaultAccount(accountId)
    }

    suspend fun removeAccount(accountId: Long) = withContext(Dispatchers.IO) {
        vault.removeSecret(accountId)
        db.deleteAccount(accountId)
    }

    suspend fun syncFolders(account: MailAccount): List<MailFolder> = withContext(Dispatchers.IO) {
        if (account.isDemo) return@withContext db.getFolders(account.id)
        val password = resolveSecret(account)
        val remote = client.fetchFolders(account, password)
        db.upsertFolders(account.id, remote)
        db.getFolders(account.id)
    }

    /**
     * Syncs headers for the given folder. Returns newly discovered unread messages.
     */
    suspend fun syncFolderMessages(
        account: MailAccount,
        folderRemoteName: String
    ): List<MailMessage> = withContext(Dispatchers.IO) {
        if (account.isDemo) return@withContext emptyList()
        val password = resolveSecret(account)
        val limit = settingsStore.settings.value.maxCachedPerFolder
        val existingCleanUids = db.getCleanSnippetUids(account.id, folderRemoteName)
        val headers = client.fetchFolderHeaders(
            account = account,
            password = password,
            folderRemoteName = folderRemoteName,
            limit = limit,
            skipSnippetUids = existingCleanUids
        )
        val newlyInserted = db.upsertSyncedMessages(
            accountId = account.id,
            folderRemoteName = folderRemoteName,
            messages = headers,
            pruneMissingUids = headers.size < limit
        )
        db.updateAccountSyncTime(account.id, System.currentTimeMillis())
        newlyInserted.filter { !it.isRead }
    }

    suspend fun loadMoreMessages(
        account: MailAccount,
        folderRemoteName: String,
        alreadyLoadedCount: Int
    ): Int = withContext(Dispatchers.IO) {
        if (account.isDemo) return@withContext 0
        val password = resolveSecret(account)
        val limit = settingsStore.settings.value.maxCachedPerFolder
        val older = client.fetchOlderHeaders(account, password, folderRemoteName, alreadyLoadedCount, limit)
        if (older.isNotEmpty()) {
            db.upsertSyncedMessages(account.id, folderRemoteName, older, pruneMissingUids = false)
        }
        older.size
    }

    suspend fun markAllRead(account: MailAccount, folderRemoteName: String) =
        withContext(Dispatchers.IO) {
            val unreadUids = db.markFolderAllRead(account.id, folderRemoteName)
            if (!account.isDemo && unreadUids.isNotEmpty()) {
                runCatching {
                    client.markUidsRead(account, resolveSecret(account), folderRemoteName, unreadUids)
                }
            }
        }

    suspend fun loadFullMessage(account: MailAccount, message: MailMessage): Pair<MailMessage, List<MailAttachment>> =
        withContext(Dispatchers.IO) {
            val wasUnread = !message.isRead
            if (wasUnread) {
                db.setMessageRead(message.id, true)
            }
            if (message.isBodyLoaded || account.isDemo) {
                if (wasUnread && !account.isDemo) {
                    runCatching {
                        client.setFlag(account, resolveSecret(account), message.folderRemoteName, message.uid, Flags.Flag.SEEN, true)
                    }
                }
                val refreshed = db.getMessageById(message.id) ?: message
                return@withContext refreshed to db.getAttachments(message.id)
            }
            val password = resolveSecret(account)
            // Single IMAP handshake: fetch body and set \Seen inside the same session
            val loaded = client.fetchMessageBody(
                account = account,
                password = password,
                folderRemoteName = message.folderRemoteName,
                uid = message.uid,
                localMessageId = message.id,
                markAsRead = wasUnread
            )
            db.updateMessageBody(
                messageId = message.id,
                textBody = loaded.textBody,
                htmlBody = loaded.htmlBody,
                snippet = loaded.snippet,
                attachments = loaded.attachments
            )
            val refreshed = db.getMessageById(message.id) ?: message
            refreshed to db.getAttachments(message.id)
        }

    suspend fun downloadAttachment(
        account: MailAccount,
        message: MailMessage,
        attachment: MailAttachment
    ): File = withContext(Dispatchers.IO) {
        val safeName = attachment.fileName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val dest = File(File(context.cacheDir, "attachments"), "${message.id}_${attachment.partIndex}_$safeName")
        if (account.isDemo) {
            dest.parentFile?.mkdirs()
            if (AttachmentStorage.isPreviewableImage(attachment.mimeType, attachment.fileName)) {
                val bmp = Bitmap.createBitmap(160, 160, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(bmp)
                canvas.drawColor(Color.parseColor("#FF5757"))
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
                canvas.drawCircle(80f, 80f, 44f, paint)
                dest.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 90, it) }
                bmp.recycle()
            } else {
                dest.writeText("HoleRord demo attachment: ${attachment.fileName}\n")
            }
            return@withContext dest
        }
        val password = resolveSecret(account)
        client.downloadAttachment(
            account = account,
            password = password,
            folderRemoteName = message.folderRemoteName,
            uid = message.uid,
            targetPartIndex = attachment.partIndex,
            destFile = dest
        )
    }

    suspend fun setRead(account: MailAccount, message: MailMessage, isRead: Boolean) =
        withContext(Dispatchers.IO) {
            db.setMessageRead(message.id, isRead)
            if (!account.isDemo) {
                runCatching {
                    val password = resolveSecret(account)
                    client.setFlag(account, password, message.folderRemoteName, message.uid, Flags.Flag.SEEN, isRead)
                }
            }
        }

    suspend fun setStarred(account: MailAccount, message: MailMessage, isStarred: Boolean) =
        withContext(Dispatchers.IO) {
            db.setMessageStarred(message.id, isStarred)
            if (!account.isDemo) {
                runCatching {
                    val password = resolveSecret(account)
                    client.setFlag(account, password, message.folderRemoteName, message.uid, Flags.Flag.FLAGGED, isStarred)
                }
            }
        }

    suspend fun archiveMessage(account: MailAccount, message: MailMessage) = withContext(Dispatchers.IO) {
        val folders = db.getFolders(account.id)
        val archiveFolder = folders.firstOrNull { it.role == FolderRole.ARCHIVE }?.remoteName
        if (archiveFolder != null) {
            db.moveMessageLocally(message.id, archiveFolder)
        } else {
            db.deleteMessageLocally(message.id)
        }
        if (!account.isDemo) {
            val password = resolveSecret(account)
            client.moveOrDeleteMessage(account, password, message.folderRemoteName, message.uid, archiveFolder)
        }
    }

    suspend fun deleteMessage(account: MailAccount, message: MailMessage) = withContext(Dispatchers.IO) {
        val folders = db.getFolders(account.id)
        val trashFolder = folders.firstOrNull { it.role == FolderRole.TRASH }?.remoteName
        val isAlreadyTrash = trashFolder != null && message.folderRemoteName.equals(trashFolder, ignoreCase = true)
        val target = if (isAlreadyTrash) null else trashFolder
        if (target != null) {
            db.moveMessageLocally(message.id, target)
        } else {
            db.deleteMessageLocally(message.id)
        }
        if (!account.isDemo) {
            val password = resolveSecret(account)
            client.moveOrDeleteMessage(account, password, message.folderRemoteName, message.uid, target)
        }
    }

    suspend fun searchLocal(accountId: Long, query: String): List<MailMessage> =
        withContext(Dispatchers.IO) {
            if (query.isBlank()) emptyList() else db.searchLocalMessages(accountId, query)
        }

    suspend fun searchServer(
        account: MailAccount,
        folderRemoteName: String,
        query: String
    ): List<MailMessage> = withContext(Dispatchers.IO) {
        if (query.isBlank()) return@withContext emptyList()
        if (account.isDemo) return@withContext db.searchLocalMessages(account.id, query)
        val password = resolveSecret(account)
        val remote = client.searchFolder(account, password, folderRemoteName, query)
        if (remote.isNotEmpty()) {
            db.upsertSyncedMessages(account.id, folderRemoteName, remote, pruneMissingUids = false)
        }
        val uids = remote.map { it.uid }.toSet()
        db.getMessages(account.id, folderRemoteName, 200).filter { it.uid in uids }
    }

    suspend fun sendEmail(
        account: MailAccount,
        to: String,
        cc: String,
        subject: String,
        body: String,
        htmlBody: String? = null,
        attachments: List<OutgoingAttachment> = emptyList(),
        inReplyTo: String = "",
        draftId: Long = 0L
    ) = withContext(Dispatchers.IO) {
        val folders = db.getFolders(account.id)
        val sentFolder = folders.firstOrNull { it.role == FolderRole.SENT }?.remoteName
        if (account.isDemo) {
            val sentName = sentFolder ?: "Sent"
            db.upsertSyncedMessages(
                account.id,
                sentName,
                listOf(
                    MailMessage(
                        accountId = account.id,
                        folderRemoteName = sentName,
                        uid = System.currentTimeMillis(),
                        fromName = account.displayName,
                        fromEmail = account.email,
                        toAddresses = to,
                        ccAddresses = cc,
                        subject = subject,
                        snippet = body.take(120),
                        textBody = body,
                        htmlBody = htmlBody.orEmpty(),
                        sentAt = System.currentTimeMillis(),
                        isRead = true,
                        hasAttachments = attachments.isNotEmpty(),
                        isBodyLoaded = true
                    )
                )
            )
        } else {
            val password = resolveSecret(account)
            client.sendEmail(
                account = account,
                password = password,
                to = to,
                cc = cc,
                subject = subject,
                body = body,
                htmlBody = htmlBody,
                attachments = attachments,
                inReplyTo = inReplyTo,
                sentFolderRemoteName = sentFolder
            )
        }
        attachments.filter { it.isTempCopy }.forEach { att ->
            runCatching { File(att.localPath).delete() }
        }
        if (draftId > 0L) {
            db.deleteDraft(draftId)
        }
    }

    suspend fun getStorageStats(): StorageStats = withContext(Dispatchers.IO) {
        val dbFile = context.getDatabasePath(HoleRordDatabase.DB_NAME)
        val dbBytes = listOf(
            dbFile,
            File("${dbFile.path}-journal"),
            File("${dbFile.path}-wal"),
            File("${dbFile.path}-shm")
        ).filter { it.exists() && it.isFile }.sumOf { it.length() }

        val attachmentsDir = File(context.cacheDir, "attachments")
        val attachmentBytes = dirSize(attachmentsDir)
        val otherCacheBytes = context.cacheDir.listFiles()
            ?.filter { it.name != "attachments" }
            ?.sumOf { dirSize(it) }
            ?: 0L
        val settingsBytes = dirSize(File(context.applicationInfo.dataDir, "shared_prefs"))
        val (messageCount, bodyLoadedCount, draftCount) = db.getStorageCounts()

        StorageStats(
            databaseBytes = dbBytes,
            attachmentCacheBytes = attachmentBytes,
            otherCacheBytes = otherCacheBytes,
            settingsBytes = settingsBytes,
            messageCount = messageCount,
            bodyLoadedCount = bodyLoadedCount,
            draftCount = draftCount
        )
    }

    suspend fun cleanStorage(action: StorageCleanAction) = withContext(Dispatchers.IO) {
        val attachmentsDir = File(context.cacheDir, "attachments")
        when (action) {
            StorageCleanAction.ATTACHMENT_CACHE -> {
                attachmentsDir.deleteRecursively()
            }
            StorageCleanAction.OTHER_CACHE -> {
                context.cacheDir.listFiles()
                    ?.filter { it.name != "attachments" }
                    ?.forEach { it.deleteRecursively() }
            }
            StorageCleanAction.MESSAGE_BODIES -> {
                db.clearLoadedBodies()
                attachmentsDir.deleteRecursively()
                db.vacuum()
            }
            StorageCleanAction.ALL_MAIL -> {
                db.clearCachedMessages()
                attachmentsDir.deleteRecursively()
                db.vacuum()
            }
            StorageCleanAction.DRAFTS -> {
                db.clearAllDrafts()
                db.vacuum()
            }
        }
    }

    private fun dirSize(f: File): Long {
        if (!f.exists()) return 0L
        return f.walkBottomUp().filter { it.isFile }.sumOf { it.length() }
    }
}
