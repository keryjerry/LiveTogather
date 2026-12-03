package com.devil.livetogather

import android.content.Context
import android.media.MediaPlayer
import android.net.Uri
import android.os.SystemClock
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.delay
import java.util.UUID

/**
 * =========================================================================
 * ROOM GIFTING & BACKPACK ENGINE
 * -------------------------------------------------------------------------
 * Features:
 * 1. 25 Realistic 3D Gifts (1 to 50 Diamonds) with transparent cutouts.
 * 2. 🎒 Backpack Tab (Inventory): Send stored gifts with 0 diamond cost.
 * 3. 🎯 Target Selector: "All Mics" (सबको) vs Individual Seated User Mic.
 * 4. 🔢 Quantity / Combo Multipliers: 1x, 10x, 20x, 100x.
 * 5. 🚀 Flight & Firecracker Burst Animation: Travels to mic, explodes with sparks.
 * =========================================================================
 */

// -------------------------------------------------------------------------
// 1. ROOM 3D GIFTS SECTION (STORE TAB)
// -------------------------------------------------------------------------
@Composable
fun RoomMicroGiftsSection(
    currentDiamonds: Long,
    seatedUsers: List<MicSeat>,
    onSendGift: (gift: RoomGiftItem, quantity: Int, targetSeatIndex: Int, targetUserName: String) -> Unit,
    onGoToRecharge: () -> Unit
) {
    var selectedCategory by remember { mutableStateOf("hindi_romantic") }
    var selectedGift by remember { mutableStateOf(ROOM_GIFT_CATALOG[0]) } // Default: Single Rose
    var selectedQuantity by remember { mutableIntStateOf(1) } // 1, 10, 20, 100
    var selectedTargetSeatIndex by remember { mutableIntStateOf(-1) } // -1 = All Mics
    var selectedTargetName by remember { mutableStateOf("All Mics") }
    var showRecipientGridDialog by remember { mutableStateOf(false) }

    val occupiedSeats = remember(seatedUsers) {
        seatedUsers.filter { it.uid.isNotBlank() }
    }

    val multiplier = if (selectedTargetSeatIndex == -1) {
        maxOf(1, occupiedSeats.size)
    } else {
        1
    }
    val totalCost = selectedGift.cost * selectedQuantity * multiplier
    val canAfford = currentDiamonds >= totalCost

    val filteredGifts = remember(selectedCategory) {
        when (selectedCategory) {
            "hindi_romantic" -> ROOM_GIFT_CATALOG.filter {
                it.id.startsWith("hindi_romantic_") || it.category == "romantic" || it.category == "intimacy" || it.id.contains("rose") || it.id.contains("heart") || it.id.contains("kiss") || it.id.contains("ring") || it.id.contains("lily") || it.id.contains("chocolate") || it.id.contains("teddy")
            }.sortedByDescending { it.id.startsWith("hindi_romantic_") }
            "intimacy" -> ROOM_GIFT_CATALOG.filter { it.category == "intimacy" || it.id.contains("ring", true) || it.name.contains("ring", true) || it.id.contains("rose", true) }
                .sortedByDescending { it.id.startsWith("proposal_ring_") }
            "romantic" -> ROOM_GIFT_CATALOG.filter { it.category == "romantic" }
            "sweet" -> ROOM_GIFT_CATALOG.filter { it.category == "sweet" || it.category == "floral" || it.category == "cute" }
            "party" -> ROOM_GIFT_CATALOG.filter { it.category == "party" || it.category == "magic" || it.category == "music" }
            "vip" -> ROOM_GIFT_CATALOG.filter { it.category == "vip" || it.category == "luxury" || it.category == "royal" || it.category == "divine" }
            else -> ROOM_GIFT_CATALOG
        }
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // ROW 1: TARGET MIC SELECTOR ("All Mics" vs Specific Seated Users)
        TargetMicSelectorRow(
            occupiedSeats = occupiedSeats,
            selectedTargetIndex = selectedTargetSeatIndex,
            onSelectTarget = { seatIndex, name ->
                selectedTargetSeatIndex = seatIndex
                selectedTargetName = name
            }
        )

        // ROW 2: CATEGORY FILTER CHIPS
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val categories = listOf(
                "hindi_romantic" to "❤️ हिंदी रोमांटिक",
                "all" to "🔥 All",
                "intimacy" to "💍 Proposal Ring",
                "romantic" to "🌹 Romance",
                "sweet" to "🍫 Sweets",
                "party" to "💥 Bombs & Party",
                "vip" to "👑 VIP & Royal"
            )
            items(categories) { (catId, label) ->
                val isSelected = selectedCategory == catId
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (isSelected) BrandGold else Color.White.copy(alpha = 0.08f))
                        .border(
                            1.dp,
                            if (isSelected) BrandGold else Color.White.copy(alpha = 0.15f),
                            RoundedCornerShape(16.dp)
                        )
                        .clickable { selectedCategory = catId }
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = label,
                        color = if (isSelected) BrandDark else Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // ROW 3: COMPACT 4-COLUMN 3D GIFTS GRID
        LazyVerticalGrid(
            columns = GridCells.Fixed(4),
            contentPadding = PaddingValues(vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            items(filteredGifts) { gift ->
                val isSelected = selectedGift.id == gift.id
                Compact3DGiftCard(
                    gift = gift,
                    isSelected = isSelected,
                    onClick = { selectedGift = gift }
                )
            }
        }

        if (showRecipientGridDialog) {
            RecipientSelectionGridDialog(
                occupiedSeats = occupiedSeats,
                selectedTargetIndex = selectedTargetSeatIndex,
                onSelectTarget = { seatIndex, name ->
                    selectedTargetSeatIndex = seatIndex
                    selectedTargetName = name
                    showRecipientGridDialog = false
                },
                onDismiss = { showRecipientGridDialog = false }
            )
        }

        // ROW 4: BOTTOM QUANTITY & ACTION BAR
        BottomGiftActionBar(
            currentDiamonds = currentDiamonds,
            totalCost = totalCost,
            selectedQuantity = selectedQuantity,
            multiplier = multiplier,
            selectedTargetName = selectedTargetName,
            canAfford = canAfford,
            onSelectQuantity = { selectedQuantity = it },
            onOpenRecipientGrid = { showRecipientGridDialog = true },
            onSend = {
                if (canAfford) {
                    onSendGift(selectedGift, selectedQuantity, selectedTargetSeatIndex, selectedTargetName)
                } else {
                    onGoToRecharge()
                }
            }
        )
    }
}

// -------------------------------------------------------------------------
// 2. BACKPACK SECTION (INVENTORY TAB)
// -------------------------------------------------------------------------
@Composable
fun BackpackSection(
    currentUser: UserProfile,
    seatedUsers: List<MicSeat>,
    onSendBackpackGift: (gift: RoomGiftItem, quantity: Int, targetSeatIndex: Int, targetUserName: String) -> Unit,
    onClaimStarterGifts: () -> Unit
) {
    val context = LocalContext.current
    var selectedTargetSeatIndex by remember { mutableIntStateOf(-1) }
    var selectedTargetName by remember { mutableStateOf("All Mics") }
    var selectedQuantity by remember { mutableIntStateOf(1) }
    var showRecipientGridDialog by remember { mutableStateOf(false) }

    val occupiedSeats = remember(seatedUsers) {
        seatedUsers.filter { it.uid.isNotBlank() }
    }

    // Match gifts user owns with ROOM_GIFT_CATALOG
    val backpackMap = currentUser.backpack
    val ownedGifts = remember(backpackMap) {
        ROOM_GIFT_CATALOG.filter { (backpackMap[it.id] ?: 0) > 0 }
    }

    var selectedBackpackGift by remember(ownedGifts) {
        mutableStateOf(ownedGifts.firstOrNull() ?: ROOM_GIFT_CATALOG[0])
    }

    val availableCount = backpackMap[selectedBackpackGift.id] ?: 0
    val multiplier = if (selectedTargetSeatIndex == -1) maxOf(1, occupiedSeats.size) else 1
    val requiredCount = selectedQuantity * multiplier
    val hasEnough = availableCount >= requiredCount

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (showRecipientGridDialog) {
            RecipientSelectionGridDialog(
                occupiedSeats = occupiedSeats,
                selectedTargetIndex = selectedTargetSeatIndex,
                onSelectTarget = { seatIndex, name ->
                    selectedTargetSeatIndex = seatIndex
                    selectedTargetName = name
                    showRecipientGridDialog = false
                },
                onDismiss = { showRecipientGridDialog = false }
            )
        }

        // Target Selector
        TargetMicSelectorRow(
            occupiedSeats = occupiedSeats,
            selectedTargetIndex = selectedTargetSeatIndex,
            onSelectTarget = { seatIndex, name ->
                selectedTargetSeatIndex = seatIndex
                selectedTargetName = name
            }
        )

        if (ownedGifts.isEmpty()) {
            // EMPTY BACKPACK WELCOME CARD
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF221730)),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.2.dp, BrandGold.copy(alpha = 0.7f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("🎒", fontSize = 44.sp)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Your Backpack is Empty",
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Collect daily gifts, win lucky spins, or claim your starter pack below to send gifts with 0 Diamonds!",
                        color = Color.LightGray,
                        fontSize = 11.sp,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = onClaimStarterGifts,
                        colors = ButtonDefaults.buttonColors(containerColor = BrandGold),
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = "🎁 Claim Free Starter Gifts (+5 Roses, +1 Bomb)",
                            color = BrandDark,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        } else {
            // GRID OF OWNED GIFTS
            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                contentPadding = PaddingValues(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                items(ownedGifts) { gift ->
                    val isSelected = selectedBackpackGift.id == gift.id
                    val count = backpackMap[gift.id] ?: 0

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(108.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isSelected) Color(0xFF38234D) else Color(0xFF1E1529))
                            .border(
                                width = if (isSelected) 2.dp else 0.8.dp,
                                color = if (isSelected) BrandGold else Color.White.copy(alpha = 0.12f),
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable { selectedBackpackGift = gift }
                            .padding(4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Image(
                                painter = painterResource(id = gift.drawableResId),
                                contentDescription = gift.name,
                                modifier = Modifier.size(52.dp),
                                contentScale = ContentScale.Fit
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = gift.name,
                                color = Color.White,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(1.dp))
                            Text(
                                text = "Free (0 💎)",
                                color = BrandCyan,
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        // Quantity Badge in top-right corner
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .clip(RoundedCornerShape(6.dp))
                                .background(Brush.horizontalGradient(listOf(BrandCoral, BrandOrange)))
                                .padding(horizontal = 5.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = "x$count",
                                color = Color.White,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }

            // BOTTOM BAR FOR BACKPACK
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF1C1327))
                    .border(1.dp, BrandGold.copy(alpha = 0.3f), RoundedCornerShape(14.dp))
                    .padding(8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Quantity Chips
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf(1, 5, 10).forEach { qty ->
                        val isQSel = selectedQuantity == qty
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isQSel) BrandGold else Color.White.copy(alpha = 0.08f))
                                .clickable { selectedQuantity = qty }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "${qty}x",
                                color = if (isQSel) BrandDark else Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Send Button
                Button(
                    onClick = {
                        if (hasEnough) {
                            onSendBackpackGift(selectedBackpackGift, selectedQuantity, selectedTargetSeatIndex, selectedTargetName)
                        } else {
                            Toast.makeText(context, "⚠️ You only have $availableCount in backpack!", Toast.LENGTH_SHORT).show()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (hasEnough) BrandCoral else Color.Gray
                    ),
                    shape = RoundedCornerShape(50),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = if (hasEnough) "Send Free 🎁 ($requiredCount/$availableCount)" else "Not Enough ($availableCount left)",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

// -------------------------------------------------------------------------
// 3. TARGET MIC SELECTOR ROW (All Mics vs Individual Seats)
// -------------------------------------------------------------------------
@Composable
fun TargetMicSelectorRow(
    occupiedSeats: List<MicSeat>,
    selectedTargetIndex: Int,
    onSelectTarget: (seatIndex: Int, targetName: String) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF171022))
            .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(12.dp))
            .padding(horizontal = 8.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "Target:",
            color = Color.Gray,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(modifier = Modifier.width(6.dp))

        LazyRow(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // "All Mics" Chip
            item {
                val isAllSelected = selectedTargetIndex == -1
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (isAllSelected) Brush.horizontalGradient(listOf(BrandCoral, BrandOrange)) else androidx.compose.ui.graphics.SolidColor(Color.White.copy(alpha = 0.08f)))
                        .clickable { onSelectTarget(-1, "All Mics") }
                        .padding(horizontal = 9.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("🔥", fontSize = 11.sp)
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = "All Mics (${maxOf(1, occupiedSeats.size)})",
                        color = Color.White,
                        fontSize = 10.5.sp,
                        fontWeight = if (isAllSelected) FontWeight.ExtraBold else FontWeight.Medium
                    )
                }
            }

            // Individual Seated Users Chips
            items(occupiedSeats) { seat ->
                val isSelected = selectedTargetIndex == seat.seatIndex
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (isSelected) BrandGold else Color.White.copy(alpha = 0.08f))
                        .border(
                            1.dp,
                            if (isSelected) BrandGold else Color.White.copy(alpha = 0.12f),
                            RoundedCornerShape(16.dp)
                        )
                        .clickable { onSelectTarget(seat.seatIndex, seat.name) }
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(Color.Gray)
                    ) {
                        AsyncImage(
                            model = seat.photo.ifEmpty { "https://images.unsplash.com/photo-1534528741775-53994a69daeb" },
                            contentDescription = seat.name,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (seat.seatIndex == 0) "Host (${seat.name.take(7)})" else seat.name.take(7),
                        color = if (isSelected) BrandDark else Color.White,
                        fontSize = 10.5.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }
        }
    }
}

// -------------------------------------------------------------------------
// 4. COMPACT 3D GIFT CARD (Transparent Cutout Item)
// -------------------------------------------------------------------------
@Composable
private fun Compact3DGiftCard(
    gift: RoomGiftItem,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val isVideo = gift.animationType == "video_mp4"
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(112.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (isSelected) Color(0xFF332048) else Color(0xFF1E1529))
            .border(
                width = if (isSelected) 2.dp else 0.8.dp,
                color = if (isSelected) BrandGold else Color.White.copy(alpha = 0.12f),
                shape = RoundedCornerShape(12.dp)
            )
            .clickable { onClick() }
            .padding(4.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Classic Video Thumbnail or 3D Cutout Image
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(if (isVideo) RoundedCornerShape(10.dp) else CircleShape)
                    .background(Color.White.copy(alpha = 0.05f))
                    .border(
                        0.8.dp,
                        if (isSelected) BrandGold else Color.White.copy(alpha = 0.15f),
                        if (isVideo) RoundedCornerShape(10.dp) else CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = gift.drawableResId),
                    contentDescription = gift.name,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = if (isVideo) ContentScale.Crop else ContentScale.Fit
                )
                if (isVideo) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(2.dp)
                            .background(Color.Black.copy(alpha = 0.72f), RoundedCornerShape(4.dp))
                            .padding(horizontal = 3.dp, vertical = 1.dp)
                    ) {
                        Text("▶ HD", fontSize = 7.sp, color = BrandGold, fontWeight = FontWeight.Bold)
                    }
                }
            }
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = if (gift.hindiName.isNotBlank()) gift.hindiName else gift.name,
                color = Color.White,
                fontSize = 9.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(1.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("💎", fontSize = 8.sp)
                Spacer(modifier = Modifier.width(2.dp))
                Text(
                    text = "${gift.cost}",
                    color = BrandGold,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }

        if (isSelected) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(BrandGold),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.Check,
                    contentDescription = "Selected",
                    tint = BrandDark,
                    modifier = Modifier.size(11.dp)
                )
            }
        }
    }
}

