package com.example.ui.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.download.DownloadRepository
import com.example.data.download.EnqueueResult
import com.example.data.local.SettingsPreferences
import com.example.data.repository.FeedLoadResult
import com.example.data.repository.MediaRepository
import com.example.domain.model.AuthConnectionState
import com.example.domain.model.CreatorProfile
import com.example.domain.model.DownloadRecord
import com.example.domain.model.DownloadSettings
import com.example.domain.model.DownloadStatus
import com.example.domain.model.InstaMediaItem
import com.example.security.InstagramOAuthManager
import com.example.security.OAuthCallbackResult
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MainUiState(
    val isLoadingFeed: Boolean = false,
    val authState: AuthConnectionState = AuthConnectionState.DISCONNECTED,
    val isOAuthConfigured: Boolean = false,
    val connectedProfile: CreatorProfile? = null,
    val isShowingSampleLibrary: Boolean = true,
    val feedItems: List<InstaMediaItem> = emptyList(),
    val feedError: String? = null,
    val showOAuthSetupDialog: Boolean = false,
    val showDisconnectDialog: Boolean = false,
    val showRestrictedDialogFor: InstaMediaItem? = null
)

sealed interface UiEvent {
    data class Snackbar(val message: String) : UiEvent
    data class OpenMediaViewer(val mediaId: String, val isVideo: Boolean) : UiEvent
}

