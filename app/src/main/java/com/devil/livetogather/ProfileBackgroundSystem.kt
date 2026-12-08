package com.devil.livetogather

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

const val PROFILE_THEME_DIAMOND_PRICE = 150_000L
const val PROFILE_PERSONAL_UNLOCK_PRICE = 300_000L
const val PROFILE_BG_DURATION_MS = 30L * 24L * 60L * 60L * 1000L // 1 Month (30 days)

data class ProfileBgThemeItem(
    val id: String,
    val title: String,
    val category: String, // "Queen" or "Warrior"
    val drawableRes: Int,
    val priceDiamonds: Long = PROFILE_THEME_DIAMOND_PRICE
)

val PROFILE_BG_CATALOG = listOf(
    ProfileBgThemeItem("bg_queen_1", "Celestial Empress", "Queen", R.drawable.bg_queen_1_celestial_gold),
    ProfileBgThemeItem("bg_queen_2", "Royal Crimson Queen", "Queen", R.drawable.bg_queen_2_crimson_rose),
    ProfileBgThemeItem("bg_queen_3", "Ice Crystal Queen", "Queen", R.drawable.bg_queen_3_ice_crystal),
    ProfileBgThemeItem("bg_queen_4", "Valkyrie Warrior", "Queen", R.drawable.bg_queen_4_valkyrie_warrior),
    ProfileBgThemeItem("bg_queen_5", "Emerald Goddess", "Queen", R.drawable.bg_queen_5_emerald_jade),
    ProfileBgThemeItem("bg_queen_6", "Cyber Neon Empress", "Queen", R.drawable.bg_queen_6_cyber_neon),
    ProfileBgThemeItem("bg_warrior_1", "Golden Emperor", "Warrior", R.drawable.bg_warrior_1_golden_emperor),
    ProfileBgThemeItem("bg_warrior_2", "Dragon Knight", "Warrior", R.drawable.bg_warrior_2_dragon_knight),
    ProfileBgThemeItem("bg_warrior_3", "Thunder King", "Warrior", R.drawable.bg_warrior_3_thunder_king),
    ProfileBgThemeItem("bg_warrior_4", "Shadow Samurai", "Warrior", R.drawable.bg_warrior_4_samurai_ronin),
    ProfileBgThemeItem("bg_warrior_5", "Spartan Titan", "Warrior", R.drawable.bg_warrior_5_spartan_titan),
    ProfileBgThemeItem("bg_warrior_6", "Cyber Commander", "Warrior", R.drawable.bg_warrior_6_cyber_commander)
)

fun resolveActiveProfileBackgroundIds(
    user: UserProfile,
    nowMs: Long = System.currentTimeMillis()
): List<String> {
    val vipLvl = user.getVipLevel()
    return user.profileBackgroundIds.filter { id ->
        when {
            id.startsWith("vip_bg_") -> {
                val reqVip = id.removePrefix("vip_bg_").toIntOrNull() ?: 99
                vipLvl >= reqVip
            }
            id.startsWith("personal_") -> {
                val idx = id.removePrefix("personal_").toIntOrNull() ?: -1
                user.personalBackgroundUnlockedUntil > nowMs && idx in user.personalBackgroundUrls.indices
            }
            else -> (user.ownedProfileBackgrounds[id] ?: 0L) > nowMs
        }
    }.take(4)
}

