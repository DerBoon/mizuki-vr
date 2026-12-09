package com.r3ap3redit.anisurgex.data.models

import androidx.compose.runtime.Immutable
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ChatPinnedMessage(
    @SerialName("messageId") val messageId: String = "",
    val body: String = "",
    val username: String = "",
    @SerialName("avatarUrl") val avatarUrl: String? = null,
    @SerialName("pinnedBy") val pinnedBy: String = "",
    @SerialName("pinnedByUsername") val pinnedByUsername: String = "",
)

const val SURGE_BOT_USER_ID = "surge-ai"
const val SURGE_BOT_AVATAR_URL = "https://files.catbox.moe/j3e1xt.mp4"

@Serializable
data class ChatRoomResponse(
    val slug: String = "",
    val name: String = "",
    @SerialName("onlineCount") val onlineCount: Int = 0,
    val pinned: ChatPinnedMessage? = null,
    val slowmode: Int = 0,
    val announcement: String? = null,
)

/** Premium gradient username (Discord-style); rendered when `isPremium` and colors are set. */
@Serializable
data class ChatNameStyle(
    @SerialName("gradientStart") val gradientStart: String = "",
    @SerialName("gradientEnd") val gradientEnd: String = "",
    val animated: Boolean = false,
)

@Serializable
data class ChatReplyTo(
    val id: String = "",
    @SerialName("userId") val userId: String = "",
    val username: String = "",
    val body: String = "",
)

/** Aggregated emoji reaction on a community chat message. */
@Serializable
data class ChatReaction(
    val emoji: String = "",
    val count: Int = 0,
    @SerialName("reactedByMe") val reactedByMe: Boolean = false,
    /** Populated on demand when user long-presses a reaction. */
    @kotlinx.serialization.Transient val reactedByUsers: List<String> = emptyList(),
)

val DEFAULT_CHAT_REACTIONS = listOf("👍", "❤️", "😂", "😮", "😢", "🔥", "👏", "🎉")
val CHAT_REACTION_EMOJIS = DEFAULT_CHAT_REACTIONS
val DEFAULT_FAVORITE_EMOJIS = listOf("✨", "🌸", "🍙", "🔥", "💀", "😭", "💖", "🫡", "🎉", "💯", "🥺", "🍜", "⚡", "👑", "💎", "🍙")

@Serializable
@Immutable
data class ChatMessage(
    val id: String = "",
    @SerialName("roomSlug") val roomSlug: String = "",
    val body: String = "",
    val metadata: ChatMessageMetadata = ChatMessageMetadata(),
    @SerialName("userId") val userId: String = "",
    val username: String = "",
    @SerialName("avatarUrl") val avatarUrl: String? = null,
    @SerialName("avatarFrameUrl") val avatarFrameUrl: String? = null,
    @SerialName("avatarOuterUrl") val avatarOuterUrl: String? = null,
    @SerialName("userColor") val userColor: String? = null,
    @SerialName("nameColor") val nameColor: String? = null,
    @SerialName("createdAt") val createdAt: String = "",
    @SerialName("joinedAt") val joinedAt: String? = null,
    @SerialName("isPremium") val isPremium: Boolean = false,
    @SerialName("isStaff") val isStaff: Boolean = false,
    @SerialName("isDev") val isDev: Boolean = false,
    @SerialName("nameStyle") val nameStyle: ChatNameStyle? = null,
    val coins: Int = 0,
    val level: Int = 1,
    val xp: Long = 0,
    val rankTitle: String? = null,
    val rankTier: String? = null,
    @SerialName("replyTo") val replyTo: ChatReplyTo? = null,
    val reactions: List<ChatReaction> = emptyList(),
    @SerialName("isBot") val isBot: Boolean = false,
) {
    /** True for Surge AI / any server-flagged bot (also matches username/id heuristics). */
    val effectiveIsBot: Boolean
        get() = isBot ||
            userId.equals(SURGE_BOT_USER_ID, ignoreCase = true) ||
            username.equals("surge", ignoreCase = true)

    /** Bots are always treated as premium for display purposes. */
    val effectivePremium: Boolean get() = isPremium || effectiveIsBot

    val effectiveAvatarUrl: String?
        get() = avatarUrl?.takeIf { it.isNotBlank() } ?: if (effectiveIsBot) SURGE_BOT_AVATAR_URL else null

    fun toMemberProfile(): ChatMemberProfile = ChatMemberProfile(
        userId = userId,
        username = username.ifBlank { "User" },
        avatarUrl = effectiveAvatarUrl,
        avatarFrameUrl = avatarFrameUrl,
        avatarOuterUrl = avatarOuterUrl,
        joinedAt = joinedAt,
        isPremium = effectivePremium,
        nameStyle = nameStyle,
        coins = coins,
        level = level,
        xp = xp,
        rankTitle = rankTitle,
        rankTier = rankTier,
        nameColor = nameColor,
        isBot = effectiveIsBot,
        isStaff = isStaff,
        isDev = isDev,
    )
}

