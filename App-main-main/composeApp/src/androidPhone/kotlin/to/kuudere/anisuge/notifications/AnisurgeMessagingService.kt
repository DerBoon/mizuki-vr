package com.r3ap3redit.anisurgex.notifications

import android.util.Log
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import com.r3ap3redit.anisurgex.AppComponent

class AnisurgeMessagingService : FirebaseMessagingService() {

    companion object {
        private const val TAG = "AnisurgeFCM"
    }

    override fun onNewToken(token: String) {
        Log.d(TAG, "FCM token refreshed: ${token.take(10)}...")
        CoroutineScope(Dispatchers.IO).launch {
            AppComponent.notificationService.sync(
                enabled = AppComponent.settingsStore.notificationsEnabledFlow.first(),
                newEpisodes = AppComponent.settingsStore.notificationsNewEpisodeFlow.first(),
                reminderMinutes = AppComponent.settingsStore.notificationReminderMinutesFlow.first(),
                knownToken = token,
            )
        }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        val data = message.data
        Log.d(TAG, "Received message: keys=${data.keys} hasNotif=${message.notification != null}")

        // Prefer data payload; fall back to notification title/body when FCM delivers both
        // (killed-app path: system may also tray-post — we still post so deep-link extras land).
        val type = data["type"]
            ?: data["notification_type"]
            ?: if (message.notification != null) "CHAT_REPLY" else null
            ?: return
        val title = data["title"] ?: message.notification?.title ?: "Mizuki"
        val body = data["body"] ?: message.notification?.body ?: return
        val settingsStore = AppComponent.settingsStore
        if (!settingsStore.notificationsEnabledBlocking()) {
            Log.d(TAG, "Notifications disabled, skipping")
            return
        }
        if (type.equals("new_episode", ignoreCase = true) &&
            !settingsStore.notificationsNewEpisodeBlocking()
        ) {
            Log.d(TAG, "New episode notifications disabled, skipping")
            return
        }

        val messageId = data["messageId"]
            ?: data["message_id"]
            ?: data["chatMessageId"]
            ?: data["chat_message_id"]
            ?: data["referenceId"]
            ?: data["reference_id"]
        val isChat = type.equals("chat_reply", ignoreCase = true) ||
            type.equals("chat_mention", ignoreCase = true) ||
            type.equals("chat", ignoreCase = true) ||
            type.equals("CHAT_REPLY", ignoreCase = true) ||
            type.equals("CHAT_MENTION", ignoreCase = true) ||
            type.equals("CHAT", ignoreCase = true)
        val actionUrl = data["actionUrl"]
            ?: if (isChat) {
                if (!messageId.isNullOrBlank()) {
                    "anisurgex://chat?messageId=$messageId"
                } else {
                    "anisurgex://chat"
                }
            } else {
                null
            }

        NotificationDisplayManager.showNotification(
            context = this,
            type = type,
            title = title,
            body = body,
            animeId = data["animeId"],
            episodeNumber = data["episodeNumber"]?.toIntOrNull(),
            actionUrl = actionUrl,
            actionLabel = data["actionLabel"],
            mediaType = data["mediaType"],
            mediaUrl = data["mediaUrl"],
            imageUrl = data["imageUrl"],
            referenceId = data["referenceId"] ?: messageId,
            campaign = data["campaign"],
            messageId = messageId,
        )
    }
}
