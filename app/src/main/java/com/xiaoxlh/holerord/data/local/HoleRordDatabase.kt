package com.xiaoxlh.holerord.data.local

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.xiaoxlh.holerord.data.model.AuthType
import com.xiaoxlh.holerord.data.model.DraftMessage
import com.xiaoxlh.holerord.data.model.FolderRole
import com.xiaoxlh.holerord.data.model.MailAccount
import com.xiaoxlh.holerord.data.model.MailAttachment
import com.xiaoxlh.holerord.data.model.MailFolder
import com.xiaoxlh.holerord.data.model.MailMessage
import com.xiaoxlh.holerord.data.model.MailSecurity
import com.xiaoxlh.holerord.data.remote.RichHtmlParser

class HoleRordDatabase(context: Context) : SQLiteOpenHelper(context, DB_NAME, null, DB_VERSION) {

    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        db.setForeignKeyConstraintsEnabled(true)
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE accounts (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                display_name TEXT NOT NULL,
                email TEXT NOT NULL,
                username TEXT NOT NULL,
                provider_id TEXT NOT NULL,
                imap_host TEXT NOT NULL,
                imap_port INTEGER NOT NULL,
                imap_security TEXT NOT NULL,
                smtp_host TEXT NOT NULL,
                smtp_port INTEGER NOT NULL,
                smtp_security TEXT NOT NULL,
                auth_type TEXT NOT NULL,
                is_default INTEGER NOT NULL DEFAULT 0,
                is_demo INTEGER NOT NULL DEFAULT 0,
                last_synced_at INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE folders (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                account_id INTEGER NOT NULL,
                remote_name TEXT NOT NULL,
                display_name TEXT NOT NULL,
                role TEXT NOT NULL,
                unread_count INTEGER NOT NULL DEFAULT 0,
                total_count INTEGER NOT NULL DEFAULT 0,
                uid_validity INTEGER NOT NULL DEFAULT 0,
                UNIQUE(account_id, remote_name),
                FOREIGN KEY(account_id) REFERENCES accounts(id) ON DELETE CASCADE
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE messages (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                account_id INTEGER NOT NULL,
                folder_remote_name TEXT NOT NULL,
                uid INTEGER NOT NULL,
                message_id_header TEXT NOT NULL DEFAULT '',
                from_name TEXT NOT NULL,
                from_email TEXT NOT NULL,
                to_addresses TEXT NOT NULL,
                cc_addresses TEXT NOT NULL DEFAULT '',
                subject TEXT NOT NULL,
                snippet TEXT NOT NULL,
                text_body TEXT NOT NULL DEFAULT '',
                html_body TEXT NOT NULL DEFAULT '',
                sent_at INTEGER NOT NULL,
                is_read INTEGER NOT NULL DEFAULT 0,
                is_starred INTEGER NOT NULL DEFAULT 0,
                has_attachments INTEGER NOT NULL DEFAULT 0,
                is_body_loaded INTEGER NOT NULL DEFAULT 0,
                UNIQUE(account_id, folder_remote_name, uid),
                FOREIGN KEY(account_id) REFERENCES accounts(id) ON DELETE CASCADE
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE attachments (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                message_id INTEGER NOT NULL,
                file_name TEXT NOT NULL,
                mime_type TEXT NOT NULL,
                size_bytes INTEGER NOT NULL,
                part_index INTEGER NOT NULL,
                FOREIGN KEY(message_id) REFERENCES messages(id) ON DELETE CASCADE
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE drafts (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                account_id INTEGER NOT NULL,
                to_addresses TEXT NOT NULL,
                cc_addresses TEXT NOT NULL DEFAULT '',
                subject TEXT NOT NULL,
                body TEXT NOT NULL,
                in_reply_to TEXT NOT NULL DEFAULT '',
                updated_at INTEGER NOT NULL,
                FOREIGN KEY(account_id) REFERENCES accounts(id) ON DELETE CASCADE
            )
            """.trimIndent()
        )

        db.execSQL("CREATE INDEX idx_messages_folder ON messages(account_id, folder_remote_name, sent_at DESC)")
        db.execSQL("CREATE INDEX idx_messages_starred ON messages(account_id, is_starred, sent_at DESC)")
        db.execSQL("CREATE INDEX idx_folders_account ON folders(account_id)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit

    // ── Accounts ────────────────────────────────────────────────────────────────

    fun getAccounts(): List<MailAccount> = readableDatabase.rawQuery(
        "SELECT * FROM accounts ORDER BY is_default DESC, id ASC",
        null
    ).use { c ->
        buildList { while (c.moveToNext()) add(c.toAccount()) }
    }

    fun getAccount(id: Long): MailAccount? = readableDatabase.rawQuery(
        "SELECT * FROM accounts WHERE id = ?",
        arrayOf(id.toString())
    ).use { c -> if (c.moveToFirst()) c.toAccount() else null }

    fun insertAccount(account: MailAccount): Long {
        val db = writableDatabase
        val existingCount = getAccounts().size
        val makeDefault = account.isDefault || existingCount == 0
        if (makeDefault) {
            db.execSQL("UPDATE accounts SET is_default = 0")
        }
        val cv = ContentValues().apply {
            put("display_name", account.displayName)
            put("email", account.email)
            put("username", account.username)
            put("provider_id", account.providerId)
            put("imap_host", account.imapHost)
            put("imap_port", account.imapPort)
            put("imap_security", account.imapSecurity.name)
            put("smtp_host", account.smtpHost)
            put("smtp_port", account.smtpPort)
            put("smtp_security", account.smtpSecurity.name)
            put("auth_type", account.authType.name)
            put("is_default", if (makeDefault) 1 else 0)
            put("is_demo", if (account.isDemo) 1 else 0)
            put("last_synced_at", account.lastSyncedAt)
        }
        return db.insertOrThrow("accounts", null, cv)
    }

    fun setDefaultAccount(accountId: Long) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.execSQL("UPDATE accounts SET is_default = 0")
            db.execSQL("UPDATE accounts SET is_default = 1 WHERE id = ?", arrayOf(accountId))
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun updateAccountSyncTime(accountId: Long, timestamp: Long) {
        val cv = ContentValues().apply { put("last_synced_at", timestamp) }
        writableDatabase.update("accounts", cv, "id = ?", arrayOf(accountId.toString()))
    }

    fun deleteAccount(accountId: Long) {
        val db = writableDatabase
        db.delete("accounts", "id = ?", arrayOf(accountId.toString()))
        val remaining = getAccounts()
        if (remaining.isNotEmpty() && remaining.none { it.isDefault }) {
            setDefaultAccount(remaining.first().id)
        }
    }

    // ── Folders ─────────────────────────────────────────────────────────────────

    fun getFolders(accountId: Long): List<MailFolder> = readableDatabase.rawQuery(
        "SELECT * FROM folders WHERE account_id = ?",
        arrayOf(accountId.toString())
    ).use { c ->
        buildList { while (c.moveToNext()) add(c.toFolder()) }
            .sortedWith(compareBy<MailFolder> { it.role.sortOrder }.thenBy { it.displayName.lowercase() })
    }

    fun upsertFolders(accountId: Long, folders: List<MailFolder>) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            val remoteNames = folders.map { it.remoteName }.toSet()
            for (folder in folders) {
                val cv = ContentValues().apply {
                    put("account_id", accountId)
                    put("remote_name", folder.remoteName)
                    put("display_name", folder.displayName)
                    put("role", folder.role.name)
                    put("unread_count", folder.unreadCount)
                    put("total_count", folder.totalCount)
                    put("uid_validity", folder.uidValidity)
                }
                val updated = db.update(
                    "folders",
                    cv,
                    "account_id = ? AND remote_name = ?",
                    arrayOf(accountId.toString(), folder.remoteName)
                )
                if (updated == 0) {
                    db.insert("folders", null, cv)
                }
            }
            if (remoteNames.isNotEmpty()) {
                val existing = getFolders(accountId)
                existing.filter { it.remoteName !in remoteNames }.forEach { obsolete ->
                    db.delete("folders", "id = ?", arrayOf(obsolete.id.toString()))
                }
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun recomputeFolderUnreadCount(accountId: Long, folderRemoteName: String) {
        val count = readableDatabase.rawQuery(
            "SELECT COUNT(*) FROM messages WHERE account_id = ? AND folder_remote_name = ? AND is_read = 0",
            arrayOf(accountId.toString(), folderRemoteName)
        ).use { c -> if (c.moveToFirst()) c.getInt(0) else 0 }

        val cv = ContentValues().apply { put("unread_count", count) }
        writableDatabase.update(
            "folders",
            cv,
            "account_id = ? AND remote_name = ?",
            arrayOf(accountId.toString(), folderRemoteName)
        )
    }

    // ── Messages ────────────────────────────────────────────────────────────────

    fun getMessages(accountId: Long, folderRemoteName: String, limit: Int = 500): List<MailMessage> =
        readableDatabase.rawQuery(
            """
            SELECT * FROM messages
            WHERE account_id = ? AND folder_remote_name = ?
            ORDER BY sent_at DESC, uid DESC
            LIMIT ?
            """.trimIndent(),
            arrayOf(accountId.toString(), folderRemoteName, limit.toString())
        ).use { c -> buildList { while (c.moveToNext()) add(c.toMessage()) } }

    fun getStarredMessages(accountId: Long, limit: Int = 100): List<MailMessage> =
        readableDatabase.rawQuery(
            """
            SELECT * FROM messages
            WHERE account_id = ? AND is_starred = 1
            ORDER BY sent_at DESC
            LIMIT ?
            """.trimIndent(),
            arrayOf(accountId.toString(), limit.toString())
        ).use { c -> buildList { while (c.moveToNext()) add(c.toMessage()) } }

    fun getMessageById(id: Long): MailMessage? = readableDatabase.rawQuery(
        "SELECT * FROM messages WHERE id = ?",
        arrayOf(id.toString())
    ).use { c -> if (c.moveToFirst()) c.toMessage() else null }

    fun getExistingUids(accountId: Long, folderRemoteName: String): Set<Long> =
        readableDatabase.rawQuery(
            "SELECT uid FROM messages WHERE account_id = ? AND folder_remote_name = ?",
            arrayOf(accountId.toString(), folderRemoteName)
        ).use { c ->
            buildSet { while (c.moveToNext()) add(c.getLong(0)) }
        }

    fun getCleanSnippetUids(accountId: Long, folderRemoteName: String): Set<Long> =
        readableDatabase.rawQuery(
            "SELECT uid, snippet, is_body_loaded FROM messages WHERE account_id = ? AND folder_remote_name = ?",
            arrayOf(accountId.toString(), folderRemoteName)
        ).use { c ->
            buildSet {
                while (c.moveToNext()) {
                    val uid = c.getLong(0)
                    val snippet = c.getString(1)
                    val bodyLoaded = c.getInt(2) == 1
                    val isDirty = snippet.isBlank() ||
                        RichHtmlParser.looksLikeHtml(snippet) ||
                        RichHtmlParser.looksLikeCssNoise(snippet) ||
                        snippet.contains("<!--") ||
                        snippet.contains("&nbsp;", ignoreCase = true) ||
                        snippet.contains("&zwnj;", ignoreCase = true)
                    if (!isDirty || (bodyLoaded && snippet.isNotBlank() && !RichHtmlParser.looksLikeHtml(snippet))) {
                        add(uid)
                    }
                }
            }
        }

    /**
     * Upserts synced message headers while preserving any already-downloaded bodies.
     * Returns newly inserted unread messages (useful for new-mail notifications).
     */
    fun upsertSyncedMessages(
        accountId: Long,
        folderRemoteName: String,
        messages: List<MailMessage>,
        pruneMissingUids: Boolean = false
    ): List<MailMessage> {
        val db = writableDatabase
        val newlyInserted = mutableListOf<MailMessage>()
        db.beginTransaction()
        try {
            val syncedUids = mutableSetOf<Long>()
            for (msg in messages) {
                syncedUids += msg.uid
                val existing = db.rawQuery(
                    "SELECT id, is_body_loaded, text_body, html_body, snippet FROM messages WHERE account_id = ? AND folder_remote_name = ? AND uid = ?",
                    arrayOf(accountId.toString(), folderRemoteName, msg.uid.toString())
                ).use { c ->
                    if (c.moveToFirst()) {
                        ExistingBody(
                            id = c.getLong(0),
                            loaded = c.getInt(1) == 1,
                            textBody = c.getString(2),
                            htmlBody = c.getString(3),
                            snippet = c.getString(4)
                        )
                    } else null
                }

                if (existing != null) {
                    val cv = ContentValues().apply {
                        put("from_name", msg.fromName)
                        put("from_email", msg.fromEmail)
                        put("to_addresses", msg.toAddresses)
                        put("cc_addresses", msg.ccAddresses)
                        put("subject", msg.subject)
                        val cleanSnippet = if (msg.snippet.isNotBlank()) {
                            RichHtmlParser.makeSnippetFromRaw(msg.snippet, isHtml = false)
                        } else {
                            RichHtmlParser.sanitizeCachedSnippet(existing.snippet, existing.htmlBody, existing.textBody)
                        }
                        put("snippet", cleanSnippet)
                        put("sent_at", msg.sentAt)
                        put("is_read", if (msg.isRead) 1 else 0)
                        put("is_starred", if (msg.isStarred) 1 else 0)
                        put("has_attachments", if (msg.hasAttachments) 1 else 0)
                        if (msg.isBodyLoaded) {
                            put("text_body", msg.textBody)
                            put("html_body", msg.htmlBody)
                            put("is_body_loaded", 1)
                        }
                    }
                    db.update("messages", cv, "id = ?", arrayOf(existing.id.toString()))
                } else {
                    val cv = ContentValues().apply {
                        put("account_id", accountId)
                        put("folder_remote_name", folderRemoteName)
                        put("uid", msg.uid)
                        put("message_id_header", msg.messageIdHeader)
                        put("from_name", msg.fromName)
                        put("from_email", msg.fromEmail)
                        put("to_addresses", msg.toAddresses)
                        put("cc_addresses", msg.ccAddresses)
                        put("subject", msg.subject)
                        put("snippet", RichHtmlParser.makeSnippetFromRaw(msg.snippet, isHtml = false))
                        put("text_body", msg.textBody)
                        put("html_body", msg.htmlBody)
                        put("sent_at", msg.sentAt)
                        put("is_read", if (msg.isRead) 1 else 0)
                        put("is_starred", if (msg.isStarred) 1 else 0)
                        put("has_attachments", if (msg.hasAttachments) 1 else 0)
                        put("is_body_loaded", if (msg.isBodyLoaded) 1 else 0)
                    }
                    val rowId = db.insert("messages", null, cv)
                    if (rowId > 0) {
                        newlyInserted += msg.copy(id = rowId)
                    }
                }
            }

            if (pruneMissingUids && syncedUids.isNotEmpty()) {
                val placeholders = syncedUids.joinToString(",") { "?" }
                val args = arrayOf(accountId.toString(), folderRemoteName) + syncedUids.map { it.toString() }
                db.delete(
                    "messages",
                    "account_id = ? AND folder_remote_name = ? AND uid NOT IN ($placeholders)",
                    args
                )
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        recomputeFolderUnreadCount(accountId, folderRemoteName)
        return newlyInserted
    }

    fun updateMessageBody(
        messageId: Long,
        textBody: String,
        htmlBody: String,
        snippet: String,
        attachments: List<MailAttachment>
    ) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            val cv = ContentValues().apply {
                put("text_body", textBody)
                put("html_body", htmlBody)
                if (snippet.isNotBlank()) put("snippet", snippet)
                put("has_attachments", if (attachments.isNotEmpty()) 1 else 0)
                put("is_body_loaded", 1)
            }
            db.update("messages", cv, "id = ?", arrayOf(messageId.toString()))
            db.delete("attachments", "message_id = ?", arrayOf(messageId.toString()))
            for (att in attachments) {
                val acv = ContentValues().apply {
                    put("message_id", messageId)
                    put("file_name", att.fileName)
                    put("mime_type", att.mimeType)
                    put("size_bytes", att.sizeBytes)
                    put("part_index", att.partIndex)
                }
                db.insert("attachments", null, acv)
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun getAttachments(messageId: Long): List<MailAttachment> = readableDatabase.rawQuery(
        "SELECT * FROM attachments WHERE message_id = ? ORDER BY part_index ASC",
        arrayOf(messageId.toString())
    ).use { c ->
        buildList {
            while (c.moveToNext()) {
                add(
                    MailAttachment(
                        id = c.getLong(c.getColumnIndexOrThrow("id")),
                        messageId = c.getLong(c.getColumnIndexOrThrow("message_id")),
                        fileName = c.getString(c.getColumnIndexOrThrow("file_name")),
                        mimeType = c.getString(c.getColumnIndexOrThrow("mime_type")),
                        sizeBytes = c.getLong(c.getColumnIndexOrThrow("size_bytes")),
                        partIndex = c.getInt(c.getColumnIndexOrThrow("part_index"))
                    )
                )
            }
        }
    }

    fun setMessageRead(messageId: Long, isRead: Boolean) {
        val msg = getMessageById(messageId) ?: return
        val cv = ContentValues().apply { put("is_read", if (isRead) 1 else 0) }
        writableDatabase.update("messages", cv, "id = ?", arrayOf(messageId.toString()))
        recomputeFolderUnreadCount(msg.accountId, msg.folderRemoteName)
    }

    fun markFolderAllRead(accountId: Long, folderRemoteName: String): List<Long> {
        val db = writableDatabase
        val unreadUids = db.rawQuery(
            "SELECT uid FROM messages WHERE account_id = ? AND folder_remote_name = ? AND is_read = 0",
            arrayOf(accountId.toString(), folderRemoteName)
        ).use { c -> buildList { while (c.moveToNext()) add(c.getLong(0)) } }

        db.beginTransaction()
        try {
            val cv = ContentValues().apply { put("is_read", 1) }
            db.update(
                "messages",
                cv,
                "account_id = ? AND folder_remote_name = ? AND is_read = 0",
                arrayOf(accountId.toString(), folderRemoteName)
            )
            val fcv = ContentValues().apply { put("unread_count", 0) }
            db.update(
                "folders",
                fcv,
                "account_id = ? AND remote_name = ?",
                arrayOf(accountId.toString(), folderRemoteName)
            )
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        return unreadUids
    }

    fun setMessageStarred(messageId: Long, isStarred: Boolean) {
        val cv = ContentValues().apply { put("is_starred", if (isStarred) 1 else 0) }
        writableDatabase.update("messages", cv, "id = ?", arrayOf(messageId.toString()))
    }

    fun moveMessageLocally(messageId: Long, targetFolderRemoteName: String) {
        val msg = getMessageById(messageId) ?: return
        val oldFolder = msg.folderRemoteName
        val cv = ContentValues().apply { put("folder_remote_name", targetFolderRemoteName) }
        writableDatabase.update("messages", cv, "id = ?", arrayOf(messageId.toString()))
        recomputeFolderUnreadCount(msg.accountId, oldFolder)
        recomputeFolderUnreadCount(msg.accountId, targetFolderRemoteName)
    }

    fun deleteMessageLocally(messageId: Long) {
        val msg = getMessageById(messageId) ?: return
        writableDatabase.delete("messages", "id = ?", arrayOf(messageId.toString()))
        recomputeFolderUnreadCount(msg.accountId, msg.folderRemoteName)
    }

    fun searchLocalMessages(accountId: Long, query: String, limit: Int = 60): List<MailMessage> {
        val like = "%${query.trim()}%"
        return readableDatabase.rawQuery(
            """
            SELECT * FROM messages
            WHERE account_id = ?
              AND (subject LIKE ? OR from_name LIKE ? OR from_email LIKE ? OR snippet LIKE ? OR text_body LIKE ?)
            ORDER BY sent_at DESC
            LIMIT ?
            """.trimIndent(),
            arrayOf(accountId.toString(), like, like, like, like, like, limit.toString())
        ).use { c -> buildList { while (c.moveToNext()) add(c.toMessage()) } }
    }

    fun getStorageCounts(): Triple<Int, Int, Int> {
        val db = readableDatabase
        val messageCount = db.rawQuery("SELECT COUNT(*) FROM messages", null).use { c ->
            if (c.moveToFirst()) c.getInt(0) else 0
        }
        val bodyLoadedCount = db.rawQuery("SELECT COUNT(*) FROM messages WHERE is_body_loaded = 1", null).use { c ->
            if (c.moveToFirst()) c.getInt(0) else 0
        }
        val draftCount = db.rawQuery("SELECT COUNT(*) FROM drafts", null).use { c ->
            if (c.moveToFirst()) c.getInt(0) else 0
        }
        return Triple(messageCount, bodyLoadedCount, draftCount)
    }

    fun clearLoadedBodies() {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.execSQL(
                """
                DELETE FROM attachments
                WHERE message_id IN (
                    SELECT id FROM messages
                    WHERE is_body_loaded = 1
                      AND account_id IN (SELECT id FROM accounts WHERE is_demo = 0)
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                UPDATE messages
                SET text_body = '', html_body = '', is_body_loaded = 0
                WHERE is_body_loaded = 1
                  AND account_id IN (SELECT id FROM accounts WHERE is_demo = 0)
                """.trimIndent()
            )
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun clearCachedMessages() {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.execSQL("DELETE FROM messages WHERE account_id IN (SELECT id FROM accounts WHERE is_demo = 0)")
            db.execSQL("UPDATE folders SET unread_count = 0 WHERE account_id IN (SELECT id FROM accounts WHERE is_demo = 0)")
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun clearAllDrafts() {
        writableDatabase.delete("drafts", null, null)
    }

    fun vacuum() {
        runCatching { writableDatabase.execSQL("VACUUM") }
    }

    // ── Drafts ──────────────────────────────────────────────────────────────────

    fun saveDraft(draft: DraftMessage): Long {
        val cv = ContentValues().apply {
            put("account_id", draft.accountId)
            put("to_addresses", draft.toAddresses)
            put("cc_addresses", draft.ccAddresses)
            put("subject", draft.subject)
            put("body", draft.body)
            put("in_reply_to", draft.inReplyTo)
            put("updated_at", System.currentTimeMillis())
        }
        return if (draft.id > 0L) {
            writableDatabase.update("drafts", cv, "id = ?", arrayOf(draft.id.toString()))
            draft.id
        } else {
            writableDatabase.insert("drafts", null, cv)
        }
    }

    fun getDrafts(accountId: Long): List<DraftMessage> = readableDatabase.rawQuery(
        "SELECT * FROM drafts WHERE account_id = ? ORDER BY updated_at DESC",
        arrayOf(accountId.toString())
    ).use { c ->
        buildList {
            while (c.moveToNext()) {
                add(
                    DraftMessage(
                        id = c.getLong(c.getColumnIndexOrThrow("id")),
                        accountId = c.getLong(c.getColumnIndexOrThrow("account_id")),
                        toAddresses = c.getString(c.getColumnIndexOrThrow("to_addresses")),
                        ccAddresses = c.getString(c.getColumnIndexOrThrow("cc_addresses")),
                        subject = c.getString(c.getColumnIndexOrThrow("subject")),
                        body = c.getString(c.getColumnIndexOrThrow("body")),
                        inReplyTo = c.getString(c.getColumnIndexOrThrow("in_reply_to")),
                        updatedAt = c.getLong(c.getColumnIndexOrThrow("updated_at"))
                    )
                )
            }
        }
    }

    fun deleteDraft(draftId: Long) {
        writableDatabase.delete("drafts", "id = ?", arrayOf(draftId.toString()))
    }

    // ── Cursor mappers ──────────────────────────────────────────────────────────

    private fun Cursor.toAccount() = MailAccount(
        id = getLong(getColumnIndexOrThrow("id")),
        displayName = getString(getColumnIndexOrThrow("display_name")),
        email = getString(getColumnIndexOrThrow("email")),
        username = getString(getColumnIndexOrThrow("username")),
        providerId = getString(getColumnIndexOrThrow("provider_id")),
        imapHost = getString(getColumnIndexOrThrow("imap_host")),
        imapPort = getInt(getColumnIndexOrThrow("imap_port")),
        imapSecurity = MailSecurity.fromName(getString(getColumnIndexOrThrow("imap_security"))),
        smtpHost = getString(getColumnIndexOrThrow("smtp_host")),
        smtpPort = getInt(getColumnIndexOrThrow("smtp_port")),
        smtpSecurity = MailSecurity.fromName(getString(getColumnIndexOrThrow("smtp_security"))),
        authType = AuthType.fromName(getString(getColumnIndexOrThrow("auth_type"))),
        isDefault = getInt(getColumnIndexOrThrow("is_default")) == 1,
        isDemo = getInt(getColumnIndexOrThrow("is_demo")) == 1,
        lastSyncedAt = getLong(getColumnIndexOrThrow("last_synced_at"))
    )

    private fun Cursor.toFolder() = MailFolder(
        id = getLong(getColumnIndexOrThrow("id")),
        accountId = getLong(getColumnIndexOrThrow("account_id")),
        remoteName = getString(getColumnIndexOrThrow("remote_name")),
        displayName = getString(getColumnIndexOrThrow("display_name")),
        role = FolderRole.fromName(getString(getColumnIndexOrThrow("role"))),
        unreadCount = getInt(getColumnIndexOrThrow("unread_count")),
        totalCount = getInt(getColumnIndexOrThrow("total_count")),
        uidValidity = getLong(getColumnIndexOrThrow("uid_validity"))
    )

    private fun Cursor.toMessage(): MailMessage {
        val rawSnippet = getString(getColumnIndexOrThrow("snippet"))
        val textBody = getString(getColumnIndexOrThrow("text_body"))
        val htmlBody = getString(getColumnIndexOrThrow("html_body"))
        val cleanSnippet = RichHtmlParser.sanitizeCachedSnippet(rawSnippet, htmlBody, textBody)
        return MailMessage(
            id = getLong(getColumnIndexOrThrow("id")),
            accountId = getLong(getColumnIndexOrThrow("account_id")),
            folderRemoteName = getString(getColumnIndexOrThrow("folder_remote_name")),
            uid = getLong(getColumnIndexOrThrow("uid")),
            messageIdHeader = getString(getColumnIndexOrThrow("message_id_header")),
            fromName = getString(getColumnIndexOrThrow("from_name")),
            fromEmail = getString(getColumnIndexOrThrow("from_email")),
            toAddresses = getString(getColumnIndexOrThrow("to_addresses")),
            ccAddresses = getString(getColumnIndexOrThrow("cc_addresses")),
            subject = getString(getColumnIndexOrThrow("subject")),
            snippet = cleanSnippet,
            textBody = textBody,
            htmlBody = htmlBody,
            sentAt = getLong(getColumnIndexOrThrow("sent_at")),
            isRead = getInt(getColumnIndexOrThrow("is_read")) == 1,
            isStarred = getInt(getColumnIndexOrThrow("is_starred")) == 1,
            hasAttachments = getInt(getColumnIndexOrThrow("has_attachments")) == 1,
            isBodyLoaded = getInt(getColumnIndexOrThrow("is_body_loaded")) == 1
        )
    }

    private data class ExistingBody(
        val id: Long,
        val loaded: Boolean,
        val textBody: String,
        val htmlBody: String,
        val snippet: String
    )

    companion object {
        const val DB_NAME = "holerord_mail.db"
        private const val DB_VERSION = 1
    }
}