@Serializable
data class ChatMessageMetadata(
    val kind: String? = null,
    val actions: List<ChatAction> = emptyList(),
    val anime: ChatAnimeCard? = null,
    val sticker: StickerMessage? = null,
    val image: ChatImageAttachment? = null,
    val extension: ChatExtensionShare? = null,
)

@Serializable
data class ChatExtensionShare(
    /** "repo" for a full repository (multiple extensions), "source" for a single extension/app */
    val type: String = "source",
    val url: String = "",
    val name: String = "",
    val engine: String? = null,
    val iconUrl: String? = null,
    val version: String? = null,
    /** For single source shares, the originating repo URL so receiver can ensure it's registered */
    val repoUrl: String? = null,
)

@Serializable
data class ChatImageAttachment(
    val url: String = "",
    @SerialName("mimeType") val mimeType: String = "",
    @SerialName("fileName") val fileName: String? = null,
)

@Serializable
data class ChatAction(
    val label: String = "",
    val deeplink: String = "",
)

@Serializable
data class ChatAnimeCard(
    @SerialName("animeId") val animeId: String = "",
    val title: String = "",
    val description: String = "",
    @SerialName("imageUrl") val imageUrl: String = "",
    val format: String? = null,
    val year: Int? = null,
    val score: Int? = null,
    val episodes: Int? = null,
)

/** Shown when tapping a chat avatar or username. */
data class ChatMemberProfile(
    val userId: String,
    val username: String,
    val avatarUrl: String?,
    val avatarFrameUrl: String? = null,
    val avatarOuterUrl: String? = null,
    val joinedAt: String?,
    val isPremium: Boolean,
    val nameStyle: ChatNameStyle?,
    val coins: Int = 0,
    val karmaPoints: Int = 0,
    val xp: Long = 0,
    val level: Int = 1,
    val rankTitle: String? = null,
    val rankTier: String? = null,
    val bio: String? = null,
    val website: String? = null,
    val nameColor: String? = null,
    val isStaff: Boolean = false,
    val isDev: Boolean = false,
    val isBot: Boolean = false,
    val hidden: Boolean = false,
    val anilistId: String? = null,
    val anilistUsername: String? = null,
    val malId: String? = null,
    val malUsername: String? = null,
    val watchHistory: List<ChatProfileLibraryItem> = emptyList(),
    val watchlist: List<ChatProfileLibraryItem> = emptyList(),
    val isLoadingDetails: Boolean = false,
    val detailError: String? = null,
) {
    val effectiveAvatarUrl: String?
        get() = avatarUrl?.takeIf { it.isNotBlank() } ?: if (isBot) SURGE_BOT_AVATAR_URL else null

    /** Returns the user's custom name color if set, otherwise their hash-derived color. */
    fun effectiveNameColor(userColor: String?): String? = nameColor ?: userColor
}

@Serializable
data class ChatProfileLibraryItem(
    @SerialName("animeId") val animeId: String = "",
    val title: String = "",
    @SerialName("imageUrl") val imageUrl: String = "",
    val subtitle: String? = null,
    @SerialName("updatedAt") val updatedAt: String? = null,
)

