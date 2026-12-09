package com.r3ap3redit.anisurgex

import io.ktor.client.HttpClient
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.HttpResponseValidator
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logging
import io.ktor.client.plugins.websocket.WebSockets
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import com.r3ap3redit.anisurgex.data.models.ChatExtensionShare
import com.r3ap3redit.anisurgex.data.repository.ServerRepository
import com.r3ap3redit.anisurgex.data.services.AuthService
import com.r3ap3redit.anisurgex.data.services.SessionStore
import com.r3ap3redit.anisurgex.platform.createDataStore
import com.r3ap3redit.anisurgex.platform.createHttpClient

import com.r3ap3redit.anisurgex.data.services.HomeService
import com.r3ap3redit.anisurgex.data.services.SearchService

object AppComponent {
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    /** 401 seen on an authenticated BFF request — confirm against /v1/me before logging out. */
    fun handlePossibleSessionExpired() {
        appScope.launch {
            runCatching { authService.handlePossibleSessionExpired() }
        }
    }

    /** BFF handed back a renewed JWT (X-Anisurge-Token) — persist it, keep the user signed in. */
    fun handleRenewedAnisurgeToken(token: String) {
        appScope.launch {
            runCatching { authService.applyRenewedToken(token) }
        }
    }

    /**
     * Project-R catalog and legacy social services. Runtime requests go through
     * [com.r3ap3redit.anisurgex.data.services.ProjectRMirrors], which auto-switches
     * between the reanime.to / reanime.cz / reanime.wtf mirrors when one is down.
     */
    const val PROJECT_R_BASE_URL = "https://reanime.cz/api/v1"
    val PROJECT_R_BASE_URLS = listOf(
        "https://reanime.cz/api/v1",
        "https://api.reanime.wtf/api/v1",
        "https://api.reanime.to/api/v1",
    )
    /** Anisurge BFF — auth, profile, preferences, watchlist, continue, progress. */
    const val ANISURGE_API_URL = "https://mapi.mizuki.to"
    /** Login-screen backup when the primary host is down. */
    const val ANISURGE_API_BACKUP_URL = "https://api.mizuki.to"
    /** Public catalog for batch_scrape source ids (Next site); not the Project-R API host. */
    const val STREAMING_SERVERS_CATALOG_URL = "https://mizuki.to/api/v1/streaming/servers"
    /** Anonymous install heartbeat for admin dashboard metrics (no account or PII). */
    const val ANALYTICS_PING_URL = "https://mizuki.to/api/v1/app/ping"
    const val STREAMING_URL = "https://scrape.mizuki.to/api"

    val httpClient: HttpClient by lazy {
        createHttpClient {
            install(ContentNegotiation) {
                json(Json {
                    ignoreUnknownKeys = true
                    isLenient         = true
                    coerceInputValues = true
                })
            }
            // NONE in release — LogLevel.ALL logs every body (streams, progress, posters)
            // and tanks UI responsiveness / GC on home and watch.
            install(Logging) { level = LogLevel.NONE }
            install(HttpTimeout) {
                requestTimeoutMillis = 90_000
                connectTimeoutMillis = 30_000
                socketTimeoutMillis  = 90_000
            }
            install(WebSockets)

            HttpResponseValidator {
                validateResponse { response ->
                    // Sliding-session renewal: BFF stamps a fresh JWT once ours
                    // ages past half its lifetime — persist it so token expiry
                    // never logs an active user out.
                    response.headers["X-Anisurge-Token"]?.takeIf { it.isNotBlank() }?.let { fresh ->
                        handleRenewedAnisurgeToken(fresh)
                    }
                    if (response.status == HttpStatusCode.Unauthorized) {
                        val url = response.call.request.url.toString()
                        val hasAuth = response.call.request.headers.contains(HttpHeaders.Authorization)
                        val bffBase = com.r3ap3redit.anisurgex.data.services.AnisurgeApi.resolvedBaseUrl.trimEnd('/')
                        val isBffRoute = (url.startsWith(bffBase) || url.startsWith(ANISURGE_API_URL) || url.startsWith(ANISURGE_API_BACKUP_URL) || url.contains("db.anisurge") || url.contains("api.mizuki.to") || url.contains("mapi.mizuki.to") || url.contains("go-mi.n92dev.us.kg")) &&
                            !url.contains("reanime.to") &&
                            !url.contains("reanime.cz") &&
                            !url.contains("reanime.wtf")
                        val isAuthAttempt = url.contains("/v1/auth/login") ||
                            url.contains("/v1/auth/signup") ||
                            url.contains("/v1/auth/forgot-password") ||
                            url.contains("/v1/auth/tv/pair/poll")
                        if (hasAuth && isBffRoute && !isAuthAttempt) {
                            println("[AppComponent] 401 on authenticated BFF request $url — confirming expiry before logout")
                            // Do NOT clear immediately: a transient 503/network
                            // issue can masquerade as auth failure. Confirm via
                            // /v1/me first (see AuthService.handlePossibleSessionExpired).
                            handlePossibleSessionExpired()
                        }
                    }
                }
            }
        }
    }

