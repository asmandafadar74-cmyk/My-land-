package com.example.di

import android.content.Context
import com.example.data.download.DownloadRepository
import com.example.data.local.InstaOneDatabase
import com.example.data.local.SettingsPreferences
import com.example.data.remote.InstagramApiService
import com.example.data.repository.MediaRepository
import com.example.security.AndroidKeystoreTokenStore
import com.example.security.InstagramOAuthManager
import com.example.security.TokenStorage

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val database: InstaOneDatabase by lazy {
        InstaOneDatabase.getInstance(appContext)
    }

    val tokenStorage: TokenStorage by lazy {
        AndroidKeystoreTokenStore(appContext)
    }

    val oAuthManager: InstagramOAuthManager by lazy {
        InstagramOAuthManager(tokenStorage)
    }

    val settingsPreferences: SettingsPreferences by lazy {
        SettingsPreferences(appContext)
    }

    val instagramApiService: InstagramApiService by lazy {
        InstagramApiService.create()
    }

    val mediaRepository: MediaRepository by lazy {
        MediaRepository(instagramApiService, tokenStorage)
    }

    val downloadRepository: DownloadRepository by lazy {
        DownloadRepository(
            context = appContext,
            dao = database.downloadedMediaDao(),
            settingsPreferences = settingsPreferences
        )
    }
}
