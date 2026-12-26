package com.xiaoxlh.holerord.data.model

enum class FolderRole(val sortOrder: Int) {
    INBOX(0),
    STARRED(1),
    SENT(2),
    DRAFTS(3),
    ARCHIVE(4),
    TRASH(5),
    SPAM(6),
    CUSTOM(7);

    companion object {
        fun fromName(value: String?): FolderRole =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: CUSTOM

        /**
         * Resolves folder role from RFC 6154 IMAP special-use attributes first,
         * then falls back to common English and Chinese folder names.
         */
        fun detect(remoteName: String, attributes: Collection<String> = emptyList()): FolderRole {
            val attrs = attributes.map { it.lowercase() }
            if (attrs.any { it == "\\inbox" }) return INBOX
            if (attrs.any { it == "\\sent" }) return SENT
            if (attrs.any { it == "\\drafts" }) return DRAFTS
            if (attrs.any { it == "\\trash" }) return TRASH
            if (attrs.any { it == "\\junk" }) return SPAM
            if (attrs.any { it == "\\archive" || it == "\\all" }) return ARCHIVE
            if (attrs.any { it == "\\flagged" }) return STARRED

            val leaf = remoteName.substringAfterLast('/').substringAfterLast('.').trim().lowercase()
            return when {
                leaf == "inbox" || leaf == "收件箱" -> INBOX
                leaf in setOf("sent", "sent messages", "sent items", "sent mail", "已发送") -> SENT
                leaf in setOf("drafts", "draft", "草稿箱", "草稿") -> DRAFTS
                leaf in setOf("trash", "deleted", "deleted messages", "deleted items", "bin", "已删除", "垃圾箱") -> TRASH
                leaf in setOf("junk", "spam", "junk e-mail", "垃圾邮件") -> SPAM
                leaf in setOf("archive", "all mail", "归档", "所有邮件") -> ARCHIVE
                leaf in setOf("starred", "flagged", "星标邮件") -> STARRED
                else -> CUSTOM
            }
        }
    }
}

data class MailFolder(
    val id: Long = 0L,
    val accountId: Long,
    val remoteName: String,
    val displayName: String,
    val role: FolderRole,
    val unreadCount: Int = 0,
    val totalCount: Int = 0,
    val uidValidity: Long = 0L
)
