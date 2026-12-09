package com.r3ap3redit.anisurgex.data.services

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.websocket.webSocket
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.patch
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.URLBuilder
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import io.ktor.websocket.Frame
import io.ktor.websocket.WebSocketSession
import io.ktor.websocket.readText
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.encodeToString
import com.r3ap3redit.anisurgex.data.models.BffErrorResponse
import com.r3ap3redit.anisurgex.data.models.ChatImageAttachment
import com.r3ap3redit.anisurgex.data.models.ChatLiveEvent
import com.r3ap3redit.anisurgex.data.models.ChatMessageMetadata
import com.r3ap3redit.anisurgex.data.models.ChatMessage
import com.r3ap3redit.anisurgex.data.models.ChatMemberProfileResponse
import com.r3ap3redit.anisurgex.data.models.ChatMessagesResponse
import com.r3ap3redit.anisurgex.data.models.ChatMessageContextResponse
import com.r3ap3redit.anisurgex.data.models.ChatTypingWs
import com.r3ap3redit.anisurgex.data.models.ChatReadReceiptWs
import com.r3ap3redit.anisurgex.data.models.ChatReadReceipt
import com.r3ap3redit.anisurgex.data.models.ChatPinnedMessage
import com.r3ap3redit.anisurgex.data.models.ChatPostMessageRequest
import com.r3ap3redit.anisurgex.data.models.ChatReaction
import com.r3ap3redit.anisurgex.data.models.ChatReactionWs
import com.r3ap3redit.anisurgex.data.models.ChatSlowmodeWs
import com.r3ap3redit.anisurgex.data.models.ChatAnnouncementWs
import com.r3ap3redit.anisurgex.data.models.ChatModeratedWs
import com.r3ap3redit.anisurgex.data.models.ChatModerationEntry
import com.r3ap3redit.anisurgex.data.models.ChatModerationListResponse
import com.r3ap3redit.anisurgex.data.models.ChatRoomResponse
import com.r3ap3redit.anisurgex.data.models.ChatWsEnvelope
import com.r3ap3redit.anisurgex.data.models.ChatPinnedWs
import com.r3ap3redit.anisurgex.data.models.ChatOnlineMembersResponse
import com.r3ap3redit.anisurgex.data.models.ChatReportEntry
import com.r3ap3redit.anisurgex.data.models.ChatReportRequest
import com.r3ap3redit.anisurgex.data.models.ChatFileReportResponse
import com.r3ap3redit.anisurgex.data.models.ChatReportsListResponse
import com.r3ap3redit.anisurgex.data.models.BffXpSummary
import com.r3ap3redit.anisurgex.data.services.AnisurgeApi.applyAnisurgeAuth
import com.r3ap3redit.anisurgex.platform.CHAT_IMAGE_MAX_BYTES
import com.r3ap3redit.anisurgex.platform.ChatImagePick

