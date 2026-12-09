package com.r3ap3redit.anisurgex.platform.discord

import androidx.core.net.toUri
import android.app.Activity
import android.net.Uri
import android.util.Log
import android.util.Base64
import androidx.browser.customtabs.CustomTabsIntent
import com.r3ap3redit.anisurgex.BuildConfig
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.forms.submitForm
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode
import io.ktor.http.Parameters
import io.ktor.http.parameters
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.withTimeout
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.security.SecureRandom

data class DiscordTokens(
    val accessToken: String,
    val refreshToken: String,
    val expiresInSeconds: Long,
)

class DiscordAuth {
    private val client = HttpClient(OkHttp) {
        install(HttpTimeout) {
            requestTimeoutMillis = 15_000L
            connectTimeoutMillis = 10_000L
            socketTimeoutMillis = 15_000L
        }
        expectSuccess = false
    }
    private var pendingCallback: CompletableDeferred<Uri>? = null

    suspend fun authorize(activity: Activity): DiscordTokens {
        val verifier = randomUrlSafe(64)
        val challenge = urlSafeSha256(verifier)
        val state = randomUrlSafe(24)
        val callback = CompletableDeferred<Uri>()
        pendingCallback = callback
        try {
            val url = buildString {
                append(AUTHORIZE_URL)
                append("?client_id=").append(encode(BuildConfig.DISCORD_CLIENT_ID))
                append("&response_type=code")
                append("&redirect_uri=").append(encode(REDIRECT_URI))
                append("&scope=").append(encode(SCOPES))
                append("&state=").append(encode(state))
                append("&code_challenge_method=S256")
                append("&code_challenge=").append(encode(challenge))
            }
            Log.i("DiscordOAuth", "Launching Discord OAuth")
            CustomTabsIntent.Builder().build().launchUrl(activity, (url).toUri())
            val callbackUri = withTimeout(CALLBACK_TIMEOUT_MS) { callback.await() }
            val returnedState = callbackUri.getQueryParameter("state")
            val error = callbackUri.getQueryParameter("error")
            val code = callbackUri.getQueryParameter("code")
            if (returnedState != state) throw DiscordAuthException.StateMismatch
            if (error != null || code.isNullOrBlank()) throw DiscordAuthException.Denied
            Log.i("DiscordOAuth", "OAuth callback code received; exchanging token")
            return exchange(
                grantType = "authorization_code",
                parameters {
                    append("code", code)
                    append("redirect_uri", REDIRECT_URI)
                    append("code_verifier", verifier)
                },
            )
        } finally {
            if (pendingCallback === callback) pendingCallback = null
        }
    }

    fun handleCallback(uri: Uri): Boolean {
        if (uri.scheme != CALLBACK_SCHEME || uri.host != CALLBACK_HOST || uri.path != CALLBACK_PATH) return false
        Log.i("DiscordOAuth", "Deep-link callback received")
        return pendingCallback?.complete(uri) == true
    }

    suspend fun refresh(refreshToken: String): DiscordTokens = exchange(
        grantType = "refresh_token",
        parameters { append("refresh_token", refreshToken) },
    )

    fun close() = client.close()

    private suspend fun exchange(grantType: String, extra: Parameters): DiscordTokens {
        val response = client.submitForm(
            url = TOKEN_URL,
            formParameters = parameters {
                append("client_id", BuildConfig.DISCORD_CLIENT_ID)
                append("grant_type", grantType)
                extra.forEach { name, values -> values.forEach { append(name, it) } }
            },
        )
        val body = response.bodyAsText()
        if (response.status.value !in 200..299) {
            throw DiscordAuthException.TokenExchange(response.status.value, body)
        }
        val json = org.json.JSONObject(body)
        return DiscordTokens(
            accessToken = json.getString("access_token"),
            refreshToken = json.optString("refresh_token"),
            expiresInSeconds = json.optLong("expires_in"),
        )
    }

    private fun encode(value: String): String = URLEncoder.encode(value, StandardCharsets.UTF_8.name())

    private fun randomUrlSafe(length: Int): String {
        val bytes = ByteArray(length)
        SecureRandom().nextBytes(bytes)
        return Base64.encodeToString(bytes, Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP)
    }

    private fun urlSafeSha256(value: String): String = Base64.encodeToString(
        MessageDigest.getInstance("SHA-256").digest(value.toByteArray(StandardCharsets.UTF_8)),
        Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP,
    )

    companion object {
        const val REDIRECT_URI = "anisurgex://discord/callback"
        private const val CALLBACK_SCHEME = "anisurgex"
        private const val CALLBACK_HOST = "discord"
        private const val CALLBACK_PATH = "/callback"
        private const val CALLBACK_TIMEOUT_MS = 120_000L
        private const val AUTHORIZE_URL = "https://discord.com/oauth2/authorize"
        private const val TOKEN_URL = "https://discord.com/api/v10/oauth2/token"
        private const val SCOPES = "identify"
    }
}

sealed class DiscordAuthException(message: String) : Exception(message) {
    data class TokenExchange(val status: Int, val body: String) : DiscordAuthException("Discord token exchange failed: HTTP $status")
    data object StateMismatch : DiscordAuthException("Discord OAuth state did not match")
    data object Denied : DiscordAuthException("Discord authorization was denied")
    data object TimedOut : DiscordAuthException("Discord authorization timed out")
    data object Cancelled : DiscordAuthException("Discord authorization was cancelled")
}
