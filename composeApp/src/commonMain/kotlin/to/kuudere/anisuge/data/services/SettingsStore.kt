package com.r3ap3redit.anisurgex.data.services

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.math.roundToInt
import com.r3ap3redit.anisurgex.data.models.BffIntegrationsPayload
import com.r3ap3redit.anisurgex.data.models.LayoutConfig
import com.r3ap3redit.anisurgex.data.models.TrackerSyncJob
import com.r3ap3redit.anisurgex.data.models.AiChatUiMessage
import com.r3ap3redit.anisurgex.platform.randomInstallUuid
import com.r3ap3redit.anisurgex.player.ExternalPlayerSettings
import com.r3ap3redit.anisurgex.player.PlayerEnhancementSettings
import com.r3ap3redit.anisurgex.player.PlayerUtilitySettings

class SettingsStore(private val dataStore: DataStore<Preferences>) {
    /**
     * IO-safe prefs stream. DataStore can throw FileNotFoundException / IOException when
     * the preferences file is missing mid-read (first launch race, clear-data). Treat as empty.
     */
    private val prefsData: Flow<Preferences> =
        dataStore.data.catch { e ->
            if (e is kotlinx.coroutines.CancellationException) throw e
            emit(emptyPreferences())
        }

    companion object {
        private val ANALYTICS_INSTALL_ID_KEY = stringPreferencesKey("analytics_install_id")
        private val ANALYTICS_LAST_PING_MS_KEY = longPreferencesKey("analytics_last_ping_ms")

        val AUTO_PLAY_KEY = booleanPreferencesKey("auto_play")
        val AUTO_NEXT_KEY = booleanPreferencesKey("auto_next")
        val AUTO_SKIP_INTRO_KEY = booleanPreferencesKey("auto_skip_intro")
        val AUTO_SKIP_OUTRO_KEY = booleanPreferencesKey("auto_skip_outro")
        val DEFAULT_LANG_KEY = booleanPreferencesKey("default_lang")
        /** When true, skip Sub/Dub picker and always use [DEFAULT_LANG_KEY]. Default off. */
        val REMEMBER_AUDIO_LANG_KEY = booleanPreferencesKey("remember_audio_lang")
        val SYNC_PERCENTAGE_KEY = androidx.datastore.preferences.core.intPreferencesKey("sync_percentage")
        val SUBTITLE_SIZE_KEY = androidx.datastore.preferences.core.intPreferencesKey("subtitle_size")
        val SERVER_PRIORITY_KEY = stringPreferencesKey("server_priority")
        val HIDDEN_SERVER_IDS_KEY = stringPreferencesKey("hidden_server_ids")
        val SERVER_LABEL_OVERRIDES_KEY = stringPreferencesKey("server_label_overrides")
        /** Playback start mode: "auto" (probe + failover) or "priority" (start on top priority server). */
        val DEFAULT_SERVER_MODE_KEY = stringPreferencesKey("default_server_mode")
        val DOWNLOAD_PATH_KEY = stringPreferencesKey("download_path")
        val NOTIFICATIONS_ENABLED_KEY = booleanPreferencesKey("notifications_enabled")
        val NOTIFICATIONS_NEW_EPISODE_KEY = booleanPreferencesKey("notifications_new_episode")
        val NOTIFICATIONS_ANNOUNCEMENT_KEY = booleanPreferencesKey("notifications_announcement")
        val NOTIFICATION_REMINDER_MINUTES_KEY = intPreferencesKey("notification_reminder_minutes")
        val FLOATING_BOTTOM_NAV_KEY = booleanPreferencesKey("floating_bottom_nav")
        val LIQUID_GLASS_BOTTOM_NAV_KEY = booleanPreferencesKey("liquid_glass_bottom_nav")
        val QUICK_ACTION_MENU_KEY = booleanPreferencesKey("quick_action_menu")
        val HOME_DESIGN_KEY = stringPreferencesKey("home_design")
        val APP_LOCALE_KEY = stringPreferencesKey("app_locale")
        val PREFER_ROMAJI_ANIME_TITLES_KEY = booleanPreferencesKey("prefer_romaji_anime_titles")
        val SHOW_FULL_ANIME_TITLES_KEY = booleanPreferencesKey("show_full_anime_titles")
        /** When true: search uses include_adult=true; adult titles unlock hentai-named stream servers. */
        val INCLUDE_HENTAI_KEY = booleanPreferencesKey("include_hentai")
        val VIDEO_SCALE_MODE_KEY = stringPreferencesKey("video_scale_mode")
        val DEFAULT_PLAYBACK_SPEED_KEY = doublePreferencesKey("default_playback_speed")
        val THEME_ID_KEY = stringPreferencesKey("theme_id")
        val UI_STYLE_KEY = stringPreferencesKey("ui_style")
        val LEGACY_SCHEDULE_UI_KEY = booleanPreferencesKey("legacy_schedule_ui")
        val HOME_LAYOUT_KEY = stringPreferencesKey("home_layout_v1")

        // Extra Dantotsu-inspired UI design toggles
        val COMPACT_CARDS_KEY = booleanPreferencesKey("compact_cards")
        val SHOW_SCORE_BADGES_KEY = booleanPreferencesKey("show_score_badges")
        val SEASONAL_EFFECTS_KEY = booleanPreferencesKey("seasonal_effects")
        val AI_CHAT_HISTORY_KEY = stringPreferencesKey("ai_chat_history")
        val PLAYER_ENHANCEMENTS_KEY = stringPreferencesKey("player_enhancements_v1")
        val PLAYER_UTILITIES_KEY = stringPreferencesKey("player_utilities_v1")
        val TRACKER_AUTO_SYNC_KEY = booleanPreferencesKey("tracker_auto_sync")
        val TRACKER_SYNC_QUEUE_KEY = stringPreferencesKey("tracker_sync_queue_v1")
        val TRACKER_SYNC_LAST_SUCCESS_KEY = longPreferencesKey("tracker_sync_last_success")
        val DISCORD_RICH_PRESENCE_KEY = booleanPreferencesKey("discord_rich_presence")
        val SHARE_NOW_PLAYING_KEY = booleanPreferencesKey("share_now_playing")
        val DISCORD_TOKEN_KEY = stringPreferencesKey("discord_token")
        val BFF_API_URL_KEY = stringPreferencesKey("bff_api_url")
        val APP_LOCK_ENABLED_KEY = booleanPreferencesKey("app_lock_enabled")
        val DEBUG_CAPTURE_ENABLED_KEY = booleanPreferencesKey("debug_capture_enabled")
        /** Build number the "What's New" reveal was last shown/acknowledged for (0 = never recorded, i.e. fresh install). */
        val LAST_SEEN_APP_BUILD_KEY = intPreferencesKey("last_seen_app_build")
        /** Last community chat message id the user has scrolled past (unread resume). */
        val CHAT_LAST_SEEN_MESSAGE_ID_KEY = stringPreferencesKey("chat_last_seen_message_id")
        val READ_ANIME_NOTIFICATION_IDS_KEY = stringPreferencesKey("read_anime_notification_ids_v1")
        /**
         * Community chat wallpaper preset id (`default`, `midnight`, …, `custom`).
         * Custom image URL is [CHAT_WALLPAPER_URL_KEY] (premium).
         */
        val CHAT_WALLPAPER_PRESET_KEY = stringPreferencesKey("chat_wallpaper_preset")
        val CHAT_WALLPAPER_URL_KEY = stringPreferencesKey("chat_wallpaper_url")
        val CHAT_CUSTOM_REACTIONS_KEY = stringPreferencesKey("chat_custom_reactions_v1")
        val CHAT_FAVORITE_EMOJIS_KEY = stringPreferencesKey("chat_favorite_emojis_v1")
        val CHAT_RECENT_EMOJIS_KEY = stringPreferencesKey("chat_recent_emojis_v1")
        /** Community chat: external user ids the local user has blocked (client-local only, no backend). */
        val CHAT_BLOCKED_USER_IDS_KEY = stringPreferencesKey("chat_blocked_user_ids_v1")
        val SKIP_EXTERNAL_PLAYER_HINT_KEY = booleanPreferencesKey("skip_external_player_hint")
        val LAST_EXTERNAL_PLAYER_ID_KEY = stringPreferencesKey("last_external_player_id")
        val EXTERNAL_PLAYER_USE_BY_DEFAULT_KEY = booleanPreferencesKey("external_player_use_by_default")

        // MAL tokens
        val MAL_ACCESS_TOKEN_KEY = stringPreferencesKey("mal_access_token")
        val MAL_REFRESH_TOKEN_KEY = stringPreferencesKey("mal_refresh_token")
        val MAL_EXPIRES_AT_KEY = longPreferencesKey("mal_expires_at")
        val MAL_USERNAME_KEY = stringPreferencesKey("mal_username")

        // AniList tokens
        val ANILIST_ACCESS_TOKEN_KEY = stringPreferencesKey("anilist_access_token")
        val ANILIST_EXPIRES_AT_KEY = longPreferencesKey("anilist_expires_at")
        val ANILIST_USERNAME_KEY = stringPreferencesKey("anilist_username")

        // Lunar tokens
        val LUNAR_ACCESS_TOKEN_KEY = stringPreferencesKey("lunar_access_token")
        val LUNAR_REFRESH_TOKEN_KEY = stringPreferencesKey("lunar_refresh_token")
        val LUNAR_EXPIRES_AT_KEY = longPreferencesKey("lunar_expires_at")
        val LUNAR_USERNAME_KEY = stringPreferencesKey("lunar_username")
        val LUNAR_USER_ID_KEY = stringPreferencesKey("lunar_user_id")

        private val json = Json { ignoreUnknownKeys = true }
    }

