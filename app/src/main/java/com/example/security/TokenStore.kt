package com.example.security

import android.content.Context
import android.content.SharedPreferences
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

interface TokenStorage {
    fun saveAccessToken(token: String)
    fun getAccessToken(): String?
    fun clearAccessToken()

    fun savePendingOAuthState(state: String)
    fun getPendingOAuthState(): String?
    fun clearPendingOAuthState()

    fun saveConnectedUsername(username: String)
    fun getConnectedUsername(): String?
    fun clearAll()
}

/**
 * Hardware-backed Android Keystore AES-256-GCM encrypted token storage.
 * Excluded from Auto Backup and Device Transfer via backup_rules.xml & data_extraction_rules.xml.
 * Zero plaintext OAuth tokens are ever written to disk or logs.
 */
class AndroidKeystoreTokenStore(context: Context) : TokenStorage {

    private val tokenPrefs: SharedPreferences =
        context.getSharedPreferences(TOKEN_PREFS_NAME, Context.MODE_PRIVATE)
    private val statePrefs: SharedPreferences =
        context.getSharedPreferences(STATE_PREFS_NAME, Context.MODE_PRIVATE)

    override fun saveAccessToken(token: String) {
        val encrypted = encrypt(token)
        tokenPrefs.edit()
            .putString(KEY_ACCESS_TOKEN, encrypted)
            .apply()
    }

    override fun getAccessToken(): String? {
        val encoded = tokenPrefs.getString(KEY_ACCESS_TOKEN, null) ?: return null
        return runCatching { decrypt(encoded) }.getOrNull()
    }

    override fun clearAccessToken() {
        tokenPrefs.edit().remove(KEY_ACCESS_TOKEN).remove(KEY_USERNAME).apply()
    }

    override fun savePendingOAuthState(state: String) {
        statePrefs.edit().putString(KEY_OAUTH_STATE, state).apply()
    }

    override fun getPendingOAuthState(): String? {
        return statePrefs.getString(KEY_OAUTH_STATE, null)
    }

    override fun clearPendingOAuthState() {
        statePrefs.edit().remove(KEY_OAUTH_STATE).apply()
    }

    override fun saveConnectedUsername(username: String) {
        tokenPrefs.edit().putString(KEY_USERNAME, username).apply()
    }

    override fun getConnectedUsername(): String? {
        return tokenPrefs.getString(KEY_USERNAME, null)
    }

    override fun clearAll() {
        tokenPrefs.edit().clear().apply()
        statePrefs.edit().clear().apply()
    }

    private fun getOrCreateSecretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
        val existing = keyStore.getEntry(KEY_ALIAS, null) as? KeyStore.SecretKeyEntry
        if (existing != null) return existing.secretKey

        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    private fun encrypt(plainText: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateSecretKey())
        val iv = cipher.iv
        val ciphertext = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
        val ivB64 = Base64.encodeToString(iv, Base64.NO_WRAP)
        val dataB64 = Base64.encodeToString(ciphertext, Base64.NO_WRAP)
        return "$ivB64:$dataB64"
    }

    private fun decrypt(payload: String): String {
        val parts = payload.split(":")
        require(parts.size == 2) { "Invalid encrypted payload format" }
        val iv = Base64.decode(parts[0], Base64.NO_WRAP)
        val ciphertext = Base64.decode(parts[1], Base64.NO_WRAP)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateSecretKey(), GCMParameterSpec(GCM_TAG_BITS, iv))
        return String(cipher.doFinal(ciphertext), Charsets.UTF_8)
    }

    companion object {
        private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
        private const val KEY_ALIAS = "instaone_oauth_aes256"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_TAG_BITS = 128
        private const val TOKEN_PREFS_NAME = "instaone_secure_tokens"
        private const val STATE_PREFS_NAME = "instaone_oauth_state"
        private const val KEY_ACCESS_TOKEN = "enc_access_token"
        private const val KEY_USERNAME = "connected_username"
        private const val KEY_OAUTH_STATE = "pending_state"

        fun generateCsrfState(): String {
            val bytes = ByteArray(24)
            SecureRandom().nextBytes(bytes)
            return Base64.encodeToString(bytes, Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP)
        }
    }
}
