package com.devil.livetogather

import android.content.Context
import android.util.Log
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

class LiveTogatherFirebaseMessagingService : FirebaseMessagingService() {

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)
        Log.d(TAG, "FCM Message received from: " + remoteMessage.from)

        val data = remoteMessage.data
        val msgType = data["type"].orEmpty()

        if (msgType == "PRIVATE_CALL_INCOMING") {
            val callIntent = android.content.Intent(applicationContext, IncomingCallService::class.java).apply {
                putExtra(IncomingCallService.EXTRA_CALL_ID, data["callId"].orEmpty())
                putExtra(IncomingCallService.EXTRA_CHANNEL_NAME, data["channelName"].orEmpty())
                putExtra(IncomingCallService.EXTRA_CALLER_UID, data["callerUid"].orEmpty())
                putExtra(IncomingCallService.EXTRA_CALLER_NAME, data["callerName"].orEmpty())
                putExtra(IncomingCallService.EXTRA_CALLER_PHOTO, data["callerPhoto"].orEmpty())
                putExtra(IncomingCallService.EXTRA_RECEIVER_UID, data["receiverUid"].orEmpty())
            }
            androidx.core.content.ContextCompat.startForegroundService(applicationContext, callIntent)
            return
        }

        if (msgType == "PRIVATE_CALL_CANCEL") {
            val stopIntent = android.content.Intent(applicationContext, IncomingCallService::class.java).apply {
                action = IncomingCallService.ACTION_STOP_RINGING
            }
            applicationContext.startService(stopIntent)
            return
        }

        val roomId = data["roomId"] ?: data["room_id"] ?: ""
        val senderId = data["senderId"] ?: data["sender_id"] ?: data["chatUserId"] ?: data["partnerUid"] ?: ""
        val msgId = data["msgId"] ?: data["eventId"] ?: ""
        val deepLinkRoute = data["deepLinkRoute"].orEmpty()
        val viewTab = data["viewTab"].orEmpty()

        val rawTitle = remoteMessage.notification?.title
            ?: data["title"]
            ?: "Live Room Alert!"
        val rawBody = remoteMessage.notification?.body
            ?: data["body"]
            ?: data["message"]
            ?: "Greetings from LiveTogather! A host you follow is now live. Tap to join!"

        val upperType = msgType.uppercase()
        val isRecharge = upperType == "RECHARGE_OFFICIAL" || upperType == "RECHARGE_ASSISTANT"
        val isReward = upperType == "REWARD_ASSISTANT" || upperType == "ASSISTANT_REWARD" || upperType == "LEVEL_UP"
        val isGift = upperType == "GIFT_RECEIVED" || upperType == "GIFT_REWARD" || upperType == "CREATOR_EARNING"
        val openInbox = isRecharge || isReward || isGift || deepLinkRoute.startsWith("inbox")
        val resolvedViewTab = viewTab.ifBlank {
            when {
                isRecharge -> "recharge"
                isGift -> "gifts"
                isReward -> "rewards"
                else -> ""
            }
        }
        val resolvedRoute = deepLinkRoute.ifBlank {
            if (resolvedViewTab.isNotBlank()) "inbox/$resolvedViewTab" else ""
        }

        val isLive = !openInbox && (rawTitle.contains("LIVE", ignoreCase = true) || rawBody.contains("LIVE", ignoreCase = true))
        val isPurchase = isRecharge || rawTitle.contains("Diamond", ignoreCase = true) || rawTitle.contains("Coin", ignoreCase = true)
        val giftId = data["giftId"].orEmpty()

        AppNotificationHelper.showSystemNotification(
            context = applicationContext,
            title = rawTitle,
            message = rawBody,
            roomId = if (openInbox) null else roomId.ifBlank { null },
            chatPartnerUid = if (openInbox) null else senderId.ifBlank { null },
            isLiveAlert = isLive,
            isPurchaseAlert = isPurchase,
            giftId = giftId.ifBlank { null },
            openInbox = openInbox,
            msgId = msgId.ifBlank { null },
            viewTab = resolvedViewTab.ifBlank { null },
            deepLinkRoute = resolvedRoute.ifBlank { null },
            isRechargeAlert = isRecharge,
            isRewardAlert = isReward || isGift
        )
    }

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        Log.d(TAG, "New FCM Registration Token: " + token)
        val prefs = getSharedPreferences("livetogather_user_prefs", Context.MODE_PRIVATE)
        prefs.edit().putString("fcm_token", token).apply()

        val uid = prefs.getString("user_uid", "") ?: ""
        if (uid.isNotBlank()) {
            com.google.firebase.firestore.FirebaseFirestore.getInstance()
                .collection("users").document(uid).update("fcmToken", token)
                .addOnFailureListener { error ->
                    Log.e(TAG, "Failed to upload new FCM token.", error)
                }
        }
    }

    companion object {
        private const val TAG = "FCMService"
    }
}
