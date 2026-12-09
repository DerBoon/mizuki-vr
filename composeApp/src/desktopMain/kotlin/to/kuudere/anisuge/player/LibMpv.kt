package com.r3ap3redit.anisurgex.player

import com.sun.jna.Library
import com.sun.jna.Native
import com.sun.jna.Pointer
import java.io.File

@com.sun.jna.Structure.FieldOrder("type", "data")
open class mpv_render_param : com.sun.jna.Structure() {
    @JvmField var type: Int = 0
    @JvmField var data: Pointer? = null
    @Suppress("UNCHECKED_CAST") // JNA creates an array of the concrete Structure subclass.
    override fun toArray(size: Int): Array<mpv_render_param> {
        return super.toArray(size) as Array<mpv_render_param>
    }
}

/**
 * Raw JNA bindings to libmpv's C API (client.h).
 * Only the functions we actually need are mapped — the rest can be added later.
 *
 * libmpv license: ISC (client API) / LGPLv2+ (core, when built with -Dgpl=false)
 */
internal interface LibMpv : Library {

    // ── Lifecycle ────────────────────────────────────────────────────────────
    fun mpv_create(): Pointer?
    fun mpv_initialize(ctx: Pointer): Int
    fun mpv_terminate_destroy(ctx: Pointer)

    // ── Options / properties ─────────────────────────────────────────────────
    fun mpv_set_option_string(ctx: Pointer, name: String, data: String): Int
    fun mpv_set_property_string(ctx: Pointer, name: String, data: String): Int
    fun mpv_get_property_string(ctx: Pointer, name: String): Pointer?
    fun mpv_free(data: Pointer)

    // ── Commands ─────────────────────────────────────────────────────────────
    fun mpv_command(ctx: Pointer, args: Array<String?>): Int

    // ── Events ───────────────────────────────────────────────────────────────
    fun mpv_wait_event(ctx: Pointer, timeout: Double): Pointer

    // ── Errors ───────────────────────────────────────────────────────────────
    fun mpv_error_string(error: Int): String

    // ── Render API ───────────────────────────────────────────────────────────
    fun mpv_render_context_create(res: com.sun.jna.ptr.PointerByReference, mpv: Pointer, params: mpv_render_param): Int
    fun mpv_render_context_free(ctx: Pointer)
    
    interface mpv_render_update_fn : com.sun.jna.Callback {
        fun invoke(cb_ctx: Pointer?)
    }
    fun mpv_render_context_set_update_callback(ctx: Pointer, callback: mpv_render_update_fn, cb_ctx: Pointer?)
    fun mpv_render_context_update(ctx: Pointer): Long
    fun mpv_render_context_render(ctx: Pointer, params: mpv_render_param): Int

