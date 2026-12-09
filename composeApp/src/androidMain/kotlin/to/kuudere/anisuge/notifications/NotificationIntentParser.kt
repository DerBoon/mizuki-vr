package com.r3ap3redit.anisurgex.notifications

import androidx.core.net.toUri
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Log
import com.r3ap3redit.anisurgex.navigation.NotificationLaunch
import com.r3ap3redit.anisurgex.navigation.PendingDeepLinkHolder
import com.r3ap3redit.anisurgex.navigation.normalizeDeepLinkType

object NotificationIntentParser {
    private const val TAG = "NotifIntentParser"
    private val APP_SCHEMES = setOf("anisurgex", "anisurge")
    private val OAUTH_HOSTS = setOf("mal", "anilist", "lunar", "tv-login", "mal-linked", "anilist-linked")
    private val WEB_HOSTS = setOf("mizuki.to", "www.mizuki.to", "www.anisurge.lol", "anisurge.lol")
    private val CHAT_TYPES = setOf("CHAT", "CHAT_REPLY", "CHAT_MENTION", "CHAT_PINNED", "CHAT_ANNOUNCEMENT", "LIVE_CHAT", "COMMUNITY_CHAT")
    private val NAV_HOSTS = setOf(
        "donate", "maintenance", "announcement", "announcements",
        "chat", "live-chat", "livechat", "community-chat",
        "home", "search", "watchlist", "bookmarks",
        "downloads", "settings", "extensions",
        "calendar", "schedule", "games", "game",
        "ai-chat", "aichat", "ai",
        "w2g", "s2g", "surge2gether",
        "latest", "new-on-app", "new", "newonapp",
        "continue", "continue-watching", "continuewatching",
        "layout", "home-layout",
        "anime", "watch", "info",
    )

    /**
     * Skip splash video for:
     * - rotation / config restore
     * - cold-start deep links & notification taps (go straight to target)
     * - any app-scheme / public anime URL open
     *
     * Warm [MainActivity.onNewIntent] also sets skipSplash=true while the app is alive.
     * Does not call [parse] (that has side effects / re-offers the pending deep link).
     */
    fun shouldSkipSplash(intent: Intent?, savedInstanceState: Bundle?): Boolean {
        if (savedInstanceState != null) return true
        intent ?: return false
        val data = intent.data
        if (data != null) {
            val scheme = data.scheme?.lowercase()
            if (scheme in APP_SCHEMES) {
                // OAuth callbacks still skip splash (handled separately); navigation deep links too.
                return true
            }
            if ((scheme == "https" || scheme == "http") && parseWebAnimeId(data) != null) return true
        }
        // FCM / notification tap with extras only (no data URI)
        val extras = intent.extras ?: return false
        if (extras.isEmpty) return false
        val hasType = extras.containsKey("type") || extras.keySet().any { it.equals("type", true) }
        val hasAction = extras.containsKey("actionUrl") || extras.keySet().any { it.equals("actionUrl", true) }
        val hasAnime = extras.containsKey("animeId") || extras.keySet().any { it.equals("animeId", true) }
        val hasMessage = extras.keySet().any {
            it.equals("messageId", true) ||
                it.equals("message_id", true) ||
                it.equals("chatMessageId", true)
        }
        return hasType || hasAction || hasAnime || hasMessage
    }

    fun parse(intent: Intent?): NotificationLaunch? {
        intent ?: return null
        logExtras(intent)
        val data = intent.data
        if (data != null) {
            parseUri(data, intent)?.let { launch ->
                PendingDeepLinkHolder.offer(launch)
                return launch
            }
        }
        return parseExtras(intent)?.also { PendingDeepLinkHolder.offer(it) }
    }

