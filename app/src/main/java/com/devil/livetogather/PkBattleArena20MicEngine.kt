package com.devil.livetogather

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage

object PkBadgeSystem {
    const val MIN_LEVEL = 1
    const val MAX_LEVEL = 50

    fun getPkWinBadgeLevel(user: UserProfile?): Int {
        if (user == null) return 0
        if (user.pkWins <= 0 && user.pkLevel <= 1) return 0
        return maxOf(user.pkWins, user.pkLevel).coerceIn(MIN_LEVEL, MAX_LEVEL)
    }

    fun badgeIdForLevel(level: Int): String = "badge_pk_win_lv_${level.coerceIn(MIN_LEVEL, MAX_LEVEL)}"

    fun drawableForLevel(level: Int): Int {
        val lvl = level.coerceIn(MIN_LEVEL, MAX_LEVEL)
        return when {
            lvl >= 40 -> R.drawable.ic_pk_badge_tier5
            lvl >= 30 -> R.drawable.ic_pk_badge_tier4
            lvl >= 20 -> R.drawable.ic_pk_badge_tier3
            lvl >= 10 -> R.drawable.ic_pk_badge_tier2
            else -> R.drawable.ic_pk_badge_tier1
        }
    }
}

/**
 * Lightweight, static, background-free PK Battle Win Badge (Level 1 to 50)
 * matching the app's realistic crossed-swords metallic shield style.
 */
@Composable
fun PkBattleWinBadge(
    level: Int,
    compact: Boolean = true,
    modifier: Modifier = Modifier
) {
    if (level <= 0) return
    val clampedLevel = level.coerceIn(PkBadgeSystem.MIN_LEVEL, PkBadgeSystem.MAX_LEVEL)
    val badgeSize = if (compact) 24.dp else 32.dp

    Box(
        modifier = modifier.size(badgeSize),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = PkBadgeSystem.drawableForLevel(clampedLevel)),
            contentDescription = "PK Win Level $clampedLevel",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Fit
        )
        Text(
            text = "$clampedLevel",
            color = if (clampedLevel in 10..39) Color(0xFF0F172A) else Color(0xFFFEF9C3),
            fontSize = if (compact) 8.5.sp else 11.sp,
            fontWeight = FontWeight.Black,
            maxLines = 1
        )
    }
}

/**
 * Sleek rounded Emblem + exact real-time received PK Gift amount pill underneath each mic seat.
 */
@Composable
fun PkSeatGiftEmblemPill(
    amount: Long,
    seatIndex: Int,
    modifier: Modifier = Modifier
) {
    val formatted = when {
        amount >= 1_000_000L -> String.format("%.1fM", amount / 1_000_000.0).replace(".0M", "M")
        amount >= 10_000L -> "${amount / 1000L}K"
        else -> "%,d".format(amount)
    }
    val pillColors = when (seatIndex % 3) {
        0 -> listOf(Color(0xFFD97706), Color(0xFFB45309))
        1 -> listOf(Color(0xFF2563EB), Color(0xFF1D4ED8))
        else -> listOf(Color(0xFFC026D3), Color(0xFF9333EA))
    }

    Surface(
        shape = RoundedCornerShape(50),
        color = Color.Transparent,
        modifier = modifier
            .background(Brush.horizontalGradient(pillColors), RoundedCornerShape(50))
            .padding(horizontal = 5.dp, vertical = 1.5.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(11.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFFEF08A)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Star,
                    contentDescription = null,
                    tint = Color(0xFFB45309),
                    modifier = Modifier.size(8.dp)
                )
            }
            Text(
                text = formatted,
                color = Color.White,
                fontSize = 8.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1
            )
        }
    }
}

/**
 * Classic Luxury Expandable "PK Gift" Battle Box:
 * - Collapsed: Slim top bar with timer, top leader & score, and Expand button.
 * - Expanded: Vertical top-to-bottom ranked list (#1, #2, #3...) with participant profile & real-time received PK Gift amount.
 */
