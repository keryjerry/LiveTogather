package com.devil.livetogather

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class IntimacyPrivilege(
    val title: String,
    val subtitle: String,
    val requiredLevel: Int,
    val icon: String
)

object IntimacyXpEngine {
    // 10% Reduced XP Thresholds & Daily Decay (Standard = 100 * (lvl-1)^2, 10% reduced = 90 * (lvl-1)^2; Decay = 90/day after 3 days)
    const val STANDARD_DECAY_PER_DAY = 100L
    const val REDUCED_DECAY_PER_DAY = 90L // 10% lower than 100
    const val INACTIVITY_GRACE_DAYS = 3L
    const val DAILY_MSG_TARGET = 5
    const val DAILY_MSG_REWARD_XP = 18L // 10% reduced scale reward
    const val DAILY_GIFT_REWARD_XP = 45L

    val privileges = listOf(
        IntimacyPrivilege("Text Messages", "Send unlimited private chat messages", 1, "💬"),
        IntimacyPrivilege("Image Message", "Share photos directly in private chat", 2, "🖼️"),
        IntimacyPrivilege("Voice Message", "Record & send crystal-clear voice clips", 3, "🎙️"),
        IntimacyPrivilege("Voice Call", "Start 1-on-1 private voice calls", 5, "📞"),
        IntimacyPrivilege("Couple / Bestie Ring", "Display official relationship ring badge", 2, "💍")
    )

