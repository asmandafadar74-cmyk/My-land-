package com.example.data.download

import android.content.Context
import android.net.Uri
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.example.data.local.DownloadedMediaDao
import com.example.data.local.DownloadedMediaEntity
import com.example.data.local.SettingsPreferences
import com.example.data.local.toDomain
import com.example.domain.model.DownloadRecord
import com.example.domain.model.DownloadStatus
import com.example.domain.model.InstaMediaItem
import com.example.domain.model.MediaKind
import com.example.security.MediaUrlValidator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

sealed interface EnqueueResult {
    data class Started(val fileName: String) : EnqueueResult
    data class AlreadyDownloaded(val record: DownloadRecord) : EnqueueResult
    data class Rejected(val reason: String) : EnqueueResult
}

class DownloadRepository(
    private val context: Context,
    private val dao: DownloadedMediaDao,
    private val settingsPreferences: SettingsPreferences
) {
    private val workManager = WorkManager.getInstance(context)

    val allDownloads: Flow<List<DownloadRecord>> = dao.observeAll()
        .map { list -> list.map { it.toDomain() } }

    val completedDownloads: Flow<List<DownloadRecord>> = dao.observeCompleted()
        .map { list -> list.map { it.toDomain() } }

    fun observeById(mediaId: String): Flow<DownloadRecord?> = dao.observeById(mediaId)
        .map { it?.toDomain() }

    suspend fun enqueueDownload(item: InstaMediaItem): EnqueueResult {
        if (!item.isDownloadable) {
            return EnqueueResult.Rejected(
                item.restrictionReason ?: "This content cannot be downloaded."
            )
        }

        val settings = settingsPreferences.current()
        val existing = dao.getById(item.id)
        if (settings.preventDuplicates && existing != null && existing.status == DownloadStatus.COMPLETED.name) {
            if (MediaStoreHelper.uriExists(context, existing.mediaStoreUri)) {
                return EnqueueResult.AlreadyDownloaded(existing.toDomain())
            }
        }
        if (existing != null && (existing.status == DownloadStatus.DOWNLOADING.name || existing.status == DownloadStatus.QUEUED.name)) {
            return EnqueueResult.Rejected("Download already in progress.")
        }

        val isVideo = item.isVideoType
        val ext = if (isVideo) "mp4" else "jpg"
        val mimeType = if (isVideo) "video/mp4" else "image/jpeg"
        val safeName = MediaUrlValidator.sanitizeFileName(
            rawName = "instaone_${item.creatorUsername}_${item.id.takeLast(8)}",
            extension = ext
        )

        val sourceType: String
        val sourceValue: String
        val drawableResId = item.localDrawableResId ?: 0

        when {
            item.localDrawableResId != null -> {
                sourceType = MediaDownloadWorker.SOURCE_SAMPLE
                sourceValue = ""
            }
            !item.localContentUri.isNullOrBlank() -> {
                sourceType = MediaDownloadWorker.SOURCE_LOCAL_URI
                sourceValue = item.localContentUri
            }
            !item.remoteMediaUrl.isNullOrBlank() -> {
                if (!MediaUrlValidator.isSafeInstagramMediaUrl(item.remoteMediaUrl)) {
                    return EnqueueResult.Rejected("Source URL failed HTTPS security validation.")
                }
                sourceType = MediaDownloadWorker.SOURCE_REMOTE
                sourceValue = item.remoteMediaUrl
            }
            else -> return EnqueueResult.Rejected("No downloadable media stream available.")
        }

        val isRemote = sourceType == MediaDownloadWorker.SOURCE_REMOTE
        val networkType = when {
            !isRemote -> NetworkType.NOT_REQUIRED
            settings.wifiOnly -> NetworkType.UNMETERED
            else -> NetworkType.CONNECTED
        }

        val request = OneTimeWorkRequestBuilder<MediaDownloadWorker>()
            .setConstraints(Constraints.Builder().setRequiredNetworkType(networkType).build())
            .setInputData(
                workDataOf(
                    MediaDownloadWorker.KEY_MEDIA_ID to item.id,
                    MediaDownloadWorker.KEY_TITLE to item.creatorUsername,
                    MediaDownloadWorker.KEY_FILE_NAME to safeName,
                    MediaDownloadWorker.KEY_MIME_TYPE to mimeType,
                    MediaDownloadWorker.KEY_IS_VIDEO to isVideo,
                    MediaDownloadWorker.KEY_SOURCE_TYPE to sourceType,
                    MediaDownloadWorker.KEY_SOURCE_VALUE to sourceValue,
                    MediaDownloadWorker.KEY_DRAWABLE_RES_ID to drawableResId,
                    MediaDownloadWorker.KEY_NOTIFY to settings.notificationsEnabled
                )
            )
            .addTag(WORK_TAG_DOWNLOAD)
            .build()

        val now = System.currentTimeMillis()
        dao.upsert(
            DownloadedMediaEntity(
                mediaId = item.id,
                title = item.caption.ifBlank { item.creatorUsername },
                creatorUsername = item.creatorUsername,
                kind = item.kind.name,
                status = DownloadStatus.QUEUED.name,
                progressPercent = 0,
                bytesDownloaded = 0L,
                totalBytes = item.estimatedSizeBytes,
                fileName = safeName,
                relativePath = MediaStoreHelper.friendlyFolderFor(isVideo),
                mimeType = mimeType,
                mediaStoreUri = null,
                workRequestId = request.id.toString(),
                errorMessage = null,
                createdAtMillis = now,
                updatedAtMillis = now,
                fallbackDrawableResId = item.localDrawableResId
            )
        )

        workManager.enqueueUniqueWork(
            "download_${item.id}",
            ExistingWorkPolicy.KEEP,
            request
        )

        return EnqueueResult.Started(safeName)
    }

    suspend fun importLocalPickedMedia(uri: Uri): EnqueueResult {
        val mimeType = context.contentResolver.getType(uri) ?: "image/jpeg"
        val isVideo = mimeType.startsWith("video/")
        val id = "local_${UUID.randomUUID().toString().take(8)}"
        val item = InstaMediaItem(
            id = id,
            creatorUsername = "my.device",
            creatorSubtitle = "Imported via Photo Picker",
            caption = "Imported personal media saved to InstaOne/${if (isVideo) "Videos" else "Images"}.",
            kind = if (isVideo) MediaKind.VIDEO else MediaKind.PHOTO,
            timestampIso = "",
            localContentUri = uri.toString(),
            isDownloadable = true
        )
        return enqueueDownload(item)
    }

    suspend fun cancelDownload(mediaId: String) {
        workManager.cancelUniqueWork("download_$mediaId")
        dao.updateStatus(
            mediaId = mediaId,
            status = DownloadStatus.CANCELLED.name,
            errorMessage = "Cancelled by user.",
            updatedAtMillis = System.currentTimeMillis()
        )
    }

    suspend fun deleteDownload(record: DownloadRecord): Boolean {
        MediaStoreHelper.deleteMedia(context, record.mediaStoreUri)
        dao.deleteById(record.mediaId)
        return true
    }

    companion object {
        const val WORK_TAG_DOWNLOAD = "instaone_download"
    }
}
