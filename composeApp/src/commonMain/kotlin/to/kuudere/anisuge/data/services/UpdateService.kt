package com.r3ap3redit.anisurgex.data.services

import kotlinx.coroutines.CancellationException
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import com.r3ap3redit.anisurgex.data.models.UpdateFileInfo
import com.r3ap3redit.anisurgex.data.models.UpdateResponse
import com.r3ap3redit.anisurgex.platform.AppVersion
import com.r3ap3redit.anisurgex.platform.UpdateFileKey
import com.r3ap3redit.anisurgex.platform.UpdatePlatform
import com.r3ap3redit.anisurgex.platform.UpdateVariant

class UpdateService(
    private val httpClient: HttpClient
) {
    companion object {
        private const val BASE_URL = "https://mizuki.to/api/app/updates"
        private const val CHANNEL = "stable"
    }

    suspend fun checkUpdate(): UpdateResponse? {
        return try {
            val response = httpClient.get(BASE_URL) {
                parameter("app", "anisurge")
                parameter("platform", UpdatePlatform)
                parameter("variant", UpdateVariant)
                parameter("channel", CHANNEL)
                parameter("currentVersion", AppVersion)
            }.body<UpdateResponse>()

            response.copy(
                downloadUrl = response.selectedUpdateFile(UpdateFileKey)?.url ?: response.downloadUrl,
                updateAvailable = response.hasNewerVersion(AppVersion),
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

}

/** Only choose an architecture match or a universal build, never an arbitrary ABI. */
internal fun UpdateResponse.selectedUpdateFile(key: String): UpdateFileInfo? {
    fun UpdateFileInfo.usable() = !url.isNullOrBlank()
    return files?.get(key)?.takeIf { it.usable() }
        ?: fileList?.firstOrNull { (it.key == key || it.arch == key) && it.usable() }
        ?: files?.get("universal")?.takeIf { it.usable() }
        ?: fileList?.firstOrNull { (it.key == "universal" || it.arch == "universal") && it.usable() }
}

internal fun UpdateResponse.hasNewerVersion(localVersion: String): Boolean =
    success != false && compareUpdateVersions((latestVersion ?: version).orEmpty(), localVersion)?.let { it > 0 } == true

/** Compare numeric version names, treating missing trailing components as zero. */
internal fun compareUpdateVersions(remote: String, local: String): Int? {
    fun parse(value: String): List<Int>? {
        val clean = value.substringBefore('-').trim()
        if (clean.isBlank()) return null
        return clean.split('.').map { it.toIntOrNull()?.takeIf { n -> n >= 0 } ?: return null }
    }
    val a = parse(remote) ?: return null
    val b = parse(local) ?: return null
    for (i in 0 until maxOf(a.size, b.size)) {
        val comparison = a.getOrElse(i) { 0 }.compareTo(b.getOrElse(i) { 0 })
        if (comparison != 0) return comparison
    }
    return 0
}

internal fun validateUpdateVersion(downloaded: String, installed: String, advertised: String) {
    check(compareUpdateVersions(downloaded, installed)?.let { it > 0 } == true) {
        "This update is already installed, older than your app, or has an invalid version."
    }
    check(compareUpdateVersions(downloaded, advertised) == 0) {
        "The APK version does not match the advertised update version. Contact support."
    }
}