    fun todayKey(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    fun xpForLevel(level: Int): Long {
        if (level <= 1) return 0L
        val l = (level - 1).toLong()
        // 10% reduced from standard 100 * l^2 -> 90 * l^2
        return 90L * l * l
    }

    fun calculateLevelFromXp(xp: Long): Int {
        if (xp <= 0L) return 1
        var lvl = 1
        while (lvl < 100 && xp >= xpForLevel(lvl + 1)) {
            lvl++
        }
        return lvl
    }

    fun getLevelProgress(xp: Long): Triple<Int, Long, Long> {
        val lvl = calculateLevelFromXp(xp)
        val currMin = xpForLevel(lvl)
        val nextMin = xpForLevel(lvl + 1)
        return Triple(lvl, (xp - currMin).coerceAtLeast(0L), (nextMin - currMin).coerceAtLeast(1L))
    }

    fun isImageUnlocked(level: Int): Boolean = level >= 2
    fun isVoiceMessageUnlocked(level: Int): Boolean = level >= 3
    fun isVoiceCallUnlocked(level: Int): Boolean = level >= 5

    fun recordDailyMessageProgress(
        db: FirebaseFirestore,
        matchId: String,
        uid: String,
        currentXp: Long
    ) {
        if (matchId.isBlank() || uid.isBlank()) return
        val dayKey = todayKey()
        val matchRef = db.collection("matches").document(matchId)
        db.runTransaction { tx ->
            val snap = tx.get(matchRef)
            val savedDay = snap.getString("intimacyTaskDate") ?: ""
            val msgCount = if (savedDay == dayKey) (snap.getLong("dailyMsgCount_$uid") ?: 0L) + 1L else 1L
            val msgRewarded = if (savedDay == dayKey) (snap.getBoolean("dailyMsgRewarded_$uid") ?: false) else false
            val baseXp = snap.getLong("intimacyXp") ?: currentXp
            var updatedXp = baseXp + 5L // base message XP
            var nowRewarded = msgRewarded
            if (msgCount >= DAILY_MSG_TARGET && !msgRewarded) {
                updatedXp += DAILY_MSG_REWARD_XP
                nowRewarded = true
            }
            val newLevel = calculateLevelFromXp(updatedXp)
            tx.set(
                matchRef,
                mapOf(
                    "intimacyTaskDate" to dayKey,
                    "dailyMsgCount_$uid" to msgCount,
                    "dailyMsgRewarded_$uid" to nowRewarded,
                    "intimacyXp" to updatedXp,
                    "intimacyLevel" to newLevel,
                    "lastIntimacyActivityAt" to System.currentTimeMillis()
                ),
                SetOptions.merge()
            )
            null
        }
    }

    fun recordRomanceGiftProgress(
        db: FirebaseFirestore,
        matchId: String,
        uid: String,
        diamondCost: Long,
        isTaggedRomanceGift: Boolean
    ) {
        if (matchId.isBlank() || uid.isBlank()) return
        val dayKey = todayKey()
        val matchRef = db.collection("matches").document(matchId)
        val basePoints = diamondCost * 2L // 1 Diamond = 2 Intimacy Points
        val bonusMultiplier = if (isTaggedRomanceGift) 1.25 else 1.0
        val earnedPoints = (basePoints * bonusMultiplier).toLong().coerceAtLeast(2L)
        db.runTransaction { tx ->
            val snap = tx.get(matchRef)
            val savedDay = snap.getString("intimacyTaskDate") ?: ""
            val giftRewarded = if (savedDay == dayKey) (snap.getBoolean("dailyGiftRewarded_$uid") ?: false) else false
            val baseXp = snap.getLong("intimacyXp") ?: 0L
            var updatedXp = baseXp + earnedPoints
            var nowGiftRewarded = giftRewarded
            if (!giftRewarded) {
                updatedXp += DAILY_GIFT_REWARD_XP
                nowGiftRewarded = true
            }
            val newLevel = calculateLevelFromXp(updatedXp)
            tx.set(
                matchRef,
                mapOf(
                    "intimacyTaskDate" to dayKey,
                    "dailyGiftCount_$uid" to ((if (savedDay == dayKey) snap.getLong("dailyGiftCount_$uid") ?: 0L else 0L) + 1L),
                    "dailyGiftRewarded_$uid" to nowGiftRewarded,
                    "intimacyXp" to updatedXp,
                    "intimacyLevel" to newLevel,
                    "lastIntimacyActivityAt" to System.currentTimeMillis()
                ),
                SetOptions.merge()
            )
            null
        }
    }

    fun applyInactivityDecayIfNeeded(db: FirebaseFirestore, matchId: String) {
        if (matchId.isBlank()) return
        val dayKey = todayKey()
        val matchRef = db.collection("matches").document(matchId)
        db.runTransaction { tx ->
            val snap = tx.get(matchRef)
            if (!snap.exists()) return@runTransaction null
            val lastActivity = snap.getLong("lastIntimacyActivityAt") ?: return@runTransaction null
            val lastDecayDay = snap.getString("lastDecayDate") ?: ""
            if (lastDecayDay == dayKey) return@runTransaction null

            val elapsedDays = (System.currentTimeMillis() - lastActivity) / (24L * 60L * 60L * 1000L)
            if (elapsedDays > INACTIVITY_GRACE_DAYS) {
                val baseXp = snap.getLong("intimacyXp") ?: 0L
                val deducted = (baseXp - REDUCED_DECAY_PER_DAY).coerceAtLeast(0L)
                tx.set(
                    matchRef,
                    mapOf(
                        "intimacyXp" to deducted,
                        "intimacyLevel" to calculateLevelFromXp(deducted),
                        "lastDecayDate" to dayKey
                    ),
                    SetOptions.merge()
                )
            }
            null
        }
    }
}

@Composable
fun RoomInvitationChatCard(
    roomName: String,
    roomTag: String,
    roomId: String,
    isMe: Boolean,
    timeStr: String,
    roomThumbnailUrl: String = "",
    onJoinClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = if (isMe) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            color = Color.White,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.2.dp, Color(0xFFDBEAFE)),
            shadowElevation = 5.dp,
            modifier = Modifier
                .widthIn(max = 280.dp)
                .clickable { onJoinClick() }
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = "Invite you to chat",
                    color = Color(0xFF475569),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    // Square Room Thumbnail Box with Live Equalizer Overlay
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(Color(0xFF3B82F6), Color(0xFF7C3AED))
                                )
                            )
                            .border(1.dp, Color(0xFF93C5FD), RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (roomThumbnailUrl.isNotBlank()) {
                            AsyncImage(
                                model = roomThumbnailUrl,
                                contentDescription = roomName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = 0.25f))
                            )
                        }
                        DenseGalaAudioEqualizer(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 4.dp)
                                .size(width = 34.dp, height = 14.dp),
                            barCount = 10,
                            styleTheme = "event_theme_cyber_neon"
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = roomName.ifBlank { "Voice Hangout Room" },
                            color = Color(0xFF0F172A),
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                color = Color(0xFFEFF6FF),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = roomTag.ifBlank { "Chat" },
                                    color = Color(0xFF2563EB),
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                            if (roomId.isNotBlank()) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "ID: $roomId",
                                    color = Color(0xFF64748B),
                                    fontSize = 10.sp
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = onJoinClick,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB)),
                    shape = RoundedCornerShape(50),
                    contentPadding = PaddingValues(vertical = 8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(36.dp)
                ) {
                    Text(
                        text = "Join the room",
                        color = Color.White,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = timeStr,
                    color = Color(0xFF94A3B8),
                    fontSize = 9.5.sp,
                    modifier = Modifier.align(Alignment.End)
                )
            }
        }
    }
}

