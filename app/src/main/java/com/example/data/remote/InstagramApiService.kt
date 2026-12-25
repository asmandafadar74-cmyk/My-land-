package com.example.data.remote

import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

/**
 * Official Meta Instagram Graph API client (graph.instagram.com).
 * Access tokens are sent strictly via the Authorization Bearer header — never logged or placed in URLs.
 */
interface InstagramApiService {

    @GET("me")
    suspend fun getProfile(
        @Header("Authorization") bearerToken: String,
        @Query("fields") fields: String = "id,username,name,account_type,media_count,profile_picture_url"
    ): InstagramProfileDto

    @GET("me/media")
    suspend fun getUserMedia(
        @Header("Authorization") bearerToken: String,
        @Query("fields") fields: String = "id,caption,media_type,media_product_type,media_url,thumbnail_url,permalink,timestamp,username",
        @Query("limit") limit: Int = 30
    ): InstagramMediaResponseDto

    companion object {
        const val BASE_URL = "https://graph.instagram.com/"

        fun create(okHttpClient: OkHttpClient = defaultClient()): InstagramApiService {
            return Retrofit.Builder()
                .baseUrl(BASE_URL)
                .client(okHttpClient)
                .addConverterFactory(MoshiConverterFactory.create())
                .build()
                .create(InstagramApiService::class.java)
        }

        fun defaultClient(): OkHttpClient {
            return OkHttpClient.Builder()
                .connectTimeout(20, TimeUnit.SECONDS)
                .readTimeout(30, TimeUnit.SECONDS)
                .writeTimeout(30, TimeUnit.SECONDS)
                .followRedirects(false)
                .followSslRedirects(false)
                .build()
        }
    }
}