    val autoPlayFlow: Flow<Boolean> = prefsData.map { it[AUTO_PLAY_KEY] ?: true }
    val autoNextFlow: Flow<Boolean> = prefsData.map { it[AUTO_NEXT_KEY] ?: true }
    val autoSkipIntroFlow: Flow<Boolean> = prefsData.map { it[AUTO_SKIP_INTRO_KEY] ?: false }
    val autoSkipOutroFlow: Flow<Boolean> = prefsData.map { it[AUTO_SKIP_OUTRO_KEY] ?: false }
    val defaultLangFlow: Flow<Boolean> = prefsData.map { it[DEFAULT_LANG_KEY] ?: false }
    val rememberAudioLangFlow: Flow<Boolean> = prefsData.map { it[REMEMBER_AUDIO_LANG_KEY] ?: false }
    val syncPercentageFlow: Flow<Int> = prefsData.map { it[SYNC_PERCENTAGE_KEY] ?: 85 }
    val subtitleSizeFlow: Flow<Int> = prefsData.map { it[SUBTITLE_SIZE_KEY] ?: 100 }
    val downloadPathFlow: Flow<String> = prefsData.map { it[DOWNLOAD_PATH_KEY] ?: "" }
    val skipExternalPlayerHintFlow: Flow<Boolean> =
        prefsData.map { it[SKIP_EXTERNAL_PLAYER_HINT_KEY] ?: false }
    val lastExternalPlayerIdFlow: Flow<String> =
        prefsData.map { it[LAST_EXTERNAL_PLAYER_ID_KEY].orEmpty() }
    val externalPlayerSettingsFlow: Flow<ExternalPlayerSettings> = prefsData.map { preferences ->
        ExternalPlayerSettings(
            appId = preferences[LAST_EXTERNAL_PLAYER_ID_KEY].orEmpty(),
            useByDefault = preferences[EXTERNAL_PLAYER_USE_BY_DEFAULT_KEY] ?: false,
        ).sanitized()
    }.distinctUntilChanged()
    val chatLastSeenMessageIdFlow: Flow<String> = prefsData.map {
        it[CHAT_LAST_SEEN_MESSAGE_ID_KEY].orEmpty()
    }
    val lastSeenAppBuildFlow: Flow<Int> = prefsData.map { it[LAST_SEEN_APP_BUILD_KEY] ?: 0 }
    val chatWallpaperPresetFlow: Flow<String> = prefsData.map {
        it[CHAT_WALLPAPER_PRESET_KEY]?.trim()?.takeIf { id -> id.isNotEmpty() } ?: "default"
    }
    val chatWallpaperUrlFlow: Flow<String> = prefsData.map {
        it[CHAT_WALLPAPER_URL_KEY].orEmpty()
    }
    val chatCustomReactionsFlow: Flow<List<String>> = prefsData.map { prefs ->
        val raw = prefs[CHAT_CUSTOM_REACTIONS_KEY]
        if (raw.isNullOrBlank()) {
            com.r3ap3redit.anisurgex.data.models.DEFAULT_CHAT_REACTIONS
        } else {
            runCatching { json.decodeFromString<List<String>>(raw) }.getOrDefault(com.r3ap3redit.anisurgex.data.models.DEFAULT_CHAT_REACTIONS)
        }
    }.distinctUntilChanged()
    val chatFavoriteEmojisFlow: Flow<List<String>> = prefsData.map { prefs ->
        val raw = prefs[CHAT_FAVORITE_EMOJIS_KEY]
        if (raw.isNullOrBlank()) {
            com.r3ap3redit.anisurgex.data.models.DEFAULT_FAVORITE_EMOJIS
        } else {
            runCatching { json.decodeFromString<List<String>>(raw) }.getOrDefault(com.r3ap3redit.anisurgex.data.models.DEFAULT_FAVORITE_EMOJIS)
        }
    }.distinctUntilChanged()
    val chatRecentEmojisFlow: Flow<List<String>> = prefsData.map { prefs ->
        val raw = prefs[CHAT_RECENT_EMOJIS_KEY]
        if (raw.isNullOrBlank()) {
            emptyList()
        } else {
            runCatching { json.decodeFromString<List<String>>(raw) }.getOrDefault(emptyList())
        }
    }.distinctUntilChanged()
    val chatBlockedUserIdsFlow: Flow<Set<String>> = prefsData.map { prefs ->
        val raw = prefs[CHAT_BLOCKED_USER_IDS_KEY]
        if (raw.isNullOrBlank()) {
            emptySet()
        } else {
            runCatching { json.decodeFromString<List<String>>(raw) }.getOrDefault(emptyList()).toSet()
        }
    }.distinctUntilChanged()
    val notificationsEnabledFlow: Flow<Boolean> = prefsData.map { it[NOTIFICATIONS_ENABLED_KEY] ?: true }
    val notificationsNewEpisodeFlow: Flow<Boolean> = prefsData.map { it[NOTIFICATIONS_NEW_EPISODE_KEY] ?: true }
    val notificationsAnnouncementFlow: Flow<Boolean> = prefsData.map { it[NOTIFICATIONS_ANNOUNCEMENT_KEY] ?: true }
    val notificationReminderMinutesFlow: Flow<Int> = prefsData.map {
        it[NOTIFICATION_REMINDER_MINUTES_KEY]?.takeIf { value -> value in setOf(0, 10, 30, 60) } ?: 0
    }
    val floatingBottomNavFlow: Flow<Boolean> = prefsData.map { it[FLOATING_BOTTOM_NAV_KEY] ?: true }
    val liquidGlassBottomNavFlow: Flow<Boolean> = prefsData.map { it[LIQUID_GLASS_BOTTOM_NAV_KEY] ?: false }
    val quickActionMenuFlow: Flow<Boolean> = prefsData.map { it[QUICK_ACTION_MENU_KEY] ?: true }
    val homeDesignFlow: Flow<String> = prefsData.map { it[HOME_DESIGN_KEY] ?: "classic" }
    val compactCardsFlow: Flow<Boolean> = prefsData.map { it[COMPACT_CARDS_KEY] ?: false }
    val showScoreBadgesFlow: Flow<Boolean> = prefsData.map { it[SHOW_SCORE_BADGES_KEY] ?: true }
    val seasonalEffectsFlow: Flow<Boolean> = prefsData.map { it[SEASONAL_EFFECTS_KEY] ?: true }
    val appLocaleFlow: Flow<String> = prefsData.map { it[APP_LOCALE_KEY] ?: "en" }
    val preferRomajiAnimeTitlesFlow: Flow<Boolean> = prefsData.map { it[PREFER_ROMAJI_ANIME_TITLES_KEY] ?: false }
    val showFullAnimeTitlesFlow: Flow<Boolean> = prefsData.map { it[SHOW_FULL_ANIME_TITLES_KEY] ?: false }
    val includeHentaiFlow: Flow<Boolean> = prefsData.map { it[INCLUDE_HENTAI_KEY] ?: false }
    val videoScaleModeFlow: Flow<String> = prefsData.map { preferences ->
        preferences[VIDEO_SCALE_MODE_KEY]?.takeIf { it == "Fit" || it == "Zoom" || it == "Stretch" } ?: "Fit"
    }
    val defaultPlaybackSpeedFlow: Flow<Double> = prefsData.map { preferences ->
        preferences[DEFAULT_PLAYBACK_SPEED_KEY]?.coerceIn(0.25, 4.0) ?: 1.0
    }.distinctUntilChanged()
    val playerEnhancementsFlow: Flow<PlayerEnhancementSettings> = prefsData.map { preferences ->
        preferences[PLAYER_ENHANCEMENTS_KEY]
            ?.let { raw ->
                runCatching {
                    json.decodeFromString<PlayerEnhancementSettings>(raw).sanitized()
                }.getOrNull()
            }
            ?: PlayerEnhancementSettings.DEFAULT
    }.distinctUntilChanged()
    val playerUtilitiesFlow: Flow<PlayerUtilitySettings> = prefsData.map { preferences ->
        preferences[PLAYER_UTILITIES_KEY]
            ?.let { raw -> runCatching { json.decodeFromString<PlayerUtilitySettings>(raw).sanitized() }.getOrNull() }
            ?: PlayerUtilitySettings.DEFAULT
    }.distinctUntilChanged()
    private val ownedTrackerStateFlow: Flow<TrackerCredentialState?> = prefsData.map { preferences ->
        TrackerCredentialStorage.read(preferences)
    }
    val trackerAutoSyncFlow: Flow<Boolean> = ownedTrackerStateFlow
        .map { it?.let { state -> state.credentials.trackerAutoSync ?: true } ?: false }
        .distinctUntilChanged()
    // Internal wake-up signal only. Consumers must select owned jobs, never drain this raw legacy queue.
    internal val trackerSyncQueueFlow: Flow<List<TrackerSyncJob>> = prefsData.map { preferences ->
        decodeTrackerQueue(preferences) ?: emptyList()
    }.distinctUntilChanged()
    val trackerSyncLastSuccessFlow: Flow<Long?> = prefsData.map { preferences ->
        preferences[longPreferencesKey("tracker_sync_last_success_v2:${TrackerCredentialStorage.OWNER}")]
    }.distinctUntilChanged()
    val discordRichPresenceFlow: Flow<Boolean> =
        prefsData.map { it[DISCORD_RICH_PRESENCE_KEY] ?: false }.distinctUntilChanged()
    val shareNowPlayingFlow: Flow<Boolean> =
        prefsData.map { it[SHARE_NOW_PLAYING_KEY] ?: false }.distinctUntilChanged()
    val discordTokenFlow: Flow<String?> = ownedTrackerStateFlow
        .map { it?.credentials?.discordToken?.takeIf(String::isNotBlank) }.distinctUntilChanged()
    val themeIdFlow: Flow<String> = prefsData.map { it[THEME_ID_KEY] ?: "default" }
    val uiStyleFlow: Flow<String> = prefsData.map { it[UI_STYLE_KEY] ?: "anisurge" }
    val legacyScheduleUiFlow: Flow<Boolean> = prefsData.map { it[LEGACY_SCHEDULE_UI_KEY] ?: false }
    val homeLayoutFlow: Flow<LayoutConfig> = prefsData
        .catch { e ->
            println("[SettingsStore] Failed to read home layout: ${e.message}")
            emit(emptyPreferences())
        }
        .map { preferences ->
            val raw = preferences[HOME_LAYOUT_KEY]
            if (raw.isNullOrBlank()) {
                LayoutConfig.DEFAULT
            } else {
                when (val decoded = LayoutConfigCodec.decode(raw)) {
                    is DecodeResult.Success -> decoded.config.sanitize().mergeWithDefaults()
                    is DecodeResult.VersionTooNew -> LayoutConfig.DEFAULT
                    is DecodeResult.Invalid -> LayoutConfig.DEFAULT
                }
            }
        }
        .distinctUntilChanged()