@Composable
fun RealisticHdHeartIcon(
    modifier: Modifier = Modifier,
    glowAlpha: Float = 0.45f
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        fun buildHeartPath(scaleFactor: Float, offsetY: Float = 0f): Path {
            val cx = w / 2f
            val cy = h / 2f + offsetY
            val sx = w * scaleFactor
            val sy = h * scaleFactor
            val left = cx - sx / 2f
            val top = cy - sy / 2f
            return Path().apply {
                moveTo(cx, top + sy * 0.28f)
                cubicTo(
                    left + sx * 0.38f, top - sy * 0.04f,
                    left, top + sy * 0.08f,
                    left, top + sy * 0.36f
                )
                cubicTo(
                    left, top + sy * 0.62f,
                    cx - sx * 0.14f, top + sy * 0.80f,
                    cx, top + sy * 0.94f
                )
                cubicTo(
                    cx + sx * 0.14f, top + sy * 0.80f,
                    left + sx, top + sy * 0.62f,
                    left + sx, top + sy * 0.36f
                )
                cubicTo(
                    left + sx, top + sy * 0.08f,
                    left + sx * 0.62f, top - sy * 0.04f,
                    cx, top + sy * 0.28f
                )
                close()
            }
        }

        // Outer soft luminous halo
        drawPath(
            path = buildHeartPath(1.02f, offsetY = h * 0.03f),
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFFF2E79).copy(alpha = glowAlpha),
                    Color(0xFFEC4899).copy(alpha = glowAlpha * 0.35f),
                    Color.Transparent
                ),
                center = Offset(w / 2f, h * 0.52f),
                radius = w * 0.65f
            )
        )

        // Main 3D glossy heart body
        val heartPath = buildHeartPath(0.88f)
        drawPath(
            path = heartPath,
            brush = Brush.linearGradient(
                colors = listOf(
                    Color(0xFFFF85B3),
                    Color(0xFFFF2E79),
                    Color(0xFFBE185D),
                    Color(0xFF831843)
                ),
                start = Offset(w * 0.2f, h * 0.12f),
                end = Offset(w * 0.85f, h * 0.92f)
            )
        )

        // Subtle crisp rim highlight
        drawPath(
            path = heartPath,
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.78f),
                    Color(0xFFFFB6D5).copy(alpha = 0.35f),
                    Color(0xFF9D174D).copy(alpha = 0.5f)
                ),
                start = Offset(0f, 0f),
                end = Offset(w, h)
            ),
            style = Stroke(width = (w * 0.035f).coerceAtLeast(1.4f))
        )

        // Specular glossy reflection on upper-left lobe
        val highlightPath = Path().apply {
            moveTo(w * 0.22f, h * 0.34f)
            cubicTo(
                w * 0.21f, h * 0.22f,
                w * 0.31f, h * 0.19f,
                w * 0.38f, h * 0.24f
            )
        }
        drawPath(
            path = highlightPath,
            color = Color.White.copy(alpha = 0.82f),
            style = Stroke(width = (w * 0.065f).coerceAtLeast(2.0f), cap = StrokeCap.Round)
        )
    }
}

@Composable
fun FloatingIntimacyHeartBadge(
    intimacyLevel: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pulse = rememberInfiniteTransition(label = "chat_heart_float")
    val scale by pulse.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(
            animation = tween(850, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scale"
    )
    Surface(
        color = Color(0xFF1F122B).copy(alpha = 0.86f),
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(
            1.4.dp,
            Brush.linearGradient(
                listOf(Color(0xFFFF80AB), Color(0xFFEC4899), Color(0xFFA855F7))
            )
        ),
        shadowElevation = 10.dp,
        modifier = modifier
            .scale(scale)
            .clickable { onClick() }
    ) {
        Box(
            modifier = Modifier
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = 0.22f),
                            Color.Transparent,
                            Color(0xFFEC4899).copy(alpha = 0.16f)
                        )
                    )
                )
                .padding(horizontal = 11.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                RealisticHdHeartIcon(modifier = Modifier.size(30.dp), glowAlpha = 0.75f)
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Lv.$intimacyLevel",
                    color = Color.White,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Black
                )
            }
        }
    }
}