    private fun parseUri(data: Uri, intent: Intent): NotificationLaunch? {
        val scheme = data.scheme?.lowercase() ?: return null

        // Public share links: https://mizuki.to/anime/{id}
        if (scheme == "https" || scheme == "http") {
            val webAnimeId = parseWebAnimeId(data) ?: return null
            val webEpisode = parseWebEpisode(data)
            return NotificationLaunch(
                id = System.nanoTime(),
                type = if (webEpisode != null) "NEW_EPISODE" else "ANIME_INFO",
                title = extraString(intent, "title") ?: "Mizuki",
                body = extraString(intent, "body") ?: "",
                animeId = webAnimeId,
                episodeNumber = webEpisode,
                server = data.getQueryParameter("server") ?: extraString(intent, "server"),
                lang = data.getQueryParameter("lang") ?: extraString(intent, "lang"),
                actionUrl = extraString(intent, "actionUrl") ?: data.toString(),
                actionLabel = extraString(intent, "actionLabel"),
                mediaType = extraString(intent, "mediaType"),
                mediaUrl = extraString(intent, "mediaUrl"),
                imageUrl = extraString(intent, "imageUrl"),
                referenceId = extraString(intent, "referenceId"),
                campaign = extraString(intent, "campaign"),
            )
        }

        // In-app schemes after rebrand: anisurgex://… (legacy anisurge:// still accepted)
        if (scheme !in APP_SCHEMES) return null
        if (data.host in OAUTH_HOSTS) return null

        val segments = data.pathSegments.orEmpty().filter { it.isNotBlank() }
        val host = data.host?.lowercase().orEmpty()

        val animeId = when {
            host == "anime" && segments.isNotEmpty() -> segments[0]
            host == "watch" && segments.isNotEmpty() -> segments[0]
            host == "info" && segments.isNotEmpty() -> segments[0]
            // anisurgex:///anime/21  (some clients put path only)
            segments.size >= 2 && segments[0] == "anime" -> segments[1]
            segments.size >= 2 && segments[0] == "watch" -> segments[1]
            segments.size >= 2 && segments[0] == "info" -> segments[1]
            else -> extraString(intent, "animeId")
        }

        val episodeNumber = when {
            host == "anime" && segments.size >= 3 && segments[1].equals("episode", ignoreCase = true) ->
                parseEpisodeNumber(segments[2])
            host == "anime" && segments.size >= 2 && segments[1].toIntOrNull() != null ->
                parseEpisodeNumber(segments[1])
            host == "watch" && segments.size >= 2 ->
                parseEpisodeNumber(segments[1])
            segments.size >= 4 && segments[0] == "anime" && segments[2].equals("episode", ignoreCase = true) ->
                parseEpisodeNumber(segments[3])
            segments.size >= 3 && segments[0] == "watch" ->
                parseEpisodeNumber(segments[2])
            else -> parseEpisodeNumber(
                data.getQueryParameter("episode")
                    ?: data.getQueryParameter("ep")
                    ?: extraString(intent, "episodeNumber"),
            )
        }

        val actionUrl = extraString(intent, "actionUrl") ?: data.toString()
        // Chat message ids only — referenceId is delivery tracking, not a chat id.
        // Explicit extras belong to the PendingIntent that was tapped and must win over the
        // URI. This also repairs already-posted notifications whose data URI was reused.
        val chatMessageId = extraString(intent, "messageId")
            ?: extraString(intent, "message_id")
            ?: extraString(intent, "chatMessageId")
            ?: extraString(intent, "chat_message_id")
            ?: data.getQueryParameter("messageId")
            ?: data.getQueryParameter("message_id")
            ?: messageIdFromActionUrl(actionUrl)
        val referenceId = extraString(intent, "referenceId")
            ?: extraString(intent, "reference_id")

        val settingsTab = when {
            host == "settings" ->
                segments.firstOrNull()?.takeIf { it.isNotBlank() }
                    ?: data.getQueryParameter("tab")
                    ?: data.getQueryParameter("settingsTab")
                    ?: extraString(intent, "settingsTab")
            host == "extensions" -> "extensions"
            else -> extraString(intent, "settingsTab")
        }

        val homeTab = when (host) {
            "search" -> "Search"
            "watchlist", "bookmarks" -> "Bookmarks"
            "downloads" -> "Downloads"
            "calendar", "schedule" -> "Calendar"
            "settings", "extensions" -> "Settings"
            "home" -> "Home"
            else -> extraString(intent, "homeTab") ?: extraString(intent, "tab")
        }

        val inviteCode = when {
            host in setOf("w2g", "s2g", "surge2gether") -> when {
                segments.size >= 2 && segments[0].equals("room", ignoreCase = true) -> segments[1]
                segments.isNotEmpty() -> segments[0]
                else -> data.getQueryParameter("code")
                    ?: data.getQueryParameter("invite")
                    ?: data.getQueryParameter("inviteCode")
                    ?: extraString(intent, "inviteCode")
            }
            else -> extraString(intent, "inviteCode")
        }

        val rawType = extraString(intent, "type")
        val type = normalizeDeepLinkType(
            rawType ?: when {
                animeId != null && episodeNumber != null -> "NEW_EPISODE"
                animeId != null -> "ANIME_INFO"
                host == "donate" -> "DONATION"
                host == "maintenance" -> "MAINTENANCE"
                host == "announcement" || host == "announcements" -> "ANNOUNCEMENT"
                host == "chat" || host == "live-chat" || host == "livechat" || host == "community-chat" ->
                    if (!chatMessageId.isNullOrBlank()) "CHAT_MENTION" else "CHAT"
                host == "home" -> "HOME"
                host == "search" -> "SEARCH"
                host == "watchlist" || host == "bookmarks" -> "WATCHLIST"
                host == "downloads" -> "DOWNLOADS"
                host == "settings" -> "SETTINGS"
                host == "extensions" -> "EXTENSIONS"
                host == "calendar" || host == "schedule" -> "CALENDAR"
                host == "games" || host == "game" -> "GAMES"
                host == "ai-chat" || host == "aichat" || host == "ai" -> "AI_CHAT"
                host == "w2g" || host == "s2g" || host == "surge2gether" -> "W2G"
                host == "latest" -> "LATEST"
                host == "new-on-app" || host == "new" || host == "newonapp" -> "NEW_ON_APP"
                host == "continue" || host == "continue-watching" || host == "continuewatching" -> "CONTINUE_WATCHING"
                host == "layout" || host == "home-layout" -> "HOME_LAYOUT"
                host == "watch" -> "WATCH"
                host == "info" -> "ANIME_INFO"
                else -> "ANNOUNCEMENT"
            },
        )

        // Pure navigation hosts without anime still count as a launch so we can route them.
        val hostOk = host in NAV_HOSTS ||
            (host.isEmpty() && segments.isNotEmpty() && segments[0].lowercase() in NAV_HOSTS)
        if (animeId == null && !hostOk && rawType == null) {
            return null
        }

        val server = data.getQueryParameter("server") ?: extraString(intent, "server")
        val lang = data.getQueryParameter("lang") ?: extraString(intent, "lang")

        val isChat = type in CHAT_TYPES
        return NotificationLaunch(
            id = System.nanoTime(),
            type = type,
            title = extraString(intent, "title") ?: defaultTitle(type),
            body = extraString(intent, "body") ?: "",
            animeId = animeId,
            episodeNumber = episodeNumber,
            server = server,
            lang = lang,
            actionUrl = actionUrl,
            actionLabel = extraString(intent, "actionLabel"),
            mediaType = extraString(intent, "mediaType"),
            mediaUrl = extraString(intent, "mediaUrl"),
            imageUrl = extraString(intent, "imageUrl"),
            referenceId = referenceId,
            campaign = extraString(intent, "campaign"),
            messageId = if (isChat) chatMessageId else null,
            homeTab = homeTab,
            settingsTab = settingsTab,
            inviteCode = inviteCode,
        )
    }

