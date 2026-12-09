package com.r3ap3redit.anisurgex.extensions

import android.content.Context
import android.content.res.AssetManager
import android.content.res.Resources
import android.util.Log
import dalvik.system.PathClassLoader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.io.InputStreamReader
import java.lang.reflect.Method
import java.util.concurrent.ConcurrentHashMap

/**
 * Native CloudStream plugin host — loads .cs3/.jar extensions and calls their
 * real MainAPI methods (search, load, loadLinks) directly instead of going
 * through the AnymeX bridge's incompatible csSearch/csGetDetail bridge API.
 *
 * A plugin is a compiled Kotlin JAR containing:
 *   1. A manifest.json with "pluginClassName" and "version"
 *   2. A class extending com.lagradost.cloudstream3.plugins.BasePlugin
 *   3. One or more classes extending com.lagradost.cloudstream3.MainAPI
 *
 * The plugin calls registerMainAPI(instance) in its load() method, which
 * adds the provider to our local APIHolder. We then call the provider's
 * search()/load()/loadLinks() directly.
 */
object CloudStreamPluginHost {

    private const val TAG = "AnisurgeCS"

    // Maps internalName -> loaded MainAPI instance
    private val loadedApis = ConcurrentHashMap<String, Any>()

    // Maps filePath -> classLoader (to avoid GC)
    private val classLoaders = ConcurrentHashMap<String, ClassLoader>()

    // Reflective handles — cached after first load
    private var apiHolderClass: Class<*>? = null
    private var allProvidersField: java.lang.reflect.Field? = null
    private var addPluginMappingMethod: Method? = null
    private var pluginInitMethod: Method? = null

    private val localApiHolderLock = Any()
    private val localAllProviders = mutableListOf<Any>()

    @Serializable
    private data class PluginManifest(
        val name: String? = null,
        val pluginClassName: String? = null,
        val requiresResources: Boolean = false,
        val version: Int? = null,
    )

    private val manifestJson = Json { ignoreUnknownKeys = true }

    // ---------- public API used by ExtensionRuntime ----------

    /** Load a single .cs3/.jar plugin and register its providers. */
    suspend fun loadPlugin(filePath: String, ctx: Context): Boolean =
        withContext(Dispatchers.IO) {
            try {
                val file = File(filePath)
                if (!file.exists() || !file.canRead()) {
                    Log.w(TAG, "Plugin file not found: $filePath")
                    return@withContext false
                }

                val manifest = readManifest(file) ?: return@withContext false
                val pluginClassName = manifest.pluginClassName
                    ?: return@withContext false.also {
                        Log.w(TAG, "No pluginClassName in manifest of $filePath")
                    }

                // Set the file read-only (CloudStream convention)
                try {
                    file.setReadOnly()
                } catch (_: Throwable) {
                }

                val loader = PathClassLoader(filePath, ctx.classLoader)
                classLoaders[filePath] = loader

                @Suppress("UNCHECKED_CAST")
                val pluginClass = loader.loadClass(pluginClassName) as Class<*>
                val pluginInstance = pluginClass.getDeclaredConstructor().newInstance()

                // Set the plugin's filename field (BasePlugin.filename)
                pluginInstance.javaClass.getMethod("setFilename", String::class.java)
                    .invoke(pluginInstance, file.absolutePath)

                // Handle resources if needed
                if (manifest.requiresResources) {
                    val assets = AssetManager::class.java.getDeclaredConstructor().newInstance()
                    val addPath = AssetManager::class.java.getMethod(
                        "addAssetPath", String::class.java
                    )
                    addPath.invoke(assets, file.absolutePath)
                    @Suppress("DEPRECATION") // Isolated resources for legacy plugin APKs, not the app resources.
                    val res = Resources(
                        assets,
                        ctx.resources.displayMetrics,
                        ctx.resources.configuration,
                    )
                    // Some plugins extend Plugin (CloudStream subclass) with a resources field
                    try {
                        pluginInstance.javaClass.getMethod("setResources", Resources::class.java)
                            .invoke(pluginInstance, res)
                    } catch (_: Throwable) {
                    }
                }

                // Call plugin.load() which calls registerMainAPI() for each provider
                Log.i(TAG, "Calling plugin.load() for ${manifest.name} (${manifest.pluginClassName})")
                try {
                    // Plugin.load() takes Context on Android (CloudStream's Plugin class)
                    pluginInstance.javaClass.getMethod("load", Context::class.java)
                        .invoke(pluginInstance, ctx)
                } catch (_: NoSuchMethodException) {
                    // Fallback: BasePlugin.load() with no args
                    pluginInstance.javaClass.getMethod("load")
                        .invoke(pluginInstance)
                }

                // Now collect the registered APIs from our local APIHolder mirror
                val addedCount = migrateFromApiHolder()
                Log.i(
                    TAG,
                    "Loaded CS plugin: $filePath (${manifest.name} v${manifest.version}) — $addedCount providers registered"
                )

                true
            } catch (e: Throwable) {
                Log.e(TAG, "Failed to load CS plugin $filePath: ${Log.getStackTraceString(e)}")
                false
            }
        }