@Composable
fun ExpandablePkGiftBattleBox(
    room: RoomItem,
    micSeats: List<MicSeat>,
    allProfiles: List<UserProfile>,
    remainingSec: Int,
    isHost: Boolean,
    onEndPk: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isExpanded by remember { mutableStateOf(false) }

    val participants = remember(room.pkParticipants, room.pkHost1Uid, room.pkHost2Uid, room.pkParticipantScores, micSeats, allProfiles) {
        val list = mutableListOf<Triple<String, String, String>>() // uid, name, photo
        if (room.pkParticipants.isNotEmpty()) {
            room.pkParticipants.forEach { p ->
                val uid = p["uid"]?.toString().orEmpty()
                if (uid.isNotBlank()) {
                    val prof = allProfiles.firstOrNull { it.uid == uid }
                    val name = prof?.name?.takeIf(String::isNotBlank) ?: p["name"]?.toString().orEmpty().ifBlank { "Member" }
                    val photo = prof?.photo?.takeIf(String::isNotBlank) ?: p["photo"]?.toString().orEmpty()
                    list.add(Triple(uid, name, photo))
                }
            }
        } else {
            if (room.pkHost1Uid.isNotBlank()) list.add(Triple(room.pkHost1Uid, room.pkHost1Name.ifBlank { "Host" }, room.pkHost1Photo))
            if (room.pkHost2Uid.isNotBlank()) list.add(Triple(room.pkHost2Uid, room.pkHost2Name.ifBlank { "Challenger" }, room.pkHost2Photo))
        }
        // Include any seated speaker who received gifts in this PK
        micSeats.filter { it.uid.isNotBlank() && list.none { x -> x.first == it.uid } }.forEach { s ->
            if ((room.pkParticipantScores[s.uid] ?: 0L) > 0L) {
                list.add(Triple(s.uid, s.name.ifBlank { "Speaker" }, s.photo))
            }
        }
        list.map { (uid, name, photo) ->
            val score = room.pkParticipantScores[uid] ?: 0L
            Triple(uid, name to photo, score)
        }.sortedByDescending { it.third }
    }

    val topScore = participants.firstOrNull()?.third?.coerceAtLeast(1L) ?: 1L
    val timerText = String.format("%02d:%02d", (remainingSec / 60).coerceAtLeast(0), (remainingSec % 60).coerceAtLeast(0))

    Surface(
        color = Color(0xFF14111E).copy(alpha = 0.88f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, Brush.horizontalGradient(listOf(Color(0xFFFDE047), Color(0xFFB45309)))),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { isExpanded = !isExpanded },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("⚔️ PK Gift", color = Color(0xFFFDE047), fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                    Surface(
                        color = Color(0xFF292038),
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(0.6.dp, Color(0xFFF59E0B).copy(alpha = 0.6f))
                    ) {
                        Text(
                            text = timerText,
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.5.dp)
                        )
                    }
                    if (!isExpanded && participants.isNotEmpty()) {
                        val leader = participants.first()
                        Text(
                            text = "#1 ${leader.second.first} • 💎 ${"%,d".format(leader.third)}",
                            color = Color(0xFFE2E8F0),
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (isHost && isExpanded) {
                        Text(
                            text = "End",
                            color = Color(0xFFFCA5A5),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clickable { onEndPk() }
                                .padding(horizontal = 4.dp)
                        )
                    }
                    Icon(
                        imageVector = if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                        contentDescription = if (isExpanded) "Collapse" else "Expand",
                        tint = Color(0xFFFDE047),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            if (isExpanded) {
                Spacer(modifier = Modifier.height(6.dp))
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    participants.forEachIndexed { idx, (_, namePhoto, score) ->
                        val ratio = (score.toFloat() / topScore.toFloat()).coerceIn(0.04f, 1f)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color.White.copy(alpha = 0.04f), RoundedCornerShape(8.dp))
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "#${idx + 1}",
                                color = if (idx == 0) Color(0xFFFDE047) else Color(0xFF94A3B8),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.width(24.dp)
                            )
                            AsyncImage(
                                model = namePhoto.second.ifEmpty { "https://images.unsplash.com/photo-1534528741775-53994a69daeb" },
                                contentDescription = namePhoto.first,
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape),
                                contentScale = ContentScale.Crop
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = namePhoto.first,
                                        color = Color.White,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    Text(
                                        text = "💎 ${"%,d".format(score)}",
                                        color = Color(0xFFFDE047),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                                Spacer(modifier = Modifier.height(3.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(4.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(Color.White.copy(alpha = 0.10f))
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(ratio)
                                            .fillMaxHeight()
                                            .background(Brush.horizontalGradient(listOf(Color(0xFFFDE047), Color(0xFFEF4444))))
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * 20-Mic PK Battle Stage (4 rows of 5 seats = 20 Mics) with custom PK Crossed-Swords Sofa behind every seat,
 * spaced cleanly so avatar frames never collide and leaving room at the bottom for live comments.
 */
@Composable
fun Pk20MicStageSection(
    seats: List<MicSeat>,
    currentUserId: String,
    isHost: Boolean,
    isLocalTalking: Boolean,
    allProfiles: List<UserProfile> = emptyList(),
    roomAdminIds: List<String> = emptyList(),
    userActiveFrame: String = "",
    userActiveMicEffect: String = "",
    activeEmojiReactions: Map<String, String> = emptyMap(),
    onSeatClick: (MicSeat) -> Unit,
    onProfileClick: ((MicSeat) -> Unit)? = null
) {
    val full20Seats = (0 until 20).map { idx ->
        seats.find { it.seatIndex == idx } ?: MicSeat(
            seatIndex = idx,
            label = if (idx == 0) "Host 👑" else "Mic ${idx + 1}",
            role = if (idx == 0) "host" else "speaker"
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 2.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        for (rowIdx in 0 until 4) {
            val start = rowIdx * 5
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.Top
            ) {
                for (colIdx in 0 until 5) {
                    val seat = full20Seats[start + colIdx]
                    val isMe = seat.uid == currentUserId && currentUserId.isNotBlank()
                    val isSeatHost = seat.seatIndex == 0 || seat.role == "host"
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        MicSeatView(
                            seat = seat,
                            isCurrentSelf = isMe,
                            isLocalTalking = isLocalTalking && isMe,
                            isHost = isSeatHost,
                            isRoomAdmin = roomAdminIds.contains(seat.uid),
                            isIntimacyLinked = false,
                            allProfiles = allProfiles,
                            roomAdminIds = roomAdminIds,
                            userActiveFrame = userActiveFrame,
                            userActiveMicEffect = userActiveMicEffect,
                            reactionEmoji = activeEmojiReactions[seat.uid],
                            categorySeatEmoji = "⚔️",
                            categorySeatLabel = "PK",
                            useObsidianSofa = false,
                            sofaDrawableRes = R.drawable.ic_pk_battle_sofa,
                            compactFiveCol = true,
                            onClick = { onSeatClick(seat) },
                            onProfileClick = { onProfileClick?.invoke(seat) ?: onSeatClick(seat) }
                        )
                    }
                }
            }
        }
    }
}
