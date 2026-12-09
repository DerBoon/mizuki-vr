package com.r3ap3redit.anisurgex.data.services

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Clock
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import com.r3ap3redit.anisurgex.AppComponent
import com.r3ap3redit.anisurgex.data.models.BasicApiResponse
import com.r3ap3redit.anisurgex.data.models.BffAuthResponse
import com.r3ap3redit.anisurgex.data.models.BffErrorResponse
import com.r3ap3redit.anisurgex.data.models.BffMeResponse
import com.r3ap3redit.anisurgex.data.models.ForgotPasswordRequest
import com.r3ap3redit.anisurgex.data.models.LoginRequest
import com.r3ap3redit.anisurgex.data.models.RegisterRequest
import com.r3ap3redit.anisurgex.data.models.ResetPasswordRequest
import com.r3ap3redit.anisurgex.data.models.SessionCheckResult
import com.r3ap3redit.anisurgex.data.models.SessionInfo
import com.r3ap3redit.anisurgex.data.models.UserProfile
import com.r3ap3redit.anisurgex.data.models.toUserProfile
import com.r3ap3redit.anisurgex.data.services.AnisurgeApi.applyAnisurgeAuth

class AuthService(
    private val sessionStore: SessionStore,
    private val httpClient: HttpClient,
    private val integrationsSyncService: IntegrationsSyncService,
    private val librarySyncService: LibrarySyncService,
    private val notificationService: NotificationService,
) {
    private val _authState = MutableStateFlow<SessionCheckResult>(SessionCheckResult.Checking)
    val authState: StateFlow<SessionCheckResult> = _authState.asStateFlow()
    /** Use the already authenticated write response without refetching unrelated settings. */
    fun updateCachedProfile(profile: UserProfile) {
        val current = _authState.value
        if (current is SessionCheckResult.Valid && current.user?.id == profile.id) {
            _authState.value = current.copy(user = profile)
        }
    }

    private val bffErrorJson = Json { ignoreUnknownKeys = true }
    private val authScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val expiryConfirmMutex = kotlinx.coroutines.sync.Mutex()
    private var lastRenewalAppliedMs = 0L

    /** Full session after password (and optional 2FA) login. */
    sealed class LoginResult {
        data class Success(val session: SessionInfo) : LoginResult()
        data class Requires2fa(val pendingToken: String) : LoginResult()
    }

    suspend fun login(identifier: String, password: String): LoginResult =
        withAuthRetry { loginOnce(identifier, password) }

    suspend fun verifyLogin2fa(pendingToken: String, code: String): SessionInfo =
        withAuthRetry { verifyLogin2faOnce(pendingToken, code) }

    suspend fun register(username: String, email: String, password: String): SessionInfo =
        withAuthRetry { registerOnce(username, email, password) }

    private suspend fun loginOnce(identifier: String, password: String): LoginResult {
        val response = httpClient.post("${AnisurgeApi.v1Base}/auth/login") {
            contentType(ContentType.Application.Json)
            AnisurgeApi.run { applyDeviceSessionHeaders() }
            setBody(LoginRequest(identifier, password))
        }
        if (response.status != HttpStatusCode.OK) {
            val msg = response.bffErrorMessage("Login failed (${response.status})")
            throw Exception(msg.friendlyAuthFailure(response.status.value))
        }
        val body: BffAuthResponse = response.body()
        if (body.requires2fa) {
            val pending = body.pendingToken?.takeIf { it.isNotBlank() }
                ?: throw Exception("Two-factor code required but no pending token returned")
            return LoginResult.Requires2fa(pending)
        }
        return LoginResult.Success(handleAuthResponse(response.status, body))
    }

    private suspend fun verifyLogin2faOnce(pendingToken: String, code: String): SessionInfo {
        val response = httpClient.post("${AnisurgeApi.v1Base}/auth/login/2fa") {
            contentType(ContentType.Application.Json)
            AnisurgeApi.run { applyDeviceSessionHeaders() }
            setBody(
                com.r3ap3redit.anisurgex.data.models.BffLogin2faRequest(
                    pendingToken = pendingToken,
                    code = code.trim(),
                ),
            )
        }
        if (response.status != HttpStatusCode.OK) {
            val msg = response.bffErrorMessage("Verification failed (${response.status})")
            throw Exception(msg)
        }
        return handleAuthResponse(response.status, response.body())
    }

    private suspend fun registerOnce(username: String, email: String, password: String): SessionInfo {
        val response = httpClient.post("${AnisurgeApi.v1Base}/auth/signup") {
            contentType(ContentType.Application.Json)
            AnisurgeApi.run { applyDeviceSessionHeaders() }
            setBody(RegisterRequest(username, email, password))
        }
        val ok = response.status == HttpStatusCode.OK || response.status == HttpStatusCode.Created
        if (!ok) {
            val msg = response.bffErrorMessage("Registration failed (${response.status})")
                .friendlyAuthFailure(response.status.value)
            println("[AuthService] signup failed: ${response.status} — $msg")
            throw Exception(msg)
        }
        return handleAuthResponse(response.status, response.body())
    }

    private suspend fun <T> withAuthRetry(block: suspend () -> T): T {
        return try {
            block()
        } catch (e: Exception) {
            if (isRetryableAuthError(e)) {
                block()
            } else {
                throw e
            }
        }
    }

    private fun isRetryableAuthError(e: Exception): Boolean {
        val msg = e.message.orEmpty()
        return msg.contains("timeout", ignoreCase = true) ||
                msg.contains("timed out", ignoreCase = true) ||
                msg.contains("408", ignoreCase = false) ||
                msg.contains("504", ignoreCase = false)
    }

    private suspend fun HttpResponse.bffErrorMessage(fallback: String): String {
        val raw = bodyAsText()
        try {
            bffErrorJson.decodeFromString<BffErrorResponse>(raw).displayMessage()
                .takeIf { it.isNotBlank() }
                ?.let { return it }
        } catch (_: Exception) {
        }
        return try {
            val root = bffErrorJson.parseToJsonElement(raw).jsonObject
            val err = root["error"] ?: return fallback
            when (err) {
                is JsonPrimitive -> err.contentOrNull?.takeIf { it.isNotBlank() } ?: fallback
                is JsonObject -> formatBffValidationError(err) ?: fallback
                else -> fallback
            }
        } catch (_: Exception) {
            fallback
        }
    }

    private fun String.friendlyAuthFailure(httpStatus: Int): String {
        if (contains("failed (409)", ignoreCase = true) || contains("already", ignoreCase = true)) {
            return when {
                contains("email", ignoreCase = true) -> "That email is already registered — try logging in"
                contains("username", ignoreCase = true) -> "That username is taken — pick another"
                httpStatus == 409 -> "An account with this email or username already exists — try logging in"
                else -> this
            }
        }
        return this
    }

    private fun formatBffValidationError(err: JsonObject): String? {
        val fieldErrors = err["fieldErrors"]?.jsonObject ?: return null
        val parts = fieldErrors.mapNotNull { (field, messages) ->
            val msg = messages.jsonArray.firstOrNull()?.jsonPrimitive?.contentOrNull
                ?: messages.jsonPrimitive.contentOrNull
            msg?.let { "$field: $it" }
        }
        return parts.takeIf { it.isNotEmpty() }?.joinToString("; ")
    }

    suspend fun savePairedSession(session: SessionInfo) {
        if (!sessionStore.hasProjectRToken(session)) {
            throw Exception("Invalid paired session")
        }
        val upgraded = if (sessionStore.requiresBffRelogin(session)) {
            when (val synced = syncSession(session.token)) {
                is SessionCheckResult.Valid -> synced.session
                else -> throw Exception("Failed to sync TV session")
            }
        } else {
            session
        }
        sessionStore.save(upgraded)
        _authState.value = SessionCheckResult.Valid(upgraded)
    }

    /**
     * Cloud TV pairing (BFF) — TV starts a short-lived code/QR session.
     * No LAN / same-Wi‑Fi required.
     */
    suspend fun startTvCloudPair(): com.r3ap3redit.anisurgex.data.models.TvCloudPairStartResponse {
        val response = httpClient.post("${AnisurgeApi.v1Base}/auth/tv/pair/start") {
            contentType(ContentType.Application.Json)
            AnisurgeApi.run { applyDeviceSessionHeaders() }
        }
        if (response.status != HttpStatusCode.OK) {
            throw Exception(response.bffErrorMessage("Could not start TV login"))
        }
        return response.body()
    }

    /**
     * TV polls until phone approves. When [status] is `ready`, tokens are present once.
     */
    suspend fun pollTvCloudPair(
        pairId: String,
        pollSecret: String,
    ): com.r3ap3redit.anisurgex.data.models.TvCloudPairPollResponse {
        val response = httpClient.get("${AnisurgeApi.v1Base}/auth/tv/pair/${pairId.trim()}") {
            parameter("secret", pollSecret)
            parameter("t", Clock.System.now().toEpochMilliseconds())
        }
        if (response.status == HttpStatusCode.Unauthorized) {
            throw Exception("Invalid TV pairing credentials")
        }
        if (response.status != HttpStatusCode.OK) {
            throw Exception(response.bffErrorMessage("TV login poll failed"))
        }
        return response.body()
    }

    /** Apply tokens returned by a successful cloud TV pair poll. */
    suspend fun completeTvCloudPair(
        poll: com.r3ap3redit.anisurgex.data.models.TvCloudPairPollResponse,
    ): SessionInfo {
        if (poll.status != "ready") {
            throw Exception("TV pairing not ready (${poll.status})")
        }
        val body = BffAuthResponse(
            projectRToken = poll.projectRToken,
            anisurgeToken = poll.anisurgeToken,
            anisurgeUserId = poll.anisurgeUserId,
        )
        return handleAuthResponse(HttpStatusCode.OK, body)
    }

    /**
     * Phone: approve a TV user code while logged in.
     * Creates a TV device session on this account (visible under Settings → Sessions).
     */
    suspend fun approveTvCloudPair(userCode: String): com.r3ap3redit.anisurgex.data.models.TvCloudPairApproveResponse {
        val stored = sessionStore.get()
            ?: throw Exception("Log in on this phone first")
        val response = httpClient.post("${AnisurgeApi.v1Base}/auth/tv/pair/approve") {
            contentType(ContentType.Application.Json)
            applyAnisurgeAuth(stored)
            setBody(
                com.r3ap3redit.anisurgex.data.models.TvCloudPairApproveRequest(
                    userCode = userCode.trim(),
                ),
            )
        }
        if (response.status != HttpStatusCode.OK) {
            throw Exception(response.bffErrorMessage("Could not link TV"))
        }
        return response.body()
    }

    suspend fun forgotPassword(identifier: String): String {
        val response = httpClient.post("${AnisurgeApi.v1Base}/auth/forgot-password") {
            contentType(ContentType.Application.Json)
            setBody(ForgotPasswordRequest(identifier))
        }
        if (response.status != HttpStatusCode.OK) {
            throw Exception(response.bffErrorMessage("Could not send reset code"))
        }
        val body: BasicApiResponse = response.body()
        return body.message ?: "Reset code sent to your email"
    }

    suspend fun resetPassword(identifier: String, otp: String, newPassword: String): String {
        val response = httpClient.post("${AnisurgeApi.v1Base}/auth/reset-password") {
            contentType(ContentType.Application.Json)
            setBody(ResetPasswordRequest(identifier, otp, newPassword))
        }
        if (response.status != HttpStatusCode.OK) {
            throw Exception(response.bffErrorMessage("Failed to reset password"))
        }
        val body: BasicApiResponse = response.body()
        return body.message ?: "Password reset successfully"
    }

    suspend fun checkSession(): SessionCheckResult {
        var stored = sessionStore.get()
        if (stored == null) {
            _authState.value = SessionCheckResult.NoSession
            return SessionCheckResult.NoSession
        }

        if (sessionStore.requiresBffRelogin(stored)) {
            println("[AuthService] legacy ReAnime-only session — clearing; user must log in again")
            sessionStore.clear()
            _authState.value = SessionCheckResult.Expired
            return SessionCheckResult.Expired
        }

        if (!sessionStore.isValid(stored)) {
            println("[AuthService] invalid session format — clearing local store; user must log in again")
            sessionStore.clear()
            _authState.value = SessionCheckResult.Expired
            return SessionCheckResult.Expired
        }

        return dedupedFetchMe(stored)
    }

    /**
     * Splash, HomeViewModel init and warm-resume all call checkSession at startup —
     * without dedupe that was 2-3 identical /v1/me round-trips (plus repeated
     * integrations restores). Coalesce into one in-flight fetch.
     */
    private val sessionCheckMutex = kotlinx.coroutines.sync.Mutex()
    private var inFlightSessionCheck: Deferred<SessionCheckResult>? = null
    private var inFlightSessionIdentity: Pair<String?, String?>? = null

    private suspend fun dedupedFetchMe(stored: SessionInfo): SessionCheckResult {
        sessionCheckMutex.lock()
        val existing = inFlightSessionCheck
        val identity = sessionIdentity(stored)
        if (existing != null && inFlightSessionIdentity == identity) {
            sessionCheckMutex.unlock()
            return runCatching { existing.await() }.getOrDefault(authState.value)
        }
        existing?.cancel()
        val job = authScope.async { fetchMe(stored) }
        inFlightSessionCheck = job
        inFlightSessionIdentity = identity
        sessionCheckMutex.unlock()
        return try {
            job.await()
        } finally {
            sessionCheckMutex.lock()
                if (inFlightSessionCheck === job) {
                    inFlightSessionCheck = null
                    inFlightSessionIdentity = null
                }
            sessionCheckMutex.unlock()
        }
    }

    /**
     * A 401 arrived on an authenticated BFF request. Confirm once against
     * `/v1/me` before clearing anything — a transient server error (503 on a
     * DB hiccup, timeout, network blip) must never log the user out.
     */
    suspend fun handlePossibleSessionExpired() {
        if (!expiryConfirmMutex.tryLock()) return // a confirmation is already in flight
        try {
            val stored = sessionStore.get() ?: return
            val confirmed401 = try {
                withTimeoutOrNull(8_000L) {
                    val response = httpClient.get("${AnisurgeApi.v1Base}/me") {
                        applyAnisurgeAuth(stored)
                    }
                    response.status == HttpStatusCode.Unauthorized
                } ?: false
            } catch (_: Exception) {
                false
            }
            if (confirmed401 && sameStoredSession(stored)) {
                println("[AuthService] 401 confirmed by /me — clearing expired session")
                sessionStore.clear()
                _authState.value = SessionCheckResult.Expired
            } else {
                println("[AuthService] 401 not confirmed by /me — keeping session (transient error)")
            }
        } finally {
            expiryConfirmMutex.unlock()
        }
    }

    /**
     * Sliding-session renewal: the BFF returned a fresh JWT (`X-Anisurge-Token`)
     * because the current one aged past half its lifetime. Persist it so the
     * user is never logged out for token expiry while actively using the app.
     */
    suspend fun applyRenewedToken(newToken: String) {
        val now = kotlin.time.Clock.System.now().toEpochMilliseconds()
        // The BFF may stamp the header on many responses in a burst; throttle
        // persistence so a renewal wave costs one DataStore write.
        if (now - lastRenewalAppliedMs < 10 * 60_000L) return
        val updated = sessionStore.updateAnisurgeToken(newToken) ?: return
        lastRenewalAppliedMs = now
        val current = _authState.value
        if (current is SessionCheckResult.Valid && current.session.anisurgeToken != newToken) {
            _authState.value = current.copy(session = updated)
        }
    }

    suspend fun logout() {
        try {
            withTimeoutOrNull(2500L) {
                val stored = sessionStore.get()
                if (stored != null && !stored.anisurgeToken.isNullOrBlank()) {
                    runCatching { notificationService.unregisterCurrentDevice() }
                    httpClient.post("${AnisurgeApi.v1Base}/auth/logout") {
                        applyAnisurgeAuth(stored)
                    }
                }
            }
        } catch (e: Exception) {
            println("[AuthService] logout API call failed (proceeding with local clear): ${e.message}")
        } finally {
            sessionStore.clear()
            _authState.value = SessionCheckResult.NoSession
        }
    }

    private suspend fun syncSession(projectRToken: String): SessionCheckResult {
        val response = httpClient.post("${AnisurgeApi.v1Base}/auth/sync") {
            header("Authorization", "Bearer $projectRToken")
            contentType(ContentType.Application.Json)
            AnisurgeApi.run { applyDeviceSessionHeaders() }
            setBody(buildJsonObject {})
        }
        if (response.status != HttpStatusCode.OK) {
            val err = try {
                response.body<BffErrorResponse>()
            } catch (_: Exception) {
                null
            }
            throw Exception(err?.displayMessage() ?: "Sync failed (${response.status})")
        }
        val body: BffAuthResponse = response.body()
        val session = sessionFromBff(body)
        sessionStore.save(session)
        val user = body.user?.toUserProfile()
        val result = SessionCheckResult.Valid(session, user)
        _authState.value = result
        authScope.launch { integrationsSyncService.restoreFromServer() }
        return result
    }

    /** Identity = the persisted BFF user id + the exact Anisurge JWT (renewal swaps both atomically). */
    private fun sessionIdentity(session: SessionInfo): Pair<String?, String?> =
        session.anisurgeUserId?.takeIf { it.isNotBlank() } to session.anisurgeToken?.takeIf { it.isNotBlank() }

    private suspend fun sameStoredSession(captured: SessionInfo): Boolean {
        val current = sessionStore.get() ?: return false
        return sessionIdentity(current) == sessionIdentity(captured)
    }

    private suspend fun fetchMe(stored: SessionInfo): SessionCheckResult {
        return try {
            val response = httpClient.get("${AnisurgeApi.v1Base}/me") {
                applyAnisurgeAuth(stored)
            }
            if (!sameStoredSession(stored)) return authState.value
            if (response.status == HttpStatusCode.OK) {
                val body: BffMeResponse = response.body()
                if (!sameStoredSession(stored)) return authState.value
                val user = body.user.toUserProfile()
                val result = SessionCheckResult.Valid(sessionStore.get() ?: stored, user)
                _authState.value = result
                authScope.launch { integrationsSyncService.restoreFromServer() }
                result
            } else if (response.status == HttpStatusCode.Unauthorized) {
                println("[AuthService] fetchMe HTTP 401 Unauthorized — clearing expired session")
                sessionStore.clear()
                SessionCheckResult.Expired.also { _authState.value = it }
            } else {
                SessionCheckResult.NetworkError.also { _authState.value = it }
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            println("[AuthService] checkSession error: ${e.message}")
            if (!sameStoredSession(stored)) return authState.value
            SessionCheckResult.NetworkError.also { _authState.value = it }
        }
    }

    private suspend fun handleAuthResponse(
        status: HttpStatusCode,
        body: BffAuthResponse,
    ): SessionInfo {
        if (status != HttpStatusCode.OK && status != HttpStatusCode.Created) {
            throw Exception("Authentication failed ($status)")
        }
        val session = sessionFromBff(body)
        val user = body.user?.toUserProfile()
        sessionStore.save(session)
        _authState.value = SessionCheckResult.Valid(session, user)
        authScope.launch {
            integrationsSyncService.restoreFromServer()
            if (status == HttpStatusCode.Created) {
                librarySyncService.syncWithReanime(force = true)
            }
        }
        return session
    }


    private fun sessionFromBff(body: BffAuthResponse): SessionInfo {
        if (body.projectRToken.isBlank() || body.anisurgeToken.isBlank()) {
            throw Exception("No token returned")
        }
        return SessionInfo(
            token = body.projectRToken,
            anisurgeToken = body.anisurgeToken,
            anisurgeUserId = body.anisurgeUserId,
        )
    }
}