    /**
     * Cold-start FCM taps (notification + data payload) land here: no data URI, only extras
     * from the FCM data map. Also used when our own PendingIntent only put extras.
     */
    private fun parseExtras(intent: Intent): NotificationLaunch? {
        // FCM cold-start (killed app) delivers data map as intent extras — no data URI.
        val actionUrl = extraString(intent, "actionUrl")
            ?: extraString(intent, "action_url")
            ?: extraString(intent, "link")
            ?: extraString(intent, "click_action")?.takeIf {
                it.startsWith("anisurgex://") || it.startsWith("anisurge://")
            }
        // Chat message id only — never use referenceId (episode/dev tracking ids).
        val chatMessageId = extraString(intent, "messageId")
            ?: extraString(intent, "message_id")
            ?: extraString(intent, "chatMessageId")
            ?: extraString(intent, "chat_message_id")
            ?: messageIdFromActionUrl(actionUrl)
        val referenceId = extraString(intent, "referenceId")
            ?: extraString(intent, "reference_id")

        val rawType = extraString(intent, "type")
            ?: extraString(intent, "notification_type")
        val inferredFromAction = typeFromActionUrl(actionUrl)
        val animeId = extraString(intent, "animeId") ?: extraString(intent, "anime_id")
        val episodeNumber = parseEpisodeNumber(
            extraString(intent, "episodeNumber") ?: extraString(intent, "episode_number")
                ?: extraString(intent, "episode") ?: extraString(intent, "ep"),
        )

        // Route by explicit type / actionUrl / anime fields. Only treat as chat when
        // type is chat-like or actionUrl points at chat — not merely because a messageId
        // or referenceId string is present (that forced every push into community chat).
        val actionIsChat = inferredFromAction == "CHAT" || inferredFromAction == "CHAT_MENTION"
        val rawNorm = rawType?.let { normalizeDeepLinkType(it) }
        val effectiveType = when {
            rawNorm != null && rawNorm in CHAT_TYPES -> rawNorm
            actionIsChat -> if (!chatMessageId.isNullOrBlank()) "CHAT_MENTION" else "CHAT"
            // Chat push with messageId but missing/wrong type (e.g. blank type + messageId).
            !chatMessageId.isNullOrBlank() &&
                (rawNorm.isNullOrBlank() || rawNorm == "ANNOUNCEMENT") &&
                animeId.isNullOrBlank() &&
                actionUrl.isNullOrBlank() -> "CHAT_MENTION"
            !rawNorm.isNullOrBlank() -> rawNorm
            inferredFromAction != null -> inferredFromAction
            !animeId.isNullOrBlank() && episodeNumber != null -> "NEW_EPISODE"
            !animeId.isNullOrBlank() -> "ANIME_INFO"
            else -> return null
        }
        val type = normalizeDeepLinkType(effectiveType)
        val isChat = type in CHAT_TYPES

        return NotificationLaunch(
            id = System.nanoTime(),
            type = type,
            title = extraString(intent, "title") ?: defaultTitle(type),
            body = extraString(intent, "body") ?: "",
            animeId = animeId,
            episodeNumber = episodeNumber,
            server = extraString(intent, "server"),
            lang = extraString(intent, "lang"),
            actionUrl = actionUrl,
            actionLabel = extraString(intent, "actionLabel"),
            mediaType = extraString(intent, "mediaType"),
            mediaUrl = extraString(intent, "mediaUrl"),
            imageUrl = extraString(intent, "imageUrl"),
            referenceId = referenceId,
            campaign = extraString(intent, "campaign"),
            // Only attach messageId for chat routes so resolvers never treat tracking ids as chat.
            messageId = if (isChat) chatMessageId else null,
            homeTab = extraString(intent, "homeTab") ?: extraString(intent, "tab"),
            settingsTab = extraString(intent, "settingsTab"),
            inviteCode = extraString(intent, "inviteCode"),
        )
    }

