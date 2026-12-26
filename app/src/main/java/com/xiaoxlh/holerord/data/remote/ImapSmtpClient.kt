package com.xiaoxlh.holerord.data.remote

import com.sun.mail.imap.IMAPFolder
import com.xiaoxlh.holerord.data.model.AuthType
import com.xiaoxlh.holerord.data.model.FolderRole
import com.xiaoxlh.holerord.data.model.MailAccount
import com.xiaoxlh.holerord.data.model.MailAttachment
import com.xiaoxlh.holerord.data.model.MailFolder
import com.xiaoxlh.holerord.data.model.MailMessage
import com.xiaoxlh.holerord.data.model.MailSecurity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Date
import java.util.Properties
import javax.mail.Address
import javax.mail.FetchProfile
import javax.mail.Flags
import javax.mail.Folder
import javax.mail.Message
import javax.mail.Multipart
import javax.mail.Part
import javax.mail.Session
import javax.mail.Store
import javax.mail.UIDFolder
import javax.mail.internet.InternetAddress
import javax.mail.internet.MimeMessage
import javax.mail.internet.MimeUtility
import javax.mail.search.BodyTerm
import javax.mail.search.FromStringTerm
import javax.mail.search.OrTerm
import javax.mail.search.SubjectTerm

data class LoadedMessageBody(
    val textBody: String,
    val htmlBody: String,
    val snippet: String,
    val attachments: List<MailAttachment>
)

/**
 * Direct IMAP4rev1 + SMTP mail engine backed by com.sun.mail:android-mail.
 * All operations execute on Dispatchers.IO with strict watch-friendly timeouts.
 */
class ImapSmtpClient {

    suspend fun testConnection(account: MailAccount, password: String) = withContext(Dispatchers.IO) {
        // 1. Test IMAP login
        withImapStore(account, password) { store ->
            val inbox = store.getFolder("INBOX")
            if (inbox.exists()) {
                inbox.open(Folder.READ_ONLY)
                inbox.close(false)
            }
        }
        // 2. Test SMTP auth/connect
        val session = createSmtpSession(account)
        val protocol = if (account.smtpSecurity == MailSecurity.SSL_TLS) "smtps" else "smtp"
        val transport = session.getTransport(protocol)
        try {
            transport.connect(account.smtpHost, account.smtpPort, account.username, password)
        } finally {
            runCatching { transport.close() }
        }
    }

    suspend fun fetchFolders(account: MailAccount, password: String): List<MailFolder> =
        withContext(Dispatchers.IO) {
            withImapStore(account, password) { store ->
                val rawFolders = runCatching { store.defaultFolder.list("*") }
                    .getOrElse { store.defaultFolder.list() }
                val result = mutableListOf<MailFolder>()
                for (folder in rawFolders) {
                    if ((folder.type and Folder.HOLDS_MESSAGES) == 0) continue
                    val attrs = (folder as? IMAPFolder)?.attributes?.toList().orEmpty()
                    val role = FolderRole.detect(folder.fullName, attrs)
                    val unread = runCatching { folder.unreadMessageCount }.getOrDefault(0).coerceAtLeast(0)
                    val total = runCatching { folder.messageCount }.getOrDefault(0).coerceAtLeast(0)
                    result += MailFolder(
                        accountId = account.id,
                        remoteName = folder.fullName,
                        displayName = folder.name.ifBlank { folder.fullName },
                        role = role,
                        unreadCount = unread,
                        totalCount = total
                    )
                }
                if (result.none { it.role == FolderRole.INBOX }) {
                    result.add(
                        0,
                        MailFolder(
                            accountId = account.id,
                            remoteName = "INBOX",
                            displayName = "INBOX",
                            role = FolderRole.INBOX
                        )
                    )
                }
                result
            }
        }

