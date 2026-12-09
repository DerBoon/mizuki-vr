package com.r3ap3redit.anisurgex.utils

import android.content.Context
import android.system.Os
import android.util.Log
import java.io.File

/**
 * Prepares a local directory of subtitle fonts for libass/mpv.
 *
 * Android mpv with `sub-font-provider=none` only sees fonts on [sub-fonts-dir].
 * Flix packs multi-language ASS (Arabic, Thai, CJK, Latin). Roboto alone → boxes for
 * Arabic (adb: Glyph 0x627 not found). We install:
 * - Roboto (Latin / default Style)
 * - Noto Naskh Arabic
 * - Noto Sans Thai (when present)
 * - Noto Sans CJK as subfont.ttf fallback for CJK signs
 */
object SubtitleFontsBootstrap {
    private const val TAG = "SubFonts"
    /** Bump to force re-bootstrap after font strategy changes. */
    private const val MARKER = ".bootstrap_v6"
    private const val FAMILY_FILE = ".primary_family"

    /** Last resolved Latin primary family (usually Roboto). */
    @Volatile
    var primaryFamily: String = AssFontNormalize.DEFAULT_FONT_FAMILY
        private set

    fun ensure(context: Context): String {
        val fontsDir = File(context.filesDir, "sub-fonts").apply { mkdirs() }
        val marker = File(fontsDir, MARKER)
        val familyFile = File(fontsDir, FAMILY_FILE)
        val configDir = context.filesDir
        val subfontFile = File(configDir, "subfont.ttf")
        val primary = File(fontsDir, "Roboto-Regular.ttf")
        val arabic = File(fontsDir, "NotoNaskhArabic-Regular.ttf")

        val needsBootstrap = !marker.exists() ||
            !familyFile.exists() ||
            !subfontFile.exists() ||
            subfontFile.length() == 0L ||
            !primary.exists() ||
            primary.length() < 20_000L ||
            !arabic.exists() ||
            arabic.length() < 20_000L

        if (needsBootstrap) {
            fontsDir.listFiles()?.filter { it.name.startsWith(".bootstrap") }?.forEach { it.delete() }
            placeSystemFonts(fontsDir)
            val family = installPrimaryAndFallback(configDir, fontsDir)
            primaryFamily = family
            runCatching { familyFile.writeText(family) }
            runCatching { marker.writeText(System.currentTimeMillis().toString()) }
            Log.i(
                TAG,
                "bootstrapped fontsDir=${fontsDir.absolutePath} family=$family " +
                    "files=${fontsDir.list()?.joinToString()} " +
                    "subfont=${subfontFile.length()} primary=${primary.length()} " +
                    "arabic=${arabic.length()}",
            )
        } else {
            primaryFamily = familyFile.readText().trim()
                .ifBlank { AssFontNormalize.DEFAULT_FONT_FAMILY }
            // Ensure script fonts still present after partial wipe.
            if (!arabic.exists() || arabic.length() < 20_000L) {
                placeSystemFonts(fontsDir)
                installPrimaryAndFallback(configDir, fontsDir)
            }
        }
        return fontsDir.absolutePath
    }

    fun ensureWithApiDir(context: Context, apiFontsDir: String?): String {
        val base = ensure(context)
        if (apiFontsDir.isNullOrBlank()) return base
        val api = File(apiFontsDir)
        if (!api.isDirectory) return base
        if (api.absolutePath == base) return base
        api.listFiles()?.forEach { src ->
            if (!src.isFile || src.length() == 0L) return@forEach
            val dst = File(base, src.name)
            if (!dst.exists() || dst.length() != src.length()) {
                runCatching { src.copyTo(dst, overwrite = true) }
                    .onFailure { Log.w(TAG, "merge ${src.name}: ${it.message}") }
            }
        }
        return base
    }

