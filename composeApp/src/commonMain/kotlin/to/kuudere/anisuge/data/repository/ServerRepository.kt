package com.r3ap3redit.anisurgex.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.http.isSuccess
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import com.r3ap3redit.anisurgex.AppComponent
import com.r3ap3redit.anisurgex.data.models.FALLBACK_SERVERS
import com.r3ap3redit.anisurgex.data.models.PlayerType
import com.r3ap3redit.anisurgex.data.models.ServerInfo
import com.r3ap3redit.anisurgex.data.models.StreamingServerStatusItem
import com.r3ap3redit.anisurgex.data.models.StreamingStatusResponse
import com.r3ap3redit.anisurgex.data.models.collapseToBaseServerPriority
import com.r3ap3redit.anisurgex.data.models.expandForSelection
import com.r3ap3redit.anisurgex.data.models.excludingHidden
import com.r3ap3redit.anisurgex.data.models.excludingUnsupportedPlatformServers
import com.r3ap3redit.anisurgex.data.models.hidesServer
import com.r3ap3redit.anisurgex.data.models.orderSelectableServerIds
import com.r3ap3redit.anisurgex.data.services.SettingsStore
import com.r3ap3redit.anisurgex.extensions.ExtensionManager
import com.r3ap3redit.anisurgex.extensions.isDubSelectableServerId

