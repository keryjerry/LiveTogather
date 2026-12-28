package com.devil.livetogather

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.delay
import java.io.File
import java.io.FileOutputStream

object PromoShareBannerManager {

    const val PLAY_STORE_URL = "https://play.google.com/store/apps/details?id=com.devil.livetogather"
    const val PROMO_NOTIF_TYPE = "promo_share_banner"
    const val INTERVAL_24H_MS = 24L * 60L * 60L * 1000L
    const val BANNER_DISPLAY_SECONDS = 5

    @Volatile
    var suppressNextResumeTrigger: Boolean = false

    @Volatile
    private var inFlightNotifCheckUid: String? = null

    /**
     * Shares both the promotional banner image AND the clickable Google Play Store URL
     * via the Android Share Sheet (WhatsApp, Facebook, Instagram, Telegram, etc.).
     */
    fun sharePromoBannerWithLink(context: Context) {
        suppressNextResumeTrigger = true
        val shareText = buildString {
            append("🚀 Grow Your Audience & Earn More on LiveTogather! 🎥💎\n")
            append("Go live, receive gifts & earn big with your friends.\n\n")
            append("📲 Download LiveTogather on Google Play:\n")
            append(PLAY_STORE_URL)
        }

        try {
            val cacheFile = File(context.cacheDir, "livetogather_share_banner.jpg")
            if (!cacheFile.exists() || cacheFile.length() == 0L) {
                context.resources.openRawResource(R.drawable.banner_share_promo).use { input ->
                    FileOutputStream(cacheFile).use { output ->
                        input.copyTo(output)
                    }
                }
            }
            val imageUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                cacheFile
            )
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/jpeg"
                putExtra(Intent.EXTRA_STREAM, imageUri)
                putExtra(Intent.EXTRA_SUBJECT, "Join LiveTogather - Grow Your Audience & Earn More!")
                putExtra(Intent.EXTRA_TEXT, shareText)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(shareIntent, "Share LiveTogather with Friends").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        } catch (_: Exception) {
            val fallbackIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, "Join LiveTogather - Grow Your Audience & Earn More!")
                putExtra(Intent.EXTRA_TEXT, shareText)
            }
            val chooser = Intent.createChooser(fallbackIntent, "Share LiveTogather with Friends").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        }
    }

    /**
     * Delivers the official promotional banner notification to every registered user's
     * LiveTogather Official inbox in real-time Firestore immediately after update and
     * automatically every 24 hours thereafter.
     */
    fun ensureDailyOfficialPromoNotification(
        context: Context,
        currentUserId: String,
        db: FirebaseFirestore
    ) {
        if (currentUserId.isBlank()) return
        val now = System.currentTimeMillis()
        val prefs = context.getSharedPreferences("livetogather_promo_prefs", Context.MODE_PRIVATE)
        val localKey = "last_official_promo_banner_$currentUserId"
        val lastLocalMs = prefs.getLong(localKey, 0L)

        // Fast local guard to prevent duplicate writes within 24h on the same device
        if (lastLocalMs > 0L && (now - lastLocalMs) < INTERVAL_24H_MS) return
        if (inFlightNotifCheckUid == currentUserId) return
        inFlightNotifCheckUid = currentUserId

        val userRef = db.collection("users").document(currentUserId)
        userRef.get()
            .addOnSuccessListener { doc ->
                val lastRemoteMs = doc?.getLong("lastPromoBannerNotifAt") ?: 0L
                val effectiveLastMs = maxOf(lastLocalMs, lastRemoteMs)
                if (effectiveLastMs > 0L && (now - effectiveLastMs) < INTERVAL_24H_MS) {
                    prefs.edit().putLong(localKey, effectiveLastMs).apply()
                    inFlightNotifCheckUid = null
                    return@addOnSuccessListener
                }

                val notifId = "promo_share_$now"
                val notifData = hashMapOf(
                    "id" to notifId,
                    "targetUserId" to currentUserId,
                    "senderId" to "livetogather_official",
                    "senderName" to "LiveTogather Official",
                    "senderPhoto" to "",
                    "type" to PROMO_NOTIF_TYPE,
                    "senderType" to "official",
                    "title" to "🚀 Grow Your Audience & Earn More!",
                    "message" to "Share LiveTogather with your friends to grow faster, receive more gifts & earn big! Tap below to share your Play Store link: $PLAY_STORE_URL",
                    "timestamp" to now,
                    "isRead" to false
                )

                userRef.collection("notifications").document(notifId)
                    .set(notifData, SetOptions.merge())
                    .addOnSuccessListener {
                        prefs.edit().putLong(localKey, now).apply()
                        userRef.set(mapOf("lastPromoBannerNotifAt" to now), SetOptions.merge())
                        inFlightNotifCheckUid = null
                    }
                    .addOnFailureListener {
                        inFlightNotifCheckUid = null
                    }
            }
            .addOnFailureListener {
                inFlightNotifCheckUid = null
            }
    }
}

/**
 * Full-screen dimmed Home Screen Re-Entry Promotional Banner Dialog.
 * - Opens automatically when user exits and re-enters the app.
 * - Auto-dismisses after 5 seconds with a visible countdown + top-right Close (X) button.
 * - Tapping the banner opens the Android Share Sheet with the banner image & Play Store link.
 */
@Composable
fun ReEntryPromoBannerDialog(
    onDismiss: () -> Unit,
    onShareClick: () -> Unit
) {
    var secondsLeft by remember { mutableIntStateOf(PromoShareBannerManager.BANNER_DISPLAY_SECONDS) }

    LaunchedEffect(Unit) {
        while (secondsLeft > 0) {
            delay(1000L)
            secondsLeft -= 1
        }
        onDismiss()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = true
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.72f))
                .clickable(onClick = onDismiss)
                .padding(horizontal = 24.dp, vertical = 32.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 360.dp)
                    .aspectRatio(3f / 4f)
                    .clip(RoundedCornerShape(24.dp))
                    .clickable {
                        onShareClick()
                        onDismiss()
                    }
            ) {
                Image(
                    painter = painterResource(id = R.drawable.banner_share_promo),
                    contentDescription = "Grow Your Audience & Earn More on LiveTogather",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )

                // Top-right Countdown + Cross (X) Close Control
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.62f),
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f))
                    ) {
                        Text(
                            text = "${secondsLeft}s",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }

                    Surface(
                        color = Color.Black.copy(alpha = 0.68f),
                        shape = CircleShape,
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .size(34.dp)
                            .clickable(onClick = onDismiss)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close Banner",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Interactive promotional banner card rendered inside the LiveTogather Official inbox thread.
 */
@Composable
fun OfficialInboxPromoBannerCard(
    onShareClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 10.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(3f / 4f)
                .clip(RoundedCornerShape(14.dp))
                .clickable(onClick = onShareClick)
        ) {
            Image(
                painter = painterResource(id = R.drawable.banner_share_promo),
                contentDescription = "LiveTogather Official Promo Banner",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Button(
            onClick = onShareClick,
            shape = RoundedCornerShape(50),
            colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
            contentPadding = PaddingValues(0.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color(0xFF7C3AED), Color(0xFFEC4899))
                        ),
                        shape = RoundedCornerShape(50)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Share Play Store Link",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
