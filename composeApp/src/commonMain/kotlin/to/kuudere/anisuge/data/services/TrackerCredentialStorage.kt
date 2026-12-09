package com.r3ap3redit.anisurgex.data.services

import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.r3ap3redit.anisurgex.data.models.BffIntegrationsPayload
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
internal data class TrackerCredentialState(val credentials: BffIntegrationsPayload = BffIntegrationsPayload())

/** Tracker credentials belong to the account; there is no per-profile namespace anymore. */
internal object TrackerCredentialStorage {
    const val OWNER = "account"
    private val json = Json { ignoreUnknownKeys = true }

    fun read(preferences: Preferences): TrackerCredentialState {
        return preferences[stringPreferencesKey("tracker_credentials_v2:$OWNER")]
            ?.let { runCatching { json.decodeFromString<TrackerCredentialState>(it) }.getOrNull() }
            ?: TrackerCredentialState()
    }

    fun write(preferences: MutablePreferences, credentials: BffIntegrationsPayload) {
        preferences[stringPreferencesKey("tracker_credentials_v2:$OWNER")] = json.encodeToString(TrackerCredentialState(credentials))
    }
}
