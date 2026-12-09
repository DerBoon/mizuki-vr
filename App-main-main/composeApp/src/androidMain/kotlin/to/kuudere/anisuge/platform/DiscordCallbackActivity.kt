package com.r3ap3redit.anisurgex.platform

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import com.r3ap3redit.anisurgex.MainActivity

/** Receives Discord OAuth without routing the callback through the app's normal launcher. */
class DiscordCallbackActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        android.util.Log.i("DiscordOAuth", "CallbackActivity received data=${intent?.data}")
        DiscordRichPresenceManager.handleOAuthCallback(intent?.data)
        startActivity(
            Intent(this, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            },
        )
        finish()
    }
}
