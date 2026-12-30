package com.devil.livetogather

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.devil.livetogather.agora.AgoraVoiceManager
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.delay

data class CallPermissionState(
    val pairId: String = "",
    val requesterUid: String = "",
    val requesterName: String = "",
    val requesterPhoto: String = "",
    val receiverUid: String = "",
    val receiverName: String = "",
    val status: String = "none", // "none", "pending", "accepted", "declined"
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
)

data class PrivateCallSession(
    val callId: String = "",
    val channelName: String = "",
    val callerUid: String = "",
    val callerName: String = "",
    val callerPhoto: String = "",
    val callerLevel: Int = 1,
    val callerVipLevel: Int = 0,
    val receiverUid: String = "",
    val receiverName: String = "",
    val receiverPhoto: String = "",
    val status: String = "ringing", // "ringing", "accepted", "declined", "ended", "missed"
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
)

object PrivateCallRepository {
    fun pairIdFor(uid1: String, uid2: String): String =
        listOf(uid1.trim(), uid2.trim()).sorted().joinToString("_")

    fun parsePermission(doc: DocumentSnapshot?): CallPermissionState? {
        if (doc == null || !doc.exists()) return null
        return CallPermissionState(
            pairId = doc.getString("pairId") ?: doc.id,
            requesterUid = doc.getString("requesterUid") ?: "",
            requesterName = doc.getString("requesterName") ?: "",
            requesterPhoto = doc.getString("requesterPhoto") ?: "",
            receiverUid = doc.getString("receiverUid") ?: "",
            receiverName = doc.getString("receiverName") ?: "",
            status = doc.getString("status") ?: "none",
            createdAt = doc.getLong("createdAt") ?: 0L,
            updatedAt = doc.getLong("updatedAt") ?: 0L
        )
    }

    fun parseCallSession(doc: DocumentSnapshot?): PrivateCallSession? {
        if (doc == null || !doc.exists()) return null
        return PrivateCallSession(
            callId = doc.getString("callId") ?: doc.id,
            channelName = doc.getString("channelName") ?: "",
            callerUid = doc.getString("callerUid") ?: "",
            callerName = doc.getString("callerName") ?: "",
            callerPhoto = doc.getString("callerPhoto") ?: "",
            callerLevel = (doc.getLong("callerLevel") ?: 1L).toInt(),
            callerVipLevel = (doc.getLong("callerVipLevel") ?: 0L).toInt(),
            receiverUid = doc.getString("receiverUid") ?: "",
            receiverName = doc.getString("receiverName") ?: "",
            receiverPhoto = doc.getString("receiverPhoto") ?: "",
            status = doc.getString("status") ?: "ringing",
            createdAt = doc.getLong("createdAt") ?: 0L,
            updatedAt = doc.getLong("updatedAt") ?: 0L
        )
    }

    fun sendPermissionRequest(
        db: FirebaseFirestore,
        currentUser: UserProfile,
        partner: UserProfile,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        val pairId = pairIdFor(currentUser.uid, partner.uid)
        val now = System.currentTimeMillis()
        val data = mapOf(
            "pairId" to pairId,
            "requesterUid" to currentUser.uid,
            "requesterName" to currentUser.name,
            "requesterPhoto" to currentUser.photo,
            "receiverUid" to partner.uid,
            "receiverName" to partner.name,
            "status" to "pending",
            "createdAt" to now,
            "updatedAt" to now
        )
        db.collection("call_permissions").document(pairId)
            .set(data, SetOptions.merge())
            .addOnSuccessListener { onSuccess() }
            .addOnFailureListener { e -> onError(e.message ?: "Failed to send call permission request") }
    }

    fun respondPermissionRequest(
        db: FirebaseFirestore,
        pairId: String,
        accept: Boolean,
        onSuccess: () -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        val status = if (accept) "accepted" else "declined"
        db.collection("call_permissions").document(pairId)
            .update(
                mapOf(
                    "status" to status,
                    "updatedAt" to System.currentTimeMillis()
                )
            )
            .addOnSuccessListener { onSuccess() }
            .addOnFailureListener { e -> onError(e.message ?: "Failed to update request") }
    }

