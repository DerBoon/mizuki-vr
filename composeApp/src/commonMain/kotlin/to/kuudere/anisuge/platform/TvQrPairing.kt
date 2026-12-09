package com.r3ap3redit.anisurgex.platform

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.r3ap3redit.anisurgex.data.models.SessionInfo

/**
 * Phone: scan TV QR or enter the on-screen code (cloud BFF pairing — no same Wi‑Fi).
 */
const val ENABLE_TV_QR_PAIRING_FROM_PHONE = true

@Composable
expect fun TvPairingQrCode(
    payload: String,
    modifier: Modifier = Modifier,
)

/**
 * Settings / sessions: scan QR or type the TV code to approve cloud pairing.
 */
@Composable
expect fun TvQrPairingAction(
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
)