    val hiddenServerIdsFlow: Flow<Set<String>> = prefsData.map { preferences ->
        val jsonStr = preferences[HIDDEN_SERVER_IDS_KEY]
        if (jsonStr.isNullOrBlank()) {
            emptySet()
        } else {
            runCatching {
                json.decodeFromString<List<String>>(jsonStr)
                    .map { it.lowercase() }
                    .toSet()
            }.getOrElse { emptySet() }
        }
    }.distinctUntilChanged()

    val serverPriorityFlow: Flow<List<String>> = prefsData.map { preferences ->
        val jsonStr = preferences[SERVER_PRIORITY_KEY]
        if (jsonStr != null) {
            try {
                json.decodeFromString<List<String>>(jsonStr)
            } catch (e: Exception) {
                emptyList()
            }
        } else {
            emptyList()
        }
    }

    suspend fun getServerPriority(): List<String> {
        return prefsData.map { preferences ->
            val jsonStr = preferences[SERVER_PRIORITY_KEY]
            if (jsonStr != null) {
                try {
                    json.decodeFromString<List<String>>(jsonStr)
                } catch (e: Exception) {
                    emptyList()
                }
            } else {
                emptyList()
            }
        }.first()
    }

    suspend fun setServerPriority(priority: List<String>) {
        dataStore.edit { it[SERVER_PRIORITY_KEY] = json.encodeToString(priority) }
    }