@Serializable
data class ChatMemberProfileUserDto(
    val userId: String = "",
    val username: String = "",
    @SerialName("avatarUrl") val avatarUrl: String? = null,
    @SerialName("avatarFrameUrl") val avatarFrameUrl: String? = null,
    @SerialName("avatarOuterUrl") val avatarOuterUrl: String? = null,
    @SerialName("joinedAt") val joinedAt: String? = null,
    @SerialName("isPremium") val isPremium: Boolean = false,
    @SerialName("isStaff") val isStaff: Boolean = false,
    @SerialName("isDev") val isDev: Boolean = false,
    @SerialName("isBot") val isBot: Boolean = false,
    val coins: Int = 0,
    @SerialName("karmaPoints") val karmaPoints: Int = 0,
    val xp: Long = 0,
    val level: Int = 1,
    val rankTitle: String? = null,
    val rankTier: String? = null,
    @SerialName("nameColor") val nameColor: String? = null,
    val bio: String? = null,
    val website: String? = null,
    val hidden: Boolean = false,
    @SerialName("anilistId") val anilistId: String? = null,
    @SerialName("anilistUsername") val anilistUsername: String? = null,
    @SerialName("malId") val malId: String? = null,
    @SerialName("malUsername") val malUsername: String? = null,
)

@Serializable
data class ChatMemberProfileResponse(
    val user: ChatMemberProfileUserDto = ChatMemberProfileUserDto(),
    val watchHistory: List<ChatProfileLibraryItem> = emptyList(),
    val watchlist: List<ChatProfileLibraryItem> = emptyList(),
) {
    fun toProfile(fallback: ChatMemberProfile? = null): ChatMemberProfile = ChatMemberProfile(
        userId = user.userId.ifBlank { fallback?.userId.orEmpty() },
        username = user.username.ifBlank { fallback?.username ?: "User" },
        avatarUrl = user.avatarUrl ?: fallback?.avatarUrl,
        avatarFrameUrl = user.avatarFrameUrl ?: fallback?.avatarFrameUrl,
        avatarOuterUrl = user.avatarOuterUrl ?: fallback?.avatarOuterUrl,
        joinedAt = user.joinedAt ?: fallback?.joinedAt,
        isPremium = user.isPremium || fallback?.isPremium == true,
        isStaff = user.isStaff || fallback?.isStaff == true,
        isDev = user.isDev || fallback?.isDev == true,
        nameStyle = fallback?.nameStyle,
        coins = user.coins,
        karmaPoints = user.karmaPoints,
        xp = user.xp,
        level = user.level,
        rankTitle = user.rankTitle ?: fallback?.rankTitle,
        rankTier = user.rankTier ?: fallback?.rankTier,
        nameColor = user.nameColor,
        bio = user.bio,
        website = user.website,
        isBot = user.isBot || fallback?.isBot == true,
        hidden = user.hidden,
        anilistId = user.anilistId,
        anilistUsername = user.anilistUsername,
        malId = user.malId,
        malUsername = user.malUsername,
        watchHistory = watchHistory,
        watchlist = watchlist,
    )
}

@Serializable
data class ChatMessagesResponse(
    val messages: List<ChatMessage> = emptyList(),
    @SerialName("hasMore") val hasMore: Boolean = false,
)

@Serializable
data class ChatMessageContextResponse(
    val messages: List<ChatMessage> = emptyList(),
    val targetMessageId: String = "",
    val hasMoreOlder: Boolean = false,
    val hasMoreNewer: Boolean = false,
)

@Serializable
data class ChatPostMessageRequest(
    val body: String,
    val metadata: ChatMessageMetadata? = null,
    val stickerId: String? = null,
    @SerialName("replyToId") val replyToId: String? = null,
)

@Serializable
data class ChatWsEnvelope(
    val type: String = "",
    val data: ChatMessage? = null,
    val message: String? = null,
    @SerialName("messageId") val messageId: String? = null,
)

@Serializable
data class ChatTypingWs(
    val type: String = "",
    val users: List<ChatTypingUser> = emptyList(),
)

@Serializable
data class ChatTypingUser(
    @SerialName("userId") val userId: String = "",
    val username: String = "",
)

@Serializable
data class ChatReadReceiptWs(
    val type: String = "",
    @SerialName("messageId") val messageId: String = "",
    @SerialName("readByUserId") val readByUserId: String = "",
    @SerialName("readByUsername") val readByUsername: String = "",
)

