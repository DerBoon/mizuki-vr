package com.r3ap3redit.anisurgex.platform

import java.nio.file.Files
import java.nio.file.Path

internal object DesktopResidentMemory {
    val supported: Boolean = System.getProperty("os.name").orEmpty().lowercase().contains("linux")

    fun readBytes(): Long? {
        if (!supported) return null
        return try {
            Files.newBufferedReader(Path.of("/proc/self/status")).use { reader ->
                parseStatus(reader.readText())
            }
        } catch (_: Exception) {
            null
        }
    }

    internal fun parseStatus(status: String): Long? {
        val fields = status.lineSequence().firstOrNull { it.startsWith("VmRSS:") }
            ?.trim()?.split(Regex("\\s+")) ?: return null
        if (fields.size != 3 || fields[2] != "kB") return null
        val kib = fields[1].toLongOrNull() ?: return null
        if (kib <= 0 || kib > Long.MAX_VALUE / 1024) return null
        return kib * 1024
    }
}