@Composable
fun ProfileDynamicBackgroundLayer(
    user: UserProfile,
    modifier: Modifier = Modifier,
    currentIndex: Int? = null,
    onIndexChange: ((Int) -> Unit)? = null
) {
    val nowMs = System.currentTimeMillis()
    val vipLvl = user.getVipLevel()

    val activeEntries = remember(
        user.profileBackgroundIds,
        user.ownedProfileBackgrounds,
        user.personalBackgroundUrls,
        user.personalBackgroundUnlockedUntil,
        vipLvl
    ) {
        resolveActiveProfileBackgroundIds(user, nowMs)
    }

    if (activeEntries.isEmpty()) {
        // Default for new users & non-equipped users: Fixed Home Screen Golden Glossy Background
        Image(
            painter = painterResource(id = R.drawable.bg_home_golden_gloss),
            contentDescription = "Default Golden Luxury Profile Background",
            contentScale = ContentScale.Crop,
            alignment = Alignment.Center,
            modifier = modifier.fillMaxSize()
        )
    } else if (activeEntries.size == 1) {
        ProfileBackgroundSingleItem(entryId = activeEntries.first(), user = user, modifier = modifier.fillMaxSize())
    } else {
        // Auto-sliding carousel every 2.5 seconds + manual navigation support
        var internalIndex by remember(activeEntries) { mutableIntStateOf(0) }
        val rawIndex = currentIndex ?: internalIndex
        val safeIndex = ((rawIndex % activeEntries.size) + activeEntries.size) % activeEntries.size
        var slideDirection by remember { mutableIntStateOf(1) }
        var previousIndex by remember { mutableIntStateOf(safeIndex) }

        LaunchedEffect(safeIndex, activeEntries.size) {
            if (safeIndex != previousIndex) {
                val forwardDist = (safeIndex - previousIndex + activeEntries.size) % activeEntries.size
                val backwardDist = (previousIndex - safeIndex + activeEntries.size) % activeEntries.size
                slideDirection = if (forwardDist <= backwardDist) 1 else -1
                previousIndex = safeIndex
            }
        }

        val setIndex: (Int) -> Unit = { nextIdx ->
            val wrapped = ((nextIdx % activeEntries.size) + activeEntries.size) % activeEntries.size
            if (onIndexChange != null) {
                onIndexChange(wrapped)
            } else {
                internalIndex = wrapped
            }
        }

        LaunchedEffect(activeEntries, safeIndex) {
            delay(2500L)
            slideDirection = 1
            setIndex((safeIndex + 1) % activeEntries.size)
        }

        var dragAccum by remember { mutableFloatStateOf(0f) }
        AnimatedContent(
            targetState = activeEntries[safeIndex],
            transitionSpec = {
                if (slideDirection >= 0) {
                    slideInHorizontally(animationSpec = tween(550)) { width -> -width } togetherWith
                        slideOutHorizontally(animationSpec = tween(550)) { width -> width }
                } else {
                    slideInHorizontally(animationSpec = tween(550)) { width -> width } togetherWith
                        slideOutHorizontally(animationSpec = tween(550)) { width -> -width }
                }
            },
            label = "profile_bg_carousel",
            modifier = modifier
                .fillMaxSize()
                .pointerInput(activeEntries, safeIndex) {
                    detectHorizontalDragGestures(
                        onDragStart = { dragAccum = 0f },
                        onHorizontalDrag = { _, dragAmount -> dragAccum += dragAmount },
                        onDragEnd = {
                            if (dragAccum > 60f) {
                                slideDirection = 1
                                setIndex((safeIndex + 1) % activeEntries.size)
                            } else if (dragAccum < -60f) {
                                slideDirection = -1
                                setIndex((safeIndex - 1 + activeEntries.size) % activeEntries.size)
                            }
                            dragAccum = 0f
                        }
                    )
                }
        ) { targetId ->
            ProfileBackgroundSingleItem(entryId = targetId, user = user, modifier = Modifier.fillMaxSize())
        }
    }
}

@Composable
private fun ProfileBackgroundSingleItem(
    entryId: String,
    user: UserProfile,
    modifier: Modifier = Modifier
) {
    when {
        entryId.startsWith("vip_bg_") -> {
            val lvl = entryId.removePrefix("vip_bg_").toIntOrNull() ?: 1
            val resId = getVipMobileBackgroundDrawable(lvl)
            if (resId != 0) {
                Image(
                    painter = painterResource(id = resId),
                    contentDescription = "VIP $lvl Background",
                    contentScale = ContentScale.Crop,
                    alignment = Alignment.TopCenter,
                    modifier = modifier
                )
            }
        }
        entryId.startsWith("personal_") -> {
            val idx = entryId.removePrefix("personal_").toIntOrNull() ?: -1
            val uri = user.personalBackgroundUrls.getOrNull(idx) ?: ""
            if (uri.isNotBlank()) {
                AsyncImage(
                    model = uri,
                    contentDescription = "Personal Background",
                    contentScale = ContentScale.Crop,
                    alignment = Alignment.TopCenter,
                    modifier = modifier
                )
            }
        }
        else -> {
            val item = PROFILE_BG_CATALOG.find { it.id == entryId }
            if (item != null) {
                Image(
                    painter = painterResource(id = item.drawableRes),
                    contentDescription = item.title,
                    contentScale = ContentScale.Crop,
                    alignment = Alignment.TopCenter,
                    modifier = modifier
                )
            } else {
                Image(
                    painter = painterResource(id = R.drawable.bg_home_golden_gloss),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = modifier
                )
            }
        }
    }
}

