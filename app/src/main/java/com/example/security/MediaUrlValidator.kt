package com.example.security

import java.net.InetAddress
import java.net.URI
import java.util.Locale

/**
 * Validates all remote media URLs and output filenames before network requests or MediaStore writes.
 * Strictly permits HTTPS Meta/Instagram CDN hosts and rejects loopback/private IPs or unsafe schemes.
 */
object MediaUrlValidator {

    private val ALLOWED_EXACT_HOSTS = setOf(
        "graph.instagram.com",
        "api.instagram.com",
        "www.instagram.com",
        "instagram.com"
    )

    private val ALLOWED_HOST_SUFFIXES = listOf(
        ".cdninstagram.com",
        ".fbcdn.net",
        ".instagram.com"
    )

    fun isSafeInstagramMediaUrl(rawUrl: String?): Boolean {
        if (rawUrl.isNullOrBlank()) return false
        val uri = try {
            URI(rawUrl.trim())
        } catch (_: Exception) {
            return false
        }

        val scheme = uri.scheme?.lowercase(Locale.ROOT) ?: return false
        if (scheme != "https") return false

        val host = uri.host?.lowercase(Locale.ROOT) ?: return false
        if (host.isBlank()) return false

        if (isDisallowedHost(host)) return false

        return host in ALLOWED_EXACT_HOSTS || ALLOWED_HOST_SUFFIXES.any { host.endsWith(it) }
    }

    private fun isDisallowedHost(host: String): Boolean {
        if (host == "localhost" || host == "127.0.0.1" || host == "::1" || host == "0.0.0.0") {
            return true
        }
        if (host.endsWith(".local") || host.endsWith(".internal")) return true
        if (host == "169.254.169.254") return true

        // Block raw IP literals (private, loopback, link-local, or arbitrary IP redirects)
        val ipv4Pattern = Regex("""^\d{1,3}(\.\d{1,3}){3}$""")
        if (ipv4Pattern.matches(host)) return true
        if (host.contains(":")) return true

        return runCatching {
            val parts = host.split(".")
            parts.size < 2 || parts.any { it.isBlank() }
        }.getOrDefault(true)
    }

    fun isAllowedIpAddress(address: InetAddress): Boolean {
        return !address.isAnyLocalAddress &&
            !address.isLoopbackAddress &&
            !address.isLinkLocalAddress &&
            !address.isSiteLocalAddress &&
            !address.isMulticastAddress
    }

    /**
     * Produces a safe filename strictly confined to `[a-zA-Z0-9._-]` with no path separators or traversal.
     */
    fun sanitizeFileName(rawName: String, extension: String): String {
        val cleanExt = extension.lowercase(Locale.ROOT).replace(Regex("[^a-z0-9]"), "").ifBlank { "jpg" }
        val base = rawName
            .replace("..", "_")
            .replace("/", "_")
            .replace("\\", "_")
            .replace(Regex("[^a-zA-Z0-9_-]"), "_")
            .trim('_')
            .take(64)
            .ifBlank { "instaone_media" }
        return "$base.$cleanExt"
    }

    fun validateOAuthCallbackUri(
        callbackUriString: String?,
        expectedRedirectUri: String,
        expectedState: String?
    ): OAuthCallbackResult {
        if (callbackUriString.isNullOrBlank()) {
            return OAuthCallbackResult.Error("Empty OAuth callback response.")
        }
        val uri = runCatching { URI(callbackUriString) }.getOrNull()
            ?: return OAuthCallbackResult.Error("Malformed OAuth callback URI.")
        val expected = runCatching { URI(expectedRedirectUri) }.getOrNull()
            ?: return OAuthCallbackResult.Error("Invalid redirect configuration.")

        if (!uri.scheme.equals(expected.scheme, ignoreCase = true) ||
            !uri.host.equals(expected.host, ignoreCase = true)
        ) {
            return OAuthCallbackResult.Error("Unexpected OAuth redirect target.")
        }

        val params = parseQueryParams(uri.rawQuery)
        val error = params["error_description"] ?: params["error"]
        if (!error.isNullOrBlank()) {
            return OAuthCallbackResult.Error(error.take(180))
        }

        val returnedState = params["state"]
        if (expectedState.isNullOrBlank() || returnedState != expectedState) {
            return OAuthCallbackResult.Error("Security state check failed. Please retry Instagram Login.")
        }

        val code = params["code"]?.takeIf { it.isNotBlank() }
        val fragmentParams = parseQueryParams(uri.rawFragment)
        val token = fragmentParams["access_token"]?.takeIf { it.isNotBlank() }
            ?: params["access_token"]?.takeIf { it.isNotBlank() }

        return when {
            token != null -> OAuthCallbackResult.AccessToken(token)
            code != null -> OAuthCallbackResult.AuthCode(code)
            else -> OAuthCallbackResult.Error("No authorization code received from Meta OAuth.")
        }
    }

    private fun parseQueryParams(raw: String?): Map<String, String> {
        if (raw.isNullOrBlank()) return emptyMap()
        return raw.split("&")
            .mapNotNull { pair ->
                val idx = pair.indexOf('=')
                if (idx <= 0) return@mapNotNull null
                val key = java.net.URLDecoder.decode(pair.substring(0, idx), Charsets.UTF_8.name())
                val value = java.net.URLDecoder.decode(pair.substring(idx + 1), Charsets.UTF_8.name())
                key to value
            }
            .toMap()
    }
}

sealed interface OAuthCallbackResult {
    data class AuthCode(val code: String) : OAuthCallbackResult
    data class AccessToken(val accessToken: String) : OAuthCallbackResult
    data class Error(val message: String) : OAuthCallbackResult
}
