package com.r3ap3redit.anisurgex.data.services

import com.r3ap3redit.anisurgex.data.models.AiChatAnimeCard
import com.r3ap3redit.anisurgex.data.models.AiChatMessageRequest
import com.r3ap3redit.anisurgex.data.models.AiChatProxyMessage
import com.r3ap3redit.anisurgex.data.models.AiChatProxyRequest
import com.r3ap3redit.anisurgex.data.remote.providers.NativeProviderParsers
import com.r3ap3redit.anisurgex.data.services.AnisurgeApi.applyAnisurgeAuth
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.preparePost
import io.ktor.client.request.parameter
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsChannel
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.decodeURLQueryComponent
import io.ktor.http.isSuccess
import io.ktor.utils.io.readLine
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/** Client-side AI orchestration. The BFF only forwards authenticated provider requests. */
class AiChatService(
    private val sessionStore: SessionStore,
    private val httpClient: HttpClient,
    private val searchService: SearchService,
    private val watchlistService: WatchlistService,
    private val homeService: HomeService,
    private val bffMeService: BffMeService,
) {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    fun streamMessage(
        message: String,
        history: List<AiChatMessageRequest> = emptyList(),
    ): Flow<AiChatToken> = flow {
        val stored = sessionStore.get() ?: throw IllegalStateException("Not signed in")
        val system = buildSystemPrompt(buildUserContext()).take(12000)
        val baseMessages = buildList {
            add(AiChatProxyMessage(role = "system", content = system))
            history.takeLast(20).forEach { add(AiChatProxyMessage(it.role, it.content.take(12000))) }
            add(AiChatProxyMessage(role = "user", content = message))
        }
        val messages = baseMessages.toMutableList()
        var finalText = ""
        val searchedAnime = mutableListOf<AiChatAnimeCard>()

        for (step in 0 until MAX_AGENT_STEPS) {
            val result = runCompletion(
                stored = stored,
                request = AiChatProxyRequest(messages = messages, tools = AGENT_TOOLS, toolChoice = "auto"),
            )
            if (result.toolCalls.isEmpty()) {
                check(result.text.isNotBlank()) { "The AI provider returned an empty reply. Please try again." }
                finalText = result.text
                break
            }

            messages += AiChatProxyMessage(
                role = "assistant",
                content = result.text.takeIf { it.isNotBlank() },
                toolCalls = JsonArray(result.toolCalls.map { it.toJson() }),
            )
            result.toolCalls.forEach { call ->
                val toolResult = executeTool(call)
                searchedAnime += toolResult.animeCards
                messages += AiChatProxyMessage(
                    role = "tool",
                    content = toolResult.text.take(12000),
                    toolCallId = call.id,
                )
            }
            if (step == MAX_AGENT_STEPS - 1) {
                finalText = "I gathered the available results, but I could not finish the answer in time. Please try again."
            }
        }

        val recommendedAnime = selectReplyAnimeCard(finalText, searchedAnime)
            ?: explicitRecommendationTitle(finalText)?.let { title ->
                selectReplyAnimeCard(finalText, searchAnime(listOf(title)).cards)
            }
        if (finalText.isNotBlank()) emit(AiChatToken.Chunk(finalText))
        emit(AiChatToken.Done(finalText, recommendedAnime))
    }

    private suspend fun buildUserContext(): String = coroutineScope {
        // Context is optional: a slow library service must not prevent sending a message.
        val profileJob = async { withTimeoutOrNull(8000) { bffMeService.fetchMe().getOrNull() } }
        val libraryJob = async { withTimeoutOrNull(8000) {
            runCatching { watchlistService.getWatchlist(limit = 100)?.entries.orEmpty() }.getOrDefault(emptyList())
        }.orEmpty() }
        val watchingJob = async { withTimeoutOrNull(8000) {
            runCatching { homeService.fetchHomeContinueWatching(20) }.getOrDefault(emptyList())
        }.orEmpty() }
        val user = profileJob.await()
        val watchlist = libraryJob.await()
        val continueWatching = watchingJob.await()
        val lines = buildList {
            user?.let { add("User: ${it.displayName ?: it.username ?: "User"}") }
            watchlist.groupBy { it.displayFolder ?: "UNKNOWN" }.forEach { (folder, entries) ->
                add("$folder: ${entries.take(20).joinToString { it.anime.displayTitle.ifBlank { it.effectiveAnimeId } }}")
            }
            if (continueWatching.isNotEmpty()) {
                add("Currently watching: ${continueWatching.joinToString { item ->
                    "${item.displayTitle.ifBlank { item.effectiveAnimeId }} EP ${item.displayEpisode} (${progressPercent(item.progress, item.duration)}% done)"
                }}")
            }
        }
        lines.joinToString("\n").ifBlank { "(No profile, watchlist, or continue-watching data found)" }
    }

    private fun buildSystemPrompt(userContext: String): String = """
        You are Surge, a warm and friendly personal anime assistant inside the Anisurge app.
        Be helpful, concise, and natural. The creator and owner of Anisurge is R3AP3R editz; speak of them with respect.
        Write GitHub-flavored Markdown under 800 characters. Never include image URLs.
        Use anisurge:// links for useful navigation. When recommending one specific anime, call search_anime_catalog for that title first, then start the answer with "Next up: <exact catalog title>". Do not reuse a prior anime's card or info link for a different recommendation.
        Use search_web for current, latest, or recent information and cite the result URLs you rely on.

        User context:
        $userContext

        Navigation links:
        - [Home](anisurge://home), [Search](anisurge://search), [Settings](anisurge://settings)
        - [AI Chat](anisurge://ai-chat), [Community](anisurge://live-chat), [Latest](anisurge://latest)
        - [Continue Watching](anisurge://continue-watching), [Games](anisurge://games)
        - [Anime Info](anisurge://info/{anilistId})
        - [Watch Episode](anisurge://watch/{anilistId}/{episode}?server={server}&lang={sub|dub})
    """.trimIndent()

    private suspend fun runCompletion(
        stored: com.r3ap3redit.anisurgex.data.models.SessionInfo,
        request: AiChatProxyRequest,
    ): ProviderResult {
        return httpClient.preparePost("${AnisurgeApi.v1Base}/ai-chat/message") {
            applyAnisurgeAuth(stored)
            contentType(ContentType.Application.Json)
            setBody(request)
        }.execute { response ->
            if (!response.status.isSuccess()) {
                val text = runCatching { response.bodyAsText() }.getOrDefault("")
                val detail = runCatching { json.parseToJsonElement(text).jsonObject["error"]?.jsonPrimitive?.contentOrNull }.getOrNull()
                throw Exception(detail ?: "AI chat is unavailable (${response.status.value}). Please try again.")
            }
            val channel = response.bodyAsChannel()
            val accumulated = linkedMapOf<Int, ToolCallAccumulator>()
            val fullText = StringBuilder()
            while (!channel.isClosedForRead) {
                val line = channel.readLine() ?: break
                if (!line.startsWith("data:")) continue
                val data = line.removePrefix("data:").trim()
                if (data == "[DONE]") break
                val obj = runCatching { json.parseToJsonElement(data).jsonObject }.getOrNull() ?: continue
                if (obj["error"] != null || obj["type"]?.jsonPrimitive?.contentOrNull == "error") {
                    throw IllegalStateException("The AI provider could not finish the reply. Please try again.")
                }
                val delta = obj["choices"]?.jsonArray?.firstOrNull()?.jsonObject?.get("delta")?.jsonObject ?: continue
                delta["content"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotEmpty() }?.let {
                    fullText.append(it)
                }
                delta["tool_calls"]?.jsonArray?.forEach { raw ->
                    val call = raw.jsonObject
                    val index = call["index"]?.jsonPrimitive?.intOrNull ?: 0
                    val fn = call["function"]?.jsonObject
                    val entry = accumulated.getOrPut(index) { ToolCallAccumulator() }
                    call["id"]?.jsonPrimitive?.contentOrNull?.let { entry.id = it }
                    fn?.get("name")?.jsonPrimitive?.contentOrNull?.let { entry.functionName = it }
                    fn?.get("arguments")?.jsonPrimitive?.contentOrNull?.let { entry.arguments.append(it) }
                }
            }
            ProviderResult(fullText.toString(), accumulated.values.map { it.toToolCall() })
        }
    }

    private suspend fun executeTool(call: ToolCall): ToolResult = when (call.functionName) {
        "search_anime_catalog" -> {
            val titles = parseTitles(call.arguments)
            val result = searchAnime(titles)
            ToolResult(result.textSummary, result.cards)
        }
        "search_web" -> ToolResult(searchWeb(parseWebQuery(call.arguments)))
        else -> ToolResult("Unknown tool: ${call.functionName}")
    }

    private fun parseWebQuery(arguments: String): String = runCatching {
        json.parseToJsonElement(arguments).jsonObject["query"]?.jsonPrimitive?.contentOrNull.orEmpty()
    }.getOrDefault("").take(180)

    private suspend fun searchWeb(query: String): String {
        if (query.isBlank()) return "No web query was provided."
        val html = runCatching {
            httpClient.get("https://html.duckduckgo.com/html/") {
                parameter("q", query)
                header("User-Agent", "Mozilla/5.0 Anisurge/1.0")
            }.bodyAsText()
        }.getOrNull() ?: return "Web search is unavailable right now."

        return parseWebSearchResults(html).ifBlank { "No web results found for: $query" }
    }

    private suspend fun searchAnime(titles: List<String>): SearchResult {
        val cards = titles.take(3).mapNotNull { query ->
            val results = runCatching { searchService.search(q = query, limit = 8)?.results.orEmpty() }
                .getOrDefault(emptyList())
            results.mapIndexed { index, item ->
                AnimeCandidate(item, animeScore(item, query) - index)
            }.maxByOrNull { it.score }
        }
        val summary = cards.joinToString("\n") { candidate ->
            val anime = candidate.item
            buildString {
                append("--- ${anime.displayTitle} ---\nID: ${anime.animeId}\n")
                append("Format: ${listOf(anime.format, anime.seasonYear?.toString(), anime.epCount?.let { "$it eps" }).filter { !it.isNullOrBlank() }.joinToString(", ")}\n")
                anime.score?.let { append("Score: $it%\n") }
                anime.description.takeIf { it.isNotBlank() }?.let { append("Synopsis: ${it.take(700)}\n") }
            }
        }.ifBlank { "No results found in the Anisurge catalog." }
        return SearchResult(summary, cards.map { it.item.toCard() })
    }

    private fun parseTitles(arguments: String): List<String> = runCatching {
        val obj = json.parseToJsonElement(arguments).jsonObject
        obj["titles"]?.jsonArray?.mapNotNull { it.jsonPrimitive.contentOrNull?.takeIf(String::isNotBlank) }
            ?: obj["query"]?.jsonPrimitive?.contentOrNull?.let(::listOf)
            ?: emptyList()
    }.getOrDefault(emptyList())

    private fun animeScore(item: com.r3ap3redit.anisurgex.data.models.AnimeItem, query: String): Int {
        val haystack = "${item.displayTitle} ${item.animeId}".lowercase()
        var score = query.lowercase().split(" ").filter { it.length >= 3 }.count(haystack::contains) * 4
        val season = Regex("(?:season|s)\\s*(\\d+)", RegexOption.IGNORE_CASE).find(query)?.groupValues?.getOrNull(1)?.toIntOrNull()
        if (season != null && season > 1) {
            if (haystack.contains("season $season") || haystack.contains(" $season")) score += 40
            if (haystack.contains("season 1") || haystack.contains("1st season")) score -= 30
        }
        return score
    }

    private fun progressPercent(progress: Double, duration: Double): Int =
        if (duration > 0) ((progress / duration) * 100).toInt().coerceIn(0, 100) else 0

    private data class ProviderResult(val text: String, val toolCalls: List<ToolCall>)
    private data class SearchResult(val textSummary: String, val cards: List<AiChatAnimeCard>)
    private data class ToolResult(val text: String, val animeCards: List<AiChatAnimeCard> = emptyList())
    private data class AnimeCandidate(val item: com.r3ap3redit.anisurgex.data.models.AnimeItem, val score: Int)

    private class ToolCallAccumulator {
        var id: String = ""
        var functionName: String = ""
        val arguments = StringBuilder()
        fun toToolCall() = ToolCall(id, functionName, arguments.toString())
    }

    private data class ToolCall(val id: String, val functionName: String, val arguments: String) {
        fun toJson(): JsonObject = buildJsonObject {
            put("id", JsonPrimitive(id))
            put("type", JsonPrimitive("function"))
            put("function", buildJsonObject {
                put("name", JsonPrimitive(functionName))
                put("arguments", JsonPrimitive(arguments))
            })
        }
    }

    private fun com.r3ap3redit.anisurgex.data.models.AnimeItem.toCard() = AiChatAnimeCard(
        animeId = animeId,
        title = displayTitle,
        description = description.takeIf { it.isNotBlank() },
        imageUrl = imageUrl.takeIf { it.isNotBlank() },
        format = format.takeIf { it.isNotBlank() },
        year = seasonYear,
        score = score,
        episodes = epCount,
    )

    companion object {
        private const val MAX_AGENT_STEPS = 4

        private val AGENT_TOOLS = JsonArray(listOf(
            buildJsonObject {
                put("type", JsonPrimitive("function"))
                put("function", buildJsonObject {
                    put("name", JsonPrimitive("search_anime_catalog"))
                    put("description", JsonPrimitive("Search the Anisurge catalog for accurate anime facts."))
                    put("parameters", buildJsonObject {
                        put("type", JsonPrimitive("object"))
                        put("properties", buildJsonObject {
                            put("titles", buildJsonObject {
                                put("type", JsonPrimitive("array"))
                                put("items", buildJsonObject { put("type", JsonPrimitive("string")) })
                            })
                        })
                        put("required", JsonArray(listOf(JsonPrimitive("titles"))))
                    })
                })
            },
            buildJsonObject {
                put("type", JsonPrimitive("function"))
                put("function", buildJsonObject {
                    put("name", JsonPrimitive("search_web"))
                    put("description", JsonPrimitive("Search current public web results for recent news, release updates, or facts not in the catalog."))
                    put("parameters", buildJsonObject {
                        put("type", JsonPrimitive("object"))
                        put("properties", buildJsonObject {
                            put("query", buildJsonObject {
                                put("type", JsonPrimitive("string"))
                                put("description", JsonPrimitive("A focused web search query."))
                            })
                        })
                        put("required", JsonArray(listOf(JsonPrimitive("query"))))
                    })
                })
            },
        ))
    }
}

