package com.devil.livetogather

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class FamilyRankInfo(
    val title: String,
    val emoji: String,
    val minXp: Long,
    val color: Color
)

data class FamilyWayToLevelUp(
    val key: String,
    val title: String,
    val xpReward: Long,
    val dailyCap: Long,
    val icon: String
)

data class FamilyMemberStat(
    val uid: String = "",
    val name: String = "",
    val photoUrl: String = "",
    val personalXp: Long = 0L,
    val todayXp: Long = 0L,
    val giftSent: Long = 0L,
    val giftReceive: Long = 0L,
    val honorScore: Long = 0L,
    val taskProgress: Map<String, Long> = emptyMap()
)

object FamilyLevelEngine {
    // 10% reduced daily cap (Standard 10,000 -> 9,000)
    const val FAMILY_DAILY_CAP = 9000L

    // 10% reduced personal rank thresholds (Standard: 0, 500, 1500, 3500, 7500 -> 0, 450, 1350, 3150, 6750)
    val ranks = listOf(
        FamilyRankInfo("Private", "🪖", 0L, Color(0xFF64748B)),
        FamilyRankInfo("Corporal", "🎖️", 450L, Color(0xFF10B981)),
        FamilyRankInfo("Sergeant", "⭐", 1350L, Color(0xFF3B82F6)),
        FamilyRankInfo("Captain", "🛡️", 3150L, Color(0xFF9333EA)),
        FamilyRankInfo("General", "👑", 6750L, Color(0xFFF59E0B))
    )

    // 10% reduced task rewards & daily caps
    val waysToLevelUp = listOf(
        FamilyWayToLevelUp("mic_30m", "Take mic on family room 30 mins", 180L, 180L, "🎙️"),
        FamilyWayToLevelUp("recharge_diamonds", "Recharge diamonds", 90L, 450L, "💎"),
        FamilyWayToLevelUp("create_event", "Create family room event", 135L, 270L, "🎉"),
        FamilyWayToLevelUp("diamond_gifts", "Send/Receive diamond gifts in family room", 45L, 2700L, "🎁"),
        FamilyWayToLevelUp("truth_dare", "Play Truth & Dare", 90L, 270L, "🎲"),
        FamilyWayToLevelUp("draw_guess", "Play Draw & Guess", 90L, 270L, "🎨"),
        FamilyWayToLevelUp("family_pk_gifts", "Send gifts in family room PK", 135L, 900L, "⚔️"),
        FamilyWayToLevelUp("magic_box", "Open magic box", 90L, 450L, "✨")
    )