    /** FCM and some OEMs store extras as non-String CharSequence; coerce safely. */
    private fun extraString(intent: Intent, key: String): String? {
        val extras = intent.extras ?: return null
        if (!extras.containsKey(key)) {
            // Case-insensitive fallback (rare OEM remaps)
            val match = extras.keySet().firstOrNull { it.equals(key, ignoreCase = true) } ?: return null
            return coerceExtraString(extras, match)
        }
        return coerceExtraString(extras, key)
    }

    @Suppress("DEPRECATION") // OEM extras can be String, CharSequence, or Number; typed getters lose that coercion.
    private fun coerceExtraString(extras: Bundle, key: String): String? {
        return when (val value = extras.get(key)) {
            null -> null
            is String -> value.takeIf { it.isNotBlank() }
            is CharSequence -> value.toString().takeIf { it.isNotBlank() }
            is Number -> value.toString()
            else -> value.toString().takeIf { it.isNotBlank() && it != "null" }
        }
    }

    private fun messageIdFromActionUrl(actionUrl: String?): String? {
        if (actionUrl.isNullOrBlank()) return null
        return runCatching {
            val uri = (actionUrl).toUri()
            uri.getQueryParameter("messageId")
                ?: uri.getQueryParameter("message_id")
        }.getOrNull()?.takeIf { it.isNotBlank() }
    }

