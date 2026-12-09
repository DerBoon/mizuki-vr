package com.r3ap3redit.anisurgex.navigation

import com.r3ap3redit.anisurgex.utils.Uri
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Process-scoped pending deep link. Survives Compose recomposition / biometric
 * activity churn that would wipe `remember { }` state after MainActivity already
 * consumed `notificationLaunch`.
 */
object PendingDeepLinkHolder {
    private val _pending = MutableStateFlow<NotificationLaunch?>(null)
    val pending: StateFlow<NotificationLaunch?> = _pending.asStateFlow()

    fun offer(launch: NotificationLaunch) {
        println("[AnisurgeDeepLink] holder.offer id=${launch.id} type=${launch.type} anime=${launch.animeId} ep=${launch.episodeNumber} action=${launch.actionUrl}")
        _pending.value = launch
    }

    fun clear(id: Long? = null) {
        val cur = _pending.value ?: return
        if (id == null || cur.id == id) {
            println("[AnisurgeDeepLink] holder.clear id=${cur.id}")
            _pending.value = null
        }
    }

    fun peek(): NotificationLaunch? = _pending.value
}

/** Resolved in-app destination from a [NotificationLaunch] or URL string. */
sealed class ResolvedDeepLink {
    data class Watch(
        val animeId: String,
        val episodeNumber: Int,
        val server: String? = null,
        val lang: String? = null,
    ) : ResolvedDeepLink()

    data class Info(val animeId: String) : ResolvedDeepLink()

    data class Chat(val messageId: String? = null) : ResolvedDeepLink()

    data class HomeTab(
        val tab: String? = null,
        val settingsTab: String? = null,
        val downloads: Boolean = false,
    ) : ResolvedDeepLink()

    data object Announcements : ResolvedDeepLink()
    data object Games : ResolvedDeepLink()
    data object AiChat : ResolvedDeepLink()
    data object W2gList : ResolvedDeepLink()
    data class W2gRoom(val inviteCode: String) : ResolvedDeepLink()
    data object Latest : ResolvedDeepLink()
    data object NewOnApp : ResolvedDeepLink()
    data object ContinueWatching : ResolvedDeepLink()
    data object HomeLayout : ResolvedDeepLink()
    data class ExtensionInstall(val rawUrl: String) : ResolvedDeepLink()
    data class Dialog(val launch: NotificationLaunch) : ResolvedDeepLink()
    data object None : ResolvedDeepLink()
}

