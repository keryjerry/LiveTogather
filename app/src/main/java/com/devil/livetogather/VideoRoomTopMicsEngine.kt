package com.devil.livetogather

import android.widget.Toast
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.QuerySnapshot
import com.google.firebase.firestore.SetOptions

data class VideoMicInvite(
    val targetUid: String = "",
    val seatIndex: Int = 0,
    val invitedBy: String = "",
    val timestamp: Long = 0L
)

object VideoMicRepository {
    const val SEAT_COUNT = 5

    fun parseSeats(snapshot: QuerySnapshot?): List<MicSeat> {
        val byIndex = mutableMapOf<Int, MicSeat>()
        snapshot?.documents?.forEach { doc ->
            val idx = (doc.getLong("seatIndex") ?: doc.id.toLongOrNull() ?: -1L).toInt()
            if (idx in 0 until SEAT_COUNT) {
                byIndex[idx] = MicSeat(
                    seatIndex = idx,
                    label = doc.getString("label") ?: "Mic ${idx + 1}",
                    uid = doc.getString("uid") ?: "",
                    name = doc.getString("name") ?: "",
                    photo = doc.getString("photo") ?: "",
                    isMuted = doc.getBoolean("isMuted") ?: false,
                    isLocked = doc.getBoolean("isLocked") ?: false,
                    isTalking = false,
                    role = doc.getString("role") ?: "speaker"
                )
            }
        }
        return (0 until SEAT_COUNT).map { idx ->
            byIndex[idx] ?: MicSeat(
                seatIndex = idx,
                label = "Mic ${idx + 1}",
                role = "speaker"
            )
        }
    }

    fun parseSeatAgoraUids(snapshot: QuerySnapshot?): Map<Int, String> {
        val map = mutableMapOf<Int, String>()
        snapshot?.documents?.forEach { doc ->
            val uid = doc.getString("uid") ?: ""
            val agoraUid = (doc.getLong("agoraUid") ?: 0L).toInt()
            if (uid.isNotBlank() && agoraUid > 0) {
                map[agoraUid] = uid
            }
        }
        return map
    }

    fun joinSeat(
        db: FirebaseFirestore,
        roomId: String,
        seatIndex: Int,
        user: UserProfile,
        allSeats: List<MicSeat>,
        agoraUid: Int = 0
    ) {
        if (roomId.isBlank() || seatIndex !in 0 until SEAT_COUNT) return
        val colRef = db.collection("rooms").document(roomId).collection("video_mics")
        val batch = db.batch()

        allSeats.filter { it.uid == user.uid && it.seatIndex != seatIndex }.forEach { prev ->
            batch.set(
                colRef.document(prev.seatIndex.toString()),
                mapOf(
                    "seatIndex" to prev.seatIndex,
                    "label" to "Mic ${prev.seatIndex + 1}",
                    "uid" to "",
                    "name" to "",
                    "photo" to "",
                    "isMuted" to false,
                    "isLocked" to prev.isLocked,
                    "role" to "speaker"
                )
            )
        }

        batch.set(
            colRef.document(seatIndex.toString()),
            mapOf(
                "seatIndex" to seatIndex,
                "label" to "Mic ${seatIndex + 1}",
                "uid" to user.uid,
                "name" to user.name,
                "photo" to user.photo,
                "isMuted" to false,
                "isLocked" to false,
                "role" to "speaker",
                "agoraUid" to agoraUid
            )
        )
        batch.commit()
    }

    fun vacateSeat(
        db: FirebaseFirestore,
        roomId: String,
        seatIndex: Int,
        isLocked: Boolean = false
    ) {
        if (roomId.isBlank() || seatIndex !in 0 until SEAT_COUNT) return
        db.collection("rooms").document(roomId).collection("video_mics")
            .document(seatIndex.toString())
            .set(
                mapOf(
                    "seatIndex" to seatIndex,
                    "label" to "Mic ${seatIndex + 1}",
                    "uid" to "",
                    "name" to "",
                    "photo" to "",
                    "isMuted" to false,
                    "isLocked" to isLocked,
                    "role" to "speaker"
                )
            )
    }