    /** "auto" (default) or "priority" — see [DEFAULT_SERVER_MODE_KEY]. */
    val defaultServerModeFlow: Flow<String> = prefsData.map { preferences ->
        preferences[DEFAULT_SERVER_MODE_KEY]?.takeIf { it == "auto" || it == "priority" } ?: "auto"
    }

    suspend fun getDefaultServerMode(): String {
        return prefsData.map { it[DEFAULT_SERVER_MODE_KEY]?.takeIf { v -> v == "auto" || v == "priority" } ?: "auto" }.first()
    }

    suspend fun setDefaultServerMode(mode: String) {
        val normalized = if (mode == "priority") "priority" else "auto"
        dataStore.edit { it[DEFAULT_SERVER_MODE_KEY] = normalized }
    }

    suspend fun setHiddenServerIds(ids: Set<String>) {
        dataStore.edit {
            it[HIDDEN_SERVER_IDS_KEY] = json.encodeToString(ids.map { id -> id.lowercase() }.distinct())
        }
    }

    val serverLabelOverridesFlow: Flow<Map<String, String>> = prefsData.map { preferences ->
        val jsonStr = preferences[SERVER_LABEL_OVERRIDES_KEY]
        if (jsonStr.isNullOrBlank()) {
            emptyMap()
        } else {
            runCatching {
                json.decodeFromString<Map<String, String>>(jsonStr)
            }.getOrElse { emptyMap() }
        }
    }.distinctUntilChanged()

