package com.r3ap3redit.anisurgex

import io.ktor.client.HttpClient
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logging
import io.ktor.client.plugins.websocket.WebSockets
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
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
    /** Project-R catalog, social, notifications, settings writes. */
    const val PROJECT_R_BASE_URL = "https://api.reanime.to/api/v1"
    @Deprecated("Use PROJECT_R_BASE_URL", ReplaceWith("PROJECT_R_BASE_URL"))
    const val BASE_URL = PROJECT_R_BASE_URL
    /** Anisurge BFF — auth, signup, profile mirror, watchlist, continue, progress. */
    const val ANISURGE_API_URL = "https://db.anisurge.qzz.io"
    /** Public catalog for batch_scrape source ids (Next site); not the Project-R API host. */
    const val STREAMING_SERVERS_CATALOG_URL = "https://anisurge.lol/api/v1/streaming/servers"
    /** Anonymous install heartbeat for admin dashboard metrics (no account or PII). */
    const val ANALYTICS_PING_URL = "https://www.anisurge.lol/api/v1/app/ping"
    const val STREAMING_URL = "https://fec.anisurge.lol/api"

    val httpClient: HttpClient by lazy {
        createHttpClient {
            install(ContentNegotiation) {
                json(Json {
                    ignoreUnknownKeys = true
                    isLenient         = true
                })
            }
            install(Logging) { level = LogLevel.ALL }
            install(HttpTimeout) {
                requestTimeoutMillis = 90_000
                connectTimeoutMillis = 30_000
                socketTimeoutMillis  = 90_000
            }
            install(WebSockets)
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

    val updateService: com.r3ap3redit.anisurgex.data.services.UpdateService by lazy {
        com.r3ap3redit.anisurgex.data.services.UpdateService(httpClient)
    }

    val analyticsPingService: com.r3ap3redit.anisurgex.data.services.AnalyticsPingService by lazy {
        com.r3ap3redit.anisurgex.data.services.AnalyticsPingService(httpClient, settingsStore, ANALYTICS_PING_URL)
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
        com.r3ap3redit.anisurgex.data.services.AiChatService(sessionStore, httpClient)
    }

    val levelService: com.r3ap3redit.anisurgex.data.services.LevelService by lazy {
        com.r3ap3redit.anisurgex.data.services.LevelService(sessionStore, httpClient)
    }
}
