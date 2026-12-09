package com.r3ap3redit.anisurgex.extensions

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.net.URLClassLoader
import java.util.concurrent.ConcurrentHashMap

/**
 * Desktop (JVM) version of the CloudStream native plugin host.
 * Loads .cs3/.jar extensions via URLClassLoader and calls
 * MainAPI methods directly — no bridge required.
 */
object CloudStreamPluginHost {

    private const val TAG = "AnisurgeCS"

    private val loadedApis = ConcurrentHashMap<String, Any>()
    private val classLoaders = ConcurrentHashMap<String, ClassLoader>()

    @Serializable
    private data class PluginManifest(
        val name: String? = null,
        val pluginClassName: String? = null,
        val requiresResources: Boolean = false,
        val version: Int? = null,
    )

    private val manifestJson = Json { ignoreUnknownKeys = true }

    suspend fun loadPlugin(filePath: String): Boolean = withContext(Dispatchers.IO) {
        try {
            val file = File(filePath)
            if (!file.exists()) {
                println("[$TAG] Plugin file not found: $filePath")
                return@withContext false
            }

            val manifest = readManifest(file) ?: return@withContext false
            val pluginClassName = manifest.pluginClassName ?: return@withContext false

            val loader = URLClassLoader(arrayOf(file.toURI().toURL()), javaClass.classLoader)
            classLoaders[filePath] = loader

            val pluginClass = loader.loadClass(pluginClassName)
            val pluginInstance = pluginClass.getDeclaredConstructor().newInstance()

            // Set filename field (BasePlugin.filename)
            try {
                pluginInstance.javaClass.getMethod("setFilename", String::class.java)
                    .invoke(pluginInstance, file.absolutePath)
            } catch (_: Throwable) {
            }

            // Call plugin.load()
            try {
                pluginInstance.javaClass.getMethod("load").invoke(pluginInstance)
            } catch (_: Throwable) {
            }

            // Migrate registered APIs from APIHolder
            val names = migrateFromApiHolder()
            println("[$TAG] Loaded CS plugin: $filePath (${manifest.name} v${manifest.version}) — $names providers")
            true
        } catch (e: Throwable) {
            println("[$TAG] Failed to load CS plugin $filePath: ${e.message}")
            e.printStackTrace()
            false
        }
    }

    fun unloadPlugin(filePath: String) {
        loadedApis.values.removeAll { api ->
            try {
                api.javaClass.getMethod("getSourcePlugin").invoke(api) == filePath
            } catch (_: Throwable) {
                false
            }
        }
        classLoaders.remove(filePath)?.let {
            if (it is URLClassLoader) it.close()
        }
    }

    /** Run search on a loaded provider by name. */
    suspend fun search(internalName: String, query: String, page: Int = 1): List<CSMedia> =
        withContext(Dispatchers.IO) {
            val api = loadedApis[internalName] ?: findApiByName(internalName) ?: return@withContext emptyList()
            try {
                val method = api.javaClass.getMethod("search", String::class.java, Int::class.java)
                val result = method.invoke(api, query, page) ?: return@withContext emptyList()
                if (result is List<*>) {
                    result.mapNotNull { (it as? Any)?.toCSMedia() }
                } else {
                    try {
                        val listField = result.javaClass.getField("list")
                        (listField.get(result) as? List<*>)?.mapNotNull { (it as? Any)?.toCSMedia() } ?: emptyList()
                    } catch (_: Throwable) {
                        emptyList()
                    }
                }
            } catch (e: Throwable) {
                println("[$TAG] CS search failed $internalName: ${e.message}")
                emptyList()
            }
        }

    suspend fun load(internalName: String, url: String): CSLoadResult? = withContext(Dispatchers.IO) {
        val api = loadedApis[internalName] ?: findApiByName(internalName) ?: return@withContext null
        try {
            val method = api.javaClass.getMethod("load", String::class.java)
            val result = method.invoke(api, url)
            result?.toCSLoadResult()
        } catch (e: Throwable) {
            println("[$TAG] CS load failed $internalName: ${e.message}")
            null
        }
    }

