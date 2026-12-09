package com.r3ap3redit.anisurgex.player

data class ExternalPlayerSettings(
    val appId: String = "",
    val useByDefault: Boolean = false,
) {
    fun sanitized(): ExternalPlayerSettings {
        val id = appId.trim()
        return copy(appId = id, useByDefault = useByDefault && id.isNotEmpty())
    }
}