fun resolveDeepLink(launch: NotificationLaunch): ResolvedDeepLink {
    val type = normalizeDeepLinkType(launch.type)

    // Chat only when type/actionUrl is chat-like — never because referenceId exists
    // (episode/dev pushes often carry referenceId for analytics and were wrongly routed to chat).
    if (isChatLike(launch)) {
        return ResolvedDeepLink.Chat(chatMessageIdFromLaunch(launch))
    }

    // Explicit notification types first so chat/settings never lose to stray animeId extras.
    when (type) {
        "CHAT", "CHAT_REPLY", "CHAT_MENTION", "LIVE_CHAT", "COMMUNITY_CHAT" ->
            return ResolvedDeepLink.Chat(chatMessageIdFromLaunch(launch))

        "HOME" -> return ResolvedDeepLink.HomeTab()
        "SEARCH" -> return ResolvedDeepLink.HomeTab(tab = "Search")
        "WATCHLIST", "BOOKMARKS" -> return ResolvedDeepLink.HomeTab(tab = "Bookmarks")
        "DOWNLOADS" -> return ResolvedDeepLink.HomeTab(tab = "Downloads", downloads = true)
        "CALENDAR", "SCHEDULE" -> return ResolvedDeepLink.HomeTab(tab = "Calendar")
        "SETTINGS" -> return ResolvedDeepLink.HomeTab(
            tab = "Settings",
            settingsTab = launch.settingsTab?.takeIf { it.isNotBlank() } ?: settingsTabFromActionUrl(launch.actionUrl),
        )
        "EXTENSIONS" -> return ResolvedDeepLink.HomeTab(tab = "Settings", settingsTab = "extensions")
        "GAMES" -> return ResolvedDeepLink.Games
        "AI_CHAT", "AICHAT", "AI" -> return ResolvedDeepLink.AiChat
        "W2G", "S2G", "SURGE2GETHER" -> {
            val code = launch.inviteCode?.takeIf { it.isNotBlank() }
                ?: inviteCodeFromActionUrl(launch.actionUrl)
            return if (!code.isNullOrBlank()) ResolvedDeepLink.W2gRoom(code) else ResolvedDeepLink.W2gList
        }
        "LATEST" -> return ResolvedDeepLink.Latest
        "NEW_ON_APP", "NEW" -> return ResolvedDeepLink.NewOnApp
        "CONTINUE", "CONTINUE_WATCHING" -> return ResolvedDeepLink.ContinueWatching
        "HOME_LAYOUT", "LAYOUT" -> return ResolvedDeepLink.HomeLayout
        // Dev / staff broadcast: show title+body dialog (not chat, not announcements list).
        "DONATION", "MAINTENANCE", "DEV", "ADMIN", "BROADCAST", "CUSTOM" ->
            return ResolvedDeepLink.Dialog(launch)
        "NEW_EPISODE", "WATCH", "EPISODE", "RELEASE", "NEW_RELEASE" -> {
            val id = launch.animeId?.takeIf { it.isNotBlank() }
            val ep = launch.episodeNumber
            if (id != null && ep != null) {
                return ResolvedDeepLink.Watch(id, ep, launch.server, launch.lang)
            }
            if (id != null) return ResolvedDeepLink.Info(id)
            // Prefer actionUrl watch/info deep link if anime fields missing.
            launch.actionUrl?.takeIf { it.isNotBlank() }?.let { url ->
                val fromUrl = resolveDeepLinkUrl(url)
                if (fromUrl is ResolvedDeepLink.Watch || fromUrl is ResolvedDeepLink.Info) return fromUrl
            }
        }
        "ANIME_INFO", "INFO" -> {
            launch.animeId?.takeIf { it.isNotBlank() }?.let { return ResolvedDeepLink.Info(it) }
        }
        "ANNOUNCEMENT", "ANNOUNCEMENTS" -> {
            // Prefer a concrete deep link (watch/info/chat) when actionUrl is richer.
            launch.actionUrl?.takeIf { it.isNotBlank() }?.let { url ->
                val fromUrl = resolveDeepLinkUrl(url)
                if (fromUrl !is ResolvedDeepLink.None &&
                    fromUrl !is ResolvedDeepLink.Dialog &&
                    fromUrl !is ResolvedDeepLink.Announcements
                ) {
                    return fromUrl
                }
            }
            // Episode-shaped announcement payloads still open the player.
            val id = launch.animeId?.takeIf { it.isNotBlank() }
            val ep = launch.episodeNumber
            if (id != null && ep != null) {
                return ResolvedDeepLink.Watch(id, ep, launch.server, launch.lang)
            }
            if (id != null) return ResolvedDeepLink.Info(id)
            // Dev text announcement: show dialog with the push body.
            if (launch.body.isNotBlank() || launch.title.isNotBlank()) {
                return ResolvedDeepLink.Dialog(launch)
            }
            return ResolvedDeepLink.Announcements
        }
    }

    val animeId = launch.animeId?.takeIf { it.isNotBlank() }
    val ep = launch.episodeNumber
    if (animeId != null && ep != null) {
        return ResolvedDeepLink.Watch(animeId, ep, launch.server, launch.lang)
    }
    if (animeId != null) {
        return ResolvedDeepLink.Info(animeId)
    }

    launch.actionUrl?.takeIf { it.isNotBlank() }?.let { url ->
        val fromUrl = resolveDeepLinkUrl(url)
        if (fromUrl !is ResolvedDeepLink.None) return fromUrl
    }

    // Unknown typed launch with a body → show dialog (dev/staff messages); bare empty → home.
    if (launch.body.isNotBlank() || launch.title.isNotBlank()) {
        return ResolvedDeepLink.Dialog(launch)
    }
    return ResolvedDeepLink.None
}