internal fun parseWebSearchResults(html: String, limit: Int = 8): String {
    val starts = Regex(
        """<div\s+class=["'][^"']*\bresult\b[^"']*\bresults_links\b[^"']*["'][^>]*>""",
        RegexOption.IGNORE_CASE,
    ).findAll(html).map { it.range.first }.toList()
    val anchor = { className: String ->
        Regex(
            """<a\b[^>]*\bclass=["'][^"']*\b${Regex.escape(className)}\b[^"']*["'][^>]*>(.*?)</a>""",
            setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL),
        )
    }
    val titleAnchor = anchor("result__a")
    val snippetAnchor = anchor("result__snippet")

    return starts.asSequence().take(limit.coerceIn(1, 10)).mapIndexedNotNull { index, start ->
        val block = html.substring(start, starts.getOrElse(index + 1) { html.length })
        val titleMatch = titleAnchor.find(block) ?: return@mapIndexedNotNull null
        val rawUrl = NativeProviderParsers.attr(titleMatch.value.substringBefore('>') + ">", "href")
        val url = runCatching {
            rawUrl.substringAfter("uddg=", rawUrl).substringBefore("&").decodeURLQueryComponent()
        }.getOrDefault(rawUrl)
        val title = NativeProviderParsers.stripTags(titleMatch.groupValues[1]).take(300)
        val snippet = snippetAnchor.find(block)?.groupValues?.getOrNull(1)
            ?.let(NativeProviderParsers::stripTags).orEmpty().take(500)
        if (title.isBlank() || !url.startsWith("http")) null else "- $title\n  $snippet\n  $url"
    }.joinToString("\n")
}

sealed class AiChatToken {
    data class Chunk(val text: String) : AiChatToken()
    data class Done(val fullText: String, val anime: AiChatAnimeCard? = null) : AiChatToken()
}