    suspend fun fetchFolderHeaders(
        account: MailAccount,
        password: String,
        folderRemoteName: String,
        limit: Int = 50
    ): List<MailMessage> = withContext(Dispatchers.IO) {
        withImapStore(account, password) { store ->
            val folder = store.getFolder(folderRemoteName)
            if (!folder.exists()) return@withImapStore emptyList()
            folder.open(Folder.READ_ONLY)
            try {
                val total = folder.messageCount
                if (total <= 0) return@withImapStore emptyList()
                val start = (total - limit + 1).coerceAtLeast(1)
                val rawMessages = folder.getMessages(start, total)
                val profile = FetchProfile().apply {
                    add(FetchProfile.Item.ENVELOPE)
                    add(FetchProfile.Item.FLAGS)
                    add(FetchProfile.Item.CONTENT_INFO)
                    if (folder is UIDFolder) add(UIDFolder.FetchProfileItem.UID)
                }
                folder.fetch(rawMessages, profile)

                val uidFolder = folder as? UIDFolder
                rawMessages.reversed().mapNotNull { msg ->
                    runCatching { mapHeader(account.id, folderRemoteName, uidFolder, msg) }.getOrNull()
                }
            } finally {
                runCatching { folder.close(false) }
            }
        }
    }

    suspend fun fetchMessageBody(
        account: MailAccount,
        password: String,
        folderRemoteName: String,
        uid: Long,
        localMessageId: Long
    ): LoadedMessageBody = withContext(Dispatchers.IO) {
        withImapStore(account, password) { store ->
            val folder = store.getFolder(folderRemoteName) as? IMAPFolder
                ?: error("IMAP folder unavailable: $folderRemoteName")
            folder.open(Folder.READ_ONLY)
            try {
                val msg = folder.getMessageByUID(uid) ?: error("Message UID $uid not found on server")
                val extracted = extractParts(msg, localMessageId)
                val plain = when {
                    extracted.textBody.isNotBlank() -> extracted.textBody.trim()
                    extracted.htmlBody.isNotBlank() -> RichHtmlParser.toPlainText(extracted.htmlBody)
                    else -> ""
                }
                LoadedMessageBody(
                    textBody = plain,
                    htmlBody = extracted.htmlBody,
                    snippet = RichHtmlParser.makeSnippet(plain),
                    attachments = extracted.attachments
                )
            } finally {
                runCatching { folder.close(false) }
            }
        }
    }

    suspend fun downloadAttachment(
        account: MailAccount,
        password: String,
        folderRemoteName: String,
        uid: Long,
        targetPartIndex: Int,
        destFile: File
    ): File = withContext(Dispatchers.IO) {
        withImapStore(account, password) { store ->
            val folder = store.getFolder(folderRemoteName) as? IMAPFolder
                ?: error("IMAP folder unavailable")
            folder.open(Folder.READ_ONLY)
            try {
                val msg = folder.getMessageByUID(uid) ?: error("Message not found")
                val parts = mutableListOf<Part>()
                collectAttachmentParts(msg, parts)
                val part = parts.getOrNull(targetPartIndex) ?: error("Attachment part not found")
                destFile.parentFile?.mkdirs()
                part.inputStream.use { input ->
                    destFile.outputStream().use { output -> input.copyTo(output) }
                }
                destFile
            } finally {
                runCatching { folder.close(false) }
            }
        }
    }

    suspend fun setFlag(
        account: MailAccount,
        password: String,
        folderRemoteName: String,
        uid: Long,
        flag: Flags.Flag,
        value: Boolean
    ) = withContext(Dispatchers.IO) {
        withImapStore(account, password) { store ->
            val folder = store.getFolder(folderRemoteName) as? IMAPFolder ?: return@withImapStore
            folder.open(Folder.READ_WRITE)
            try {
                val msg = folder.getMessageByUID(uid) ?: return@withImapStore
                msg.setFlag(flag, value)
            } finally {
                runCatching { folder.close(false) }
            }
        }
    }

