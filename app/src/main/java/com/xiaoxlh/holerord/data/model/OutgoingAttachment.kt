package com.xiaoxlh.holerord.data.model

import java.util.Locale

data class OutgoingAttachment(
    val id: String,
    val localPath: String,
    val fileName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val isTempCopy: Boolean = false
) {
    val formattedSize: String
        get() = when {
            sizeBytes < 1024L -> "$sizeBytes B"
            sizeBytes < 1024L * 1024L -> "${sizeBytes / 1024L} KB"
            else -> String.format(Locale.US, "%.1f MB", sizeBytes / (1024.0 * 1024.0))
        }
}
