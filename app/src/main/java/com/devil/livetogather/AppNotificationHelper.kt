package com.devil.livetogather

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import java.util.concurrent.ConcurrentHashMap

object AppNotificationHelper {
    const val CHANNEL_GENERAL = "livetogather_general_alerts_v2"
    const val CHANNEL_LIVE = "livetogather_live_alerts_v2"
    const val CHANNEL_PURCHASE = "livetogather_purchase_alerts_v2"
    const val CHANNEL_RECHARGE = "livetogather_recharge_alerts_v2"
    const val CHANNEL_REWARDS = "livetogather_reward_alerts_v2"
    const val CHANNEL_ADMIN_APPROVALS = "livetogather_admin_approvals_v2"

    private const val DEDUPE_PREFS = "livetogather_notif_dedupe"
    private const val DEDUPE_TTL_MS = 10 * 60 * 1000L // 10 minutes
    private val recentShownMsgIds = ConcurrentHashMap<String, Long>()

    private fun shouldSuppressDuplicate(context: Context, msgId: String?): Boolean {
        if (msgId.isNullOrBlank()) return false
        val now = System.currentTimeMillis()
        val prevMem = recentShownMsgIds[msgId]
        if (prevMem != null && (now - prevMem) < DEDUPE_TTL_MS) {
            return true
        }
        val prefs = context.getSharedPreferences(DEDUPE_PREFS, Context.MODE_PRIVATE)
        val prevDisk = prefs.getLong("seen_$msgId", 0L)
        if (prevDisk > 0L && (now - prevDisk) < DEDUPE_TTL_MS) {
            recentShownMsgIds[msgId] = prevDisk
            return true
        }
        recentShownMsgIds[msgId] = now
        val editor = prefs.edit().putLong("seen_$msgId", now)
        if (recentShownMsgIds.size > 120) {
            val cutoff = now - DEDUPE_TTL_MS
            recentShownMsgIds.entries.removeIf { it.value < cutoff }
        }
        editor.apply()
        return false
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            val audioAttributes = AudioAttributes.Builder()
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                .build()

            val adminChannel = NotificationChannel(
                CHANNEL_ADMIN_APPROVALS,
                "LiveTogather Admin Approvals",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Urgent high-priority pop-up alerts with sound & vibration for Admin Payment, VIP, and Verification Approvals"
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 450, 200, 450, 200, 450)
                setSound(soundUri, audioAttributes)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                enableLights(true)
            }

