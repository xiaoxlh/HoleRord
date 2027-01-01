package com.xiaoxlh.holerord.data

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.provider.Settings
import android.util.Size
import android.webkit.MimeTypeMap
import androidx.core.content.ContextCompat
import com.xiaoxlh.holerord.BuildConfig
import com.xiaoxlh.holerord.data.model.OutgoingAttachment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import java.util.UUID

data class LocalMediaItem(
    val id: Long,
    val contentUri: Uri,
    val displayName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val dateModifiedSec: Long,
    val isVideo: Boolean,
    val durationMs: Long = 0L
) {
    val formattedSize: String
        get() = when {
            sizeBytes < 1024L -> "$sizeBytes B"
            sizeBytes < 1024L * 1024L -> "${sizeBytes / 1024L} KB"
            else -> String.format(Locale.US, "%.1f MB", sizeBytes / (1024.0 * 1024.0))
        }

    val formattedDuration: String
        get() {
            if (!isVideo || durationMs <= 0L) return ""
            val totalSec = durationMs / 1000L
            val mins = totalSec / 60L
            val secs = totalSec % 60L
            return String.format(Locale.US, "%d:%02d", mins, secs)
        }
}

object AttachmentPickerHelper {

    const val MAX_TOTAL_ATTACHMENT_BYTES = 25L * 1024L * 1024L