    /** Unload all providers registered from a given plugin path. */
    fun unloadPlugin(filePath: String) {
        synchronized(localApiHolderLock) {
            localAllProviders.removeAll { provider ->
                try {
                    provider.javaClass.getMethod("getSourcePlugin").invoke(provider) == filePath
                } catch (_: Throwable) {
                    false
                }
            }
        }
        loadedApis.values.removeAll { api ->
            try {
                api.javaClass.getMethod("getSourcePlugin").invoke(api) == filePath
            } catch (_: Throwable) {
                false
            }
        }
        classLoaders.remove(filePath)
    }

    /** Run search on a loaded provider by internalName. */
    suspend fun search(internalName: String, query: String, page: Int = 1): List<CSMedia> =
        withContext(Dispatchers.IO) {
            val api = loadedApis[internalName]
                ?: findApiByName(internalName)
                ?: return@withContext emptyList()
            try {
                val method = api.javaClass.getMethod("search", String::class.java, Int::class.java)
                // CloudStream's search(query, page) returns SearchResponseList?
                val result = method.invoke(api, query, page)
                if (result == null) return@withContext emptyList()
                // Check if it's a SearchResponseList or List<SearchResponse>
                if (result is List<*>) {
                    result.mapNotNull { it?.toCSMedia() }
                } else {
                    // SearchResponseList — try to get the "list" field
                    try {
                        val listField = result.javaClass.getField("list")
                        val list = listField.get(result) as? List<*>
                        list?.mapNotNull { it?.toCSMedia() } ?: emptyList()
                    } catch (_: Throwable) {
                        emptyList()
                    }
                }
            } catch (e: Throwable) {
                Log.e(TAG, "CS search failed for $internalName: ${e.message}")
                emptyList()
            }
        }

    /** Load details for a url. */
    suspend fun load(internalName: String, url: String): CSLoadResult? =
        withContext(Dispatchers.IO) {
            val api = loadedApis[internalName]
                ?: findApiByName(internalName)
                ?: return@withContext null
            try {
                val method = api.javaClass.getMethod("load", String::class.java)
                val result = method.invoke(api, url)
                result?.toCSLoadResult()
            } catch (e: Throwable) {
                Log.e(TAG, "CS load failed for $internalName: ${e.message}")
                null
            }
        }

    /** Load episode/video links. */
    suspend fun loadLinks(
        internalName: String,
        dataUrl: String,
        isCasting: Boolean = false,
    ): List<CSVideoLink> = withContext(Dispatchers.IO) {
        val api = loadedApis[internalName]
            ?: findApiByName(internalName)
            ?: return@withContext emptyList()
        try {
            val subtitles = mutableListOf<Any>()
            val links = mutableListOf<Any>()
            val method = api.javaClass.getMethod(
                "loadLinks",
                String::class.java,
                Boolean::class.java,
                Any::class.java,  // (SubtitleFile) -> Unit
                Any::class.java,  // (ExtractorLink) -> Unit
            )
            // Use lambda proxies — SubtitleFile & ExtractorLink are kotlin classes
            val subCallback: (Any) -> Unit = { s -> subtitles.add(s) }
            val linkCallback: (Any) -> Unit = { l -> links.add(l) }
            method.invoke(api, dataUrl, isCasting, subCallback, linkCallback)
            links.mapNotNull { it.toCSVideoLink() }
        } catch (e: Throwable) {
            Log.e(TAG, "CS loadLinks failed for $internalName: ${e.message}")
            emptyList()
        }
    }

