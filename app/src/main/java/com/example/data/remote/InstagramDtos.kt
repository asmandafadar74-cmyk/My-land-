package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class InstagramProfileDto(
    @Json(name = "id") val id: String,
    @Json(name = "username") val username: String,
    @Json(name = "name") val name: String? = null,
    @Json(name = "account_type") val accountType: String? = null,
    @Json(name = "media_count") val mediaCount: Int? = null,
    @Json(name = "profile_picture_url") val profilePictureUrl: String? = null
)

@JsonClass(generateAdapter = true)
data class InstagramMediaResponseDto(
    @Json(name = "data") val data: List<InstagramMediaDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class InstagramMediaDto(
    @Json(name = "id") val id: String,
    @Json(name = "caption") val caption: String? = null,
    @Json(name = "media_type") val mediaType: String,
    @Json(name = "media_product_type") val mediaProductType: String? = null,
    @Json(name = "media_url") val mediaUrl: String? = null,
    @Json(name = "thumbnail_url") val thumbnailUrl: String? = null,
    @Json(name = "permalink") val permalink: String? = null,
    @Json(name = "timestamp") val timestamp: String? = null,
    @Json(name = "username") val username: String? = null,
    @Json(name = "is_shared_to_feed") val isSharedToFeed: Boolean? = null
)
