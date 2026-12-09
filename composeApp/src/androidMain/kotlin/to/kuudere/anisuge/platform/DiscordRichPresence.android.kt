package com.r3ap3redit.anisurgex.platform

import android.app.Activity
import android.content.Context
import android.net.Uri
import com.r3ap3redit.anisurgex.AppComponent
import com.r3ap3redit.anisurgex.BuildConfig
import com.r3ap3redit.anisurgex.platform.discord.DiscordActivity
import com.r3ap3redit.anisurgex.platform.discord.DiscordAuth
import com.r3ap3redit.anisurgex.platform.discord.DiscordTokenStore
import com.r3ap3redit.anisurgex.platform.discord.DiscordGateway
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.util.concurrent.ConcurrentHashMap

actual object DiscordRichPresenceManager {
    private const val DISCORD_APP_LOGO_URL = "https://files.catbox.moe/634gs8.png"
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val connectionMutex = Mutex()
    private val auth = DiscordAuth()
    private val resolvedImageUrls = ConcurrentHashMap<String, String>()

    @Volatile private var tokenStore: DiscordTokenStore? = null
    @Volatile private var enabled = false
    @Volatile private var authenticated = false
    @Volatile private var usingUserToken = false
    @Volatile private var lastActivity: DiscordPresenceActivity? = null

    private val gateway: DiscordGateway = DiscordGateway(
        httpClient = AppComponent.httpClient,
        scope = scope,
        tokenProvider = {
            val store = tokenStore
            store?.accessToken() ?: store?.userToken()
        },
        onReady = { lastActivity?.let(::sendActivity) },
        onInvalidToken = ::refreshGatewayToken,
    )

    actual val availability = DiscordPresenceAvailability(
        supported = BuildConfig.DISCORD_CLIENT_ID.isNotBlank(),
        status = "Discord user-token (Kizzy-style) or OAuth",
    )

    actual val isAuthenticated: Boolean get() = authenticated

    val isUsingUserToken: Boolean get() = usingUserToken

    fun isConnected(): Boolean = authenticated && enabled && gateway.ready

    fun initialize(context: Context) {
        if (tokenStore != null) return
        tokenStore = DiscordTokenStore(context)

        // Restore previous session on cold start
        val store = tokenStore!!
        val userToken = store.userToken()
        authenticated = !userToken.isNullOrBlank() || store.accessToken() != null
        if (!userToken.isNullOrBlank()) {
            android.util.Log.i("DiscordRPC", "initialize: restored user token from KeyStore")
            usingUserToken = true
            authenticated = true
        }
    }

    fun authorize(activity: Activity, onComplete: (Boolean) -> Unit) {
        if (!availability.supported) {
            onComplete(false)
            return
        }
        initialize(activity.applicationContext)
        scope.launch {
            val result = runCatching {
                val tokens = auth.authorize(activity)
                val store = tokenStore ?: error("Discord token store is unavailable")
                store.clearUserToken()
                store.store(tokens)
                check(store.accessToken() != null) { "Discord access token was not persisted" }
                usingUserToken = false
                authenticated = true
                reconnect()
            }
            result.exceptionOrNull()?.let { error ->
                android.util.Log.e("DiscordOAuth", "Authorization failed: ${error.message}", error)
            }
            activity.runOnUiThread { onComplete(result.isSuccess) }
        }
    }

    actual fun authenticateUserToken(rawToken: String) {
        if (!availability.supported || rawToken.isBlank()) {
            android.util.Log.w("DiscordRPC", "authenticateUserToken: availability=${availability.supported} tokenBlank=${rawToken.isBlank()}")
            return
        }
        val store = tokenStore
        if (store == null) {
            android.util.Log.e("DiscordRPC", "authenticateUserToken: tokenStore is null!")
            return
        }
        // Store token synchronously so tokenProvider can read it immediately
        store.clear()
        store.storeUserToken(rawToken)
        usingUserToken = true
        authenticated = true
        enabled = true

        android.util.Log.i("DiscordRPC", "authenticateUserToken: stored, connecting...")
        scope.launch {
            gateway.connect()
        }
    }

    fun handleOAuthCallback(uri: Uri?) {
        if (uri != null) auth.handleCallback(uri)
    }

    actual fun authenticate(token: String) {
        if (!availability.supported || token.isBlank()) return
        if (tokenStore == null) return
        scope.launch {
            // The encrypted session belongs to the application, not the Settings page.
            // Re-emitting the DataStore marker must not reset an existing connection.
            usingUserToken = !tokenStore?.userToken().isNullOrBlank()
            authenticated = usingUserToken || tokenStore?.accessToken() != null
            if (usingUserToken) {
                if (enabled) gateway.connect()
            } else if (authenticated) {
                refreshAndReconnect()
            }
        }
    }

    actual fun configure(enabled: Boolean) {
        android.util.Log.i("DiscordRPC", "configure: enabled=$enabled authenticated=$authenticated usingUserToken=$usingUserToken")
        this.enabled = enabled && availability.supported
        if (!this.enabled) {
            lastActivity = null
            gateway.clear()
            gateway.disconnect()
        } else {
            val hasToken = usingUserToken || authenticated
            if (hasToken) {
                android.util.Log.i("DiscordRPC", "configure: calling gateway.connect()")
                if (usingUserToken) gateway.connect()
                else scope.launch { refreshAndReconnect() }
                lastActivity?.let(::sendActivity)
            }
        }
    }

    actual fun logout() {
        enabled = false
        authenticated = false
        usingUserToken = false
        lastActivity = null
        gateway.disconnect()
        tokenStore?.clear()
    }

    actual fun update(activity: DiscordPresenceActivity) {
        val hasToken = usingUserToken || authenticated
        android.util.Log.i("DiscordRPC", "update: enabled=$enabled authenticated=$authenticated usingUserToken=$usingUserToken hasToken=$hasToken")
        if (!enabled) return
        if (!hasToken) return
        lastActivity = activity
        sendActivity(activity)
    }

    actual fun clear() {
        lastActivity = null
        gateway.clear()
    }

    actual fun shutdown() {
        gateway.disconnect()
        auth.close()
    }

    private fun sendActivity(activity: DiscordPresenceActivity) {
        if (!enabled) return
        scope.launch {
            val largeImage = activity.largeImageUrl?.let { resolveDiscordImage(it) }
            val smallImage = resolveDiscordImage(DISCORD_APP_LOGO_URL)
            gateway.update(
                DiscordActivity(
                    details = activity.details.trim().ifBlank { "Watching anime" },
                    state = activity.state.trim().ifBlank { "On Mizuki" },
                    startTimestampMillis = activity.startTimestampMillis,
                    endTimestampMillis = activity.endTimestampMillis,
                    largeImageUrl = largeImage,
                    largeImageText = activity.largeImageText.trimPresenceField("Mizuki"),
                    smallImageUrl = smallImage,
                    smallImageText = "Mizuki",
                    buttonLabels = activity.buttons.map { it.label },
                    buttonUrls = activity.buttons.map { it.url },
                    applicationId = BuildConfig.DISCORD_CLIENT_ID.trim(),
                    platform = "android",
                ),
            )
        }
    }

    private suspend fun resolveDiscordImage(url: String): String? {
        val normalized = url.trim()
        if (normalized.isBlank()) return null
        if (normalized.startsWith("mp:") || normalized.startsWith("attachments/") || normalized.startsWith("external/")) {
            return normalized
        }
        resolvedImageUrls[normalized]?.let { return it }
        return runCatching {
            val resolved = AppComponent.httpClient.get("https://kizzy-api.cjjdxhdjd.workers.dev/image") {
                parameter("url", normalized)
            }.body<JsonObject>()["id"]?.jsonPrimitive?.content
            resolved?.takeIf { it.startsWith("mp:") }?.also { resolvedImageUrls[normalized] = it }
        }.getOrNull()
    }

    private fun String.trimPresenceField(fallback: String? = null): String? {
        val value = trim().ifBlank { fallback ?: return null }
        return value.take(128).let { if (it.length == 1) "$it " else it }
    }

    private fun refreshGatewayToken() {
        scope.launch {
            gateway.disconnect()
            refreshAndReconnect(force = true)
        }
    }

    private suspend fun reconnect() {
        connectionMutex.withLock {
            if (enabled) gateway.connect()
        }
    }

    private suspend fun refreshAndReconnect(force: Boolean = false) {
        connectionMutex.withLock {
            val store = tokenStore ?: return
            val refresh = store.refreshToken()
            val expiresSoon = store.expiresAtMillis() <= System.currentTimeMillis() + 60 * 60 * 1_000L
            if ((force || expiresSoon) && !refresh.isNullOrBlank()) {
                val refreshed = runCatching { auth.refresh(refresh) }.getOrNull()
                if (refreshed == null) {
                    logout()
                    return
                }
                store.store(refreshed)
            }
            authenticated = store.accessToken() != null
            if (enabled && authenticated) gateway.connect()
        }
    }
}