    fun toggleMuteSeat(db: FirebaseFirestore, roomId: String, seatIndex: Int, currentMuted: Boolean) {
        if (roomId.isBlank() || seatIndex !in 0 until SEAT_COUNT) return
        db.collection("rooms").document(roomId).collection("video_mics")
            .document(seatIndex.toString())
            .set(mapOf("seatIndex" to seatIndex, "isMuted" to !currentMuted), SetOptions.merge())
    }

    fun toggleLockSeat(db: FirebaseFirestore, roomId: String, seatIndex: Int, currentLocked: Boolean) {
        if (roomId.isBlank() || seatIndex !in 0 until SEAT_COUNT) return
        db.collection("rooms").document(roomId).collection("video_mics")
            .document(seatIndex.toString())
            .set(mapOf("seatIndex" to seatIndex, "isLocked" to !currentLocked), SetOptions.merge())
    }

    fun sendInvite(
        db: FirebaseFirestore,
        roomId: String,
        seatIndex: Int,
        targetUid: String,
        hostName: String
    ) {
        if (roomId.isBlank() || targetUid.isBlank()) return
        db.collection("rooms").document(roomId).collection("video_mic_invites")
            .document(targetUid)
            .set(
                mapOf(
                    "targetUid" to targetUid,
                    "seatIndex" to seatIndex,
                    "invitedBy" to hostName,
                    "timestamp" to System.currentTimeMillis()
                )
            )
    }

    fun clearInvite(db: FirebaseFirestore, roomId: String, targetUid: String) {
        if (roomId.isBlank() || targetUid.isBlank()) return
        db.collection("rooms").document(roomId).collection("video_mic_invites")
            .document(targetUid)
            .delete()
    }
}

