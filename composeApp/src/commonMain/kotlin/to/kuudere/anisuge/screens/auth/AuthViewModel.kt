package com.r3ap3redit.anisurgex.screens.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.time.Clock
import com.r3ap3redit.anisurgex.data.services.AuthService
import com.r3ap3redit.anisurgex.data.services.SettingsStore

enum class AuthMode { LOGIN, REGISTER, FORGOT_PASSWORD, RESET_PASSWORD, TOTP_CHALLENGE, QR_CODE }

data class AuthUiState(
    val mode: AuthMode         = AuthMode.LOGIN,
    val identifier: String     = "",
    val password: String       = "",
    val confirmPassword: String = "",
    val displayName: String    = "",
    val otp: String            = "",
    /** Short-lived token from password login when TOTP is required. */
    val pending2faToken: String? = null,
    val isLoading: Boolean     = false,
    val errorMessage: String?  = null,
    val infoMessage: String?   = null,
    val isSuccess: Boolean     = false,
    /** Cloud TV QR payload (`anisurge://tv-login?code=…`). */
    val tvPairingPayload: String? = null,
    val tvUserCode: String? = null,
    val tvPairingStatus: String = "Preparing QR login...",
    val tvPairingExpiresAtMillis: Long = 0L,
    val tvPairingConnected: Boolean = false,
    /** When true, TV shows password fields instead of QR (fallback). */
    val tvUsePasswordLogin: Boolean = false,
    val isCustomDomain: Boolean = false,
    val customDomainLabel: String = "",
)

