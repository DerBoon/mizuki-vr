package com.r3ap3redit.anisurgex.platform

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch

/**
 * Defensive [DataStore] wrapper.
 *
 * DataStore 1.1.0–1.1.2 OkioStorage can throw [java.io.FileNotFoundException] when
 * `session.preferences_pb` races at first read (file missing mid-open / exists check).
 * Official recommendation is to catch IO failures on [DataStore.data] and emit empty prefs.
 *
 * We also retry [updateData] once so a transient disk race does not fail a login/save.
 */
class SafePreferencesDataStore(
    private val delegate: DataStore<Preferences>,
) : DataStore<Preferences> {

    override val data: Flow<Preferences> =
        delegate.data.catch { e ->
            if (e is CancellationException) throw e
            // Missing/corrupt/unreadable prefs → treat as empty session rather than crash.
            emit(emptyPreferences())
        }

    override suspend fun updateData(
        transform: suspend (t: Preferences) -> Preferences,
    ): Preferences {
        return try {
            delegate.updateData(transform)
        } catch (e: CancellationException) {
            throw e
        } catch (first: Exception) {
            try {
                delegate.updateData(transform)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                throw first
            }
        }
    }
}