class InstaOneViewModel(
    private val mediaRepository: MediaRepository,
    private val downloadRepository: DownloadRepository,
    private val oAuthManager: InstagramOAuthManager,
    private val settingsPreferences: SettingsPreferences
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        MainUiState(
            authState = if (oAuthManager.hasActiveToken()) {
                AuthConnectionState.CONNECTED
            } else {
                AuthConnectionState.DISCONNECTED
            },
            isOAuthConfigured = oAuthManager.isOAuthConfigured
        )
    )
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    val allDownloads: StateFlow<List<DownloadRecord>> = downloadRepository.allDownloads
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val settings: StateFlow<DownloadSettings> = settingsPreferences.settingsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = DownloadSettings()
        )

    private val _events = MutableSharedFlow<UiEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<UiEvent> = _events.asSharedFlow()

    init {
        refreshFeed()
    }

    fun refreshFeed() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingFeed = true, feedError = null) }
            when (val result = mediaRepository.loadFeed()) {
                is FeedLoadResult.Live -> {
                    _uiState.update {
                        it.copy(
                            isLoadingFeed = false,
                            authState = AuthConnectionState.CONNECTED,
                            connectedProfile = result.profile,
                            isShowingSampleLibrary = false,
                            feedItems = result.media,
                            feedError = null
                        )
                    }
                }
                is FeedLoadResult.Sample -> {
                    _uiState.update {
                        it.copy(
                            isLoadingFeed = false,
                            authState = AuthConnectionState.DISCONNECTED,
                            connectedProfile = null,
                            isShowingSampleLibrary = true,
                            feedItems = result.media,
                            feedError = result.notice
                        )
                    }
                }
                is FeedLoadResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isLoadingFeed = false,
                            feedError = result.message
                        )
                    }
                    _events.emit(UiEvent.Snackbar(result.message))
                }
            }
        }
    }

    fun onConnectInstagramClicked(context: Context) {
        if (!oAuthManager.isOAuthConfigured) {
            _uiState.update { it.copy(showOAuthSetupDialog = true) }
            return
        }
        val launched = runCatching { oAuthManager.launchOfficialLogin(context) }.getOrDefault(false)
        if (launched) {
            _uiState.update { it.copy(authState = AuthConnectionState.AWAITING_CALLBACK) }
        } else {
            _uiState.update { it.copy(showOAuthSetupDialog = true) }
        }
    }

    fun handleOAuthCallback(uri: Uri?) {
        when (val result = oAuthManager.handleRedirect(uri)) {
            is OAuthCallbackResult.AccessToken -> {
                _uiState.update { it.copy(authState = AuthConnectionState.CONNECTED) }
                _events.tryEmit(UiEvent.Snackbar("Connected to Instagram securely."))
                refreshFeed()
            }
            is OAuthCallbackResult.AuthCode -> {
                // Production apps exchange the authorization code on a secure backend server so
                // the Meta App Secret is never embedded inside the Android APK.
                _uiState.update {
                    it.copy(
                        authState = AuthConnectionState.DISCONNECTED,
                        showOAuthSetupDialog = true
                    )
                }
                _events.tryEmit(
                    UiEvent.Snackbar("Authorization code received. Complete token exchange via your secure backend.")
                )
            }
            is OAuthCallbackResult.Error -> {
                _uiState.update { it.copy(authState = AuthConnectionState.DISCONNECTED) }
                _events.tryEmit(UiEvent.Snackbar(result.message))
            }
        }
    }

    fun dismissOAuthSetupDialog() {
        _uiState.update { it.copy(showOAuthSetupDialog = false) }
    }

    fun requestDisconnectAccount() {
        _uiState.update { it.copy(showDisconnectDialog = true) }
    }

    fun dismissDisconnectDialog() {
        _uiState.update { it.copy(showDisconnectDialog = false) }
    }

    fun logout() {
        oAuthManager.logout()
        _uiState.update {
            it.copy(
                authState = AuthConnectionState.DISCONNECTED,
                connectedProfile = null,
                showDisconnectDialog = false
            )
        }
        _events.tryEmit(UiEvent.Snackbar("Signed out safely. Saved files remain in Gallery."))
        refreshFeed()
    }

    fun disconnectAccount() {
        oAuthManager.disconnectAccount()
        _uiState.update {
            it.copy(
                authState = AuthConnectionState.DISCONNECTED,
                connectedProfile = null,
                showDisconnectDialog = false
            )
        }
        _events.tryEmit(UiEvent.Snackbar("Instagram account disconnected and token erased."))
        refreshFeed()
    }

    fun onDownloadOrOpenClicked(item: InstaMediaItem, existingRecord: DownloadRecord?) {
        if (!item.isDownloadable) {
            _uiState.update { it.copy(showRestrictedDialogFor = item) }
            return
        }
        if (existingRecord?.status == DownloadStatus.COMPLETED && !existingRecord.mediaStoreUri.isNullOrBlank()) {
            _events.tryEmit(UiEvent.OpenMediaViewer(existingRecord.mediaId, existingRecord.isVideo))
            return
        }
        viewModelScope.launch {
            when (val result = downloadRepository.enqueueDownload(item)) {
                is EnqueueResult.Started -> {
                    _events.emit(UiEvent.Snackbar("Saving ${result.fileName} to ${item.targetSubFolder}…"))
                }
                is EnqueueResult.AlreadyDownloaded -> {
                    _events.emit(UiEvent.Snackbar("Already saved in ${result.record.relativePath}. Opening…"))
                    _events.emit(UiEvent.OpenMediaViewer(result.record.mediaId, result.record.isVideo))
                }
                is EnqueueResult.Rejected -> {
                    _events.emit(UiEvent.Snackbar(result.reason))
                }
            }
        }
    }

    fun retryDownload(record: DownloadRecord) {
        val feedItem = _uiState.value.feedItems.firstOrNull { it.id == record.mediaId }
        if (feedItem != null) {
            viewModelScope.launch {
                downloadRepository.enqueueDownload(feedItem)
            }
        } else {
            _events.tryEmit(UiEvent.Snackbar("Original source is no longer available to retry."))
        }
    }

    fun cancelDownload(mediaId: String) {
        viewModelScope.launch {
            downloadRepository.cancelDownload(mediaId)
            _events.emit(UiEvent.Snackbar("Download cancelled."))
        }
    }

    fun deleteDownload(record: DownloadRecord) {
        viewModelScope.launch {
            downloadRepository.deleteDownload(record)
            _events.emit(UiEvent.Snackbar("File removed from Gallery and history."))
        }
    }

    fun importLocalMedia(uri: Uri) {
        viewModelScope.launch {
            when (val result = downloadRepository.importLocalPickedMedia(uri)) {
                is EnqueueResult.Started -> _events.emit(UiEvent.Snackbar("Copying ${result.fileName} to InstaOne…"))
                is EnqueueResult.Rejected -> _events.emit(UiEvent.Snackbar(result.reason))
                is EnqueueResult.AlreadyDownloaded -> _events.emit(UiEvent.Snackbar("Already in your InstaOne library."))
            }
        }
    }

    fun dismissRestrictedDialog() {
        _uiState.update { it.copy(showRestrictedDialogFor = null) }
    }

    fun showMessage(message: String) {
        _events.tryEmit(UiEvent.Snackbar(message))
    }

    fun setPreserveOriginalQuality(enabled: Boolean) {
        viewModelScope.launch { settingsPreferences.setPreserveOriginalQuality(enabled) }
    }

    fun setWifiOnly(enabled: Boolean) {
        viewModelScope.launch { settingsPreferences.setWifiOnly(enabled) }
    }

    fun setPreventDuplicates(enabled: Boolean) {
        viewModelScope.launch { settingsPreferences.setPreventDuplicates(enabled) }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsPreferences.setNotificationsEnabled(enabled) }
    }

    class Factory(
        private val mediaRepository: MediaRepository,
        private val downloadRepository: DownloadRepository,
        private val oAuthManager: InstagramOAuthManager,
        private val settingsPreferences: SettingsPreferences
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return InstaOneViewModel(
                mediaRepository = mediaRepository,
                downloadRepository = downloadRepository,
                oAuthManager = oAuthManager,
                settingsPreferences = settingsPreferences
            ) as T
        }
    }
}