    suspend fun getServerLabelOverrides(): Map<String, String> {
        return prefsData.map { preferences ->
            val jsonStr = preferences[SERVER_LABEL_OVERRIDES_KEY]
            if (jsonStr.isNullOrBlank()) {
                emptyMap()
            } else {
                runCatching { json.decodeFromString<Map<String, String>>(jsonStr) }
                    .getOrElse { emptyMap() }
            }
        }.first()
    }

    suspend fun setServerLabelOverride(serverId: String, label: String) {
        dataStore.edit { preferences ->
            val current = preferences[SERVER_LABEL_OVERRIDES_KEY]?.let { raw ->
                runCatching { json.decodeFromString<MutableMap<String, String>>(raw) }
                    .getOrElse { mutableMapOf() }
            } ?: mutableMapOf()
            if (label.isBlank()) {
                current.remove(serverId)
            } else {
                current[serverId] = label
            }
            preferences[SERVER_LABEL_OVERRIDES_KEY] = json.encodeToString(current)
        }
    }

    suspend fun setServerVisible(serverId: String, visible: Boolean) {
        val normalized = serverId.lowercase()
        dataStore.edit { preferences ->
            val current = preferences[HIDDEN_SERVER_IDS_KEY]?.let { raw ->
                runCatching { json.decodeFromString<List<String>>(raw).map { it.lowercase() }.toMutableSet() }
                    .getOrElse { mutableSetOf() }
            } ?: mutableSetOf()
            if (visible) current.remove(normalized) else current.add(normalized)
            preferences[HIDDEN_SERVER_IDS_KEY] = json.encodeToString(current.toList())
        }
    }

    suspend fun setAutoPlay(enabled: Boolean) {
        dataStore.edit { it[AUTO_PLAY_KEY] = enabled }
    }

    suspend fun setAutoNext(enabled: Boolean) {
        dataStore.edit { it[AUTO_NEXT_KEY] = enabled }
    }

    suspend fun setChatWallpaper(preset: String, url: String? = null) {
        dataStore.edit { prefs ->
            val id = preset.trim().ifBlank { "default" }
            prefs[CHAT_WALLPAPER_PRESET_KEY] = id
            val custom = url?.trim().orEmpty()
            if (id == "custom" && custom.isNotEmpty()) {
                prefs[CHAT_WALLPAPER_URL_KEY] = custom
            } else {
                prefs.remove(CHAT_WALLPAPER_URL_KEY)
            }
        }
    }

    val readAnimeNotificationIdsFlow: Flow<Set<String>> = prefsData.map { prefs ->
        prefs[READ_ANIME_NOTIFICATION_IDS_KEY].orEmpty().split('|').filter { it.isNotBlank() }.toSet()
    }

    suspend fun setAnimeNotificationRead(animeId: String) {
        dataStore.edit { prefs ->
            val ids = prefs[READ_ANIME_NOTIFICATION_IDS_KEY].orEmpty().split('|').filter { it.isNotBlank() }.toMutableSet()
            ids += animeId
            prefs[READ_ANIME_NOTIFICATION_IDS_KEY] = ids.joinToString("|")
        }
    }

    suspend fun setChatLastSeenMessageId(messageId: String) {
        dataStore.edit { prefs ->
            if (messageId.isBlank()) {
                prefs.remove(CHAT_LAST_SEEN_MESSAGE_ID_KEY)
            } else {
                prefs[CHAT_LAST_SEEN_MESSAGE_ID_KEY] = messageId
            }
        }
    }

    suspend fun setLastSeenAppBuild(build: Int) {
        dataStore.edit { prefs -> prefs[LAST_SEEN_APP_BUILD_KEY] = build }
    }

    suspend fun setChatUserBlocked(userId: String, blocked: Boolean) {
        if (userId.isBlank()) return
        dataStore.edit { prefs ->
            val raw = prefs[CHAT_BLOCKED_USER_IDS_KEY]
            val current = if (raw.isNullOrBlank()) {
                emptySet()
            } else {
                runCatching { json.decodeFromString<List<String>>(raw) }.getOrDefault(emptyList()).toSet()
            }
            val next = if (blocked) current + userId else current - userId
            prefs[CHAT_BLOCKED_USER_IDS_KEY] = json.encodeToString(next.toList())
        }
    }

    suspend fun setChatCustomReactions(emojis: List<String>) {
        dataStore.edit { prefs ->
            prefs[CHAT_CUSTOM_REACTIONS_KEY] = json.encodeToString(emojis.filter { it.isNotBlank() }.distinct().take(12))
        }
    }

    suspend fun resetChatCustomReactions() {
        dataStore.edit { it.remove(CHAT_CUSTOM_REACTIONS_KEY) }
    }

    suspend fun setChatFavoriteEmojis(emojis: List<String>) {
        dataStore.edit { prefs ->
            prefs[CHAT_FAVORITE_EMOJIS_KEY] = json.encodeToString(emojis.filter { it.isNotBlank() }.distinct().take(48))
        }
    }

    suspend fun toggleChatFavoriteEmoji(emoji: String) {
        if (emoji.isBlank()) return
        dataStore.edit { prefs ->
            val current = prefs[CHAT_FAVORITE_EMOJIS_KEY]?.let {
                runCatching { json.decodeFromString<List<String>>(it) }.getOrNull()
            } ?: com.r3ap3redit.anisurgex.data.models.DEFAULT_FAVORITE_EMOJIS
            val updated = if (current.contains(emoji)) {
                current - emoji
            } else {
                (listOf(emoji) + current).distinct().take(48)
            }
            prefs[CHAT_FAVORITE_EMOJIS_KEY] = json.encodeToString(updated)
        }
    }