    suspend fun loadLinks(internalName: String, dataUrl: String): List<CSVideoLink> = withContext(Dispatchers.IO) {
        val api = loadedApis[internalName] ?: findApiByName(internalName) ?: return@withContext emptyList()
        try {
            val links = mutableListOf<Any>()
            val subCallback = { s: Any -> }
            val linkCallback = { l: Any -> links.add(l) }
            val method = api.javaClass.getMethod(
                "loadLinks", String::class.java, Boolean::class.java,
                kotlin.jvm.functions.Function1::class.java,
                kotlin.jvm.functions.Function1::class.java,
            )
            method.invoke(api, dataUrl, false, subCallback, linkCallback)
            links.mapNotNull { (it as? Any)?.toCSVideoLink() }
        } catch (e: Throwable) {
            println("[$TAG] CS loadLinks failed $internalName: ${e.message}")
            emptyList()
        }
    }

    fun getLoadedProviderNames(): List<String> = loadedApis.keys().toList()

    private fun readManifest(file: File): PluginManifest? {
        return try {
            val loader = URLClassLoader(arrayOf(file.toURI().toURL()), javaClass.classLoader)
            loader.getResourceAsStream("manifest.json")?.use { stream ->
                manifestJson.decodeFromString<PluginManifest>(stream.reader().readText())
            }
        } catch (e: Throwable) {
            println("[$TAG] No manifest.json in ${file.name}")
            null
        }
    }

    private fun findApiByName(name: String): Any? {
        try {
            val apiHolder = Class.forName("com.lagradost.cloudstream3.APIHolder")
            val field = apiHolder.getField("allProviders")
            @Suppress("UNCHECKED_CAST")
            return (field.get(null) as? List<*>)?.firstOrNull { provider ->
                try {
                    provider?.javaClass?.getMethod("getName")?.invoke(provider)?.toString() == name
                } catch (_: Throwable) {
                    false
                }
            }?.also { loadedApis[name] = it }
        } catch (_: Throwable) {
            return null
        }
    }

    private fun migrateFromApiHolder(): List<String> {
        val names = mutableListOf<String>()
        try {
            val apiHolder = Class.forName("com.lagradost.cloudstream3.APIHolder")
            val field = apiHolder.getField("allProviders")

            @Suppress("UNCHECKED_CAST")
            val providers: List<*> = field.get(null) as? List<*> ?: emptyList<Any>()
            for (provider in providers) {
                if (provider == null) continue
                try {
                    val name = provider.javaClass.getMethod("getName").invoke(provider)?.toString() ?: continue
                    loadedApis[name] = provider
                    names.add(name)
                } catch (_: Throwable) {
                }
            }
        } catch (_: Throwable) {
        }
        return names
    }
}

// Model classes (same as Android)

private fun Any.toCSMedia(): CSMedia? {
    return try {
        val cls = this.javaClass
        val title = cls.getMethod("getName").invoke(this)?.toString()
            ?: cls.getMethod("getTitle").invoke(this)?.toString() ?: return null
        val url = cls.getMethod("getUrl").invoke(this)?.toString() ?: return null
        val poster = try {
            cls.getMethod("getPosterUrl").invoke(this)?.toString()
        } catch (_: Throwable) {
            null
        }
        val type = try {
            cls.getMethod("getType").invoke(this)?.toString()
        } catch (_: Throwable) {
            null
        }
        CSMedia(title = title, url = url, posterUrl = poster, type = type)
    } catch (_: Throwable) {
        null
    }
}

private fun Any.toCSLoadResult(): CSLoadResult? {
    return try {
        val cls = this.javaClass
        val title = cls.getMethod("getName").invoke(this)?.toString() ?: return null
        val poster = try {
            cls.getMethod("getPosterUrl").invoke(this)?.toString()
        } catch (_: Throwable) {
            null
        }
        val plot = try {
            cls.getMethod("getPlot").invoke(this)?.toString()
        } catch (_: Throwable) {
            null
        }
        CSLoadResult(title = title, posterUrl = poster, plot = plot, episodes = emptyList())
    } catch (_: Throwable) {
        null
    }
}

private fun Any.toCSVideoLink(): CSVideoLink? {
    return try {
        val cls = this.javaClass
        val url = cls.getMethod("getUrl").invoke(this)?.toString() ?: return null
        val quality = try {
            cls.getMethod("getQuality").invoke(this)?.toString()
        } catch (_: Throwable) {
            "Auto"
        }
        val headers = try {
            @Suppress("UNCHECKED_CAST")
            (cls.getMethod("getHeaders").invoke(this) as? Map<String, String>) ?: emptyMap()
        } catch (_: Throwable) {
            emptyMap()
        }
        CSVideoLink(url = url, quality = quality ?: "Auto", headers = headers)
    } catch (_: Throwable) {
        null
    }
}
