package com.r3ap3redit.anisurgex.screens.watch

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

internal val HOME_SERVER_BASES = listOf("anikoto-m3", "flix")

/** 0-based rank of a server id's home base (home2 → home), or [Int.MAX_VALUE] when not a home mirror. */
internal fun homeServerBaseRank(serverId: String): Int {
    val base = serverId.lowercase().removeSuffix("-dub").removeSuffix(":dub")
    val idx = HOME_SERVER_BASES.indexOf(base)
    return if (idx == -1) Int.MAX_VALUE else idx
}

/** Keep language variants together; preserve the remaining saved/health order. */
internal fun homeFirstServerPriority(ids: List<String>): List<String> {
    fun base(id: String) = id.lowercase().removeSuffix("-dub").removeSuffix(":dub")
    return HOME_SERVER_BASES.flatMap { preferred -> ids.filter { base(it) == preferred } } +
        ids.filter { base(it) !in HOME_SERVER_BASES }
}

internal suspend fun firstAvailableServerBase(
    bases: List<String>,
    preferredBases: List<String> = emptyList(),
    probe: suspend (String) -> Boolean,
): String? = coroutineScope {
    if (bases.isEmpty()) return@coroutineScope null
    // A race would allow a lower-priority server to beat Home before it finishes.
    val preferred = preferredBases.filter { it in bases }.distinct()
    for (base in preferred) {
        val available = try {
            probe(base)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
        if (available) return@coroutineScope base
    }
    val remaining = bases.filter { it !in preferred }
    if (remaining.isEmpty()) return@coroutineScope null
    val results = Channel<Pair<String, Boolean>>(Channel.UNLIMITED)
    val semaphore = Semaphore(12)
    val jobs = remaining.map { base ->
        launch(Dispatchers.IO) {
            val available = semaphore.withPermit {
                try {
                    probe(base)
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    false
                }
            }
            results.send(base to available)
        }
    }
    var selected: String? = null
    for (index in remaining.indices) {
        val (base, available) = results.receive()
        if (available) {
            selected = base
            jobs.forEach { job -> job.cancel() }
            break
        }
    }
    results.close()
    selected
}
