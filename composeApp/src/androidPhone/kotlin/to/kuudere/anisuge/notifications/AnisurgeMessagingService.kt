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

        val title = data["title"] ?: message.notification?.title ?: "Mizuki"
        val body = data["body"] ?: message.notification?.body ?: return
        val animeId = data["animeId"] ?: data["anime_id"]
        val episodeNumber = data["episodeNumber"]?.toIntOrNull()
            ?: data["episode_number"]?.toIntOrNull()
            ?: data["episode"]?.toIntOrNull()
            ?: data["ep"]?.toIntOrNull()
        // Chat message id only — never use referenceId (delivery tracking for other types).
        val chatMessageId = data["messageId"]
            ?: data["message_id"]
            ?: data["chatMessageId"]
            ?: data["chat_message_id"]
        val referenceId = data["referenceId"] ?: data["reference_id"]
        val actionUrlFromData = data["actionUrl"] ?: data["action_url"] ?: data["link"]

        // Infer type from payload fields. Never default everything to CHAT_REPLY.
        val rawType = data["type"] ?: data["notification_type"]
        val type = when {
            !rawType.isNullOrBlank() -> rawType
            !animeId.isNullOrBlank() && episodeNumber != null -> "NEW_EPISODE"
            !animeId.isNullOrBlank() -> "ANIME_INFO"
            actionUrlFromData?.contains("://chat", ignoreCase = true) == true ->
                if (!chatMessageId.isNullOrBlank()) "CHAT_MENTION" else "CHAT"
            !chatMessageId.isNullOrBlank() && animeId.isNullOrBlank() -> "CHAT_MENTION"
            message.notification != null -> "ANNOUNCEMENT"
            else -> return
        }

        val settingsStore = AppComponent.settingsStore
        if (!settingsStore.notificationsEnabledBlocking()) {
            Log.d(TAG, "Notifications disabled, skipping")
            return
        }
        val normalizedForPrefs = type.uppercase().replace('-', '_')
        if (normalizedForPrefs in setOf("NEW_EPISODE", "WATCH", "EPISODE", "RELEASE", "NEW_RELEASE") &&
            !settingsStore.notificationsNewEpisodeBlocking()
        ) {
            Log.d(TAG, "New episode notifications disabled, skipping")
            return
        }

        val isChat = normalizedForPrefs in setOf(
            "CHAT", "CHAT_REPLY", "CHAT_MENTION", "LIVE_CHAT", "COMMUNITY_CHAT",
        )
        val actionUrl = when {
            !actionUrlFromData.isNullOrBlank() -> actionUrlFromData
            isChat -> {
                if (!chatMessageId.isNullOrBlank()) {
                    "anisurgex://chat?messageId=$chatMessageId"
                } else {
                    "anisurgex://chat"
                }
            }
            !animeId.isNullOrBlank() && episodeNumber != null ->
                "anisurgex://anime/$animeId/episode/$episodeNumber"
            !animeId.isNullOrBlank() -> "anisurgex://anime/$animeId"
            else -> null
        }

        Log.d(
            TAG,
            "Routing type=$type animeId=$animeId ep=$episodeNumber chatMsg=${chatMessageId != null} action=$actionUrl",
        )

        NotificationDisplayManager.showNotification(
            context = this,
            type = type,
            title = title,
            body = body,
            animeId = animeId,
            episodeNumber = episodeNumber,
            actionUrl = actionUrl,
            actionLabel = data["actionLabel"],
            mediaType = data["mediaType"],
            mediaUrl = data["mediaUrl"],
            imageUrl = data["imageUrl"],
            referenceId = referenceId,
            campaign = data["campaign"],
            messageId = if (isChat) chatMessageId else null,
        )
    }
}
