package com.r3ap3redit.anisurgex.extensions

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

/** Official public catalog. */
object AsxOfficial {
    const val INDEX_URL =
        "https://raw.githubusercontent.com/Anisurge/extensions/main/index.json"
    const val REPO_NAME = "Anisurge Official"
    const val SCHEMA_VERSION = 1
}

@Serializable
data class AsxIndex(
    val schemaVersion: Int = 1,
    val name: String = "Anisurge Extensions",
    val engine: String = "ANISURGE",
    val homepage: String? = null,
    val extensions: List<AsxIndexEntry> = emptyList(),
)

@Serializable
data class AsxIndexEntry(
    val id: String,
    val name: String,
    val version: String = "",
    val versionCode: Int = 0,
    val language: String = "all",
    val nsfw: Boolean = false,
    val description: String? = null,
    val author: String? = null,
    val iconUrl: String? = null,
    val downloadUrl: String,
    val minAppVersionCode: Int? = null,
)

/**
 * Parsed `.asx` pack. Pipeline steps stay as loose [JsonObject]s so new step
 * fields don't break older app builds (`ignoreUnknownKeys` at call site).
 */
data class AsxPack(
    val schemaVersion: Int,
    val id: String,
    val name: String,
    val version: String,
    val versionCode: Int,
    val language: String = "all",
    val nsfw: Boolean = false,
    val description: String? = null,
    val author: String? = null,
    val homepage: String? = null,
    val iconUrl: String? = null,
    val minAppVersionCode: Int? = null,
    val defaultHeaders: Map<String, String> = emptyMap(),
    val resolveSteps: List<JsonObject> = emptyList(),
    val rawJson: String = "",
)

data class AsxResolveContext(
    val anilistId: Int = 0,
    val malId: Int = 0,
    val episode: Int = 0,
    val lang: String = "sub",
    val title: String = "",
)

data class AsxResolveResult(
    val videos: List<ExtensionVideo>,
    val introStart: Double? = null,
    val introEnd: Double? = null,
    val outroStart: Double? = null,
    val outroEnd: Double? = null,
)

/** Mutable pipeline variable bag (strings + JSON). */
class AsxVars {
    private val strings = linkedMapOf<String, String>()
    private val json = linkedMapOf<String, JsonElement>()

    fun setString(key: String, value: String) {
        strings[key] = value
        json.remove(key)
    }

    fun setJson(key: String, value: JsonElement) {
        json[key] = value
        strings.remove(key)
    }

    fun getString(key: String): String? = strings[key]
        ?: json[key]?.let { el ->
            when (el) {
                is kotlinx.serialization.json.JsonPrimitive -> el.content
                else -> el.toString()
            }
        }

    fun getJson(key: String): JsonElement? = json[key]

    fun hasNonEmpty(key: String): Boolean {
        val s = getString(key)
        if (!s.isNullOrBlank()) return true
        return json[key] != null
    }

    fun seed(ctx: AsxResolveContext) {
        setString("anilistId", ctx.anilistId.toString())
        setString("malId", ctx.malId.toString())
        setString("episode", ctx.episode.toString())
        setString("lang", ctx.lang)
        setString("title", ctx.title)
    }
}
