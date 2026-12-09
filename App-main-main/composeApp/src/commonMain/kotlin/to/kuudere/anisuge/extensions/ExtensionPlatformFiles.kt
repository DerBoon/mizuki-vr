package com.r3ap3redit.anisurgex.extensions

import io.ktor.client.HttpClient

expect object ExtensionPlatformFiles {
    val isAndroid: Boolean
    fun rootDir(): String
    fun stagingPathFor(source: ExtensionSource): String
    fun ensureParentDirs(path: String)
    suspend fun download(client: HttpClient, url: String, destination: String)
    fun delete(path: String): Boolean
    fun installedApkPathCandidates(source: ExtensionSource): List<String>

    /** Path join for platform file APIs. */
    fun join(first: String, vararg more: String): String
    fun exists(path: String): Boolean
    fun readText(path: String): String?
    fun writeText(path: String, content: String)
    fun listDirs(path: String): List<String>
    fun deleteDir(path: String): Boolean
}
