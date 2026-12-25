package com.example.data.sample

import com.example.R
import com.example.domain.model.InstaMediaItem
import com.example.domain.model.MediaKind

/**
 * Clearly-labeled offline creative library bundled as app resources so users can test
 * genuine WorkManager + MediaStore downloads, progress percentages, notifications,
 * duplicate prevention, full-screen viewing, sharing, and deletion before connecting
 * a live Meta Instagram Business account via official OAuth.
 *
 * Includes one restricted/non-downloadable item to demonstrate clear policy messaging.
 */
object SampleCreativeLibrary {

    val items: List<InstaMediaItem> = listOf(
        InstaMediaItem(
            id = "sample_tokyo_violet_01",
            creatorUsername = "studio.neon",
            creatorSubtitle = "Sample Creative Library • Authorized Asset",
            caption = "Midnight reflections in Shinjuku after the rain. Violet neon bouncing across wet cobblestones — shot in original studio resolution.",
            kind = MediaKind.PHOTO,
            aspectRatio = 0.78f,
            timestampIso = "2026-12-24T09:15:00Z",
            localDrawableResId = R.drawable.img_sample_neon_city_1798143873004,
            creatorAvatarResId = R.drawable.img_sample_studio_glass_1798143874939,
            isDownloadable = true,
            isSampleContent = true,
            resolutionLabel = "Original HD"
        ),
        InstaMediaItem(
            id = "sample_amethyst_dunes_02",
            creatorUsername = "aura.landscapes",
            creatorSubtitle = "Sample Creative Library • Authorized Asset",
            caption = "Crescent dusk over sculpted violet dunes. Calm minimal lines ready to save directly into InstaOne/Images.",
            kind = MediaKind.PHOTO,
            aspectRatio = 0.78f,
            timestampIso = "2026-12-23T18:40:00Z",
            localDrawableResId = R.drawable.img_sample_desert_aura_1798143871919,
            creatorAvatarResId = R.drawable.img_sample_neon_city_1798143873004,
            isDownloadable = true,
            isSampleContent = true,
            resolutionLabel = "Original HD"
        ),
        InstaMediaItem(
            id = "sample_glass_orchid_03",
            creatorUsername = "atelier.obsidian",
            creatorSubtitle = "Sample Creative Library • Authorized Asset",
            caption = "Smoked glass arches and ultraviolet caustics on matte obsidian stone. Study No. 04 from our winter still-life carousel.",
            kind = MediaKind.CAROUSEL,
            aspectRatio = 1.0f,
            timestampIso = "2026-12-22T14:05:00Z",
            localDrawableResId = R.drawable.img_sample_studio_glass_1798143874939,
            creatorAvatarResId = R.drawable.img_sample_desert_aura_1798143871919,
            isDownloadable = true,
            isSampleContent = true,
            resolutionLabel = "Original 1:1"
        ),
        InstaMediaItem(
            id = "sample_prism_waves_04",
            creatorUsername = "prism.motion",
            creatorSubtitle = "Sample Creative Library • Authorized Asset",
            caption = "Refractive obsidian glass ribbons illuminated by deep electric indigo rim lights. High-contrast wallpaper frame.",
            kind = MediaKind.PHOTO,
            aspectRatio = 1.6f,
            timestampIso = "2026-12-21T21:30:00Z",
            localDrawableResId = R.drawable.img_hero_auth_1798143873659,
            creatorAvatarResId = R.drawable.img_sample_studio_glass_1798143874939,
            isDownloadable = true,
            isSampleContent = true,
            resolutionLabel = "Widescreen HD"
        ),
        InstaMediaItem(
            id = "sample_protected_reel_05",
            creatorUsername = "licensed.cinema",
            creatorSubtitle = "Rights-Restricted • DRM Protected",
            caption = "Preview only: third-party licensed Reel. InstaOne never bypasses DRM, private account locks, or download restrictions.",
            kind = MediaKind.REEL,
            aspectRatio = 0.85f,
            timestampIso = "2026-12-20T16:10:00Z",
            localDrawableResId = R.drawable.img_sample_neon_city_1798143873004,
            creatorAvatarResId = R.drawable.img_hero_auth_1798143873659,
            isDownloadable = false,
            restrictionReason = "This Reel is marked rights-protected / non-downloadable. Connect Instagram to download media you own or have permission to save.",
            isSampleContent = true,
            durationSeconds = 28,
            resolutionLabel = "Restricted"
        )
    )

    fun findById(id: String): InstaMediaItem? = items.firstOrNull { it.id == id }
}
