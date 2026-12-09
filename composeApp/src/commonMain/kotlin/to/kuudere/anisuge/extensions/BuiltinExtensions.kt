package com.r3ap3redit.anisurgex.extensions

/**
 * Helpers for known first-party pack ids.
 *
 * **Anokoto** is no longer a built-in always-installed extension — install the
 * official `.asx` pack from [AsxOfficial.INDEX_URL] (repo `Anisurge/extensions`).
 */
object BuiltinExtensions {
    const val ANOKOTO_ID = "anokoto"
    const val ANOKOTO_NAME = "Anokoto"

    /** No always-on device packs; everything installable is ANISURGE / foreign engines. */
    val all: List<ExtensionSource> = emptyList()

    fun isAnokoto(source: ExtensionSource): Boolean =
        source.id.equals(ANOKOTO_ID, ignoreCase = true) ||
            source.runtimeId.equals(ANOKOTO_ID, ignoreCase = true) ||
            source.name.equals(ANOKOTO_NAME, ignoreCase = true)

    fun isAnokotoServerId(serverId: String): Boolean {
        val parsed = parseExtensionServerId(serverId) ?: return false
        return parsed.sourceId.equals(ANOKOTO_ID, ignoreCase = true)
    }
}
