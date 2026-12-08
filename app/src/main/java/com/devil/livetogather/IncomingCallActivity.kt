package com.devil.livetogather

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.DisposableEffect
import com.google.firebase.firestore.FirebaseFirestore

class IncomingCallActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
            val km = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
            km?.requestDismissKeyguard(this, null)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                    WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
            )
        }

        val callId = intent.getStringExtra(IncomingCallService.EXTRA_CALL_ID).orEmpty()
        val channelName = intent.getStringExtra(IncomingCallService.EXTRA_CHANNEL_NAME).orEmpty()
        val callerUid = intent.getStringExtra(IncomingCallService.EXTRA_CALLER_UID).orEmpty()
        val callerName = intent.getStringExtra(IncomingCallService.EXTRA_CALLER_NAME).orEmpty().ifBlank { "LiveTogather User" }
        val callerPhoto = intent.getStringExtra(IncomingCallService.EXTRA_CALLER_PHOTO).orEmpty()
        val receiverUid = intent.getStringExtra(IncomingCallService.EXTRA_RECEIVER_UID).orEmpty()

        if (callId.isBlank() || channelName.isBlank()) {
            finish()
            return
        }

        val session = PrivateCallSession(
            callId = callId,
            channelName = channelName,
            callerUid = callerUid,
            callerName = callerName,
            callerPhoto = callerPhoto,
            receiverUid = receiverUid,
            status = "ringing"
        )

        val db = FirebaseFirestore.getInstance()

        setContent {
            DisposableEffect(callId) {
                val reg = db.collection("private_calls").document(callId)
                    .addSnapshotListener { snap, _ ->
                        val status = snap?.getString("status") ?: return@addSnapshotListener
                        if (status != "ringing") {
                            stopService(Intent(this@IncomingCallActivity, IncomingCallService::class.java))
                            finish()
                        }
                    }
                onDispose { reg.remove() }
            }

            IncomingCallInAppOverlay(
                callSession = session,
                onAccept = {
                    PrivateCallRepository.updateCallStatus(db, callId, "accepted")
                    stopService(Intent(this@IncomingCallActivity, IncomingCallService::class.java))
                    val mainIntent = Intent(this@IncomingCallActivity, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                        putExtra(IncomingCallService.EXTRA_CALL_ID, callId)
                        putExtra(IncomingCallService.EXTRA_CHANNEL_NAME, channelName)
                        putExtra(IncomingCallService.EXTRA_CALLER_UID, callerUid)
                        putExtra(IncomingCallService.EXTRA_CALLER_NAME, callerName)
                        putExtra(IncomingCallService.EXTRA_CALLER_PHOTO, callerPhoto)
                        putExtra(IncomingCallService.EXTRA_RECEIVER_UID, receiverUid)
                    }
                    startActivity(mainIntent)
                    finish()
                },
                onDecline = {
                    PrivateCallRepository.updateCallStatus(db, callId, "declined")
                    stopService(Intent(this@IncomingCallActivity, IncomingCallService::class.java))
                    finish()
                }
            )
        }
    }
}
