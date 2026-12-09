package com.r3ap3redit.anisurgex.platform.discord

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import android.util.Log
import androidx.core.content.edit
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

class DiscordTokenStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun store(tokens: DiscordTokens) {
        prefs.edit {
            putString(ACCESS_TOKEN, encrypt(tokens.accessToken))
            putString(REFRESH_TOKEN, encrypt(tokens.refreshToken))
            putLong(EXPIRES_AT_MS, System.currentTimeMillis() + tokens.expiresInSeconds * 1_000L)
        }
        Log.i(TAG, "OAuth tokens persisted access=${accessToken() != null} refresh=${refreshToken() != null}")
    }

    fun accessToken(): String? = prefs.getString(ACCESS_TOKEN, null)?.let(::decrypt)

    fun refreshToken(): String? = prefs.getString(REFRESH_TOKEN, null)?.let(::decrypt)

    fun expiresAtMillis(): Long = prefs.getLong(EXPIRES_AT_MS, 0L)

    fun userToken(): String? = prefs.getString(USER_TOKEN, null)?.let(::decrypt)

    fun storeUserToken(token: String) {
        prefs.edit { putString(USER_TOKEN, encrypt(token)) }
    }

    fun clear() {
        prefs.edit { clear() }
    }

    fun clearUserToken() {
        prefs.edit { remove(USER_TOKEN) }
    }

    private fun encrypt(value: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key())
        val encrypted = cipher.doFinal(value.toByteArray(StandardCharsets.UTF_8))
        return Base64.encodeToString(cipher.iv + encrypted, Base64.NO_WRAP)
    }

    private fun decrypt(value: String): String? = runCatching {
        val data = Base64.decode(value, Base64.NO_WRAP)
        require(data.size > IV_SIZE)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(
            Cipher.DECRYPT_MODE,
            key(),
            GCMParameterSpec(GCM_TAG_BITS, data.copyOfRange(0, IV_SIZE)),
        )
        String(cipher.doFinal(data.copyOfRange(IV_SIZE, data.size)), StandardCharsets.UTF_8)
    }.getOrNull()

    private fun key(): SecretKey {
        val store = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        (store.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
            .apply { init(spec) }
            .generateKey()
    }

    companion object {
        private const val TAG = "DiscordOAuth"
        private const val PREFS_NAME = "discord_oauth"
        private const val ACCESS_TOKEN = "access_token"
        private const val REFRESH_TOKEN = "refresh_token"
        private const val EXPIRES_AT_MS = "expires_at_ms"
        private const val USER_TOKEN = "user_token"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "anisurge_discord_oauth"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val IV_SIZE = 12
        private const val GCM_TAG_BITS = 128
    }
}
