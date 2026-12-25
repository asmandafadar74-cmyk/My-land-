package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.DownloadSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore by preferencesDataStore(name = "instaone_settings")

class SettingsPreferences(private val context: Context) {

    val settingsFlow: Flow<DownloadSettings> = context.settingsDataStore.data.map { prefs ->
        DownloadSettings(
            preserveOriginalQuality = prefs[KEY_ORIGINAL_QUALITY] ?: true,
            wifiOnly = prefs[KEY_WIFI_ONLY] ?: false,
            preventDuplicates = prefs[KEY_PREVENT_DUPLICATES] ?: true,
            notificationsEnabled = prefs[KEY_NOTIFICATIONS] ?: true
        )
    }

    suspend fun current(): DownloadSettings = settingsFlow.first()

    suspend fun setPreserveOriginalQuality(enabled: Boolean) {
        context.settingsDataStore.edit { it[KEY_ORIGINAL_QUALITY] = enabled }
    }

    suspend fun setWifiOnly(enabled: Boolean) {
        context.settingsDataStore.edit { it[KEY_WIFI_ONLY] = enabled }
    }

    suspend fun setPreventDuplicates(enabled: Boolean) {
        context.settingsDataStore.edit { it[KEY_PREVENT_DUPLICATES] = enabled }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[KEY_NOTIFICATIONS] = enabled }
    }

    companion object {
        private val KEY_ORIGINAL_QUALITY = booleanPreferencesKey("preserve_original_quality")
        private val KEY_WIFI_ONLY = booleanPreferencesKey("wifi_only")
        private val KEY_PREVENT_DUPLICATES = booleanPreferencesKey("prevent_duplicates")
        private val KEY_NOTIFICATIONS = booleanPreferencesKey("notifications_enabled")
    }
}
