package com.r3ap3redit.anisurgex.screens.splash

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import com.r3ap3redit.anisurgex.data.services.AnalyticsPingService
import com.r3ap3redit.anisurgex.data.services.AuthService
import com.r3ap3redit.anisurgex.data.models.SessionCheckResult
import com.r3ap3redit.anisurgex.data.services.HomeService
import com.r3ap3redit.anisurgex.data.services.SessionStore
import com.r3ap3redit.anisurgex.data.services.UpdateService

sealed interface SplashDestination {
    data object Waiting : SplashDestination
    data object GoAuth  : SplashDestination
    data object GoHome  : SplashDestination
    /** We have a stored session but no internet – go home in offline mode */
    data object GoHomeOffline : SplashDestination
}

class SplashViewModel(
    private val authService: AuthService,
    private val updateService: UpdateService,
    private val homeService: HomeService,
    private val analyticsPingService: AnalyticsPingService,
    private val sessionStore: SessionStore = com.r3ap3redit.anisurgex.AppComponent.sessionStore,
) : ViewModel() {
    private val _destination = MutableStateFlow<SplashDestination>(SplashDestination.Waiting)
    val destination: StateFlow<SplashDestination> = _destination.asStateFlow()

    private val _status = MutableStateFlow("Initializing...")
    val status: StateFlow<String> = _status.asStateFlow()

    init {
        viewModelScope.launch {
            runCatching { analyticsPingService.sendPingIfDue() }
        }
        performInitialChecks()
    }

    private fun performInitialChecks() = viewModelScope.launch {
        _status.value = "Starting…"

        // Always hold on splash for at least 2 seconds so the user actually sees it.
        val startMs = kotlin.time.Clock.System.now().toEpochMilliseconds()
        fun remainingMs(): Long = (2_000L - (kotlin.time.Clock.System.now().toEpochMilliseconds() - startMs)).coerceAtLeast(0L)

        val stored = runCatching { sessionStore.get() }.getOrNull()
        if (stored == null) {
            _status.value = "Welcome"
            kotlinx.coroutines.delay(remainingMs())
            _destination.value = SplashDestination.GoAuth
            return@launch
        }

        if (sessionStore.requiresBffRelogin(stored) || !sessionStore.isValid(stored)) {
            sessionStore.clear()
            _status.value = "Session expired"
            kotlinx.coroutines.delay(remainingMs())
            _destination.value = SplashDestination.GoAuth
            return@launch
        }

        // We have a stored session: verify validity with server.
        // Generous timeout — a cold BFF deploy can take several seconds to
        // respond; timing out must never send a signed-in user to the login
        // screen (that was the "app forgot my login" bug).
        _status.value = "Checking session…"
        val authResult = runCatching {
            withTimeout(12_000L) { authService.checkSession() }
        }.getOrElse { authService.authState.value }

        // Update check is non-blocking — run on appScope so it's not cancelled when splash closes
        com.r3ap3redit.anisurgex.AppComponent.appScope.launch {
            runCatching { withTimeout(12_000) { updateService.checkUpdate() } }
        }

        // Ensure minimum display time is always respected.
        kotlinx.coroutines.delay(remainingMs())

        _status.value = "Ready"
        _destination.value = when (authResult) {
            is SessionCheckResult.Valid -> SplashDestination.GoHome
            is SessionCheckResult.NetworkError -> SplashDestination.GoHomeOffline
            // Server confirmed the session is dead (or gone) — clean up and log in.
            is SessionCheckResult.Expired, is SessionCheckResult.NoSession -> {
                sessionStore.clear()
                SplashDestination.GoAuth
            }
            // Checking / anything inconclusive: the stored session stands — go
            // home (offline mode) and let later requests revalidate.
            else -> SplashDestination.GoHomeOffline
        }
    }
}