    fun todayKey(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    // 10% reduced Family Level XP requirement (Standard 1000 * l^2 -> 900 * l^2)
    fun familyXpForLevel(level: Int): Long {
        if (level <= 1) return 0L
        val l = (level - 1).toLong()
        return 900L * l * l
    }

    fun calculateFamilyLevel(xp: Long): Int {
        if (xp <= 0L) return 1
        var lvl = 1
        while (lvl < 100 && xp >= familyXpForLevel(lvl + 1)) {
            lvl++
        }
        return lvl
    }

    fun getFamilyProgress(xp: Long): Triple<Int, Long, Long> {
        val lvl = calculateFamilyLevel(xp)
        val currMin = familyXpForLevel(lvl)
        val nextMin = familyXpForLevel(lvl + 1)
        return Triple(lvl, (xp - currMin).coerceAtLeast(0L), (nextMin - currMin).coerceAtLeast(1L))
    }

    fun getMilitaryRank(personalXp: Long): FamilyRankInfo {
        return ranks.lastOrNull { personalXp >= it.minXp } ?: ranks.first()
    }

    fun getNextRank(personalXp: Long): FamilyRankInfo? {
        return ranks.firstOrNull { personalXp < it.minXp }
    }

    fun recordFamilyActionXp(
        db: FirebaseFirestore,
        roomId: String,
        uid: String,
        name: String,
        photoUrl: String,
        actionKey: String,
        xpDelta: Long,
        giftSentDelta: Long = 0L,
        giftReceiveDelta: Long = 0L,
        honorDelta: Long = 0L
    ) {
        if (roomId.isBlank() || uid.isBlank()) return
        val dayKey = todayKey()
        val roomRef = db.collection("rooms").document(roomId)
        val memberRef = roomRef.collection("family_members").document(uid)

        db.runTransaction { tx ->
            val roomSnap = tx.get(roomRef)
            val memSnap = tx.get(memberRef)

            val savedRoomDay = roomSnap.getString("familyDailyDate") ?: ""
            val roomTodayXp = if (savedRoomDay == dayKey) (roomSnap.getLong("familyDailyXp") ?: 0L) else 0L
            val allowedRoomXp = (FAMILY_DAILY_CAP - roomTodayXp).coerceAtLeast(0L)
            val effectiveXp = xpDelta.coerceAtMost(allowedRoomXp)

            val prevFamilyXp = roomSnap.getLong("familyXp") ?: 0L
            val newFamilyXp = prevFamilyXp + effectiveXp
            val newFamilyLevel = calculateFamilyLevel(newFamilyXp)

            val savedMemDay = memSnap.getString("todayDate") ?: ""
            val prevTodayXp = if (savedMemDay == dayKey) (memSnap.getLong("todayXp") ?: 0L) else 0L
            val prevPersonalXp = memSnap.getLong("personalXp") ?: 0L
            val prevSent = memSnap.getLong("giftSent") ?: 0L
            val prevRecv = memSnap.getLong("giftReceive") ?: 0L
            val prevHonor = memSnap.getLong("honorScore") ?: 0L

            @Suppress("UNCHECKED_CAST")
            val prevProgress = if (savedMemDay == dayKey) {
                (memSnap.get("taskProgress") as? Map<String, Long>)?.toMutableMap() ?: mutableMapOf()
            } else {
                mutableMapOf()
            }
            if (actionKey.isNotBlank()) {
                prevProgress[actionKey] = (prevProgress[actionKey] ?: 0L) + effectiveXp
            }

            tx.set(
                roomRef,
                mapOf(
                    "familyXp" to newFamilyXp,
                    "familyLevel" to newFamilyLevel,
                    "familyDailyXp" to (roomTodayXp + effectiveXp),
                    "familyDailyDate" to dayKey
                ),
                SetOptions.merge()
            )
            tx.set(
                memberRef,
                mapOf(
                    "uid" to uid,
                    "name" to name,
                    "photoUrl" to photoUrl,
                    "personalXp" to (prevPersonalXp + effectiveXp),
                    "todayXp" to (prevTodayXp + effectiveXp),
                    "todayDate" to dayKey,
                    "giftSent" to (prevSent + giftSentDelta),
                    "giftReceive" to (prevRecv + giftReceiveDelta),
                    "honorScore" to (prevHonor + honorDelta + effectiveXp),
                    "taskProgress" to prevProgress
                ),
                SetOptions.merge()
            )
            null
        }
    }
}

@Composable
fun FamilyRankChatBadge(personalXp: Long) {
    val rank = FamilyLevelEngine.getMilitaryRank(personalXp)
    Surface(
        color = rank.color.copy(alpha = 0.22f),
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(0.8.dp, rank.color)
    ) {
        Text(
            text = "${rank.emoji} ${rank.title}",
            color = Color.White,
            fontSize = 8.5.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
        )
    }
}

@Composable
fun FamilyLevelCenterDialog(
    room: RoomItem,
    currentUser: UserProfile,
    db: FirebaseFirestore,
    onDismiss: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) } // 0: Family Level, 1: Family Personal Level
    var showLeaderboard by remember { mutableStateOf(false) }
    var leaderboardTab by remember { mutableIntStateOf(0) } // 0: Gift sent, 1: Gift receive, 2: Honor

    var familyXp by remember { mutableLongStateOf(0L) }
    var familyTodayXp by remember { mutableLongStateOf(0L) }
    var myStat by remember { mutableStateOf(FamilyMemberStat(uid = currentUser.uid, name = currentUser.name, photoUrl = currentUser.photo)) }
    val familyMembers = remember { mutableStateListOf<FamilyMemberStat>() }
    val dayKey = remember { FamilyLevelEngine.todayKey() }

    DisposableEffect(room.id, currentUser.uid) {
        val roomReg = db.collection("rooms").document(room.id)
            .addSnapshotListener { snap, _ ->
                if (snap != null && snap.exists()) {
                    familyXp = snap.getLong("familyXp") ?: 0L
                    val d = snap.getString("familyDailyDate") ?: ""
                    familyTodayXp = if (d == dayKey) (snap.getLong("familyDailyXp") ?: 0L) else 0L
                }
            }
        val memReg = db.collection("rooms").document(room.id)
            .collection("family_members")
            .addSnapshotListener { snap, _ ->
                if (snap != null) {
                    val list = snap.documents.map { d ->
                        val td = d.getString("todayDate") ?: ""
                        @Suppress("UNCHECKED_CAST")
                        val prog = if (td == dayKey) (d.get("taskProgress") as? Map<String, Long>) ?: emptyMap() else emptyMap()
                        FamilyMemberStat(
                            uid = d.getString("uid") ?: d.id,
                            name = d.getString("name") ?: "Member",
                            photoUrl = d.getString("photoUrl") ?: "",
                            personalXp = d.getLong("personalXp") ?: 0L,
                            todayXp = if (td == dayKey) (d.getLong("todayXp") ?: 0L) else 0L,
                            giftSent = d.getLong("giftSent") ?: 0L,
                            giftReceive = d.getLong("giftReceive") ?: 0L,
                            honorScore = d.getLong("honorScore") ?: 0L,
                            taskProgress = prog
                        )
                    }
                    familyMembers.clear()
                    familyMembers.addAll(list)
                    myStat = list.firstOrNull { it.uid == currentUser.uid }
                        ?: FamilyMemberStat(uid = currentUser.uid, name = currentUser.name, photoUrl = currentUser.photo)
                }
            }
        onDispose {
            roomReg.remove()
            memReg.remove()
        }
    }

    val (famLevel, famInLvl, famNeeded) = FamilyLevelEngine.getFamilyProgress(familyXp)
    val famProgress = (famInLvl.toFloat() / famNeeded.toFloat()).coerceIn(0f, 1f)
    val myRank = FamilyLevelEngine.getMilitaryRank(myStat.personalXp)
    val nextRank = FamilyLevelEngine.getNextRank(myStat.personalXp)
    val myRankProgress = if (nextRank != null) {
        ((myStat.personalXp - myRank.minXp).toFloat() / (nextRank.minXp - myRank.minXp).coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)
    } else 1f

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF140E26)),
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.5.dp, Color(0xFFF59E0B).copy(alpha = 0.6f)),
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .padding(vertical = 18.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (showLeaderboard) "Show in family" else "Family Level System",
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Black
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            color = Color(0xFF2D1B4E),
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, Color(0xFFF59E0B)),
                            modifier = Modifier.clickable { showLeaderboard = !showLeaderboard }
                        ) {
                            Text(
                                text = if (showLeaderboard) "← Back" else "🏆 Show in family",
                                color = Color(0xFFFDE68A),
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        IconButton(onClick = onDismiss, modifier = Modifier.size(30.dp)) {
                            Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.LightGray)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                if (showLeaderboard) {
                    // Leaderboard Tabs: Gift sent, Gift receive, Honor
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("Gift sent", "Gift receive", "Honor").forEachIndexed { idx, label ->
                            val sel = leaderboardTab == idx
                            Surface(
                                color = if (sel) Color(0xFF7C3AED) else Color(0xFF1E1633),
                                shape = RoundedCornerShape(50),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { leaderboardTab = idx }
                            ) {
                                Text(
                                    text = label,
                                    color = if (sel) Color.White else Color(0xFF94A3B8),
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(vertical = 8.dp),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    val sorted = remember(familyMembers.toList(), leaderboardTab) {
                        when (leaderboardTab) {
                            0 -> familyMembers.sortedByDescending { it.giftSent }
                            1 -> familyMembers.sortedByDescending { it.giftReceive }
                            else -> familyMembers.sortedByDescending { it.honorScore }
                        }
                    }
                    if (sorted.isEmpty()) {
                        Text(
                            text = "No family activity recorded yet.",
                            color = Color(0xFF94A3B8),
                            fontSize = 12.sp,
                            modifier = Modifier.padding(vertical = 24.dp)
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(320.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            itemsIndexed(sorted) { index, item ->
                                val scoreVal = when (leaderboardTab) {
                                    0 -> item.giftSent
                                    1 -> item.giftReceive
                                    else -> item.honorScore
                                }
                                Surface(
                                    color = Color(0xFF1E1633),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "#${index + 1}",
                                            color = if (index < 3) Color(0xFFFBBF24) else Color(0xFF94A3B8),
                                            fontWeight = FontWeight.Black,
                                            fontSize = 13.sp,
                                            modifier = Modifier.width(28.dp)
                                        )
                                        AsyncImage(
                                            model = item.photoUrl.ifBlank { "https://images.unsplash.com/photo-1534528741775-53994a69daeb" },
                                            contentDescription = item.name,
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(CircleShape),
                                            contentScale = ContentScale.Crop
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = item.name,
                                                color = Color.White,
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            FamilyRankChatBadge(personalXp = item.personalXp)
                                        }
                                        Text(
                                            text = "%,d".format(scoreVal),
                                            color = Color(0xFFFBBF24),
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Black
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // Dual Tab Switcher: Family Level | Family Personal Level
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("Family Level", "Family Personal Level").forEachIndexed { idx, label ->
                            val sel = selectedTab == idx
                            Surface(
                                color = if (sel) Color(0xFF7C3AED) else Color(0xFF1F1736),
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(1.dp, if (sel) Color(0xFFF59E0B) else Color(0xFF332659)),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { selectedTab = idx }
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        color = if (sel) Color.White else Color(0xFF94A3B8),
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    if (selectedTab == 0) {
                        // Family Level Card
                        Surface(
                            color = Color(0xFF1F1736),
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.dp, Color(0xFFF59E0B).copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    AsyncImage(
                                        model = room.hostPhotoUrl.ifBlank { room.banner_image_url.ifBlank { "https://images.unsplash.com/photo-1511671782779-c97d3d27a1d4" } },
                                        contentDescription = room.title,
                                        modifier = Modifier
                                            .size(54.dp)
                                            .clip(CircleShape)
                                            .border(2.dp, Color(0xFFF59E0B), CircleShape),
                                        contentScale = ContentScale.Crop
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = room.title.ifBlank { room.roomName.ifBlank { "Family Room" } },
                                            color = Color.White,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Black,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Surface(
                                            color = Color(0xFFF59E0B),
                                            shape = RoundedCornerShape(50)
                                        ) {
                                            Text(
                                                text = "Family Lv.$famLevel",
                                                color = Color.Black,
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.Black,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = "Next Lv.${famLevel + 1}",
                                        color = Color(0xFFFDE68A),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${(famProgress * 100).toInt()}%",
                                        color = Color(0xFFFBBF24),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "$famInLvl / $famNeeded XP",
                                        color = Color(0xFFCBD5E1),
                                        fontSize = 11.sp
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                LinearProgressIndicator(
                                    progress = { famProgress },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(4.dp)),
                                    color = Color(0xFFF59E0B),
                                    trackColor = Color(0xFF2D224D)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("My Exp today: ${myStat.todayXp}", color = Color(0xFF94A3B8), fontSize = 11.sp)
                                    Text(
                                        "Daily limit: $familyTodayXp / ${FamilyLevelEngine.FAMILY_DAILY_CAP}",
                                        color = Color(0xFF34D399),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    } else {
                        // Family Personal Level Card
                        Surface(
                            color = Color(0xFF1F1736),
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.dp, myRank.color.copy(alpha = 0.6f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    AsyncImage(
                                        model = currentUser.photo.ifBlank { "https://images.unsplash.com/photo-1534528741775-53994a69daeb" },
                                        contentDescription = currentUser.name,
                                        modifier = Modifier
                                            .size(54.dp)
                                            .clip(CircleShape)
                                            .border(2.dp, myRank.color, CircleShape),
                                        contentScale = ContentScale.Crop
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = currentUser.name,
                                            color = Color.White,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Black
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        FamilyRankChatBadge(personalXp = myStat.personalXp)
                                    }
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = nextRank?.let { "Next: ${it.title} (${it.minXp} XP)" } ?: "Max Rank Achieved!",
                                        color = Color(0xFFFDE68A),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${(myRankProgress * 100).toInt()}%",
                                        color = Color(0xFF34D399),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                LinearProgressIndicator(
                                    progress = { myRankProgress },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(4.dp)),
                                    color = myRank.color,
                                    trackColor = Color(0xFF2D224D)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("My Exp today: ${myStat.todayXp}", color = Color(0xFF94A3B8), fontSize = 11.sp)
                                    Text("My Exp: ${myStat.personalXp}", color = Color(0xFFFBBF24), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Level Medals Showcase
                    Text(
                        text = "Level Medals (10% Reduced Thresholds)",
                        color = Color.White,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FamilyLevelEngine.ranks.forEach { r ->
                            val unlocked = myStat.personalXp >= r.minXp
                            Surface(
                                color = if (unlocked) r.color.copy(alpha = 0.22f) else Color(0xFF1A142B),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, if (unlocked) r.color else Color(0xFF2E2547)),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 6.dp, horizontal = 2.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(r.emoji, fontSize = 15.sp)
                                    Text(
                                        text = r.title,
                                        color = if (unlocked) Color.White else Color(0xFF64748B),
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = "${r.minXp}",
                                        color = Color(0xFF94A3B8),
                                        fontSize = 8.sp
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Ways to Level Up (Firestore Tracked)
                    Text(
                        text = "Ways to Level Up",
                        color = Color.White,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        FamilyLevelEngine.waysToLevelUp.forEach { way ->
                            val doneVal = (myStat.taskProgress[way.key] ?: 0L).coerceAtMost(way.dailyCap)
                            Surface(
                                color = Color(0xFF1F1736),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                        Text(way.icon, fontSize = 15.sp)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Column {
                                            Text(way.title, color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                                            Text("+${way.xpReward} XP • Cap ${way.dailyCap}/day", color = Color(0xFF94A3B8), fontSize = 9.5.sp)
                                        }
                                    }
                                    Text(
                                        text = "$doneVal/${way.dailyCap}",
                                        color = if (doneVal >= way.dailyCap) Color(0xFF34D399) else Color(0xFFFBBF24),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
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