    companion object {
        const val MPV_EVENT_NONE        = 0
        const val MPV_EVENT_SHUTDOWN    = 1
        const val MPV_EVENT_LOG_MESSAGE = 2
        const val MPV_EVENT_START_FILE  = 6
        const val MPV_EVENT_END_FILE    = 7
        const val MPV_EVENT_FILE_LOADED = 8
        const val MPV_EVENT_IDLE        = 11
        const val MPV_EVENT_TICK        = 14

        const val MPV_END_FILE_REASON_ERROR = 4

        const val MPV_FORMAT_NONE   = 0
        const val MPV_FORMAT_STRING = 1
        const val MPV_FORMAT_OSD    = 2
        const val MPV_FORMAT_FLAG   = 3
        const val MPV_FORMAT_INT64  = 4
        const val MPV_FORMAT_DOUBLE = 5

        /**
         * Load libmpv. First sets LC_NUMERIC to "C" (required by mpv),
         * then tries system lib (including distro versioned SONAMEs), then bundled fallback.
         *
         * On Linux/Fedora, `mpv-libs` installs only `libmpv.so.2` — there is often no
         * unversioned `libmpv.so` unless `mpv-devel` is installed. JNA's `Native.load("mpv")`
         * only finds the unversioned name, so we must probe absolute paths.
         */
        fun load(): LibMpv? {
            // mpv REQUIRES LC_NUMERIC=C. This is now set at app startup in main.kt
            // via forceLocaleC(), but we still try the system library first.

            // 1. Try system library (uses JNA's default search path)
            tryLoad("mpv")?.let {
                println("[LibMpv] loaded system libmpv via short name 'mpv'")
                return it
            }
            // Windows short names (shinchiro builds ship libmpv-2.dll; docs often say mpv-2.dll)
            for (short in listOf("mpv-2", "libmpv-2", "libmpv", "mpv")) {
                tryLoad(short)?.let {
                    println("[LibMpv] loaded system libmpv via short name '$short'")
                    return it
                }
            }

            val osName = System.getProperty("os.name").lowercase()

            // 1a. Windows: next to the app (jpackage layout), PATH dirs, and common install spots.
            // CI injects mpv-2.dll (and companion DLLs) next to Mizuki.exe, under app/, and app/resources/.
            if ("win" in osName) {
                val dllNames = listOf("mpv-2.dll", "libmpv-2.dll", "mpv.dll", "libmpv.dll")
                fun File.withDlls(): List<String> = dllNames.map { resolve(it).absolutePath }
                val winCandidates = buildList {
                    System.getProperty("compose.application.resources.dir")?.let { res ->
                        addAll(java.io.File(res).withDlls())
                    }
                    val appHome = System.getProperty("java.home") // …/runtime
                    if (appHome != null) {
                        val home = java.io.File(appHome)
                        addAll(home.resolve("bin").withDlls())
                        addAll(home.resolve("..").withDlls()) // next to runtime/ = app image root
                        addAll(home.resolve("../app").withDlls())
                        addAll(home.resolve("../app/resources").withDlls())
                        addAll(home.resolve("../app/lib").withDlls())
                    }
                    // jpackage / portable: working directory is often the install root
                    System.getProperty("user.dir")?.let { dir ->
                        val d = java.io.File(dir)
                        addAll(d.withDlls())
                        addAll(d.resolve("app").withDlls())
                        addAll(d.resolve("app/resources").withDlls())
                        addAll(d.resolve("native").withDlls())
                    }
                    // Code source of our classes (…/app/*.jar) → app dir and parent (install root)
                    runCatching {
                        val codeSource = LibMpv::class.java.protectionDomain?.codeSource?.location
                        val jarOrDir = codeSource?.toURI()?.let { java.io.File(it) }
                        val appJarDir = jarOrDir?.parentFile // …/app
                        if (appJarDir != null) {
                            addAll(appJarDir.withDlls())
                            addAll(appJarDir.resolve("resources").withDlls())
                            appJarDir.parentFile?.let { addAll(it.withDlls()) }
                        }
                    }
                    System.getenv("PATH")
                        ?.split(';', ignoreCase = false)
                        ?.filter { it.isNotBlank() }
                        ?.forEach { dir -> addAll(java.io.File(dir).withDlls()) }
                    System.getenv("ProgramFiles")?.let {
                        addAll(java.io.File("$it/mpv").withDlls())
                        addAll(java.io.File("$it/Anisurge").withDlls())
                        addAll(java.io.File("$it/Mizuki").withDlls())
                    }
                    System.getenv("LOCALAPPDATA")?.let {
                        // per-user jpackage install default
                        addAll(java.io.File("$it/Mizuki").withDlls())
                        addAll(java.io.File("$it/Programs/Mizuki").withDlls())
                    }
                }
                for (path in winCandidates.distinct()) {
                    if (java.io.File(path).isFile) {
                        tryLoad(path)?.let {
                            println("[LibMpv] loaded Windows libmpv from $path")
                            return it
                        }
                    }
                }
                println("[LibMpv] no Windows mpv-2.dll found beside app — reinstall or place mpv-2.dll next to Mizuki.exe")
            }

            // 1b. Linux: prefer *bundled* lib/mpv (shipped like Windows mpv-2.dll), then
            // system paths (Fedora mpv-libs / Debian libmpv2), then LD_LIBRARY_PATH.
            if ("linux" in osName) {
                val soNames = listOf("libmpv.so.2", "libmpv.so", "libmpv.so.1")
                fun File.withSos(): List<String> = soNames.map { resolve(it).absolutePath }
                val linuxCandidates = buildList {
                    // jpackage / AppImage / portable: …/lib/mpv next to lib/runtime + lib/app
                    System.getProperty("java.home")?.let { home ->
                        val h = File(home) // …/lib/runtime or …/runtime
                        addAll(h.resolve("../mpv").withSos())
                        addAll(h.resolve("../../lib/mpv").withSos())
                        addAll(h.resolve("../lib/mpv").withSos())
                        addAll(h.resolve("../../lib/app/resources/mpv").withSos())
                        addAll(h.resolve("../../lib/app/resources/native").withSos())
                        addAll(h.resolve("../app/resources/mpv").withSos())
                        // jpackage install root via runtime parent
                        h.resolve("../..").takeIf { it.isDirectory }?.let { root ->
                            addAll(root.resolve("lib/mpv").withSos())
                            addAll(root.resolve("lib/app/resources/mpv").withSos())
                        }
                    }
                    // Absolute path of the running process (works even when cwd is wrong)
                    runCatching {
                        val exe = File("/proc/self/exe").canonicalFile
                        val binDir = exe.parentFile // …/bin
                        val appRoot = binDir?.parentFile // app image root
                        if (appRoot != null) {
                            addAll(appRoot.resolve("lib/mpv").withSos())
                            addAll(appRoot.resolve("lib/app/resources/mpv").withSos())
                            addAll(appRoot.resolve("lib/app/resources").withSos())
                        }
                    }
                    // compose appResourcesRootDir → packaging/app-resources/linux/mpv
                    System.getProperty("compose.application.resources.dir")?.let { res ->
                        val r = File(res)
                        addAll(r.withSos())
                        addAll(r.resolve("mpv").withSos())
                        addAll(r.resolve("native").withSos())
                        addAll(r.resolve("native/linux").withSos())
                    }
                    System.getProperty("user.dir")?.let { dir ->
                        val d = File(dir)
                        addAll(d.resolve("lib/mpv").withSos())
                        addAll(d.resolve("lib/app/resources/mpv").withSos())
                        addAll(d.resolve("native").withSos())
                        addAll(d.resolve("native/linux").withSos())
                    }
                    runCatching {
                        val loc = LibMpv::class.java.protectionDomain?.codeSource?.location
                        val jarDir = loc?.toURI()?.let { File(it) }?.parentFile // …/lib/app
                        if (jarDir != null) {
                            addAll(jarDir.resolve("resources/mpv").withSos())
                            addAll(jarDir.resolve("resources/native").withSos())
                            addAll(jarDir.resolve("../mpv").withSos())
                            jarDir.parentFile?.let { addAll(it.resolve("mpv").withSos()) }
                            // …/lib/app → …/lib/mpv
                            jarDir.parentFile?.resolve("mpv")?.let { addAll(it.withSos()) }
                        }
                    }
                    // Distro packages
                    addAll(
                        listOf(
                            "/usr/lib64/libmpv.so.2",
                            "/usr/lib64/libmpv.so.1",
                            "/usr/lib64/libmpv.so",
                            "/usr/lib/x86_64-linux-gnu/libmpv.so.2",
                            "/usr/lib/x86_64-linux-gnu/libmpv.so.1",
                            "/usr/lib/x86_64-linux-gnu/libmpv.so",
                            "/usr/lib/libmpv.so.2",
                            "/usr/lib/libmpv.so.1",
                            "/usr/lib/libmpv.so",
                            "/lib64/libmpv.so.2",
                            "/lib/x86_64-linux-gnu/libmpv.so.2",
                            "/usr/local/lib/libmpv.so.2",
                            "/usr/local/lib/libmpv.so",
                            "/usr/local/lib64/libmpv.so.2",
                        ),
                    )
                    System.getenv("LD_LIBRARY_PATH")
                        ?.split(':')
                        ?.filter { it.isNotBlank() }
                        ?.forEach { dir -> addAll(File(dir).withSos()) }
                }
                for (path in linuxCandidates.distinct()) {
                    if (File(path).isFile) {
                        tryLoad(path)?.let {
                            println("[LibMpv] loaded Linux libmpv from $path")
                            return it
                        }
                    }
                }
                println(
                    "[LibMpv] no libmpv found — reinstall the app (bundled lib/mpv) " +
                        "or: sudo dnf install mpv-libs / sudo apt install libmpv2",
                )
            }

            // 1c. macOS: JNA's default search path does NOT include Homebrew's
            // /opt/homebrew/lib (Apple Silicon) or /usr/local/lib (Intel), so a
            // `brew install mpv` is invisible to Native.load("mpv"). Try the known
            // install locations explicitly by absolute path. libmpv ships as
            // libmpv.2.dylib (versioned) with an unversioned libmpv.dylib symlink.
            if ("mac" in osName) {
                val macCandidates = listOf(
                    "/opt/homebrew/lib/libmpv.dylib",
                    "/opt/homebrew/lib/libmpv.2.dylib",
                    "/usr/local/lib/libmpv.dylib",
                    "/usr/local/lib/libmpv.2.dylib",
                )
                for (path in macCandidates) {
                    if (java.io.File(path).exists()) {
                        tryLoad(path)?.let {
                            println("[LibMpv] loaded macOS system libmpv from $path")
                            return it
                        }
                    }
                }
            }

            // 2. Try extracting bundled binary from resources
            val preferredNames = when {
                "linux" in osName -> listOf("libmpv.so.2", "libmpv.so")
                "win" in osName -> listOf("mpv-2.dll", "libmpv-2.dll", "mpv.dll", "libmpv.dll")
                "mac" in osName -> listOf("libmpv.dylib", "libmpv.2.dylib")
                else -> {
                    println("[LibMpv] unsupported OS for bundled libmpv: $osName")
                    return null
                }
            }
            return try {
                val loader = LibMpv::class.java.classLoader ?: return null
                val nativePrefix = "native/"
                val tmpDir = java.io.File(
                    System.getProperty("java.io.tmpdir"),
                    "anisurge-libmpv-${ProcessHandle.current().pid()}",
                ).also { it.mkdirs() }

                fun isNativeLib(fileName: String): Boolean {
                    val n = fileName.lowercase()
                    return n.endsWith(".dll") ||
                        n.endsWith(".dylib") ||
                        n.endsWith(".so") ||
                        // versioned SONAMEs: libmpv.so.2, libmpv.so.1.2.0
                        Regex("""\.so(\.\d+)+$""").containsMatchIn(n)
                }

                fun extractEntry(entryName: String) {
                    val fileName = entryName.removePrefix(nativePrefix)
                    if (!isNativeLib(fileName)) return
                    val stream = loader.getResourceAsStream(entryName) ?: return
                    val outFile = java.io.File(tmpDir, fileName)
                    stream.use { input -> outFile.outputStream().use { input.copyTo(it) } }
                    // Ensure loader can open shared objects extracted from jars
                    outFile.setExecutable(true, false)
                }

                val nativeRoot = loader.getResource(nativePrefix)
                if (nativeRoot?.protocol == "jar") {
                    val jarConn = nativeRoot.openConnection() as java.net.JarURLConnection
                    jarConn.jarFile.use { jar ->
                        jar.entries().asSequence()
                            .filter { !it.isDirectory && it.name.startsWith(nativePrefix) }
                            .forEach { extractEntry(it.name) }
                    }
                } else if (nativeRoot != null) {
                    java.io.File(nativeRoot.toURI()).listFiles()
                        ?.filter { it.isFile && isNativeLib(it.name) }
                        ?.forEach { lib -> lib.copyTo(java.io.File(tmpDir, lib.name), overwrite = true) }
                } else {
                    preferredNames.forEach { extractEntry("$nativePrefix$it") }
                }

                for (libName in preferredNames) {
                    val primary = java.io.File(tmpDir, libName)
                    if (!primary.isFile) continue
                    tryLoad(primary.absolutePath)?.let {
                        println("[LibMpv] loaded bundled libmpv from ${primary.absolutePath}")
                        return it
                    }
                }
                println("[LibMpv] bundled lib not found under resources/native/ (tmp=$tmpDir names=$preferredNames)")
                null
            } catch (e: Exception) {
                println("[LibMpv] bundled load failed: ${e.message}")
                null
            }
        }

        private fun tryLoad(name: String): LibMpv? = try {
            @Suppress("UNCHECKED_CAST")
            Native.load(name, LibMpv::class.java) as LibMpv
        } catch (e: UnsatisfiedLinkError) {
            println("[LibMpv] tryLoad('$name') failed: ${e.message}")
            null
        } catch (e: Exception) {
            println("[LibMpv] tryLoad('$name') failed: ${e.message}")
            null
        }
    }
}

/** Offset within mpv_event struct to find the event_id (first field, int32). */
internal fun Pointer.mpvEventId(): Int = this.getInt(0)

/** mpv_event 64-bit layout: event_id@0, error@4, reply_userdata@8, data*@16. */
internal fun Pointer.mpvEventData(): Pointer? = this.getPointer(16)

internal data class MpvEndFileInfo(val reason: Int, val error: Int)

/** mpv_event_end_file payload: reason@0, error@4 (error valid when reason == REASON_ERROR). */
internal fun Pointer.mpvEndFileInfo(): MpvEndFileInfo? =
    mpvEventData()?.let { MpvEndFileInfo(it.getInt(0), it.getInt(4)) }