    suspend fun addChatRecentEmoji(emoji: String) {
        if (emoji.isBlank()) return
        dataStore.edit { prefs ->
            val current = prefs[CHAT_RECENT_EMOJIS_KEY]?.let {
                runCatching { json.decodeFromString<List<String>>(it) }.getOrNull()
            } ?: emptyList()
            val updated = (listOf(emoji) + (current - emoji)).take(30)
            prefs[CHAT_RECENT_EMOJIS_KEY] = json.encodeToString(updated)
        }
    }

    suspend fun setAutoSkipIntro(enabled: Boolean) {
        dataStore.edit { it[AUTO_SKIP_INTRO_KEY] = enabled }
    }

    suspend fun setAutoSkipOutro(enabled: Boolean) {
        dataStore.edit { it[AUTO_SKIP_OUTRO_KEY] = enabled }
    }

    suspend fun hasPlaybackPreferenceValues(): Boolean {
        val preferences = prefsData.first()
        return preferences[AUTO_PLAY_KEY] != null ||
                preferences[AUTO_NEXT_KEY] != null ||
                preferences[AUTO_SKIP_INTRO_KEY] != null ||
                preferences[AUTO_SKIP_OUTRO_KEY] != null ||
                preferences[DEFAULT_LANG_KEY] != null ||
                preferences[SYNC_PERCENTAGE_KEY] != null
    }

    suspend fun setDefaultLang(enabled: Boolean) {
        dataStore.edit { it[DEFAULT_LANG_KEY] = enabled }
    }

    suspend fun setRememberAudioLang(enabled: Boolean) {
        dataStore.edit { it[REMEMBER_AUDIO_LANG_KEY] = enabled }
    }

    suspend fun setSyncPercentage(percentage: Int) {
        dataStore.edit { it[SYNC_PERCENTAGE_KEY] = percentage }
    }

    suspend fun setTrackerAutoSync(enabled: Boolean) {
        updateTrackerCredentials { it.copy(trackerAutoSync = enabled) }
    }

    suspend fun setTrackerSyncQueue(jobs: List<com.r3ap3redit.anisurgex.data.models.TrackerSyncJob>) {
        dataStore.edit { it[TRACKER_SYNC_QUEUE_KEY] = json.encodeToString(jobs) }
    }

    suspend fun setTrackerSyncLastSuccess(timestamp: Long) {
        dataStore.edit { it[longPreferencesKey("tracker_sync_last_success_v2:${TrackerCredentialStorage.OWNER}")] = timestamp }
    }

    suspend fun setDiscordRichPresence(enabled: Boolean) {
        dataStore.edit { it[DISCORD_RICH_PRESENCE_KEY] = enabled }
    }

    suspend fun setShareNowPlaying(enabled: Boolean) {
        dataStore.edit { it[SHARE_NOW_PLAYING_KEY] = enabled }
    }

    suspend fun getDiscordToken(): String? = trackerCredentials()?.discordToken

    suspend fun setDiscordToken(token: String?) {
        updateTrackerCredentials { it.copy(discordToken = token) }
    }

    suspend fun setSubtitleSize(sizePercent: Int) {
        dataStore.edit { it[SUBTITLE_SIZE_KEY] = sizePercent.coerceIn(60, 200) }
    }

    suspend fun setSkipExternalPlayerHint(skip: Boolean) {
        dataStore.edit { it[SKIP_EXTERNAL_PLAYER_HINT_KEY] = skip }
    }

    suspend fun setLastExternalPlayerId(appId: String?) {
        dataStore.edit {
            val id = appId?.trim().orEmpty()
            if (id.isBlank()) {
                it.remove(LAST_EXTERNAL_PLAYER_ID_KEY)
                it[EXTERNAL_PLAYER_USE_BY_DEFAULT_KEY] = false
            } else {
                it[LAST_EXTERNAL_PLAYER_ID_KEY] = id
            }
        }
    }

    suspend fun setExternalPlayerSettings(settings: ExternalPlayerSettings) {
        val sanitized = settings.sanitized()
        dataStore.edit {
            if (sanitized.appId.isEmpty()) {
                it.remove(LAST_EXTERNAL_PLAYER_ID_KEY)
            } else {
                it[LAST_EXTERNAL_PLAYER_ID_KEY] = sanitized.appId
            }
            it[EXTERNAL_PLAYER_USE_BY_DEFAULT_KEY] = sanitized.useByDefault
        }
    }

    suspend fun setDownloadPath(path: String) {
        dataStore.edit { it[DOWNLOAD_PATH_KEY] = path }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        dataStore.edit { it[NOTIFICATIONS_ENABLED_KEY] = enabled }
    }

    val appLockEnabledFlow: Flow<Boolean> = prefsData
        .map { it[APP_LOCK_ENABLED_KEY] ?: false }
        .distinctUntilChanged()

    suspend fun getAppLockEnabled(): Boolean =
        prefsData.first()[APP_LOCK_ENABLED_KEY] ?: false

    suspend fun setAppLockEnabled(enabled: Boolean) {
        dataStore.edit { it[APP_LOCK_ENABLED_KEY] = enabled }
    }

    val debugCaptureEnabledFlow: Flow<Boolean> = prefsData
        .map { it[DEBUG_CAPTURE_ENABLED_KEY] ?: false }
        .distinctUntilChanged()

    suspend fun setDebugCaptureEnabled(enabled: Boolean) {
        dataStore.edit { it[DEBUG_CAPTURE_ENABLED_KEY] = enabled }
    }

    suspend fun setNotificationsNewEpisode(enabled: Boolean) {
        dataStore.edit { it[NOTIFICATIONS_NEW_EPISODE_KEY] = enabled }
    }

    suspend fun setNotificationsAnnouncement(enabled: Boolean) {
        dataStore.edit { it[NOTIFICATIONS_ANNOUNCEMENT_KEY] = enabled }
    }

    suspend fun setNotificationReminderMinutes(minutes: Int) {
        val normalized = minutes.takeIf { it in setOf(0, 10, 30, 60) } ?: 0
        dataStore.edit { it[NOTIFICATION_REMINDER_MINUTES_KEY] = normalized }
    }

