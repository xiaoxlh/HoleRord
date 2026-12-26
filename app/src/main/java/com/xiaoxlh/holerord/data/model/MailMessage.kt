package com.xiaoxlh.holerord.data.model

data class MailMessage(
    val id: Long = 0L,
    val accountId: Long,
    val folderRemoteName: String,
    val uid: Long,
    val messageIdHeader: String = "",
    val fromName: String,
    val fromEmail: String,
    val toAddresses: String,
    val ccAddresses: String = "",
    val subject: String,
    val snippet: String,
    val textBody: String = "",
    val htmlBody: String = "",
    val sentAt: Long,
    val isRead: Boolean = false,
    val isStarred: Boolean = false,
    val hasAttachments: Boolean = false,
    val isBodyLoaded: Boolean = false
) {
    val senderLabel: String
        get() = fromName.ifBlank { fromEmail.substringBefore('@').ifBlank { fromEmail } }
}

data class MailAttachment(
    val id: Long = 0L,
    val messageId: Long,
    val fileName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val partIndex: Int
) {
    val formattedSize: String
        get() = when {
            sizeBytes < 1024L -> "${sizeBytes} B"
            sizeBytes < 1024L * 1024L -> "${sizeBytes / 1024L} KB"
            else -> String.format("%.1f MB", sizeBytes / (1024.0 * 1024.0))
        }
}

data class DraftMessage(
    val id: Long = 0L,
    val accountId: Long,
    val toAddresses: String,
    val ccAddresses: String = "",
    val subject: String,
    val body: String,
    val inReplyTo: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)
