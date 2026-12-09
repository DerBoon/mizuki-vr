package com.r3ap3redit.anisurgex.data.services

/** Only speculative work observes this flag; user-requested loads must remain available. */
internal object OptionalPreloadPolicy {
    @Volatile
    var deferredForMemory: Boolean = false
        private set

    fun setMemoryPressure(active: Boolean) {
        deferredForMemory = active
    }
}
