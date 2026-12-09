package com.r3ap3redit.anisurgex.data.services

import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.http.isSuccess
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

data class AniZipEpisodeMetadata(
    val title: String? = null,
    val romajiTitle: String? = null,
    val japaneseTitle: String? = null,
    val imageUrl: String? = null,
    val runtimeMinutes: Int? = null,
)

/**
 * Episode thumbnails and anime artwork from [ani.zip](https://api.ani.zip).
 */
class AniZipService(private val httpClient: HttpClient) {

    companion object {
        private const val BASE_URL = "https://api.ani.zip/mappings"
    }

    /**
     * Fetch episode thumbnails for an anime by its AniList ID.
     * Returns a map of episode number (as string) -> thumbnail URL.
     */
    suspend fun getEpisodeThumbnails(anilistId: Int): Map<String, String> {
        return getEpisodeMetadata(anilistId).mapNotNull { (number, metadata) ->
            metadata.imageUrl?.let { number to it }
        }.toMap()
    }

    /**
     * AniZip returns localized titles in the same episode object as its artwork. Reusing that
     * payload fills gaps left by catalog providers without another request in the watch screen.
     */
    suspend fun getEpisodeMetadata(anilistId: Int): Map<String, AniZipEpisodeMetadata> {
        return try {
            val response = httpClient.get("$BASE_URL?anilist_id=$anilistId")
            if (!response.status.isSuccess()) return emptyMap()
            val body = response.bodyAsText()
            val parsed = Json.parseToJsonElement(body).jsonObject
            val episodes = parsed["episodes"]?.jsonObject ?: return emptyMap()
            episodes.entries.mapNotNull { (key, value) ->
                // The payload also contains specials keyed as S1/O1; the player list is numeric.
                if (key.toIntOrNull() == null) return@mapNotNull null
                val ep = value.jsonObject
                val titles = ep["title"]?.jsonObject
                val metadata = AniZipEpisodeMetadata(
                    title = titles?.get("en")?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() },
                    romajiTitle = titles?.get("x-jat")?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() },
                    japaneseTitle = titles?.get("ja")?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() },
                    imageUrl = ep["image"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() },
                    runtimeMinutes = (
                        ep["runtime"]?.jsonPrimitive?.intOrNull
                            ?: ep["length"]?.jsonPrimitive?.intOrNull
                        )?.takeIf { it > 0 },
                )
                key to metadata
            }.toMap()
        } catch (e: Exception) {
            println("[AniZip] Failed to fetch episode metadata for anilist=$anilistId: ${e.message}")
            emptyMap()
        }
    }

    /**
     * Fetch anime-level artwork (banner, poster, fanart) from ani.zip.
     */
    suspend fun getAnimeArtwork(anilistId: Int): Map<String, String> {
        return try {
            val response = httpClient.get("$BASE_URL?anilist_id=$anilistId")
            if (!response.status.isSuccess()) return emptyMap()
            val body = response.bodyAsText()
            val parsed = Json.parseToJsonElement(body).jsonObject
            val images = parsed["images"]?.jsonObject ?: return emptyMap()
            val entries = images["entries"]?.jsonObject ?: return emptyMap()
            entries.entries.mapNotNull { (key, value) ->
                val obj = value.jsonObject
                val url = obj["url"]?.jsonPrimitive?.content
                val coverType = obj["coverType"]?.jsonPrimitive?.content
                if (url.isNullOrBlank() || coverType.isNullOrBlank()) null else coverType to url
            }.toMap()
        } catch (e: Exception) {
            println("[AniZip] Failed to fetch artwork for anilist=$anilistId: ${e.message}")
            emptyMap()
        }
    }
}
