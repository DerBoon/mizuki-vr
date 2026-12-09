package com.r3ap3redit.anisurgex.utils

import com.r3ap3redit.anisurgex.data.models.FontData
import com.r3ap3redit.anisurgex.platform.androidAppContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.withContext
import java.io.File
import java.net.URL

actual suspend fun downloadFontsAndGetDir(fonts: List<FontData>, onProgress: ((String) -> Unit)?): String? = withContext(Dispatchers.IO) {
    try {
        if (fonts.isEmpty()) return@withContext null
        // Same dir the player bootstraps with system CJK/serif so API fonts merge in place.
        val fontsDir = runCatching {
            File(androidAppContext.filesDir, "sub-fonts").apply { mkdirs() }
        }.getOrElse {
            val tmp = System.getProperty("java.io.tmpdir") ?: return@withContext null
            File("$tmp/sub-fonts").apply { mkdirs() }
        }

        fonts.map { font ->
            async {
                val urlStr = font.url ?: return@async
                val name = font.name ?: return@async

                var extension = ".ttf"
                try {
                    val path = URL(urlStr).path
                    if (path.contains(".")) {
                        extension = path.substring(path.lastIndexOf("."))
                    }
                } catch (_: Exception) {}

                val finalName = if (name.endsWith(extension, ignoreCase = true)) name else name + extension
                val fontFile = File(fontsDir, finalName)

                if (!fontFile.exists() || fontFile.length() == 0L) {
                    try {
                        val conn = URL(urlStr).openConnection()
                        conn.setRequestProperty("User-Agent", "Mozilla/5.0")
                        conn.connectTimeout = 8000
                        conn.readTimeout = 15000
                        conn.getInputStream().use { input ->
                            fontFile.outputStream().use { output ->
                                input.copyTo(output)
                            }
                        }
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }
            }
        }.awaitAll()

        fontsDir.absolutePath
    } catch (e: Exception) {
        null
    }
}