    suspend fun setFloatingBottomNav(enabled: Boolean) {
        dataStore.edit { it[FLOATING_BOTTOM_NAV_KEY] = enabled }
    }

    suspend fun setLiquidGlassBottomNav(enabled: Boolean) {
        dataStore.edit { it[LIQUID_GLASS_BOTTOM_NAV_KEY] = enabled }
    }

    suspend fun setHomeDesign(design: String) {
        dataStore.edit { it[HOME_DESIGN_KEY] = design }
    }

    suspend fun setQuickActionMenu(enabled: Boolean) {
        dataStore.edit { it[QUICK_ACTION_MENU_KEY] = enabled }
    }

    suspend fun setCompactCards(enabled: Boolean) {
        dataStore.edit { it[COMPACT_CARDS_KEY] = enabled }
    }

    suspend fun setShowScoreBadges(enabled: Boolean) {
        dataStore.edit { it[SHOW_SCORE_BADGES_KEY] = enabled }
    }

    suspend fun setSeasonalEffects(enabled: Boolean) {
        dataStore.edit { it[SEASONAL_EFFECTS_KEY] = enabled }
    }

    suspend fun setAppLocale(localeCode: String) {
        dataStore.edit { it[APP_LOCALE_KEY] = localeCode }
    }

    suspend fun setPreferRomajiAnimeTitles(enabled: Boolean) {
        dataStore.edit { it[PREFER_ROMAJI_ANIME_TITLES_KEY] = enabled }
    }

    suspend fun setShowFullAnimeTitles(enabled: Boolean) {
        dataStore.edit { it[SHOW_FULL_ANIME_TITLES_KEY] = enabled }
    }

    suspend fun setIncludeHentai(enabled: Boolean) {
        dataStore.edit { it[INCLUDE_HENTAI_KEY] = enabled }
    }

    suspend fun setVideoScaleMode(mode: String) {
        dataStore.edit {
            it[VIDEO_SCALE_MODE_KEY] = when (mode) {
                "Zoom" -> "Zoom"
                "Stretch" -> "Stretch"
                else -> "Fit"
            }
        }
    }

    suspend fun setDefaultPlaybackSpeed(speed: Double) {
        val clamped = ((speed * 100.0).roundToInt() / 100.0).coerceIn(0.25, 4.0)
        dataStore.edit {
            it[DEFAULT_PLAYBACK_SPEED_KEY] = clamped
        }
    }

    suspend fun setPlayerEnhancements(settings: PlayerEnhancementSettings) {
        dataStore.edit {
            it[PLAYER_ENHANCEMENTS_KEY] = json.encodeToString(settings.sanitized())
        }
    }

    suspend fun setPlayerUtilities(settings: PlayerUtilitySettings) {
        dataStore.edit {
            it[PLAYER_UTILITIES_KEY] = json.encodeToString(settings.sanitized())
        }
    }

    suspend fun setThemeId(themeId: String) {
        dataStore.edit { it[THEME_ID_KEY] = themeId }
    }

    suspend fun setUiStyle(styleId: String) {
        dataStore.edit { it[UI_STYLE_KEY] = styleId }
    }

    suspend fun setLegacyScheduleUi(enabled: Boolean) {
        dataStore.edit { it[LEGACY_SCHEDULE_UI_KEY] = enabled }
    }

    suspend fun setHomeLayout(config: LayoutConfig) {
        dataStore.edit { it[HOME_LAYOUT_KEY] = LayoutConfigCodec.encode(config) }
    }

    suspend fun healHomeLayoutIfNeeded(seen: LayoutConfig) {
        val raw = prefsData.first()[HOME_LAYOUT_KEY] ?: return
        when (val decoded = LayoutConfigCodec.decode(raw)) {
            is DecodeResult.Invalid -> {
                dataStore.edit { it[HOME_LAYOUT_KEY] = LayoutConfigCodec.encode(LayoutConfig.DEFAULT) }
            }

            is DecodeResult.Success -> {
                val healed = decoded.config.sanitize().mergeWithDefaults()
                if (healed != decoded.config || healed != seen) {
                    dataStore.edit { it[HOME_LAYOUT_KEY] = LayoutConfigCodec.encode(healed) }
                }
            }

            is DecodeResult.VersionTooNew -> Unit
        }
    }

    suspend fun getOrCreateAnalyticsInstallId(): String {
        val prefs = prefsData.first()
        val existing = prefs[ANALYTICS_INSTALL_ID_KEY]
        if (!existing.isNullOrBlank()) return existing
        val id = randomInstallUuid()
        dataStore.edit { it[ANALYTICS_INSTALL_ID_KEY] = id }
        return id
    }

    suspend fun getAnalyticsLastPingMs(): Long = prefsData.first()[ANALYTICS_LAST_PING_MS_KEY] ?: 0L

    suspend fun setAnalyticsLastPingMs(epochMs: Long) {
        dataStore.edit { it[ANALYTICS_LAST_PING_MS_KEY] = epochMs }
    }

    fun notificationsEnabledBlocking(): Boolean {
        return kotlinx.coroutines.runBlocking { notificationsEnabledFlow.first() }
    }

    fun notificationsNewEpisodeBlocking(): Boolean {
        return kotlinx.coroutines.runBlocking { notificationsNewEpisodeFlow.first() }
    }

    suspend fun trackerCredentials(): BffIntegrationsPayload? {
        val prefs = prefsData.first()
        return TrackerCredentialStorage.read(prefs).credentials
    }

    suspend fun updateTrackerCredentials(transform: (BffIntegrationsPayload) -> BffIntegrationsPayload) {
        dataStore.edit { prefs ->
            TrackerCredentialStorage.write(prefs, transform(TrackerCredentialStorage.read(prefs).credentials))
        }
    }

    private fun decodeTrackerQueue(preferences: Preferences): List<TrackerSyncJob>? = preferences[TRACKER_SYNC_QUEUE_KEY]
        ?.let { runCatching { json.decodeFromString<List<TrackerSyncJob>>(it) }.getOrNull() }