    fun startPrivateCall(
        db: FirebaseFirestore,
        caller: UserProfile,
        receiver: UserProfile,
        onSuccess: (PrivateCallSession) -> Unit,
        onError: (String) -> Unit
    ) {
        if (caller.blockedUserIds.contains(receiver.uid) || receiver.blockedUserIds.contains(caller.uid)) {
            onError("Cannot place a call to this user.")
            return
        }
        // Verify live block list on receiver document before ringing
        db.collection("users").document(receiver.uid).get()
            .addOnSuccessListener { recDoc ->
                @Suppress("UNCHECKED_CAST")
                val recBlocked = (recDoc.get("blockedUserIds") as? List<String>).orEmpty()
                if (recBlocked.contains(caller.uid)) {
                    onError("Cannot place a call to this user.")
                    return@addOnSuccessListener
                }
                val now = System.currentTimeMillis()
                val pairId = pairIdFor(caller.uid, receiver.uid)
                val callId = "call_${pairId}_$now"
                val channelName = "lt_priv_$now"
                val callerLevel = maxOf(caller.getEffectiveWealthLevel(), caller.getEffectiveCharmLevel(), caller.level)
                val session = PrivateCallSession(
                    callId = callId,
                    channelName = channelName,
                    callerUid = caller.uid,
                    callerName = caller.name,
                    callerPhoto = caller.photo,
                    callerLevel = callerLevel,
                    callerVipLevel = caller.getVipLevel(),
                    receiverUid = receiver.uid,
                    receiverName = receiver.name,
                    receiverPhoto = receiver.photo,
                    status = "ringing",
                    createdAt = now,
                    updatedAt = now
                )
                val payload = mapOf(
                    "callId" to session.callId,
                    "channelName" to session.channelName,
                    "callerUid" to session.callerUid,
                    "callerName" to session.callerName,
                    "callerPhoto" to session.callerPhoto,
                    "callerLevel" to session.callerLevel,
                    "callerVipLevel" to session.callerVipLevel,
                    "receiverUid" to session.receiverUid,
                    "receiverName" to session.receiverName,
                    "receiverPhoto" to session.receiverPhoto,
                    "status" to session.status,
                    "createdAt" to session.createdAt,
                    "updatedAt" to session.updatedAt
                )
                db.collection("private_calls").document(callId)
                    .set(payload)
                    .addOnSuccessListener { onSuccess(session) }
                    .addOnFailureListener { e -> onError(e.message ?: "Failed to start private call") }
            }
            .addOnFailureListener { e -> onError(e.message ?: "Failed to verify call eligibility") }
    }

    fun logMissedCall(db: FirebaseFirestore, session: PrivateCallSession) {
        if (session.callerUid.isBlank() || session.receiverUid.isBlank()) return
        val now = System.currentTimeMillis()
        val matchId = pairIdFor(session.callerUid, session.receiverUid)
        val msgId = "missed_${session.callId}"
        val missedText = "📵 Missed voice call from ${session.callerName.ifBlank { "User" }}"
        val msgPayload = mapOf(
            "id" to msgId,
            "senderId" to session.callerUid,
            "senderName" to session.callerName,
            "text" to missedText,
            "type" to "missed_call",
            "timestamp" to now,
            "isRead" to false
        )
        db.collection("matches").document(matchId)
            .collection("messages").document(msgId)
            .set(msgPayload)
        db.collection("matches").document(matchId)
            .set(
                mapOf(
                    "users" to listOf(session.callerUid, session.receiverUid),
                    "lastMessage" to missedText,
                    "lastMessageTime" to now,
                    "lastSenderId" to session.callerUid
                ),
                com.google.firebase.firestore.SetOptions.merge()
            )
        db.collection("users").document(session.receiverUid)
            .collection("notifications").document(msgId)
            .set(
                mapOf(
                    "id" to msgId,
                    "targetUserId" to session.receiverUid,
                    "senderId" to session.callerUid,
                    "senderName" to session.callerName,
                    "senderPhoto" to session.callerPhoto,
                    "type" to "missed_call",
                    "title" to "📵 Missed Voice Call",
                    "message" to "You missed a call from ${session.callerName.ifBlank { "User" }}.",
                    "timestamp" to now,
                    "isRead" to false
                )
            )
    }

    fun updateCallStatus(db: FirebaseFirestore, callId: String, status: String) {
        if (callId.isBlank()) return
        db.collection("private_calls").document(callId)
            .update(
                mapOf(
                    "status" to status,
                    "updatedAt" to System.currentTimeMillis()
                )
            )
    }
}

