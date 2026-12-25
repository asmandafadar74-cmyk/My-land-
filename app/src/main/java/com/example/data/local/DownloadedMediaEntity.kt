package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.domain.model.DownloadRecord
import com.example.domain.model.DownloadStatus
import com.example.domain.model.MediaKind

@Entity(tableName = "downloaded_media")
data class DownloadedMediaEntity(
    @PrimaryKey val mediaId: String,
    val title: String,
    val creatorUsername: String,
    val kind: String,
    val status: String,
    val progressPercent: Int,
    val bytesDownloaded: Long,
    val totalBytes: Long,
    val fileName: String,
    val relativePath: String,
    val mimeType: String,
    val mediaStoreUri: String?,
    val workRequestId: String?,
    val errorMessage: String?,
    val createdAtMillis: Long,
    val updatedAtMillis: Long,
    val fallbackDrawableResId: Int? = null
)

fun DownloadedMediaEntity.toDomain(): DownloadRecord {
    return DownloadRecord(
        mediaId = mediaId,
        title = title,
        creatorUsername = creatorUsername,
        kind = runCatching { MediaKind.valueOf(kind) }.getOrDefault(MediaKind.PHOTO),
        status = runCatching { DownloadStatus.valueOf(status) }.getOrDefault(DownloadStatus.NONE),
        progressPercent = progressPercent.coerceIn(0, 100),
        bytesDownloaded = bytesDownloaded,
        totalBytes = totalBytes,
        fileName = fileName,
        relativePath = relativePath,
        mimeType = mimeType,
        mediaStoreUri = mediaStoreUri,
        workRequestId = workRequestId,
        errorMessage = errorMessage,
        createdAtMillis = createdAtMillis,
        updatedAtMillis = updatedAtMillis,
        fallbackDrawableResId = fallbackDrawableResId
    )
}