    val chatService: com.r3ap3redit.anisurgex.data.services.ChatService by lazy {
        com.r3ap3redit.anisurgex.data.services.ChatService(sessionStore, httpClient)
    }

    val announcementService: com.r3ap3redit.anisurgex.data.services.AnnouncementService by lazy {
        com.r3ap3redit.anisurgex.data.services.AnnouncementService(sessionStore, httpClient)
    }

    val dataStore: androidx.datastore.core.DataStore<androidx.datastore.preferences.core.Preferences> by lazy {
        // SafePreferencesDataStore: swallow missing/corrupt preferences_pb IO errors so a
        // first-launch / clear-data race cannot crash the app (FileNotFoundException ENOENT).
        com.r3ap3redit.anisurgex.platform.SafePreferencesDataStore(createDataStore())
    }

    val sessionStore: SessionStore by lazy {
        SessionStore(dataStore)
    }

    val viewingFeaturesService: com.r3ap3redit.anisurgex.data.services.ViewingFeaturesService by lazy {
        com.r3ap3redit.anisurgex.data.services.ViewingFeaturesService(sessionStore, httpClient)
    }

    /** Emitted after a MAL/AniList OAuth deep link is handled, so UI can refresh tracking state. */
    val trackingLinkedFlow = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    val integrationsSyncService: com.r3ap3redit.anisurgex.data.services.IntegrationsSyncService by lazy {
        com.r3ap3redit.anisurgex.data.services.IntegrationsSyncService(httpClient, sessionStore, settingsStore)
    }

    val bffMeService: com.r3ap3redit.anisurgex.data.services.BffMeService by lazy {
        com.r3ap3redit.anisurgex.data.services.BffMeService(sessionStore, httpClient)
    }

    val bffShopService: com.r3ap3redit.anisurgex.data.services.BffShopService by lazy {
        com.r3ap3redit.anisurgex.data.services.BffShopService(sessionStore, httpClient)
    }

    val stickerService: com.r3ap3redit.anisurgex.data.services.StickerService by lazy {
        com.r3ap3redit.anisurgex.data.services.StickerService(sessionStore, httpClient)
    }

    val bffRewardsService: com.r3ap3redit.anisurgex.data.services.BffRewardsService by lazy {
        com.r3ap3redit.anisurgex.data.services.BffRewardsService(sessionStore, httpClient)
    }

    val bffCrashReportService: com.r3ap3redit.anisurgex.data.services.BffCrashReportService by lazy {
        com.r3ap3redit.anisurgex.data.services.BffCrashReportService(httpClient)
    }

    val authService: AuthService by lazy {
        AuthService(
            sessionStore,
            httpClient,
            integrationsSyncService,
            librarySyncService,
            notificationService,
        )
    }

    val notificationService: com.r3ap3redit.anisurgex.data.services.NotificationService by lazy {
        com.r3ap3redit.anisurgex.data.services.NotificationService(sessionStore, httpClient)
    }

    val sessionDevicesService: com.r3ap3redit.anisurgex.data.services.SessionDevicesService by lazy {
        com.r3ap3redit.anisurgex.data.services.SessionDevicesService(sessionStore, httpClient)
    }