class ChatService(
    private val sessionStore: SessionStore,
    private val httpClient: HttpClient,
) {
    private val json = Json { ignoreUnknownKeys = true }

    companion object {
        const val GLOBAL_ROOM_SLUG = "global"
    }

    private fun wsUrl(roomSlug: String): String {
        val httpBase = AnisurgeApi.v1Base.trimEnd('/')
        val wsBase = when {
            httpBase.startsWith("https://") -> httpBase.replaceFirst("https://", "wss://")
            httpBase.startsWith("http://") -> httpBase.replaceFirst("http://", "ws://")
            else -> "wss://$httpBase"
        }
        return URLBuilder("$wsBase/chat/ws").apply {
            parameters.append("room", roomSlug)
        }.buildString()
    }

    private suspend fun parseError(response: io.ktor.client.statement.HttpResponse): String {
        return runCatching {
            json.decodeFromString<BffErrorResponse>(response.bodyAsText()).displayMessage()
        }.getOrElse { "Request failed (${response.status.value})" }
    }

    suspend fun fetchRoom(roomSlug: String = GLOBAL_ROOM_SLUG): ChatRoomResponse? {
        val stored = sessionStore.get() ?: return null
        return try {
            val response = httpClient.get("${AnisurgeApi.v1Base}/chat/rooms/$roomSlug") {
                applyAnisurgeAuth(stored)
            }
            if (response.status.isSuccess()) response.body() else {
                println("[ChatService] fetchRoom HTTP ${response.status.value}: ${parseError(response)}")
                null
            }
        } catch (e: Exception) {
            println("[ChatService] fetchRoom error: ${e.message}")
            null
        }
    }

    suspend fun fetchHistory(
        roomSlug: String = GLOBAL_ROOM_SLUG,
        limit: Int = 50,
        before: String? = null,
        after: String? = null,
    ): ChatMessagesResponse? {
        val stored = sessionStore.get() ?: return null
        return try {
            val response = httpClient.get("${AnisurgeApi.v1Base}/chat/rooms/$roomSlug/messages") {
                applyAnisurgeAuth(stored)
                parameter("limit", limit)
                before?.let { parameter("before", it) }
                after?.let { parameter("after", it) }
            }
            if (response.status.isSuccess()) {
                response.body()
            } else {
                println("[ChatService] fetchHistory HTTP ${response.status.value}: ${parseError(response)}")
                null
            }
        } catch (e: Exception) {
            println("[ChatService] fetchHistory error: ${e.message}")
            null
        }
    }

    suspend fun fetchMessageContext(
        messageId: String,
        roomSlug: String = GLOBAL_ROOM_SLUG,
    ): ChatMessageContextResponse? {
        val stored = sessionStore.get() ?: return null
        return try {
            val response = httpClient.get(
                "${AnisurgeApi.v1Base}/chat/rooms/$roomSlug/messages/$messageId/context",
            ) {
                applyAnisurgeAuth(stored)
            }
            if (response.status.isSuccess()) {
                response.body()
            } else {
                println("[ChatService] fetchMessageContext HTTP ${response.status.value}: ${parseError(response)}")
                null
            }
        } catch (e: Exception) {
            println("[ChatService] fetchMessageContext error: ${e.message}")
            null
        }
    }

    data class ChatPostResult(
        val message: ChatMessage,
        val xp: BffXpSummary? = null,
    )

    suspend fun postMessage(
        body: String,
        roomSlug: String = GLOBAL_ROOM_SLUG,
        metadata: ChatMessageMetadata? = null,
        stickerId: String? = null,
        replyToId: String? = null,
    ): Result<ChatPostResult> {
        val stored = sessionStore.get() ?: return Result.failure(IllegalStateException("Not signed in"))
        val trimmed = body.trim()
        if (trimmed.isEmpty() && stickerId.isNullOrBlank() && metadata?.image == null) {
            return Result.failure(IllegalArgumentException("Message cannot be empty"))
        }
        return try {
            val response = httpClient.post("${AnisurgeApi.v1Base}/chat/rooms/$roomSlug/messages") {
                applyAnisurgeAuth(stored)
                contentType(ContentType.Application.Json)
                setBody(
                    ChatPostMessageRequest(
                        body = trimmed,
                        metadata = metadata,
                        stickerId = stickerId,
                        replyToId = replyToId?.takeIf { it.isNotBlank() },
                    ),
                )
            }
            if (response.status.isSuccess()) {
                val raw = response.bodyAsText()
                // BFF: ChatMessageDto has "xp" (number), but POST response may also have
                // "xpSummary" (object { ok, granted, ... }) or old "xp" (object).
                // Parse xpSummary separately, then strip both so ChatMessage deserializes cleanly.
                val rawObj = json.parseToJsonElement(raw).jsonObject
                val xpSummary = rawObj["xpSummary"] ?: rawObj["xp"]
                val xp = xpSummary?.let { json.decodeFromJsonElement<BffXpSummary>(it) }
                val cleaned = JsonObject(rawObj.filterKeys { it != "xp" && it != "xpSummary" })
                val msgJson = json.encodeToString(JsonObject.serializer(), cleaned)
                val msg = json.decodeFromString<ChatMessage>(msgJson)
                Result.success(ChatPostResult(message = msg, xp = xp))
            } else {
                Result.failure(Exception(parseError(response)))
            }
        } catch (e: Exception) {
            println("[ChatService] postMessage error: ${e.message}")
            Result.failure(e)
        }
    }

    suspend fun deleteMessage(messageId: String): Result<Unit> {
        val stored = sessionStore.get() ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val response = httpClient.delete("${AnisurgeApi.v1Base}/chat/rooms/$GLOBAL_ROOM_SLUG/messages/$messageId") {
                applyAnisurgeAuth(stored)
            }
            if (response.status.isSuccess()) {
                Result.success(Unit)
            } else {
                Result.failure(Exception(parseError(response)))
            }
        } catch (e: Exception) {
            println("[ChatService] deleteMessage error: ${e.message}")
            Result.failure(e)
        }
    }

    suspend fun fetchMemberProfile(userId: String): ChatMemberProfileResponse? {
        val stored = sessionStore.get() ?: return null
        if (userId.isBlank()) return null
        return try {
            val response = httpClient.get("${AnisurgeApi.v1Base}/chat/users/$userId/profile") {
                applyAnisurgeAuth(stored)
            }
            if (response.status.isSuccess()) {
                response.body()
            } else {
                println("[ChatService] fetchMemberProfile HTTP ${response.status.value}: ${parseError(response)}")
                null
            }
        } catch (e: Exception) {
            println("[ChatService] fetchMemberProfile error: ${e.message}")
            null
        }
    }

    @OptIn(ExperimentalEncodingApi::class)
    suspend fun uploadChatImage(pick: ChatImagePick): Result<ChatImageAttachment> {
        val stored = sessionStore.get() ?: return Result.failure(IllegalStateException("Not signed in"))
        if (pick.bytes.isEmpty()) {
            return Result.failure(IllegalStateException("Selected image is empty"))
        }
        val video = com.r3ap3redit.anisurgex.platform.isProfileVideoMime(pick.mimeType)
        val maxBytes = if (video) {
            com.r3ap3redit.anisurgex.platform.CHAT_VIDEO_MAX_BYTES
        } else {
            CHAT_IMAGE_MAX_BYTES
        }
        if (pick.bytes.size > maxBytes) {
            return Result.failure(
                IllegalStateException(if (video) "Video must be less than 15 MB" else "Image must be less than 2.5 MB"),
            )
        }
        return try {
            val response = httpClient.post("${AnisurgeApi.v1Base}/chat/upload") {
                applyAnisurgeAuth(stored)
                contentType(ContentType.Application.Json)
                setBody(
                    ChatImageUploadRequest(
                        imageBase64 = Base64.Default.encode(pick.bytes),
                        mimeType = pick.mimeType,
                        fileName = pick.fileName.ifBlank { "chat-image.jpg" },
                    ),
                )
            }
            if (response.status.isSuccess()) {
                Result.success(response.body())
            } else {
                Result.failure(Exception(parseError(response)))
            }
        } catch (e: Exception) {
            println("[ChatService] uploadChatImage error: ${e.message}")
            Result.failure(e)
        }
    }

    /** Staff: list currently banned / timed-out users. */
    suspend fun getChatModeration(): Result<List<ChatModerationEntry>> {
        val stored = sessionStore.get()
            ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val response = httpClient.get("${AnisurgeApi.v1Base}/chat/moderation") {
                applyAnisurgeAuth(stored)
            }
            if (response.status.isSuccess()) {
                val parsed = json.decodeFromString<ChatModerationListResponse>(response.bodyAsText())
                Result.success(parsed.entries)
            } else {
                Result.failure(Exception(parseError(response)))
            }
        } catch (e: Exception) {
            println("[ChatService] getChatModeration error: ${e.message}")
            Result.failure(e)
        }
    }

    /** Staff: lift a ban. Returns the refreshed moderation list. */
    suspend fun chatUnban(userId: String): Result<List<ChatModerationEntry>> =
        moderationAction("unban", userId)

    /** Staff: clear an active timeout. Returns the refreshed moderation list. */
    suspend fun chatUntimeout(userId: String): Result<List<ChatModerationEntry>> =
        moderationAction("untimeout", userId)

    private suspend fun moderationAction(
        action: String,
        userId: String,
    ): Result<List<ChatModerationEntry>> {
        val stored = sessionStore.get()
            ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val response = httpClient.post("${AnisurgeApi.v1Base}/chat/moderation/$action") {
                applyAnisurgeAuth(stored)
                contentType(ContentType.Application.Json)
                setBody(mapOf("userId" to userId))
            }
            if (response.status.isSuccess()) {
                val parsed = json.decodeFromString<ChatModerationListResponse>(response.bodyAsText())
                Result.success(parsed.entries)
            } else {
                Result.failure(Exception(parseError(response)))
            }
        } catch (e: Exception) {
            println("[ChatService] moderationAction($action) error: ${e.message}")
            Result.failure(e)
        }
    }

    fun connectLive(roomSlug: String = GLOBAL_ROOM_SLUG): Flow<ChatLiveEvent> = callbackFlow {
        val stored = sessionStore.get()
        val token = stored?.anisurgeToken?.takeIf { it.isNotBlank() }
        if (token == null) {
            trySend(ChatLiveEvent.Error("Not signed in"))
            close()
            return@callbackFlow
        }

        val url = wsUrl(roomSlug)
        val sendChannel = Channel<String>(Channel.UNLIMITED)
        try {
            httpClient.webSocket(
                urlString = url,
                request = {
                    header(HttpHeaders.Authorization, "Bearer $token")
                },
            ) {
                // Store this session so external code can send raw data
                this@ChatService.activeWsSession = this

                trySend(ChatLiveEvent.Connected)

                // Launch a coroutine to read from the send channel and write to WS
                val sendJob = launch {
                    for (data in sendChannel) {
                        if (!isActive) break
                        try {
                            send(Frame.Text(data))
                        } catch (e: Exception) {
                            println("[ChatService] sendLiveRaw error: ${e.message}")
                        }
                    }
                }

                try {
                    for (frame in incoming) {
                        if (!isActive) break
                        if (frame !is Frame.Text) continue
                        val text = frame.readText()
                        val envelope = runCatching {
                            json.decodeFromString<ChatWsEnvelope>(text)
                        }.getOrNull() ?: continue

                        when (envelope.type) {
                            "message" -> envelope.data?.let { trySend(ChatLiveEvent.Message(it)) }
                            "delete" -> envelope.messageId?.let { trySend(ChatLiveEvent.Delete(it)) }
                            "typing" -> {
                                val typingWs = runCatching {
                                    json.decodeFromString<ChatTypingWs>(text)
                                }.getOrNull()
                                typingWs?.let { trySend(ChatLiveEvent.Typing(it.users)) }
                            }

                            "read_receipt" -> {
                                val receiptWs = runCatching {
                                    json.decodeFromString<ChatReadReceiptWs>(text)
                                }.getOrNull()
                                receiptWs?.let {
                                    trySend(
                                        ChatLiveEvent.ReadReceipt(
                                            ChatReadReceipt(
                                                messageId = it.messageId,
                                                readByUserId = it.readByUserId,
                                                readByUsername = it.readByUsername,
                                            )
                                        )
                                    )
                                }
                            }

                            "error" -> envelope.message?.let { trySend(ChatLiveEvent.Error(it)) }
                            "pinned" -> {
                                val pinnedWs = runCatching {
                                    json.decodeFromString<ChatPinnedWs>(text)
                                }.getOrNull()
                                trySend(ChatLiveEvent.Pinned(pinnedWs?.pinned))
                            }

                            "reaction" -> {
                                val reactionWs = runCatching {
                                    json.decodeFromString<ChatReactionWs>(text)
                                }.getOrNull()
                                if (reactionWs != null && reactionWs.messageId.isNotBlank()) {
                                    trySend(
                                        ChatLiveEvent.Reaction(
                                            messageId = reactionWs.messageId,
                                            reactions = reactionWs.reactions,
                                            emoji = reactionWs.emoji,
                                            added = reactionWs.added,
                                            reactorUserId = reactionWs.reactorUserId,
                                        ),
                                    )
                                }
                            }

                            "slowmode" -> {
                                val ws = runCatching {
                                    json.decodeFromString<ChatSlowmodeWs>(text)
                                }.getOrNull()
                                ws?.let { trySend(ChatLiveEvent.Slowmode(it.seconds)) }
                            }

                            "announcement" -> {
                                val ws = runCatching {
                                    json.decodeFromString<ChatAnnouncementWs>(text)
                                }.getOrNull()
                                trySend(ChatLiveEvent.Announcement(ws?.text))
                            }

                            "moderated" -> {
                                val ws = runCatching {
                                    json.decodeFromString<ChatModeratedWs>(text)
                                }.getOrNull()
                                ws?.let {
                                    trySend(
                                        ChatLiveEvent.Moderated(
                                            action = it.action,
                                            until = it.until,
                                            reason = it.reason,
                                        ),
                                    )
                                }
                            }
                        }
                    }
                } finally {
                    sendJob.cancel()
                    sendChannel.close()
                    this@ChatService.activeWsSession = null
                    trySend(ChatLiveEvent.Disconnected)
                }
            }
        } catch (e: Exception) {
            println("[ChatService] connectLive error: ${e.message}")
            this@ChatService.activeWsSession = null
            trySend(ChatLiveEvent.Error(e.message ?: "Connection failed"))
            trySend(ChatLiveEvent.Disconnected)
        }

        awaitClose {
            sendChannel.close()
            this@ChatService.activeWsSession = null
        }
    }

    @Volatile
    private var activeWsSession: io.ktor.websocket.WebSocketSession? = null

    /** Send a raw text frame over the active live WebSocket. No-op if not connected. */
    suspend fun sendLiveRaw(data: String) {
        val session = activeWsSession ?: return
        try {
            session.send(Frame.Text(data))
        } catch (e: Exception) {
            println("[ChatService] sendLiveRaw failed: ${e.message}")
        }
    }

    /** Toggle pin on a message (staff-only). Returns the new pinned message or null. */
    suspend fun togglePinMessage(messageId: String, pin: Boolean = true): Result<ChatPinnedMessage?> {
        val stored = sessionStore.get()
            ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val response =
                httpClient.patch("${AnisurgeApi.v1Base}/chat/rooms/$GLOBAL_ROOM_SLUG/messages/$messageId/pin") {
                    applyAnisurgeAuth(stored)
                    contentType(ContentType.Application.Json)
                    setBody(mapOf("pin" to pin))
                }
            if (response.status.isSuccess()) {
                val raw = response.bodyAsText()
                val pinned = runCatching {
                    json.decodeFromString<PinResponse>(raw)
                }.getOrNull()?.pinned
                Result.success(pinned)
            } else {
                Result.failure(Exception(parseError(response)))
            }
        } catch (e: Exception) {
            println("[ChatService] togglePinMessage error: ${e.message}")
            Result.failure(e)
        }
    }

    /** Toggle an emoji reaction on a message. Returns the updated aggregate list. */
    suspend fun toggleReaction(messageId: String, emoji: String): Result<List<ChatReaction>> {
        val stored = sessionStore.get()
            ?: return Result.failure(IllegalStateException("Not signed in"))
        if (messageId.isBlank() || emoji.isBlank()) {
            return Result.failure(IllegalArgumentException("messageId and emoji are required"))
        }
        return try {
            val response =
                httpClient.post(
                    "${AnisurgeApi.v1Base}/chat/rooms/$GLOBAL_ROOM_SLUG/messages/$messageId/reactions",
                ) {
                    applyAnisurgeAuth(stored)
                    contentType(ContentType.Application.Json)
                    setBody(ReactionRequest(emoji = emoji))
                }
            if (response.status.isSuccess()) {
                val body = runCatching {
                    json.decodeFromString<ReactionResponse>(response.bodyAsText())
                }.getOrNull()
                Result.success(body?.reactions.orEmpty())
            } else {
                Result.failure(Exception(parseError(response)))
            }
        } catch (e: Exception) {
            println("[ChatService] toggleReaction error: ${e.message}")
            Result.failure(e)
        }
    }

    /** Currently-connected members of the room, for the member roster sheet. */
    suspend fun fetchOnlineMembers(roomSlug: String = GLOBAL_ROOM_SLUG): ChatOnlineMembersResponse? {
        val stored = sessionStore.get() ?: return null
        return try {
            val response = httpClient.get("${AnisurgeApi.v1Base}/chat/rooms/$roomSlug/online") {
                applyAnisurgeAuth(stored)
            }
            if (response.status.isSuccess()) response.body() else null
        } catch (e: Exception) {
            println("[ChatService] fetchOnlineMembers error: ${e.message}")
            null
        }
    }

    /** Report a message to staff (any signed-in user, once per message). */
    suspend fun reportMessage(messageId: String, reason: String): Result<ChatReportEntry?> {
        val stored = sessionStore.get() ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val response = httpClient.post("${AnisurgeApi.v1Base}/chat/rooms/$GLOBAL_ROOM_SLUG/messages/$messageId/report") {
                applyAnisurgeAuth(stored)
                contentType(ContentType.Application.Json)
                setBody(ChatReportRequest(reason = reason))
            }
            if (response.status.isSuccess()) {
                Result.success(response.body<ChatFileReportResponse>().report)
            } else {
                Result.failure(Exception(parseError(response)))
            }
        } catch (e: Exception) {
            println("[ChatService] reportMessage error: ${e.message}")
            Result.failure(e)
        }
    }

    /** Staff: list open member reports. */
    suspend fun getOpenReports(): Result<List<ChatReportEntry>> {
        val stored = sessionStore.get() ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val response = httpClient.get("${AnisurgeApi.v1Base}/chat/reports") {
                applyAnisurgeAuth(stored)
            }
            if (response.status.isSuccess()) {
                Result.success(response.body<ChatReportsListResponse>().reports)
            } else {
                Result.failure(Exception(parseError(response)))
            }
        } catch (e: Exception) {
            println("[ChatService] getOpenReports error: ${e.message}")
            Result.failure(e)
        }
    }

    /** Staff: resolve or dismiss a report. */
    suspend fun closeReport(reportId: String, resolve: Boolean): Result<Unit> {
        val stored = sessionStore.get() ?: return Result.failure(IllegalStateException("Not signed in"))
        val action = if (resolve) "resolve" else "dismiss"
        return try {
            val response = httpClient.post("${AnisurgeApi.v1Base}/chat/reports/$reportId/$action") {
                applyAnisurgeAuth(stored)
            }
            if (response.status.isSuccess()) Result.success(Unit) else Result.failure(Exception(parseError(response)))
        } catch (e: Exception) {
            println("[ChatService] closeReport error: ${e.message}")
            Result.failure(e)
        }
    }

    /** Fetch usernames who reacted with a specific emoji on a message. */
    suspend fun getReactionUsers(messageId: String, emoji: String): Result<List<String>> {
        val stored = sessionStore.get()
            ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val encodedEmoji = emoji.encodeToByteArray()
                .joinToString("") { "%${it.toUByte().toString(16).padStart(2, '0').uppercase()}" }
            val response = httpClient.get(
                "${AnisurgeApi.v1Base}/chat/rooms/$GLOBAL_ROOM_SLUG/messages/$messageId/reactions/$encodedEmoji"
            ) {
                applyAnisurgeAuth(stored)
            }
            if (response.status.isSuccess()) {
                val body = json.decodeFromString<ReactionUsersResponse>(response.bodyAsText())
                Result.success(body.users.map { it.username })
            } else {
                Result.failure(Exception("Failed to load reactors"))
            }
        } catch (e: Exception) {
            println("[ChatService] getReactionUsers error: ${e.message}")
            Result.failure(e)
        }
    }
}

@Serializable
private data class ChatImageUploadRequest(
    val imageBase64: String,
    val mimeType: String,
    val fileName: String,
)

@Serializable
private data class ReactionRequest(
    val emoji: String,
)

@Serializable
private data class ReactionResponse(
    val ok: Boolean = true,
    @SerialName("messageId") val messageId: String = "",
    val reactions: List<ChatReaction> = emptyList(),
    val added: Boolean = false,
)

@Serializable
private data class ReactionUsersResponse(
    val users: List<ReactionUser> = emptyList(),
)

@Serializable
private data class ReactionUser(
    val username: String = "",
    val userId: String = "",
)

@Serializable
private data class PinResponse(
    val pinned: ChatPinnedMessage? = null,
)
