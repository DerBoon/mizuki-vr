package com.r3ap3redit.anisurgex.extensions

/**
 * Installed `.asx` packs on disk under `{extensionsRoot}/anisurge/{id}/extension.asx`.
 */
object AsxPackStore {
    fun packPath(id: String): String {
        val safe = id.replace(Regex("[^A-Za-z0-9._-]"), "_")
        return ExtensionPlatformFiles.join(ExtensionPlatformFiles.rootDir(), "anisurge", safe, "extension.asx")
    }

    fun metaPath(id: String): String {
        val safe = id.replace(Regex("[^A-Za-z0-9._-]"), "_")
        return ExtensionPlatformFiles.join(ExtensionPlatformFiles.rootDir(), "anisurge", safe, "meta.json")
    }

    fun listInstalledIds(): List<String> {
        val dir = ExtensionPlatformFiles.join(ExtensionPlatformFiles.rootDir(), "anisurge")
        return ExtensionPlatformFiles.listDirs(dir).mapNotNull { name ->
            val path = packPath(name)
            if (ExtensionPlatformFiles.exists(path)) name else null
        }
    }

    fun readPack(id: String): AsxPack? {
        val raw = ExtensionPlatformFiles.readText(packPath(id)) ?: return null
        return runCatching { AsxPackParser.parsePack(raw) }.getOrNull()
    }

    fun writePack(pack: AsxPack) {
        val path = packPath(pack.id)
        ExtensionPlatformFiles.ensureParentDirs(path)
        ExtensionPlatformFiles.writeText(path, pack.rawJson.ifBlank {
            // Fallback minimal re-encode is not available; require raw.
            error("Pack rawJson is empty")
        })
        val meta = """{"id":"${pack.id}","version":"${pack.version}","versionCode":${pack.versionCode}}"""
        val metaP = metaPath(pack.id)
        ExtensionPlatformFiles.ensureParentDirs(metaP)
        ExtensionPlatformFiles.writeText(metaP, meta)
    }

    fun deletePack(id: String) {
        ExtensionPlatformFiles.delete(packPath(id))
        ExtensionPlatformFiles.delete(metaPath(id))
        val dir = ExtensionPlatformFiles.join(ExtensionPlatformFiles.rootDir(), "anisurge", id.replace(Regex("[^A-Za-z0-9._-]"), "_"))
        ExtensionPlatformFiles.deleteDir(dir)
    }

    fun loadInstalledSources(): List<ExtensionSource> =
        listInstalledIds().mapNotNull { id ->
            val pack = readPack(id) ?: return@mapNotNull null
            AsxPackParser.toExtensionSource(pack).copy(
                installed = true,
                installedPath = packPath(id),
            )
        }
}