            val liveChannel = NotificationChannel(
                CHANNEL_LIVE,
                "LiveTogather Room Alerts",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Pop-up alerts with sound when followed hosts or friends go live"
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 350, 200, 350)
                setSound(soundUri, audioAttributes)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                enableLights(true)
            }

            val purchaseChannel = NotificationChannel(
                CHANNEL_PURCHASE,
                "LiveTogather Wallet & Inventory",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Receipts and confirmations for Diamonds & frame purchases"
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 250, 150, 250)
                setSound(soundUri, audioAttributes)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                enableLights(true)
            }

            val rechargeChannel = NotificationChannel(
                CHANNEL_RECHARGE,
                "LiveTogather Recharge & Receipts",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Verified recharge confirmations from LiveTogather & Recharge Assistant"
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 250, 150, 250)
                setSound(soundUri, audioAttributes)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                enableLights(true)
            }

            val rewardsChannel = NotificationChannel(
                CHANNEL_REWARDS,
                "LiveTogather Reward Assistant",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Reward Assistant alerts, gift receipts, bonuses, and milestone unlocks"
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 300, 150, 300)
                setSound(soundUri, audioAttributes)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                enableLights(true)
            }

            val generalChannel = NotificationChannel(
                CHANNEL_GENERAL,
                "LiveTogather Activity & Social",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Pop-up alerts with sound for likes, follows, room invites and messages"
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 300, 200, 300)
                setSound(soundUri, audioAttributes)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                enableLights(true)
            }

            nm.createNotificationChannel(liveChannel)
            nm.createNotificationChannel(purchaseChannel)
            nm.createNotificationChannel(rechargeChannel)
            nm.createNotificationChannel(rewardsChannel)
            nm.createNotificationChannel(generalChannel)
            nm.createNotificationChannel(adminChannel)
        }
    }

    fun showAdminApprovalNotification(
        context: Context,
        title: String,
        message: String,
        requestId: String? = null,
        targetTab: Int = 0
    ) {
        if (!hasNotificationPermission(context)) return
        ensureChannels(context)
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("OPEN_ADMIN_DASHBOARD", true)
            putExtra("ADMIN_DASHBOARD_TAB", targetTab)
            if (!requestId.isNullOrBlank()) {
                putExtra("ADMIN_REQUEST_ID", requestId)
            }
        }
        val notifId = if (!requestId.isNullOrBlank()) requestId.hashCode() else (System.currentTimeMillis() % 100000).toInt()
        val pendingIntent = PendingIntent.getActivity(
            context,
            notifId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val brandedTitle = "🛡️ LiveTogether Admin • $title"
        val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

        val builder = NotificationCompat.Builder(context, CHANNEL_ADMIN_APPROVALS)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(brandedTitle)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setSound(soundUri)
            .setVibrate(longArrayOf(0, 450, 200, 450, 200, 450))
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(pendingIntent)
            .setFullScreenIntent(pendingIntent, false)

        val notification = builder.build()
        nm.notify(notifId, notification)
    }

    fun showSystemNotification(
        context: Context,
        title: String,
        message: String,
        roomId: String? = null,
        chatPartnerUid: String? = null,
        isLiveAlert: Boolean = false,
        isPurchaseAlert: Boolean = false,
        giftId: String? = null,
        openInbox: Boolean = false,
        msgId: String? = null,
        viewTab: String? = null,
        deepLinkRoute: String? = null,
        isRechargeAlert: Boolean = false,
        isRewardAlert: Boolean = false
    ) {
        if (!hasNotificationPermission(context)) return
        if (shouldSuppressDuplicate(context, msgId)) return

        ensureChannels(context)
        val channelId = when {
            isRechargeAlert -> CHANNEL_RECHARGE
            isRewardAlert -> CHANNEL_REWARDS
            isLiveAlert -> CHANNEL_LIVE
            isPurchaseAlert -> CHANNEL_PURCHASE
            else -> CHANNEL_GENERAL
        }
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            if (!roomId.isNullOrBlank()) {
                putExtra("ROOM_ID", roomId)
                putExtra("extra_room_id", roomId)
                putExtra("roomId", roomId)
            }
            if (!chatPartnerUid.isNullOrBlank()) {
                putExtra("OPEN_CHAT_USER_ID", chatPartnerUid)
                putExtra("senderId", chatPartnerUid)
                putExtra("chatPartnerUid", chatPartnerUid)
            }
            if (openInbox || !viewTab.isNullOrBlank() || !deepLinkRoute.isNullOrBlank()) {
                putExtra("OPEN_INBOX", true)
            }
            if (!msgId.isNullOrBlank()) {
                putExtra("INBOX_MSG_ID", msgId)
            }
            if (!viewTab.isNullOrBlank()) {
                putExtra("INBOX_VIEW_TAB", viewTab)
            }
            if (!deepLinkRoute.isNullOrBlank()) {
                putExtra("DEEP_LINK_ROUTE", deepLinkRoute)
            }
        }
        val stableNotificationId = if (!msgId.isNullOrBlank()) {
            msgId.hashCode()
        } else {
            (System.currentTimeMillis() % 100000).toInt()
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            stableNotificationId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Ensure title prominently mentions LiveTogather (or Recharge/Reward Assistant)
        val brandedTitle = if (
            title.contains("LiveTogather", ignoreCase = true) ||
            title.contains("Recharge Assistant", ignoreCase = true) ||
            title.contains("Reward Assistant", ignoreCase = true)
        ) {
            title
        } else {
            "LiveTogather • $title"
        }

        val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(brandedTitle)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setSound(soundUri)
            .setVibrate(longArrayOf(0, 300, 150, 300))
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(pendingIntent)

        val thumbnailResId = giftId?.let(::giftThumbnailResourceId)
        if (thumbnailResId != null && thumbnailResId != 0) {
            val bitmap = BitmapFactory.decodeResource(context.resources, thumbnailResId)
            if (bitmap != null) {
                builder.setLargeIcon(bitmap)
                    .setStyle(
                        NotificationCompat.BigPictureStyle()
                            .bigPicture(bitmap)
                            .bigLargeIcon(bitmap)
                            .setSummaryText(message)
                    )
            }
        }

        val notification = builder.build()
        nm.notify(stableNotificationId, notification)
    }

    fun showEventHubNotification(
        context: Context,
        title: String,
        message: String,
        roomId: String? = null
    ) {
        if (!hasNotificationPermission(context)) return
        ensureChannels(context)
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("OPEN_EVENT_HUB", true)
            if (!roomId.isNullOrBlank()) {
                putExtra("ROOM_ID", roomId)
                putExtra("extra_room_id", roomId)
            }
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            888001,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val brandedTitle = "🏆 LiveTogather Event Hub • $title"
        val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

        val builder = NotificationCompat.Builder(context, CHANNEL_LIVE)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(brandedTitle)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setSound(soundUri)
            .setVibrate(longArrayOf(0, 400, 200, 400))
            .setCategory(NotificationCompat.CATEGORY_EVENT)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(pendingIntent)

        val notification = builder.build()
        nm.notify(888001, notification)
    }
}