data class ChatReadReceipt(
    val messageId: String,
    val readByUserId: String,
    val readByUsername: String,
)

@Serializable
data class ChatPinnedWs(
    val type: String = "",
    val pinned: ChatPinnedMessage? = null,
)

@Serializable
data class ChatReactionCount(
    val emoji: String = "",
    val count: Int = 0,
)

@Serializable
data class ChatReactionWs(
    val type: String = "",
    @SerialName("messageId") val messageId: String = "",
    val reactions: List<ChatReactionCount> = emptyList(),
    val emoji: String? = null,
    val added: Boolean? = null,
    @SerialName("reactorUserId") val reactorUserId: String? = null,
)

@Serializable
data class ChatSlowmodeWs(
    val type: String = "",
    val seconds: Int = 0,
)

@Serializable
data class ChatAnnouncementWs(
    val type: String = "",
    val text: String? = null,
)

@Serializable
data class ChatModeratedWs(
    val type: String = "",
    val action: String = "",
    val until: Long? = null,
    val reason: String? = null,
)

@Serializable
data class ChatModerationEntry(
    val userId: String = "",
    val username: String = "",
    /** "ban" or "timeout" */
    val type: String = "",
    val reason: String = "",
    /** Expiry unix-ms for timeouts; null for bans. */
    val until: Long? = null,
)

@Serializable
data class ChatModerationListResponse(
    val entries: List<ChatModerationEntry> = emptyList(),
)

/** A currently-connected room member, for the online-members roster sheet. */
@Serializable
data class ChatOnlineMember(
    @SerialName("userId") val userId: String = "",
    val username: String = "",
    @SerialName("avatarUrl") val avatarUrl: String? = null,
    @SerialName("isStaff") val isStaff: Boolean = false,
    @SerialName("isDev") val isDev: Boolean = false,
    @SerialName("isBot") val isBot: Boolean = false,
)

@Serializable
data class ChatOnlineMembersResponse(
    val members: List<ChatOnlineMember> = emptyList(),
    val count: Int = 0,
)

@Serializable
data class ChatReportRequest(
    val reason: String = "",
)

/** A member-filed report on a chat message, reviewed by staff. */
@Serializable
data class ChatReportEntry(
    val id: String = "",
    @SerialName("messageId") val messageId: String = "",
    @SerialName("messageBody") val messageBody: String = "",
    @SerialName("reporterId") val reporterId: String = "",
    @SerialName("reporterUsername") val reporterUsername: String = "",
    @SerialName("reportedUserId") val reportedUserId: String? = null,
    @SerialName("reportedUsername") val reportedUsername: String? = null,
    val reason: String = "",
    val status: String = "",
    @SerialName("createdAt") val createdAt: String = "",
)

@Serializable
data class ChatFileReportResponse(
    val ok: Boolean = true,
    val report: ChatReportEntry? = null,
)

@Serializable
data class ChatReportsListResponse(
    val reports: List<ChatReportEntry> = emptyList(),
)

sealed class ChatLiveEvent {
    data class Message(val message: ChatMessage) : ChatLiveEvent()
    data class Delete(val messageId: String) : ChatLiveEvent()
    data class Typing(val users: List<ChatTypingUser>) : ChatLiveEvent()
    data class ReadReceipt(val receipt: ChatReadReceipt) : ChatLiveEvent()
    data class Pinned(val pinned: ChatPinnedMessage?) : ChatLiveEvent()
    data class Reaction(
        val messageId: String,
        val reactions: List<ChatReactionCount>,
        val emoji: String? = null,
        val added: Boolean? = null,
        val reactorUserId: String? = null,
    ) : ChatLiveEvent()
    data class Slowmode(val seconds: Int) : ChatLiveEvent()
    data class Announcement(val text: String?) : ChatLiveEvent()
    data class Moderated(
        val action: String,
        val until: Long? = null,
        val reason: String? = null,
    ) : ChatLiveEvent()
    data class Error(val message: String) : ChatLiveEvent()
    data object Connected : ChatLiveEvent()
    data object Disconnected : ChatLiveEvent()
}