    suspend fun moveOrDeleteMessage(
        account: MailAccount,
        password: String,
        sourceFolderName: String,
        uid: Long,
        targetFolderName: String?
    ) = withContext(Dispatchers.IO) {
        withImapStore(account, password) { store ->
            val src = store.getFolder(sourceFolderName) as? IMAPFolder ?: return@withImapStore
            src.open(Folder.READ_WRITE)
            try {
                val msg = src.getMessageByUID(uid) ?: return@withImapStore
                if (targetFolderName != null && targetFolderName != sourceFolderName) {
                    val dst = store.getFolder(targetFolderName)
                    if (dst.exists()) {
                        src.copyMessages(arrayOf(msg), dst)
                    }
                }
                msg.setFlag(Flags.Flag.DELETED, true)
                src.expunge()
            } finally {
                runCatching { src.close(true) }
            }
        }
    }

    suspend fun searchFolder(
        account: MailAccount,
        password: String,
        folderRemoteName: String,
        query: String,
        limit: Int = 40
    ): List<MailMessage> = withContext(Dispatchers.IO) {
        withImapStore(account, password) { store ->
            val folder = store.getFolder(folderRemoteName)
            if (!folder.exists()) return@withImapStore emptyList()
            folder.open(Folder.READ_ONLY)
            try {
                val term = OrTerm(
                    arrayOf(
                        SubjectTerm(query),
                        FromStringTerm(query),
                        BodyTerm(query)
                    )
                )
                val matches = folder.search(term).takeLast(limit)
                if (matches.isEmpty()) return@withImapStore emptyList()
                val arr = matches.toTypedArray()
                val profile = FetchProfile().apply {
                    add(FetchProfile.Item.ENVELOPE)
                    add(FetchProfile.Item.FLAGS)
                    add(FetchProfile.Item.CONTENT_INFO)
                    if (folder is UIDFolder) add(UIDFolder.FetchProfileItem.UID)
                }
                folder.fetch(arr, profile)
                val uidFolder = folder as? UIDFolder
                arr.reversed().mapNotNull { msg ->
                    runCatching { mapHeader(account.id, folderRemoteName, uidFolder, msg) }.getOrNull()
                }
            } finally {
                runCatching { folder.close(false) }
            }
        }
    }

    suspend fun sendEmail(
        account: MailAccount,
        password: String,
        to: String,
        cc: String,
        subject: String,
        body: String,
        inReplyTo: String = "",
        sentFolderRemoteName: String? = null
    ) = withContext(Dispatchers.IO) {
        val session = createSmtpSession(account)
        val message = MimeMessage(session).apply {
            val sender = if (account.displayName.isNotBlank()) {
                InternetAddress(account.email, account.displayName, "UTF-8")
            } else {
                InternetAddress(account.email)
            }
            setFrom(sender)
            setRecipients(Message.RecipientType.TO, InternetAddress.parse(to, false))
            if (cc.isNotBlank()) {
                setRecipients(Message.RecipientType.CC, InternetAddress.parse(cc, false))
            }
            setSubject(subject, "UTF-8")
            setText(body, "UTF-8")
            sentDate = Date()
            if (inReplyTo.isNotBlank()) {
                setHeader("In-Reply-To", inReplyTo)
                setHeader("References", inReplyTo)
            }
            setFlag(Flags.Flag.SEEN, true)
        }

        val protocol = if (account.smtpSecurity == MailSecurity.SSL_TLS) "smtps" else "smtp"
        val transport = session.getTransport(protocol)
        try {
            transport.connect(account.smtpHost, account.smtpPort, account.username, password)
            transport.sendMessage(message, message.allRecipients)
        } finally {
            runCatching { transport.close() }
        }

        // Best-effort append to IMAP Sent folder (some providers like Gmail/QQ auto-save Sent)
        if (!sentFolderRemoteName.isNullOrBlank() && account.providerId !in setOf("gmail", "qq")) {
            runCatching {
                withImapStore(account, password) { store ->
                    val sentFolder = store.getFolder(sentFolderRemoteName)
                    if (sentFolder.exists()) {
                        sentFolder.open(Folder.READ_WRITE)
                        try {
                            sentFolder.appendMessages(arrayOf(message))
                        } finally {
                            runCatching { sentFolder.close(false) }
                        }
                    }
                }
            }
        }
    }

    // ── Internals ───────────────────────────────────────────────────────────────

