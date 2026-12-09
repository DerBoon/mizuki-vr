package com.r3ap3redit.anisurgex.extensions

import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsText
import io.ktor.http.isSuccess
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * Executes declarative `.asx` pipeline steps (v1).
 */
class AsxPipelineRunner(
    private val httpClient: HttpClient,
) {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    suspend fun resolve(pack: AsxPack, ctx: AsxResolveContext): AsxResolveResult {
        val vars = AsxVars().also { it.seed(ctx) }
        val result = runSteps(pack.resolveSteps, pack.defaultHeaders, vars)
            ?: error("${pack.name}: pipeline produced no videos")
        return result
    }

    private suspend fun runSteps(
        steps: List<JsonObject>,
        defaultHeaders: Map<String, String>,
        vars: AsxVars,
    ): AsxResolveResult? {
        var result: AsxResolveResult? = null
        for (step in steps) {
            val name = step.string("step") ?: error("Pipeline step missing \"step\"")
            val optional = step.bool("optional") == true
            try {
                when (name) {
                    "http.get" -> stepHttpGet(step, defaultHeaders, vars)
                    "extract.regex" -> stepExtractRegex(step, vars)
                    "json.parse" -> stepJsonParse(step, vars)
                    "json.get" -> stepJsonGet(step, vars)
                    "map.videos" -> {
                        result = stepMapVideos(step, defaultHeaders, vars)
                    }
                    "try" -> {
                        val branchResult = stepTry(step, defaultHeaders, vars)
                        if (branchResult != null) result = branchResult
                    }
                    else -> error("Unknown pipeline step \"$name\"")
                }
            } catch (e: Exception) {
                if (optional) {
                    println("[AsxPipeline] optional step $name failed: ${e.message}")
                } else {
                    throw e
                }
            }
        }
        return result
    }

    private suspend fun stepTry(
        step: JsonObject,
        defaultHeaders: Map<String, String>,
        vars: AsxVars,
    ): AsxResolveResult? {
        val branches = step["branches"] as? JsonArray
            ?: error("try step requires branches array")
        var lastError: Exception? = null
        for (branchEl in branches) {
            val branch = branchEl as? JsonObject ?: continue
            if (!evaluateWhen(branch["when"], vars)) continue
            val steps = (branch["steps"] as? JsonArray)
                ?.mapNotNull { it as? JsonObject }
                .orEmpty()
            if (steps.isEmpty()) continue
            try {
                val r = runSteps(steps, defaultHeaders, vars)
                // Branch succeeds if no throw — even without map.videos (later steps continue).
                if (r != null) return r
                // Side-effect-only branch (e.g. set embedHtml) — treat as success and stop trying.
                return null
            } catch (e: Exception) {
                lastError = e
                println("[AsxPipeline] try branch failed: ${e.message}")
            }
        }
        // If all branches failed with errors and none set expected vars, rethrow last.
        // For Anokoto-style try that only fetches HTML, success is "no throw".
        if (lastError != null && !vars.hasNonEmpty("embedHtml")) {
            throw lastError
        }
        return null
    }

    private fun evaluateWhen(whenEl: JsonElement?, vars: AsxVars): Boolean {
        if (whenEl == null || whenEl is JsonNull) return true
        val o = whenEl as? JsonObject ?: return true
        val varName = o.string("var") ?: return true
        val op = o.string("op") ?: "exists"
        val raw = vars.getString(varName).orEmpty()
        return when (op) {
            "exists" -> raw.isNotBlank()
            "gt" -> {
                val value = o.int("value") ?: 0
                (raw.toIntOrNull() ?: 0) > value
            }
            "eq" -> {
                val value = o.string("value") ?: o["value"]?.toString().orEmpty()
                raw == value
            }
            else -> true
        }
    }

    private suspend fun stepHttpGet(
        step: JsonObject,
        defaultHeaders: Map<String, String>,
        vars: AsxVars,
    ) {
        val url = expand(step.string("url") ?: error("http.get missing url"), vars)
        require(url.startsWith("http://") || url.startsWith("https://")) {
            "http.get url must be http(s): $url"
        }
        val saveAs = step.string("saveAs") ?: error("http.get missing saveAs")
        val stepHeaders = step["headers"]?.jsonObject
            ?.mapNotNull { (k, v) ->
                val s = (v as? JsonPrimitive)?.contentOrNull ?: return@mapNotNull null
                k to expand(s, vars)
            }
            ?.toMap()
            .orEmpty()
        val headers = defaultHeaders + stepHeaders
        val body = fetchText(url, headers)
            ?: error("http.get failed for ${url.takeLast(64)}")
        vars.setString(saveAs, body)
    }

    private fun stepExtractRegex(step: JsonObject, vars: AsxVars) {
        val onlyIfMissing = step.string("onlyIfMissing")
        if (!onlyIfMissing.isNullOrBlank() && vars.hasNonEmpty(onlyIfMissing)) return

        val from = step.string("from") ?: error("extract.regex missing from")
        val pattern = step.string("pattern") ?: error("extract.regex missing pattern")
        val group = step.int("group") ?: 1
        val saveAs = step.string("saveAs") ?: error("extract.regex missing saveAs")
        val text = vars.getString(from) ?: error("extract.regex: variable \"$from\" missing")
        val regex = Regex(pattern)
        val match = regex.find(text) ?: error("extract.regex: no match for /$pattern/")
        val value = match.groupValues.getOrNull(group)
            ?: error("extract.regex: capture group $group missing")
        vars.setString(saveAs, value)
    }

    private fun stepJsonParse(step: JsonObject, vars: AsxVars) {
        val from = step.string("from") ?: error("json.parse missing from")
        val saveAs = step.string("saveAs") ?: error("json.parse missing saveAs")
        val text = vars.getString(from) ?: error("json.parse: variable \"$from\" missing")
        val el = json.parseToJsonElement(text)
        vars.setJson(saveAs, el)
    }

    private fun stepJsonGet(step: JsonObject, vars: AsxVars) {
        val from = step.string("from") ?: error("json.get missing from")
        val path = step.string("path") ?: error("json.get missing path")
        val saveAs = step.string("saveAs") ?: error("json.get missing saveAs")
        val root = vars.getJson(from) ?: error("json.get: variable \"$from\" missing")
        val value = resolvePath(root, path) ?: error("json.get: path \"$path\" not found")
        when (value) {
            is JsonPrimitive -> vars.setString(saveAs, value.content)
            else -> vars.setJson(saveAs, value)
        }
    }

    private fun stepMapVideos(
        step: JsonObject,
        defaultHeaders: Map<String, String>,
        vars: AsxVars,
    ): AsxResolveResult {
        val fileTemplate = step.string("file") ?: error("map.videos missing file")
        val file = expand(fileTemplate, vars).trim()
        require(file.isNotBlank() && file != "null") { "map.videos: empty file URL" }
        val quality = expand(step.string("quality") ?: "Auto", vars)
        val stepHeaders = step["headers"]?.jsonObject
            ?.mapNotNull { (k, v) ->
                val s = (v as? JsonPrimitive)?.contentOrNull ?: return@mapNotNull null
                k to expand(s, vars)
            }
            ?.toMap()
            .orEmpty()
        val headers = defaultHeaders + stepHeaders

        val subs = mutableListOf<ExtensionSubtitle>()
        val subSpec = step["subtitles"] as? JsonObject
        if (subSpec != null) {
            val fromPath = subSpec.string("from") ?: ""
            val urlKey = subSpec.string("urlKey") ?: "file"
            val labelKey = subSpec.string("labelKey") ?: "label"
            val arr = resolvePathFromVars(fromPath, vars) as? JsonArray
            arr?.forEach { item ->
                val o = item as? JsonObject ?: return@forEach
                val url = o.string(urlKey)?.takeIf { it.isNotBlank() } ?: return@forEach
                val label = o.string(labelKey)?.takeIf { it.isNotBlank() } ?: "Unknown"
                subs += ExtensionSubtitle(url = url, label = label)
            }
        }

        var introStart: Double? = null
        var introEnd: Double? = null
        var outroStart: Double? = null
        var outroEnd: Double? = null
        step.string("intro")?.let { path ->
            val o = resolvePathFromVars(path, vars) as? JsonObject
            introStart = o?.double("start")
            introEnd = o?.double("end")
        }
        step.string("outro")?.let { path ->
            val o = resolvePathFromVars(path, vars) as? JsonObject
            outroStart = o?.double("start")
            outroEnd = o?.double("end")
        }

        val video = ExtensionVideo(
            url = file,
            quality = quality,
            headers = headers,
            subtitles = subs,
        )
        return AsxResolveResult(
            videos = listOf(video),
            introStart = introStart,
            introEnd = introEnd,
            outroStart = outroStart,
            outroEnd = outroEnd,
        )
    }

    private fun expand(template: String, vars: AsxVars): String {
        var out = template
        val re = Regex("\\{\\{([^}]+)\\}\\}")
        re.findAll(template).forEach { match ->
            val path = match.groupValues[1].trim()
            val replacement = resolvePathFromVars(path, vars)?.let { el ->
                when (el) {
                    is JsonPrimitive -> el.content
                    else -> el.toString()
                }
            } ?: vars.getString(path).orEmpty()
            out = out.replace(match.value, replacement)
        }
        return out
    }

    private fun resolvePathFromVars(path: String, vars: AsxVars): JsonElement? {
        if (path.isBlank()) return null
        val parts = path.split('.')
        val head = parts.first()
        val rest = parts.drop(1)
        val root: JsonElement = vars.getJson(head)
            ?: vars.getString(head)?.let { JsonPrimitive(it) }
            ?: return null
        if (rest.isEmpty()) return root
        return resolvePath(root, rest.joinToString("."))
    }

    private fun resolvePath(root: JsonElement, path: String): JsonElement? {
        if (path.isBlank()) return root
        var current: JsonElement = root
        for (part in path.split('.')) {
            current = when (current) {
                is JsonObject -> current[part] ?: return null
                is JsonArray -> {
                    val idx = part.toIntOrNull() ?: return null
                    current.getOrNull(idx) ?: return null
                }
                else -> return null
            }
        }
        return current
    }

    private suspend fun fetchText(url: String, headers: Map<String, String>): String? = try {
        val response = httpClient.get(url) {
            headers.forEach { (k, v) -> header(k, v) }
        }
        if (!response.status.isSuccess()) {
            println("[AsxPipeline] HTTP ${response.status} for ${url.takeLast(64)}")
            null
        } else {
            response.bodyAsText()
        }
    } catch (e: Exception) {
        println("[AsxPipeline] fetch error: ${e.message}")
        null
    }

    private fun JsonObject.string(key: String): String? =
        (this[key] as? JsonPrimitive)?.contentOrNull

    private fun JsonObject.int(key: String): Int? =
        (this[key] as? JsonPrimitive)?.intOrNull
            ?: (this[key] as? JsonPrimitive)?.contentOrNull?.toIntOrNull()

    private fun JsonObject.bool(key: String): Boolean? =
        (this[key] as? JsonPrimitive)?.booleanOrNull

    private fun JsonObject.double(key: String): Double? =
        (this[key] as? JsonPrimitive)?.doubleOrNull
            ?: (this[key] as? JsonPrimitive)?.contentOrNull?.toDoubleOrNull()
}
