package com.example.data.download

import android.content.Context
import android.content.pm.ServiceInfo
import android.net.Uri
import android.os.Build
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.example.data.local.InstaOneDatabase
import com.example.domain.model.DownloadStatus
import com.example.security.MediaUrlValidator
import kotlinx.coroutines.delay
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.io.InputStream
import java.util.concurrent.TimeUnit
import kotlin.math.abs

/**
 * Reliable background CoroutineWorker powered by WorkManager.
 * Supports:
 * - Streaming authorized HTTPS Meta/Instagram CDN media with redirect host allowlisting
 * - Saving bundled Sample Creative Library assets directly to MediaStore for immediate offline testing
 * - Copying user-selected local Photo Picker media into InstaOne/Images or InstaOne/Videos
 */
class MediaDownloadWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    private val dao = InstaOneDatabase.getInstance(appContext).downloadedMediaDao()
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .followRedirects(false)
        .followSslRedirects(false)
        .build()

    override suspend fun doWork(): Result {
        val mediaId = inputData.getString(KEY_MEDIA_ID) ?: return Result.failure(
            workDataOf(KEY_ERROR to "Missing media identifier.")
        )
        val title = inputData.getString(KEY_TITLE) ?: "InstaOne Media"
        val fileName = inputData.getString(KEY_FILE_NAME) ?: "instaone_media.jpg"
        val mimeType = inputData.getString(KEY_MIME_TYPE) ?: "image/jpeg"
        val isVideo = inputData.getBoolean(KEY_IS_VIDEO, false)
        val sourceType = inputData.getString(KEY_SOURCE_TYPE) ?: SOURCE_REMOTE
        val sourceValue = inputData.getString(KEY_SOURCE_VALUE) ?: ""
        val drawableResId = inputData.getInt(KEY_DRAWABLE_RES_ID, 0)
        val notifyOnComplete = inputData.getBoolean(KEY_NOTIFY, true)

        val notificationId = abs(mediaId.hashCode()).coerceAtLeast(1001)
        val folderFriendly = MediaStoreHelper.friendlyFolderFor(isVideo)

        runCatching {
            setForeground(createForegroundInfo(notificationId, title, 0, true))
        }

        dao.updateProgress(
            mediaId = mediaId,
            status = DownloadStatus.DOWNLOADING.name,
            progressPercent = 0,
            bytesDownloaded = 0L,
            totalBytes = 0L,
            errorMessage = null,
            updatedAtMillis = System.currentTimeMillis()
        )

        var pendingTarget: PendingMediaTarget? = null
        return try {
            val safeFileName = MediaUrlValidator.sanitizeFileName(
                rawName = fileName.substringBeforeLast("."),
                extension = fileName.substringAfterLast(".", if (isVideo) "mp4" else "jpg")
            )
            pendingTarget = MediaStoreHelper.createPendingTarget(
                context = applicationContext,
                displayName = safeFileName,
                mimeType = mimeType,
                isVideo = isVideo
            )

            val totalWritten = when (sourceType) {
                SOURCE_SAMPLE -> streamSampleResource(
                    mediaId = mediaId,
                    title = title,
                    notificationId = notificationId,
                    drawableResId = drawableResId,
                    target = pendingTarget
                )

                SOURCE_LOCAL_URI -> streamLocalUri(
                    mediaId = mediaId,
                    title = title,
                    notificationId = notificationId,
                    uriString = sourceValue,
                    target = pendingTarget
                )

                else -> streamRemoteMedia(
                    mediaId = mediaId,
                    title = title,
                    notificationId = notificationId,
                    initialUrl = sourceValue,
                    target = pendingTarget
                )
            }

            if (isStopped) {
                MediaStoreHelper.cleanupFailedTarget(applicationContext, pendingTarget)
                dao.updateStatus(
                    mediaId = mediaId,
                    status = DownloadStatus.CANCELLED.name,
                    errorMessage = "Download cancelled.",
                    updatedAtMillis = System.currentTimeMillis()
                )
                return Result.failure(workDataOf(KEY_ERROR to "Download cancelled."))
            }

            val finalUri = MediaStoreHelper.finalizeTarget(applicationContext, pendingTarget, mimeType)

            dao.markCompleted(
                mediaId = mediaId,
                mediaStoreUri = finalUri.toString(),
                totalBytes = totalWritten,
                updatedAtMillis = System.currentTimeMillis()
            )
            setProgress(
                workDataOf(
                    KEY_PROGRESS to 100,
                    KEY_BYTES_READ to totalWritten,
                    KEY_TOTAL_BYTES to totalWritten
                )
            )
            if (notifyOnComplete) {
                DownloadNotifications.showCompletedNotification(
                    context = applicationContext,
                    notificationId = notificationId + 1,
                    fileName = safeFileName,
                    folderPath = folderFriendly
                )
            }
            Result.success(
                workDataOf(
                    KEY_OUTPUT_URI to finalUri.toString(),
                    KEY_TOTAL_BYTES to totalWritten
                )
            )
        } catch (e: Exception) {
            MediaStoreHelper.cleanupFailedTarget(applicationContext, pendingTarget)
            val userMessage = when (e) {
                is SecurityException -> e.message ?: "Blocked unsafe media source."
                is IOException -> e.message ?: "Network interrupted while downloading."
                else -> e.message ?: "Unable to save media file."
            }.take(160)

            dao.updateStatus(
                mediaId = mediaId,
                status = DownloadStatus.FAILED.name,
                errorMessage = userMessage,
                updatedAtMillis = System.currentTimeMillis()
            )
            if (notifyOnComplete) {
                DownloadNotifications.showFailedNotification(
                    context = applicationContext,
                    notificationId = notificationId + 2,
                    reason = userMessage
                )
            }
            Result.failure(workDataOf(KEY_ERROR to userMessage))
        }
    }

    private suspend fun streamRemoteMedia(
        mediaId: String,
        title: String,
        notificationId: Int,
        initialUrl: String,
        target: PendingMediaTarget
    ): Long {
        var currentUrl = initialUrl
        var redirects = 0
        while (redirects <= MAX_REDIRECTS) {
            if (!MediaUrlValidator.isSafeInstagramMediaUrl(currentUrl)) {
                throw SecurityException("Only verified HTTPS Instagram media URLs are permitted.")
            }
            val request = Request.Builder().url(currentUrl).get().build()
            val response = httpClient.newCall(request).execute()
            if (response.code in 300..399) {
                val location = response.header("Location")
                response.close()
                if (location.isNullOrBlank()) {
                    throw IOException("Server returned an empty redirect.")
                }
                currentUrl = location
                redirects++
                continue
            }
            response.use { res ->
                if (!res.isSuccessful) {
                    throw IOException("Server error (${res.code}). Please try again.")
                }
                val body = res.body ?: throw IOException("Empty media stream received.")
                val totalBytes = body.contentLength().coerceAtLeast(0L)
                return copyStreamWithProgress(
                    mediaId = mediaId,
                    title = title,
                    notificationId = notificationId,
                    inputStream = body.byteStream(),
                    target = target,
                    knownTotalBytes = totalBytes,
                    paceChunks = false
                )
            }
        }
        throw IOException("Too many redirects while fetching media.")
    }

    private suspend fun streamSampleResource(
        mediaId: String,
        title: String,
        notificationId: Int,
        drawableResId: Int,
        target: PendingMediaTarget
    ): Long {
        if (drawableResId == 0) {
            throw IOException("Sample asset resource missing.")
        }
        val totalBytes = runCatching {
            applicationContext.resources.openRawResourceFd(drawableResId)
                ?.use { it.length.coerceAtLeast(0L) } ?: 0L
        }.getOrDefault(0L)
        applicationContext.resources.openRawResource(drawableResId).use { input ->
            return copyStreamWithProgress(
                mediaId = mediaId,
                title = title,
                notificationId = notificationId,
                inputStream = input,
                target = target,
                knownTotalBytes = totalBytes,
                paceChunks = true
            )
        }
    }

    private suspend fun streamLocalUri(
        mediaId: String,
        title: String,
        notificationId: Int,
        uriString: String,
        target: PendingMediaTarget
    ): Long {
        val uri = Uri.parse(uriString)
        val totalBytes = applicationContext.contentResolver.openAssetFileDescriptor(uri, "r")
            ?.use { it.length.coerceAtLeast(0L) } ?: 0L
        val input = applicationContext.contentResolver.openInputStream(uri)
            ?: throw IOException("Unable to open selected device media.")
        input.use {
            return copyStreamWithProgress(
                mediaId = mediaId,
                title = title,
                notificationId = notificationId,
                inputStream = it,
                target = target,
                knownTotalBytes = totalBytes,
                paceChunks = false
            )
        }
    }

    private suspend fun copyStreamWithProgress(
        mediaId: String,
        title: String,
        notificationId: Int,
        inputStream: InputStream,
        target: PendingMediaTarget,
        knownTotalBytes: Long,
        paceChunks: Boolean
    ): Long {
        val outputStream = applicationContext.contentResolver.openOutputStream(target.uri)
            ?: throw IOException("Could not open MediaStore destination for writing.")

        val buffer = ByteArray(16 * 1024)
        var totalRead = 0L
        var lastReportedPercent = -1

        outputStream.use { out ->
            while (true) {
                if (isStopped) break
                val read = inputStream.read(buffer)
                if (read == -1) break
                out.write(buffer, 0, read)
                totalRead += read

                val percent = if (knownTotalBytes > 0L) {
                    ((totalRead * 100L) / knownTotalBytes).toInt().coerceIn(0, 99)
                } else {
                    ((totalRead / 50_000L).toInt() * 10).coerceIn(5, 95)
                }

                if (percent != lastReportedPercent && (percent - lastReportedPercent >= 5 || percent == 99 || lastReportedPercent < 0)) {
                    lastReportedPercent = percent
                    setProgress(
                        workDataOf(
                            KEY_PROGRESS to percent,
                            KEY_BYTES_READ to totalRead,
                            KEY_TOTAL_BYTES to knownTotalBytes
                        )
                    )
                    dao.updateProgress(
                        mediaId = mediaId,
                        status = DownloadStatus.DOWNLOADING.name,
                        progressPercent = percent,
                        bytesDownloaded = totalRead,
                        totalBytes = if (knownTotalBytes > 0L) knownTotalBytes else totalRead,
                        errorMessage = null,
                        updatedAtMillis = System.currentTimeMillis()
                    )
                    runCatching {
                        setForeground(createForegroundInfo(notificationId, title, percent, false))
                    }
                    if (paceChunks) {
                        delay(45L)
                    }
                }
            }
            out.flush()
        }
        return totalRead
    }

    private fun createForegroundInfo(
        notificationId: Int,
        title: String,
        progressPercent: Int,
        indeterminate: Boolean
    ): ForegroundInfo {
        val notification = DownloadNotifications.buildProgressNotification(
            context = applicationContext,
            title = title,
            progressPercent = progressPercent,
            indeterminate = indeterminate
        )
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ForegroundInfo(
                notificationId,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            )
        } else {
            ForegroundInfo(notificationId, notification)
        }
    }

    companion object {
        const val KEY_MEDIA_ID = "media_id"
        const val KEY_TITLE = "title"
        const val KEY_FILE_NAME = "file_name"
        const val KEY_MIME_TYPE = "mime_type"
        const val KEY_IS_VIDEO = "is_video"
        const val KEY_SOURCE_TYPE = "source_type"
        const val KEY_SOURCE_VALUE = "source_value"
        const val KEY_DRAWABLE_RES_ID = "drawable_res_id"
        const val KEY_NOTIFY = "notify"

        const val KEY_PROGRESS = "progress"
        const val KEY_BYTES_READ = "bytes_read"
        const val KEY_TOTAL_BYTES = "total_bytes"
        const val KEY_OUTPUT_URI = "output_uri"
        const val KEY_ERROR = "error"

        const val SOURCE_REMOTE = "remote"
        const val SOURCE_SAMPLE = "sample"
        const val SOURCE_LOCAL_URI = "local_uri"

        private const val MAX_REDIRECTS = 5
    }
}