    fun createSystemMediaIntent(context: Context): Intent {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val photoPicker = Intent(MediaStore.ACTION_PICK_IMAGES).apply {
                type = "*/*"
            }
            if (context.packageManager.resolveActivity(photoPicker, PackageManager.MATCH_DEFAULT_ONLY) != null) {
                return photoPicker
            }
        }
        val getContent = Intent(Intent.ACTION_GET_CONTENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "*/*"
            putExtra(Intent.EXTRA_MIME_TYPES, arrayOf("image/*", "video/*"))
        }
        if (context.packageManager.resolveActivity(getContent, PackageManager.MATCH_DEFAULT_ONLY) != null) {
            return getContent
        }
        return Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI).apply {
            type = "image/* video/*"
        }
    }

    fun hasSystemMediaPicker(context: Context): Boolean {
        val intent = createSystemMediaIntent(context)
        return context.packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY) != null
    }

    fun createSystemFileIntent(): Intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
        addCategory(Intent.CATEGORY_OPENABLE)
        type = "*/*"
    }

    fun hasSystemFilePicker(context: Context): Boolean =
        context.packageManager.resolveActivity(createSystemFileIntent(), PackageManager.MATCH_DEFAULT_ONLY) != null

    fun requiredMediaPermissions(): Array<String> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        arrayOf(Manifest.permission.READ_MEDIA_IMAGES, Manifest.permission.READ_MEDIA_VIDEO)
    } else {
        arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
    }

    fun hasMediaPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val hasImg = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_IMAGES) ==
                PackageManager.PERMISSION_GRANTED
            val hasVid = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_VIDEO) ==
                PackageManager.PERMISSION_GRANTED
            val hasPartial = Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED) ==
                PackageManager.PERMISSION_GRANTED
            hasImg || hasVid || hasPartial
        } else {
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_EXTERNAL_STORAGE) ==
                PackageManager.PERMISSION_GRANTED
        }
    }

    fun mediaAdbCommand(
        packageName: String = BuildConfig.APPLICATION_ID,
        sdkInt: Int = Build.VERSION.SDK_INT
    ): String = if (sdkInt >= Build.VERSION_CODES.TIRAMISU) {
        "adb shell pm grant $packageName android.permission.READ_MEDIA_IMAGES\n" +
            "adb shell pm grant $packageName android.permission.READ_MEDIA_VIDEO"
    } else {
        "adb shell pm grant $packageName android.permission.READ_EXTERNAL_STORAGE"
    }

    fun mediaShellCommand(
        packageName: String = BuildConfig.APPLICATION_ID,
        sdkInt: Int = Build.VERSION.SDK_INT
    ): String = if (sdkInt >= Build.VERSION_CODES.TIRAMISU) {
        "pm grant $packageName android.permission.READ_MEDIA_IMAGES\n" +
            "pm grant $packageName android.permission.READ_MEDIA_VIDEO"
    } else {
        "pm grant $packageName android.permission.READ_EXTERNAL_STORAGE"
    }

    fun isScopedStorageAndroid(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R

    fun hasFullFileAccess(context: Context): Boolean = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        runCatching { Environment.isExternalStorageManager() }.getOrDefault(false)
    } else {
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_EXTERNAL_STORAGE) ==
            PackageManager.PERMISSION_GRANTED
    }

    fun allFilesAdbCommand(
        packageName: String = BuildConfig.APPLICATION_ID,
        sdkInt: Int = Build.VERSION.SDK_INT
    ): String = if (sdkInt >= Build.VERSION_CODES.R) {
        "adb shell appops set $packageName MANAGE_EXTERNAL_STORAGE allow"
    } else {
        "adb shell pm grant $packageName android.permission.READ_EXTERNAL_STORAGE"
    }

    fun allFilesShellCommand(
        packageName: String = BuildConfig.APPLICATION_ID,
        sdkInt: Int = Build.VERSION.SDK_INT
    ): String = if (sdkInt >= Build.VERSION_CODES.R) {
        "appops set $packageName MANAGE_EXTERNAL_STORAGE allow"
    } else {
        "pm grant $packageName android.permission.READ_EXTERNAL_STORAGE"
    }

    fun openAllFilesAccessSettings(context: Context): Boolean {
        val candidates = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                add(
                    Intent(
                        Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                        Uri.parse("package:${context.packageName}")
                    )
                )
                add(Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION))
            }
            add(
                Intent(
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.parse("package:${context.packageName}")
                )
            )
        }
        for (intent in candidates) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            val launched = runCatching {
                context.startActivity(intent)
                true
            }.getOrDefault(false)
            if (launched) return true
        }
        return false
    }

    fun openAppDetailsSettings(context: Context): Boolean = runCatching {
        context.startActivity(
            Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:${context.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
        true
    }.getOrDefault(false)

    suspend fun stageFromUri(context: Context, uri: Uri): OutgoingAttachment? = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            var displayName = ""
            var queriedSize = -1L
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val nameIdx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = c.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0 && !c.isNull(nameIdx)) displayName = c.getString(nameIdx)
                    if (sizeIdx >= 0 && !c.isNull(sizeIdx)) queriedSize = c.getLong(sizeIdx)
                }
            }
            val mimeType = resolver.getType(uri)
                ?: guessMimeFromName(displayName)
                ?: "application/octet-stream"
            val extFromMime = MimeTypeMap.getSingleton().getExtensionFromMimeType(mimeType)
            val finalName = displayName.ifBlank {
                val base = uri.lastPathSegment?.substringAfterLast('/')?.take(40).orEmpty().ifBlank { "attachment" }
                if (base.contains('.') || extFromMime.isNullOrBlank()) base else "$base.$extFromMime"
            }
            val safeName = finalName.replace(Regex("[^a-zA-Z0-9._\\-\\u4E00-\\u9FFF]"), "_")
            val outDir = File(context.cacheDir, "outgoing_attachments").apply { mkdirs() }
            val destFile = File(outDir, "${UUID.randomUUID()}_$safeName")
            resolver.openInputStream(uri)?.use { input ->
                destFile.outputStream().use { output -> input.copyTo(output) }
            } ?: return@runCatching null

            val actualSize = destFile.length().takeIf { it > 0L } ?: queriedSize.coerceAtLeast(0L)
            OutgoingAttachment(
                id = UUID.randomUUID().toString(),
                localPath = destFile.absolutePath,
                fileName = finalName,
                mimeType = mimeType,
                sizeBytes = actualSize,
                isTempCopy = true
            )
        }.getOrNull()
    }

    fun fromLocalFile(file: File): OutgoingAttachment? {
        if (!file.exists() || !file.isFile || !file.canRead()) return null
        val mime = guessMimeFromName(file.name) ?: "application/octet-stream"
        return OutgoingAttachment(
            id = UUID.randomUUID().toString(),
            localPath = file.absolutePath,
            fileName = file.name,
            mimeType = mime,
            sizeBytes = file.length(),
            isTempCopy = false
        )
    }

    suspend fun queryLocalMedia(context: Context, limit: Int = 80): List<LocalMediaItem> = withContext(Dispatchers.IO) {
        val result = mutableListOf<LocalMediaItem>()
        val resolver = context.contentResolver

        runCatching {
            val imgProjection = arrayOf(
                MediaStore.Images.Media._ID,
                MediaStore.Images.Media.DISPLAY_NAME,
                MediaStore.Images.Media.MIME_TYPE,
                MediaStore.Images.Media.SIZE,
                MediaStore.Images.Media.DATE_MODIFIED
            )
            resolver.query(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                imgProjection,
                null,
                null,
                "${MediaStore.Images.Media.DATE_MODIFIED} DESC"
            )?.use { c ->
                val idCol = c.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
                val nameCol = c.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME)
                val mimeCol = c.getColumnIndexOrThrow(MediaStore.Images.Media.MIME_TYPE)
                val sizeCol = c.getColumnIndexOrThrow(MediaStore.Images.Media.SIZE)
                val dateCol = c.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_MODIFIED)
                var count = 0
                while (c.moveToNext() && count < limit) {
                    val id = c.getLong(idCol)
                    result += LocalMediaItem(
                        id = id,
                        contentUri = ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, id),
                        displayName = c.getString(nameCol) ?: "image_$id.jpg",
                        mimeType = c.getString(mimeCol) ?: "image/jpeg",
                        sizeBytes = c.getLong(sizeCol),
                        dateModifiedSec = c.getLong(dateCol),
                        isVideo = false
                    )
                    count++
                }
            }
        }

        runCatching {
            val vidProjection = arrayOf(
                MediaStore.Video.Media._ID,
                MediaStore.Video.Media.DISPLAY_NAME,
                MediaStore.Video.Media.MIME_TYPE,
                MediaStore.Video.Media.SIZE,
                MediaStore.Video.Media.DATE_MODIFIED,
                MediaStore.Video.Media.DURATION
            )
            resolver.query(
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                vidProjection,
                null,
                null,
                "${MediaStore.Video.Media.DATE_MODIFIED} DESC"
            )?.use { c ->
                val idCol = c.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
                val nameCol = c.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
                val mimeCol = c.getColumnIndexOrThrow(MediaStore.Video.Media.MIME_TYPE)
                val sizeCol = c.getColumnIndexOrThrow(MediaStore.Video.Media.SIZE)
                val dateCol = c.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_MODIFIED)
                val durCol = c.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
                var count = 0
                while (c.moveToNext() && count < limit) {
                    val id = c.getLong(idCol)
                    result += LocalMediaItem(
                        id = id,
                        contentUri = ContentUris.withAppendedId(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, id),
                        displayName = c.getString(nameCol) ?: "video_$id.mp4",
                        mimeType = c.getString(mimeCol) ?: "video/mp4",
                        sizeBytes = c.getLong(sizeCol),
                        dateModifiedSec = c.getLong(dateCol),
                        isVideo = true,
                        durationMs = c.getLong(durCol)
                    )
                    count++
                }
            }
        }

        result.sortedByDescending { it.dateModifiedSec }.take(limit)
    }

    @Suppress("DEPRECATION")
    suspend fun loadMediaThumbnail(context: Context, item: LocalMediaItem): Bitmap? = withContext(Dispatchers.IO) {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                context.contentResolver.loadThumbnail(item.contentUri, Size(96, 96), null)
            } else if (item.isVideo) {
                MediaStore.Video.Thumbnails.getThumbnail(
                    context.contentResolver,
                    item.id,
                    MediaStore.Video.Thumbnails.MICRO_KIND,
                    null
                )
            } else {
                MediaStore.Images.Thumbnails.getThumbnail(
                    context.contentResolver,
                    item.id,
                    MediaStore.Images.Thumbnails.MICRO_KIND,
                    null
                )
            }
        }.getOrNull()
    }

    suspend fun listDirectory(dir: File): List<File> = withContext(Dispatchers.IO) {
        runCatching {
            val entries = dir.listFiles() ?: return@runCatching emptyList()
            entries
                .filter { !it.name.startsWith(".") }
                .sortedWith(compareBy<File> { !it.isDirectory }.thenBy { it.name.lowercase(Locale.ROOT) })
        }.getOrDefault(emptyList())
    }

    suspend fun queryAccessibleDownloads(context: Context, limit: Int = 40): List<LocalMediaItem> =
        withContext(Dispatchers.IO) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return@withContext emptyList()
            val out = mutableListOf<LocalMediaItem>()
            runCatching {
                val projection = arrayOf(
                    MediaStore.Downloads._ID,
                    MediaStore.Downloads.DISPLAY_NAME,
                    MediaStore.Downloads.MIME_TYPE,
                    MediaStore.Downloads.SIZE,
                    MediaStore.Downloads.DATE_MODIFIED
                )
                context.contentResolver.query(
                    MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                    projection,
                    null,
                    null,
                    "${MediaStore.Downloads.DATE_MODIFIED} DESC"
                )?.use { c ->
                    val idCol = c.getColumnIndexOrThrow(MediaStore.Downloads._ID)
                    val nameCol = c.getColumnIndexOrThrow(MediaStore.Downloads.DISPLAY_NAME)
                    val mimeCol = c.getColumnIndexOrThrow(MediaStore.Downloads.MIME_TYPE)
                    val sizeCol = c.getColumnIndexOrThrow(MediaStore.Downloads.SIZE)
                    val dateCol = c.getColumnIndexOrThrow(MediaStore.Downloads.DATE_MODIFIED)
                    var count = 0
                    while (c.moveToNext() && count < limit) {
                        val id = c.getLong(idCol)
                        val mime = c.getString(mimeCol) ?: "application/octet-stream"
                        out += LocalMediaItem(
                            id = id,
                            contentUri = ContentUris.withAppendedId(MediaStore.Downloads.EXTERNAL_CONTENT_URI, id),
                            displayName = c.getString(nameCol) ?: "file_$id",
                            mimeType = mime,
                            sizeBytes = c.getLong(sizeCol),
                            dateModifiedSec = c.getLong(dateCol),
                            isVideo = mime.startsWith("video/")
                        )
                        count++
                    }
                }
            }
            out
        }

    fun formatFileSize(bytes: Long): String = when {
        bytes < 1024L -> "$bytes B"
        bytes < 1024L * 1024L -> "${bytes / 1024L} KB"
        else -> String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
    }

    private fun guessMimeFromName(fileName: String): String? {
        val ext = fileName.substringAfterLast('.', "").lowercase(Locale.ROOT)
        if (ext.isBlank()) return null
        return MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext)
    }
}
