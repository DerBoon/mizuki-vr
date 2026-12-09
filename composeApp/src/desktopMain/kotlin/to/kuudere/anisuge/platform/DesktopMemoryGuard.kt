package com.r3ap3redit.anisurgex.platform

import com.r3ap3redit.anisurgex.data.services.OptionalPreloadPolicy
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext

internal class DesktopMemoryGuard(
    private val trimImageCache: () -> Unit,
    private val trimFrameCache: () -> Unit,
    private val readResidentBytes: () -> Long? = DesktopResidentMemory::readBytes,
    private val nowMillis: () -> Long = { System.nanoTime() / 1_000_000 },
    private val setPreloadPressure: (Boolean) -> Unit = OptionalPreloadPolicy::setMemoryPressure,
    private val policy: DesktopMemoryPressurePolicy = DesktopMemoryPressurePolicy(),
    private val log: (String) -> Unit = { println("[DesktopMemoryGuard] $it") },
) {
    suspend fun run() = withContext(Dispatchers.IO) {
        try {
            while (currentCoroutineContext().isActive) {
                checkMemory()
                delay(5_000)
            }
        } finally {
            setPreloadPressure(false)
        }
    }

    internal fun checkMemory() {
        val resident = try {
            readResidentBytes()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            null
        }
        val decision = policy.sample(resident, nowMillis())
        setPreloadPressure(decision.deferPreloads)
        if (decision.trimCaches) {
            // Evict cache references only. Displayed/leased images and player buffers retain ownership.
            trim("image", trimImageCache)
            trim("frame-byte", trimFrameCache)
            val runtime = Runtime.getRuntime()
            val heap = runtime.totalMemory() - runtime.freeMemory()
            log("soft trim: RSS=${resident?.div(MIB)}MiB heap=${heap / MIB}MiB; optional preloads deferred")
        } else if (decision.pressureChanged && !decision.deferPreloads) {
            log("pressure recovered: RSS=${resident?.div(MIB)}MiB; optional preloads enabled")
        }
    }

    private fun trim(name: String, action: () -> Unit) {
        try {
            action()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Exception) {
            log("$name cache trim failed: ${failure.javaClass.simpleName}")
        }
    }

    private companion object {
        const val MIB = 1024L * 1024
    }
}
