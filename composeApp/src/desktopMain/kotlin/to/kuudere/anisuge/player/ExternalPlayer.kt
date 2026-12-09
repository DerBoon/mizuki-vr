package com.r3ap3redit.anisurgex.player

import java.io.File
import java.net.URI
import java.util.concurrent.TimeUnit

actual object ExternalPlayer {
    actual fun supportedApps(): List<ExternalPlayerApp> {
        val os = System.getProperty("os.name").orEmpty().lowercase()
        val apps = buildList {
            add("VLC" to "vlc")
            add("mpv" to "mpv")
            if ("mac" in os) add("IINA" to "IINA")
        }
        return apps.map { (name, id) ->
            ExternalPlayerApp(name = name, id = id, installed = resolveExecutable(id) != null)
        }
    }

    actual fun playbackEnded() {}

    actual fun open(request: ExternalPlayRequest): Boolean {
        for (id in desktopPlayerCandidates(request)) {
            val executable = resolveExecutable(id) ?: continue
            val command = desktopPlayerCommand(id, executable, request) ?: continue
            if (tryStart(command, waitForExit = id == "iina")) return true
        }
        if (!request.allowFallback) return false
        val target = desktopMediaTarget(request)
        val os = System.getProperty("os.name").orEmpty().lowercase()
        val fallback = when {
            "win" in os -> listOf("rundll32.exe", "url.dll,FileProtocolHandler", target)
            "mac" in os -> listOf("/usr/bin/open", target)
            else -> listOf("xdg-open", target)
        }
        return tryStart(fallback)
    }

    private fun resolveExecutable(id: String): String? {
        val normalizedId = id.lowercase()
        if (normalizedId !in listOf("mpv", "vlc", "iina")) return null
        val os = System.getProperty("os.name").orEmpty().lowercase()
        val home = System.getProperty("user.home").orEmpty()
        fun usable(path: String): Boolean {
            val file = File(path)
            return file.isFile && ("win" in os || file.canExecute())
        }
        desktopPlayerPaths(normalizedId, os, home).firstOrNull(::usable)?.let { return it }
        if (normalizedId == "iina") return null
        val name = if ("win" in os) "$normalizedId.exe" else normalizedId
        return System.getenv("PATH").orEmpty().split(File.pathSeparatorChar)
            .asSequence()
            .filter { it.isNotBlank() }
            .map { File(it.trim('"'), name).absolutePath }
            .firstOrNull(::usable)
    }

    private fun tryStart(command: List<String>, waitForExit: Boolean = false): Boolean {
        return try {
            val process = ProcessBuilder(command)
                .directory(File(System.getProperty("user.home")))
                .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                .redirectError(ProcessBuilder.Redirect.DISCARD)
                .start()
            // iina-cli exits after launching IINA; success does not confirm media playback.
            val exited = process.waitFor(if (waitForExit) 2_000L else 250L, TimeUnit.MILLISECONDS)
            if (exited) process.exitValue() == 0 else !waitForExit
        } catch (e: Exception) {
            println("[ExternalPlayer] ${command.firstOrNull()} failed: ${e.message}")
            false
        }
    }
}

internal fun desktopPlayerCandidates(request: ExternalPlayRequest): List<String> {
    val preferred = request.preferredAppId?.trim()?.lowercase()
    if (!request.allowFallback) {
        return listOfNotNull(preferred?.takeIf { it in listOf("mpv", "vlc", "iina") })
    }
    return when (preferred) {
        null, "" -> emptyList()
        "vlc" -> listOf("vlc", "mpv")
        "iina" -> listOf("iina", "mpv", "vlc")
        else -> listOf("mpv", "vlc")
    }
}

internal fun desktopPlayerCommand(id: String, executable: String, request: ExternalPlayRequest): List<String>? {
    val target = desktopMediaTarget(request)
    val position = request.startPositionMs.coerceAtLeast(0)
    val seconds = "${position / 1000}.${(position % 1000).toString().padStart(3, '0')}"
    val subtitle = request.subtitlePaths.firstOrNull()?.first
    return when (id.lowercase()) {
        "mpv" -> buildList {
            add(executable)
            add("--force-window=yes")
            add("--start=$seconds")
            subtitle?.let { add("--sub-file=$it") }
            request.headers?.forEach { (name, value) ->
                // Append treats commas as part of this header, not as list separators.
                add("--http-header-fields-append=$name: $value")
            }
            add("--")
            add(target)
        }
        "vlc" -> buildList {
            add(executable)
            add("--start-time=$seconds")
            subtitle?.let { add("--sub-file=$it") }
            request.headers?.forEach { (name, value) ->
                when {
                    name.equals("Referer", ignoreCase = true) -> add("--http-referrer=$value")
                    name.equals("User-Agent", ignoreCase = true) -> add("--http-user-agent=$value")
                }
            }
            add("--")
            add(target)
        }
        "iina" -> buildList {
            add(executable)
            add("--no-stdin")
            add("--mpv-start=$seconds")
            // IINA sets libmpv properties, not CLI-only aliases such as sub-file or -append.
            subtitle?.let { add("--mpv-sub-files=${it.replace(":", "\\:")}") }
            request.headers?.takeIf { it.isNotEmpty() }?.let { headers ->
                val fields = headers.entries.joinToString(",") { (name, value) ->
                    "$name: $value".replace(",", "\\,")
                }
                add("--mpv-http-header-fields=$fields")
            }
            // IINA's -- introduces raw mpv options rather than ending option parsing.
            add(target)
        }
        else -> null
    }
}

internal fun desktopPlayerPaths(id: String, os: String, home: String): List<String> = when {
    id == "vlc" && "win" in os -> listOf(
        "C:\\Program Files\\VideoLAN\\VLC\\vlc.exe",
        "C:\\Program Files (x86)\\VideoLAN\\VLC\\vlc.exe",
    )
    id == "mpv" && "win" in os -> listOf(
        "C:\\Program Files\\mpv\\mpv.exe",
        "$home\\AppData\\Local\\Programs\\mpv\\mpv.exe",
    )
    id == "vlc" && "mac" in os -> listOf("/Applications/VLC.app/Contents/MacOS/VLC")
    id == "iina" && "mac" in os -> listOf("/Applications/IINA.app/Contents/MacOS/iina-cli")
    id == "mpv" && "mac" in os -> listOf("/opt/homebrew/bin/mpv", "/usr/local/bin/mpv")
    else -> emptyList()
}

private fun desktopMediaTarget(request: ExternalPlayRequest): String =
    // java.io.File.toURI() produces "file:/path" (single slash), not only "file:///path".
    if (request.url.startsWith("file:", ignoreCase = true)) {
        runCatching { File(URI(request.url)).path }.getOrElse { request.url.removePrefix("file://").removePrefix("file:") }
    } else request.url