@Composable
fun ChangeProfileBackgroundDialog(
    currentUser: UserProfile,
    db: FirebaseFirestore,
    onUpdateUser: (UserProfile) -> Unit,
    onOpenVipCenter: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val nowMs = System.currentTimeMillis()
    val vipLvl = currentUser.getVipLevel()
    val isPersonalUnlocked = currentUser.personalBackgroundUnlockedUntil > nowMs
    var isUploadingPersonal by remember { mutableStateOf(false) }

    val personalImagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null && currentUser.uid.isNotBlank()) {
            isUploadingPersonal = true
            scope.launch(Dispatchers.IO) {
                val dataUri = ImageUploadManager.convertImageToFirestoreDataUri(context, uri)
                withContext(Dispatchers.Main) {
                    isUploadingPersonal = false
                    if (!dataUri.isNullOrBlank()) {
                        val updatedUrls = (currentUser.personalBackgroundUrls + dataUri).takeLast(4)
                        val newIdx = updatedUrls.lastIndex
                        val newId = "personal_$newIdx"
                        val updatedIds = (currentUser.profileBackgroundIds + newId).distinct().takeLast(4)
                        val updatedUser = currentUser.copy(
                            personalBackgroundUrls = updatedUrls,
                            profileBackgroundIds = updatedIds
                        )
                        onUpdateUser(updatedUser)
                        db.collection("users").document(currentUser.uid).set(
                            mapOf(
                                "personalBackgroundUrls" to updatedUrls,
                                "profileBackgroundIds" to updatedIds
                            ),
                            SetOptions.merge()
                        )
                        Toast.makeText(context, "Personal background added to carousel! ✨", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(context, "Could not load selected image.", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }

    fun toggleBackgroundSelection(bgId: String) {
        val current = currentUser.profileBackgroundIds.toMutableList()
        if (current.contains(bgId)) {
            current.remove(bgId)
        } else {
            if (current.size >= 4) current.removeAt(0)
            current.add(bgId)
        }
        val updated = currentUser.copy(profileBackgroundIds = current)
        onUpdateUser(updated)
        if (currentUser.uid.isNotBlank()) {
            db.collection("users").document(currentUser.uid).set(
                mapOf("profileBackgroundIds" to current),
                SetOptions.merge()
            )
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF140F24)),
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.2.dp, Color(0xFFFBBF24).copy(alpha = 0.8f)),
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .heightIn(max = 560.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Edit, contentDescription = null, tint = Color(0xFFFBBF24), modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Change Background", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Black)
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(26.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = Color(0xFF94A3B8), modifier = Modifier.size(18.dp))
                    }
                }

                Text(
                    text = "Select up to 4 backgrounds to auto-slide (2.5s • Manual ◀ ▶) • Balance: ${currentUser.diamonds} 💎",
                    color = Color(0xFFCBD5E1),
                    fontSize = 11.sp
                )
                Spacer(modifier = Modifier.height(10.dp))

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    // 1. Personal Local Storage Upload (300k Diamonds / 1 Month)
                    item {
                        Surface(
                            color = Color(0xFF1E1B3A),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, if (isPersonalUnlocked) Color(0xFF10B981) else Color(0xFFEC4899))
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("📱 Personal Local Storage Photo", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                        Text(
                                            text = if (isPersonalUnlocked) "Unlocked (1 Month) • Upload up to 4 photos" else "Locked • Unlock with 300k Diamonds (1 Month)",
                                            color = if (isPersonalUnlocked) Color(0xFF34D399) else Color(0xFFF472B6),
                                            fontSize = 10.5.sp
                                        )
                                    }
                                    Button(
                                        onClick = {
                                            if (isPersonalUnlocked) {
                                                personalImagePicker.launch("image/*")
                                            } else if (currentUser.uid.isNotBlank()) {
                                                val userRef = db.collection("users").document(currentUser.uid)
                                                val expiry = System.currentTimeMillis() + PROFILE_BG_DURATION_MS
                                                db.runTransaction { tx ->
                                                    val snap = tx.get(userRef)
                                                    val liveDiamonds = snap.getLong("diamonds") ?: currentUser.diamonds
                                                    if (liveDiamonds < PROFILE_PERSONAL_UNLOCK_PRICE) {
                                                        throw IllegalStateException("INSUFFICIENT_DIAMONDS")
                                                    }
                                                    val newBal = liveDiamonds - PROFILE_PERSONAL_UNLOCK_PRICE
                                                    val spentCount = (snap.getLong("diamondsSpentCount") ?: currentUser.diamondsSpentCount.toLong()) + 1L
                                                    tx.set(
                                                        userRef,
                                                        mapOf(
                                                            "diamonds" to newBal,
                                                            "coins" to newBal,
                                                            "diamondsSpentCount" to spentCount,
                                                            "personalBackgroundUnlockedUntil" to expiry
                                                        ),
                                                        SetOptions.merge()
                                                    )
                                                    newBal
                                                }.addOnSuccessListener { newBal ->
                                                    onUpdateUser(
                                                        currentUser.copy(
                                                            diamonds = newBal,
                                                            diamondsSpentCount = currentUser.diamondsSpentCount + 1,
                                                            personalBackgroundUnlockedUntil = expiry
                                                        )
                                                    )
                                                    Toast.makeText(context, "Personal Backgrounds Unlocked for 1 Month (-300,000 💎)! 🎉", Toast.LENGTH_SHORT).show()
                                                }.addOnFailureListener { e ->
                                                    val msg = if (e.message?.contains("INSUFFICIENT") == true) {
                                                        "Need 300,000 Diamonds to unlock Personal Uploads!"
                                                    } else {
                                                        "Unlock failed: ${e.localizedMessage ?: "Try again"}"
                                                    }
                                                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                                }
                                            }
                                        },
                                        enabled = !isUploadingPersonal,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (isPersonalUnlocked) Color(0xFF10B981) else Color(0xFFEC4899)
                                        ),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        shape = RoundedCornerShape(50),
                                        modifier = Modifier.height(32.dp)
                                    ) {
                                        if (!isPersonalUnlocked) {
                                            Icon(Icons.Default.Lock, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("300k 💎", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        } else {
                                            Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(if (isUploadingPersonal) "Loading..." else "Upload", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 2. VIP Membership Backgrounds
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("👑 VIP Palace Backgrounds", color = Color(0xFFFBBF24), fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                            if (vipLvl < 1) {
                                TextButton(onClick = { onDismiss(); onOpenVipCenter() }, contentPadding = PaddingValues(0.dp)) {
                                    Text("Get VIP →", color = Color(0xFF38BDF8), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items((1..5).toList()) { lvl ->
                                val bgId = "vip_bg_$lvl"
                                val isUnlocked = vipLvl >= lvl
                                val isSelected = currentUser.profileBackgroundIds.contains(bgId)
                                val resId = getVipMobileBackgroundDrawable(lvl)
                                Box(
                                    modifier = Modifier
                                        .size(width = 72.dp, height = 112.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .border(
                                            width = if (isSelected) 2.dp else 1.dp,
                                            color = if (isSelected) Color(0xFF10B981) else Color(0xFFFBBF24).copy(alpha = 0.5f),
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                        .clickable {
                                            if (isUnlocked) toggleBackgroundSelection(bgId)
                                            else { onDismiss(); onOpenVipCenter() }
                                        }
                                ) {
                                    Image(painter = painterResource(id = resId), contentDescription = "VIP $lvl", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .align(Alignment.BottomCenter)
                                            .background(Color.Black.copy(alpha = 0.65f))
                                            .padding(vertical = 3.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(if (isUnlocked) (if (isSelected) "✓ VIP $lvl" else "VIP $lvl") else "🔒 VIP $lvl", color = Color.White, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }

                    // 3. Female Queen & Male Warrior HD Themes (150k Diamonds / 1 Month)
                    item {
                        Text("⚔️ Queen & Warrior HD Themes (150k 💎 / 1 Month)", color = Color(0xFFF472B6), fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(6.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(PROFILE_BG_CATALOG) { theme ->
                                val isOwned = (currentUser.ownedProfileBackgrounds[theme.id] ?: 0L) > nowMs
                                val isSelected = currentUser.profileBackgroundIds.contains(theme.id)
                                Box(
                                    modifier = Modifier
                                        .size(width = 82.dp, height = 128.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .border(
                                            width = if (isSelected) 2.dp else 1.dp,
                                            color = if (isSelected) Color(0xFF10B981) else Color(0xFFEC4899).copy(alpha = 0.6f),
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                        .clickable {
                                            if (isOwned) {
                                                toggleBackgroundSelection(theme.id)
                                            } else if (currentUser.uid.isNotBlank()) {
                                                val userRef = db.collection("users").document(currentUser.uid)
                                                val expiry = System.currentTimeMillis() + PROFILE_BG_DURATION_MS
                                                db.runTransaction { tx ->
                                                    val snap = tx.get(userRef)
                                                    val liveDiamonds = snap.getLong("diamonds") ?: currentUser.diamonds
                                                    if (liveDiamonds < theme.priceDiamonds) {
                                                        throw IllegalStateException("INSUFFICIENT_DIAMONDS")
                                                    }
                                                    val newBal = liveDiamonds - theme.priceDiamonds
                                                    @Suppress("UNCHECKED_CAST")
                                                    val rawOwned = (snap.get("ownedProfileBackgrounds") as? Map<String, Any>) ?: emptyMap()
                                                    val newOwned = rawOwned.mapNotNull { (k, v) ->
                                                        (v as? Number)?.toLong()?.let { k to it }
                                                    }.toMap().toMutableMap().apply { put(theme.id, expiry) }
                                                    @Suppress("UNCHECKED_CAST")
                                                    val prevIds = (snap.get("profileBackgroundIds") as? List<String>) ?: currentUser.profileBackgroundIds
                                                    val newIds = (prevIds + theme.id).distinct().takeLast(4)
                                                    val spentCount = (snap.getLong("diamondsSpentCount") ?: currentUser.diamondsSpentCount.toLong()) + 1L
                                                    tx.set(
                                                        userRef,
                                                        mapOf(
                                                            "diamonds" to newBal,
                                                            "coins" to newBal,
                                                            "diamondsSpentCount" to spentCount,
                                                            "ownedProfileBackgrounds" to newOwned,
                                                            "profileBackgroundIds" to newIds
                                                        ),
                                                        SetOptions.merge()
                                                    )
                                                    Triple(newBal, newOwned, newIds)
                                                }.addOnSuccessListener { (newBal, newOwned, newIds) ->
                                                    onUpdateUser(
                                                        currentUser.copy(
                                                            diamonds = newBal,
                                                            diamondsSpentCount = currentUser.diamondsSpentCount + 1,
                                                            ownedProfileBackgrounds = newOwned,
                                                            profileBackgroundIds = newIds
                                                        )
                                                    )
                                                    Toast.makeText(context, "${theme.title} unlocked for 1 Month (-150,000 💎)! ✨", Toast.LENGTH_SHORT).show()
                                                }.addOnFailureListener { e ->
                                                    val msg = if (e.message?.contains("INSUFFICIENT") == true) {
                                                        "Need 150,000 Diamonds for ${theme.title}!"
                                                    } else {
                                                        "Purchase failed: ${e.localizedMessage ?: "Try again"}"
                                                    }
                                                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                                }
                                            }
                                        }
                                ) {
                                    Image(
                                        painter = painterResource(id = theme.drawableRes),
                                        contentDescription = theme.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = "Selected",
                                            tint = Color(0xFF10B981),
                                            modifier = Modifier.align(Alignment.TopEnd).padding(4.dp).size(16.dp)
                                        )
                                    }
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .align(Alignment.BottomCenter)
                                            .background(Color.Black.copy(alpha = 0.72f))
                                            .padding(horizontal = 4.dp, vertical = 4.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(theme.title, color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(
                                            text = if (isOwned) (if (isSelected) "Active" else "Owned") else "150k 💎",
                                            color = if (isOwned) Color(0xFF34D399) else Color(0xFFFBBF24),
                                            fontSize = 8.5.sp,
                                            fontWeight = FontWeight.Black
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
}