fun resolveDeepLinkUrl(raw: String): ResolvedDeepLink {
    val url = raw.trim()
    if (url.isEmpty()) return ResolvedDeepLink.None

    // Extension install (query carries package metadata)
    if (url.contains("://extensions/install", ignoreCase = true) ||
        url.contains("://extensions?", ignoreCase = true) && url.contains("url=", ignoreCase = true)
    ) {
        return ResolvedDeepLink.ExtensionInstall(url)
    }

    val parsed = parseAppOrWebUrl(url) ?: return ResolvedDeepLink.None
    val host = parsed.host
    val segments = parsed.segments
    val query = parsed.query

    // Public web share: /anime/{id}[/episode/{n}]
    if (parsed.isWeb) {
        if (segments.isNotEmpty() && segments[0].equals("anime", ignoreCase = true) && segments.size >= 2) {
            val id = segments[1]
            val ep = when {
                segments.size >= 4 && segments[2].equals("episode", ignoreCase = true) ->
                    segments[3].toIntOrNull()
                else -> query["episode"]?.toIntOrNull() ?: query["ep"]?.toIntOrNull()
            }
            return if (ep != null) {
                ResolvedDeepLink.Watch(id, ep, query["server"], query["lang"])
            } else {
                ResolvedDeepLink.Info(id)
            }
        }
        return ResolvedDeepLink.None
    }

    return when (host) {
        "anime" -> {
            val id = segments.firstOrNull()?.takeIf { it.isNotBlank() } ?: return ResolvedDeepLink.None
            val ep = when {
                segments.size >= 3 && segments[1].equals("episode", ignoreCase = true) ->
                    segments[2].toIntOrNull()
                segments.size >= 2 && segments[1].toIntOrNull() != null ->
                    segments[1].toIntOrNull()
                else -> query["episode"]?.toIntOrNull() ?: query["ep"]?.toIntOrNull()
            }
            if (ep != null) {
                ResolvedDeepLink.Watch(id, ep, query["server"], query["lang"])
            } else {
                ResolvedDeepLink.Info(id)
            }
        }
        "watch" -> {
            // anisurgex://watch/{animeId}/{episode}
            val id = segments.getOrNull(0)?.takeIf { it.isNotBlank() } ?: return ResolvedDeepLink.None
            val ep = segments.getOrNull(1)?.toIntOrNull()
                ?: query["episode"]?.toIntOrNull()
                ?: query["ep"]?.toIntOrNull()
                ?: return ResolvedDeepLink.Info(id)
            ResolvedDeepLink.Watch(id, ep, query["server"], query["lang"])
        }
        "info" -> {
            val id = segments.firstOrNull()?.takeIf { it.isNotBlank() } ?: return ResolvedDeepLink.None
            ResolvedDeepLink.Info(id)
        }
        "chat", "live-chat", "livechat", "community-chat" -> {
            val mid = query["messageId"] ?: query["message_id"]
            ResolvedDeepLink.Chat(mid)
        }
        "home" -> ResolvedDeepLink.HomeTab()
        "search" -> ResolvedDeepLink.HomeTab(tab = "Search")
        "watchlist", "bookmarks" -> ResolvedDeepLink.HomeTab(tab = "Bookmarks")
        "downloads" -> ResolvedDeepLink.HomeTab(tab = "Downloads", downloads = true)
        "calendar", "schedule" -> ResolvedDeepLink.HomeTab(tab = "Calendar")
        "settings" -> {
            val tabKey = segments.firstOrNull()?.takeIf { it.isNotBlank() }
                ?: query["tab"]
                ?: query["settingsTab"]
            ResolvedDeepLink.HomeTab(tab = "Settings", settingsTab = tabKey)
        }
        "extensions" -> {
            if (segments.firstOrNull().equals("install", ignoreCase = true) ||
                !query["url"].isNullOrBlank()
            ) {
                ResolvedDeepLink.ExtensionInstall(url)
            } else {
                ResolvedDeepLink.HomeTab(tab = "Settings", settingsTab = "extensions")
            }
        }
        "announcement", "announcements" -> ResolvedDeepLink.Announcements
        "games", "game" -> ResolvedDeepLink.Games
        "ai-chat", "aichat", "ai" -> ResolvedDeepLink.AiChat
        "w2g", "s2g", "surge2gether" -> {
            val code = when {
                segments.size >= 2 && segments[0].equals("room", ignoreCase = true) -> segments[1]
                segments.isNotEmpty() && !segments[0].equals("room", ignoreCase = true) -> segments[0]
                else -> query["code"] ?: query["invite"] ?: query["inviteCode"]
            }?.takeIf { it.isNotBlank() }
            if (code != null) ResolvedDeepLink.W2gRoom(code) else ResolvedDeepLink.W2gList
        }
        "latest" -> ResolvedDeepLink.Latest
        "new-on-app", "new", "newonapp" -> ResolvedDeepLink.NewOnApp
        "continue", "continue-watching", "continuewatching" -> ResolvedDeepLink.ContinueWatching
        "layout", "home-layout" -> ResolvedDeepLink.HomeLayout
        "donate" -> ResolvedDeepLink.Dialog(
            NotificationLaunch(
                id = 0L,
                type = "DONATION",
                title = "Support Mizuki",
                body = "",
                actionUrl = url,
            ),
        )
        "maintenance" -> ResolvedDeepLink.Dialog(
            NotificationLaunch(
                id = 0L,
                type = "MAINTENANCE",
                title = "Maintenance",
                body = "",
                actionUrl = url,
            ),
        )
        else -> {
            // Path-only: anisurgex:///anime/21 or empty host with segments
            if (host.isEmpty() && segments.isNotEmpty()) {
                return resolveDeepLinkUrl(
                    rebuildWithHost(url, segments[0], segments.drop(1), query),
                )
            }
            ResolvedDeepLink.None
        }
    }
}

