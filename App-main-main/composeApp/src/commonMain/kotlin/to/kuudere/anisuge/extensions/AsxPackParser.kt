package com.r3ap3redit.anisurgex.extensions

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

object AsxPackParser {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }
    private val idRegex = Regex("^[a-z0-9-]+$")

    fun parsePack(raw: String): AsxPack {
        val root = json.parseToJsonElement(raw).jsonObject
        val schemaVersion = root.int("schemaVersion")
            ?: error("Invalid .asx: missing schemaVersion")
        require(schemaVersion == AsxOfficial.SCHEMA_VERSION) {
            "Unsupported .asx schemaVersion $schemaVersion (need ${AsxOfficial.SCHEMA_VERSION})"
        }
        val id = root.string("id")?.trim().orEmpty()
        require(id.isNotEmpty() && idRegex.matches(id)) {
            "Invalid .asx id (use [a-z0-9-]+)"
        }
        val name = root.string("name")?.trim().orEmpty()
        require(name.isNotEmpty()) { "Invalid .asx: missing name" }
        val version = root.string("version")?.trim().orEmpty()
        require(version.isNotEmpty()) { "Invalid .asx: missing version" }
        val versionCode = root.int("versionCode")
            ?: error("Invalid .asx: missing versionCode")
        require(versionCode >= 1) { "Invalid .asx: versionCode must be >= 1" }

        val defaults = root["defaults"]?.jsonObject
        val defaultHeaders = defaults?.get("headers")?.jsonObject
            ?.mapNotNull { (k, v) ->
                val s = (v as? JsonPrimitive)?.contentOrNull ?: return@mapNotNull null
                k to s
            }
            ?.toMap()
            .orEmpty()

        val pipeline = root["pipeline"]?.jsonObject
            ?: error("Invalid .asx: missing pipeline")
        val resolve = pipeline["resolve"]?.jsonArray
            ?: error("Invalid .asx: missing pipeline.resolve")
        require(resolve.isNotEmpty()) { "Invalid .asx: pipeline.resolve is empty" }
        val steps = resolve.mapNotNull { it as? JsonObject }
        require(steps.isNotEmpty()) { "Invalid .asx: no resolve steps" }

        return AsxPack(
            schemaVersion = schemaVersion,
            id = id,
            name = name,
            version = version,
            versionCode = versionCode,
            language = root.string("language") ?: "all",
            nsfw = root.bool("nsfw") ?: false,
            description = root.string("description"),
            author = root.string("author"),
            homepage = root.string("homepage"),
            iconUrl = root.string("iconUrl"),
            minAppVersionCode = root.int("minAppVersionCode"),
            defaultHeaders = defaultHeaders,
            resolveSteps = steps,
            rawJson = raw,
        )
    }

    fun parseIndex(raw: String): AsxIndex {
        val root = json.parseToJsonElement(raw).jsonObject
        val schemaVersion = root.int("schemaVersion") ?: 1
        val name = root.string("name") ?: "Anisurge Extensions"
        val engine = root.string("engine") ?: "ANISURGE"
        val homepage = root.string("homepage")
        val arr = root["extensions"] as? JsonArray ?: JsonArray(emptyList())
        val extensions = arr.mapNotNull { el ->
            val o = el as? JsonObject ?: return@mapNotNull null
            val id = o.string("id")?.trim().orEmpty()
            val downloadUrl = o.string("downloadUrl")?.trim().orEmpty()
            if (id.isEmpty() || downloadUrl.isEmpty()) return@mapNotNull null
            AsxIndexEntry(
                id = id,
                name = o.string("name") ?: id,
                version = o.string("version") ?: "",
                versionCode = o.int("versionCode") ?: 0,
                language = o.string("language") ?: "all",
                nsfw = o.bool("nsfw") ?: false,
                description = o.string("description"),
                author = o.string("author"),
                iconUrl = o.string("iconUrl"),
                downloadUrl = downloadUrl,
                minAppVersionCode = o.int("minAppVersionCode"),
            )
        }
        return AsxIndex(
            schemaVersion = schemaVersion,
            name = name,
            engine = engine,
            homepage = homepage,
            extensions = extensions,
        )
    }

    fun toExtensionSource(pack: AsxPack, downloadUrl: String? = null, repositoryUrl: String = ""): ExtensionSource =
        ExtensionSource(
            id = pack.id,
            name = pack.name,
            engine = ExtensionEngine.ANISURGE,
            language = pack.language,
            version = pack.version,
            latestVersion = pack.version,
            versionCode = pack.versionCode,
            latestVersionCode = pack.versionCode,
            iconUrl = pack.iconUrl,
            downloadUrl = downloadUrl,
            repositoryUrl = repositoryUrl,
            runtimeId = pack.id,
            pkgName = "asx.${pack.id}",
            isAnime = true,
            installed = true,
            hasUpdate = false,
            isNsfw = pack.nsfw,
        )

    fun toExtensionSource(entry: AsxIndexEntry, repositoryUrl: String): ExtensionSource =
        ExtensionSource(
            id = entry.id,
            name = entry.name,
            engine = ExtensionEngine.ANISURGE,
            language = entry.language,
            version = entry.version,
            latestVersion = entry.version,
            versionCode = 0,
            latestVersionCode = entry.versionCode,
            iconUrl = entry.iconUrl,
            downloadUrl = entry.downloadUrl,
            repositoryUrl = repositoryUrl,
            runtimeId = entry.id,
            pkgName = "asx.${entry.id}",
            isAnime = true,
            installed = false,
            hasUpdate = false,
            isNsfw = entry.nsfw,
        )

    private fun JsonObject.string(key: String): String? =
        (this[key] as? JsonPrimitive)?.contentOrNull

    private fun JsonObject.int(key: String): Int? =
        (this[key] as? JsonPrimitive)?.intOrNull
            ?: (this[key] as? JsonPrimitive)?.contentOrNull?.toIntOrNull()

    private fun JsonObject.bool(key: String): Boolean? =
        (this[key] as? JsonPrimitive)?.booleanOrNull
}
