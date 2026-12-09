package com.r3ap3redit.anisurgex.notifications

import androidx.core.net.toUri
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.atomic.AtomicInteger
import androidx.core.app.NotificationCompat
import com.r3ap3redit.anisurgex.MainActivity
import com.r3ap3redit.anisurgex.R
import com.r3ap3redit.anisurgex.utils.hasNotificationPermission

object NotificationDisplayManager {

    private const val NOTIF_ID_BASE = 3000
    private val nextRequestCode = AtomicInteger((System.currentTimeMillis() and 0x1FFFFFFF).toInt())

    fun showNotification(
        context: Context,
        type: String,
        title: String,
        body: String,
        animeId: String? = null,
        episodeNumber: Int? = null,
        actionUrl: String? = null,
        actionLabel: String? = null,
        mediaType: String? = null,
        mediaUrl: String? = null,
        imageUrl: String? = null,
        referenceId: String? = null,
        campaign: String? = null,
        messageId: String? = null,
    ) {
        if (!hasNotificationPermission()) return
        NotificationChannels.createAll(context)

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val normalizedType = type.uppercase().replace('-', '_')
        val channelId = when (normalizedType) {
            "NEW_EPISODE" -> NotificationChannels.NEW_EPISODE
            "CHAT", "CHAT_REPLY", "CHAT_MENTION", "CHAT_PINNED", "CHAT_ANNOUNCEMENT" -> NotificationChannels.CHAT
            "DONATION" -> NotificationChannels.DONATION
            "ANNOUNCEMENT" -> NotificationChannels.ANNOUNCEMENT
            "MAINTENANCE" -> NotificationChannels.MAINTENANCE
            else -> NotificationChannels.ANNOUNCEMENT
        }

        val isChat = normalizedType in setOf("CHAT", "CHAT_REPLY", "CHAT_MENTION", "CHAT_PINNED", "CHAT_ANNOUNCEMENT")
        // Chat highlight id only — never promote referenceId to messageId (that forced
        // episode/dev notifications into community chat on tap).
        val chatMessageId = if (isChat) {
            messageId?.takeIf { it.isNotBlank() } ?: messageIdFromUrl(actionUrl)
        } else {
            null
        }
        val deepLink = buildDeepLink(normalizedType, animeId, episodeNumber, actionUrl, chatMessageId)
        // Unique request codes so PendingIntent extras aren't reused/stale across types.
        val notifId = NOTIF_ID_BASE + (
            (chatMessageId ?: referenceId ?: "$normalizedType|$animeId|$episodeNumber|$title")
                .hashCode() and 0xFFFF
            )
        // Reserve a small block: content uses N, chat action N+1 and episode action N+2.
        // Incrementing by one made the next notification's content PendingIntent collide with
        // the previous notification's action PendingIntent, which could open the wrong message.
        val requestCode = nextRequestCode.getAndAdd(4)

        val intent = Intent(Intent.ACTION_VIEW, (deepLink).toUri(), context, MainActivity::class.java).apply {
            // NEW_TASK: required from NotificationService context when process was dead.
            // CLEAR_TOP|SINGLE_TOP: deliver via onNewIntent when MainActivity is already alive.
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra("type", normalizedType)
            putExtra("title", title)
            putExtra("body", body)
            animeId?.let { putExtra("animeId", it) }
            episodeNumber?.let { putExtra("episodeNumber", it.toString()) }
            putExtra("actionUrl", deepLink)
            actionLabel?.let { putExtra("actionLabel", it) }
            mediaType?.let { putExtra("mediaType", it) }
            mediaUrl?.let { putExtra("mediaUrl", it) }
            imageUrl?.let { putExtra("imageUrl", it) }
            referenceId?.let { putExtra("referenceId", it) }
            campaign?.let { putExtra("campaign", it) }
            chatMessageId?.let { putExtra("messageId", it) }
        }

        val pendingIntent = PendingIntent.getActivity(
            context, requestCode, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOnlyAlertOnce(true)

        loadBitmap(imageUrl)?.let { bitmap ->
            builder.setLargeIcon(bitmap)
            builder.setStyle(
                NotificationCompat.BigPictureStyle()
                    .bigPicture(bitmap)
                    .bigLargeIcon(null as Bitmap?)
                    .setSummaryText(body)
            )
        }

        when (normalizedType) {
            "CHAT", "CHAT_REPLY", "CHAT_MENTION", "CHAT_PINNED", "CHAT_ANNOUNCEMENT" -> {
                builder.setPriority(NotificationCompat.PRIORITY_HIGH)
                val chatIntent = Intent(Intent.ACTION_VIEW, (deepLink).toUri(), context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    putExtra("type", normalizedType)
                    putExtra("actionUrl", deepLink)
                    chatMessageId?.let { putExtra("messageId", it) }
                }
                val chatPending = PendingIntent.getActivity(
                    context, requestCode + 1, chatIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                builder.addAction(0, actionLabel ?: if (chatMessageId != null) "Open Message" else "Open Chat", chatPending)
            }
            "NEW_EPISODE", "WATCH", "EPISODE", "RELEASE", "NEW_RELEASE" -> {
                builder.setPriority(NotificationCompat.PRIORITY_HIGH)
                if (animeId != null) {
                    val watchUri = "anisurgex://anime/$animeId/episode/${episodeNumber ?: 1}"
                    val watchIntent = Intent(Intent.ACTION_VIEW, (watchUri).toUri(), context, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                            Intent.FLAG_ACTIVITY_SINGLE_TOP or
                            Intent.FLAG_ACTIVITY_CLEAR_TOP
                        putExtra("type", "NEW_EPISODE")
                        putExtra("title", title)
                        putExtra("body", body)
                        putExtra("animeId", animeId)
                        putExtra("episodeNumber", (episodeNumber ?: 1).toString())
                        putExtra("actionUrl", watchUri)
                        actionLabel?.let { putExtra("actionLabel", it) }
                        mediaType?.let { putExtra("mediaType", it) }
                        mediaUrl?.let { putExtra("mediaUrl", it) }
                        imageUrl?.let { putExtra("imageUrl", it) }
                        referenceId?.let { putExtra("referenceId", it) }
                        campaign?.let { putExtra("campaign", it) }
                    }
                    val watchPending = PendingIntent.getActivity(
                        context, requestCode + 2, watchIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    builder.addAction(0, actionLabel ?: "Watch Now", watchPending)
                }
            }
            "DONATION" -> builder.setPriority(NotificationCompat.PRIORITY_DEFAULT)
            "ANNOUNCEMENT", "DEV", "ADMIN", "BROADCAST", "CUSTOM" ->
                builder.setPriority(NotificationCompat.PRIORITY_DEFAULT)
            "MAINTENANCE" -> builder.setPriority(NotificationCompat.PRIORITY_LOW)
        }

        manager.notify(notifId, builder.build())
    }

    private fun loadBitmap(imageUrl: String?): Bitmap? {
        if (imageUrl.isNullOrBlank() || !imageUrl.startsWith("http", ignoreCase = true)) return null
        return runCatching {
            val connection = URL(imageUrl).openConnection() as HttpURLConnection
            connection.connectTimeout = 5_000
            connection.readTimeout = 5_000
            connection.instanceFollowRedirects = true
            val opts = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
            }
            connection.inputStream.use { BitmapFactory.decodeStream(it, null, opts) }
            val targetW = 512
            val targetH = 512
            val scaleFactor = maxOf(opts.outWidth / targetW, opts.outHeight / targetH).coerceAtLeast(1)
            val opts2 = BitmapFactory.Options().apply {
                inSampleSize = scaleFactor
                inPreferredConfig = Bitmap.Config.RGB_565
            }
            val conn2 = URL(imageUrl).openConnection() as HttpURLConnection
            conn2.connectTimeout = 5_000
            conn2.readTimeout = 5_000
            conn2.instanceFollowRedirects = true
            conn2.inputStream.use { BitmapFactory.decodeStream(it, null, opts2) }
        }.getOrNull()
    }

    private fun buildDeepLink(
        type: String,
        animeId: String?,
        episodeNumber: Int?,
        actionUrl: String?,
        messageId: String?,
    ): String {
        // The id on this notification payload is authoritative. Reusing a server-provided
        // chat URL here can retain another notification's query value through PendingIntent
        // matching and make a mention jump to a nearby/random message.
        if (type in setOf("CHAT", "CHAT_REPLY", "CHAT_MENTION", "CHAT_PINNED", "CHAT_ANNOUNCEMENT")) {
            return if (!messageId.isNullOrBlank()) {
                "anisurgex://chat?messageId=${Uri.encode(messageId)}"
            } else {
                "anisurgex://chat"
            }
        }
        if (!actionUrl.isNullOrBlank()) {
            // Prefer type-correct deep links when actionUrl is a generic announcement/home link
            // but we have episode fields (common FCM payload shape).
            val actionLooksGeneric = actionUrl.contains("://announcement", ignoreCase = true) ||
                actionUrl.contains("://home", ignoreCase = true) ||
                actionUrl.equals("anisurgex://", ignoreCase = true) ||
                actionUrl.equals("anisurge://", ignoreCase = true)
            if (!actionLooksGeneric) return actionUrl
        }
        return when {
            animeId != null && episodeNumber != null ->
                "anisurgex://anime/$animeId/episode/$episodeNumber"
            animeId != null -> "anisurgex://anime/$animeId"
            type == "DONATION" -> "anisurgex://donate"
            type == "MAINTENANCE" -> "anisurgex://maintenance"
            type == "DEV" || type == "ADMIN" || type == "BROADCAST" || type == "CUSTOM" ||
                type == "ANNOUNCEMENT" || type == "ANNOUNCEMENTS" ->
                "anisurgex://announcement"
            else -> "anisurgex://announcement"
        }
    }

    private fun messageIdFromUrl(actionUrl: String?): String? {
        if (actionUrl.isNullOrBlank()) return null
        return runCatching {
            val uri = (actionUrl).toUri()
            uri.getQueryParameter("messageId") ?: uri.getQueryParameter("message_id")
        }.getOrNull()?.takeIf { it.isNotBlank() }
    }
}