class ServerRepository(
    private val httpClient: HttpClient,
    private val dataStore: DataStore<Preferences>,
    private val settingsStore: SettingsStore,
    private val extensionManager: ExtensionManager,
) {
    companion object {
        private const val CACHE_KEY_SERVERS = "cached_servers"
        private const val CACHE_KEY_TIMESTAMP = "servers_cache_timestamp"
        private const val REFRESH_INTERVAL_MS = 15 * 60 * 1000L
        private const val CACHE_VALIDITY_MS = 60 * 60 * 1000L

        /** Default stream `source` order when the user has not saved a custom priority.
         *  Home mirrors first (home2 → home), then fast native servers. */
        val DEFAULT_STREAM_SOURCE_ORDER = listOf(
            "anikoto-m3",
            "flix",
            "hd1",
            "moviebox-anime",
            "hd2",
            "xanime",
            "animahd",
            "animeya",
            "animeheaven",
            "twodhive",
            "2dhive",
            "luna-fast",
            "luna",
            "piratexplay-hindi",
            "moviebox-hindi",
            "animedekho-hindi",
            "animedekho-if",
            "hindianimezone",
            "donghuasite",
            "donghuaworld",
            "hdonghua",
            "donghuastream",
            "allmanga",
            "flix-if",
            "megaplay",
            "anikoto",
            "anitaku",
            "anitaku-1",
            "anitaku-2",
            "anidb",
            "suzu",
            "anineko",
            "mkissa",
            "animekai",
            "aniko-sc",
            "miruro",
            "anikage",
            "animevilla",
            "animevilla-if",
            "vidhawk",
        )

        /**
         * Order for the Settings servers list — one row per provider (Sub/Dub chosen at playback).
         * Saved priority may contain legacy `-dub` ids; they collapse to the base id for display.
         * Remaining or unsorted servers follow [DEFAULT_STREAM_SOURCE_ORDER].
         */
        fun sortServersForSettingsDisplay(
            servers: List<ServerInfo>,
            savedPriority: List<String>,
        ): List<ServerInfo> {
            if (servers.isEmpty()) return emptyList()
            val collapsedPriority = savedPriority.collapseToBaseServerPriority()
            val serverIds = servers.map { it.id }.toSet()
            val defaultOrderMap = DEFAULT_STREAM_SOURCE_ORDER.withIndex().associate { it.value.lowercase() to it.index }
            val order = if (collapsedPriority.isEmpty()) {
                servers.map { it.id }.sortedBy { defaultOrderMap[it.lowercase()] ?: Int.MAX_VALUE }
            } else {
                val result = collapsedPriority.filter { it in serverIds }.toMutableList()
                val remaining = servers.map { it.id }.filter { it !in result }
                    .sortedBy { defaultOrderMap[it.lowercase()] ?: Int.MAX_VALUE }
                result.addAll(remaining)
                result
            }
            val orderIndex = order.withIndex().associate { it.value to it.index }
            return servers.sortedBy { orderIndex[it.id] ?: Int.MAX_VALUE }
        }
    }

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private val _servers = MutableStateFlow<List<ServerInfo>>(emptyList())
    val servers: StateFlow<List<ServerInfo>> = _servers.asStateFlow()

    private val _serverHealth = MutableStateFlow<Map<String, StreamingServerStatusItem>>(emptyMap())
    val serverHealth: StateFlow<Map<String, StreamingServerStatusItem>> = _serverHealth.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val _userPriority = MutableStateFlow<List<String>>(emptyList())
    val userPriority: StateFlow<List<String>> = _userPriority.asStateFlow()
    private val _hiddenServerIds = MutableStateFlow<Set<String>>(emptySet())
    val hiddenServerIds: StateFlow<Set<String>> = _hiddenServerIds.asStateFlow()
    private val _labelOverrides = MutableStateFlow<Map<String, String>>(emptyMap())
    val labelOverrides: StateFlow<Map<String, String>> = _labelOverrides.asStateFlow()
    private var apiServers: List<ServerInfo> = emptyList()

    init {
        scope.launch {
            settingsStore.serverPriorityFlow.collect { priority ->
                _userPriority.value = priority
            }
        }
        scope.launch {
            settingsStore.hiddenServerIdsFlow.collect { hidden ->
                _hiddenServerIds.value = hidden
            }
        }
        scope.launch {
            settingsStore.serverLabelOverridesFlow.collect { overrides ->
                _labelOverrides.value = overrides
            }
        }
        scope.launch {
            loadCachedServers()
            fetchServers()
            fetchServerHealth()
        }
        scope.launch {
            extensionManager.installed.collect { publishServers() }
        }
        startBackgroundRefresh()
    }

    private fun publishServers() {
        val overrides = _labelOverrides.value
        val localByLowerId = FALLBACK_SERVERS
            .filter { it.active }
            .associateBy { it.id.lowercase() }
        val mergedApiServers = apiServers.map { server ->
            // Keep the app's Home names even while the catalog/cache uses the old Flix labels.
            val apiLabel = when (server.id.lowercase()) {
                "flix" -> "home"
                "flix-if" -> "home-if"
                "anikoto-m3" -> "home2"
                else -> server.label.ifBlank { localByLowerId[server.id.lowercase()]?.label } ?: server.label
            }
            val label = overrides[server.id] ?: apiLabel
            val idLower = server.id.lowercase()
            // Hard rules: native `flix` is always MPV (m3u8); `flix-if` is always WebView (iframe).
            // Never let a bad catalog/cache row swap those player types.
            val forcedPlayer = when (idLower) {
                "flix" -> PlayerType.MPV
                "flix-if" -> PlayerType.WEBVIEW
                else -> null
            }
            localByLowerId[idLower]?.let { local ->
                server.copy(
                    label = label,
                    type = if (server.type.isNotBlank()) server.type else local.type,
                    playerType = forcedPlayer
                        ?: if (server.playerType != PlayerType.MPV) server.playerType else local.playerType,
                )
            } ?: server.copy(
                label = label,
                playerType = forcedPlayer ?: server.playerType,
            )
        }
        val apiIds = mergedApiServers.map { it.id.lowercase() }.toSet()
        val localOnlyServers = localByLowerId.values.map { server ->
            val label = overrides[server.id] ?: server.label
            server.copy(label = label)
        }.filter { it.id.lowercase() !in apiIds }
        val extServers = extensionManager.servers().map { server ->
            val label = overrides[server.id] ?: server.label
            server.copy(label = label)
        }
        _servers.value = mergedApiServers + localOnlyServers + extServers
    }

    val serverIds: List<String>
        get() = _servers.value.map { it.id }

    fun getServerById(id: String): ServerInfo? {
        return _servers.value.find { it.id.equals(id, ignoreCase = true) }
            ?: if (isDubSelectableServerId(id)) {
                val baseId = id.removeSuffix("-dub").removeSuffix(":dub")
                _servers.value.find { it.id.equals(baseId, ignoreCase = true) }
            } else null
    }

    private fun priorityCatalog(): List<ServerInfo> =
        _servers.value
            .excludingUnsupportedPlatformServers()
            .expandForSelection()
            .excludingHidden(_hiddenServerIds.value)

    fun getFallbackPriority(): List<String> {
        val hidden = _hiddenServerIds.value
        val catalog = _servers.value.excludingUnsupportedPlatformServers()
        val ordered = if (catalog.isEmpty()) {
            orderSelectableServerIds(
                FALLBACK_SERVERS.excludingUnsupportedPlatformServers(),
                emptyList(),
                DEFAULT_STREAM_SOURCE_ORDER,
            )
        } else {
            orderSelectableServerIds(catalog, _userPriority.value, DEFAULT_STREAM_SOURCE_ORDER)
        }
        val visible = ordered.filterNot { hidden.hidesServer(it) }
        val health = _serverHealth.value
        if (health.isEmpty()) return visible

        // Dynamic server health prioritization:
        // Rank 0: Up and verified working
        // Rank 1: Unknown or recovering
        // Rank 2: Confirmed dead with high fail streak (> 3 sweeps)
        return visible.sortedWith(
            compareBy { id ->
                val base = id.removeSuffix("-dub").removeSuffix(":dub").lowercase()
                val item = health[base]
                when {
                    item == null -> 1
                    item.isUp -> 0
                    item.failStreak > 3 -> 2
                    else -> 1
                }
            },
        )
    }

    suspend fun setUserPriority(priority: List<String>) {
        _userPriority.value = priority
        settingsStore.setServerPriority(priority)
    }

    suspend fun resetUserPriority() {
        _userPriority.value = emptyList()
        settingsStore.setServerPriority(emptyList())
    }

    fun getAvailableServers(): List<ServerInfo> {
        val catalog = priorityCatalog()
        val priority = getFallbackPriority()
        return catalog.sortedBy { server ->
            val index = priority.indexOf(server.id)
            if (index == -1) Int.MAX_VALUE else index
        }
    }

    /** Label row for a streaming source id (e.g. `suzu` / `suzu-dub`) in expanded Sub/Dub lists. */
    fun getSelectableServerInfo(id: String): ServerInfo? =
        _servers.value.expandForSelection().find { it.id.equals(id, ignoreCase = true) }

    suspend fun refreshServers(): Boolean {
        val ok = fetchServers()
        fetchServerHealth()
        return ok
    }

    suspend fun fetchServerHealth(): Boolean {
        return try {
            val response = httpClient.get("${AppComponent.ANISURGE_API_URL}/v1/status/servers")
            if (response.status.isSuccess()) {
                val data = response.body<StreamingStatusResponse>()
                if (data.servers.isNotEmpty()) {
                    _serverHealth.value = data.servers.associateBy { it.serverId.lowercase() }
                    true
                } else false
            } else false
        } catch (_: Exception) {
            false
        }
    }

    private suspend fun fetchServers(): Boolean {
        if (_isLoading.value) return false

        _isLoading.value = true
        return try {
            val response = httpClient.get(AppComponent.STREAMING_SERVERS_CATALOG_URL)
            if (!response.status.isSuccess()) {
                throw IllegalStateException("streaming servers HTTP ${response.status}")
            }
            val list = response.body<List<ServerInfo>>()
            val activeServers = list.filter { it.active }
                .ifEmpty { FALLBACK_SERVERS.filter { it.active } }
            apiServers = activeServers
            publishServers()
            cacheServers(activeServers)
            true
        } catch (e: Exception) {
            if (apiServers.isEmpty()) {
                apiServers = FALLBACK_SERVERS
                publishServers()
            }
            false
        } finally {
            _isLoading.value = false
        }
    }

    private suspend fun loadCachedServers() {
        try {
            val preferences = dataStore.data.first()
            val cachedJson = preferences[stringPreferencesKey(CACHE_KEY_SERVERS)]
            val cacheTimestamp = preferences[longPreferencesKey(CACHE_KEY_TIMESTAMP)] ?: 0L
            val now = com.r3ap3redit.anisurgex.utils.currentTimeMillis()

            if (cachedJson != null && (now - cacheTimestamp) < CACHE_VALIDITY_MS) {
                val cachedServers = json.decodeFromString<List<ServerInfo>>(cachedJson)
                if (cachedServers.isNotEmpty()) {
                    apiServers = cachedServers.filterNot { it.id.startsWith("ext:") }
                    publishServers()
                }
            } else {
                apiServers = FALLBACK_SERVERS
                publishServers()
            }
        } catch (e: Exception) {
            apiServers = FALLBACK_SERVERS
            publishServers()
        }
    }

    private suspend fun cacheServers(servers: List<ServerInfo>) {
        try {
            dataStore.edit { preferences ->
                preferences[stringPreferencesKey(CACHE_KEY_SERVERS)] =
                    json.encodeToString(servers.filterNot { it.id.startsWith("ext:") })
                preferences[longPreferencesKey(CACHE_KEY_TIMESTAMP)] =
                    com.r3ap3redit.anisurgex.utils.currentTimeMillis()
            }
        } catch (e: Exception) {
            // Silently fail caching
        }
    }

    private fun startBackgroundRefresh() {
        scope.launch {
            while (isActive) {
                delay(REFRESH_INTERVAL_MS)
                fetchServers()
                fetchServerHealth()
            }
        }
    }
}