    val twoFactorService: com.r3ap3redit.anisurgex.data.services.TwoFactorService by lazy {
        com.r3ap3redit.anisurgex.data.services.TwoFactorService(sessionStore, httpClient)
    }

    val homeService: HomeService by lazy {
        HomeService(sessionStore, httpClient)
    }

    val searchService: SearchService by lazy {
        SearchService(sessionStore, httpClient)
    }

    val infoService: com.r3ap3redit.anisurgex.data.services.InfoService by lazy {
        com.r3ap3redit.anisurgex.data.services.InfoService(sessionStore, httpClient)
    }

    val librarySyncService: com.r3ap3redit.anisurgex.data.services.LibrarySyncService by lazy {
        com.r3ap3redit.anisurgex.data.services.LibrarySyncService(sessionStore, httpClient)
    }

    val scheduleService: com.r3ap3redit.anisurgex.data.services.ScheduleService by lazy {
        com.r3ap3redit.anisurgex.data.services.ScheduleService(sessionStore, httpClient)
    }

    val commentService: com.r3ap3redit.anisurgex.data.services.CommentService by lazy {
        com.r3ap3redit.anisurgex.data.services.CommentService(sessionStore, httpClient)
    }

    val settingsStore: com.r3ap3redit.anisurgex.data.services.SettingsStore by lazy {
        com.r3ap3redit.anisurgex.data.services.SettingsStore(dataStore)
    }

    val settingsService: com.r3ap3redit.anisurgex.data.services.SettingsService by lazy {
        com.r3ap3redit.anisurgex.data.services.SettingsService(sessionStore, httpClient)
    }

    val backupService: com.r3ap3redit.anisurgex.data.services.BackupService by lazy {
        com.r3ap3redit.anisurgex.data.services.BackupService(
            settingsStore,
            watchlistService,
            homeService,
            infoService,
            extensionManager,
        )
    }

    val serverRepository: ServerRepository by lazy {
        ServerRepository(httpClient, dataStore, settingsStore, extensionManager)
    }

    val extensionStore: com.r3ap3redit.anisurgex.extensions.ExtensionStore by lazy {
        com.r3ap3redit.anisurgex.extensions.ExtensionStore(dataStore)
    }

    val extensionRuntime: com.r3ap3redit.anisurgex.extensions.ExtensionRuntime by lazy {
        com.r3ap3redit.anisurgex.extensions.ExtensionRuntime()
    }

    val extensionManager: com.r3ap3redit.anisurgex.extensions.ExtensionManager by lazy {
        com.r3ap3redit.anisurgex.extensions.ExtensionManager(httpClient, extensionStore, extensionRuntime)
    }

    /** Pending extension/repo share from chat to show confirm dialog on extensions page. */
    private val _pendingExtensionInstall = MutableStateFlow<ChatExtensionShare?>(null)
    val pendingExtensionInstall = _pendingExtensionInstall.asStateFlow()

    fun triggerExtensionInstallFromShare(share: ChatExtensionShare) {
        _pendingExtensionInstall.value = share
    }

    fun clearPendingExtensionInstall() {
        _pendingExtensionInstall.value = null
    }

    /** For standalone extension play navigation (no main catalog history) */
    data class StandaloneExtensionPlay(
        val sourceId: String,
        val mediaTitle: String,
        val episodeNumber: Int,
        val serverId: String,
    )

    private val _pendingStandaloneExtensionPlay = MutableStateFlow<StandaloneExtensionPlay?>(null)
    val pendingStandaloneExtensionPlay = _pendingStandaloneExtensionPlay.asStateFlow()

    fun requestStandaloneExtensionPlay(play: StandaloneExtensionPlay) {
        _pendingStandaloneExtensionPlay.value = play
    }

    fun clearPendingStandaloneExtensionPlay() {
        _pendingStandaloneExtensionPlay.value = null
    }

    val latestService: com.r3ap3redit.anisurgex.data.services.LatestService by lazy {
        com.r3ap3redit.anisurgex.data.services.LatestService(sessionStore, httpClient)
    }