// -------------------------------------------------------------------------
// 5. BOTTOM QUANTITY & SEND ACTION BAR
// -------------------------------------------------------------------------
@Composable
private fun BottomGiftActionBar(
    currentDiamonds: Long,
    totalCost: Long,
    selectedQuantity: Int,
    multiplier: Int,
    selectedTargetName: String,
    canAfford: Boolean,
    onSelectQuantity: (Int) -> Unit,
    onOpenRecipientGrid: () -> Unit,
    onSend: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF1B1325))
            .border(1.dp, BrandGold.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left Column: Recipient Selector Pill Button & Quantity Combo Chips
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            // Prominent Recipient Selector Pill Button
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color(0xFF28193D),
                border = BorderStroke(1.dp, BrandGold.copy(alpha = 0.7f)),
                modifier = Modifier.clickable { onOpenRecipientGrid() }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("🎯 To:", color = Color(0xFFA699BF), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = selectedTargetName,
                        color = Color(0xFFFFD700),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text("▾", color = Color(0xFFFFD700), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }

            // Quantity Combo Chips (1x, 10x, 20x, 100x)
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf(1, 10, 20, 100).forEach { qty ->
                    val isSelected = selectedQuantity == qty
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isSelected) BrandGold else Color.White.copy(alpha = 0.08f))
                            .clickable { onSelectQuantity(qty) }
                            .padding(horizontal = 6.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = "${qty}x",
                            color = if (isSelected) BrandDark else Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Send Button & Total Calculation
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "Total: %,d 💎".format(totalCost),
                    color = BrandGold,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                if (multiplier > 1) {
                    Text(
                        text = "($multiplier Mics)",
                        color = Color.LightGray,
                        fontSize = 9.sp
                    )
                }
            }

            Spacer(modifier = Modifier.width(6.dp))

            Button(
                onClick = onSend,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (canAfford) BrandCoral else Color(0xFF55382A)
                ),
                shape = RoundedCornerShape(50),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Text(
                    text = if (canAfford) "SEND 🎁" else "+ Recharge",
                    color = Color.White,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}

// -------------------------------------------------------------------------
// RECIPIENT SELECTION GRID DIALOG (Modal Grid to pick any seated user or all)
// -------------------------------------------------------------------------
@Composable
fun RecipientSelectionGridDialog(
    occupiedSeats: List<MicSeat>,
    selectedTargetIndex: Int,
    onSelectTarget: (seatIndex: Int, targetName: String) -> Unit,
    onDismiss: () -> Unit
) {
    androidx.compose.ui.window.Dialog(
        onDismissRequest = onDismiss
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = Color(0xFF160F24),
            border = BorderStroke(1.5.dp, BrandGold.copy(alpha = 0.8f)),
            modifier = Modifier
                .fillMaxWidth(0.96f)
                .padding(8.dp)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "🎯 Select Gift Recipient",
                        color = Color(0xFFFFD700),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.size(26.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.LightGray)
                    }
                }
                Text(
                    text = "गिफ्ट किसे भेजना है चुनें (Tap to pick recipient)",
                    color = Color.White.copy(alpha = 0.65f),
                    fontSize = 10.5.sp,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))

                // Option 1: All Mics
                val isAllSelected = selectedTargetIndex == -1
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isAllSelected) Color(0xFF3B1E54) else Color(0xFF1E152B),
                    border = BorderStroke(1.2.dp, if (isAllSelected) BrandGold else Color.White.copy(alpha = 0.15f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            onSelectTarget(-1, "All Mics")
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("🌟", fontSize = 22.sp)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("All Mics (${maxOf(1, occupiedSeats.size)} Active)", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            Text("Send gift to all stage mic occupants at once", color = Color.LightGray, fontSize = 9.5.sp)
                        }
                        if (isAllSelected) {
                            Icon(Icons.Default.Check, contentDescription = "Selected", tint = BrandGold, modifier = Modifier.size(18.dp))
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                if (occupiedSeats.isEmpty()) {
                    Text(
                        text = "No users currently on stage mics.",
                        color = Color.Gray,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(vertical = 16.dp)
                    )
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 240.dp)
                    ) {
                        items(occupiedSeats) { seat ->
                            val isSelected = selectedTargetIndex == seat.seatIndex
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) Color(0xFF451952) else Color(0xFF201630),
                                border = BorderStroke(1.2.dp, if (isSelected) BrandGold else Color.White.copy(alpha = 0.12f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onSelectTarget(seat.seatIndex, seat.name)
                                    }
                            ) {
                                Column(
                                    modifier = Modifier.padding(6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(CircleShape)
                                            .border(1.5.dp, if (isSelected) BrandGold else Color(0xFF4A3B69), CircleShape)
                                    ) {
                                        AsyncImage(
                                            model = seat.photo.ifEmpty { "https://images.unsplash.com/photo-1534528741775-53994a69daeb" },
                                            contentDescription = seat.name,
                                            modifier = Modifier.fillMaxSize(),
                                            contentScale = ContentScale.Crop
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = seat.name,
                                        color = Color.White,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (seat.seatIndex == 0) "👑 Host" else "🎤 Mic ${seat.seatIndex}",
                                        color = if (isSelected) BrandGold else Color(0xFFA495BE),
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.SemiBold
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

// -------------------------------------------------------------------------
// 6. REALISTIC 3D MICRO-GIFT FLIGHT & FIRECRACKER BURST OVERLAY
// -------------------------------------------------------------------------
class GiftTargetRegistry {
    var overlayOriginInRoot: Offset by mutableStateOf(Offset.Zero)
    val centersByKey = mutableStateMapOf<String, Offset>()
    var isPkActive: Boolean by mutableStateOf(false)
    val pkParticipantScores = mutableStateMapOf<String, Long>()

    fun register(seatIndex: Int, uid: String, centerInRoot: Offset) {
        if (seatIndex >= 0) centersByKey["seat:$seatIndex"] = centerInRoot
        if (uid.isNotBlank()) centersByKey["uid:$uid"] = centerInRoot
    }

    fun resolveCenterDp(
        uid: String,
        seatIndex: Int,
        overlayWidthPx: Float,
        overlayHeightPx: Float,
        density: Density
    ): Pair<Float, Float>? {
        if (overlayWidthPx <= 0f || overlayHeightPx <= 0f) return null
        val centerInRoot = uid.takeIf { it.isNotBlank() }?.let { centersByKey["uid:$it"] }
            ?: seatIndex.takeIf { it >= 0 }?.let { centersByKey["seat:$it"] }
            ?: return null
        val relX = centerInRoot.x - overlayOriginInRoot.x - (overlayWidthPx / 2f)
        val relY = centerInRoot.y - overlayOriginInRoot.y - (overlayHeightPx / 2f)
        return with(density) { Pair(relX.toDp().value, relY.toDp().value) }
    }
}

val LocalGiftTargetRegistry = compositionLocalOf<GiftTargetRegistry?> { null }

private data class MicroGiftTarget(
    val uid: String,
    val seatIndex: Int,
    val coordsDp: Pair<Float, Float>
)

private fun fallbackSeatOffsetDp(seatIndex: Int): Pair<Float, Float> = when (seatIndex) {
    0 -> Pair(-115f, -240f)
    1 -> Pair(-38f, -240f)
    2 -> Pair(38f, -240f)
    3 -> Pair(115f, -240f)
    4 -> Pair(-115f, -140f)
    5 -> Pair(-38f, -140f)
    6 -> Pair(38f, -140f)
    7 -> Pair(115f, -140f)
    else -> Pair(0f, -180f)
}

@Composable
fun MicroGiftFlightAndBurstOverlay(
    giftEvent: GiftEvent,
    onFinished: () -> Unit,
    isVideoRoom: Boolean = false
) {
    val targetRegistry = LocalGiftTargetRegistry.current
    val density = LocalDensity.current
    var overlaySizePx by remember { mutableStateOf(IntSize.Zero) }

    val transition = rememberInfiniteTransition(label = "micro_anim")

    // Rotation angle for burst sparkles
    val burstRotation by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(1400, easing = LinearEasing), RepeatMode.Restart),
        label = "burst_rot"
    )

    // Pulse scale for celebration
    val burstPulse by transition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(tween(450, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "burst_pulse"
    )

    // Determine drawable
    val drawableId = remember(giftEvent.giftId) {
        giftEvent.drawableResId.takeIf { it != 0 }
            ?: ROOM_GIFT_CATALOG.find { it.id == giftEvent.giftId }?.drawableResId
            ?: R.drawable.gift_single_rose
    }

    // Build ordered sequential targets using live measured profile/mic coordinates
    val isCenterVideoTarget = isVideoRoom || giftEvent.targetMicSeatIndex == -99
    val targets = remember(
        giftEvent.id,
        giftEvent.receiverUserIds,
        giftEvent.targetUserId,
        giftEvent.targetMicSeatIndex,
        isVideoRoom,
        overlaySizePx,
        targetRegistry?.overlayOriginInRoot,
        targetRegistry?.centersByKey?.toMap()
    ) {
        val w = overlaySizePx.width.toFloat()
        val h = overlaySizePx.height.toFloat()
        val orderedUids = when {
            giftEvent.receiverUserIds.isNotEmpty() -> giftEvent.receiverUserIds.distinct()
            giftEvent.targetUserId.isNotBlank() -> listOf(giftEvent.targetUserId)
            else -> emptyList()
        }

        if (orderedUids.isNotEmpty()) {
            orderedUids.mapIndexed { idx, uid ->
                val seatHint = if (orderedUids.size == 1 && giftEvent.targetMicSeatIndex >= 0) giftEvent.targetMicSeatIndex else idx
                val live = targetRegistry?.resolveCenterDp(uid, seatHint, w, h, density)
                val fallback = if (isCenterVideoTarget) Pair(0f, 0f) else fallbackSeatOffsetDp(seatHint)
                MicroGiftTarget(uid = uid, seatIndex = seatHint, coordsDp = live ?: fallback)
            }
        } else if (isCenterVideoTarget) {
            val live = targetRegistry?.resolveCenterDp("", 0, w, h, density)
            listOf(MicroGiftTarget(uid = "", seatIndex = 0, coordsDp = live ?: Pair(0f, 0f)))
        } else if (giftEvent.targetMicSeatIndex == -1) {
            (0..7).mapNotNull { seatIdx ->
                val live = targetRegistry?.resolveCenterDp("", seatIdx, w, h, density)
                if (live != null) {
                    MicroGiftTarget(uid = "", seatIndex = seatIdx, coordsDp = live)
                } else {
                    MicroGiftTarget(uid = "", seatIndex = seatIdx, coordsDp = fallbackSeatOffsetDp(seatIdx))
                }
            }
        } else {
            val seatIdx = giftEvent.targetMicSeatIndex
            val live = targetRegistry?.resolveCenterDp("", seatIdx, w, h, density)
            listOf(MicroGiftTarget(uid = "", seatIndex = seatIdx, coordsDp = live ?: fallbackSeatOffsetDp(seatIdx)))
        }
    }

    val safeTargets = targets.ifEmpty { listOf(MicroGiftTarget("", -1, Pair(0f, 0f))) }
    val slotDurationMs = remember(safeTargets.size) {
        if (safeTargets.size <= 1) 2600L
        else (5600L / safeTargets.size).coerceIn(650L, 1400L)
    }
    val totalDurationMs = slotDurationMs * safeTargets.size

    var elapsedMs by remember(giftEvent.id) { mutableLongStateOf(0L) }
    LaunchedEffect(giftEvent.id, totalDurationMs) {
        val startTime = SystemClock.uptimeMillis()
        while (true) {
            val elapsed = SystemClock.uptimeMillis() - startTime
            elapsedMs = elapsed.coerceIn(0L, totalDurationMs)
            if (elapsed >= totalDurationMs) {
                onFinished()
                break
            }
            delay(16)
        }
    }

    val currentTargetIdx = (elapsedMs / slotDurationMs).toInt().coerceIn(0, safeTargets.lastIndex)
    val slotProgress = ((elapsedMs % slotDurationMs).toFloat() / slotDurationMs.toFloat()).coerceIn(0f, 1f)
    val activeTarget = safeTargets[currentTargetIdx]

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { coords ->
                overlaySizePx = coords.size
                targetRegistry?.overlayOriginInRoot = coords.positionInRoot()
            }
            .background(Color.Transparent),
        contentAlignment = Alignment.Center
    ) {
        // 1. TOP PROMINENT CELEBRATION ALERT BANNER
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 70.dp, start = 16.dp, end = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color.Black.copy(alpha = 0.90f))
                    .border(1.5.dp, BrandGold, RoundedCornerShape(50))
                    .padding(horizontal = 14.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .border(1.5.dp, BrandGold, CircleShape)
                ) {
                    AsyncImage(
                        model = giftEvent.senderPhoto.ifEmpty { "https://images.unsplash.com/photo-1534528741775-53994a69daeb" },
                        contentDescription = giftEvent.senderName,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                Column {
                    Text(
                        text = "🎉 ${giftEvent.senderName} gifted ${giftEvent.giftName} x${giftEvent.quantity}!",
                        color = BrandGold,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "To: ${giftEvent.targetUserName} • ${if (giftEvent.fromBackpack) "🎒 From Backpack" else "💎 ${giftEvent.cost}"}",
                        color = Color.White,
                        fontSize = 10.sp
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                Image(
                    painter = painterResource(id = drawableId),
                    contentDescription = giftEvent.giftName,
                    modifier = Modifier.size(32.dp),
                    contentScale = ContentScale.Fit
                )
            }
        }

        // 2. SEQUENTIAL PROFILE-TARGETED FLIGHT (0.0f..0.48f) & TOUCH BURST (0.48f..1.0f)
        val (targetX, targetY) = activeTarget.coordsDp
        val isBurstPhase = slotProgress > 0.48f

        if (!isBurstPhase) {
            val flightP = (slotProgress / 0.48f).coerceIn(0f, 1f)
            val startX = 0f
            val startY = 280f
            val ctrlX = ((startX + targetX) / 2f) + (if (targetX >= 0f) -36f else 36f)
            val ctrlY = minOf(startY, targetY) - 60f
            val currentX = (1 - flightP) * (1 - flightP) * startX + 2 * (1 - flightP) * flightP * ctrlX + flightP * flightP * targetX
            val currentY = (1 - flightP) * (1 - flightP) * startY + 2 * (1 - flightP) * flightP * ctrlY + flightP * flightP * targetY

            Box(
                modifier = Modifier
                    .offset(x = currentX.dp, y = currentY.dp)
                    .graphicsLayer(
                        rotationZ = flightP * 14f,
                        scaleX = 0.90f + flightP * 0.25f,
                        scaleY = 0.90f + flightP * 0.25f
                    ),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = drawableId),
                    contentDescription = giftEvent.giftName,
                    modifier = Modifier.size(if (isCenterVideoTarget) 104.dp else 88.dp),
                    contentScale = ContentScale.Fit
                )
            }
        } else {
            // Burst Phase: Touches & blasts right on the selected recipient's profile/mic at 100% full visibility!
            val burstP = ((slotProgress - 0.48f) / 0.52f).coerceIn(0f, 1f)
            val burstAlpha = if (burstP > 0.90f) ((1f - burstP) * 10f).coerceIn(0f, 1f) else 1f

            Box(
                modifier = Modifier
                    .offset(x = targetX.dp, y = targetY.dp)
                    .graphicsLayer(alpha = burstAlpha),
                contentAlignment = Alignment.Center
            ) {
                // Expanding Firecracker Sparkler Rays
                Box(
                    modifier = Modifier
                        .size(if (isCenterVideoTarget) 210.dp else 132.dp)
                        .graphicsLayer(rotationZ = burstRotation, scaleX = burstPulse, scaleY = burstPulse)
                        .border(
                            if (isCenterVideoTarget) 3.dp else 2.5.dp,
                            Brush.sweepGradient(listOf(BrandGold, Color(0xFFFF4081), Color(0xFFFF9800), BrandGold)),
                            CircleShape
                        )
                )

                // Sparkler Starburst Emojis
                Text(
                    if (isCenterVideoTarget) "💥 🎆 ✨ 🎆 💥" else "💥 ✨",
                    fontSize = if (isCenterVideoTarget) 34.sp else 26.sp
                )

                // Central 3D Gift Scaled Up During Touch Blast (100% opaque, zero haze/box)
                Image(
                    painter = painterResource(id = drawableId),
                    contentDescription = giftEvent.giftName,
                    modifier = Modifier
                        .size(if (isCenterVideoTarget) 124.dp else 96.dp)
                        .graphicsLayer(scaleX = 1.0f + burstP * 0.25f, scaleY = 1.0f + burstP * 0.25f),
                    contentScale = ContentScale.Fit
                )
            }
        }
    }
}