    private inline fun <T> withImapStore(
        account: MailAccount,
        password: String,
        block: (Store) -> T
    ): T {
        val protocol = if (account.imapSecurity == MailSecurity.SSL_TLS) "imaps" else "imap"
        val props = Properties().apply {
            put("mail.store.protocol", protocol)
            put("mail.$protocol.host", account.imapHost)
            put("mail.$protocol.port", account.imapPort.toString())
            put("mail.$protocol.connectiontimeout", TIMEOUT_MS)
            put("mail.$protocol.timeout", TIMEOUT_MS)
            put("mail.$protocol.writetimeout", TIMEOUT_MS)
            if (account.imapSecurity == MailSecurity.SSL_TLS) {
                put("mail.$protocol.ssl.enable", "true")
                put("mail.$protocol.ssl.protocols", "TLSv1.2 TLSv1.3")
            } else if (account.imapSecurity == MailSecurity.STARTTLS) {
                put("mail.$protocol.starttls.enable", "true")
                put("mail.$protocol.starttls.required", "true")
            }
            if (account.authType == AuthType.XOAUTH2) {
                put("mail.$protocol.auth.mechanisms", "XOAUTH2")
                put("mail.$protocol.auth.xoauth2.disable", "false")
                put("mail.$protocol.sasl.enable", "false")
                put("mail.$protocol.auth.login.disable", "true")
                put("mail.$protocol.auth.plain.disable", "true")
                put("mail.$protocol.auth.ntlm.disable", "true")
            }
        }
        val session = Session.getInstance(props)
        val store = session.getStore(protocol)
        try {
            store.connect(account.imapHost, account.imapPort, account.username, password)
            return block(store)
        } finally {
            runCatching { store.close() }
        }
    }

    private fun createSmtpSession(account: MailAccount): Session {
        val protocol = if (account.smtpSecurity == MailSecurity.SSL_TLS) "smtps" else "smtp"
        val props = Properties().apply {
            put("mail.transport.protocol", protocol)
            put("mail.$protocol.host", account.smtpHost)
            put("mail.$protocol.port", account.smtpPort.toString())
            put("mail.$protocol.auth", "true")
            put("mail.$protocol.connectiontimeout", TIMEOUT_MS)
            put("mail.$protocol.timeout", TIMEOUT_MS)
            put("mail.$protocol.writetimeout", TIMEOUT_MS)
            if (account.smtpSecurity == MailSecurity.SSL_TLS) {
                put("mail.$protocol.ssl.enable", "true")
                put("mail.$protocol.ssl.protocols", "TLSv1.2 TLSv1.3")
            } else if (account.smtpSecurity == MailSecurity.STARTTLS) {
                put("mail.$protocol.starttls.enable", "true")
                put("mail.$protocol.starttls.required", "true")
            }
            if (account.authType == AuthType.XOAUTH2) {
                put("mail.$protocol.auth.mechanisms", "XOAUTH2")
                put("mail.$protocol.auth.xoauth2.disable", "false")
                put("mail.$protocol.sasl.enable", "false")
                put("mail.$protocol.auth.login.disable", "true")
                put("mail.$protocol.auth.plain.disable", "true")
                put("mail.$protocol.auth.ntlm.disable", "true")
            }
        }
        return Session.getInstance(props)
    }

    private fun mapHeader(
        accountId: Long,
        folderRemoteName: String,
        uidFolder: UIDFolder?,
        msg: Message
    ): MailMessage {
        val uid = uidFolder?.getUID(msg) ?: msg.messageNumber.toLong()
        val fromAddr = msg.from?.firstOrNull() as? InternetAddress
        val fromName = decodeHeader(fromAddr?.personal.orEmpty())
        val fromEmail = fromAddr?.address ?: msg.from?.firstOrNull()?.toString().orEmpty()
        val subject = decodeHeader(msg.subject.orEmpty())
        val toList = formatAddresses(msg.getRecipients(Message.RecipientType.TO))
        val ccList = formatAddresses(msg.getRecipients(Message.RecipientType.CC))
        val flags = msg.flags
        val sentAt = (msg.sentDate ?: msg.receivedDate ?: Date()).time
        val messageId = (msg as? MimeMessage)?.messageID.orEmpty()
        val hasAttachments = runCatching {
            msg.isMimeType("multipart/mixed") || msg.isMimeType("multipart/related")
        }.getOrDefault(false)

        return MailMessage(
            accountId = accountId,
            folderRemoteName = folderRemoteName,
            uid = uid,
            messageIdHeader = messageId,
            fromName = fromName,
            fromEmail = fromEmail,
            toAddresses = toList,
            ccAddresses = ccList,
            subject = subject,
            snippet = "",
            sentAt = sentAt,
            isRead = flags.contains(Flags.Flag.SEEN),
            isStarred = flags.contains(Flags.Flag.FLAGGED),
            hasAttachments = hasAttachments,
            isBodyLoaded = false
        )
    }