/**
 * Chat highlight id only. Do **not** fall back to [NotificationLaunch.referenceId]:
 * new-episode / announcement pushes use referenceId for delivery tracking and that was
 * forcing every notification into community chat.
 */
fun chatMessageIdFromLaunch(launch: NotificationLaunch): String? {
    launch.messageId?.trim()?.takeIf { it.isNotBlank() }?.let { return it }
    return messageIdFromActionUrl(launch.actionUrl)
}

/** @deprecated Prefer [chatMessageIdFromLaunch] — kept for callers that already guard chat types. */
fun messageIdFromLaunch(launch: NotificationLaunch): String? = chatMessageIdFromLaunch(launch)

fun messageIdFromActionUrl(actionUrl: String?): String? {
    if (actionUrl.isNullOrBlank()) return null
    val q = Uri.parseQueryParams(actionUrl)
    return (q["messageId"] ?: q["message_id"])?.takeIf { it.isNotBlank() }
}

private fun settingsTabFromActionUrl(actionUrl: String?): String? {
    if (actionUrl.isNullOrBlank()) return null
    val parsed = parseAppOrWebUrl(actionUrl) ?: return null
    if (parsed.host != "settings") return null
    return parsed.segments.firstOrNull()?.takeIf { it.isNotBlank() }
        ?: parsed.query["tab"]
        ?: parsed.query["settingsTab"]
}

