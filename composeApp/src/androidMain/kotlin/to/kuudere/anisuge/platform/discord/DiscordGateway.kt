package com.r3ap3redit.anisurgex.platform.discord

import android.util.Log
import io.ktor.client.HttpClient
import io.ktor.client.plugins.websocket.webSocket
import io.ktor.websocket.Frame
import io.ktor.websocket.WebSocketSession
import io.ktor.websocket.readText
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import kotlin.math.min
import kotlin.random.Random

data class DiscordActivity(
    val details: String,
    val state: String,
    val startTimestampMillis: Long?,
    val endTimestampMillis: Long?,
    val largeImageUrl: String? = null,
    val largeImageText: String? = null,
    val smallImageUrl: String? = null,
    val smallImageText: String? = null,
    val buttonLabels: List<String> = emptyList(),
    val buttonUrls: List<String> = emptyList(),
    val applicationId: String? = null,
    val platform: String? = null,
)

class DiscordGateway(
    private val httpClient: HttpClient,
    private val scope: CoroutineScope,
    private val tokenProvider: () -> String?,
    private val onReady: () -> Unit,
    private val onInvalidToken: () -> Unit,
) {
    private val json = Json { ignoreUnknownKeys = true }
    private var job: Job? = null
    private var heartbeatJob: Job? = null
    private var session: WebSocketSession? = null
    private var sessionId: String? = null
    private var sequence: Int? = null
    private var pendingActivity: DiscordActivity? = null
    @Volatile var ready = false
        private set
    private var heartbeatAcknowledged = true

    @Synchronized
    fun connect() {
        if (job?.isActive == true) return
        job = scope.launch { connectLoop() }
    }

    @Synchronized
    fun disconnect(clearSession: Boolean = true) {
        heartbeatJob?.cancel()
        heartbeatJob = null
        job?.cancel()
        job = null
        session = null
        ready = false
        if (clearSession) {
            sessionId = null
            sequence = null
        }
    }

    fun update(activity: DiscordActivity) {
        pendingActivity = activity
        Log.i(TAG, "Presence queued details=${activity.details} state=${activity.state}")
        if (ready) scope.launch { sendPresence(activity) }
    }

    fun clear() {
        pendingActivity = null
        if (ready) scope.launch { sendPresence(null) }
    }

    private suspend fun connectLoop() {
        var attempts = 0
        while (scope.isActive) {
            val token = tokenProvider() ?: return
            var closeCode = 4000
            try {
                httpClient.webSocket(GATEWAY_URL) {
                    session = this
                    ready = false
                    heartbeatAcknowledged = true
                    for (frame in incoming) {
                        if (frame !is Frame.Text) continue
                        val message = runCatching { json.parseToJsonElement(frame.readText()).jsonObject }.getOrNull() ?: continue
                        message["s"]?.jsonPrimitive?.intOrNull?.let { sequence = it }
                        when (message["op"]?.jsonPrimitive?.intOrNull) {
                            OP_HELLO -> {
                                val interval = message["d"]?.jsonObject
                                    ?.get("heartbeat_interval")?.jsonPrimitive?.contentOrNull?.toLongOrNull()
                                    ?: DEFAULT_HEARTBEAT_MS
                                startHeartbeat(interval)
                                val action = reconnectAction(closeCode, sessionId, sequence)
                                if (action is ReconnectAction.Resume) {
                                    sendResume(token, action)
                                } else {
                                    sendIdentify(token)
                                }
                            }
                            OP_HEARTBEAT -> sendHeartbeat()
                            OP_HEARTBEAT_ACK -> heartbeatAcknowledged = true
                            OP_RECONNECT -> session?.outgoing?.close()
                            OP_INVALID_SESSION -> {
                                val resumable = message["d"]?.jsonPrimitive?.contentOrNull?.toBooleanStrictOrNull() == true
                                if (!resumable) {
                                    sessionId = null
                                    sequence = null
                                }
                                session?.outgoing?.close()
                            }
                            OP_DISPATCH -> when (message["t"]?.jsonPrimitive?.contentOrNull) {
                                "READY" -> {
                                    val data = message["d"]?.jsonObject
                                    sessionId = data?.get("session_id")?.jsonPrimitive?.contentOrNull
                                    ready = true
                                    Log.i(TAG, "Gateway READY; sending pending presence")
                                    attempts = 0
                                    onReady()
                                    pendingActivity?.let { sendPresence(it) }
                                }
                                "RESUMED" -> {
                                    ready = true
                                    Log.i(TAG, "Gateway RESUMED; sending pending presence")
                                    attempts = 0
                                    onReady()
                                    pendingActivity?.let { sendPresence(it) }
                                }
                            }
                        }
                    }
                    closeCode = closeReason.await()?.code?.toInt() ?: CLOSE_RECONNECT
                }
            } catch (_: Throwable) {
                closeCode = CLOSE_RECONNECT
            } finally {
                heartbeatJob?.cancel()
                heartbeatJob = null
                session = null
                ready = false
            }

            when (reconnectAction(closeCode, sessionId, sequence)) {
                ReconnectAction.Stop -> return
                ReconnectAction.RefreshToken -> {
                    onInvalidToken()
                    return
                }
                else -> Unit
            }
            attempts++
            delay(reconnectDelay(attempts))
        }
    }

    private fun startHeartbeat(interval: Long) {
        heartbeatJob?.cancel()
        heartbeatJob = scope.launch {
            val delayMs = (interval * (0.95 + Random.nextDouble() * 0.1)).toLong()
            while (isActive && session != null) {
                delay(delayMs)
                if (!heartbeatAcknowledged) {
                    session?.outgoing?.close()
                    return@launch
                }
                heartbeatAcknowledged = false
                sendHeartbeat()
            }
        }
    }

    private suspend fun sendIdentify(token: String) {
        Log.i(TAG, "Sending Gateway IDENTIFY")
        session?.send(Frame.Text(buildJsonObject {
            put("op", OP_IDENTIFY)
            putJsonObject("d") {
                put("token", token)
                put("intents", 0)
                putJsonObject("properties") {
                    put("os", "android")
                    put("browser", "Discord Android")
                    put("device", "Mizuki")
                }
            }
        }.toString()))
    }

    private suspend fun sendResume(token: String, action: ReconnectAction.Resume) {
        session?.send(Frame.Text(buildJsonObject {
            put("op", OP_RESUME)
            putJsonObject("d") {
                put("token", "Bearer $token")
                put("session_id", action.sessionId)
                put("seq", action.sequence)
            }
        }.toString()))
    }

    private suspend fun sendHeartbeat() {
        session?.send(Frame.Text(buildJsonObject {
            put("op", OP_HEARTBEAT)
            sequence?.let { put("d", it) } ?: put("d", JsonNull)
        }.toString()))
    }

    private suspend fun sendPresence(activity: DiscordActivity?) {
        Log.i(TAG, "Sending presence active=${activity != null}")
        val activities = activity?.let { value ->
            buildJsonArray {
                add(buildJsonObject {
                    put("name", "Mizuki")
                    put("type", 3)
                    put("details", value.details.take(128))
                    put("state", value.state.take(128))
                    buildJsonObject {
                        value.startTimestampMillis?.let { put("start", it) }
                        value.endTimestampMillis?.let { put("end", it) }
                    }.takeIf { it.isNotEmpty() }?.let { put("timestamps", it) }
                    val assets = buildJsonObject {
                        value.largeImageUrl?.let { put("large_image", it) }
                        value.largeImageText?.let { put("large_text", it.take(128)) }
                        value.smallImageUrl?.let { put("small_image", it) }
                        value.smallImageText?.let { put("small_text", it.take(128)) }
                    }
                    if (assets.isNotEmpty()) put("assets", assets)
                    if (value.buttonLabels.isNotEmpty()) {
                        putJsonArray("buttons") {
                            value.buttonLabels.take(2).forEach { add(JsonPrimitive(it)) }
                        }
                    }
                    if (value.buttonUrls.isNotEmpty()) {
                        putJsonObject("metadata") {
                            putJsonArray("button_urls") {
                                value.buttonUrls.take(2).forEach { add(JsonPrimitive(it)) }
                            }
                        }
                    }
                    value.applicationId?.let { put("application_id", it) }
                    value.platform?.let { put("platform", it) }
                })
            }
        } ?: JsonArray(emptyList())
        session?.send(Frame.Text(buildJsonObject {
            put("op", OP_PRESENCE)
            putJsonObject("d") {
                put("since", 0)
                put("status", "online")
                put("afk", false)
                put("activities", activities)
            }
        }.toString()))
    }

    private fun reconnectDelay(attempt: Int): Long {
        val base = min(64_000L, 1_000L shl (attempt - 1).coerceAtMost(6))
        return (base * (0.75 + Random.nextDouble() * 0.5)).toLong()
    }

    companion object {
        private const val TAG = "DiscordGW"
        private const val GATEWAY_URL = "wss://gateway.discord.gg/?v=10&encoding=json"
        private const val DEFAULT_HEARTBEAT_MS = 41_250L
        private const val CLOSE_RECONNECT = 4000
        private const val OP_DISPATCH = 0
        private const val OP_HEARTBEAT = 1
        private const val OP_IDENTIFY = 2
        private const val OP_PRESENCE = 3
        private const val OP_RESUME = 6
        private const val OP_RECONNECT = 7
        private const val OP_INVALID_SESSION = 9
        private const val OP_HELLO = 10
        private const val OP_HEARTBEAT_ACK = 11
    }
}
