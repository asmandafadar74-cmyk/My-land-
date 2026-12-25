package com.example.data.download

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.example.domain.model.DownloadRecord
import kotlinx.coroutines.suspendCancellableCoroutine
import java.io.File
import kotlin.coroutines.resume

data class PendingMediaTarget(
    val uri: Uri,
    val legacyFile: File? = null,
    val isVideo: Boolean
)

/**
 * Handles MediaStore atomic saves (IS_PENDING on API 29+) and safe Android 8.0-9.0 legacy fallback.
 * Strictly stores photos in InstaOne/Images and videos in InstaOne/Videos.
 */
object MediaStoreHelper {

    const val IMAGES_RELATIVE_PATH = "Pictures/InstaOne/Images"
    const val VIDEOS_RELATIVE_PATH = "Movies/InstaOne/Videos"

    fun relativePathFor(isVideo: Boolean): String {
        return if (isVideo) VIDEOS_RELATIVE_PATH else IMAGES_RELATIVE_PATH
    }

    fun friendlyFolderFor(isVideo: Boolean): String {
        return if (isVideo) "InstaOne/Videos" else "InstaOne/Images"
    }

    fun createPendingTarget(
        context: Context,
        displayName: String,
        mimeType: String,
        isVideo: Boolean
    ): PendingMediaTarget {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val collection = if (isVideo) {
                MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            } else {
                MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            }
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, displayName)
                put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
                put(MediaStore.MediaColumns.RELATIVE_PATH, relativePathFor(isVideo))
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
            val uri = context.contentResolver.insert(collection, values)
                ?: error("Unable to create MediaStore entry for $displayName")
            PendingMediaTarget(uri = uri, isVideo = isVideo)
        } else {
            val baseDir = if (isVideo) {
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES)
            } else {
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES)
            }
            val targetDir = File(baseDir, if (isVideo) "InstaOne/Videos" else "InstaOne/Images")
            if (!targetDir.exists() && !targetDir.mkdirs()) {
                // Fallback to app-specific external dir if legacy public dir is unavailable
                val fallbackBase = context.getExternalFilesDir(
                    if (isVideo) Environment.DIRECTORY_MOVIES else Environment.DIRECTORY_PICTURES
                ) ?: context.filesDir
                val fallbackDir = File(fallbackBase, if (isVideo) "InstaOne/Videos" else "InstaOne/Images")
                fallbackDir.mkdirs()
                val file = File(fallbackDir, displayName)
                return PendingMediaTarget(uri = Uri.fromFile(file), legacyFile = file, isVideo = isVideo)
            }
            val file = File(targetDir, displayName)
            PendingMediaTarget(uri = Uri.fromFile(file), legacyFile = file, isVideo = isVideo)
        }
    }

    suspend fun finalizeTarget(
        context: Context,
        target: PendingMediaTarget,
        mimeType: String
    ): Uri {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.IS_PENDING, 0)
            }
            context.contentResolver.update(target.uri, values, null, null)
            target.uri
        } else {
            val file = target.legacyFile ?: return target.uri
            suspendCancellableCoroutine { cont ->
                MediaScannerConnection.scanFile(
                    context,
                    arrayOf(file.absolutePath),
                    arrayOf(mimeType)
                ) { _, scannedUri ->
                    if (cont.isActive) {
                        cont.resume(scannedUri ?: target.uri)
                    }
                }
            }
        }
    }

    fun cleanupFailedTarget(context: Context, target: PendingMediaTarget?) {
        target ?: return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                context.contentResolver.delete(target.uri, null, null)
            } else {
                target.legacyFile?.delete()
            }
        }
    }

    fun uriExists(context: Context, uriString: String?): Boolean {
        if (uriString.isNullOrBlank()) return false
        val uri = runCatching { Uri.parse(uriString) }.getOrNull() ?: return false
        return runCatching {
            context.contentResolver.openFileDescriptor(uri, "r")?.use { true } ?: false
        }.getOrDefault(false)
    }

    fun deleteMedia(context: Context, uriString: String?): Boolean {
        if (uriString.isNullOrBlank()) return false
        val uri = runCatching { Uri.parse(uriString) }.getOrNull() ?: return false
        return runCatching {
            if (uri.scheme == "file") {
                File(uri.path ?: return false).delete()
            } else {
                context.contentResolver.delete(uri, null, null) > 0
            }
        }.getOrDefault(false)
    }

    fun shareMedia(context: Context, record: DownloadRecord): Boolean {
        val uri = record.mediaStoreUri?.let { runCatching { Uri.parse(it) }.getOrNull() } ?: return false
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = record.mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(sendIntent, "Share ${record.fileName}").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(chooser)
            true
        }.getOrDefault(false)
    }

    fun openInGallery(context: Context, record: DownloadRecord): Boolean {
        val uri = record.mediaStoreUri?.let { runCatching { Uri.parse(it) }.getOrNull() } ?: return false
        val viewIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, record.mimeType)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(viewIntent)
            true
        }.getOrDefault(false)
    }

    fun formatBytes(bytes: Long): String {
        if (bytes <= 0L) return "—"
        val kb = bytes / 1024.0
        val mb = kb / 1024.0
        return when {
            mb >= 1.0 -> String.format("%.1f MB", mb)
            kb >= 1.0 -> String.format("%.0f KB", kb)
            else -> "$bytes B"
        }
    }
}
