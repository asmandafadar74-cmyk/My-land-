package com.example

import android.app.Application
import com.example.data.download.DownloadNotifications
import com.example.di.AppContainer

class InstaOneApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        DownloadNotifications.ensureChannel(this)
    }
}