@Composable
fun PremiumTopBarCallButton(
    isUnlocked: Boolean,
    permissionStatus: String,
    hasIncomingRequest: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "callIconPulse")
    val glowAlpha by infiniteTransition.animateFloat(
        initialValue = 0.55f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glowAlpha"
    )
    val iconScale by infiniteTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "iconScale"
    )

    val gradientColors = when {
        !isUnlocked -> listOf(Color(0xFF475569), Color(0xFF334155))
        permissionStatus == "accepted" -> listOf(Color(0xFF10B981), Color(0xFF059669), Color(0xFF34D399))
        hasIncomingRequest -> listOf(Color(0xFFF59E0B), Color(0xFFEC4899))
        else -> listOf(Color(0xFF7C3AED), Color(0xFFEC4899), Color(0xFFF59E0B))
    }

    Box(
        modifier = modifier
            .padding(horizontal = 2.dp)
            .size(38.dp)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .scale(if (isUnlocked) iconScale else 1f)
                .clip(CircleShape)
                .background(Brush.linearGradient(gradientColors))
                .border(
                    width = 1.4.dp,
                    color = if (isUnlocked) Color.White.copy(alpha = glowAlpha) else Color.White.copy(alpha = 0.45f),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Call,
                contentDescription = if (isUnlocked) "Private Call" else "Private Call Locked",
                tint = Color.White.copy(alpha = if (isUnlocked) glowAlpha else 0.78f),
                modifier = Modifier.size(18.dp)
            )
        }

        if (!isUnlocked) {
            Surface(
                color = Color(0xFFF59E0B),
                shape = CircleShape,
                border = BorderStroke(1.dp, Color.White),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(16.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = "Locked",
                        tint = Color(0xFF111827),
                        modifier = Modifier.size(10.dp)
                    )
                }
            }
        } else if (hasIncomingRequest) {
            Surface(
                color = Color(0xFFEF4444),
                shape = CircleShape,
                border = BorderStroke(1.dp, Color.White),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(11.dp)
            ) {}
        }
    }
}

