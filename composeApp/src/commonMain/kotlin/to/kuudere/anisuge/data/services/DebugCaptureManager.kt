package com.r3ap3redit.anisurgex.data.services

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.time.Clock
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import io.ktor.client.HttpClient
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import com.r3ap3redit.anisurgex.data.models.SessionInfo
import com.r3ap3redit.anisurgex.platform.AppVersion
import com.r3ap3redit.anisurgex.platform.AppBuildNumber
import com.r3ap3redit.anisurgex.platform.PlatformName
import com.r3ap3redit.anisurgex.platform.deviceSessionMeta

@Serializable
data class DebugLogEntry(
    val timestamp: String = currentTimeIso(),
    val tag: String,
    val message: String,
    val level: String = "info",
)

@Serializable
data class DebugEvent(
    val timestamp: String = currentTimeIso(),
    val type: String,
    val data: String = "",
)

@Serializable
data class DebugUserFeedback(
    val whatDidYouDo: String = "",
    val whatWasExpected: String = "",
    val whatActuallyHappened: String = "",
)

@Serializable
data class DebugSubmitPayload(
    val logs: List<DebugLogEntry>,
    val events: List<DebugEvent>,
    val deviceInfo: Map<String, String>,
    val userFeedback: DebugUserFeedback,
)

@Serializable
data class DebugErrorResponse(val error: String)

    data class CaptureResult(
    val logs: List<DebugLogEntry>,
    val events: List<DebugEvent>,
    val deviceInfo: Map<String, String>,
)

private fun currentTimeIso(): String = Clock.System.now().toString()

// Sentry error-mirror dedupe window (see DebugCaptureManager.log).
private const val SENTRY_ERROR_DEDUPE_MS = 30L * 60L * 1000L

object DebugCaptureManager {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    // Sentry error-mirror dedupe (portable commonMain: no java.util.concurrent).
    private val sentryErrorDedupe = HashMap<String, Long>()

    private fun currentTimeMs(): Long = Clock.System.now().toEpochMilliseconds()

    private fun shouldReportSentryError(key: String): Boolean = synchronized(sentryErrorDedupe) {
        val now = currentTimeMs()
        val last = sentryErrorDedupe[key]
        if (last == null || now - last > SENTRY_ERROR_DEDUPE_MS) {
            sentryErrorDedupe[key] = now
            if (sentryErrorDedupe.size > 500) sentryErrorDedupe.clear()
            true
        } else {
            false
        }
    }

    private val _isCapturing = MutableStateFlow(false)
    val isCapturing: StateFlow<Boolean> = _isCapturing.asStateFlow()

    private val _logs = mutableListOf<DebugLogEntry>()
    private val _events = mutableListOf<DebugEvent>()
    private val _capturedLogs = MutableStateFlow<List<DebugLogEntry>>(emptyList())
    private val _capturedEvents = MutableStateFlow<List<DebugEvent>>(emptyList())

    val capturedLogs: StateFlow<List<DebugLogEntry>> = _capturedLogs.asStateFlow()
    val capturedEvents: StateFlow<List<DebugEvent>> = _capturedEvents.asStateFlow()

    private var _deviceInfo: MutableMap<String, String> = mutableMapOf()

    fun startCapture() {
        _logs.clear()
        _events.clear()
        captureDeviceInfo()
        log("DebugCapture", "Capture session started", "info")
        event("capture_started", "")
        _isCapturing.value = true
        _capturedLogs.value = _logs.toList()
        _capturedEvents.value = _events.toList()
    }

    fun stopCapture(): CaptureResult {
        log("DebugCapture", "Capture session stopped", "info")
        event("capture_stopped", "")
        _isCapturing.value = false
        val result = CaptureResult(
            logs = _logs.toList(),
            events = _events.toList(),
            deviceInfo = _deviceInfo.toMap(),
        )
        _capturedLogs.value = _logs.toList()
        _capturedEvents.value = _events.toList()
        return result
    }

    fun clear() {
        _logs.clear()
        _events.clear()
        _capturedLogs.value = emptyList()
        _capturedEvents.value = emptyList()
        _deviceInfo.clear()
    }

    fun log(tag: String, message: String, level: String = "info", sentryMessage: String? = null) {
        // Mirror error-level logs to Sentry even when no capture session is active —
        // these are the in-app failures (stream errors, player init, sync) that never
        // crash the process but leave the user on a black/broken screen. Deduped per
        // message: server probes re-fire the same error many times per episode load.
        // sentryMessage lets a caller collapse volatile detail (episode, server) into one
        // stable report while keeping the full text in the local capture log.
        if (level == "error") {
            val dedupeKey = "[$tag] ${sentryMessage ?: message}"
            if (shouldReportSentryError(dedupeKey)) {
                SentryReporter.captureMessage(dedupeKey, context = mapOf("capture_tag" to tag))
            }
        }
        if (!_isCapturing.value) return
        val entry = DebugLogEntry(tag = tag, message = message, level = level)
        _logs.add(entry)
        _capturedLogs.value = _logs.toList()
        if (_logs.size > 2000) {
            val excess = _logs.size - 2000
            repeat(excess) { _logs.removeFirstOrNull() }
        }
    }

    fun event(type: String, data: String = "") {
        if (!_isCapturing.value) return
        val entry = DebugEvent(type = type, data = data)
        _events.add(entry)
        _capturedEvents.value = _events.toList()
        if (_events.size > 1000) {
            val excess = _events.size - 1000
            repeat(excess) { _events.removeFirstOrNull() }
        }
    }

    private fun captureDeviceInfo() {
        val meta = deviceSessionMeta()
        _deviceInfo = mutableMapOf(
            "deviceName" to meta.deviceName,
            "os" to meta.os,
            "platform" to PlatformName,
            "appVersion" to AppVersion,
            "appBuild" to AppBuildNumber.toString(),
        )
    }

    fun setStreamingServer(server: String) {
        _deviceInfo["streamingServer"] = server
    }

    fun setProxyStatus(status: String) {
        _deviceInfo["proxyStatus"] = status
    }

    suspend fun submitToBackend(
        session: SessionInfo,
        feedback: DebugUserFeedback,
        httpClient: HttpClient,
    ): Result<Unit> {
        val jwt = session.anisurgeToken ?: return Result.failure(Exception("No Anisurge token"))
        val payload = DebugSubmitPayload(
            logs = _logs.toList(),
            events = _events.toList(),
            deviceInfo = _deviceInfo.toMap(),
            userFeedback = feedback,
        )
        return try {
            val response = httpClient.post("${AnisurgeApi.v1Base}/debug/session/submit") {
                contentType(ContentType.Application.Json)
                header("Authorization", "Bearer $jwt")
                setBody(payload)
            }
            if (response.status.isSuccess()) {
                Result.success(Unit)
            } else {
                val msg = runCatching {
                    Json.decodeFromString<DebugErrorResponse>(response.bodyAsText()).error
                }.getOrElse { "Failed (${response.status.value})" }
                Result.failure(Exception(msg))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
