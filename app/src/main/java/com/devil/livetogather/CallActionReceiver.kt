package com.devil.livetogather

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.google.firebase.firestore.FirebaseFirestore

class CallActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val db = FirebaseFirestore.getInstance()
        val callId = intent.getStringExtra(IncomingCallService.EXTRA_CALL_ID).orEmpty()
        context.stopService(Intent(context, IncomingCallService::class.java))

        if (callId.isBlank()) return

        when (intent.action) {
            ACTION_ACCEPT_CALL -> {
                PrivateCallRepository.updateCallStatus(db, callId, "accepted")
                val mainIntent = Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    putExtra(IncomingCallService.EXTRA_CALL_ID, callId)
                    putExtra(IncomingCallService.EXTRA_CHANNEL_NAME, intent.getStringExtra(IncomingCallService.EXTRA_CHANNEL_NAME).orEmpty())
                    putExtra(IncomingCallService.EXTRA_CALLER_UID, intent.getStringExtra(IncomingCallService.EXTRA_CALLER_UID).orEmpty())
                    putExtra(IncomingCallService.EXTRA_CALLER_NAME, intent.getStringExtra(IncomingCallService.EXTRA_CALLER_NAME).orEmpty())
                    putExtra(IncomingCallService.EXTRA_CALLER_PHOTO, intent.getStringExtra(IncomingCallService.EXTRA_CALLER_PHOTO).orEmpty())
                    putExtra(IncomingCallService.EXTRA_RECEIVER_UID, intent.getStringExtra(IncomingCallService.EXTRA_RECEIVER_UID).orEmpty())
                }
                context.startActivity(mainIntent)
            }
            ACTION_DECLINE_CALL -> {
                PrivateCallRepository.updateCallStatus(db, callId, "declined")
            }
        }
    }

    companion object {
        const val ACTION_ACCEPT_CALL = "com.devil.livetogather.ACTION_ACCEPT_CALL"
        const val ACTION_DECLINE_CALL = "com.devil.livetogather.ACTION_DECLINE_CALL"
    }
}
