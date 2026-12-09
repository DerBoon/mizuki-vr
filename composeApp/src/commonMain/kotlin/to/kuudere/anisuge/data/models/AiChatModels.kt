package com.r3ap3redit.anisurgex.data.models

import kotlinx.serialization.Serializable
import kotlinx.serialization.SerialName
import kotlinx.serialization.json.JsonArray

@Serializable
data class AiChatMessageRequest(
    val role: String, // "user" or "assistant"
    val content: String,
)

@Serializable
data class AiChatSendRequest(
    val message: String,
    val history: List<AiChatMessageRequest> = emptyList(),
)

@Serializable
data class AiChatProxyMessage(
    val role: String,
    val content: String? = null,
    @SerialName("tool_calls") val toolCalls: JsonArray? = null,
    @SerialName("tool_call_id") val toolCallId: String? = null,
)

@Serializable
data class AiChatProxyRequest(
    val messages: List<AiChatProxyMessage>,
    val tools: JsonArray? = null,
    @SerialName("tool_choice") val toolChoice: String? = null,
    val temperature: Double = 0.85,
    @SerialName("max_tokens") val maxTokens: Int = 1200,
    val stream: Boolean = true,
)

@Serializable
data class AiChatErrorResponse(
    val error: String,
)

@Serializable
data class AiChatAnimeCard(
    val animeId: String,
    val title: String,
    val description: String? = null,
    val imageUrl: String? = null,
    val format: String? = null,
    val year: Int? = null,
    val score: Int? = null,
    val episodes: Int? = null,
)

@Serializable
data class AiChatUiMessage(
    val id: String,
    val role: String, // "user" | "assistant"
    val content: String,
    val anime: AiChatAnimeCard? = null,
    val isStreaming: Boolean = false,
)
