package com.example.data.repository

import com.example.data.remote.InstagramApiService
import com.example.data.remote.InstagramMediaDto
import com.example.data.sample.SampleCreativeLibrary
import com.example.domain.model.CreatorProfile
import com.example.domain.model.InstaMediaItem
import com.example.domain.model.MediaKind
import com.example.security.MediaUrlValidator
import com.example.security.TokenStorage

sealed interface FeedLoadResult {
    data class Live(val profile: CreatorProfile, val media: List<InstaMediaItem>) : FeedLoadResult
    data class Sample(val media: List<InstaMediaItem>, val notice: String? = null) : FeedLoadResult
    data class Error(val message: String) : FeedLoadResult
}

class MediaRepository(
    private val apiService: InstagramApiService,
    private val tokenStorage: TokenStorage
) {
    suspend fun loadFeed(): FeedLoadResult {
        val token = tokenStorage.getAccessToken()
        if (token.isNullOrBlank()) {
            return FeedLoadResult.Sample(media = SampleCreativeLibrary.items)
        }

        return try {
            val bearer = "Bearer $token"
            val profileDto = apiService.getProfile(bearer)
            tokenStorage.saveConnectedUsername(profileDto.username)
            val profile = CreatorProfile(
                id = profileDto.id,
                username = profileDto.username,
                displayName = profileDto.name ?: profileDto.username,
                accountType = profileDto.accountType ?: "CREATOR",
                mediaCount = profileDto.mediaCount ?: 0,
                avatarUrl = profileDto.profilePictureUrl?.takeIf { MediaUrlValidator.isSafeInstagramMediaUrl(it) }
            )

            val response = apiService.getUserMedia(bearer)
            val mapped = response.data.map { dto -> mapDtoToItem(dto, profile.username) }
            FeedLoadResult.Live(profile = profile, media = mapped)
        } catch (e: Exception) {
            FeedLoadResult.Error(
                e.message?.take(140) ?: "Unable to reach Instagram Graph API. Check your connection or reconnect."
            )
        }
    }

    private fun mapDtoToItem(dto: InstagramMediaDto, fallbackUsername: String): InstaMediaItem {
        val kind = when {
            dto.mediaProductType.equals("REELS", ignoreCase = true) -> MediaKind.REEL
            dto.mediaType.equals("VIDEO", ignoreCase = true) -> MediaKind.VIDEO
            dto.mediaType.equals("CAROUSEL_ALBUM", ignoreCase = true) -> MediaKind.CAROUSEL
            else -> MediaKind.PHOTO
        }

        val safeMediaUrl = dto.mediaUrl?.takeIf { MediaUrlValidator.isSafeInstagramMediaUrl(it) }
        val safeThumbUrl = dto.thumbnailUrl?.takeIf { MediaUrlValidator.isSafeInstagramMediaUrl(it) }
        val downloadable = safeMediaUrl != null

        return InstaMediaItem(
            id = dto.id,
            creatorUsername = dto.username ?: fallbackUsername,
            creatorSubtitle = if (kind == MediaKind.REEL) "Instagram Reel • Official API" else "Instagram • Official API",
            caption = dto.caption.orEmpty(),
            kind = kind,
            aspectRatio = if (kind == MediaKind.REEL) 0.72f else 0.9f,
            timestampIso = dto.timestamp.orEmpty(),
            permalink = dto.permalink,
            remoteMediaUrl = safeMediaUrl,
            remoteThumbnailUrl = safeThumbUrl ?: safeMediaUrl,
            isDownloadable = downloadable,
            restrictionReason = if (!downloadable) {
                "Meta API did not expose a direct downloadable media URL for this item."
            } else {
                null
            },
            isSampleContent = false,
            resolutionLabel = "Original"
        )
    }
}
