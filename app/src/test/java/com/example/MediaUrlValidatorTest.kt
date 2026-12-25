package com.example

import com.example.security.MediaUrlValidator
import com.example.security.OAuthCallbackResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MediaUrlValidatorTest {

    @Test
    fun allowsOfficialHttpsMetaCdnUrls() {
        assertTrue(MediaUrlValidator.isSafeInstagramMediaUrl("https://scontent.cdninstagram.com/v/t51/photo.jpg"))
        assertTrue(MediaUrlValidator.isSafeInstagramMediaUrl("https://video.fbcdn.net/v/t66/reel.mp4"))
        assertTrue(MediaUrlValidator.isSafeInstagramMediaUrl("https://graph.instagram.com/me/media"))
    }

    @Test
    fun rejectsHttpPrivateIpAndUntrustedHosts() {
        assertFalse(MediaUrlValidator.isSafeInstagramMediaUrl("http://scontent.cdninstagram.com/photo.jpg"))
        assertFalse(MediaUrlValidator.isSafeInstagramMediaUrl("https://127.0.0.1/secret"))
        assertFalse(MediaUrlValidator.isSafeInstagramMediaUrl("https://169.254.169.254/latest/meta-data"))
        assertFalse(MediaUrlValidator.isSafeInstagramMediaUrl("https://localhost/media.jpg"))
        assertFalse(MediaUrlValidator.isSafeInstagramMediaUrl("https://evil-example.com/cdninstagram.com/a.jpg"))
        assertFalse(MediaUrlValidator.isSafeInstagramMediaUrl("file:///etc/passwd"))
        assertFalse(MediaUrlValidator.isSafeInstagramMediaUrl("javascript:alert(1)"))
    }

    @Test
    fun sanitizesTraversalAndUnsafeFileNameCharacters() {
        val result = MediaUrlValidator.sanitizeFileName("../../evil/name:test?*", "MP4")
        assertFalse(result.contains(".."))
        assertFalse(result.contains("/"))
        assertFalse(result.contains("\\"))
        assertTrue(result.endsWith(".mp4"))
    }

    @Test
    fun validatesOAuthCallbackStateAndRejectsMismatch() {
        val ok = MediaUrlValidator.validateOAuthCallbackUri(
            callbackUriString = "instaone://oauth/callback?code=AUTH_CODE_123&state=EXPECTED_STATE",
            expectedRedirectUri = "instaone://oauth/callback",
            expectedState = "EXPECTED_STATE"
        )
        assertEquals(OAuthCallbackResult.AuthCode("AUTH_CODE_123"), ok)

        val mismatch = MediaUrlValidator.validateOAuthCallbackUri(
            callbackUriString = "instaone://oauth/callback?code=AUTH_CODE_123&state=WRONG_STATE",
            expectedRedirectUri = "instaone://oauth/callback",
            expectedState = "EXPECTED_STATE"
        )
        assertTrue(mismatch is OAuthCallbackResult.Error)

        val wrongScheme = MediaUrlValidator.validateOAuthCallbackUri(
            callbackUriString = "https://attacker.com/callback?code=1&state=EXPECTED_STATE",
            expectedRedirectUri = "instaone://oauth/callback",
            expectedState = "EXPECTED_STATE"
        )
        assertTrue(wrongScheme is OAuthCallbackResult.Error)
    }
}