@Composable
fun CallUnlockRequirementDialog(
    currentUser: UserProfile,
    onDismiss: () -> Unit,
    onOpenVip: () -> Unit
) {
    val vipLevel = currentUser.getVipLevel()
    val effectiveLevel = maxOf(currentUser.getEffectiveWealthLevel(), currentUser.getEffectiveCharmLevel(), currentUser.level)
    val isAllowed = currentUser.isCallAllowed

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = Color(0xFF161224),
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.2.dp, Color(0xFFF59E0B).copy(alpha = 0.6f))
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(listOf(Color(0xFFF59E0B), Color(0xFFEC4899)))
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Lock, contentDescription = null, tint = Color.White, modifier = Modifier.size(26.dp))
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "Private VIP Calling Locked",
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Unlock crystal-clear 1v1 private voice calling by meeting any one of these live requirements:",
                    color = Color(0xFFCBD5E1),
                    fontSize = 12.5.sp,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(14.dp))

                UnlockConditionRow(
                    title = "Active VIP Membership",
                    subtitle = if (vipLevel > 0) "Active (VIP $vipLevel)" else "Required: VIP 1 or higher",
                    met = vipLevel > 0
                )
                Spacer(modifier = Modifier.height(8.dp))
                UnlockConditionRow(
                    title = "User Level 30+",
                    subtitle = "Your current level: Lv.$effectiveLevel / 30",
                    met = effectiveLevel >= 30
                )
                Spacer(modifier = Modifier.height(8.dp))
                UnlockConditionRow(
                    title = "Admin Call Whitelist",
                    subtitle = if (isAllowed) "Whitelisted by Admin" else "Granted by LiveTogather Admin",
                    met = isAllowed
                )

                Spacer(modifier = Modifier.height(18.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f))
                    ) {
                        Text("Close", color = Color.White, fontWeight = FontWeight.SemiBold)
                    }
                    Button(
                        onClick = {
                            onDismiss()
                            onOpenVip()
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF59E0B))
                    ) {
                        Text("Get VIP", color = Color(0xFF111827), fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun UnlockConditionRow(title: String, subtitle: String, met: Boolean) {
    Surface(
        color = Color.White.copy(alpha = 0.06f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, if (met) Color(0xFF10B981).copy(alpha = 0.6f) else Color.White.copy(alpha = 0.12f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (met) Icons.Default.CheckCircle else Icons.Default.Lock,
                contentDescription = null,
                tint = if (met) Color(0xFF10B981) else Color(0xFFF59E0B),
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(title, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Text(subtitle, color = Color(0xFF94A3B8), fontSize = 11.sp)
            }
        }
    }
}

@Composable
fun CallPermissionRequestDialog(
    partner: UserProfile,
    permissionState: CallPermissionState?,
    currentUserId: String,
    onSendRequest: () -> Unit,
    onAccept: () -> Unit,
    onDecline: () -> Unit,
    onDismiss: () -> Unit
) {
    val status = permissionState?.status ?: "none"
    val isIncoming = status == "pending" && permissionState?.receiverUid == currentUserId
    val isOutgoingPending = status == "pending" && permissionState?.requesterUid == currentUserId

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = Color(0xFF161224),
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.2.dp, Color(0xFFEC4899).copy(alpha = 0.55f))
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                AsyncImage(
                    model = partner.photo.ifEmpty { "https://images.unsplash.com/photo-1534528741775-53994a69daeb" },
                    contentDescription = partner.name,
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .border(2.dp, Color(0xFFEC4899), CircleShape),
                    contentScale = ContentScale.Crop
                )
                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = when {
                        isIncoming -> "Incoming Call Permission"
                        isOutgoingPending -> "Permission Request Pending"
                        status == "declined" -> "Call Request Declined"
                        else -> "Request Private Call Permission"
                    },
                    color = Color.White,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = when {
                        isIncoming -> "${partner.name} wants to unlock mutual private voice calls with you. Accept to allow direct calls both ways."
                        isOutgoingPending -> "Waiting for ${partner.name} to accept your call permission request. Once accepted, you can call each other anytime."
                        status == "declined" -> "${partner.name} declined the previous request. You can send a new permission request."
                        else -> "For mutual privacy, ${partner.name} must accept your Call Permission Request before you can ring each other."
                    },
                    color = Color(0xFFCBD5E1),
                    fontSize = 12.5.sp,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(18.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (isIncoming) {
                        OutlinedButton(
                            onClick = onDecline,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, Color(0xFFEF4444))
                        ) {
                            Text("Decline", color = Color(0xFFEF4444), fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = onAccept,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981))
                        ) {
                            Text("Accept", color = Color.White, fontWeight = FontWeight.ExtraBold)
                        }
                    } else if (isOutgoingPending) {
                        Button(
                            onClick = onDismiss,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7C3AED))
                        ) {
                            Text("OK, Waiting", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    } else {
                        OutlinedButton(
                            onClick = onDismiss,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f))
                        ) {
                            Text("Cancel", color = Color.White)
                        }
                        Button(
                            onClick = onSendRequest,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEC4899))
                        ) {
                            Text("Send Request", color = Color.White, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun InChatCallPermissionBanner(
    partnerName: String,
    onAccept: () -> Unit,
    onDecline: () -> Unit
) {
    Surface(
        color = Color(0xFFEDE9FE),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, Color(0xFF7C3AED).copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.Call, contentDescription = null, tint = Color(0xFF7C3AED), modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "$partnerName requested private call permission",
                color = Color(0xFF1E1B4B),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.width(6.dp))
            TextButton(
                onClick = onDecline,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Text("Decline", color = Color(0xFFDC2626), fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
            }
            Button(
                onClick = onAccept,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)),
                modifier = Modifier.height(30.dp)
            ) {
                Text("Accept", color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun ActivePrivateCallOverlay(
    initialSession: PrivateCallSession,
    currentUserId: String,
    db: FirebaseFirestore,
    onCallEnded: () -> Unit
) {
    val context = LocalContext.current
    var liveSession by remember(initialSession.callId) { mutableStateOf(initialSession) }
    var isMuted by remember { mutableStateOf(false) }
    var isSpeakerOn by remember { mutableStateOf(true) }
    var elapsedSec by remember { mutableIntStateOf(0) }

    val isCaller = liveSession.callerUid == currentUserId
    val peerName = if (isCaller) liveSession.receiverName else liveSession.callerName
    val peerPhoto = if (isCaller) liveSession.receiverPhoto else liveSession.callerPhoto

    var hasAudioPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        )
    }
    val micPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasAudioPermission = granted
        if (!granted) {
            Toast.makeText(context, "Microphone permission is required for private calls.", Toast.LENGTH_SHORT).show()
        }
    }

    LaunchedEffect(Unit) {
        if (!hasAudioPermission) {
            micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    // Real-time Firestore call state listener
    DisposableEffect(initialSession.callId) {
        val reg = db.collection("private_calls").document(initialSession.callId)
            .addSnapshotListener { snap, _ ->
                val parsed = PrivateCallRepository.parseCallSession(snap) ?: return@addSnapshotListener
                liveSession = parsed
                if (parsed.status in setOf("ended", "declined", "missed")) {
                    AgoraVoiceManager.leaveRoom()
                    onCallEnded()
                }
            }
        onDispose { reg.remove() }
    }

    // Join Agora Voice Channel when call is active
    DisposableEffect(liveSession.channelName, hasAudioPermission) {
        if (hasAudioPermission && liveSession.channelName.isNotBlank()) {
            val uidInt = kotlin.math.abs(currentUserId.hashCode()).coerceAtLeast(1)
            AgoraVoiceManager.joinRoom(
                context = context,
                roomId = liveSession.channelName,
                uid = uidInt,
                startMuted = false
            )
        }
        onDispose {
            AgoraVoiceManager.leaveRoom()
        }
    }

    // Call duration timer when accepted; 45s ring timeout for caller if unanswered
    LaunchedEffect(liveSession.status) {
        if (liveSession.status == "accepted") {
            while (true) {
                delay(1000L)
                elapsedSec += 1
            }
        } else if (liveSession.status == "ringing" && isCaller) {
            delay(45_000L)
            if (liveSession.status == "ringing") {
                PrivateCallRepository.updateCallStatus(db, liveSession.callId, "missed")
                PrivateCallRepository.logMissedCall(db, liveSession)
            }
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "activeCallPulse")
    val ringScale by pulseTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.18f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ringScale"
    )

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnBackPress = false, dismissOnClickOutside = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF1A103D), Color(0xFF0B0914), Color(0xFF150A24))
                    )
                )
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Spacer(modifier = Modifier.height(24.dp))
                    Surface(
                        color = Color(0xFF10B981).copy(alpha = 0.16f),
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, Color(0xFF10B981).copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = "🔒 Encrypted VIP Voice Call",
                            color = Color(0xFF6EE7B7),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(36.dp))

                    Box(contentAlignment = Alignment.Center) {
                        Box(
                            modifier = Modifier
                                .size(134.dp)
                                .scale(ringScale)
                                .clip(CircleShape)
                                .background(Color(0xFFEC4899).copy(alpha = 0.18f))
                        )
                        AsyncImage(
                            model = peerPhoto.ifEmpty { "https://images.unsplash.com/photo-1534528741775-53994a69daeb" },
                            contentDescription = peerName,
                            modifier = Modifier
                                .size(112.dp)
                                .clip(CircleShape)
                                .border(3.dp, Color(0xFFEC4899), CircleShape),
                            contentScale = ContentScale.Crop
                        )
                    }

                    Spacer(modifier = Modifier.height(20.dp))
                    Text(
                        text = peerName.ifBlank { "LiveTogather User" },
                        color = Color.White,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Spacer(modifier = Modifier.height(6.dp))

                    val mins = elapsedSec / 60
                    val secs = elapsedSec % 60
                    val statusLabel = when (liveSession.status) {
                        "accepted" -> String.format("%02d:%02d", mins, secs)
                        "ringing" -> if (isCaller) "Ringing..." else "Connecting..."
                        else -> "Ending call..."
                    }
                    Text(
                        text = statusLabel,
                        color = Color(0xFFC4B5FD),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 28.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Mute toggle
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        IconButton(
                            onClick = {
                                isMuted = !isMuted
                                AgoraVoiceManager.muteLocalAudio(isMuted)
                            },
                            modifier = Modifier
                                .size(60.dp)
                                .clip(CircleShape)
                                .background(if (isMuted) Color.White else Color.White.copy(alpha = 0.14f))
                        ) {
                            Icon(
                                imageVector = if (isMuted) Icons.Default.MicOff else Icons.Default.Mic,
                                contentDescription = "Mute",
                                tint = if (isMuted) Color(0xFF111827) else Color.White,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(if (isMuted) "Unmute" else "Mute", color = Color.White.copy(alpha = 0.8f), fontSize = 12.sp)
                    }

                    // End call
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        IconButton(
                            onClick = {
                                if (isCaller && liveSession.status == "ringing") {
                                    PrivateCallRepository.updateCallStatus(db, liveSession.callId, "missed")
                                    PrivateCallRepository.logMissedCall(db, liveSession)
                                } else {
                                    PrivateCallRepository.updateCallStatus(db, liveSession.callId, "ended")
                                }
                                AgoraVoiceManager.leaveRoom()
                                onCallEnded()
                            },
                            modifier = Modifier
                                .size(70.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFEF4444))
                        ) {
                            Icon(
                                imageVector = Icons.Default.CallEnd,
                                contentDescription = "End Call",
                                tint = Color.White,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("End", color = Color(0xFFFCA5A5), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }

                    // Speaker toggle
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        IconButton(
                            onClick = {
                                isSpeakerOn = !isSpeakerOn
                                // AgoraVoiceManager uses speakerphone by default; toggle via AudioManager
                                val am = context.getSystemService(Context.AUDIO_SERVICE) as android.media.AudioManager
                                am.isSpeakerphoneOn = isSpeakerOn
                            },
                            modifier = Modifier
                                .size(60.dp)
                                .clip(CircleShape)
                                .background(if (isSpeakerOn) Color(0xFF7C3AED) else Color.White.copy(alpha = 0.14f))
                        ) {
                            Icon(
                                imageVector = Icons.Default.VolumeUp,
                                contentDescription = "Speaker",
                                tint = Color.White,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(if (isSpeakerOn) "Speaker" else "Earpiece", color = Color.White.copy(alpha = 0.8f), fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun IncomingCallInAppOverlay(
    callSession: PrivateCallSession,
    onAccept: () -> Unit,
    onDecline: () -> Unit
) {
    val context = LocalContext.current

    // Play continuous ringtone + vibration while incoming call overlay is shown
    DisposableEffect(callSession.callId) {
        var mediaPlayer: MediaPlayer? = null
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
        try {
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            mediaPlayer = MediaPlayer().apply {
                setDataSource(context, uri)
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
            val pattern = longArrayOf(0, 800, 600)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createWaveform(pattern, 0))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(pattern, 0)
            }
        } catch (_: Exception) {}

        onDispose {
            try { mediaPlayer?.stop() } catch (_: Exception) {}
            try { mediaPlayer?.release() } catch (_: Exception) {}
            try { vibrator?.cancel() } catch (_: Exception) {}
        }
    }

    val pulse = rememberInfiniteTransition(label = "incomingRing")
    val avatarScale by pulse.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(650, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "avatarScale"
    )

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnBackPress = false, dismissOnClickOutside = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF240B36), Color(0xFF0E0B1A), Color(0xFF1A0F2E))
                    )
                )
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Spacer(modifier = Modifier.height(36.dp))
                    Text(
                        text = "Incoming Private Call",
                        color = Color(0xFFF9A8D4),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(30.dp))

                    Box(contentAlignment = Alignment.Center) {
                        Box(
                            modifier = Modifier
                                .size(144.dp)
                                .scale(avatarScale)
                                .clip(CircleShape)
                                .background(Color(0xFF10B981).copy(alpha = 0.22f))
                        )
                        AsyncImage(
                            model = callSession.callerPhoto.ifEmpty { "https://images.unsplash.com/photo-1534528741775-53994a69daeb" },
                            contentDescription = callSession.callerName,
                            modifier = Modifier
                                .size(116.dp)
                                .clip(CircleShape)
                                .border(3.dp, Color(0xFF10B981), CircleShape),
                            contentScale = ContentScale.Crop
                        )
                    }
                    Spacer(modifier = Modifier.height(22.dp))
                    Text(
                        text = callSession.callerName.ifBlank { "LiveTogather User" },
                        color = Color.White,
                        fontSize = 25.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "LiveTogather VIP Voice Call",
                        color = Color(0xFFCBD5E1),
                        fontSize = 13.5.sp
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 36.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        IconButton(
                            onClick = onDecline,
                            modifier = Modifier
                                .size(72.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFEF4444))
                        ) {
                            Icon(Icons.Default.CallEnd, contentDescription = "Decline", tint = Color.White, modifier = Modifier.size(32.dp))
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Decline", color = Color(0xFFFCA5A5), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        IconButton(
                            onClick = onAccept,
                            modifier = Modifier
                                .size(72.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF10B981))
                        ) {
                            Icon(Icons.Default.Call, contentDescription = "Accept", tint = Color.White, modifier = Modifier.size(32.dp))
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Accept", color = Color(0xFF6EE7B7), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
