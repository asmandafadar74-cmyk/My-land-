package com.example.security

import android.content.Context
import android.net.Uri
import androidx.browser.customtabs.CustomTabColorSchemeParams
import androidx.browser.customtabs.CustomTabsIntent
import com.example.BuildConfig

/**
 * Manages official Meta / Instagram OAuth authentication via Chrome Custom Tabs.
 * Never embeds a WebView login page or collects Instagram passwords.
 */
class InstagramOAuthManager(
    private val tokenStorage: TokenStorage
) {
    val appId: String
        get() = runCatching { BuildConfig.INSTAGRAM_APP_ID.trim() }.getOrDefault("")

    val redirectUri: String
        get() = runCatching { BuildConfig.INSTAGRAM_REDIRECT_URI.trim() }
            .getOrDefault("instaone://oauth/callback")
            .ifBlank { "instaone://oauth/callback" }

    val isOAuthConfigured: Boolean
        get() = appId.isNotBlank() && !appId.startsWith("YOUR_")

    fun buildAuthorizationUri(): Uri {
        val state = AndroidKeystoreTokenStore.generateCsrfState()
        tokenStorage.savePendingOAuthState(state)
        return Uri.parse(AUTHORIZE_ENDPOINT).buildUpon()
            .appendQueryParameter("enable_fb_login", "0")
            .appendQueryParameter("force_authentication", "1")
            .appendQueryParameter("client_id", appId)
            .appendQueryParameter("redirect_uri", redirectUri)
            .appendQueryParameter("response_type", "code")
            .appendQueryParameter("scope", "instagram_business_basic")
            .appendQueryParameter("state", state)
            .build()
    }

    /**
     * Launches Meta's official OAuth screen inside Chrome Custom Tabs.
     * Returns false if INSTAGRAM_APP_ID is not configured yet in AI Studio Secrets.
     */
    fun launchOfficialLogin(context: Context): Boolean {
        if (!isOAuthConfigured) return false
        val authUri = buildAuthorizationUri()
        val colorParams = CustomTabColorSchemeParams.Builder()
            .setToolbarColor(0xFF120E1E.toInt())
            .build()
        val customTabsIntent = CustomTabsIntent.Builder()
            .setDefaultColorSchemeParams(colorParams)
            .setShowTitle(true)
            .build()
        customTabsIntent.launchUrl(context, authUri)
        return true
    }

    fun handleRedirect(uri: Uri?): OAuthCallbackResult {
        val expectedState = tokenStorage.getPendingOAuthState()
        tokenStorage.clearPendingOAuthState()
        val result = MediaUrlValidator.validateOAuthCallbackUri(
            callbackUriString = uri?.toString(),
            expectedRedirectUri = redirectUri,
            expectedState = expectedState
        )
        if (result is OAuthCallbackResult.AccessToken) {
            tokenStorage.saveAccessToken(result.accessToken)
        }
        return result
    }

    fun logout() {
        tokenStorage.clearAccessToken()
        tokenStorage.clearPendingOAuthState()
    }

    fun disconnectAccount() {
        tokenStorage.clearAll()
    }

    fun hasActiveToken(): Boolean = !tokenStorage.getAccessToken().isNullOrBlank()

    companion object {
        const val AUTHORIZE_ENDPOINT = "https://www.instagram.com/oauth/authorize"
    }
}
