package com.r3ap3redit.anisurgex.data.services

/** Records the tracker OAuth link attempts started on this device (account-level). */
object TrackerLinkAttempt {
    private val attempts = mutableSetOf<String>()
    fun begin(provider: String) = synchronized(attempts) { attempts.add(provider) }
    fun consume(provider: String): Boolean = synchronized(attempts) { attempts.remove(provider) }
}
