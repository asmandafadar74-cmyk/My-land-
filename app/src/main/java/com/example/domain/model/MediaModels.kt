package com.example.domain.model

import androidx.annotation.DrawableRes

enum class MediaKind {
    PHOTO,
    VIDEO,
    REEL,
    CAROUSEL
}

enum class DownloadStatus {
    NONE,
    QUEUED,
    DOWNLOADING,
    COMPLETED,
    FAILED,
    CANCELLED
}

enum class AuthConnectionState {
    DISCONNECTED,
    AWAITING_CALLBACK,
    CONNECTED
}

data class CreatorProfile(
    val id: String,
    val username: String,
    val displayName: String,
    val accountType: String,
    val mediaCount: Int,
    @DrawableRes val avatarResId: Int? = null,
    val avatarUrl: String? = null
)

/**
 * Unified media representation supporting:
 * - Authorized Instagram Graph API media (remoteUrl)
 * - Bundled Sample Creative Studio items (localDrawableResId)
 * - User-imported local gallery items via Zero-Permission Photo Picker (localContentUri)
 */
data class InstaMediaItem(
    val id: String,
    val creatorUsername: String,
    val creatorSubtitle: String,
    val caption: String,
    val kind: MediaKind,
    val aspectRatio: Float = 0.8f,
    val timestampIso: String,
    val permalink: String? = null,
    val remoteMediaUrl: String? = null,
    val remoteThumbnailUrl: String? = null,
    @DrawableRes val localDrawableResId: Int? = null,
    @DrawableRes val creatorAvatarResId: Int? = null,
    val localContentUri: String? = null,
    val isDownloadable: Boolean = true,
    val restrictionReason: String? = null,
    val isSampleContent: Boolean = false,
    val estimatedSizeBytes: Long = 0L,
    val durationSeconds: Int? = null,
    val resolutionLabel: String = "Original"
) {
    val isVideoType: Boolean
        get() = kind == MediaKind.VIDEO || kind == MediaKind.REEL

    val targetSubFolder: String
        get() = if (isVideoType) "InstaOne/Videos" else "InstaOne/Images"
}

data class DownloadRecord(
    val mediaId: String,
    val title: String,
    val creatorUsername: String,
    val kind: MediaKind,
    val status: DownloadStatus,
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
    @DrawableRes val fallbackDrawableResId: Int? = null
) {
    val isVideo: Boolean
        get() = kind == MediaKind.VIDEO || kind == MediaKind.REEL
}

data class DownloadSettings(
    val preserveOriginalQuality: Boolean = true,
    val wifiOnly: Boolean = false,
    val preventDuplicates: Boolean = true,
    val notificationsEnabled: Boolean = true
)