@Composable
fun VideoRoomTopMicsRow(
    seats: List<MicSeat>,
    talkingUids: Set<String>,
    currentUserId: String,
    onSeatClick: (MicSeat) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        seats.take(VideoMicRepository.SEAT_COUNT).forEach { seat ->
            val isOccupied = seat.uid.isNotBlank()
            val isTalking = isOccupied && !seat.isMuted && (seat.uid in talkingUids)
            VideoGlassMicSeatItem(
                seat = seat,
                isTalking = isTalking,
                isMe = seat.uid == currentUserId,
                onClick = { onSeatClick(seat) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun VideoGlassMicSeatItem(
    seat: MicSeat,
    isTalking: Boolean,
    isMe: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "micSeatAnim_${seat.seatIndex}")
    val emptyPulse by infiniteTransition.animateFloat(
        initialValue = 0.65f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "emptyPulse"
    )
    val waveScale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.24f,
        animationSpec = infiniteRepeatable(
            animation = tween(420, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "waveScale"
    )
    val bar1 by infiniteTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(280), RepeatMode.Reverse),
        label = "bar1"
    )
    val bar2 by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 0.35f,
        animationSpec = infiniteRepeatable(tween(340), RepeatMode.Reverse),
        label = "bar2"
    )

    val isOccupied = seat.uid.isNotBlank()
    val borderBrush = when {
        isTalking -> Brush.linearGradient(listOf(Color(0xFF00E5FF), Color(0xFF10B981), Color(0xFFFFD700)))
        isMe -> Brush.linearGradient(listOf(Color(0xFFEC4899), Color(0xFF8B5CF6)))
        seat.isLocked -> Brush.linearGradient(listOf(Color(0xFFEF4444).copy(alpha = 0.45f), Color.White.copy(alpha = 0.15f)))
        else -> Brush.linearGradient(listOf(Color.White.copy(alpha = 0.32f), Color(0xFF38BDF8).copy(alpha = 0.25f)))
    }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = 0.12f),
                        Color.Black.copy(alpha = 0.28f)
                    )
                )
            )
            .border(1.dp, borderBrush, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp, horizontal = 3.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier.size(40.dp),
            contentAlignment = Alignment.Center
        ) {
            if (isTalking) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .scale(waveScale)
                        .clip(CircleShape)
                        .background(Color(0xFF00E5FF).copy(alpha = 0.26f))
                )
            }

            if (isOccupied) {
                AsyncImage(
                    model = seat.photo.ifEmpty { "https://images.unsplash.com/photo-1534528741775-53994a69daeb" },
                    contentDescription = seat.name,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .border(
                            width = if (isTalking) 1.8.dp else 1.dp,
                            color = if (isTalking) Color(0xFF00E5FF) else Color.White.copy(alpha = 0.6f),
                            shape = CircleShape
                        ),
                    contentScale = ContentScale.Crop
                )

                if (seat.isMuted) {
                    Surface(
                        color = Color(0xFFEF4444),
                        shape = CircleShape,
                        border = BorderStroke(1.dp, Color.White),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(14.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.MicOff, contentDescription = "Muted", tint = Color.White, modifier = Modifier.size(9.dp))
                        }
                    }
                } else if (isTalking) {
                    // Mini live voice wave bars
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(0xFF0F172A).copy(alpha = 0.85f))
                            .padding(horizontal = 3.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(1.5.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Box(modifier = Modifier.width(2.dp).height((8 * bar1).dp).background(Color(0xFF00E5FF), RoundedCornerShape(1.dp)))
                        Box(modifier = Modifier.width(2.dp).height((8 * bar2).dp).background(Color(0xFF10B981), RoundedCornerShape(1.dp)))
                        Box(modifier = Modifier.width(2.dp).height((8 * bar1).dp).background(Color(0xFFFFD700), RoundedCornerShape(1.dp)))
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.10f))
                        .border(0.8.dp, Color.White.copy(alpha = 0.25f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (seat.isLocked) Icons.Default.Lock else Icons.Default.Mic,
                        contentDescription = if (seat.isLocked) "Locked" else "Join Mic",
                        tint = if (seat.isLocked) Color(0xFFFCA5A5) else Color.White.copy(alpha = emptyPulse),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = when {
                isOccupied -> seat.name.ifBlank { "Speaker" }
                seat.isLocked -> "Locked"
                else -> "Mic ${seat.seatIndex + 1}"
            },
            color = if (isOccupied) Color.White else Color.White.copy(alpha = 0.78f),
            fontSize = 9.sp,
            fontWeight = if (isOccupied || isTalking) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun VideoMicHostAdminDialog(
    seat: MicSeat,
    onToggleMute: () -> Unit,
    onRemoveUser: () -> Unit,
    onToggleLock: () -> Unit,
    onInviteListener: () -> Unit,
    onDismiss: () -> Unit
) {
    val isOccupied = seat.uid.isNotBlank()
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = Color(0xFF141124),
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, Color(0xFF8B5CF6).copy(alpha = 0.5f))
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = if (isOccupied) "${seat.name} • Mic ${seat.seatIndex + 1}" else "Mic ${seat.seatIndex + 1} Controls",
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Spacer(modifier = Modifier.height(14.dp))

                if (isOccupied) {
                    Button(
                        onClick = { onToggleMute(); onDismiss() },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB))
                    ) {
                        Icon(if (seat.isMuted) Icons.Default.Mic else Icons.Default.MicOff, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (seat.isMuted) "Unmute Speaker" else "Mute Speaker", fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = { onRemoveUser(); onDismiss() },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444))
                    ) {
                        Icon(Icons.Default.PersonRemove, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Remove from Mic", fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                } else {
                    Button(
                        onClick = { onDismiss(); onInviteListener() },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7C3AED))
                    ) {
                        Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Invite Viewer to Mic", fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }

                OutlinedButton(
                    onClick = { onToggleLock(); onDismiss() },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color(0xFFF59E0B))
                ) {
                    Icon(if (seat.isLocked) Icons.Default.LockOpen else Icons.Default.Lock, contentDescription = null, tint = Color(0xFFF59E0B), modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (seat.isLocked) "Unlock Mic Seat" else "Lock Mic Seat", color = Color(0xFFF59E0B), fontWeight = FontWeight.Bold)
                }

                Spacer(modifier = Modifier.height(6.dp))
                TextButton(onClick = onDismiss) {
                    Text("Cancel", color = Color.LightGray)
                }
            }
        }
    }
}