class AuthViewModel(
    private val authService: AuthService,
    private val settingsStore: SettingsStore,
) : ViewModel() {
    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()
    private var tvPairJob: Job? = null

    fun setMode(mode: AuthMode) {
        _uiState.value = _uiState.value.copy(
            mode = mode,
            errorMessage = null,
            infoMessage = null,
        )
        if (mode == AuthMode.QR_CODE) {
            startTvPairing()
        } else if (!_uiState.value.tvUsePasswordLogin && !com.r3ap3redit.anisurgex.platform.isAndroidTvPlatform) {
            stopTvPairing()
        }
    }

    fun toggleMode() {
        val currentMode = _uiState.value.mode
        val newMode = if (currentMode == AuthMode.LOGIN) AuthMode.REGISTER else AuthMode.LOGIN
        setMode(newMode)
    }

    fun onIdentifierChange(v: String)   { _uiState.value = _uiState.value.copy(identifier = v) }
    fun onPasswordChange(v: String)     { _uiState.value = _uiState.value.copy(password = v) }
    fun onConfirmPasswordChange(v: String) { _uiState.value = _uiState.value.copy(confirmPassword = v) }
    fun onDisplayNameChange(v: String)  { _uiState.value = _uiState.value.copy(displayName = v) }
    fun onOtpChange(v: String)          { _uiState.value = _uiState.value.copy(otp = v) }
    fun clearError()                    { _uiState.value = _uiState.value.copy(errorMessage = null) }
    fun clearInfo()                     { _uiState.value = _uiState.value.copy(infoMessage = null) }

    fun setTvUsePasswordLogin(usePassword: Boolean) {
        _uiState.value = _uiState.value.copy(tvUsePasswordLogin = usePassword)
        if (usePassword) {
            stopTvPairing()
        } else {
            startTvPairing()
        }
    }

    init {
        viewModelScope.launch {
            val savedRaw = settingsStore.getBffApiUrl()?.trimEnd('/')
            val saved = if (savedRaw == "https://db.anisurge.lol") {
                com.r3ap3redit.anisurgex.AppComponent.ANISURGE_API_BACKUP_URL
            } else {
                savedRaw
            }
            if (saved == com.r3ap3redit.anisurgex.AppComponent.ANISURGE_API_BACKUP_URL && savedRaw != saved) {
                settingsStore.setBffApiUrl(saved)
            }
            if (!saved.isNullOrBlank() && saved != com.r3ap3redit.anisurgex.AppComponent.ANISURGE_API_URL) {
                com.r3ap3redit.anisurgex.data.services.AnisurgeApi.setBaseUrl(saved)
                _uiState.value = _uiState.value.copy(isCustomDomain = true, customDomainLabel = saved)
            }
        }
        if (authService.authState.value is com.r3ap3redit.anisurgex.data.models.SessionCheckResult.Expired) {
            _uiState.value = _uiState.value.copy(infoMessage = "Session expired — please sign in again")
        }
    }

    fun switchDomain() {
        val currentUrl = com.r3ap3redit.anisurgex.AppComponent.ANISURGE_API_URL
        val isUsingCustom = _uiState.value.isCustomDomain
        viewModelScope.launch {
            if (isUsingCustom) {
                com.r3ap3redit.anisurgex.data.services.AnisurgeApi.setBaseUrl("")
                settingsStore.setBffApiUrl(null)
                _uiState.value = _uiState.value.copy(isCustomDomain = false, customDomainLabel = "")
            } else {
                val fallback = com.r3ap3redit.anisurgex.AppComponent.ANISURGE_API_BACKUP_URL
                com.r3ap3redit.anisurgex.data.services.AnisurgeApi.setBaseUrl(fallback)
                settingsStore.setBffApiUrl(fallback)
                _uiState.value = _uiState.value.copy(isCustomDomain = true, customDomainLabel = fallback)
            }
        }
    }

    /** Cloud BFF TV pairing — no LAN. Phone scans QR or enters [userCode]. */
    fun startTvPairing() {
        tvPairJob?.cancel()
        _uiState.value = _uiState.value.copy(
            tvPairingPayload = null,
            tvUserCode = null,
            tvPairingStatus = "Starting secure online login...",
            tvPairingExpiresAtMillis = 0L,
            tvPairingConnected = false,
            tvUsePasswordLogin = false,
            errorMessage = null,
        )

        tvPairJob = viewModelScope.launch {
            try {
                val start = authService.startTvCloudPair()
                val expiresAtMillis = runCatching {
                    // ISO-8601 from BFF
                    kotlin.time.Instant.parse(start.expiresAt).toEpochMilliseconds()
                }.getOrElse {
                    Clock.System.now().toEpochMilliseconds() +
                        (start.expiresInSeconds.coerceAtLeast(60) * 1000L)
                }
                _uiState.value = _uiState.value.copy(
                    tvPairingPayload = start.qrPayload.ifBlank {
                        "anisurge://tv-login?code=${start.userCode}"
                    },
                    tvUserCode = start.userCode,
                    tvPairingStatus = "Scan with Anisurge on your phone",
                    tvPairingExpiresAtMillis = expiresAtMillis,
                )

                val pairId = start.pairId
                val secret = start.pollSecret
                while (isActive) {
                    delay(2_000L)
                    if (Clock.System.now().toEpochMilliseconds() >= expiresAtMillis) {
                        _uiState.value = _uiState.value.copy(
                            tvPairingStatus = "Code expired. Generate a new one.",
                            tvPairingConnected = false,
                        )
                        break
                    }
                    val poll = try {
                        authService.pollTvCloudPair(pairId, secret)
                    } catch (e: Exception) {
                        _uiState.value = _uiState.value.copy(
                            tvPairingStatus = e.message ?: "Waiting for phone…",
                        )
                        continue
                    }
                    when (poll.status) {
                        "pending" -> {
                            _uiState.value = _uiState.value.copy(
                                tvPairingStatus = "Waiting for phone…",
                                tvPairingConnected = false,
                            )
                        }
                        "ready" -> {
                            _uiState.value = _uiState.value.copy(
                                tvPairingConnected = true,
                                tvPairingStatus = "Phone approved — signing in…",
                            )
                            authService.completeTvCloudPair(poll)
                            _uiState.value = _uiState.value.copy(
                                isSuccess = true,
                                tvPairingStatus = "Signed in on TV",
                                errorMessage = null,
                            )
                            break
                        }
                        "expired", "cancelled" -> {
                            _uiState.value = _uiState.value.copy(
                                tvPairingStatus = "Code expired. Generate a new one.",
                                tvPairingConnected = false,
                            )
                            break
                        }
                        "consumed" -> {
                            _uiState.value = _uiState.value.copy(
                                tvPairingStatus = "Code already used. Generate a new one.",
                                tvPairingConnected = false,
                            )
                            break
                        }
                        else -> {
                            _uiState.value = _uiState.value.copy(
                                tvPairingStatus = "Status: ${poll.status}",
                            )
                        }
                    }
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    tvPairingStatus = "Could not start QR login",
                    errorMessage = e.message ?: "TV pairing failed",
                    tvPairingConnected = false,
                )
            }
        }
    }

    fun stopTvPairing() {
        tvPairJob?.cancel()
        tvPairJob = null
    }

    override fun onCleared() {
        stopTvPairing()
        super.onCleared()
    }

    fun submit() {
        val state = _uiState.value
        viewModelScope.launch {
            _uiState.value = state.copy(isLoading = true, errorMessage = null, infoMessage = null)
            try {
                when (state.mode) {
                    AuthMode.QR_CODE -> {
                        startTvPairing()
                        _uiState.value = _uiState.value.copy(isLoading = false)
                    }
                    AuthMode.LOGIN -> {
                        if (state.identifier.isBlank() || state.password.isBlank()) {
                            throw Exception("Please fill in all fields")
                        }
                        when (val result = authService.login(state.identifier, state.password)) {
                            is AuthService.LoginResult.Success -> {
                                _uiState.value = _uiState.value.copy(isLoading = false, isSuccess = true)
                            }
                            is AuthService.LoginResult.Requires2fa -> {
                                _uiState.value = _uiState.value.copy(
                                    isLoading = false,
                                    mode = AuthMode.TOTP_CHALLENGE,
                                    pending2faToken = result.pendingToken,
                                    otp = "",
                                    password = "",
                                    infoMessage = "Enter the code from your authenticator app",
                                )
                            }
                        }
                    }
                    AuthMode.TOTP_CHALLENGE -> {
                        val pending = state.pending2faToken
                        if (pending.isNullOrBlank()) throw Exception("Session expired — sign in again")
                        if (state.otp.isBlank()) throw Exception("Please enter your authenticator code")
                        authService.verifyLogin2fa(pending, state.otp)
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            isSuccess = true,
                            pending2faToken = null,
                        )
                    }
                    AuthMode.REGISTER -> {
                        if (state.displayName.isBlank() || state.identifier.isBlank() ||
                            state.password.isBlank() || state.confirmPassword.isBlank()
                        ) {
                            throw Exception("Please fill in all fields")
                        }
                        val username = state.displayName.trim()
                        if (!username.matches(Regex("^[a-zA-Z0-9]{3,15}$"))) {
                            throw Exception("Username must be 3–15 letters or numbers")
                        }
                        if (state.password != state.confirmPassword) {
                            throw Exception("Passwords do not match")
                        }
                        authService.register(username, state.identifier.trim(), state.password)
                        _uiState.value = _uiState.value.copy(isLoading = false, isSuccess = true)
                    }
                    AuthMode.FORGOT_PASSWORD -> {
                        if (state.identifier.isBlank()) throw Exception("Please enter your email or username")
                        val msg = authService.forgotPassword(state.identifier)
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            infoMessage = msg,
                            mode = AuthMode.RESET_PASSWORD,
                        )
                    }
                    AuthMode.RESET_PASSWORD -> {
                        if (state.otp.isBlank()) throw Exception("Please enter the OTP code")
                        if (state.password.isBlank()) throw Exception("Please enter a new password")
                        if (state.password.length < 8) throw Exception("Password must be at least 8 characters")
                        if (state.password != state.confirmPassword) throw Exception("Passwords do not match")
                        val msg = authService.resetPassword(state.identifier, state.otp, state.password)
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            infoMessage = msg,
                            mode = AuthMode.LOGIN,
                            password = "",
                            confirmPassword = "",
                            otp = "",
                        )
                    }
                }
            } catch (e: Exception) {
                val raw = e.message.orEmpty()
                val isDnsBlock = raw.contains("Unable to resolve host", ignoreCase = true) ||
                    raw.contains("No address associated with hostname", ignoreCase = true) ||
                    raw.contains("UnknownHost", ignoreCase = true) ||
                    raw.contains("resolve", ignoreCase = true)
                val hint = if (isDnsBlock) {
                    "\n\nThis domain may be blocked — try switching using the button above."
                } else {
                    ""
                }
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = "${e.message ?: "Something went wrong"}$hint",
                )
            }
        }
    }
}