    private fun placeSystemFonts(fontsDir: File) {
        val roots = listOf(
            File("/system/fonts"),
            File("/system/product/fonts"),
            File("/product/fonts"),
            File("/system_ext/fonts"),
        )
        // Small TTFs: copy (reliable). Huge CJK: link.
        val copyNames = listOf(
            "Roboto-Regular.ttf",
            "Roboto-Bold.ttf",
            "Roboto-Medium.ttf",
            "Roboto-Italic.ttf",
            "NotoNaskhArabic-Regular.ttf",
            "NotoNaskhArabic-Bold.ttf",
            "NotoNaskhArabicUI-Regular.ttf",
            "NotoSansThai-Regular.ttf",
            "NotoSansThaiUI-Regular.ttf",
            "NotoSansThaiUI-Bold.ttf",
            "NotoSerif-Regular.ttf",
            "NotoSerif-Bold.ttf",
            "DroidSans.ttf",
            "DroidSans-Bold.ttf",
            "DroidSansFallback.ttf",
            "DroidSansFallbackFull.ttf",
        )
        val linkNames = listOf(
            "NotoSansCJK-Regular.ttc",
            "NotoSerifCJK-Regular.ttc",
            "NotoSansSC-Regular.otf",
            "NotoSansJP-Regular.otf",
        )
        fun find(name: String): File? =
            roots.map { File(it, name) }.firstOrNull { it.isFile && it.length() > 0L }

        for (name in copyNames) {
            val src = find(name) ?: continue
            val dst = File(fontsDir, name)
            if (dst.exists() && dst.length() == src.length()) continue
            runCatching {
                src.copyTo(dst, overwrite = true)
                Log.i(TAG, "copied $name (${dst.length()} bytes)")
            }.onFailure { Log.w(TAG, "copy $name failed: ${it.message}") }
        }
        for (name in linkNames) {
            val src = find(name) ?: continue
            val dst = File(fontsDir, name)
            if (dst.exists() && dst.length() > 0L) continue
            if (!linkOrCopy(src, dst)) {
                Log.w(TAG, "failed to place $name")
            }
        }
    }