    // ── MAL Tokens ─────────────────────────────────────────────────────────────
    suspend fun getMalAccessToken(): String? = trackerCredentials()?.malAccessToken
    suspend fun getMalRefreshToken(): String? = trackerCredentials()?.malRefreshToken
    suspend fun getMalExpiresAt(): Long = trackerCredentials()?.malExpiresAt ?: 0L
    suspend fun getMalUsername(): String? = trackerCredentials()?.malUsername
    suspend fun getMalIsExpired(): Boolean = getMalExpiresAt().let { it > 0 && com.r3ap3redit.anisurgex.utils.currentTimeMillis() > it - 60_000 }

    suspend fun saveMalTokens(accessToken: String, refreshToken: String, expiresIn: Long, ) {
        saveMalTokensWithRefresh(accessToken, refreshToken, if (expiresIn > 0) com.r3ap3redit.anisurgex.utils.currentTimeMillis() + expiresIn * 1000 else 0)
    }
    suspend fun saveMalTokensWithRefresh(accessToken: String, refreshToken: String, expiresAt: Long, ) {
        updateTrackerCredentials { it.copy(malAccessToken = accessToken, malRefreshToken = refreshToken, malExpiresAt = expiresAt) }
    }
    suspend fun saveMalUsername(username: String, ) {
        updateTrackerCredentials { it.copy(malUsername = username) }
    }
    suspend fun clearMalTokens() {
        updateTrackerCredentials { it.copy(malAccessToken = null, malRefreshToken = null, malExpiresAt = null, malUsername = null) }
    }

    suspend fun getAnilistAccessToken(): String? = trackerCredentials()?.anilistAccessToken
    suspend fun getAnilistExpiresAt(): Long = trackerCredentials()?.anilistExpiresAt ?: 0L
    suspend fun getAnilistUsername(): String? = trackerCredentials()?.anilistUsername
    suspend fun getAnilistIsExpired(): Boolean = getAnilistExpiresAt().let { it > 0 && com.r3ap3redit.anisurgex.utils.currentTimeMillis() > it }
    suspend fun saveAnilistTokens(accessToken: String, expiresIn: Long, ) {
        updateTrackerCredentials { it.copy(anilistAccessToken = accessToken, anilistExpiresAt = if (expiresIn > 0) com.r3ap3redit.anisurgex.utils.currentTimeMillis() + expiresIn * 1000 else 0) }
    }
    suspend fun saveAnilistUsername(username: String, ) {
        updateTrackerCredentials { it.copy(anilistUsername = username) }
    }
    suspend fun clearAnilistTokens() {
        updateTrackerCredentials { it.copy(anilistAccessToken = null, anilistExpiresAt = null, anilistUsername = null) }
    }

    suspend fun getLunarAccessToken(): String? = trackerCredentials()?.lunarAccessToken
    suspend fun getLunarRefreshToken(): String? = trackerCredentials()?.lunarRefreshToken
    suspend fun getLunarExpiresAt(): Long = trackerCredentials()?.lunarExpiresAt ?: 0L
    suspend fun getLunarUsername(): String? = trackerCredentials()?.lunarUsername
    suspend fun getLunarUserId(): String? = trackerCredentials()?.lunarUserId
    suspend fun getLunarIsExpired(): Boolean = getLunarExpiresAt().let { it > 0 && com.r3ap3redit.anisurgex.utils.currentTimeMillis() > it - 60_000 }
    suspend fun saveLunarTokens(accessToken: String, refreshToken: String, expiresIn: Long, ) {
        updateTrackerCredentials { it.copy(lunarAccessToken = accessToken, lunarRefreshToken = refreshToken, lunarExpiresAt = if (expiresIn > 0) com.r3ap3redit.anisurgex.utils.currentTimeMillis() + expiresIn * 1000 else 0) }
    }
    suspend fun saveLunarUsernameAndId(username: String, userId: String, ) {
        updateTrackerCredentials { it.copy(lunarUsername = username, lunarUserId = userId) }
    }
    suspend fun clearLunarTokens() {
        updateTrackerCredentials { it.copy(lunarAccessToken = null, lunarRefreshToken = null, lunarExpiresAt = null, lunarUsername = null, lunarUserId = null) }
    }

    // ── AI Chat History ─────────────────────────────────────────────────────────
    val aiChatHistoryFlow: Flow<List<AiChatUiMessage>> = prefsData.map { preferences ->
        val jsonStr = preferences[AI_CHAT_HISTORY_KEY]
        if (jsonStr != null) {
            try {
                json.decodeFromString<List<AiChatUiMessage>>(jsonStr)
            } catch (e: Exception) {
                emptyList()
            }
        } else {
            emptyList()
        }
    }

    suspend fun getAiChatHistory(): List<AiChatUiMessage> {
        return prefsData.map { preferences ->
            val jsonStr = preferences[AI_CHAT_HISTORY_KEY]
            if (jsonStr != null) {
                try {
                    json.decodeFromString<List<AiChatUiMessage>>(jsonStr)
                } catch (e: Exception) {
                    emptyList()
                }
            } else {
                emptyList()
            }
        }.first()
    }

    suspend fun setAiChatHistory(history: List<AiChatUiMessage>) {
        dataStore.edit { it[AI_CHAT_HISTORY_KEY] = json.encodeToString(history) }
    }

    suspend fun clearAiChatHistory() {
        dataStore.edit { it.remove(AI_CHAT_HISTORY_KEY) }
    }

    suspend fun getBffApiUrl(): String? = prefsData.first()[BFF_API_URL_KEY]

    suspend fun setBffApiUrl(url: String?) {
        dataStore.edit { prefs ->
            if (url.isNullOrBlank()) prefs.remove(BFF_API_URL_KEY)
            else prefs[BFF_API_URL_KEY] = url
        }
    }
}
