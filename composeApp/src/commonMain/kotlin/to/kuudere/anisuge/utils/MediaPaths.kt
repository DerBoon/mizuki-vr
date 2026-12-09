package com.r3ap3redit.anisurgex.utils

/**
 * Normalizes local filesystem paths and builds `file://` URIs that work on Windows and Unix.
 */
object MediaPaths {
    fun normalizeSeparators(path: String): String = path.replace('\\', '/')

    /**
     * File name component of a local path or content URI.
     * Handles Windows backslashes — [String.substringAfterLast] on `'/'` alone keeps the full path
     * on Windows (`C:\…\file.mkv`), which then breaks publish dest paths under the download root.
     */
    fun fileName(path: String): String {
        val n = normalizeSeparators(path.trim())
        // content://…/displayName or plain path
        return n.substringAfterLast('/').ifBlank { n }
    }

    /** Safe single-segment file name for writing under the download root (Windows-illegal chars stripped). */
    fun sanitizeDownloadFileName(name: String, fallback: String = "file"): String {
        val base = fileName(name)
            .replace(Regex("[\\\\/:*?\"<>|]"), "_")
            .trim()
            .trimEnd('.')
        return base.ifBlank { fallback }
    }

    /** RFC 8089-style file URI (`file:///C:/…` on Windows, `file:///home/…` on Unix). */
    fun toFileUri(path: String): String {
        val n = normalizeSeparators(path.trim())
        return when {
            n.matches(Regex("^[A-Za-z]:/.*")) -> "file:///" + encodeUriPath(n)
            n.startsWith("/") -> "file://" + encodeUriPath(n)
            else -> "file://" + encodeUriPath(n)
        }
    }

    /**
     * Percent-encode a filesystem path for use in a `file://` URI (RFC 3986 pchar + '/').
     * Without this, spaces / non-ASCII characters (e.g. "My Subs", "アニメ.srt") produce
     * URIs that `java.net.URI` rejects — external subtitle picks then fail silently.
     */
    private fun encodeUriPath(path: String): String {
        val safe = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-._~:/"
        val sb = StringBuilder(path.length + 16)
        for (ch in path) {
            if (safe.indexOf(ch) >= 0) {
                sb.append(ch)
            } else {
                ch.toString().toByteArray(Charsets.UTF_8).forEach { b ->
                    sb.append('%')
                        .append(((b.toInt() and 0xFF) or 0x100).toString(16).substring(1).uppercase())
                }
            }
        }
        return sb.toString()
    }

    fun isAbsoluteLocalPath(path: String): Boolean {
        val n = normalizeSeparators(path)
        return n.startsWith("/") || n.matches(Regex("^[A-Za-z]:/.*"))
    }
}