private fun inviteCodeFromActionUrl(actionUrl: String?): String? {
    if (actionUrl.isNullOrBlank()) return null
    val parsed = parseAppOrWebUrl(actionUrl) ?: return null
    return when {
        parsed.segments.size >= 2 && parsed.segments[0].equals("room", ignoreCase = true) ->
            parsed.segments[1]
        parsed.segments.isNotEmpty() -> parsed.segments[0]
        else -> parsed.query["code"] ?: parsed.query["invite"] ?: parsed.query["inviteCode"]
    }?.takeIf { it.isNotBlank() }
}

private fun isChatLike(launch: NotificationLaunch): Boolean {
    val t = normalizeDeepLinkType(launch.type)
    if (t in setOf("CHAT", "CHAT_REPLY", "CHAT_MENTION", "CHAT_PINNED", "CHAT_ANNOUNCEMENT", "LIVE_CHAT", "COMMUNITY_CHAT")) return true
    val url = launch.actionUrl.orEmpty()
    return url.contains("://chat", ignoreCase = true) ||
        url.contains("://live-chat", ignoreCase = true)
}

fun normalizeDeepLinkType(type: String): String {
    val t = type.trim().uppercase().replace('-', '_')
    return when (t) {
        "LIVECHAT", "LIVE_CHAT", "COMMUNITY_CHAT" -> "CHAT"
        "MENTION", "CHATMENTION" -> "CHAT_MENTION"
        "REPLY", "CHATREPLY" -> "CHAT_REPLY"
        "AICHAT" -> "AI_CHAT"
        "SURGE2GETHER", "S2G" -> "W2G"
        else -> t
    }
}

private data class ParsedDeepLinkUrl(
    val isWeb: Boolean,
    val host: String,
    val segments: List<String>,
    val query: Map<String, String>,
)

private fun parseAppOrWebUrl(raw: String): ParsedDeepLinkUrl? {
    val url = raw.trim()
    val schemeEnd = url.indexOf("://")
    if (schemeEnd <= 0) return null
    val scheme = url.substring(0, schemeEnd).lowercase()
    val rest = url.substring(schemeEnd + 3)
    val pathAndQuery = rest.substringBefore('#')
    val pathPart = pathAndQuery.substringBefore('?')
    val realQuery = Uri.parseQueryParams(url)

    val webHosts = setOf("mizuki.to", "www.mizuki.to", "www.anisurge.lol", "anisurge.lol")
    if (scheme == "https" || scheme == "http") {
        val slash = pathPart.indexOf('/')
        val host = if (slash >= 0) pathPart.substring(0, slash).lowercase() else pathPart.lowercase()
        if (host !in webHosts) return null
        val path = if (slash >= 0) pathPart.substring(slash + 1) else ""
        val segments = path.split('/').filter { it.isNotBlank() }
        return ParsedDeepLinkUrl(isWeb = true, host = host, segments = segments, query = realQuery)
    }

    if (scheme != "anisurgex" && scheme != "anisurge") return null

    // anisurgex://host/path or anisurgex:///path
    val firstSlash = pathPart.indexOf('/')
    val host: String
    val path: String
    if (pathPart.startsWith("/")) {
        host = ""
        path = pathPart.trimStart('/')
    } else if (firstSlash < 0) {
        host = pathPart.lowercase()
        path = ""
    } else {
        host = pathPart.substring(0, firstSlash).lowercase()
        path = pathPart.substring(firstSlash + 1)
    }
    val segments = path.split('/').filter { it.isNotBlank() }
    return ParsedDeepLinkUrl(isWeb = false, host = host, segments = segments, query = realQuery)
}

private fun rebuildWithHost(
    original: String,
    host: String,
    restSegments: List<String>,
    query: Map<String, String>,
): String {
    val scheme = original.substringBefore("://", "anisurgex")
    val path = restSegments.joinToString("/")
    val q = if (query.isEmpty()) {
        ""
    } else {
        "?" + query.entries.joinToString("&") { (k, v) ->
            "$k=${Uri.encodeForQuery(v)}"
        }
    }
    return if (path.isBlank()) "$scheme://$host$q" else "$scheme://$host/$path$q"
}