    private fun typeFromActionUrl(actionUrl: String?): String? {
        if (actionUrl.isNullOrBlank()) return null
        val uri = runCatching { (actionUrl).toUri() }.getOrNull() ?: return null
        val scheme = uri.scheme?.lowercase() ?: return null
        if (scheme !in APP_SCHEMES) return null
        return when (uri.host?.lowercase()) {
            "chat", "live-chat", "livechat", "community-chat" ->
                if (!messageIdFromActionUrl(actionUrl).isNullOrBlank()) "CHAT_MENTION" else "CHAT"
            "anime", "info" -> "ANIME_INFO"
            "watch" -> "WATCH"
            "donate" -> "DONATION"
            "maintenance" -> "MAINTENANCE"
            "announcement", "announcements" -> "ANNOUNCEMENT"
            "home" -> "HOME"
            "search" -> "SEARCH"
            "watchlist", "bookmarks" -> "WATCHLIST"
            "downloads" -> "DOWNLOADS"
            "settings" -> "SETTINGS"
            "extensions" -> "EXTENSIONS"
            "calendar", "schedule" -> "CALENDAR"
            "games", "game" -> "GAMES"
            "ai-chat", "aichat", "ai" -> "AI_CHAT"
            "w2g", "s2g", "surge2gether" -> "W2G"
            "latest" -> "LATEST"
            "new-on-app", "new", "newonapp" -> "NEW_ON_APP"
            "continue", "continue-watching", "continuewatching" -> "CONTINUE_WATCHING"
            "layout", "home-layout" -> "HOME_LAYOUT"
            else -> null
        }
    }

    private fun logExtras(intent: Intent) {
        val extras = intent.extras
        if (extras == null || extras.isEmpty) {
            Log.d(TAG, "parse intent data=${intent.data} extras=<none>")
            return
        }
        val keys = extras.keySet().joinToString(",")
        Log.d(
            TAG,
            "parse intent data=${intent.data} type=${extraString(intent, "type")} " +
                "messageId=${extraString(intent, "messageId")} actionUrl=${extraString(intent, "actionUrl")} keys=$keys",
        )
    }

    /** https://mizuki.to/anime/{id}[/episode/{n}] */
    private fun parseWebAnimeId(data: Uri): String? {
        val host = data.host?.lowercase() ?: return null
        if (host !in WEB_HOSTS) return null
        val segments = data.pathSegments.orEmpty().filter { it.isNotBlank() }
        if (segments.size < 2 || !segments[0].equals("anime", ignoreCase = true)) return null
        return segments[1].takeIf { it.isNotBlank() }
    }

    private fun parseWebEpisode(data: Uri): Int? {
        val segments = data.pathSegments.orEmpty().filter { it.isNotBlank() }
        if (segments.size >= 4 &&
            segments[0].equals("anime", ignoreCase = true) &&
            segments[2].equals("episode", ignoreCase = true)
        ) {
            return parseEpisodeNumber(segments[3])
        }
        return parseEpisodeNumber(
            data.getQueryParameter("episode") ?: data.getQueryParameter("ep"),
        )
    }

    /** Accepts `12`, `ep-4`, etc. from FCM / notification extras. */
    private fun parseEpisodeNumber(raw: String?): Int? {
        if (raw.isNullOrBlank()) return null
        raw.trim().toIntOrNull()?.let { return it }
        val s = raw.trim()
        if (s.startsWith("ep-", ignoreCase = true)) {
            return s.substring(3).trim().toIntOrNull()
        }
        return null
    }

    private fun defaultTitle(type: String): String = when (normalizeDeepLinkType(type)) {
        "DONATION" -> "Support Mizuki"
        "MAINTENANCE" -> "Maintenance"
        "NEW_EPISODE", "WATCH" -> "New Episode"
        "CHAT", "CHAT_REPLY", "CHAT_MENTION" -> "Community Chat"
        else -> "Mizuki"
    }
}