    private data class ExtractedContent(
        val textBody: String,
        val htmlBody: String,
        val attachments: List<MailAttachment>
    )

    private fun extractParts(part: Part, messageId: Long): ExtractedContent {
        val textBuilder = StringBuilder()
        val htmlBuilder = StringBuilder()
        val attachments = mutableListOf<MailAttachment>()
        var partCounter = 0

        fun walk(current: Part) {
            val disposition = current.disposition?.lowercase().orEmpty()
            val fileName = current.fileName?.let { decodeHeader(it) }
            val isAttachment = disposition == Part.ATTACHMENT ||
                (fileName != null && !current.isMimeType("text/plain") && !current.isMimeType("text/html"))

            when {
                isAttachment -> {
                    attachments += MailAttachment(
                        messageId = messageId,
                        fileName = fileName ?: "attachment_${partCounter + 1}",
                        mimeType = current.contentType.substringBefore(';').trim(),
                        sizeBytes = current.size.toLong().coerceAtLeast(0L),
                        partIndex = partCounter++
                    )
                }
                current.isMimeType("text/plain") -> {
                    val content = runCatching { current.content?.toString().orEmpty() }.getOrDefault("")
                    if (content.isNotBlank()) {
                        if (textBuilder.isNotEmpty()) textBuilder.append("\n")
                        textBuilder.append(content)
                    }
                }
                current.isMimeType("text/html") -> {
                    val content = runCatching { current.content?.toString().orEmpty() }.getOrDefault("")
                    if (content.isNotBlank()) {
                        if (htmlBuilder.isNotEmpty()) htmlBuilder.append("\n")
                        htmlBuilder.append(content)
                    }
                }
                current.isMimeType("multipart/*") -> {
                    val mp = runCatching { current.content as? Multipart }.getOrNull() ?: return
                    for (i in 0 until mp.count) {
                        walk(mp.getBodyPart(i))
                    }
                }
            }
        }

        walk(part)
        return ExtractedContent(textBuilder.toString(), htmlBuilder.toString(), attachments)
    }

    private fun collectAttachmentParts(current: Part, out: MutableList<Part>) {
        val disposition = current.disposition?.lowercase().orEmpty()
        val fileName = current.fileName
        val isAttachment = disposition == Part.ATTACHMENT ||
            (fileName != null && !current.isMimeType("text/plain") && !current.isMimeType("text/html"))
        if (isAttachment) {
            out += current
        } else if (current.isMimeType("multipart/*")) {
            val mp = runCatching { current.content as? Multipart }.getOrNull() ?: return
            for (i in 0 until mp.count) {
                collectAttachmentParts(mp.getBodyPart(i), out)
            }
        }
    }

    private fun formatAddresses(addresses: Array<Address>?): String =
        addresses?.joinToString(", ") { addr ->
            val ia = addr as? InternetAddress
            if (ia != null && !ia.personal.isNullOrBlank()) {
                "${decodeHeader(ia.personal)} <${ia.address}>"
            } else {
                ia?.address ?: addr.toString()
            }
        }.orEmpty()

    private fun decodeHeader(raw: String): String {
        if (raw.isBlank()) return ""
        return runCatching { MimeUtility.decodeText(raw) }.getOrDefault(raw)
    }

    private companion object {
        const val TIMEOUT_MS = "18000"
    }
}