    /**
     * Install primary dialogue face + script faces + CJK subfont fallback.
     * @return Latin family name for default Style lines.
     */
    private fun installPrimaryAndFallback(configDir: File, fontsDir: File): String {
        val primaryCandidates = listOf(
            Triple(
                "Roboto-Regular.ttf",
                "Roboto",
                listOf(
                    File(fontsDir, "Roboto-Regular.ttf"),
                    File("/system/fonts/Roboto-Regular.ttf"),
                    File("/system/product/fonts/Roboto-Regular.ttf"),
                ),
            ),
            Triple(
                "NotoSerif-Regular.ttf",
                "Noto Serif",
                listOf(
                    File(fontsDir, "NotoSerif-Regular.ttf"),
                    File("/system/fonts/NotoSerif-Regular.ttf"),
                ),
            ),
            Triple(
                "DroidSans.ttf",
                "Droid Sans",
                listOf(
                    File(fontsDir, "DroidSans.ttf"),
                    File("/system/fonts/DroidSans.ttf"),
                ),
            ),
        )

        var family = AssFontNormalize.DEFAULT_FONT_FAMILY
        var placedPrimary: File? = null
        for ((fileName, fam, sources) in primaryCandidates) {
            val src = sources.firstOrNull { it.isFile && it.length() > 20_000L } ?: continue
            val dst = File(fontsDir, fileName)
            runCatching {
                if (!dst.exists() || dst.length() != src.length()) {
                    src.copyTo(dst, overwrite = true)
                }
                family = fam
                placedPrimary = dst
                Log.i(TAG, "primary face=$fam file=${dst.absolutePath} (${dst.length()} bytes)")
                break
            }.onFailure { Log.w(TAG, "primary $fileName failed: ${it.message}") }
        }
        if (placedPrimary == null) {
            Log.e(TAG, "NO primary softsub font found — Latin subs may show boxes")
        }

        // Arabic — required for flix multi-lang (Adobe Arabic / Erai Arabic tracks).
        ensureNamedFace(
            fontsDir,
            fileName = "NotoNaskhArabic-Regular.ttf",
            sources = listOf(
                File("/system/fonts/NotoNaskhArabic-Regular.ttf"),
                File("/system/fonts/NotoNaskhArabicUI-Regular.ttf"),
                File(fontsDir, "NotoNaskhArabic-Regular.ttf"),
            ),
            label = AssFontNormalize.ARABIC_FONT_FAMILY,
        )
        // Thai
        ensureNamedFace(
            fontsDir,
            fileName = "NotoSansThaiUI-Regular.ttf",
            sources = listOf(
                File("/system/fonts/NotoSansThaiUI-Regular.ttf"),
                File("/system/fonts/NotoSansThai-Regular.ttf"),
                File(fontsDir, "NotoSansThaiUI-Regular.ttf"),
            ),
            label = AssFontNormalize.THAI_FONT_FAMILY,
        )

        // subfont.ttf = libass missing-glyph fallback. Prefer CJK (JP signs), then Arabic
        // is handled via Style Fontname = Noto Naskh Arabic (not via this single fallback).
        val subfontFile = File(configDir, "subfont.ttf")
        val cjkSources = listOf(
            File(fontsDir, "NotoSansCJK-Regular.ttc"),
            File(fontsDir, "NotoSerifCJK-Regular.ttc"),
            File("/system/fonts/NotoSansCJK-Regular.ttc"),
            File("/system/fonts/NotoSerifCJK-Regular.ttc"),
            File(fontsDir, "DroidSansFallback.ttf"),
            File("/system/fonts/DroidSansFallback.ttf"),
            File(fontsDir, "NotoNaskhArabic-Regular.ttf"),
            placedPrimary,
            File(fontsDir, "Roboto-Regular.ttf"),
            File("/system/fonts/Roboto-Regular.ttf"),
        )
        val cjk = cjkSources.firstOrNull { it != null && it.isFile && it.length() > 0L }
        if (cjk != null) {
            val need = !subfontFile.exists() ||
                subfontFile.length() == 0L ||
                (subfontFile.length() < 4_000_000L && cjk.length() > 4_000_000L)
            if (need) {
                runCatching {
                    subfontFile.delete()
                    if (!linkOrCopy(cjk, subfontFile)) {
                        cjk.copyTo(subfontFile, overwrite = true)
                    }
                    Log.i(TAG, "subfont.ttf ← ${cjk.absolutePath} (${subfontFile.length()} bytes)")
                }.onFailure { Log.w(TAG, "subfont install failed: ${it.message}") }
            }
        }

        return family
    }

    private fun ensureNamedFace(
        fontsDir: File,
        fileName: String,
        sources: List<File>,
        label: String,
    ) {
        val dst = File(fontsDir, fileName)
        if (dst.isFile && dst.length() > 20_000L) return
        val src = sources.firstOrNull { it.isFile && it.length() > 20_000L } ?: run {
            Log.w(TAG, "no system font for $label ($fileName)")
            return
        }
        runCatching {
            src.copyTo(dst, overwrite = true)
            Log.i(TAG, "script face=$label file=${dst.absolutePath} (${dst.length()} bytes)")
        }.onFailure { Log.w(TAG, "script face $label failed: ${it.message}") }
    }

    private fun linkOrCopy(src: File, dst: File): Boolean {
        dst.parentFile?.mkdirs()
        runCatching {
            if (dst.exists()) dst.delete()
            Os.symlink(src.absolutePath, dst.absolutePath)
            if (dst.exists()) return true
        }
        runCatching {
            if (dst.exists()) dst.delete()
            Os.link(src.absolutePath, dst.absolutePath)
            if (dst.exists()) return true
        }
        return runCatching {
            src.copyTo(dst, overwrite = true)
            dst.exists() && dst.length() > 0L
        }.getOrDefault(false)
    }
}
