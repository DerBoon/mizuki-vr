package com.r3ap3redit.anisurgex.data.services

import com.r3ap3redit.anisurgex.data.models.*
import io.ktor.client.HttpClient
import io.ktor.client.request.accept
import io.ktor.client.request.header
import io.ktor.client.request.request
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.contentType
import io.ktor.http.encodeURLPathPart
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.put
import kotlin.time.TimeSource

class ViewingFeaturesException(
    val code: String,
    override val message: String,
    val status: Int? = null,
) : Exception(message)

/**
 * Account-level viewing features: the server-gated Mizuki Wrapped / viewing insights
 * pipeline and device-to-device playback handoff. No profile selection exists anymore;
 * requests carry only the Anisurge JWT (insights and handoff additionally require a
 * live per-device session server-side).
 */
class ViewingFeaturesService(
    private val sessionStore: SessionStore,
    private val client: HttpClient,
) {
    private val json = Json { ignoreUnknownKeys = true; explicitNulls = false }
    private val featureMutex = Mutex()
    private val featureLock = Any()
    private val startedAt = TimeSource.Monotonic.markNow()
    private val observerScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val _features = MutableStateFlow(ViewingFeatureState())
    val features: StateFlow<ViewingFeatureState> = _features.asStateFlow()
    private val _insightsUpdates = MutableSharedFlow<Unit>(
        replay = 0, extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )
    /** Confirmed upload, including a retry after a lost acknowledgement. */
    val insightsUpdates: SharedFlow<Unit> = _insightsUpdates.asSharedFlow()
    private val _viewingUploadStatus = MutableStateFlow<ViewingUploadStatus?>(null)
    val viewingUploadStatus: StateFlow<ViewingUploadStatus?> = _viewingUploadStatus.asStateFlow()
    private var checkedAtMonotonicMillis: Long? = null
    private val uploadAttemptCounter = Any()
    private var uploadAttempt = 0L

    init {
        // The insights policy is server-gated and time-boxed; keep it fresh for the
        // Home entry point even when no dialog is open.
        observerScope.launch {
            while (true) {
                refreshFeatures()
                delay(FEATURE_TTL_MS)
            }
        }
    }

    suspend fun refreshFeatures(): Result<Unit> = featureMutex.withLock {
        try {
            val payload = rawRequest<JsonObject>(HttpMethod.Get, "/features", noStore = true)
            synchronized(featureLock) {
                val before = _features.value
                val now = Clock.System.now()
                val refreshed = decodeInsightsFeature(payload, now).copy(
                    checkedAtEpochMillis = now.toEpochMilliseconds(),
                )
                checkedAtMonotonicMillis = monotonicMillis()
                _features.value = refreshed.copy(generation = nextInsightsFeatureGeneration(before, refreshed))
            }
            Result.success(Unit)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            disableFeatures(visibleMessage(error))
            Result.failure(error)
        }
    }

    /** Both the monotonic freshness lease and the server's absolute period must still be valid. */
    fun insightsEnabledFor(): Boolean = synchronized(featureLock) {
        val value = _features.value
        val checked = checkedAtMonotonicMillis
        if (checked == null || monotonicMillis() - checked !in 0 until FEATURE_TTL_MS) {
            if (value.viewingInsightsEnabled) disableFeaturesLocked(null)
            return@synchronized false
        }
        val enabled = viewingInsightsActiveAt(value, Clock.System.now())
        if (value.viewingInsightsEnabled && !enabled) {
            checkedAtMonotonicMillis = null
            // Retain the last disclosure, but revoke this recorder generation immediately.
            _features.value = value.copy(viewingInsightsEnabled = false, loading = false, generation = value.generation + 1)
        }
        enabled
    }

    suspend fun submitViewingEvents(
        events: List<ViewingEvent>,
        expectedFeatureGeneration: Long? = null,
    ): Result<Int> {
        val originalGate = synchronized(featureLock) { _features.value }
        val featureGeneration = expectedFeatureGeneration ?: originalGate.generation
        var attempt: Long? = null
        return try {
            require(events.size in 1..30) { "Viewing event batches must contain 1–30 events" }
            events.forEach {
                require(it.playedSeconds.isFinite() && it.playedSeconds > 0.0 && it.playedSeconds <= 60.0) { "Invalid played seconds" }
                require(it.eventId.isNotBlank() && it.playbackSessionId.isNotBlank() && it.sequence > 0) { "Invalid viewing event identity" }
                requireCatalogId(it.animeId)
                requireCatalogId(it.episodeId)
            }
            if (featureCheckIsStale()) refreshFeatures().getOrThrow()
            requireInsightsGate(featureGeneration)
            attempt = synchronized(uploadAttemptCounter) {
                uploadAttempt++
                val before = _viewingUploadStatus.value ?: ViewingUploadStatus()
                _viewingUploadStatus.value = before.copy(uploading = true)
                uploadAttempt
            }
            val body = buildJsonObject { put("events", json.encodeToJsonElement(events)) }
            suspend fun send() = rawRequest<AcceptedEventsResponse>(
                HttpMethod.Post, "/insights/events", body, noStore = true, insightsGeneration = featureGeneration,
            )
            var retried = false
            val response = try {
                send()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (firstFailure: Exception) {
                if (!retryableViewingUpload(firstFailure)) throw firstFailure
                // Never retry measured intervals under cached permission or a different policy.
                // Identical event ids make a lost-success response safe to send once more.
                delay(500)
                requireInsightsGate(featureGeneration)
                refreshFeatures().getOrThrow()
                requireInsightsGate(featureGeneration)
                retried = true
                send()
            }
            requireInsightsGate(featureGeneration)
            require(response.accepted in 0..events.size) { "Invalid viewing event acknowledgement" }
            synchronized(featureLock) {
                requireInsightsGate(featureGeneration)
                if (attempt == uploadAttempt) {
                    _viewingUploadStatus.value = ViewingUploadStatus(
                        acceptedEvents = response.accepted,
                        lastAcceptedAt = if (response.accepted > 0) Clock.System.now().toString() else _viewingUploadStatus.value?.lastAcceptedAt,
                    )
                }
                if (response.accepted > 0 || retried) _insightsUpdates.tryEmit(Unit)
            }
            Result.success(response.accepted)
        } catch (cancelled: CancellationException) {
            if (attempt != null) synchronized(featureLock) {
                if (attempt == uploadAttempt) {
                    _viewingUploadStatus.value = _viewingUploadStatus.value?.copy(uploading = false)
                }
            }
            throw cancelled
        } catch (error: Exception) {
            if (attempt != null) synchronized(featureLock) {
                if (attempt == uploadAttempt) {
                    val before = _viewingUploadStatus.value ?: ViewingUploadStatus()
                    _viewingUploadStatus.value = if (_features.value.generation == featureGeneration) {
                        before.copy(uploading = false, failureCode = viewingUploadFailureCode(error), httpStatus = (error as? ViewingFeaturesException)?.status)
                    } else before.copy(uploading = false)
                }
            }
            // A stale batch must not disable a newer policy generation.
            disableFeaturesIfCurrent(visibleMessage(error), featureGeneration)
            Result.failure(error)
        }
    }

    suspend fun getInsights(year: Int): Result<ViewingInsights> = result {
        if (featureCheckIsStale()) refreshFeatures().getOrThrow()
        val featureGeneration = synchronized(featureLock) { _features.value.generation }
        requireInsightsGate(featureGeneration)
        try {
            rawRequest<ViewingInsights>(HttpMethod.Get, "/insights?year=$year", noStore = true, insightsGeneration = featureGeneration).also {
                require(it.year == year && it.watchSeconds.isFinite() && it.watchSeconds >= 0 &&
                    it.episodes >= 0 && it.anime >= 0 && it.completedSeries >= 0) { "Invalid insights response" }
                requireInsightsGate(featureGeneration)
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            disableFeaturesIfCurrent(visibleMessage(error), featureGeneration)
            throw error
        }
    }

    suspend fun heartbeat(): Result<Unit> = result {
        requireSuccess(rawRequest<SuccessResponse>(HttpMethod.Post, "/watch/devices/heartbeat", buildJsonObject { put("handoff", true) }))
    }
    suspend fun getDevices(): Result<List<HandoffDevice>> = result {
        rawRequest<DevicesResponse>(HttpMethod.Get, "/watch/devices").devices
    }
    suspend fun sendHandoff(request: SendPlaybackHandoffRequest): Result<PlaybackHandoff> = result {
        requireCatalogId(request.animeId)
        requireCatalogId(request.episodeId)
        require(request.targetDeviceId.isNotBlank() && request.requestId.isNotBlank()) { "Missing handoff device or request id" }
        require(request.currentTime.isFinite() && request.currentTime >= 0 && request.duration.isFinite() && request.duration >= 0) { "Invalid playback position" }
        require(request.server == null || (!request.server.contains("://") && !request.server.contains('/') && !request.server.contains('\\'))) { "Invalid handoff server" }
        validateHandoff(rawRequest<HandoffResponse>(HttpMethod.Post, "/watch/handoffs", json.encodeToJsonElement(request)).handoff)
    }
    suspend fun getHandoffInbox(): Result<List<PlaybackHandoff>> = result {
        rawRequest<InboxResponse>(HttpMethod.Get, "/watch/handoffs/inbox").handoffs.map(::validateHandoff)
    }
    suspend fun acceptHandoff(id: String): Result<PlaybackHandoff> = result {
        validateHandoff(rawRequest<HandoffResponse>(HttpMethod.Post, "/watch/handoffs/${id.encodeURLPathPart()}/accept", buildJsonObject {}).handoff)
    }
    suspend fun declineHandoff(id: String): Result<Unit> = result {
        requireSuccess(rawRequest<SuccessResponse>(HttpMethod.Post, "/watch/handoffs/${id.encodeURLPathPart()}/decline", buildJsonObject {}))
    }

    private suspend inline fun <reified T> rawRequest(
        method: HttpMethod,
        path: String,
        body: kotlinx.serialization.json.JsonElement? = null,
        noStore: Boolean = false,
        insightsGeneration: Long? = null,
    ): T {
        try {
            val session = sessionStore.get()
            val jwt = session?.anisurgeToken?.takeIf(String::isNotBlank)
                ?: throw ViewingFeaturesException("AUTH_REQUIRED", "Sign in to use viewing features")
            insightsGeneration?.let { requireInsightsGate(it) }
            val response = client.request("${AnisurgeApi.resolvedBaseUrl.trimEnd('/')}/v1$path") {
                this.method = method
                contentType(ContentType.Application.Json)
                accept(ContentType.Application.Json)
                header(HttpHeaders.Authorization, "Bearer $jwt")
                with(AnisurgeApi) { applyDeviceSessionHeaders() }
                if (noStore) {
                    header(HttpHeaders.CacheControl, "no-store, no-cache")
                    header(HttpHeaders.Pragma, "no-cache")
                }
                body?.let { setBody(it.toString()) }
            }
            val text = try {
                response.bodyAsText()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                throw ViewingFeaturesException("INVALID_RESPONSE_BODY", "Could not read the viewing server response", response.status.value)
            }
            if (!response.status.isSuccess()) {
                val payload = try { json.parseToJsonElement(text) as? JsonObject } catch (_: Exception) { null }
                val textField: (String) -> String? = { name -> (payload?.get(name) as? JsonPrimitive)?.contentOrNull }
                val code = textField("code") ?: textField("error") ?: "HTTP_${response.status.value}"
                val message = textField("message") ?: textField("error") ?: "Viewing request failed (${response.status.value})"
                throw ViewingFeaturesException(code.take(120), message.take(500), response.status.value)
            }
            currentCoroutineContext().ensureActive()
            insightsGeneration?.let { requireInsightsGate(it) }
            return try { json.decodeFromString<T>(text) } catch (error: Exception) {
                throw ViewingFeaturesException("MALFORMED_RESPONSE", "The viewing server returned an invalid response", response.status.value)
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        }
    }

    private fun requireCatalogId(id: String) {
        require(id.isNotBlank() && id.length <= 300 && id.none { it == '/' || it == '\\' || it == ':' || it == '?' || it == '#' || it.isISOControl() }) { "A catalog anime and episode are required" }
    }
    private fun validateHandoff(handoff: PlaybackHandoff): PlaybackHandoff {
        requireCatalogId(handoff.animeId)
        requireCatalogId(handoff.episodeId)
        require(handoff.id.isNotBlank() && handoff.currentTime.isFinite() && handoff.currentTime >= 0 && handoff.duration.isFinite() && handoff.duration >= 0) { "Invalid playback handoff" }
        return handoff
    }
    private fun requireSuccess(response: SuccessResponse) { require(response.success) { "The viewing server did not confirm the request" } }

    private fun featureCheckIsStale(): Boolean = synchronized(featureLock) {
        checkedAtMonotonicMillis?.let { monotonicMillis() - it !in 0 until FEATURE_TTL_MS } ?: true
    }
    private fun requireInsightsGate(generation: Long) = synchronized(featureLock) {
        if (!insightsEnabledFor() || _features.value.generation != generation) throw disabled()
    }
    private fun disableFeaturesIfCurrent(message: String?, generation: Long? = null) = synchronized(featureLock) {
        val value = _features.value
        if (generation == null || value.generation == generation) disableFeaturesLocked(message)
    }
    private fun disableFeatures(message: String?) = synchronized(featureLock) { disableFeaturesLocked(message) }
    private fun disableFeaturesLocked(message: String?) {
        val before = _features.value
        checkedAtMonotonicMillis = null
        val disabled = ViewingFeatureState(error = message)
        _features.value = disabled.copy(generation = nextInsightsFeatureGeneration(before, disabled))
    }
    private fun monotonicMillis(): Long = startedAt.elapsedNow().inWholeMilliseconds
    private fun disabled() = ViewingFeaturesException("FEATURE_DISABLED", "Viewing insights are disabled by the server")
    private fun visibleMessage(error: Exception) = error.message?.take(500) ?: "Viewing features are unavailable. Try again."
    private suspend inline fun <T> result(block: () -> T): Result<T> = try {
        Result.success(block())
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (error: Exception) {
        Result.failure(error)
    }

    companion object {
        const val FEATURE_TTL_MS = 60_000L
    }
}

/** Missing metadata never grants permission; present fields must have their declared JSON types. */
internal fun decodeInsightsFeature(payload: JsonObject, now: Instant): ViewingFeatureState {
    val feature = payload["viewingInsights"] as? JsonObject
        ?: throw ViewingFeaturesException("MALFORMED_RESPONSE", "Missing viewing insights feature flag")
    fun malformed(name: String): Nothing = throw ViewingFeaturesException(
        "MALFORMED_RESPONSE", "Invalid viewing insights $name",
    )
    fun booleanField(name: String): Boolean? {
        val value = feature[name] ?: return null
        if (value !is JsonPrimitive || value.isString) malformed(name)
        return value.booleanOrNull ?: malformed(name)
    }
    fun textField(name: String, nullable: Boolean = false): String? {
        val value = feature[name] ?: return null
        if (value == JsonNull && nullable) return null
        if (value !is JsonPrimitive || !value.isString) malformed(name)
        return value.content
    }
    val flag = booleanField("enabled") ?: malformed("enabled")
    val recap = booleanField("recapEnabled")
    val state = ViewingFeatureState(
        viewingInsightsEnabled = flag && recap != null,
        viewingInsightsStartsAt = textField("startsAt", nullable = true),
        viewingInsightsEndsAt = textField("endsAt", nullable = true),
        viewingInsightsTerms = textField("terms") ?: "",
        viewingInsightsTermsVersion = textField("termsVersion") ?: "",
        viewingInsightsRecapEnabled = recap ?: false,
    )
    return state.copy(viewingInsightsEnabled = viewingInsightsActiveAt(state, now))
}

internal fun decodeInsightsEnabled(payload: JsonObject, now: Instant = Clock.System.now()): Boolean =
    decodeInsightsFeature(payload, now).viewingInsightsEnabled

/** Pure call-time check: no open-ended periods, no local defaults, and an exclusive end instant. */
internal fun viewingInsightsActiveAt(state: ViewingFeatureState, now: Instant): Boolean {
    if (!state.viewingInsightsEnabled || state.viewingInsightsTerms.isBlank() || state.viewingInsightsTermsVersion.isBlank()) return false
    val start = state.viewingInsightsStartsAt?.let { runCatching { Instant.parse(it) }.getOrNull() } ?: return false
    val end = state.viewingInsightsEndsAt?.let { runCatching { Instant.parse(it) }.getOrNull() } ?: return false
    return start < end && now >= start && now < end
}

/** Recorder ownership changes even if both the old and new policies are currently enabled. */
internal fun nextInsightsFeatureGeneration(before: ViewingFeatureState, after: ViewingFeatureState): Long {
    val changed = before.viewingInsightsEnabled != after.viewingInsightsEnabled ||
        before.viewingInsightsStartsAt != after.viewingInsightsStartsAt || before.viewingInsightsEndsAt != after.viewingInsightsEndsAt ||
        before.viewingInsightsTerms != after.viewingInsightsTerms || before.viewingInsightsTermsVersion != after.viewingInsightsTermsVersion ||
        before.viewingInsightsRecapEnabled != after.viewingInsightsRecapEnabled
    return before.generation + if (changed) 1 else 0
}

@Serializable private data class SuccessResponse(val success: Boolean)
@Serializable private data class DevicesResponse(val devices: List<HandoffDevice>)
@Serializable private data class HandoffResponse(val handoff: PlaybackHandoff)
@Serializable private data class InboxResponse(val handoffs: List<PlaybackHandoff>)
@Serializable private data class AcceptedEventsResponse(val accepted: Int)