    val newOnAppService: com.r3ap3redit.anisurgex.data.services.NewOnAppService by lazy {
        com.r3ap3redit.anisurgex.data.services.NewOnAppService(httpClient)
    }

    val updateService: com.r3ap3redit.anisurgex.data.services.UpdateService by lazy {
        com.r3ap3redit.anisurgex.data.services.UpdateService(httpClient)
    }

    val analyticsPingService: com.r3ap3redit.anisurgex.data.services.AnalyticsPingService by lazy {
        com.r3ap3redit.anisurgex.data.services.AnalyticsPingService(httpClient, settingsStore, ANALYTICS_PING_URL)
    }

    val nowPlayingService: com.r3ap3redit.anisurgex.data.services.NowPlayingService by lazy {
        com.r3ap3redit.anisurgex.data.services.NowPlayingService(sessionStore, httpClient)
    }

    val trackingService: com.r3ap3redit.anisurgex.data.services.TrackingService by lazy {
        com.r3ap3redit.anisurgex.data.services.TrackingService(httpClient, sessionStore, settingsStore, integrationsSyncService)
    }

    val malAnilistIdCache: com.r3ap3redit.anisurgex.data.services.MalAnilistIdCache by lazy {
        com.r3ap3redit.anisurgex.data.services.MalAnilistIdCache(dataStore)
    }

    val autoTrackingSyncService: com.r3ap3redit.anisurgex.data.services.AutoTrackingSyncService by lazy {
        com.r3ap3redit.anisurgex.data.services.AutoTrackingSyncService(
            settingsStore,
            trackingService,
            malAnilistIdCache,
        )
    }

    val watchlistService: com.r3ap3redit.anisurgex.data.services.WatchlistService by lazy {
        com.r3ap3redit.anisurgex.data.services.WatchlistService(
            sessionStore,
            httpClient,
            autoTrackingSyncService,
        )
    }

    val aniskipService: com.r3ap3redit.anisurgex.data.services.AniskipService by lazy {
        com.r3ap3redit.anisurgex.data.services.AniskipService(httpClient, malAnilistIdCache)
    }

    val anizipService: com.r3ap3redit.anisurgex.data.services.AniZipService by lazy {
        com.r3ap3redit.anisurgex.data.services.AniZipService(httpClient)
    }

    val watchHistorySyncService: com.r3ap3redit.anisurgex.data.services.WatchHistorySyncService by lazy {
        com.r3ap3redit.anisurgex.data.services.WatchHistorySyncService(
            httpClient,
            sessionStore,
            settingsStore,
            malAnilistIdCache,
            trackingService,
        )
    }

    val communityService: com.r3ap3redit.anisurgex.data.services.CommunityService by lazy {
        com.r3ap3redit.anisurgex.data.services.CommunityService(sessionStore, httpClient)
    }

    val w2gRoomService: com.r3ap3redit.anisurgex.data.services.W2gRoomService by lazy {
        com.r3ap3redit.anisurgex.data.services.W2gRoomService(sessionStore, httpClient)
    }

    val syncManager: com.r3ap3redit.anisurgex.data.services.SyncManager by lazy {
        com.r3ap3redit.anisurgex.data.services.SyncManager(trackingService, autoTrackingSyncService)
    }

    val bffGamesService: com.r3ap3redit.anisurgex.data.services.BffGamesService by lazy {
        com.r3ap3redit.anisurgex.data.services.BffGamesService(sessionStore, httpClient)
    }

    val aiChatService: com.r3ap3redit.anisurgex.data.services.AiChatService by lazy {
        com.r3ap3redit.anisurgex.data.services.AiChatService(
            sessionStore = sessionStore,
            httpClient = httpClient,
            searchService = searchService,
            watchlistService = watchlistService,
            homeService = homeService,
            bffMeService = bffMeService,
        )
    }

    val levelService: com.r3ap3redit.anisurgex.data.services.LevelService by lazy {
        com.r3ap3redit.anisurgex.data.services.LevelService(sessionStore, httpClient)
    }
}
