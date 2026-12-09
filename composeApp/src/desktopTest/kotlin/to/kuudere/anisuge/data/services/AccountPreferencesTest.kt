package com.r3ap3redit.anisurgex.data.services

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import com.r3ap3redit.anisurgex.data.models.SessionInfo
import com.r3ap3redit.anisurgex.data.models.UserSettings
import com.sun.net.httpserver.HttpServer
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import java.net.InetSocketAddress
import kotlin.test.*

class AccountPreferencesTest {
    private class MemoryPreferences : DataStore<Preferences> {
        override val data = MutableStateFlow<Preferences>(emptyPreferences())
        override suspend fun updateData(transform: suspend (Preferences) -> Preferences): Preferences =
            transform(data.value).also { data.value = it }
    }

    @Test fun accountPreferencesUseOurApiAndIncludeDefaultValues() = runBlocking {
        val requests = mutableListOf<String>()
        var saved = JsonObject(emptyMap())
        var status = 200
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/v1/me/preferences") { exchange ->
            synchronized(requests) { requests += exchange.requestMethod + " " + exchange.requestURI.path }
            assertEquals("Bearer test-account-jwt", exchange.requestHeaders.getFirst("Authorization"))
            if (exchange.requestMethod == "PATCH") {
                assertTrue(exchange.requestHeaders.getFirst("Content-Type").startsWith("application/json"))
                val patch = Json.parseToJsonElement(exchange.requestBody.readBytes().decodeToString()).jsonObject
                assertEquals(8, patch.size)
                saved = JsonObject(saved + patch)
            }
            val body = if (status == 200) saved.toString() else "{\"error\":\"Unavailable\"}"
            exchange.responseHeaders.add("Content-Type", "application/json")
            exchange.sendResponseHeaders(status, body.toByteArray().size.toLong())
            exchange.responseBody.use { it.write(body.toByteArray()) }
        }
        server.start()
        val client = HttpClient(OkHttp) { install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) } }
        try {
            AnisurgeApi.setBaseUrl("http://127.0.0.1:${server.address.port}")
            val store = SessionStore(MemoryPreferences())
            store.save(SessionInfo("project_r_anisurge_offline", "test-account-jwt", "test-user"))
            val service = SettingsService(store, client)
            val changed = UserSettings(autoPlay = false, skipIntro = true, syncPercentage = 95.0)
            assertEquals(changed, service.updateSettings(changed))
            assertEquals(changed, service.getSettings())
            assertEquals(UserSettings(), service.updateSettings(UserSettings()))
            assertEquals(JsonPrimitive(true), saved["autoPlay"])
            assertEquals(JsonPrimitive(false), saved["skipIntro"])
            status = 503
            assertNull(service.updateSettings(UserSettings()))
            assertNull(service.getSettings())
            assertTrue(requests.all { it.endsWith("/v1/me/preferences") })
        } finally {
            AnisurgeApi.setBaseUrl("")
            client.close()
            server.stop(0)
        }
    }
}