@Composable
fun IntimacyCenterDialog(
    matchId: String,
    currentUser: UserProfile,
    partner: UserProfile,
    db: FirebaseFirestore,
    onDismiss: () -> Unit,
    onInviteRelationship: (String) -> Unit
) {
    var intimacyXp by remember { mutableLongStateOf(0L) }
    var intimacyLevel by remember { mutableIntStateOf(1) }
    var dailyMsgCount by remember { mutableLongStateOf(0L) }
    var dailyMsgDone by remember { mutableStateOf(false) }
    var dailyGiftDone by remember { mutableStateOf(false) }
    var showRulesPopup by remember { mutableStateOf(false) }
    var showRelationshipChoice by remember { mutableStateOf(false) }

    val dayKey = remember { IntimacyXpEngine.todayKey() }

    DisposableEffect(matchId, currentUser.uid) {
        if (matchId.isBlank()) return@DisposableEffect onDispose {}
        IntimacyXpEngine.applyInactivityDecayIfNeeded(db, matchId)
        val listener = db.collection("matches").document(matchId)
            .addSnapshotListener { snap, _ ->
                if (snap != null && snap.exists()) {
                    val xp = snap.getLong("intimacyXp") ?: 0L
                    val lvl = IntimacyXpEngine.calculateLevelFromXp(xp)
                    val storedLvl = (snap.getLong("intimacyLevel") ?: 1L).toInt()
                    if (storedLvl != lvl) {
                        db.collection("matches").document(matchId).update("intimacyLevel", lvl)
                    }
                    intimacyXp = xp
                    intimacyLevel = lvl
                    val savedDay = snap.getString("intimacyTaskDate") ?: ""
                    if (savedDay == dayKey) {
                        dailyMsgCount = snap.getLong("dailyMsgCount_${currentUser.uid}") ?: 0L
                        dailyMsgDone = snap.getBoolean("dailyMsgRewarded_${currentUser.uid}") ?: false
                        dailyGiftDone = snap.getBoolean("dailyGiftRewarded_${currentUser.uid}") ?: false
                    } else {
                        dailyMsgCount = 0L
                        dailyMsgDone = false
                        dailyGiftDone = false
                    }
                }
            }
        onDispose { listener.remove() }
    }

    val (_, xpInLevel, xpNeededForLevel) = IntimacyXpEngine.getLevelProgress(intimacyXp)
    val progressFrac = (xpInLevel.toFloat() / xpNeededForLevel.toFloat()).coerceIn(0f, 1f)
    val progressPct = (progressFrac * 100).toInt()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF7FB)),
            shape = RoundedCornerShape(26.dp),
            border = BorderStroke(1.5.dp, Color(0xFFFFB6C1)),
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .padding(vertical = 18.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Top Bar: ? (Rules), Title, Menu/Close
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { showRulesPopup = true },
                        modifier = Modifier
                            .size(32.dp)
                            .background(Color(0xFFFFE4F0), CircleShape)
                    ) {
                        Text("?", color = Color(0xFFEC4899), fontWeight = FontWeight.Black, fontSize = 15.sp)
                    }
                    Text(
                        text = "Intimacy Center",
                        color = Color(0xFF1E1B2E),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Black
                    )
                    Row {
                        IconButton(
                            onClick = { showRulesPopup = true },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(Icons.Default.MoreVert, contentDescription = "Rules", tint = Color(0xFF64748B))
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Close", tint = Color(0xFF64748B))
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Dual Avatars + HD Glowing ECG Heartbeat Connector + Central 3D Glossy Heart
                val ecgPulse = rememberInfiniteTransition(label = "intimacy_ecg_pulse")
                val ecgGlowAlpha by ecgPulse.animateFloat(
                    initialValue = 0.35f,
                    targetValue = 0.85f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(950, easing = FastOutSlowInEasing),
                        repeatMode = RepeatMode.Reverse
                    ),
                    label = "ecg_glow"
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(94.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth(0.76f)
                            .height(52.dp)
                    ) {
                        val midY = size.height / 2f
                        val w = size.width
                        val path = Path().apply {
                            moveTo(0f, midY)
                            lineTo(w * 0.16f, midY)
                            quadraticTo(w * 0.19f, midY - 4f, w * 0.22f, midY)
                            lineTo(w * 0.25f, midY)
                            lineTo(w * 0.275f, midY + 7f)
                            lineTo(w * 0.31f, midY - 22f)
                            lineTo(w * 0.345f, midY + 18f)
                            lineTo(w * 0.375f, midY - 5f)
                            lineTo(w * 0.40f, midY)
                            lineTo(w * 0.60f, midY)
                            lineTo(w * 0.625f, midY - 5f)
                            lineTo(w * 0.655f, midY + 18f)
                            lineTo(w * 0.69f, midY - 22f)
                            lineTo(w * 0.725f, midY + 7f)
                            lineTo(w * 0.75f, midY)
                            lineTo(w * 0.78f, midY)
                            quadraticTo(w * 0.81f, midY - 4f, w * 0.84f, midY)
                            lineTo(w, midY)
                        }
                        // Outer neon rose glow
                        drawPath(
                            path = path,
                            brush = Brush.horizontalGradient(
                                listOf(
                                    Color(0xFFF472B6).copy(alpha = ecgGlowAlpha * 0.35f),
                                    Color(0xFFFF2E79).copy(alpha = ecgGlowAlpha * 0.75f),
                                    Color(0xFFF472B6).copy(alpha = ecgGlowAlpha * 0.35f)
                                )
                            ),
                            style = Stroke(width = 11f, cap = StrokeCap.Round)
                        )
                        // Mid vibrant gradient wave
                        drawPath(
                            path = path,
                            brush = Brush.horizontalGradient(
                                listOf(
                                    Color(0xFFF472B6),
                                    Color(0xFFFF1E6E),
                                    Color(0xFFF472B6)
                                )
                            ),
                            style = Stroke(width = 4.2f, cap = StrokeCap.Round)
                        )
                        // Crisp bright specular core
                        drawPath(
                            path = path,
                            color = Color(0xFFFFE4F2).copy(alpha = 0.85f),
                            style = Stroke(width = 1.6f, cap = StrokeCap.Round)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AsyncImage(
                            model = currentUser.photo.ifBlank { "https://images.unsplash.com/photo-1534528741775-53994a69daeb" },
                            contentDescription = currentUser.name,
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .border(2.5.dp, Color(0xFFEC4899), CircleShape),
                            contentScale = ContentScale.Crop
                        )

                        Box(
                            modifier = Modifier.size(66.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            RealisticHdHeartIcon(
                                modifier = Modifier.fillMaxSize(),
                                glowAlpha = ecgGlowAlpha * 0.65f
                            )
                            Text(
                                text = "Lv.$intimacyLevel",
                                color = Color.White,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Black,
                                modifier = Modifier.padding(bottom = 3.dp)
                            )
                        }

                        AsyncImage(
                            model = partner.photo.ifBlank { "https://images.unsplash.com/photo-1517841905240-472988babdf9" },
                            contentDescription = partner.name,
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .border(2.5.dp, Color(0xFFEC4899), CircleShape),
                            contentScale = ContentScale.Crop
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Progress Bar (% and current/next XP)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Lv.$intimacyLevel Progress ($progressPct%)",
                        color = Color(0xFFEC4899),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "$xpInLevel / $xpNeededForLevel XP",
                        color = Color(0xFF64748B),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                LinearProgressIndicator(
                    progress = { progressFrac },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = Color(0xFFEC4899),
                    trackColor = Color(0xFFFCE7F3)
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Intimacy Tasks (Firestore Synced)
                Surface(
                    color = Color.White,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, Color(0xFFFCE7F3)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "Daily Intimacy Tasks",
                            color = Color(0xFF1E1B2E),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        IntimacyTaskRow(
                            title = "Send romance gifts to your soulmate",
                            progressText = if (dailyGiftDone) "Completed (+${IntimacyXpEngine.DAILY_GIFT_REWARD_XP} XP)" else "0/1 • +${IntimacyXpEngine.DAILY_GIFT_REWARD_XP} XP",
                            isDone = dailyGiftDone
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        IntimacyTaskRow(
                            title = "Send message",
                            progressText = if (dailyMsgDone) "Completed (+${IntimacyXpEngine.DAILY_MSG_REWARD_XP} XP)" else "${dailyMsgCount.coerceAtMost(IntimacyXpEngine.DAILY_MSG_TARGET.toLong())}/${IntimacyXpEngine.DAILY_MSG_TARGET} • +${IntimacyXpEngine.DAILY_MSG_REWARD_XP} XP",
                            isDone = dailyMsgDone
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Intimacy Level Privileges
                Surface(
                    color = Color.White,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, Color(0xFFFCE7F3)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "Intimacy Level Privileges",
                            color = Color(0xFF1E1B2E),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        IntimacyXpEngine.privileges.forEach { priv ->
                            val unlocked = intimacyLevel >= priv.requiredLevel
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Text(priv.icon, fontSize = 16.sp)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text(
                                            text = priv.title,
                                            color = if (unlocked) Color(0xFF0F172A) else Color(0xFF94A3B8),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = priv.subtitle,
                                            color = Color(0xFF64748B),
                                            fontSize = 10.sp
                                        )
                                    }
                                }
                                Surface(
                                    color = if (unlocked) Color(0xFFDCFCE7) else Color(0xFFF1F5F9),
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (!unlocked) {
                                            Icon(
                                                Icons.Default.Lock,
                                                contentDescription = null,
                                                tint = Color(0xFF64748B),
                                                modifier = Modifier.size(10.dp)
                                            )
                                            Spacer(modifier = Modifier.width(3.dp))
                                        }
                                        Text(
                                            text = if (unlocked) "Unlocked" else "Lv.${priv.requiredLevel}",
                                            color = if (unlocked) Color(0xFF15803D) else Color(0xFF64748B),
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Button(
                    onClick = { showRelationshipChoice = true },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEC4899)),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                ) {
                    Text(
                        text = "💞 Invite to relationship",
                        color = Color.White,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }
        }
    }

    if (showRulesPopup) {
        IntimacyRulesDialog(onDismiss = { showRulesPopup = false })
    }

    if (showRelationshipChoice) {
        AlertDialog(
            onDismissRequest = { showRelationshipChoice = false },
            containerColor = Color(0xFF1B132E),
            title = {
                Text("Select Relationship Type", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Choose a relationship invite to open the Ring / Intimacy Gift flow:",
                        color = Color(0xFFCBD5E1),
                        fontSize = 12.sp
                    )
                    Button(
                        onClick = {
                            showRelationshipChoice = false
                            onDismiss()
                            onInviteRelationship("couple")
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEC4899)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("💑 Couple Relationship", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = {
                            showRelationshipChoice = false
                            onDismiss()
                            onInviteRelationship("bestie")
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7C3AED)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("🤝 Bestie Relationship", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showRelationshipChoice = false }) {
                    Text("Cancel", color = Color.LightGray)
                }
            }
        )
    }
}

@Composable
private fun IntimacyTaskRow(title: String, progressText: String, isDone: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "• $title",
            color = Color(0xFF334155),
            fontSize = 11.5.sp,
            modifier = Modifier.weight(1f)
        )
        Surface(
            color = if (isDone) Color(0xFFDCFCE7) else Color(0xFFFDF2F8),
            shape = RoundedCornerShape(50)
        ) {
            Text(
                text = progressText,
                color = if (isDone) Color(0xFF15803D) else Color(0xFFEC4899),
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
            )
        }
    }
}

@Composable
fun IntimacyRulesDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF1A132B),
        title = {
            Text("💗 Intimacy Rules", color = Color(0xFFFF80AB), fontWeight = FontWeight.Black, fontSize = 17.sp)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "1. Gift Points: 1 Diamond = 2 Intimacy Points. Romance-tagged gifts grant a +25% bonus multiplier.",
                    color = Color.White,
                    fontSize = 12.sp
                )
                Text(
                    text = "2. Daily Tasks: Sending messages & romance gifts grants free daily Intimacy XP synced with Firestore.",
                    color = Color.White,
                    fontSize = 12.sp
                )
                Text(
                    text = "3. 10% Reduced Thresholds: All Intimacy Level XP targets are reduced by 10% (e.g., Lv.2 = 90 XP, Lv.3 = 360 XP, Lv.4 = 810 XP).",
                    color = Color(0xFFFDE68A),
                    fontSize = 12.sp
                )
                Text(
                    text = "4. Inactivity Decay: After 3 days without interaction, 90 Intimacy Points/day are deducted (10% lower than standard 100 pts/day).",
                    color = Color(0xFFCBD5E1),
                    fontSize = 12.sp
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEC4899))
            ) {
                Text("Got it", color = Color.White)
            }
        }
    )
}
