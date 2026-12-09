package com.r3ap3redit.anisurgex.data.services

import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.header
import io.ktor.http.HttpHeaders
import com.r3ap3redit.anisurgex.AppComponent
import com.r3ap3redit.anisurgex.data.models.SessionInfo
import com.r3ap3redit.anisurgex.platform.AppVersion
import com.r3ap3redit.anisurgex.platform.deviceSessionMeta

internal object AnisurgeApi {
    private var _customBaseUrl: String? = null

    val v1Base: String
        get() = "${_customBaseUrl ?: AppComponent.ANISURGE_API_URL}/v1"

    fun setBaseUrl(url: String) { _customBaseUrl = url.trimEnd('/').ifBlank { null } }

    val resolvedBaseUrl: String
        get() = _customBaseUrl ?: AppComponent.ANISURGE_API_URL

    val isCustomDomain: Boolean
        get() = _customBaseUrl != null

    /** Device labels for login-session tracking (Settings → Sessions). */
    fun HttpRequestBuilder.applyDeviceSessionHeaders() {
        val meta = deviceSessionMeta()
        // HTTP headers must stay Latin-1/printable ASCII — Ktor throws on U+00B7 etc.
        header("X-Device-Name", headerSafe(meta.deviceName))
        header("X-Device-Os", headerSafe(meta.os))
        header("X-App-Version", headerSafe(AppVersion))
    }

    private fun headerSafe(value: String): String =
        value.map { ch ->
            when {
                ch.code in 0x20..0x7E -> ch
                ch == '·' || ch == '•' || ch == '–' || ch == '—' -> '-'
                else -> ' '
            }
        }.joinToString("")
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(120)

    fun HttpRequestBuilder.applyAnisurgeAuth(session: SessionInfo) {
        val jwt = session.anisurgeToken?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Missing Anisurge session token")
        header(HttpHeaders.Authorization, "Bearer $jwt")
        applyDeviceSessionHeaders()
    }

    /** Account catalog auth: the stored Project-R token is always the user's own now. */
    fun HttpRequestBuilder.applyProjectRAuth(session: SessionInfo) {
        if (session.token.isNotBlank()) {
            header(HttpHeaders.Authorization, "Bearer ${session.token}")
        } else {
            headers.remove(HttpHeaders.Authorization)
        }
    }
}
