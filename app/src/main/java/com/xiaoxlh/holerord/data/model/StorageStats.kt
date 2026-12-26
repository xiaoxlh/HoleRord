package com.xiaoxlh.holerord.data.model

data class StorageStats(
    val databaseBytes: Long,
    val attachmentCacheBytes: Long,
    val otherCacheBytes: Long,
    val settingsBytes: Long,
    val messageCount: Int,
    val bodyLoadedCount: Int,
    val draftCount: Int
) {
    val totalBytes: Long
        get() = databaseBytes + attachmentCacheBytes + otherCacheBytes + settingsBytes
}

enum class StorageCleanAction {
    ATTACHMENT_CACHE,
    OTHER_CACHE,
    MESSAGE_BODIES,
    ALL_MAIL,
    DRAFTS
}