@Composable
fun VideoMicSpeakerControlDialog(
    seat: MicSeat,
    onToggleMuteSelf: () -> Unit,
    onLeaveMic: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = Color(0xFF141124),
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, Color(0xFF00E5FF).copy(alpha = 0.5f))
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Your Voice Mic (Mic ${seat.seatIndex + 1})", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                Spacer(modifier = Modifier.height(14.dp))
                Button(
                    onClick = { onToggleMuteSelf(); onDismiss() },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB))
                ) {
                    Icon(if (seat.isMuted) Icons.Default.Mic else Icons.Default.MicOff, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (seat.isMuted) "Unmute My Mic" else "Mute My Mic", fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = { onLeaveMic(); onDismiss() },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444))
                ) {
                    Icon(Icons.Default.ExitToApp, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Leave Mic Seat", fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.height(6.dp))
                TextButton(onClick = onDismiss) {
                    Text("Close", color = Color.LightGray)
                }
            }
        }
    }
}

@Composable
fun VideoMicInviteListenerDialog(
    seatIndex: Int,
    candidates: List<RoomMember>,
    onInvite: (RoomMember) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = Color(0xFF141124),
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, Color(0xFF7C3AED).copy(alpha = 0.55f))
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text(
                    text = "Invite Viewer to Mic ${seatIndex + 1}",
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Spacer(modifier = Modifier.height(10.dp))
                if (candidates.isEmpty()) {
                    Text("No available viewers in the room right now.", color = Color.LightGray, fontSize = 12.5.sp)
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 260.dp)) {
                        items(candidates) { member ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onInvite(member); onDismiss() }
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AsyncImage(
                                    model = member.photoUrl.ifEmpty { "https://images.unsplash.com/photo-1534528741775-53994a69daeb" },
                                    contentDescription = member.name,
                                    modifier = Modifier.size(36.dp).clip(CircleShape),
                                    contentScale = ContentScale.Crop
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(member.name.ifBlank { "Viewer" }, color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                Surface(color = Color(0xFF7C3AED), shape = RoundedCornerShape(8.dp)) {
                                    Text("Invite", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.End)) {
                    Text("Close", color = Color.LightGray)
                }
            }
        }
    }
}

@Composable
fun VideoMicInviteAcceptDialog(
    invite: VideoMicInvite,
    onAccept: () -> Unit,
    onDecline: () -> Unit
) {
    Dialog(onDismissRequest = onDecline) {
        Surface(
            color = Color(0xFF141124),
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.2.dp, Color(0xFF00E5FF))
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(Icons.Default.Mic, contentDescription = null, tint = Color(0xFF00E5FF), modifier = Modifier.size(34.dp))
                Spacer(modifier = Modifier.height(10.dp))
                Text("Voice Mic Invitation", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "${invite.invitedBy.ifBlank { "The Host" }} invited you to join Voice Mic ${invite.seatIndex + 1}. Your camera will stay OFF.",
                    color = Color(0xFFCBD5E1),
                    fontSize = 12.5.sp
                )
                Spacer(modifier = Modifier.height(16.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = onDecline, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp)) {
                        Text("Decline", color = Color.LightGray)
                    }
                    Button(
                        onClick = onAccept,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981))
                    ) {
                        Text("Join Mic", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
