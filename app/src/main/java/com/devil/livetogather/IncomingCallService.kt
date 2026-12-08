package com.devil.livetogather

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration

class IncomingCallService : Service() {

    private var mediaPlayer: MediaPlayer? = null
    private var vibrator: Vibrator? = null
    private var callListener: ListenerRegistration? = null
    private val timeoutHandler = Handler(Looper.getMainLooper())
    private var activeCallId: String = ""

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP_RINGING) {
            stopSelfCleanly()
            return START_NOT_STICKY
        }

        val callId = intent?.getStringExtra(EXTRA_CALL_ID).orEmpty()
        val channelName = intent?.getStringExtra(EXTRA_CHANNEL_NAME).orEmpty()
        val callerUid = intent?.getStringExtra(EXTRA_CALLER_UID).orEmpty()
        val callerName = intent?.getStringExtra(EXTRA_CALLER_NAME).orEmpty().ifBlank { "LiveTogather User" }
        val callerPhoto = intent?.getStringExtra(EXTRA_CALLER_PHOTO).orEmpty()
        val receiverUid = intent?.getStringExtra(EXTRA_RECEIVER_UID).orEmpty()

        if (callId.isBlank() || channelName.isBlank()) {
            stopSelfCleanly()
            return START_NOT_STICKY
        }

        activeCallId = callId
        ensureCallChannel()

        val fullScreenIntent = Intent(this, IncomingCallActivity::class.java).apply {
            this.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_USER_ACTION or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_CALL_ID, callId)
            putExtra(EXTRA_CHANNEL_NAME, channelName)
            putExtra(EXTRA_CALLER_UID, callerUid)
            putExtra(EXTRA_CALLER_NAME, callerName)
            putExtra(EXTRA_CALLER_PHOTO, callerPhoto)
            putExtra(EXTRA_RECEIVER_UID, receiverUid)
        }
        val fullScreenPendingIntent = PendingIntent.getActivity(
            this,
            callId.hashCode(),
            fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val acceptIntent = Intent(this, CallActionReceiver::class.java).apply {
            action = CallActionReceiver.ACTION_ACCEPT_CALL
            putExtra(EXTRA_CALL_ID, callId)
            putExtra(EXTRA_CHANNEL_NAME, channelName)
            putExtra(EXTRA_CALLER_UID, callerUid)
            putExtra(EXTRA_CALLER_NAME, callerName)
            putExtra(EXTRA_CALLER_PHOTO, callerPhoto)
            putExtra(EXTRA_RECEIVER_UID, receiverUid)
        }
        val acceptPendingIntent = PendingIntent.getBroadcast(
            this,
            (callId + "_accept").hashCode(),
            acceptIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val declineIntent = Intent(this, CallActionReceiver::class.java).apply {
            action = CallActionReceiver.ACTION_DECLINE_CALL
            putExtra(EXTRA_CALL_ID, callId)
        }
        val declinePendingIntent = PendingIntent.getBroadcast(
            this,
            (callId + "_decline").hashCode(),
            declineIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(this, CHANNEL_INCOMING_CALL)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Incoming VIP Voice Call")
            .setContentText("$callerName is calling you...")
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setFullScreenIntent(fullScreenPendingIntent, true)
            .setContentIntent(fullScreenPendingIntent)
            .addAction(android.R.drawable.ic_menu_call, "Accept", acceptPendingIntent)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Decline", declinePendingIntent)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_SHORT_SERVICE
                } else {
                    0
                }
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }

        startRinging()
        listenForRemoteCancel(callId)

        timeoutHandler.removeCallbacksAndMessages(null)
        timeoutHandler.postDelayed({
            stopSelfCleanly()
        }, 45_000L)

        return START_NOT_STICKY
    }

    private fun ensureCallChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val existing = nm.getNotificationChannel(CHANNEL_INCOMING_CALL)
            if (existing == null) {
                val channel = NotificationChannel(
                    CHANNEL_INCOMING_CALL,
                    "Incoming Private Calls",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Full-screen incoming VIP private voice calls"
                    lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                    enableVibration(true)
                    setSound(null, null)
                }
                nm.createNotificationChannel(channel)
            }
        }
    }

    private fun startRinging() {
        try {
            mediaPlayer?.stop()
            mediaPlayer?.release()
            val ringUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            mediaPlayer = MediaPlayer().apply {
                setDataSource(applicationContext, ringUri)
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                isLooping = true
                prepare()
                start()
            }
        } catch (_: Exception) {}

        try {
            vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            val pattern = longArrayOf(0, 800, 600)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createWaveform(pattern, 0))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(pattern, 0)
            }
        } catch (_: Exception) {}
    }

    private fun listenForRemoteCancel(callId: String) {
        callListener?.remove()
        callListener = FirebaseFirestore.getInstance()
            .collection("private_calls")
            .document(callId)
            .addSnapshotListener { snap, _ ->
                val status = snap?.getString("status") ?: return@addSnapshotListener
                if (status != "ringing") {
                    stopSelfCleanly()
                }
            }
    }

    private fun stopSelfCleanly() {
        timeoutHandler.removeCallbacksAndMessages(null)
        callListener?.remove()
        callListener = null
        try { mediaPlayer?.stop() } catch (_: Exception) {}
        try { mediaPlayer?.release() } catch (_: Exception) {}
        mediaPlayer = null
        try { vibrator?.cancel() } catch (_: Exception) {}
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        timeoutHandler.removeCallbacksAndMessages(null)
        callListener?.remove()
        try { mediaPlayer?.stop() } catch (_: Exception) {}
        try { mediaPlayer?.release() } catch (_: Exception) {}
        try { vibrator?.cancel() } catch (_: Exception) {}
        super.onDestroy()
    }

    companion object {
        const val CHANNEL_INCOMING_CALL = "livetogather_incoming_calls_v1"
        const val NOTIFICATION_ID = 99011
        const val ACTION_STOP_RINGING = "com.devil.livetogather.STOP_RINGING"
        const val EXTRA_CALL_ID = "extra_call_id"
        const val EXTRA_CHANNEL_NAME = "extra_channel_name"
        const val EXTRA_CALLER_UID = "extra_caller_uid"
        const val EXTRA_CALLER_NAME = "extra_caller_name"
        const val EXTRA_CALLER_PHOTO = "extra_caller_photo"
        const val EXTRA_RECEIVER_UID = "extra_receiver_uid"
    }
}