    fun getLoadedProviderNames(): List<String> = loadedApis.keys().toList()

    // ---------- internal helpers ----------

    private fun readManifest(file: File): PluginManifest? {
        return try {
            val cls = PathClassLoader(file.absolutePath, javaClass.classLoader)
            cls.getResourceAsStream("manifest.json")?.use { stream ->
                InputStreamReader(stream).use { reader ->
                    manifestJson.decodeFromString<PluginManifest>(reader.readText())
                }
            }
        } catch (e: Throwable) {
            Log.w(TAG, "No manifest.json in ${file.name}")
            null
        }
    }

    /**
     * CloudStream plugins call registerMainAPI(instance) in load(), which adds
     * the provider to com.lagradost.cloudstream3.APIHolder.allProviders.
     * We intercept this by providing our own APIHolder class that routes to
     * our local list, then migrate them to loadedApis by name.
     */
    private fun findApiByName(name: String): Any? {
        synchronized(localApiHolderLock) {
            return localAllProviders.firstOrNull { provider ->
                try {
                    val getName = provider.javaClass.getMethod("getName")
                    getName.invoke(provider)?.toString() == name
                } catch (_: Throwable) {
                    false
                }
            }?.also { loadedApis[name] = it }
        }
    }

    /** Pull newly-registered providers from the global APIHolder into our local map. */
    private fun migrateFromApiHolder(): Int {
        var count = 0
        synchronized(localApiHolderLock) {
            localAllProviders.clear()
            try {
                val apiHolderCls = Class.forName("com.lagradost.cloudstream3.APIHolder")
                Log.i(TAG, "Found APIHolder class: ${apiHolderCls.name}")
                val field = apiHolderCls.getField("allProviders")
                val allProvidersObj = field.get(null)
                Log.i(TAG, "APIHolder.allProviders type: ${allProvidersObj?.javaClass?.name}")

                // allProviders is AtomicMutableList<MainAPI>
                // Use its withLock {} to access the inner list safely
                val withLockMethod = allProvidersObj?.javaClass?.getMethod(
                    "withLock",
                    kotlin.Function1::class.java,
                )
                val results = mutableListOf<Any?>()
                if (withLockMethod != null) {
                    val block: (Any?) -> Unit = { inner ->
                        @Suppress("UNCHECKED_CAST")
                        (inner as? List<*>)?.forEach { results.add(it) }
                    }
                    withLockMethod.invoke(allProvidersObj, block)
                } else {
                    // Fallback: try get() on the AtomicMutableList directly
                    try {
                        val getMethod = allProvidersObj?.javaClass?.getMethod("get", Int::class.java)
                        if (getMethod != null) {
                            var i = 0
                            while (true) {
                                try {
                                    results.add(getMethod.invoke(allProvidersObj, i))
                                    i++
                                } catch (_: IndexOutOfBoundsException) {
                                    break
                                }
                            }
                        }
                    } catch (_: Throwable) {
                    }
                }

                Log.i(TAG, "APIHolder.allProviders effective size: ${results.size}")
                for (provider in results) {
                    if (provider == null) continue
                    try {
                        val getName = provider.javaClass.getMethod("getName")
                        val name = getName.invoke(provider)?.toString() ?: continue
                        Log.i(TAG, "  CS provider: $name (${provider.javaClass.name})")
                        loadedApis[name] = provider
                        localAllProviders.add(provider)
                        count++
                    } catch (e: Throwable) {
                        Log.w(TAG, "  Failed to read provider name: ${e.message}")
                    }
                }
            } catch (e: Throwable) {
                Log.e(TAG, "Failed to read APIHolder.allProviders: ${Log.getStackTraceString(e)}")
            }
        }
        return count
    }
}

// ---------- data models for CS API return types ----------

// ---------- reflective converters ----------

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
