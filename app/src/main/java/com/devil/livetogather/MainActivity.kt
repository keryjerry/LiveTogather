@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
package com.devil.livetogather

import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.zIndex

import java.util.Locale




import android.app.Activity

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import android.widget.MediaController
import android.widget.VideoView
import androidx.core.content.ContextCompat
import androidx.activity.ComponentActivity
import androidx.activity.enableEdgeToEdge
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.focus.FocusDirection
import android.view.WindowManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.viewinterop.AndroidView
import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.view.Surface
import android.view.TextureView
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.CompositingStrategy
import coil.Coil
import coil.ImageLoader
import coil.compose.AsyncImage
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.SetOptions
import java.text.SimpleDateFormat
import java.util.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

val BrandDark = Color(0xFF0B090A)
val BrandCard = Color(0xFF161214)
val BrandCardSubtle = Color(0xFF201A1D)
val BrandCoral = Color(0xFFFF5E62)
val BrandOrange = Color(0xFFFF9966)
val BrandBorder = Color(0xFF2A2226)
val BrandGold = Color(0xFFFFD700)
val BrandCyan = Color(0xFF00E5FF)
val BrandBlue = Color(0xFF3897F0)
val BrandGreen = Color(0xFF00E676)

val SETTINGS_TOPIC_OPTIONS = mapOf(
    "Interests" to listOf(
        "Travel, Cafe, Night Drives",
        "Music, Concerts & Festivals",
        "Fitness, Gym & Yoga",
        "Photography & Filmmaking",
        "Dancing & Clubbing",
        "Foodie, Cooking & Baking",
        "Movies, Series & Anime",
        "Reading, Books & Literature",
        "Gaming, Tech & Esports",
        "Trekking, Hiking & Nature",
        "Art, Painting & Design",
        "Fashion, Styling & Shopping"
    ),
    "Looking for" to listOf(
        "Long-term relationship",
        "Short-term relationship",
        "Long-term, open to short",
        "Short-term, open to long",
        "New friends & hangout",
        "Casual dating & coffee",
        "Marriage / Life partner",
        "Still figuring it out"
    ),
    "Open to..." to listOf(
        "New connections",
        "Serious commitment",
        "Monogamy",
        "Open / Non-monogamy",
        "Travel buddies",
        "Weekend party partner",
        "Exploring possibilities"
    ),
    "Add languages" to listOf(
        "English, Hindi, Bengali",
        "English, Hindi",
        "Hindi, Punjabi, English",
        "Hindi, Urdu, English",
        "Tamil, English, Hindi",
        "Telugu, English, Hindi",
        "Marathi, Hindi, English",
        "Gujarati, Hindi, English",
        "Bengali, English",
        "Spanish, English",
        "French, English",
        "German, English"
    ),
    "Zodiac" to listOf(
        "Aries ♈",
        "Taurus ♉",
        "Gemini ♊",
        "Cancer ♋",
        "Leo ♌",
        "Virgo ♍",
        "Libra ♎",
        "Scorpio ♏",
        "Sagittarius ♐",
        "Capricorn ♑",
        "Aquarius ♒",
        "Pisces ♓"
    ),
    "Education" to listOf(
        "Masters in Design",
        "Bachelors / Undergraduate",
        "Postgraduate / Masters",
        "Doctorate / PhD",
        "In College / University",
        "High School",
        "Trade / Vocational School",
        "Self-Taught / Entrepreneur"
    ),
    "Family Plans" to listOf(
        "Open to kids",
        "Want children",
        "Don't want children",
        "Have children & want more",
        "Have children & don't want more",
        "Not sure yet"
    ),
    "Communication Style" to listOf(
        "Big time texter",
        "Phone caller",
        "Video chatter",
        "Slow replier",
        "Better in person",
        "Memes are my love language"
    ),
    "Love Style" to listOf(
        "Quality time",
        "Words of affirmation",
        "Physical touch",
        "Acts of service",
        "Receiving gifts"
    ),
    "Pets" to listOf(
        "Dog lover",
        "Cat person",
        "Have dogs & cats",
        "Love all animals",
        "Birds / Reptiles",
        "Fish",
        "No pets",
        "Allergic to pets",
        "Want pets in future"
    ),
    "Drinking" to listOf(
        "Socially",
        "Never / Teetotaler",
        "On special occasions",
        "Frequently",
        "Sober / Quit drinking"
    ),
    "Smoking" to listOf(
        "No",
        "Non-smoker",
        "Social smoker",
        "Regular smoker",
        "Trying to quit",
        "Vape only"
    ),
    "Workout" to listOf(
        "Active",
        "Everyday",
        "Often (3-4 times/wk)",
        "Sometimes",
        "Never",
        "Yoga / Pilates",
        "Gym & Weightlifting",
        "Running / Cycling"
    ),
    "Social Media" to listOf(
        "@maya_livetogather",
        "Instagram: @maya_insta",
        "Snapchat: @maya_snap",
        "LinkedIn connected",
        "Prefer private"
    )
)

fun formatCompactDiamonds(value: Long): String {
    return when {
        value >= 1_000_000_000L -> String.format(Locale.US, "%.1fB", value / 1_000_000_000.0)
        value >= 1_000_000L -> String.format(Locale.US, "%.1fM", value / 1_000_000.0)
        value >= 10_000L -> String.format(Locale.US, "%.1fK", value / 1_000.0)
        else -> String.format(Locale.US, "%,d", value)
    }
}

class MainActivity : ComponentActivity() {
    private var initialDeepLinkRoomId: String? = null
    private var initialDeepLinkChatUserId: String? = null
    private var wasInBackground: Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        GooglePlayBillingManager.initialize(applicationContext)
        initialDeepLinkRoomId = extractRoomId(intent)
        initialDeepLinkChatUserId = extractChatUserId(intent)
        val imageLoader = ImageLoader.Builder(this)
            .memoryCache {
                coil.memory.MemoryCache.Builder(this)
                    .maxSizePercent(0.25)
                    .build()
            }
            .diskCache {
                coil.disk.DiskCache.Builder()
                    .directory(this.cacheDir.resolve("image_cache"))
                    .maxSizePercent(0.02)
                    .build()
            }
            .components {
                add(DataUriFetcher.Factory(this@MainActivity))
                add(DataUriFetcher.StringFactory(this@MainActivity))
            }
            .crossfade(true)
            .build()
        Coil.setImageLoader(imageLoader)
        if (intent?.getBooleanExtra("OPEN_INBOX", false) == true) {
            pendingDeepLinkOpenInbox.value = true
        }
        extractInboxDeepLink(intent)
        extractAcceptedCall(intent)?.let { pendingAcceptedPrivateCall.value = it }
        setContent {
            LiveTogatherApp(
                initialRoomId = initialDeepLinkRoomId,
                initialChatUserId = initialDeepLinkChatUserId
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val roomId = extractRoomId(intent)
        if (!roomId.isNullOrBlank()) {
            pendingDeepLinkRoomId.value = roomId
        }
        val chatUserId = extractChatUserId(intent)
        if (!chatUserId.isNullOrBlank()) {
            pendingDeepLinkChatUserId.value = chatUserId
        }
        if (intent.getBooleanExtra("OPEN_INBOX", false)) {
            pendingDeepLinkOpenInbox.value = true
        }
        extractInboxDeepLink(intent)
        extractAcceptedCall(intent)?.let { pendingAcceptedPrivateCall.value = it }
    }

    override fun onResume() {
        super.onResume()
        currentActivity = this
        if (wasInBackground) {
            wasInBackground = false
            if (PromoShareBannerManager.suppressNextResumeTrigger) {
                PromoShareBannerManager.suppressNextResumeTrigger = false
            } else {
                reEntryBannerTrigger.value += 1
            }
        }
        val uid = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid
        if (!uid.isNullOrBlank()) {
            com.google.firebase.firestore.FirebaseFirestore.getInstance().collection("users").document(uid).update(
                mapOf(
                    "isOnline" to true,
                    "lastActive" to System.currentTimeMillis()
                )
            )
        }
    }

    override fun onPause() {
        super.onPause()
        val uid = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid
        if (!uid.isNullOrBlank()) {
            com.google.firebase.firestore.FirebaseFirestore.getInstance().collection("users").document(uid).update(
                mapOf(
                    "isOnline" to false,
                    "lastActive" to System.currentTimeMillis()
                )
            )
        }
    }

    override fun onStop() {
        super.onStop()
        wasInBackground = true
    }

    override fun onDestroy() {
        super.onDestroy()
        if (currentActivity == this) {
            currentActivity = null
        }
    }

    private fun extractRoomId(intent: Intent?): String? {
        if (intent == null) return null
        return intent.getStringExtra("ROOM_ID")
            ?: intent.getStringExtra("extra_room_id")
            ?: intent.getStringExtra("roomId")
            ?: intent.data?.getQueryParameter("roomId")
    }

    private fun extractChatUserId(intent: Intent?): String? {
        if (intent == null) return null
        return intent.getStringExtra("OPEN_CHAT_USER_ID")
            ?: intent.getStringExtra("senderId")
            ?: intent.getStringExtra("chatUserId")
            ?: intent.getStringExtra("chatPartnerUid")
            ?: intent.data?.getQueryParameter("chatUserId")
    }

    private fun extractAcceptedCall(intent: Intent?): PrivateCallSession? {
        if (intent == null) return null
        val callId = intent.getStringExtra(IncomingCallService.EXTRA_CALL_ID).orEmpty()
        val channelName = intent.getStringExtra(IncomingCallService.EXTRA_CHANNEL_NAME).orEmpty()
        if (callId.isBlank() || channelName.isBlank()) return null
        return PrivateCallSession(
            callId = callId,
            channelName = channelName,
            callerUid = intent.getStringExtra(IncomingCallService.EXTRA_CALLER_UID).orEmpty(),
            callerName = intent.getStringExtra(IncomingCallService.EXTRA_CALLER_NAME).orEmpty(),
            callerPhoto = intent.getStringExtra(IncomingCallService.EXTRA_CALLER_PHOTO).orEmpty(),
            receiverUid = intent.getStringExtra(IncomingCallService.EXTRA_RECEIVER_UID).orEmpty(),
            status = "accepted"
        )
    }

    private fun extractInboxDeepLink(intent: Intent?) {
        if (intent == null) return
        val msgId = intent.getStringExtra("INBOX_MSG_ID")
        val viewTab = intent.getStringExtra("INBOX_VIEW_TAB")
        val route = intent.getStringExtra("DEEP_LINK_ROUTE")
        if (!msgId.isNullOrBlank()) {
            pendingDeepLinkInboxMsgId.value = msgId
            pendingDeepLinkOpenInbox.value = true
        }
        if (!viewTab.isNullOrBlank()) {
            pendingDeepLinkInboxTab.value = viewTab
            pendingDeepLinkOpenInbox.value = true
        }
        if (!route.isNullOrBlank()) {
            pendingDeepLinkRoute.value = route
            if (route.startsWith("inbox")) {
                pendingDeepLinkOpenInbox.value = true
            }
        }
    }

    companion object {
        var currentActivity: Activity? = null
        val reEntryBannerTrigger = mutableStateOf(1)
        val pendingDeepLinkRoomId = mutableStateOf<String?>(null)
        val pendingDeepLinkChatUserId = mutableStateOf<String?>(null)
        val pendingDeepLinkOpenInbox = mutableStateOf(false)
        val pendingDeepLinkInboxTab = mutableStateOf<String?>(null)
        val pendingDeepLinkInboxMsgId = mutableStateOf<String?>(null)
        val pendingDeepLinkRoute = mutableStateOf<String?>(null)
        val pendingAcceptedPrivateCall = mutableStateOf<PrivateCallSession?>(null)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LiveTogatherApp(initialRoomId: String? = null, initialChatUserId: String? = null) {
    val context = LocalContext.current
    val db = remember { FirebaseFirestore.getInstance() }
    val auth = remember { FirebaseAuth.getInstance() }
    val prefs = remember { context.getSharedPreferences("livetogather_user_prefs", Context.MODE_PRIVATE) }

    val deviceId = remember {
        try {
            Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID) ?: ""
        } catch (e: Exception) {
            ""
        }
    }

    // Persistent User ID: bound directly to Firebase Auth UID or SharedPreferences
    val initialUid = auth.currentUser?.uid
        ?: prefs.getString("user_uid", null)
        ?: "user_${UUID.randomUUID().toString().take(8)}"
    var currentUserId by remember { mutableStateOf(initialUid) }

    // Hydrate initial UserProfile from SharedPreferences (ensures profile survives reinstall)
    var currentUser by remember {
        val savedUserId = prefs.getString("profile_user_id", "") ?: ""
        val initialUserId = if (savedUserId.isNotBlank() && savedUserId.length == 8 && savedUserId.all { it.isDigit() }) {
            savedUserId
        } else {
            (10000000 + kotlin.math.abs(currentUserId.hashCode()) % 90000000).toString()
        }
        mutableStateOf(
            UserProfile(
                uid = currentUserId,
                userId = initialUserId,
                email = auth.currentUser?.email?.takeIf { it.isNotBlank() } ?: prefs.getString("profile_email", "") ?: "",
                deviceId = prefs.getString("profile_device_id", deviceId) ?: deviceId,
                name = prefs.getString("profile_name", "Maya") ?: "Maya",
                age = prefs.getInt("profile_age", 24),
                gender = prefs.getString("profile_gender", "Woman") ?: "Woman",
                city = prefs.getString("profile_city", "Kolkata") ?: "Kolkata",
                photo = prefs.getString("profile_photo", "https://images.unsplash.com/photo-1534528741775-53994a69daeb?auto=format&fit=crop&w=800&q=80") ?: "",
                activeIntent = prefs.getString("profile_active_intent", "free_tonight") ?: "free_tonight",
                bio = prefs.getString("profile_bio", "Love late-night coffee and spontaneous road trips 🚗") ?: "",
                hobbies = prefs.getString("profile_hobbies", "Dancing, Movies, Photography") ?: "",
                interests = prefs.getString("profile_interests", "Travel, Cafe, Night Drives") ?: "",
                profession = prefs.getString("profile_profession", "UX Designer") ?: "",
                education = prefs.getString("profile_education", "Masters in Design") ?: "",
                plan = prefs.getString("profile_plan", "Free") ?: "Free",
                locationName = prefs.getString("profile_location", "New Town, Kolkata") ?: "New Town, Kolkata",
                latitude = prefs.getString("profile_latitude", "22.5726")?.toDoubleOrNull() ?: 22.5726,
                longitude = prefs.getString("profile_longitude", "88.3639")?.toDoubleOrNull() ?: 88.3639,
                isLocationSet = prefs.getBoolean("profile_is_location_set", false),
                locationPrivacy = prefs.getString("profile_location_privacy", "public") ?: "public",
                maxDistanceKm = prefs.getInt("profile_max_distance", 53),
                showFurtherAway = prefs.getBoolean("profile_show_further", true),
                interestedIn = prefs.getString("profile_interested_in", "Women") ?: "Women",
                minAge = prefs.getInt("profile_min_age", 21),
                maxAge = prefs.getInt("profile_max_age", 29),
                current_room = prefs.getString("profile_current_room", "") ?: "",
                dailySwipeCount = prefs.getInt("profile_daily_swipe_count", 0),
                lastSwipeDate = prefs.getString("profile_last_swipe_date", "") ?: "",
                hostTrialStartDate = prefs.getLong("profile_host_trial_start", 0L),
                activeFrame = prefs.getString("profile_active_frame", "") ?: "",
                ownedFrames = prefs.getStringSet("profile_owned_frames", emptySet())?.toList() ?: emptyList(),
                officialRole = prefs.getString("profile_official_role", "") ?: "",
                diamonds = prefs.getLong("profile_diamonds", 0L),
                coins = prefs.getLong("profile_coins", prefs.getLong("profile_diamonds", 0L)),
                vipTrialStartDate = prefs.getLong("profile_vip_trial_start", 0L),
                vipTrialExpiryDate = prefs.getLong("profile_vip_trial_expiry", 0L),
                hasClaimedWelcomeBonus = prefs.getBoolean("profile_has_claimed_welcome_bonus", false),
                signupIpAddress = prefs.getString("profile_signup_ip", "") ?: "",
                isAdmin = isUserWhitelistedAdmin(auth.currentUser?.email ?: prefs.getString("profile_email", "") ?: ""),
                vipLevel = prefs.getInt("profile_vip_level", 0),
                honorLevel = prefs.getInt("profile_honor_level", 1),
                activeCrown = prefs.getString("profile_active_crown", "") ?: "",
                unlockedBadges = prefs.getStringSet("profile_unlocked_badges", emptySet())?.toList() ?: emptyList(),
                equippedBadges = try {
                    prefs.getStringSet("profile_equipped_badges", emptySet())?.toList() ?: emptyList()
                } catch (e: Exception) {
                    val csv = prefs.getString("profile_equipped_badges_csv", "") ?: ""
                    if (csv.isNotBlank()) csv.split(",").filter { it.isNotBlank() } else emptyList()
                },
                wealthLevel = prefs.getInt("profile_wealth_level", 1),
                wealthXp = prefs.getLong("profile_wealth_xp", 0L),
                charmLevel = prefs.getInt("profile_charm_level", 1),
                charmXp = prefs.getLong("profile_charm_xp", 0L),
                pkLevel = prefs.getInt("profile_pk_level", 1),
                pkWins = prefs.getInt("profile_pk_wins", 0),
                pkScore = prefs.getLong("profile_pk_score", 0L),
                emailPrivacy = prefs.getString("profile_email_privacy", "only_me") ?: "only_me",
                hasPasswordSet = prefs.getBoolean("profile_has_password_set", false)
            )
        )
    }

        var showSessionExpiredDialog by remember { mutableStateOf(false) }

    // Real-time synchronization of Admin Role, 8-digit User ID, Wallet Coins/Diamonds, and Wealth/Charm/PK Levels
    LaunchedEffect(currentUserId) {
        if (currentUserId.isNotBlank()) {
            db.collection("users").document(currentUserId)
                .addSnapshotListener { snapshot, _ ->
                    if (snapshot != null && snapshot.exists()) {
                        val currentAuthEmail = auth.currentUser?.email?.trim() ?: currentUser.email.trim()
                        val isWhitelisted = isUserWhitelistedAdmin(currentAuthEmail, currentUserId)
                        val adminFlag = isWhitelisted
                        val remoteSessionId = snapshot.getString("activeSessionId") ?: ""
                        val localSessionId = prefs.getString("activeSessionId", "") ?: ""
                        if (remoteSessionId.isNotBlank() && localSessionId.isNotBlank() && remoteSessionId != localSessionId) {
                            showSessionExpiredDialog = true
                        }
                        val updatedCoins = snapshot.getLong("coins") ?: snapshot.getLong("diamonds") ?: currentUser.coins
                        val updatedDiamonds = snapshot.getLong("diamonds") ?: currentUser.diamonds
                        val firestoreUserId = snapshot.getString("userId") ?: ""
                        val finalUserId = if (firestoreUserId.isNotBlank() && firestoreUserId.length == 8 && firestoreUserId.all { it.isDigit() }) {
                            firestoreUserId
                        } else currentUser.userId

                        val rawLvlFromDoc = snapshot.getLong("level")
                            ?: snapshot.getLong("userLevel")
                            ?: snapshot.getLong("user_level")
                            ?: snapshot.getLong("wealthLevel")
                            ?: snapshot.getLong("wealth_level")
                            ?: snapshot.getLong("lvl")
                        val updatedLevel = rawLvlFromDoc?.toInt() ?: currentUser.level
                        val updatedWealthXp = snapshot.getLong("wealthXp") ?: currentUser.wealthXp
                        val rawWealthLvl = snapshot.getLong("wealthLevel")?.toInt() ?: snapshot.getLong("wealth_level")?.toInt() ?: rawLvlFromDoc?.toInt()
                        val updatedWealthLvl = maxOf(updatedLevel, rawWealthLvl ?: LevelBadgeSystem.calculateLevelFromXp(updatedWealthXp))
                        val updatedVipLevel = (snapshot.getLong("vipLevel") ?: snapshot.getLong("vip_level") ?: currentUser.vipLevel.toLong()).toInt()
                        val updatedHonorLvl = (snapshot.getLong("honorLevel") ?: snapshot.getLong("honor_level") ?: currentUser.honorLevel.toLong()).toInt()
                        val updatedActiveCrown = snapshot.getString("activeCrown") ?: snapshot.getString("active_crown") ?: currentUser.activeCrown
                        @Suppress("UNCHECKED_CAST")
                        val updatedUnlockedBadges = (snapshot.get("unlockedBadges") as? List<String>) ?: (snapshot.get("unlocked_badges") as? List<String>) ?: currentUser.unlockedBadges
                        @Suppress("UNCHECKED_CAST")
                        val updatedEquippedBadges = (snapshot.get("equippedBadges") as? List<String>) ?: (snapshot.get("equipped_badges") as? List<String>) ?: currentUser.equippedBadges
                        val updatedCharmXp = snapshot.getLong("charmXp") ?: currentUser.charmXp
                        val updatedCharmLvl = snapshot.getLong("charmLevel")?.toInt() ?: LevelBadgeSystem.calculateLevelFromXp(updatedCharmXp)
                        val updatedPkWins = (snapshot.getLong("pkWins") ?: currentUser.pkWins.toLong()).toInt()
                        val updatedPkScore = snapshot.getLong("pkScore") ?: currentUser.pkScore
                        val rawPkLvl = snapshot.getLong("pkLevel")?.toInt()
                        val updatedPkLvl = rawPkLvl?.takeIf { it > 1 } ?: LevelBadgeSystem.calculatePkLevel(updatedPkWins)

                        val updatedEmail = auth.currentUser?.email?.takeIf { it.isNotBlank() } ?: snapshot.getString("email") ?: currentUser.email
                        val updatedEmailPrivacy = snapshot.getString("emailPrivacy") ?: currentUser.emailPrivacy
                        val updatedHasPasswordSet = snapshot.getBoolean("hasPasswordSet") ?: currentUser.hasPasswordSet
                        val updatedActiveFrame = snapshot.getString("activeFrame") ?: ""
                        val updatedActiveBorderFrame = snapshot.getString("activeProfileBorderFrame") ?: ""
                        val updatedActiveChatFrame = snapshot.getString("activeChatFrame") ?: ""
                        val updatedOfficialRole = snapshot.getString("officialRole") ?: currentUser.officialRole

                        if (isWhitelisted && snapshot.getBoolean("isAdmin") != true) {
                            db.collection("users").document(currentUserId).update("isAdmin", true)
                        } else if (!isWhitelisted && snapshot.getBoolean("isAdmin") == true) {
                            db.collection("users").document(currentUserId).update("isAdmin", false)
                        }

                        // Auto-Level Up Greetings Notification & Bonus Diamonds (2, 4, 5+ Diamonds)
                        val oldHighestLevel = maxOf(currentUser.wealthLevel, currentUser.charmLevel, currentUser.pkLevel)
                        val newHighestLevel = maxOf(updatedWealthLvl, updatedCharmLvl, updatedPkLvl)
                        if (newHighestLevel > oldHighestLevel && oldHighestLevel > 0) {
                            val bonusDiamonds: Long = when {
                                newHighestLevel <= 2 -> 2L
                                newHighestLevel <= 4 -> 4L
                                else -> 5L
                            }
                            db.collection("users").document(currentUserId).update("diamonds", FieldValue.increment(bonusDiamonds))
                            val greetingNotif = NotificationItem(
                                id = UUID.randomUUID().toString(),
                                targetUserId = currentUserId,
                                senderId = "system_livetogather",
                                senderName = "LiveTogather Team 👑",
                                senderPhoto = "",
                                type = "level_up_greeting",
                                title = "Level Up Greetings! Lv.$newHighestLevel 👑",
                                message = "Congratulations on reaching Level $newHighestLevel! LiveTogather has gifted you $bonusDiamonds bonus diamonds 💎 to celebrate!",
                                diamondsReceived = bonusDiamonds,
                                timestamp = System.currentTimeMillis()
                            )
                            db.collection("users").document(currentUserId)
                                .collection("notifications").document(greetingNotif.id).set(greetingNotif)
                            db.collection("notifications").document(greetingNotif.id).set(greetingNotif)

                            AppNotificationHelper.showSystemNotification(
                                context = context,
                                title = "Level Up Greetings! Lv.$newHighestLevel 👑",
                                message = "LiveTogather awarded you $bonusDiamonds bonus diamonds 💎 for reaching Level $newHighestLevel!",
                                isPurchaseAlert = true
                            )
                        }

                        if (currentUser.isAdmin != adminFlag || currentUser.coins != updatedCoins || currentUser.diamonds != updatedDiamonds ||
                            currentUser.userId != finalUserId || currentUser.wealthLevel != updatedWealthLvl || currentUser.wealthXp != updatedWealthXp ||
                            currentUser.charmLevel != updatedCharmLvl || currentUser.charmXp != updatedCharmXp ||
                            currentUser.pkLevel != updatedPkLvl || currentUser.pkWins != updatedPkWins || currentUser.pkScore != updatedPkScore ||
                            currentUser.email != updatedEmail || currentUser.emailPrivacy != updatedEmailPrivacy || currentUser.hasPasswordSet != updatedHasPasswordSet ||
                            currentUser.activeFrame != updatedActiveFrame || currentUser.activeProfileBorderFrame != updatedActiveBorderFrame || currentUser.activeChatFrame != updatedActiveChatFrame || currentUser.officialRole != updatedOfficialRole) {
                            currentUser = currentUser.copy(
                                isAdmin = adminFlag,
                                coins = updatedCoins,
                                diamonds = updatedDiamonds,
                                userId = finalUserId,
                                vipLevel = updatedVipLevel,
                                honorLevel = updatedHonorLvl,
                                activeCrown = updatedActiveCrown,
                                unlockedBadges = updatedUnlockedBadges,
                                equippedBadges = updatedEquippedBadges,
                                wealthLevel = updatedWealthLvl,
                                wealthXp = updatedWealthXp,
                                charmLevel = updatedCharmLvl,
                                charmXp = updatedCharmXp,
                                pkLevel = updatedPkLvl,
                                pkWins = updatedPkWins,
                                pkScore = updatedPkScore,
                                email = updatedEmail,
                                emailPrivacy = updatedEmailPrivacy,
                                hasPasswordSet = updatedHasPasswordSet,
                                activeFrame = updatedActiveFrame,
                                activeProfileBorderFrame = updatedActiveBorderFrame,
                                activeChatFrame = updatedActiveChatFrame,
                                officialRole = updatedOfficialRole
                            )
                            prefs.edit()
                                .putInt("profile_level", updatedLevel)
                                .putInt("profile_vip_level", updatedVipLevel)
                                .putInt("profile_honor_level", updatedHonorLvl)
                                .putString("profile_active_crown", updatedActiveCrown)
                                .putStringSet("profile_unlocked_badges", updatedUnlockedBadges.toSet())
                                .putStringSet("profile_equipped_badges", updatedEquippedBadges.toSet())
                                .putString("profile_active_frame", updatedActiveFrame)
                                .putString("profile_active_border_frame", updatedActiveBorderFrame)
                                .putString("profile_active_chat_frame", updatedActiveChatFrame)
                                .putString("profile_official_role", updatedOfficialRole)
                                .putBoolean("profile_is_admin", adminFlag)
                                .putLong("profile_coins", updatedCoins)
                                .putLong("profile_diamonds", updatedDiamonds)
                                .putString("profile_user_id", finalUserId)
                                .putInt("profile_wealth_level", updatedWealthLvl)
                                .putLong("profile_wealth_xp", updatedWealthXp)
                                .putInt("profile_charm_level", updatedCharmLvl)
                                .putLong("profile_charm_xp", updatedCharmXp)
                                .putInt("profile_pk_level", updatedPkLvl)
                                .putInt("profile_pk_wins", updatedPkWins)
                                .putLong("profile_pk_score", updatedPkScore)
                                .putString("profile_email", updatedEmail)
                                .putString("profile_email_privacy", updatedEmailPrivacy)
                                .putBoolean("profile_has_password_set", updatedHasPasswordSet)
                                .apply()
                        }
                    }
                }
        }
    }

    // Auto-check and expire VIP 1 7-Day trial if expired
    LaunchedEffect(Unit) {
        val verifiedProfile = WelcomeBonusManager.checkAndExpireVipTrialIfNeeded(context, currentUser)
        if (verifiedProfile != currentUser) {
            currentUser = verifiedProfile
        }
    }

    // First-Time Sign Up Welcome Bonus & 7-Day VIP 1 Dialog State
    var showWelcomeBonusDialog by remember {
        mutableStateOf(prefs.getBoolean(WelcomeBonusManager.PREF_SHOW_WELCOME_DIALOG, false))
    }

    // Auto-generate unique 8-digit User ID if missing or non-8-digit and persist to Firestore + Prefs
    LaunchedEffect(currentUser.userId, currentUserId) {
        if (currentUserId.isNotBlank()) {
            val validUserId = if (currentUser.userId.isNotBlank() && currentUser.userId.length == 8 && currentUser.userId.all { it.isDigit() }) {
                currentUser.userId
            } else {
                (10000000 + kotlin.math.abs(currentUserId.hashCode()) % 90000000).toString()
            }
            if (currentUser.userId != validUserId) {
                currentUser = currentUser.copy(userId = validUserId)
                saveProfileToPrefs(prefs, currentUser)
            }
            db.collection("users").document(currentUserId).update("userId", validUserId)
        }
    }

    // In-App Auto-Update System
    var availableAppUpdate by remember { mutableStateOf<AppUpdateInfo?>(null) }
    var updateDownloadProgress by remember { mutableFloatStateOf(-1f) }
    var updateDownloadedBytes by remember { mutableLongStateOf(0L) }
    var updateTotalBytes by remember { mutableLongStateOf(0L) }
    var isDownloadingUpdate by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        AppUpdateManager.checkForUpdate(
            context = context,
            onUpdateAvailable = { updateInfo ->
                availableAppUpdate = updateInfo
            }
        )
    }

    // Coin Store & Help Desk Modals for Room Access & TopUp
    var showAppCoinStoreModal by remember { mutableStateOf(false) }
    var helpDeskPackageForStore by remember { mutableStateOf<CoinPackageItem?>(null) }
    var showAppHelpDeskModal by remember { mutableStateOf(false) }

    var currentScreen by remember { mutableStateOf("discover") }
    var discoverTab by remember { mutableStateOf("cards") } // "cards" or "rooms"
    var selectedCategory by remember { mutableStateOf("all") }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var showLocationSetupDialog by remember { mutableStateOf(false) }
    var showPrivacyPolicy by remember { mutableStateOf(false) }

    // Runtime Notification Permission Engine (Ensures sound + heads-up pop-up alerts on Android 13+)
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            AppNotificationHelper.ensureChannels(context)
        }
    }

    LaunchedEffect(Unit) {
        AppNotificationHelper.ensureChannels(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    // Background GPS Auto-Detect Engine (silent background update like Tinder without blocking UI or dialog popups)
    val backgroundLocationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val fineGranted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true
        val coarseGranted = permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (fineGranted || coarseGranted) {
            silentlyUpdateGpsLocation(context, currentUserId, currentUser, db, prefs) { updated ->
                currentUser = updated
            }
        }
    }

    LaunchedEffect(currentUserId) {
        if (currentUserId.isNotBlank()) {
            val hasFine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
            val hasCoarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
            if (hasFine || hasCoarse) {
                silentlyUpdateGpsLocation(context, currentUserId, currentUser, db, prefs) { updated ->
                    currentUser = updated
                }
            } else {
                backgroundLocationPermissionLauncher.launch(
                    arrayOf(
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    )
                )
            }
        }
    }

    // Active App Presence Heartbeat Engine (Keeps User Online in Real-Time)
    LaunchedEffect(currentUserId) {
        if (currentUserId.isNotBlank()) {
            while (true) {
                db.collection("users").document(currentUserId).update(
                    mapOf(
                        "isOnline" to true,
                        "lastActive" to System.currentTimeMillis()
                    )
                )
                kotlinx.coroutines.delay(15_000L)
            }
        }
    }

    var showNotificationsDialog by remember { mutableStateOf(false) }
    var showAdminDashboardModal by remember { mutableStateOf(false) }


    var adminDashboardInitialTab by remember { mutableIntStateOf(0) }
    var showPostMomentDialog by remember { mutableStateOf(false) }
    var momentToEdit by remember { mutableStateOf<MomentItem?>(null) }
    var momentToDelete by remember { mutableStateOf<MomentItem?>(null) }
    var showDirectMessageDialog by remember { mutableStateOf<UserProfile?>(null) }
    var selectedUserProfile by remember { mutableStateOf<UserProfile?>(null) }
    var showCommentsMoment by remember { mutableStateOf<MomentItem?>(null) }
    var activeRoomDeck by remember { mutableStateOf<RoomItem?>(null) }
    var activeAudioRoom by remember { mutableStateOf<RoomItem?>(null) }
    var isAudioRoomMinimized by remember { mutableStateOf(false) }

    LaunchedEffect(activeAudioRoom?.id) {
        if (activeAudioRoom != null) {
            isAudioRoomMinimized = false
        }
    }

    // Automatic Live Room Deep-Linking from FCM Notification Intent
    val pendingDeepLink = MainActivity.pendingDeepLinkRoomId.value ?: initialRoomId
    LaunchedEffect(pendingDeepLink) {
        if (!pendingDeepLink.isNullOrBlank()) {
            val targetKey = pendingDeepLink.trim()
            db.collection("rooms").document(targetKey).get()
                .addOnSuccessListener { doc ->
                    if (doc != null && doc.exists()) {
                        val r = parseRoomFromDoc(doc)
                        activeAudioRoom = r
                        MainActivity.pendingDeepLinkRoomId.value = null
                    } else {
                        db.collection("rooms").whereEqualTo("roomId", targetKey).limit(1).get()
                            .addOnSuccessListener { snap ->
                                if (snap != null && !snap.isEmpty) {
                                    val r = parseRoomFromDoc(snap.documents[0])
                                    activeAudioRoom = r
                                }
                                MainActivity.pendingDeepLinkRoomId.value = null
                            }
                            .addOnFailureListener {
                                MainActivity.pendingDeepLinkRoomId.value = null
                            }
                    }
                }
                .addOnFailureListener {
                    MainActivity.pendingDeepLinkRoomId.value = null
                }
        }
    }
    var showCreateRoomDialog by remember { mutableStateOf(false) }
    var showGoLiveMyRoomsDialog by remember { mutableStateOf(false) }
    var createRoomInitialCategory by remember { mutableStateOf("free_tonight") }
    var activeCategoryHub by remember { mutableStateOf<IntentCategory?>(null) }
    var matchedPartner by remember { mutableStateOf<UserProfile?>(null) }
    var activeChatPartner by remember { mutableStateOf<UserProfile?>(null) }
    var isGlobalCapsuleExpanded by remember { mutableStateOf(true) }

// Automatic 1-on-1 Chat Deep-Linking from FCM Notification / Internal Intent
    val pendingChatLink = MainActivity.pendingDeepLinkChatUserId.value ?: initialChatUserId
    LaunchedEffect(pendingChatLink) {
        if (!pendingChatLink.isNullOrBlank()) {
            val targetUid = pendingChatLink.trim()
            db.collection("users").document(targetUid).get()
                .addOnSuccessListener { doc ->
                    if (doc != null && doc.exists()) {
                        val partner = parseUserProfileFromDoc(doc).copy(uid = doc.id)
                        activeChatPartner = partner
                    }
                    MainActivity.pendingDeepLinkChatUserId.value = null
                }
                .addOnFailureListener {
                    MainActivity.pendingDeepLinkChatUserId.value = null
                }
        }
    }
    var showMainSubscriptionModal by remember { mutableStateOf(false) }
    var subscriptionPaywallNotice by remember { mutableStateOf<String?>(null) }
    var showHostTrialOfferDialog by remember { mutableStateOf(false) }

    // Real-time Lists from Firestore
    val discoverProfiles = remember { mutableStateListOf<UserProfile>() }
    val incomingSwipes = remember { mutableStateListOf<SwipeRecord>() }
    val matches = remember { mutableStateListOf<MatchItem>() }
    val moments = remember { mutableStateListOf<MomentItem>() }
    val notifications = remember { mutableStateListOf<NotificationItem>() }
    val chatMessages = remember { mutableStateListOf<ChatMessage>() }
    val roomsList = remember { mutableStateListOf<RoomItem>() }

    // Top Search Bar State (Dual-Mode: Room vs User)
    var isSearchExpanded by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var searchMode by remember { mutableStateOf("room") } // "room" or "user"
    val searchRoomResults = remember { mutableStateListOf<RoomItem>() }
    val searchUserResults = remember { mutableStateListOf<UserProfile>() }
    var isSearching by remember { mutableStateOf(false) }

    LaunchedEffect(searchQuery, searchMode) {
        val q = searchQuery.trim()
        if (q.isBlank()) {
            searchRoomResults.clear()
            searchUserResults.clear()
            isSearching = false
            return@LaunchedEffect
        }
        if (searchMode == "room") {
            // 1. Instant local search from active roomsList
            val local = roomsList.filter { r ->
                r.id.contains(q, ignoreCase = true) ||
                r.roomId.contains(q, ignoreCase = true) ||
                r.title.contains(q, ignoreCase = true) ||
                r.roomName.contains(q, ignoreCase = true) ||
                r.hostName.contains(q, ignoreCase = true)
            }
            searchRoomResults.clear()
            searchRoomResults.addAll(local)

            // 2. Debounced Firestore lookup with timeout so spinner never hangs
            isSearching = local.isEmpty()
            kotlinx.coroutines.delay(250)
            try {
                kotlinx.coroutines.withTimeoutOrNull(8000L) {
                    val found = mutableListOf<RoomItem>()
                    val exactDocs = try {
                        db.collection("rooms").whereEqualTo("roomId", q).limit(10).get().await()
                    } catch (_: Exception) { null }
                    if (exactDocs != null && !exactDocs.isEmpty) {
                        found.addAll(exactDocs.documents.mapNotNull { parseRoomFromDoc(it) })
                    }
                    if (found.isEmpty()) {
                        val directDoc = try {
                            db.collection("rooms").document(q).get().await()
                        } catch (_: Exception) { null }
                        if (directDoc != null && directDoc.exists()) {
                            parseRoomFromDoc(directDoc)?.let { found.add(it) }
                        }
                    }
                    if (found.isEmpty()) {
                        val scanDocs = try {
                            db.collection("rooms").limit(200).get().await()
                        } catch (_: Exception) {
                            try {
                                db.collection("rooms").limit(200).get(com.google.firebase.firestore.Source.CACHE).await()
                            } catch (_: Exception) { null }
                        }
                        if (scanDocs != null) {
                            for (doc in scanDocs.documents) {
                                val r = parseRoomFromDoc(doc) ?: continue
                                if (r.hostUid.startsWith("dummy") || doc.id.startsWith("dummy")) continue
                                if (r.id.contains(q, ignoreCase = true) ||
                                    r.roomId.contains(q, ignoreCase = true) ||
                                    r.title.contains(q, ignoreCase = true) ||
                                    r.roomName.contains(q, ignoreCase = true) ||
                                    r.hostName.contains(q, ignoreCase = true)
                                ) {
                                    found.add(r)
                                }
                            }
                        }
                    }
                    for (item in found) {
                        if (searchRoomResults.none { it.id == item.id }) {
                            searchRoomResults.add(item)
                        }
                    }
                }
            } finally {
                isSearching = false
            }
        } else {
            // 1. Instant local search from discoverProfiles + currentUser
            val allUsersList = (discoverProfiles + currentUser).distinctBy { it.uid }
            val local = allUsersList.filter { u ->
                u.uid.contains(q, ignoreCase = true) ||
                u.userId.contains(q, ignoreCase = true) ||
                u.name.contains(q, ignoreCase = true) ||
                u.city.contains(q, ignoreCase = true)
            }
            searchUserResults.clear()
            searchUserResults.addAll(local)

            // 2. Debounced Firestore lookup by userId, email, uid, or parsed profile scan
            isSearching = local.isEmpty()
            kotlinx.coroutines.delay(250)
            try {
                kotlinx.coroutines.withTimeoutOrNull(8000L) {
                    val found = mutableListOf<UserProfile>()
                    if (q.all { it.isDigit() } && q.length >= 3) {
                        val exactDocs = try {
                            db.collection("users").whereEqualTo("userId", q).limit(10).get().await()
                        } catch (_: Exception) { null }
                        if (exactDocs != null && !exactDocs.isEmpty) {
                            found.addAll(exactDocs.documents.mapNotNull { parseUserProfileFromDoc(it) })
                        }
                    } else if (q.contains("@")) {
                        val emailDocs = try {
                            db.collection("users").whereEqualTo("email", q.lowercase()).limit(5).get().await()
                        } catch (_: Exception) { null }
                        if (emailDocs != null && !emailDocs.isEmpty) {
                            found.addAll(emailDocs.documents.mapNotNull { parseUserProfileFromDoc(it) })
                        }
                    } else {
                        val directDoc = try {
                            db.collection("users").document(q).get().await()
                        } catch (_: Exception) { null }
                        if (directDoc != null && directDoc.exists()) {
                            parseUserProfileFromDoc(directDoc)?.let { found.add(it) }
                        }
                    }
                    if (found.isEmpty()) {
                        val scanDocs = try {
                            db.collection("users").limit(250).get().await()
                        } catch (_: Exception) {
                            try {
                                db.collection("users").limit(250).get(com.google.firebase.firestore.Source.CACHE).await()
                            } catch (_: Exception) { null }
                        }
                        if (scanDocs != null) {
                            for (doc in scanDocs.documents) {
                                if (doc.id.startsWith("dummy") || doc.id.startsWith("seed_")) continue
                                val u = parseUserProfileFromDoc(doc)
                                if (u.uid.contains(q, ignoreCase = true) ||
                                    u.userId.contains(q, ignoreCase = true) ||
                                    u.name.contains(q, ignoreCase = true) ||
                                    u.email.contains(q, ignoreCase = true) ||
                                    u.city.contains(q, ignoreCase = true)
                                ) {
                                    found.add(u)
                                }
                            }
                        }
                    }
                    for (item in found) {
                        if (searchUserResults.none { it.uid == item.uid }) {
                            searchUserResults.add(item)
                        }
                    }
                }
            } finally {
                isSearching = false
            }
        }
    }

    // Real-Time Cloud Firestore Refresh Engine (Zero Dummy Data, Direct Source.SERVER)
    val refreshEngine = remember { FirestoreRefreshEngine(context, db, prefs) }
    val coroutineScope = rememberCoroutineScope()
    val triggerRefresh: () -> Unit = {
        coroutineScope.launch {
            refreshEngine.refreshAll(
                currentUserId = currentUserId,
                deviceId = deviceId,
                currentUser = currentUser,
                onUpdateUser = { updated -> currentUser = updated },
                discoverProfiles = discoverProfiles,
                roomsList = roomsList,
                moments = moments,
                notifications = notifications,
                incomingSwipes = incomingSwipes,
                matches = matches
            )
        }
    }

    // --- Firebase Authentication & Firestore Setup ---
    LaunchedEffect(Unit) {
        if (auth.currentUser == null) {
            Log.d("Auth", "No active user session in MainActivity, redirecting to LoginActivity")
            val loginIntent = Intent(context, LoginActivity::class.java)
            loginIntent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            context.startActivity(loginIntent)
            return@LaunchedEffect
        } else {
            val authUid = auth.currentUser!!.uid
            currentUserId = authUid
            prefs.edit().putString("user_uid", authUid).apply()
            currentUser = currentUser.copy(uid = authUid)
            com.google.firebase.messaging.FirebaseMessaging.getInstance().token
                .addOnSuccessListener { token ->
                    prefs.edit().putString("fcm_token", token).apply()
                    db.collection("users").document(authUid).update("fcmToken", token)
                        .addOnFailureListener { error ->
                            Log.e("FCMService", "Failed to sync the current FCM token.", error)
                        }
                }
                .addOnFailureListener { error ->
                    Log.e("FCMService", "Failed to retrieve the current FCM token.", error)
                }
        }

        // Initialize Moments Feed from local cache or seed
        val cachedMoments = loadMomentsFromPrefs(prefs)
        if (cachedMoments.isNotEmpty()) {
            moments.clear()
            moments.addAll(cachedMoments)
        } else if (moments.isEmpty()) {
            moments.addAll(DEFAULT_MOMENTS_SEED)
            saveMomentsToPrefs(prefs, DEFAULT_MOMENTS_SEED)
        }


        // Initialize Rooms & Real-Time Firestore Snapshot Listener (Paginated limit for instant app launch)
        roomsList.clear()

        db.collection("rooms").limit(50).addSnapshotListener { snapshot, error ->
            if (error != null) {
                Log.w("Firestore", "Rooms snapshot error: ${error.message}")
                return@addSnapshotListener
            }
            if (snapshot != null) {
                val fetchedRooms = snapshot.documents.mapNotNull { doc ->
                    val r = parseRoomFromDoc(doc) ?: return@mapNotNull null
                    val isDummy = r.hostUid.startsWith("dummy") || doc.id.startsWith("dummy")
                    if (isDummy) {
                        return@mapNotNull null
                    }
                    val docRoomId = doc.getString("roomId") ?: ""
                    if (docRoomId.isBlank() || docRoomId.length != 8 || !docRoomId.all { it.isDigit() }) {
                        doc.reference.update("roomId", r.roomId)
                    }
                    r
                }
                val preservedOwnRooms = roomsList.filter { own ->
                    currentUserId.isNotBlank() &&
                        (own.hostUid == currentUserId || own.hostId == currentUserId) &&
                        fetchedRooms.none { it.id == own.id }
                }
                roomsList.clear()
                roomsList.addAll(preservedOwnRooms)
                roomsList.addAll(fetchedRooms)
                Log.d("Firestore", "Loaded ${fetchedRooms.size} real-time rooms from Firestore")
            }
        }
        // Dedicated Real-Time Live Rooms Listener (guarantees instant visibility even if total rooms > 50)
        db.collection("rooms").whereEqualTo("isLive", true).addSnapshotListener { liveSnap, _ ->
            if (liveSnap != null) {
                val liveRooms = liveSnap.documents.mapNotNull { doc ->
                    val r = parseRoomFromDoc(doc) ?: return@mapNotNull null
                    if (r.hostUid.startsWith("dummy") || doc.id.startsWith("dummy")) null else r
                }
                liveRooms.forEach { lr ->
                    val idx = roomsList.indexOfFirst { it.id == lr.id }
                    if (idx >= 0) roomsList[idx] = lr else roomsList.add(0, lr)
                }
            }
        }
        // Ensure current user's own previously created rooms are ALWAYS present even when total rooms > 50
        if (currentUserId.isNotBlank()) {
            db.collection("rooms").whereEqualTo("hostUid", currentUserId).addSnapshotListener { mySnap, _ ->
                if (mySnap != null) {
                    mySnap.documents.mapNotNull { parseRoomFromDoc(it) }.forEach { ownRoom ->
                        val idx = roomsList.indexOfFirst { it.id == ownRoom.id }
                        if (idx >= 0) roomsList[idx] = ownRoom else roomsList.add(0, ownRoom)
                    }
                }
            }
            db.collection("rooms").whereEqualTo("hostId", currentUserId).addSnapshotListener { mySnap, _ ->
                if (mySnap != null) {
                    mySnap.documents.mapNotNull { parseRoomFromDoc(it) }.forEach { ownRoom ->
                        val idx = roomsList.indexOfFirst { it.id == ownRoom.id }
                        if (idx >= 0) roomsList[idx] = ownRoom else roomsList.add(0, ownRoom)
                    }
                }
            }
            // Recover any previously created rooms stored under intent_categories/{category}/rooms
            db.collectionGroup("rooms").whereEqualTo("hostUid", currentUserId).get()
                .addOnSuccessListener { groupSnap ->
                    groupSnap.documents.mapNotNull { parseRoomFromDoc(it) }.forEach { ownRoom ->
                        val idx = roomsList.indexOfFirst { it.id == ownRoom.id }
                        if (idx >= 0) roomsList[idx] = ownRoom else roomsList.add(0, ownRoom)
                        if (ownRoom.id.isNotBlank()) {
                            db.collection("rooms").document(ownRoom.id).set(ownRoom, com.google.firebase.firestore.SetOptions.merge())
                        }
                    }
                }
            db.collectionGroup("rooms").whereEqualTo("hostId", currentUserId).get()
                .addOnSuccessListener { groupSnap ->
                    groupSnap.documents.mapNotNull { parseRoomFromDoc(it) }.forEach { ownRoom ->
                        val idx = roomsList.indexOfFirst { it.id == ownRoom.id }
                        if (idx >= 0) roomsList[idx] = ownRoom else roomsList.add(0, ownRoom)
                        if (ownRoom.id.isNotBlank()) {
                            db.collection("rooms").document(ownRoom.id).set(ownRoom, com.google.firebase.firestore.SetOptions.merge())
                        }
                    }
                }
        }
    }

    // --- Real-Time Firestore Listeners ---
    LaunchedEffect(currentUserId) {
        // 1. Sync Current User Profile
        val userDoc = db.collection("users").document(currentUserId)
        userDoc.addSnapshotListener { snapshot, error ->
            if (error != null) {
                Log.w("Firestore", "User listener error: ${error.message}")
                return@addSnapshotListener
            }
            if (snapshot != null && snapshot.exists()) {
                val parsedFresh = parseUserProfileFromDoc(snapshot)
                val cachedLocalName = prefs.getString("profile_name", "")?.trim().orEmpty()
                val authDisplayName = auth.currentUser?.displayName?.trim().orEmpty()
                val healedName = parsedFresh.name.ifBlank { cachedLocalName.ifBlank { authDisplayName } }
                if (parsedFresh.name.isBlank() && healedName.isNotBlank()) {
                    userDoc.update(mapOf("name" to healedName, "nameLower" to healedName.lowercase()))
                }
                val fresh = if (healedName.isNotBlank()) parsedFresh.copy(name = healedName, nameLower = healedName.lowercase()) else parsedFresh
                currentUser = fresh.copy(deviceId = deviceId)
                // Cache to SharedPreferences
                saveProfileToPrefs(prefs, currentUser)
                val currentDocUserId = snapshot.getString("userId") ?: ""
                if (currentDocUserId.isBlank() || currentDocUserId.length != 8 || !currentDocUserId.all { it.isDigit() }) {
                    userDoc.update("userId", fresh.userId)
                }
                val authEmail = auth.currentUser?.email ?: ""
                if (authEmail.isNotBlank() && (snapshot.getString("email").isNullOrBlank())) {
                    userDoc.update("email", authEmail)
                }
                val cleanEmail = (if (authEmail.isNotBlank()) authEmail else snapshot.getString("email") ?: "").lowercase().trim()
                val isFounderUser = cleanEmail == "servicesecure822@gmail.com" || cleanEmail == "service.secure822@gmail.com" || fresh.officialRole.equals("founder", ignoreCase = true)
                val isAdminWhitelisted = isFounderUser || ADMIN_WHITELIST_EMAILS.contains(cleanEmail)
                if (isAdminWhitelisted) {
                    val updates = mutableMapOf<String, Any>()
                    if (!fresh.isAdmin) updates["isAdmin"] = true
                    if (isFounderUser && !fresh.officialRole.equals("founder", ignoreCase = true)) {
                        updates["officialRole"] = "founder"
                    } else if (!isFounderUser && fresh.officialRole.isBlank()) {
                        updates["officialRole"] = "admin"
                    }
                    if (updates.isNotEmpty()) {
                        userDoc.update(updates)
                    }
                }
            } else {
                // If profile doesn't exist for currentUserId yet, check if there's a profile for this deviceId
                // (e.g. from prior installation before reinstall)
                if (deviceId.isNotEmpty()) {
                    db.collection("users").whereEqualTo("deviceId", deviceId).limit(1).get()
                        .addOnSuccessListener { prevDocs ->
                            if (prevDocs != null && !prevDocs.isEmpty) {
                                val prevProfile = parseUserProfileFromDoc(prevDocs.documents[0])
                                val restored = prevProfile.copy(uid = currentUserId, deviceId = deviceId)
                                currentUser = restored
                                saveProfileToPrefs(prefs, restored)
                                userDoc.set(restored, SetOptions.merge())
                                Log.d("Firestore", "Restored existing profile from previous install for device $deviceId")
                                return@addOnSuccessListener
                            }
                            val initial = currentUser.copy(uid = currentUserId, deviceId = deviceId)
                            currentUser = initial
                            userDoc.set(initial, SetOptions.merge())
                        }
                        .addOnFailureListener {
                            val initial = currentUser.copy(uid = currentUserId, deviceId = deviceId)
                            currentUser = initial
                            userDoc.set(initial, SetOptions.merge())
                        }
                } else {
                    userDoc.set(currentUser, SetOptions.merge())
                }
            }
        }

        // 2. Discover Profiles Listener (Real-Time Real Users - Paginated for instant app opening)
        db.collection("users").limit(250).addSnapshotListener { snapshot, error ->
            if (error != null) {
                Log.w("Firestore", "Discover profiles error: ${error.message}")
                return@addSnapshotListener
            }
            if (snapshot != null) {
                val list = snapshot.documents.mapNotNull { doc ->
                    val uid = doc.id
                    val docUid = doc.getString("uid") ?: ""
                    val name = doc.getString("name") ?: ""
                    val isDummy = uid.startsWith("dummy") || docUid.startsWith("dummy") ||
                            uid.startsWith("seed_") || docUid.startsWith("seed_") ||
                            name.contains("dummy", ignoreCase = true)
                    if (isDummy && uid != currentUserId && docUid != currentUserId) {
                        doc.reference.delete()
                        null
                    } else {
                        val u = parseUserProfileFromDoc(doc)
                        if (u != null && u.uid.isNotBlank() && u.uid != currentUserId && !currentUser.blockedUserIds.contains(u.uid)) u else null
                    }
                }
                discoverProfiles.clear()
                discoverProfiles.addAll(list)
            }
        }

        // 3. Notifications Listener (Real-Time Bell & Status Bar — excludes Gift Rewards, Assistant Rewards, Recharge Receipts & Level Up which live exclusively in Inbox)
        val inboxOnlyTypes = setOf(
            "gift_reward",
            "creator_earning",
            "gift_received",
            "level_up",
            "assistant_reward",
            "reward_assistant",
            "recharge_official",
            "recharge_assistant"
        )
        val isUserAdminOrFounderListener = currentUser.isAdmin || currentUser.isFounder() || currentUser.isOfficialAdmin(auth.currentUser?.email)
        val notifTargets = if (isUserAdminOrFounderListener) listOf(currentUserId, "admin", "founder") else listOf(currentUserId)
        db.collection("notifications")
            .whereIn("targetUserId", notifTargets)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.w("Firestore", "Notifications listener error: ${error.message}")
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    val rawItems = snapshot.documents.mapNotNull { it.toObject(NotificationItem::class.java) }
                        .sortedByDescending { it.timestamp }

                    val items = rawItems.filter { notif ->
                        if (notif.type.lowercase() in inboxOnlyTypes) return@filter false
                        val isAdminType = notif.type.contains("report") || notif.type.contains("payment") || notif.type.contains("utr") || notif.type.contains("pay_req") || notif.type.contains("verify") || notif.type.contains("selfie")
                        if (!isUserAdminOrFounderListener && isAdminType) {
                            false // Regular user should never see admin reports/payments in their bell
                        } else {
                            true // Admins see all admin approvals (including test submissions)
                        }
                    }

                    for (dc in snapshot.documentChanges) {
                        if (dc.type == com.google.firebase.firestore.DocumentChange.Type.ADDED) {
                            val notif = dc.document.toObject(NotificationItem::class.java)
                            val isInboxSystem = notif.type.lowercase() in inboxOnlyTypes
                            val isSelf = notif.senderId == currentUserId
                            val isAdminType = notif.type.contains("report") || notif.type.contains("payment") || notif.type.contains("utr") || notif.type.contains("pay_req") || notif.type.contains("verify") || notif.type.contains("selfie")
                            val shouldShowSystem = if (isAdminType) {
                                isUserAdminOrFounderListener
                            } else {
                                !isSelf
                            }
                            // Show system alert for unread notifications (up to 24h old for admin approvals)
                            val maxAgeMs = if (isAdminType) 86_400_000L else 300_000L
                            if (shouldShowSystem && !notif.isRead && (System.currentTimeMillis() - notif.timestamp) < maxAgeMs) {
                                if (isAdminType) {
                                    val targetTab = when {
                                        notif.type.contains("report") -> 1
                                        notif.type.contains("verify") || notif.type.contains("selfie") -> 3
                                        else -> 0
                                    }
                                    AppNotificationHelper.showAdminApprovalNotification(
                                        context = context,
                                        title = notif.title.ifBlank { "New Admin Approval" },
                                        message = notif.message,
                                        requestId = notif.id,
                                        targetTab = targetTab
                                    )
                                    android.widget.Toast.makeText(context, "🛡️ " + notif.title + "\n" + notif.message, android.widget.Toast.LENGTH_LONG).show()
                                } else {
                                    AppNotificationHelper.showSystemNotification(
                                        context = context,
                                        title = notif.title.ifBlank { "LiveTogether Alert" },
                                        message = notif.message,
                                        roomId = notif.roomId.ifBlank { null },
                                        chatPartnerUid = if (!isInboxSystem && notif.senderId.isNotBlank() && notif.senderId != "system_livetogather") notif.senderId else null,
                                        isLiveAlert = notif.type.contains("LIVE", ignoreCase = true) || notif.type.contains("host_live", ignoreCase = true),
                                        giftId = notif.giftId.ifBlank { null },
                                        openInbox = isInboxSystem,
                                        msgId = notif.id.ifBlank { null }
                                    )
                                }
                            }
                        }
                    }

                    notifications.clear()
                    notifications.addAll(items)
                }
            }

        // 3B. User Personal Notifications Listener (users/{currentUserId}/notifications)
        // Indexed & paginated (top 50 newest) so gifting & recharge stay instant; deduplicated by msgId with FCM!
        db.collection("users").document(currentUserId)
            .collection("notifications")
            .orderBy("timestamp", com.google.firebase.firestore.Query.Direction.DESCENDING)
            .limit(50)
            .addSnapshotListener { snapshot, error ->
                if (error != null || snapshot == null) return@addSnapshotListener
                for (dc in snapshot.documentChanges) {
                    if (dc.type == com.google.firebase.firestore.DocumentChange.Type.ADDED) {
                        val uNotif = dc.document.toObject(NotificationItem::class.java).let { item ->
                            if (item.id.isBlank()) item.copy(id = dc.document.id) else item
                        }
                        val lowerType = uNotif.type.lowercase()
                        val isInboxSystem = lowerType in inboxOnlyTypes
                        if (isInboxSystem && !uNotif.isRead && (System.currentTimeMillis() - uNotif.timestamp) < 120_000L) {
                            val isRecharge = lowerType == "recharge_official" || lowerType == "recharge_assistant"
                            val isGift = lowerType == "gift_reward" || lowerType == "creator_earning" || lowerType == "gift_received"
                            val isReward = lowerType == "reward_assistant" || lowerType == "assistant_reward" || lowerType == "level_up"
                            val resolvedTab = uNotif.viewTab.ifBlank {
                                when {
                                    isRecharge -> "recharge"
                                    isGift -> "gifts"
                                    isReward -> "rewards"
                                    else -> "all"
                                }
                            }
                            val resolvedRoute = uNotif.deepLinkRoute.ifBlank { "inbox/$resolvedTab" }
                            AppNotificationHelper.showSystemNotification(
                                context = context,
                                title = uNotif.title.ifBlank { "LiveTogather System" },
                                message = uNotif.message,
                                giftId = uNotif.giftId.ifBlank { null },
                                openInbox = true,
                                msgId = uNotif.id.ifBlank { null },
                                viewTab = resolvedTab,
                                deepLinkRoute = resolvedRoute,
                                isRechargeAlert = isRecharge,
                                isRewardAlert = isReward || isGift
                            )
                        }
                    }
                }
                val userNotifs = snapshot.documents
                    .mapNotNull { it.toObject(NotificationItem::class.java) }
                    .filter { it.type.lowercase() !in inboxOnlyTypes }
                userNotifs.forEach { uNotif ->
                    val existingIdx = notifications.indexOfFirst { it.id == uNotif.id }
                    if (existingIdx >= 0) {
                        if (notifications[existingIdx].isRead != uNotif.isRead) {
                            notifications[existingIdx] = uNotif
                        }
                    } else {
                        notifications.add(0, uNotif)
                    }
                }
            }


        // 4. Incoming Swipes Listener
        db.collection("swipes")
            .whereEqualTo("toUserId", currentUserId)
            .addSnapshotListener { snapshot, _ ->
                if (snapshot != null) {
                    val list = snapshot.documents.mapNotNull { it.toObject(SwipeRecord::class.java) }
                    incomingSwipes.clear()
                    incomingSwipes.addAll(list)
                }
            }

        // 5. Mutual Matches Listener
        db.collection("matches")
            .whereArrayContains("users", currentUserId)
            .addSnapshotListener { snapshot, _ ->
                if (snapshot != null) {
                    val list = snapshot.documents.mapNotNull { parseMatchFromDoc(it) }
                    matches.clear()
                    matches.addAll(list)
                }
            }

        // 6. Moments Feed Listener (Real-Time Moments - Paginated for instant app opening)
        db.collection("moments").orderBy("timestamp", com.google.firebase.firestore.Query.Direction.DESCENDING).limit(30).addSnapshotListener { snapshot, error ->
            if (error != null) {
                Log.w("Firestore", "Moments listener error: ${error.message}")
                return@addSnapshotListener
            }
            if (snapshot != null) {
                val fetched = snapshot.documents.map { parseMomentFromDoc(it) }
                if (fetched.isNotEmpty()) {
                    val map = linkedMapOf<String, MomentItem>()
                    // 1. Add server moments
                    fetched.forEach { map[it.id] = it }
                    // 2. Preserve any newly posted local moments not yet returned by server
                    moments.forEach { if (!map.containsKey(it.id)) map[it.id] = it }
                    val sorted = map.values.sortedByDescending { it.timestamp }
                    moments.clear()
                    moments.addAll(sorted)
                    saveMomentsToPrefs(prefs, moments)
                }
            }
        }
    }

    // Chat room listener when chat is opened
    LaunchedEffect(activeChatPartner) {
        if (activeChatPartner != null) {
            val partner = activeChatPartner!!
            val matchId = listOf(currentUserId, partner.uid).sorted().joinToString("_")
            db.collection("matches").document(matchId).collection("messages")
                .orderBy("timestamp", Query.Direction.ASCENDING)
                .addSnapshotListener { snapshot, _ ->
                    if (snapshot != null) {
                        val msgs = snapshot.documents.mapNotNull { it.toObject(ChatMessage::class.java) }
                        chatMessages.clear()
                        chatMessages.addAll(msgs)
                    }
                }
        }
    }

    // Filtered Discover Profiles (Real-Time Proximity & Attribute Matching with Robust Fallback)
    val filteredProfiles = remember(discoverProfiles, selectedCategory, currentUser) {
        val filtered = discoverProfiles.filter { profile ->
            val matchesCategory = selectedCategory == "all" || profile.activeIntent == selectedCategory
            val candLat = if (profile.latitude != 0.0) profile.latitude else (CITY_COORDINATES[profile.city]?.first ?: 22.5726)
            val candLon = if (profile.longitude != 0.0) profile.longitude else (CITY_COORDINATES[profile.city]?.second ?: 88.3639)
            val realDist = calculateDistanceKm(currentUser.latitude, currentUser.longitude, candLat, candLon)
            val matchesDistance = currentUser.showFurtherAway || realDist <= currentUser.maxDistanceKm
            val matchesAge = currentUser.showOutsideAge || (profile.age in currentUser.minAge..currentUser.maxAge)
            val interested = currentUser.interestedIn.lowercase().trim()
            val matchesGender = when {
                interested.isEmpty() || interested == "everyone" || interested == "all" -> true
                interested in listOf("women", "female", "woman") -> profile.gender.lowercase().trim() in listOf("women", "female", "woman") || profile.gender.isBlank()
                interested in listOf("men", "male", "man") -> profile.gender.lowercase().trim() in listOf("men", "male", "man") || profile.gender.isBlank()
                else -> true
            }
            matchesCategory && matchesDistance && matchesAge && matchesGender
        }
        // Fallback: If strict filters yield 0 results, show discoverProfiles so registered users are always discoverable!
        if (filtered.isNotEmpty()) filtered else discoverProfiles
    }

    var pendingIntimacyRequestsCount by remember { mutableIntStateOf(0) }
    LaunchedEffect(currentUserId) {
        if (currentUserId.isNotBlank()) {
            db.collection("intimacy_requests")
                .whereEqualTo("recipientUid", currentUserId)
                .whereEqualTo("status", "pending")
                .addSnapshotListener { snapshot, _ ->
                    pendingIntimacyRequestsCount = snapshot?.size() ?: 0
                }
        }
    }

    val unreadNotificationsCount by remember(notifications.size, notifications.map { it.isRead }, pendingIntimacyRequestsCount) {
        derivedStateOf {
            notifications.count { !it.isRead } + pendingIntimacyRequestsCount
        }
    }

    val isKeyboardOpen = WindowInsets.isImeVisible
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    // Never bounce back to discover if the keyboard is open!
    // If keyboard is open, pressing back dismisses keyboard & clears focus cleanly, staying on the current screen.
    BackHandler(enabled = currentScreen != "discover") {
        if (isKeyboardOpen) {
            keyboardController?.hide()
            focusManager.clearFocus()
        } else {
            currentScreen = "discover"
        }
    }

    var lastBackPressMs by remember { mutableStateOf(0L) }
    var showAppExitConfirmDialog by remember { mutableStateOf(false) }
    BackHandler(enabled = currentScreen == "discover") {
        if (isKeyboardOpen) {
            keyboardController?.hide()
            focusManager.clearFocus()
        } else {
            val now = System.currentTimeMillis()
            if (now - lastBackPressMs <= 2000L) {
                showAppExitConfirmDialog = true
            } else {
                lastBackPressMs = now
                Toast.makeText(context, "Press Back again to exit", Toast.LENGTH_SHORT).show()
            }
        }
    }

    if (showAppExitConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showAppExitConfirmDialog = false },
            containerColor = Color(0xFF141129),
            shape = RoundedCornerShape(22.dp),
            title = {
                Text(
                    text = "Exit LiveTogather?",
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Black
                )
            },
            text = {
                Text(
                    text = "Are you sure you want to close the app?",
                    color = Color(0xFFCBD5E1),
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showAppExitConfirmDialog = false
                        (context as? Activity)?.finish()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEC4899)),
                    shape = RoundedCornerShape(50)
                ) {
                    Text("Exit", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAppExitConfirmDialog = false }) {
                    Text("Stay", color = Color(0xFF94A3B8), fontWeight = FontWeight.SemiBold)
                }
            }
        )
    }

    val isAccountSuspended = currentUser.isSuspended && (currentUser.suspensionExpiry == 0L || System.currentTimeMillis() < currentUser.suspensionExpiry)

    if (isAccountSuspended) {
        val expiryText = if (currentUser.suspensionExpiry <= 0L || (currentUser.suspensionExpiry - System.currentTimeMillis()) > (365L * 24 * 60 * 60 * 1000L)) {
            "Permanent Suspension"
        } else {
            val remHours = ((currentUser.suspensionExpiry - System.currentTimeMillis()) / (60 * 60 * 1000L)).coerceAtLeast(1)
            "$remHours hours remaining"
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(BrandDark)
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Card(
                colors = CardDefaults.cardColors(containerColor = BrandCard),
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(2.dp, Color.Red),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text("🛑", fontSize = 56.sp)
                    Text(
                        text = "ACCOUNT SUSPENDED",
                        color = Color.Red,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "Your account has been restricted by LiveTogether administration due to violation of community guidelines.",
                        color = Color.LightGray,
                        fontSize = 13.sp,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                    HorizontalDivider(color = BrandBorder, thickness = 1.dp)
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Reason: ${currentUser.suspensionReason.ifBlank { "Violation of Community Guidelines" }}",
                            color = BrandGold,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Duration: $expiryText",
                            color = Color(0xFFFF9800),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "User ID: ${if (currentUser.userId.isNotBlank()) currentUser.userId else currentUser.uid.take(8)}",
                            color = Color.Gray,
                            fontSize = 11.sp
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = {
                            auth.signOut()
                            prefs.edit().clear().apply()
                            val intent = Intent(context, LoginActivity::class.java).apply {
                                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                            }
                            context.startActivity(intent)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color.Red),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(44.dp)
                    ) {
                        Icon(Icons.Default.ExitToApp, contentDescription = null, tint = Color.White)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Log Out", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        return
    }

    val isProfileScreen = currentScreen == "profile"
    val isChatsScreen = currentScreen == "chats"
    val isMomentsScreen = currentScreen == "moments"

    // Automated Level-Up, Recharge, VIP 1-5 & Activity Milestone Assistant (dispatches free 24h / 3-day 3D rewards to Inbox)
    LaunchedEffect(
        currentUser.uid,
        currentUser.wealthXp,
        currentUser.charmXp,
        currentUser.rechargeCount,
        currentUser.hasRecharged,
        currentUser.getVipLevel(),
        currentUser.totalRoomTimeSeconds / 1800L
    ) {
        if (currentUser.uid.isNotBlank()) {
            ProgressionAutomationService.evaluateAndDispatchMilestones(
                context = context,
                user = currentUser,
                db = db
            )
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(BrandDark)) {
        Scaffold(
            containerColor = BrandDark,
            topBar = {
                if (!isProfileScreen && !isChatsScreen && !isMomentsScreen && (activeAudioRoom == null || isAudioRoomMinimized)) {
                    val isHomeDiscover = currentScreen == "discover"
                    val homeAllUsers = remember(discoverProfiles.toList(), currentUser) {
                        (discoverProfiles + currentUser).distinctBy { it.uid }
                    }
                    val homeActiveRoomsCount = remember(roomsList.map { "${it.id}_${it.isHostLive}_${it.isLive}_${it.statusMessage}" }) {
                        roomsList.count {
                            (it.isHostLive || it.isLive) &&
                            !it.statusMessage.equals("OFFLINE", ignoreCase = true) &&
                            !it.statusMessage.equals("CLOSED", ignoreCase = true) &&
                            !it.statusMessage.equals("DELETED", ignoreCase = true)
                        }
                    }
                    val onlineCount = remember(homeAllUsers.size, homeActiveRoomsCount) {
                        val c = homeAllUsers.count { it.isUserOnline() }
                        if (c > 0) c else if (homeActiveRoomsCount > 0) 1 else 0
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .background(if (isHomeDiscover || isProfileScreen) Color.Transparent else BrandCard)
                    ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = if (isHomeDiscover || isProfileScreen) 6.dp else 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.LocalFireDepartment,
                                    contentDescription = null,
                                    tint = BrandCoral,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "LiveTogather",
                                    color = BrandCoral,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 19.sp
                                )
                            }
                            if (isHomeDiscover) {
                                Spacer(modifier = Modifier.height(2.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.5.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFF10B981))
                                    )
                                    Text(
                                        text = "$onlineCount Online • $homeActiveRoomsCount Active Rooms",
                                        color = Color.White.copy(alpha = 0.88f),
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Spacer(modifier = Modifier.height(5.dp))
                                Surface(
                                    color = Color.White.copy(alpha = 0.10f),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(
                                        1.dp,
                                        Brush.horizontalGradient(listOf(BrandCoral, Color(0xFFEC4899), Color(0xFFF59E0B)))
                                    ),
                                    modifier = Modifier.clickable {
                                        val guideUrl = "https://www.instagram.com/reel/DhNS4-ShVHW/?lqvp=MTB6YTBmZmRwdzlyOQ=="
                                        try {
                                            val igIntent = Intent(Intent.ACTION_VIEW, Uri.parse(guideUrl)).apply {
                                                setPackage("com.instagram.android")
                                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                            }
                                            context.startActivity(igIntent)
                                        } catch (_: Exception) {
                                            try {
                                                val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse(guideUrl)).apply {
                                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                }
                                                context.startActivity(webIntent)
                                            } catch (_: Exception) {
                                                Toast.makeText(context, "Unable to open User Guide Video.", Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                    }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.OndemandVideo,
                                            contentDescription = "User Guide Video",
                                            tint = Color(0xFFF472B6),
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Column {
                                            Text(
                                                text = "User Guide Video",
                                                color = Color.White,
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                lineHeight = 12.sp
                                            )
                                            Text(
                                                text = "Click to Open ▶",
                                                color = Color(0xFF38BDF8),
                                                fontSize = 8.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                lineHeight = 10.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            val topBarIconTint = if (isProfileScreen) Color(0xFF1B1433) else Color.White
                            val rotation = if (refreshEngine.isRefreshing) {
                                val infiniteTransition = rememberInfiniteTransition(label = "refreshAnim")
                                infiniteTransition.animateFloat(
                                    initialValue = 0f,
                                    targetValue = 360f,
                                    animationSpec = infiniteRepeatable(animation = tween(1000, easing = LinearEasing)),
                                    label = "refreshRotation"
                                ).value
                            } else 0f
                            IconButton(
                                onClick = triggerRefresh,
                                enabled = !refreshEngine.isRefreshing
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = "Refresh Cloud Firestore",
                                    modifier = Modifier.rotate(rotation),
                                    tint = if (refreshEngine.isRefreshing) BrandCoral else topBarIconTint
                                )
                            }

                            val bellRotationTop: Float
                            val badgePulseScaleTop: Float
                            val badgeAlphaTop: Float
                            if (unreadNotificationsCount > 0) {
                                val bellAnimTop = rememberInfiniteTransition(label = "bellNotificationAnimTop")
                                bellRotationTop = bellAnimTop.animateFloat(
                                    initialValue = -15f,
                                    targetValue = 15f,
                                    animationSpec = infiniteRepeatable(animation = tween(150, easing = LinearEasing), repeatMode = RepeatMode.Reverse),
                                    label = "bellRotationTop"
                                ).value
                                badgePulseScaleTop = bellAnimTop.animateFloat(
                                    initialValue = 0.88f,
                                    targetValue = 1.18f,
                                    animationSpec = infiniteRepeatable(animation = tween(550, easing = FastOutSlowInEasing), repeatMode = RepeatMode.Reverse),
                                    label = "badgePulseTop"
                                ).value
                                badgeAlphaTop = bellAnimTop.animateFloat(
                                    initialValue = 0.65f,
                                    targetValue = 1.0f,
                                    animationSpec = infiniteRepeatable(animation = tween(550, easing = FastOutSlowInEasing), repeatMode = RepeatMode.Reverse),
                                    label = "badgeAlphaTop"
                                ).value
                            } else {
                                bellRotationTop = 0f
                                badgePulseScaleTop = 1f
                                badgeAlphaTop = 1f
                            }

                            // Sleek Dual-Mode Search Button
                            IconButton(
                                onClick = {
                                    isSearchExpanded = !isSearchExpanded
                                    if (!isSearchExpanded) {
                                        searchQuery = ""
                                        searchRoomResults.clear()
                                        searchUserResults.clear()
                                    }
                                },
                                modifier = Modifier.size(42.dp)
                            ) {
                                Icon(
                                    imageVector = if (isSearchExpanded) Icons.Default.Close else Icons.Default.Search,
                                    contentDescription = "Search",
                                    tint = if (isSearchExpanded) Color(0xFFEA4335) else Color(0xFFFFD700),
                                    modifier = Modifier.size(26.dp)
                                )
                            }

                            // Real-time Notification Bell with Blinking Number Badge
                            IconButton(
                                onClick = { showNotificationsDialog = true },
                                modifier = Modifier.size(42.dp)
                            ) {
                                BadgedBox(
                                    badge = {
                                        if (unreadNotificationsCount > 0) {
                                            Badge(
                                                containerColor = Color(0xFFFF2A55),
                                                contentColor = Color.White,
                                                modifier = Modifier.graphicsLayer {
                                                    scaleX = badgePulseScaleTop
                                                    scaleY = badgePulseScaleTop
                                                    alpha = badgeAlphaTop
                                                }
                                            ) {
                                                Text(
                                                    text = if (unreadNotificationsCount > 99) "99+" else "$unreadNotificationsCount",
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Notifications,
                                        contentDescription = "Notifications",
                                        tint = if (unreadNotificationsCount > 0) Color(0xFFFFD700) else topBarIconTint,
                                        modifier = Modifier
                                            .size(28.dp)
                                            .graphicsLayer {
                                                if (unreadNotificationsCount > 0) {
                                                    rotationZ = bellRotationTop
                                                }
                                            }
                                    )
                                }
                            }

                            // Profile Settings Gear Icon (Visible exclusively on real main profile screen)
                            if (currentScreen == "profile") {
                                IconButton(onClick = { showSettingsDialog = true }) {
                                    Icon(
                                        imageVector = Icons.Default.Settings,
                                        contentDescription = "Profile Settings",
                                        tint = topBarIconTint
                                    )
                                }
                            }
                        }
                    }

                    // Sleek, Minimal Search Bar & Toggle Drawer
                    AnimatedVisibility(
                        visible = isSearchExpanded,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(BrandCard)
                                .padding(horizontal = 16.dp, vertical = 6.dp)
                        ) {
                            // Dual-Mode Pill Toggle ("Room" vs "User")
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 8.dp),
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = BrandDark,
                                    border = BorderStroke(1.dp, BrandBorder)
                                ) {
                                    Row(modifier = Modifier.padding(2.dp)) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(16.dp))
                                                .background(if (searchMode == "room") BrandCoral else Color.Transparent)
                                                .clickable { searchMode = "room" }
                                                .padding(horizontal = 16.dp, vertical = 5.dp)
                                        ) {
                                            Text(
                                                text = "🎙️ Room ID",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (searchMode == "room") Color.White else Color.Gray
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(16.dp))
                                                .background(if (searchMode == "user") BrandCoral else Color.Transparent)
                                                .clickable { searchMode = "user" }
                                                .padding(horizontal = 16.dp, vertical = 5.dp)
                                        ) {
                                            Text(
                                                text = "👤 User ID",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (searchMode == "user") Color.White else Color.Gray
                                            )
                                        }
                                    }
                                }
                            }

                            // Search Input Field
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                modifier = Modifier.fillMaxWidth().height(50.dp),
                                placeholder = {
                                    Text(
                                        text = if (searchMode == "room") "Search 8-digit Room ID or Name..." else "Search 8-digit User ID or Username...",
                                        fontSize = 12.sp,
                                        color = Color.Gray
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Search,
                                        contentDescription = null,
                                        tint = BrandCoral,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                trailingIcon = {
                                    if (searchQuery.isNotEmpty()) {
                                        IconButton(onClick = { searchQuery = "" }) {
                                            Icon(
                                                imageVector = Icons.Default.Clear,
                                                contentDescription = "Clear",
                                                tint = Color.Gray,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(24.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = BrandDark,
                                    unfocusedContainerColor = BrandDark,
                                    focusedBorderColor = BrandCoral,
                                    unfocusedBorderColor = BrandBorder,
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White
                                )
                            )

                            // Live Firestore Search Results List
                            if (searchQuery.isNotBlank()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = BrandDark),
                                    border = BorderStroke(1.dp, BrandBorder),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    if (isSearching) {
                                        Box(
                                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(20.dp),
                                                color = BrandCoral,
                                                strokeWidth = 2.dp
                                            )
                                        }
                                    } else if (searchMode == "room") {
                                        if (searchRoomResults.isEmpty()) {
                                            Text(
                                                text = "No live rooms found for \"$searchQuery\"",
                                                color = Color.Gray,
                                                fontSize = 12.sp,
                                                modifier = Modifier.padding(12.dp)
                                            )
                                        } else {
                                            LazyColumn(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(max = 240.dp)
                                                    .padding(6.dp)
                                            ) {
                                                items(searchRoomResults) { room ->
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .clip(RoundedCornerShape(8.dp))
                                                            .clickable {
                                                                if ((room.category == "vip_room" || room.isVipRoom) && (!currentUser.isVipOrPlatinum() && currentUser.getVipLevel() < 1)) {
                                                                    Toast.makeText(context, "👑 VIP Access Only: This room is reserved for VIP Level 1+ members!", Toast.LENGTH_LONG).show()
                                                                } else if (!room.canEnterFamilyRoom(currentUserId, currentUser.hasRoomModerationAuthority() || WatchPartyCinemaEngine.isUnrestrictedFounderOrCeo(currentUser))) {
                                                                    Toast.makeText(context, "🛡️ Family Room: Only invited Family Members can enter this room!", Toast.LENGTH_LONG).show()
                                                                } else {
                                                                    isSearchExpanded = false
                                                                    activeAudioRoom = room
                                                                }
                                                            }
                                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(36.dp)
                                                                .clip(CircleShape)
                                                                .background(BrandCard),
                                                            contentAlignment = Alignment.Center
                                                        ) {
                                                            Text(room.emoji.ifBlank { "🎙️" }, fontSize = 16.sp)
                                                        }
                                                        Spacer(modifier = Modifier.width(10.dp))
                                                        Column(modifier = Modifier.weight(1f)) {
                                                            Text(
                                                                text = room.title.ifBlank { room.roomName.ifBlank { "Live Room" } },
                                                                color = Color.White,
                                                                fontWeight = FontWeight.Bold,
                                                                fontSize = 13.sp,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                            Text(
                                                                text = "ID: ${room.roomId.ifBlank { room.id }} • Host: ${room.hostName}",
                                                                color = Color.Gray,
                                                                fontSize = 11.sp
                                                            )
                                                        }
                                                        Button(
                                                            onClick = {
                                                                if ((room.category == "vip_room" || room.isVipRoom) && (!currentUser.isVipOrPlatinum() && currentUser.getVipLevel() < 1)) {
                                                                    Toast.makeText(context, "👑 VIP Access Only: This room is reserved for VIP Level 1+ members!", Toast.LENGTH_LONG).show()
                                                                } else if (!room.canEnterFamilyRoom(currentUserId, currentUser.hasRoomModerationAuthority() || WatchPartyCinemaEngine.isUnrestrictedFounderOrCeo(currentUser))) {
                                                                    Toast.makeText(context, "🛡️ Family Room: Only invited Family Members can enter this room!", Toast.LENGTH_LONG).show()
                                                                } else {
                                                                    isSearchExpanded = false
                                                                    activeAudioRoom = room
                                                                }
                                                            },
                                                            colors = ButtonDefaults.buttonColors(containerColor = BrandCoral),
                                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                                            shape = RoundedCornerShape(12.dp),
                                                            modifier = Modifier.height(28.dp)
                                                        ) {
                                                            Text("Join", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    } else {
                                        if (searchUserResults.isEmpty()) {
                                            Text(
                                                text = "No users found for \"$searchQuery\"",
                                                color = Color.Gray,
                                                fontSize = 12.sp,
                                                modifier = Modifier.padding(12.dp)
                                            )
                                        } else {
                                            LazyColumn(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(max = 240.dp)
                                                    .padding(6.dp)
                                            ) {
                                                items(searchUserResults) { user ->
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .clip(RoundedCornerShape(8.dp))
                                                            .clickable {
                                                                isSearchExpanded = false
                                                                selectedUserProfile = user
                                                            }
                                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        AsyncImage(
                                                            model = user.photo.ifBlank { "https://images.unsplash.com/photo-1534528741775-53994a69daeb?auto=format&fit=crop&w=200&q=80" },
                                                            contentDescription = user.name,
                                                            modifier = Modifier.size(36.dp).clip(CircleShape),
                                                            contentScale = ContentScale.Crop
                                                        )
                                                        Spacer(modifier = Modifier.width(10.dp))
                                                        Column(modifier = Modifier.weight(1f)) {
                                                            Text(
                                                                text = user.name,
                                                                color = Color.White,
                                                                fontWeight = FontWeight.Bold,
                                                                fontSize = 13.sp,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                            Text(
                                                                text = "User ID: ${user.userId.ifBlank { user.uid.take(8) }} • ${user.city}",
                                                                color = Color.Gray,
                                                                fontSize = 11.sp
                                                            )
                                                        }
                                                        Button(
                                                            onClick = {
                                                                isSearchExpanded = false
                                                                selectedUserProfile = user
                                                            },
                                                            colors = ButtonDefaults.buttonColors(containerColor = BrandCardSubtle),
                                                            border = BorderStroke(1.dp, BrandBorder),
                                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                                            shape = RoundedCornerShape(12.dp),
                                                            modifier = Modifier.height(28.dp)
                                                        ) {
                                                            Text("View", fontSize = 11.sp, color = Color.White)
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
                }
            }
        },
        bottomBar = {
            if (activeAudioRoom == null || isAudioRoomMinimized) {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    val totalUnreadChatCount = matches.sumOf { it.unreadCounts[currentUserId] ?: 0 }
                    AnimatedExpandableNeonCapsule(
                        currentScreen = currentScreen,
                        currentUser = currentUser,
                        isExpanded = isGlobalCapsuleExpanded,
                        unreadChatCount = totalUnreadChatCount,
                        onToggleExpand = { isGlobalCapsuleExpanded = !isGlobalCapsuleExpanded },
                        onNavigate = { route -> currentScreen = route },
                        onCreateRoom = {
                            val myExistingVoiceRooms = roomsList.filter {
                                ((it.hostUid.isNotBlank() && it.hostUid == currentUserId) || (it.hostId.isNotBlank() && it.hostId == currentUserId)) &&
                                !it.statusMessage.equals("DELETED", ignoreCase = true) &&
                                it.category != "video_stream" && it.roomType != "video" && it.roomType != "video_pk" && !it.isVideoRoom
                            }
                            if (myExistingVoiceRooms.isNotEmpty()) {
                                showGoLiveMyRoomsDialog = true
                            } else {
                                createRoomInitialCategory = "party_rooms"
                                showCreateRoomDialog = true
                            }
                        },
                        onOpenMoments = { currentScreen = "moments" }
                    )
                }
            }
        }
        ) { paddingValues ->
            PullToRefreshBox(
                isRefreshing = refreshEngine.isRefreshing,
                onRefresh = triggerRefresh,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        if (currentScreen == "discover" || currentScreen == "profile" || currentScreen == "chats" || currentScreen == "moments")
                            PaddingValues(0.dp)
                        else
                            PaddingValues(top = paddingValues.calculateTopPadding(), bottom = 0.dp)
                    )
            ) {
                when (currentScreen) {
                    "discover" -> {
                        LiveTogetherHomeScreen(
                            allUsers = (discoverProfiles + currentUser).distinctBy { it.uid },
                            rooms = roomsList,
                            currentUser = currentUser,
                            moments = moments,
                            unreadNotificationsCount = unreadNotificationsCount,
                            onCapsuleExpandChange = { isGlobalCapsuleExpanded = it },
                            onJoinRoom = { room ->
                                val targetHost = room.hostUid.ifBlank { room.hostId }
                                val isHostCandidate = currentUserId.isNotBlank() && currentUserId == targetHost
                                if (!isHostCandidate && (room.category == "vip_room" || room.isVipRoom) && (!currentUser.isVipOrPlatinum() && currentUser.getVipLevel() < 1)) {
                                    Toast.makeText(context, "👑 VIP Access Only: This room is reserved for VIP Level 1+ members!", Toast.LENGTH_LONG).show()
                                    return@LiveTogetherHomeScreen
                                }
                                if (!room.canEnterFamilyRoom(currentUserId, currentUser.hasRoomModerationAuthority() || WatchPartyCinemaEngine.isUnrestrictedFounderOrCeo(currentUser))) {
                                    Toast.makeText(context, "🛡️ Family Room: Only invited Family Members can enter this room!", Toast.LENGTH_LONG).show()
                                    return@LiveTogetherHomeScreen
                                }
                                val canActuallyHost = !isHostCandidate || currentUser.canHostRoom()

                                val isRoomAdminCandidate = currentUserId.isNotBlank() && currentUserId in room.adminUserIds
                                val isHostOrAdmin = isHostCandidate || isRoomAdminCandidate

                                if (!isHostOrAdmin && (!room.isHostLive || !room.isLive || room.isEnded || room.statusMessage.contains("OFFLINE", ignoreCase = true) || room.statusMessage.contains("CLOSED", ignoreCase = true))) {
                                    Toast.makeText(context, "🚫 Room is closed • Host & Admin are offline", Toast.LENGTH_SHORT).show()
                                    return@LiveTogetherHomeScreen
                                }

                                if (isHostCandidate && !canActuallyHost) {
                                    subscriptionPaywallNotice = "👑 Host Access Criteria: Minimum Platinum Membership Required!\nYour 7-day launch trial has ended. Upgrade to Platinum (₹249/mo) or VIP to host."
                                    showMainSubscriptionModal = true
                                }

                                val isHost = isHostCandidate && canActuallyHost
                                val member = RoomMember(
                                    uid = currentUserId,
                                    name = currentUser.name,
                                    photoUrl = currentUser.photo,
                                    joinedAt = System.currentTimeMillis(),
                                    role = if (isHost) "host" else "listener",
                                    tier = if (currentUser.getVipLevel() > 0) "VIP" else if (currentUser.isVipOrPlatinum()) "Platinum" else "Standard"
                                )
                                db.collection("rooms").document(room.id)
                                    .collection("members").document(currentUserId)
                                    .set(member)

                                if (isHost) {
                                    val hostUpdates = mutableMapOf<String, Any>(
                                        "isLive" to true,
                                        "isHostLive" to true,
                                        "isEnded" to false,
                                        "isSetOfflineByHost" to false,
                                        "endedAt" to 0L,
                                        "lastHostHeartbeat" to System.currentTimeMillis(),
                                        "statusMessage" to "LIVE NOW"
                                    )
                                    if (room.hostId.isBlank()) {
                                        hostUpdates["hostId"] = currentUserId
                                        hostUpdates["hostUid"] = currentUserId
                                        hostUpdates["hostName"] = currentUser.name
                                        hostUpdates["hostPhotoUrl"] = currentUser.photo
                                    }
                                    db.collection("rooms").document(room.id).update(hostUpdates)
                                    if (room.category.isNotBlank()) {
                                        db.collection("intent_categories").document(room.category)
                                            .collection("rooms").document(room.id).update(hostUpdates)
                                    }
                                    broadcastLiveNotificationToFollowers(
                                        db = db,
                                        hostId = currentUserId,
                                        hostName = currentUser.name,
                                        hostPhoto = currentUser.photo,
                                        room = room
                                    )
                                }

                                db.collection("users").document(currentUserId)
                                    .update("current_room", room.id)

                                activeAudioRoom = resolveAndHealRoomForOpen(db, room)
                            },
                            onCreateRoom = {
                                val myExistingRooms = roomsList.filter {
                                    ((it.hostUid.isNotBlank() && it.hostUid == currentUserId) || (it.hostId.isNotBlank() && it.hostId == currentUserId)) &&
                                    !it.statusMessage.equals("DELETED", ignoreCase = true)
                                }
                                if (myExistingRooms.isNotEmpty()) {
                                    showGoLiveMyRoomsDialog = true
                                } else {
                                    createRoomInitialCategory = "party_rooms"
                                    showCreateRoomDialog = true
                                }
                            },
                            onOpenCategoryHub = { category ->
                                activeCategoryHub = category
                            },
                            onSelectUserProfile = { profile ->
                                selectedUserProfile = profile
                            },
                            onOpenSearch = {
                                isSearchExpanded = true
                            },
                            onOpenNotifications = {
                                showNotificationsDialog = true
                            },
                            onPostMoment = {
                                showPostMomentDialog = true
                            },
                            onLikeMoment = { moment ->
                                val idx = moments.indexOfFirst { it.id == moment.id }
                                if (idx != -1) {
                                    val isLiked = moment.likedByUsers.contains(currentUserId)
                                    val updatedList = if (isLiked) moment.likedByUsers - currentUserId else moment.likedByUsers + currentUserId
                                    moments[idx] = moment.copy(
                                        likes = if (isLiked) maxOf(0, moment.likes - 1) else moment.likes + 1,
                                        likedByUsers = updatedList
                                    )
                                    db.collection("moments").document(moment.id).update(
                                        "likes", moments[idx].likes,
                                        "likedByUsers", updatedList
                                    )
                                }
                            },
                            onNavigate = { route ->
                                currentScreen = route
                            }
                        )
                    }

                    "likes" -> {
                        LikesScreenContent(
                            swipes = incomingSwipes,
                            db = db,
                            currentUser = currentUser,
                            onOpenSubscription = {
                                subscriptionPaywallNotice = "👑 Unlock Who Liked You!\nUpgrade your membership to see photos, names, and match back instantly."
                                showMainSubscriptionModal = true
                            },
                            onMatchBack = { liker ->
                                recordSwipe(db, currentUserId, liker.uid, "like")
                                checkAndHandleMutualMatch(
                                    db = db,
                                    currentUser = currentUser,
                                    partner = liker,
                                    onMatch = { matchedPartner = liker }
                                )
                            }
                        )
                    }

                    "chats" -> {
                        ModernInboxScreen(
                            matches = matches,
                            roomsList = roomsList,
                            allProfiles = discoverProfiles,
                            currentUserId = currentUserId,
                            currentUser = currentUser,
                            db = db,
                            onOpenChat = { partner -> activeChatPartner = partner },
                            onJoinRoom = { room ->
                                if (!room.canEnterFamilyRoom(currentUserId, currentUser.hasRoomModerationAuthority() || WatchPartyCinemaEngine.isUnrestrictedFounderOrCeo(currentUser))) {
                                    Toast.makeText(context, "🛡️ Family Room: Only invited Family Members can enter this room!", Toast.LENGTH_LONG).show()
                                } else {
                                    db.collection("users").document(currentUserId).update("current_room", room.id)
                                    activeAudioRoom = resolveAndHealRoomForOpen(db, room)
                                }
                            },
                            onOpenEventHub = {
                                activeCategoryHub = CATEGORY_LIST.firstOrNull { it.id == "official_event" }
                                    ?: IntentCategory(
                                        id = "official_event",
                                        label = "🏆 Official Event"
                                    )
                            },
                            onOpenVipService = {
                                showMainSubscriptionModal = true
                            },
                            onUserUpdated = { updated ->
                                currentUser = updated
                                saveProfileToPrefs(prefs, updated)
                            },
                            onToggleBlock = { partner ->
                                val isBlocked = currentUser.blockedUserIds.contains(partner.uid)
                                val updatedBlocked = if (isBlocked) {
                                    currentUser.blockedUserIds - partner.uid
                                } else {
                                    currentUser.blockedUserIds + partner.uid
                                }
                                currentUser = currentUser.copy(blockedUserIds = updatedBlocked)
                                saveProfileToPrefs(prefs, currentUser)
                                db.collection("users").document(currentUserId)
                                    .update("blockedUserIds", updatedBlocked)
                                Toast.makeText(
                                    context,
                                    if (isBlocked) "${partner.name} unblocked" else "${partner.name} blocked",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        )
                    }

                    "moments" -> {
                        InstagramMomentsScreen(
                            moments = moments,
                            currentUserId = currentUserId,
                            onOpenProfile = { userId ->
                                if (userId == currentUser.uid || userId == currentUserId) {
                                    selectedUserProfile = currentUser
                                } else {
                                    db.collection("users").document(userId).get()
                                        .addOnSuccessListener { snapshot ->
                                            if (snapshot.exists()) {
                                                selectedUserProfile = parseUserProfileFromDoc(snapshot).copy(uid = snapshot.id)
                                            } else {
                                                Toast.makeText(context, "This profile is no longer available.", Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                        .addOnFailureListener { error ->
                                            Toast.makeText(context, "Could not load profile: ${error.localizedMessage}", Toast.LENGTH_LONG).show()
                                        }
                                }
                            },
                            onPostClick = { showPostMomentDialog = true },
                            onLikeMoment = { moment ->
                                val idx = moments.indexOfFirst { it.id == moment.id }
                                if (idx != -1) {
                                    val isLiked = moment.likedByUsers.contains(currentUserId)
                                    val updatedList = if (isLiked) moment.likedByUsers - currentUserId else moment.likedByUsers + currentUserId
                                    moments[idx] = moment.copy(
                                        likedByUsers = updatedList,
                                        likes = updatedList.size
                                    )
                                }
                                toggleMomentLike(db, moment, currentUserId, currentUser)
                            },
                            onCommentMoment = { moment ->
                                showCommentsMoment = moment
                            },
                            onEditMoment = { moment ->
                                momentToEdit = moment
                            },
                            onDeleteMoment = { moment ->
                                momentToDelete = moment
                            }
                        )
                    }

                    "profile" -> {
                        ProfileScreenContent(
                            currentUser = currentUser,
                            userMoments = moments.filter {
                                it.userId == currentUserId || it.userId == currentUser.uid || (currentUser.name.isNotBlank() && it.userName == currentUser.name)
                            },
                            db = db,
                            currentUserId = currentUserId,
                            onNavigateToMoments = { currentScreen = "moments" },
                            onOpenUserChat = { partner ->
                                activeChatPartner = partner
                            },
                            onShareMomentClick = { showPostMomentDialog = true },
                            onEditMoment = { moment ->
                                momentToEdit = moment
                            },
                            onDeleteMoment = { moment ->
                                momentToDelete = moment
                            },
                            onUpdateProfile = { updated ->
                                val profileWithDevice = updated.copy(uid = currentUserId, deviceId = deviceId)
                                currentUser = profileWithDevice
                                saveProfileToPrefs(prefs, profileWithDevice)
                                db.collection("users").document(currentUserId)
                                    .set(profileWithDevice, SetOptions.merge())
                            },
                            onSelectPlan = { plan ->
                                val updated = currentUser.copy(plan = plan.title)
                                currentUser = updated
                                saveProfileToPrefs(prefs, updated)
                                db.collection("users").document(currentUserId)
                                    .update("plan", plan.title)
                                    .addOnSuccessListener {
                                        Toast.makeText(context, "Subscribed to ${plan.title}!", Toast.LENGTH_SHORT).show()
                                    }
                                    .addOnFailureListener {
                                        Toast.makeText(context, "Plan updated locally!", Toast.LENGTH_SHORT).show()
                                    }
                            },
                            onOpenSettings = { showSettingsDialog = true },
                            onOpenLocationSetup = { showLocationSetupDialog = true },
                            onOpenPrivacyPolicy = { showPrivacyPolicy = true },
                            onLogout = {
                                try {
                                    auth.signOut()
                                } catch (_: Exception) {}
                                prefs.edit().clear().apply()
                                Toast.makeText(context, "Logged out successfully", Toast.LENGTH_SHORT).show()
                                val intent = Intent(context, LoginActivity::class.java)
                                intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                                context.startActivity(intent)
                                (context as? android.app.Activity)?.finish()
                            },
                            onDeleteAccount = {
                                val uidToDelete = currentUserId
                                try {
                                    auth.signOut()
                                } catch (_: Exception) {}
                                prefs.edit().clear().apply()
                                if (uidToDelete.isNotBlank()) {
                                    db.collection("users").document(uidToDelete).delete()
                                }
                                Toast.makeText(context, "Account deleted", Toast.LENGTH_LONG).show()
                                val intent = Intent(context, LoginActivity::class.java)
                                intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                                context.startActivity(intent)
                                (context as? android.app.Activity)?.finish()
                            }
                        )
                    }
                }
            }
        }

        // --- Dialogs & Modals ---

        // Dedicated Full Privacy Policy Screen
        if (showPrivacyPolicy) {
            PrivacyPolicyScreen(
                onBack = { showPrivacyPolicy = false }
            )
        }

        // 0. Advanced Real-time Audio or Video Hangout Room Dialog
        if (activeAudioRoom != null) {
            val room = activeAudioRoom!!
            val isExpiredGuest = (!currentUser.hasRecharged
                && currentUser.rechargeCount == 0
                && currentUser.diamonds <= 0L
                && currentUser.getVipLevel() == 0
                && !currentUser.isVipOrPlatinum()
                && !currentUser.isFounder()
                && !currentUser.isCeo()
                && !currentUser.isStaffMember()
                && currentUser.totalRoomTimeSeconds >= 3600L)
            if (isExpiredGuest) {
                RoomRechargePaywallModal(
                    onDismiss = {
                        activeAudioRoom = null
                    },
                    onRecharge = {
                        activeAudioRoom = null
                        showAppCoinStoreModal = true
                    }
                )
            } else {
            val onRoomDismissAction = {
                isAudioRoomMinimized = false
                if (room.id.isNotBlank()) {
                    // If leaving user is the room host, mark room offline (NEVER delete room document)
                    // If leaving user is the room host, close room or mark offline
                    val targetHost = room.hostUid.ifBlank { room.hostId }
                    if (currentUserId.isNotBlank() && targetHost == currentUserId) {
                        val closeUpdates = mapOf<String, Any>(
                            "isLive" to false,
                            "isHostLive" to false,
                            "isEnded" to true,
                            "endedAt" to System.currentTimeMillis(),
                            "statusMessage" to "Room is closed • Host is offline",
                            "isPlaying" to false
                        )
                        db.collection("rooms").document(room.id).update(closeUpdates)
                        if (room.category.isNotBlank()) {
                            db.collection("intent_categories").document(room.category)
                                .collection("rooms").document(room.id).update(closeUpdates)
                        }
                    }

                    // Remove presence from rooms/{roomId}/members/{currentUserId}
                    if (currentUserId.isNotBlank()) {
                        db.collection("rooms").document(room.id)
                            .collection("members").document(currentUserId)
                            .delete()
                        if (room.category.isNotBlank()) {
                            db.collection("intent_categories").document(room.category)
                                .collection("rooms").document(room.id)
                                .collection("members").document(currentUserId)
                                .delete()
                        }
                    }
                }
                currentUser = currentUser.copy(current_room = "")
                saveProfileToPrefs(prefs, currentUser)
                if (currentUserId.isNotBlank()) {
                    db.collection("users").document(currentUserId).update("current_room", "")
                }
                AudioPlayerManager.stop()
                activeAudioRoom = null
            }

            // Real-time listener for current active room to support instant mode conversion (Audio <-> Video)
            DisposableEffect(room.id) {
                val reg = db.collection("rooms").document(room.id)
                    .addSnapshotListener { snap, err ->
                        if (err == null && snap != null && snap.exists()) {
                            val updated = parseRoomFromDoc(snap)
                            if (updated != null && (updated.roomType != room.roomType || updated.isVideoRoom != room.isVideoRoom || updated.title != room.title)) {
                                activeAudioRoom = updated
                            }
                        }
                    }
                onDispose {
                    reg.remove()
                }
            }

            val isOfficialEventRoom = room.category.equals("official_event", ignoreCase = true) ||
                room.category.equals("mega_star_gala", ignoreCase = true)
            if (!isOfficialEventRoom && (room.roomType == "video" || room.roomType == "video_pk" || room.isVideoRoom)) {
                VideoHangoutRoomDialog(
                    initialRoom = room,
                    currentUser = currentUser,
                    allProfiles = discoverProfiles,
                    db = db,
                    onDismiss = onRoomDismissAction,
                    onDirectChat = { partner ->
                        showDirectMessageDialog = partner
                    },
                    isMinimized = isAudioRoomMinimized,
                    onMinimize = { isAudioRoomMinimized = true },
                    onMaximize = { isAudioRoomMinimized = false },
                    onConvertToAudio = { converted ->
                        activeAudioRoom = converted
                    }
                )
            } else {
                AudioHangoutRoomDialog(
                    initialRoom = room,
                    currentUser = currentUser,
                    allProfiles = discoverProfiles,
                    db = db,
                    onDismiss = onRoomDismissAction,
                    onDirectChat = { partner ->
                        showDirectMessageDialog = partner
                    },
                    isMinimized = isAudioRoomMinimized,
                    onMinimize = { isAudioRoomMinimized = true },
                    onMaximize = { isAudioRoomMinimized = false },
                    onConvertToVideo = { converted ->
                        activeAudioRoom = converted
                    }
                )
            }
            }
        }

        // 0.05 Category Hub / Lobby Dialog (Category-Scoped Sub-Rooms Grid)
        if (activeCategoryHub != null) {
            val cat = activeCategoryHub!!
            if (cat.id == "official_event") {
                OfficialEventArenaHubModal(
                    currentUser = currentUser,
                    allRooms = roomsList,
                    allProfiles = discoverProfiles + currentUser,
                    onDismiss = { activeCategoryHub = null },
                    onJoinRoom = { room ->
                        currentUser = currentUser.copy(current_room = room.id)
                        saveProfileToPrefs(prefs, currentUser)
                        if (currentUserId.isNotBlank()) {
                            db.collection("users").document(currentUserId)
                                .update("current_room", room.id)
                        }
                        activeCategoryHub = null
                        activeAudioRoom = room
                    },
                    onOpenTopUpStore = {
                        activeCategoryHub = null
                        showMainSubscriptionModal = true
                    }
                )
            } else {
            val bannerUrl = getCategoryBanner(cat.id)
            CategoryHubLobbyDialog(
                category = cat,
                categoryBannerUrl = bannerUrl,
                allRooms = roomsList,
                allUsers = discoverProfiles + currentUser,
                currentUser = currentUser,
                onDismiss = { activeCategoryHub = null },
                onCreateRoom = {
                    val isVideoCat = cat.id == "video_stream"
                    val existingRoom = roomsList.firstOrNull { r ->
                        val isHost = (r.hostUid.isNotBlank() && r.hostUid == currentUserId) || (r.hostId.isNotBlank() && r.hostId == currentUserId)
                        val isVideoR = r.category == "video_stream" || r.roomType == "video" || r.roomType == "video_pk" || r.isVideoRoom
                        isHost && !r.statusMessage.equals("DELETED", ignoreCase = true) && (isVideoR == isVideoCat)
                    }
                    if (existingRoom != null) {
                        activeCategoryHub = null
                        Toast.makeText(context, "You already have a room! Opening your room...", Toast.LENGTH_SHORT).show()
                        activeAudioRoom = if (isVideoCat) {
                            existingRoom.copy(roomType = "video", isWatchPartyActive = false)
                        } else {
                            existingRoom.copy(roomType = "audio")
                        }
                    } else {
                        val isVipCat = cat.id == "vip_room"
                        val isUserVip = currentUser.isVipOrPlatinum() || currentUser.getVipLevel() >= 1
                        if (isVipCat && !isUserVip) {
                            Toast.makeText(context, "👑 VIP Room requires VIP Level 1+ membership to create!", Toast.LENGTH_SHORT).show()
                            return@CategoryHubLobbyDialog
                        }
                        createRoomInitialCategory = cat.id
                        activeCategoryHub = null
                        showCreateRoomDialog = true
                    }
                },
                onJoinRoom = { room ->
                    val isVipRoomCategory = room.category == "vip_room" || room.isVipRoom
                    val isUserVip = currentUser.isVipOrPlatinum() || currentUser.getVipLevel() >= 1
                    if (isVipRoomCategory && !isUserVip) {
                        Toast.makeText(context, "👑 VIP Access Only: This room is reserved for VIP Level 1+ members!", Toast.LENGTH_LONG).show()
                        return@CategoryHubLobbyDialog
                    }
                    if (!room.canEnterFamilyRoom(currentUserId, currentUser.hasRoomModerationAuthority() || WatchPartyCinemaEngine.isUnrestrictedFounderOrCeo(currentUser))) {
                        Toast.makeText(context, "🛡️ Family Room: Only invited Family Members can enter this room!", Toast.LENGTH_LONG).show()
                        return@CategoryHubLobbyDialog
                    }
                    val targetHost = room.hostUid.ifBlank { room.hostId }
                    val isHostCandidate = currentUserId.isNotBlank() && currentUserId == targetHost
                    val isRoomAdminCandidate = currentUserId.isNotBlank() && currentUserId in room.adminUserIds
                    val isHostOrAdmin = isHostCandidate || isRoomAdminCandidate
                    val canActuallyHost = !isHostCandidate || currentUser.canHostRoom()

                    if (!isHostOrAdmin && (!room.isHostLive || !room.isLive || room.isEnded || room.statusMessage.contains("OFFLINE", ignoreCase = true) || room.statusMessage.contains("CLOSED", ignoreCase = true))) {
                        Toast.makeText(context, "🚫 Room is closed • Host & Admin are offline", Toast.LENGTH_SHORT).show()
                        return@CategoryHubLobbyDialog
                    }

                    if (isHostCandidate && !canActuallyHost) {
                        subscriptionPaywallNotice = "👑 Host Access Criteria: Minimum Platinum Membership Required!\nYour 7-day launch trial has ended. Upgrade to Platinum (₹249/mo) or VIP to host."
                        showMainSubscriptionModal = true
                    }

                    val isHost = isHostCandidate && canActuallyHost
                    val member = RoomMember(
                        uid = currentUserId,
                        name = currentUser.name,
                        photoUrl = currentUser.photo,
                        joinedAt = System.currentTimeMillis(),
                        role = if (isHost) "host" else "listener",
                        tier = if (currentUser.getVipLevel() > 0) "VIP" else if (currentUser.isVipOrPlatinum()) "Platinum" else "Standard"
                    )
                    db.collection("rooms").document(room.id)
                        .collection("members").document(currentUserId)
                        .set(member)

                    if (isHost) {
                        val hostUpdates = mutableMapOf<String, Any>(
                            "isLive" to true,
                            "isHostLive" to true,
                            "isEnded" to false,
                            "isSetOfflineByHost" to false,
                            "endedAt" to 0L,
                            "lastHostHeartbeat" to System.currentTimeMillis(),
                            "statusMessage" to "LIVE NOW"
                        )
                        if (room.hostId.isBlank()) {
                            hostUpdates["hostId"] = currentUserId
                            hostUpdates["hostUid"] = currentUserId
                            hostUpdates["hostName"] = currentUser.name
                            hostUpdates["hostPhotoUrl"] = currentUser.photo
                        }
                        db.collection("rooms").document(room.id).update(hostUpdates)
                        if (room.category.isNotBlank()) {
                            db.collection("intent_categories").document(room.category)
                                .collection("rooms").document(room.id).update(hostUpdates)
                        }
                        broadcastLiveNotificationToFollowers(
                            db = db,
                            hostId = currentUserId,
                            hostName = currentUser.name,
                            hostPhoto = currentUser.photo,
                            room = room
                        )
                    }

                    currentUser = currentUser.copy(current_room = room.id)
                    saveProfileToPrefs(prefs, currentUser)
                    db.collection("users").document(currentUserId)
                        .update("current_room", room.id)

                    activeCategoryHub = null
                    val isVideo = cat.id == "video_stream" || room.category == "video_stream"
                    val targetRoom = if (isVideo) {
                        room.copy(roomType = "video", isWatchPartyActive = false)
                    } else {
                        room.copy(roomType = "audio")
                    }
                    activeAudioRoom = targetRoom
                }
            )
            }
        }

        // Official VIP 1-5 Center Modal (Replaces removed Dating & Matching Passes)
        if (showMainSubscriptionModal) {
            VipCenterDialog(
                currentUser = currentUser,
                db = db,
                onDismiss = {
                    showMainSubscriptionModal = false
                    subscriptionPaywallNotice = null
                },
                onOpenTopUp = {
                    showMainSubscriptionModal = false
                    subscriptionPaywallNotice = null
                    currentScreen = "profile"
                },
                onProfileUpdated = { updated ->
                    currentUser = updated
                    saveProfileToPrefs(prefs, updated)
                }
            )
        }

        // 7 Days Free Trial Host Offer Dialog
        if (showHostTrialOfferDialog) {
            val daysLeft = currentUser.getHostTrialDaysLeft()
            AlertDialog(
                onDismissRequest = { showHostTrialOfferDialog = false },
                containerColor = BrandCard,
                icon = { Text("🎉", fontSize = 36.sp) },
                title = {
                    Text(
                        "7 Days Free Trial For App Launch!",
                        color = BrandGold,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                },
                text = {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            color = BrandCoral.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, BrandCoral)
                        ) {
                            Text(
                                text = "Launch Offer • $daysLeft Days Remaining",
                                color = BrandCoral,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Text(
                            text = "Enjoy 100% free room hosting during our launch celebration! You can create live rooms, stream music, and speak on stage.\n\nNote: After 7 days, a minimum Platinum recharge will be mandatory to continue hosting live rooms.",
                            color = Color.LightGray,
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            showHostTrialOfferDialog = false
                            showCreateRoomDialog = true
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = BrandCoral),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Got It! Create Room 🎙️", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showHostTrialOfferDialog = false }) {
                        Text("Cancel", color = Color.Gray)
                    }
                }
            )
        }

        // Single Device Active Session Verification Dialog
        if (showSessionExpiredDialog) {
            AlertDialog(
                onDismissRequest = { /* Forced termination - cannot dismiss */ },
                containerColor = Color(0xFF1E1428),
                shape = RoundedCornerShape(20.dp),
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("🔒", fontSize = 22.sp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("सत्र समाप्त / Session Logged Out", color = Color(0xFFFF5252), fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    }
                },
                text = {
                    Text(
                        "यह अकाउंट किसी अन्य डिवाइस पर लॉगिन हो चुका है। सुरक्षा कारणों से आपको इस डिवाइस से ऑटोमैटिक लॉगआउट किया जा रहा है।",
                        color = Color.White,
                        fontSize = 13.5.sp,
                        lineHeight = 19.sp
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            showSessionExpiredDialog = false
                            try {
                                auth.signOut()
                            } catch (e: Exception) {}
                            prefs.edit().clear().apply()
                            val intent = Intent(context, LoginActivity::class.java)
                            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                            context.startActivity(intent)
                            (context as? Activity)?.finish()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = BrandCoral),
                        shape = RoundedCornerShape(50)
                    ) {
                        Text("लॉगिन स्क्रीन पर जाएं", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            )
        }

        // 0.09 Go Live - User's Own Existing Room List Modal (All Categories: Audio + Video)
        if (showGoLiveMyRoomsDialog) {
            val myLiveRoomsList = remember(roomsList.toList(), currentUserId) {
                roomsList.filter {
                    ((it.hostUid.isNotBlank() && it.hostUid == currentUserId) || (it.hostId.isNotBlank() && it.hostId == currentUserId)) &&
                    !it.statusMessage.equals("DELETED", ignoreCase = true)
                }
            }
            AlertDialog(
                onDismissRequest = { showGoLiveMyRoomsDialog = false },
                containerColor = Color(0xFF141026),
                title = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "🎙️ My Live Room (${myLiveRoomsList.size})",
                            color = Color.White,
                            fontWeight = FontWeight.Black,
                            fontSize = 16.sp
                        )
                        IconButton(onClick = { showGoLiveMyRoomsDialog = false }, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.LightGray)
                        }
                    }
                },
                text = {
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 320.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(myLiveRoomsList) { room ->
                            val isLiveNow = (room.isHostLive || room.isLive) && !room.statusMessage.equals("OFFLINE", ignoreCase = true) && !room.statusMessage.equals("CLOSED", ignoreCase = true)
                            val publicRoomNumber = remember(room.id, room.roomId) {
                                when {
                                    room.roomId.length == 8 && room.roomId.all { it.isDigit() } -> room.roomId
                                    room.id.length == 8 && room.id.all { it.isDigit() } -> room.id
                                    else -> (10000000 + kotlin.math.abs(room.id.hashCode()) % 90000000).toString()
                                }
                            }
                            Surface(
                                color = Color.White.copy(alpha = 0.08f),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, if (isLiveNow) Color(0xFF10B981) else Color(0xFF8B5CF6).copy(alpha = 0.6f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        showGoLiveMyRoomsDialog = false
                                        activeAudioRoom = resolveAndHealRoomForOpen(db, room)
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    AsyncImage(
                                        model = room.hostPhotoUrl.ifBlank { room.banner_image_url }.ifBlank { currentUser.photo },
                                        contentDescription = room.title,
                                        modifier = Modifier
                                            .size(50.dp)
                                            .clip(RoundedCornerShape(10.dp)),
                                        contentScale = ContentScale.Crop
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = room.title.ifBlank { room.roomName.ifBlank { "My Voice Room" } },
                                            color = Color.White,
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = "Room #$publicRoomNumber",
                                            color = Color(0xFFFBBF24),
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Spacer(modifier = Modifier.height(5.dp))
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(28.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(
                                                    Brush.horizontalGradient(
                                                        listOf(
                                                            Color(0xFF2E1065).copy(alpha = 0.90f),
                                                            Color(0xFF4C0519).copy(alpha = 0.90f)
                                                        )
                                                    )
                                                )
                                                .border(
                                                    1.dp,
                                                    Brush.horizontalGradient(
                                                        listOf(Color(0xFFFBBF24), Color(0xFFEC4899), Color(0xFF38BDF8))
                                                    ),
                                                    RoundedCornerShape(10.dp)
                                                )
                                                .padding(horizontal = 6.dp, vertical = 3.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            DenseGalaAudioEqualizer(
                                                styleTheme = "event_theme_celestial_gold",
                                                barCount = 32,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                    }
                                    Surface(
                                        color = BrandCoral,
                                        shape = RoundedCornerShape(50)
                                    ) {
                                        Text(
                                            text = if (isLiveNow) "LIVE" else "Enter",
                                            color = Color.White,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showGoLiveMyRoomsDialog = false }) {
                        Text("Close", color = Color(0xFFFFD700), fontWeight = FontWeight.Bold)
                    }
                }
            )
        }

        // 0.1 Create Custom Room Dialog
        if (showCreateRoomDialog) {
            CreateRoomDialog(
                currentUser = currentUser,
                initialCategory = createRoomInitialCategory,
                existingRoomTitles = roomsList.map { it.title.ifBlank { it.roomName } },
                onDismiss = { showCreateRoomDialog = false },
                onCreate = { title, categoryId, themeUrl, roomType ->
                    val isDuplicateRoomName = roomsList.any { (it.title.ifBlank { it.roomName }).trim().equals(title.trim(), ignoreCase = true) }
                    if (isDuplicateRoomName) {
                        Toast.makeText(context, "This name is already in use, try different.", Toast.LENGTH_LONG).show()
                        return@CreateRoomDialog
                    }
                    val isVideoRoomCreation = categoryId == "video_stream"
                    val existingHostRoom = roomsList.firstOrNull { r ->
                        val rHost = r.hostUid.ifBlank { r.hostId }
                        rHost == currentUserId && !r.statusMessage.equals("DELETED", ignoreCase = true)
                    }
                    if (existingHostRoom != null) {
                        Toast.makeText(context, "You can only create 1 room per account! Opening your existing room.", Toast.LENGTH_LONG).show()
                        showCreateRoomDialog = false
                        activeAudioRoom = if (isVideoRoomCreation) {
                            existingHostRoom.copy(roomType = "video", isWatchPartyActive = false)
                        } else {
                            existingHostRoom
                        }
                        return@CreateRoomDialog
                    }
                    val generatedRoomCode = (10000000..99999999).random().toString()
                    val roomId = generatedRoomCode
                    val safeCategoryId = categoryId
                    val actualRoomType = if (isVideoRoomCreation) "video" else if (roomType == "pk_battle") "pk_battle" else "audio"
                    val catEmoji = CATEGORY_LIST.find { it.id == safeCategoryId }?.label?.take(2)?.trim() ?: if (isVideoRoomCreation) "📹" else "🎙️"
                    val finalBanner = if (themeUrl.isNotBlank() && themeUrl != "vip_royal_stage" && themeUrl != WatchPartyCinemaEngine.CINEMA_THEME_ID) themeUrl else getCategoryBanner(if (isVideoRoomCreation) "free_tonight" else safeCategoryId)
                    val newRoom = RoomItem(
                        id = roomId,
                        roomId = roomId,
                        title = title,
                        roomName = title,
                        category = safeCategoryId,
                        emoji = catEmoji,
                        banner_image_url = finalBanner,
                        roomType = actualRoomType,
                        videoLayout = "1p",
                        isWatchPartyActive = false,
                        hostId = currentUserId,
                        hostUid = currentUserId,
                        hostName = currentUser.name,
                        hostPhotoUrl = currentUser.photo,
                        nowPlayingTitle = CURATED_HANGOUT_TRACKS[0].title,
                        nowPlayingArtist = CURATED_HANGOUT_TRACKS[0].artist,
                        nowPlayingUrl = CURATED_HANGOUT_TRACKS[0].url,
                        nowPlayingArtworkUrl = CURATED_HANGOUT_TRACKS[0].artworkUrl,
                        currentPlayingTrack = CURATED_HANGOUT_TRACKS[0].title,
                        playbackPosition = 0L,
                        isPlaying = false,
                        isCustom = true,
                        isHostLive = true,
                        isLive = true,
                        statusMessage = "LIVE NOW",
                        privacy = if (categoryId == "vip_room") "vip_only" else "public",
                        createdAt = System.currentTimeMillis(),
                        trackStartedAt = 0L
                    )
                    val founderXp = RoomLevelUpEngine.getThresholdForRoomLevel(20)
                    // Save to Firestore rooms/{roomId}
                    db.collection("rooms").document(roomId).set(newRoom)
                        .addOnSuccessListener {
                            if (currentUser.isFounder()) {
                                db.collection("rooms").document(roomId).update(
                                    mapOf("roomLevel" to 20, "roomActivityXp" to founderXp)
                                )
                                db.collection("rooms").document(roomId).collection("games").document("room_level_meta")
                                    .set(mapOf("roomLevel" to 20, "roomActivityXp" to founderXp), SetOptions.merge())
                            }
                            Log.d("Firestore", "Room $roomId successfully created in Firestore")
                            // Notify all followers about host going live
                            sendHostLiveNotification(
                                db = db,
                                hostId = currentUserId,
                                hostName = currentUser.name,
                                hostPhoto = currentUser.photo,
                                room = newRoom
                            )
                        }
                        .addOnFailureListener { e ->
                            Log.e("Firestore", "Failed to create room $roomId: ${e.message}")
                            Toast.makeText(context, "Error saving room: ${e.message}", Toast.LENGTH_LONG).show()
                        }
                    // Save to intent_categories/{categoryId}/rooms/{roomId}
                    db.collection("intent_categories").document(categoryId)
                        .collection("rooms").document(roomId).set(newRoom)

                    // Register host member in rooms/{roomId}/members/{userId}
                    val hostMember = RoomMember(
                        uid = currentUserId,
                        userId = currentUser.userId,
                        name = currentUser.name,
                        photoUrl = currentUser.photo,
                        joinedAt = System.currentTimeMillis(),
                        role = "host",
                        tier = if (currentUser.getVipLevel() > 0) "VIP" else if (currentUser.isVipOrPlatinum()) "Platinum" else "Standard"
                    )
                    db.collection("rooms").document(roomId).collection("members").document(currentUserId).set(hostMember)
                    db.collection("intent_categories").document(categoryId)
                        .collection("rooms").document(roomId)
                        .collection("members").document(currentUserId).set(hostMember)

                    // Update user's current_room
                    currentUser = currentUser.copy(current_room = roomId)
                    saveProfileToPrefs(prefs, currentUser)
                    db.collection("users").document(currentUserId).update("current_room", roomId)

                    showCreateRoomDialog = false
                    if (roomsList.none { it.id == roomId }) {
                        roomsList.add(0, newRoom)
                    }
                    activeAudioRoom = newRoom
                    Toast.makeText(context, "Room \"$title\" created! You are Host 👑", Toast.LENGTH_SHORT).show()
                }
            )
        }

        // 1. Room Members Deck Dialog
        if (activeRoomDeck != null) {
            val room = activeRoomDeck!!
            RoomMembersDeckDialog(
                room = room,
                currentUser = currentUser,
                allUsers = discoverProfiles,
                onDismiss = {
                    // Leave room on dismiss
                    currentUser = currentUser.copy(current_room = "")
                    saveProfileToPrefs(prefs, currentUser)
                    db.collection("users").document(currentUserId).update("current_room", "")
                    activeRoomDeck = null
                },
                onLike = { member ->
                    recordSwipe(db, currentUserId, member.uid, "like")
                    checkAndHandleMutualMatch(
                        db = db,
                        currentUser = currentUser,
                        partner = member,
                        onMatch = { matchedPartner = member }
                    )
                    Toast.makeText(context, "Liked ${member.name}!", Toast.LENGTH_SHORT).show()
                },
                onChat = { member ->
                    if (currentUser.isVipOrPlatinum()) {
                        showDirectMessageDialog = member
                    } else {
                        Toast.makeText(
                            context,
                            "Direct messaging is exclusive to VIP or Platinum members. Like back to chat for free!",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            )
        }

        // 2. Settings Dialog
        if (showSettingsDialog) {
            SettingsDialog(
                user = currentUser,
                onDismiss = { showSettingsDialog = false },
                onOpenLocationSetup = { showLocationSetupDialog = true },
                onOpenPrivacyPolicy = { showPrivacyPolicy = true },
                onSave = { updated ->
                    currentUser = updated
                    saveProfileToPrefs(prefs, updated)
                    db.collection("users").document(currentUserId).set(updated)
                        .addOnSuccessListener {
                            Toast.makeText(context, "Settings synced to Firestore!", Toast.LENGTH_SHORT).show()
                        }
                        .addOnFailureListener {
                            Toast.makeText(context, "Settings saved locally!", Toast.LENGTH_SHORT).show()
                        }
                    showSettingsDialog = false
                }
            )
        }

        // Location Setup & Onboarding Dialog
        if (showLocationSetupDialog) {
            LocationSetupDialog(
                currentUser = currentUser,
                onDismiss = { showLocationSetupDialog = false },
                onSaveLocation = { updated ->
                    currentUser = updated
                    saveProfileToPrefs(prefs, updated)
                    db.collection("users").document(currentUserId).set(updated, SetOptions.merge())
                        .addOnSuccessListener {
                            Toast.makeText(context, "Location updated in real-time! 📍", Toast.LENGTH_SHORT).show()
                        }
                    showLocationSetupDialog = false
                }
            )
        }

        // Automatic Inbox Deep-Linking from Android Notification Bar tap
        LaunchedEffect(MainActivity.pendingDeepLinkOpenInbox.value) {
            if (MainActivity.pendingDeepLinkOpenInbox.value) {
                currentScreen = "chats"
                MainActivity.pendingDeepLinkOpenInbox.value = false
            }
        }

        // 3. Real-Time Notification Center Dialog
        if (showNotificationsDialog) {
            NotificationsDialog(
                notifications = notifications,
                currentUserId = currentUser.uid,
                onDismiss = { showNotificationsDialog = false },
                onNotificationRead = { notifId ->
                    val idx = notifications.indexOfFirst { it.id == notifId }
                    if (idx != -1) {
                        notifications[idx] = notifications[idx].copy(isRead = true)
                    }
                },
                onOpenRoom = { rId ->
                    db.collection("rooms").document(rId).get()
                        .addOnSuccessListener { doc ->
                            if (doc != null && doc.exists()) {
                                activeAudioRoom = parseRoomFromDoc(doc)
                            }
                        }
                },
                onOpenChat = { targetUid ->
                    db.collection("users").document(targetUid).get()
                        .addOnSuccessListener { doc ->
                            if (doc != null && doc.exists()) {
                                val partner = parseUserProfileFromDoc(doc).copy(uid = doc.id)
                                activeChatPartner = partner
                            }
                        }
                },
                onOpenAdmin = { tab ->
                    if (currentUser.isOfficialAdmin(auth.currentUser?.email)) {
                        adminDashboardInitialTab = tab
                        showAdminDashboardModal = true
                    }
                },
                onOpenInbox = {
                    currentScreen = "chats"
                },
                onOpenProfile = {
                    currentScreen = "profile"
                },
                onMarkAllRead = {
                    val toDelete = notifications.toList()
                    notifications.clear()
                    toDelete.forEach { notif ->
                        if (notif.id.isNotBlank()) {
                            db.collection("notifications").document(notif.id).delete()
                            db.collection("users").document(currentUser.uid).collection("notifications").document(notif.id).delete()
                        }
                    }
                }
            )
        }

        if (showAdminDashboardModal && currentUser.isOfficialAdmin(auth.currentUser?.email)) {
            AdminApprovalDashboardModal(
                adminUser = currentUser.copy(isAdmin = true),
                initialTab = adminDashboardInitialTab,
                onUpdateCurrentUser = { updated -> currentUser = updated },
                onDismiss = { showAdminDashboardModal = false }
            )
        }

        // 4. Post Moment Dialog
        if (showPostMomentDialog) {
            PostMomentDialog(
                currentUser = currentUser,
                onDismiss = { showPostMomentDialog = false },
                onPost = { mediaUrls, caption ->
                    val firstMedia = mediaUrls.firstOrNull() ?: ""
                    val newMoment = MomentItem(
                        id = UUID.randomUUID().toString(),
                        userId = currentUserId,
                        userName = currentUser.name.ifBlank { "You" },
                        userPhoto = currentUser.photo,
                        mediaUrl = firstMedia,
                        mediaUrls = mediaUrls,
                        caption = caption,
                        timestamp = System.currentTimeMillis()
                    )
                    // Optimistic update: immediately show in moments feed and profile
                    val existingIdx = moments.indexOfFirst { it.id == newMoment.id }
                    if (existingIdx == -1) {
                        moments.add(0, newMoment)
                    } else {
                        moments[existingIdx] = newMoment
                    }
                    saveMomentsToPrefs(prefs, moments)
                    showPostMomentDialog = false
                    Toast.makeText(context, "Moment shared successfully! 🎉", Toast.LENGTH_SHORT).show()

                    // Sync to Cloud Firestore
                    db.collection("moments").document(newMoment.id).set(newMoment)
                        .addOnSuccessListener {
                            Log.d("Moments", "Moment synced to Firestore: ${newMoment.id}")
                        }
                        .addOnFailureListener { e ->
                            Log.w("Moments", "Firestore write failed: ${e.message}")
                        }
                }
            )
        }

        // 4b. Edit Moment Dialog
        if (momentToEdit != null) {
            val target = momentToEdit!!
            EditMomentDialog(
                moment = target,
                onDismiss = { momentToEdit = null },
                onSave = { newCaption, newUrls ->
                    val firstMedia = newUrls.firstOrNull() ?: target.mediaUrl
                    val updated = target.copy(
                        caption = newCaption,
                        mediaUrls = newUrls,
                        mediaUrl = firstMedia
                    )
                    val idx = moments.indexOfFirst { it.id == target.id }
                    if (idx != -1) {
                        moments[idx] = updated
                    }
                    saveMomentsToPrefs(prefs, moments)
                    momentToEdit = null
                    Toast.makeText(context, "Moment updated successfully! ✨", Toast.LENGTH_SHORT).show()

                    // Sync to Cloud Firestore
                    db.collection("moments").document(target.id).set(updated, SetOptions.merge())
                }
            )
        }

        // 4c. Delete Moment Dialog
        if (momentToDelete != null) {
            val target = momentToDelete!!
            AlertDialog(
                onDismissRequest = { momentToDelete = null },
                title = { Text("Delete Moment?", color = Color.White, fontWeight = FontWeight.Bold) },
                text = { Text("Are you sure you want to permanently delete this post?", color = Color.LightGray) },
                confirmButton = {
                    Button(
                        onClick = {
                            val id = target.id
                            moments.removeAll { it.id == id }
                            saveMomentsToPrefs(prefs, moments)
                            momentToDelete = null
                            Toast.makeText(context, "Moment deleted", Toast.LENGTH_SHORT).show()

                            // Delete from Cloud Firestore
                            db.collection("moments").document(id).delete()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color.Red)
                    ) {
                        Text("Delete", fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { momentToDelete = null }) {
                        Text("Cancel", color = Color.Gray)
                    }
                },
                containerColor = BrandCard,
                shape = RoundedCornerShape(16.dp)
            )
        }

        // 5. Direct Message Routing to Advanced 1-on-1 Chat Screen (Half-profile does NOT log profile visits; ONLY Full Profile visits log visitors!)
        if (selectedUserProfile != null) {
            val profile = selectedUserProfile!!
            RoomMemberProfileSheet(
                member = RoomMember(
                    uid = profile.uid,
                    userId = profile.userId,
                    name = profile.name,
                    photoUrl = profile.photo,
                    tier = if (profile.isVipOrPlatinum()) "VIP" else "Standard"
                ),
                userProfile = profile,
                currentUser = currentUser,
                isHost = false,
                roomId = "",
                db = db,
                onDismiss = { selectedUserProfile = null },
                onLeaveRoom = { selectedUserProfile = null },
                onLike = {
                    recordSwipe(db, currentUserId, profile.uid, "like")
                    Toast.makeText(context, "Liked ${profile.name}!", Toast.LENGTH_SHORT).show()
                },
                onDirectMessage = {
                    selectedUserProfile = null
                    activeChatPartner = profile
                },
                onRequestMessage = {
                    selectedUserProfile = null
                    activeChatPartner = profile
                },
                onKickOut = {},
                onBan = {},
                onBlock = {
                    val blocked = currentUser.blockedUserIds + profile.uid
                    currentUser = currentUser.copy(blockedUserIds = blocked)
                    saveProfileToPrefs(prefs, currentUser)
                    db.collection("users").document(currentUserId).update("blockedUserIds", blocked)
                },
                onTagMember = {},
                showRoomActions = false,
                onJoinRoom = { targetRoom ->
                    selectedUserProfile = null
                    if (!targetRoom.canEnterFamilyRoom(currentUserId, currentUser.hasRoomModerationAuthority() || WatchPartyCinemaEngine.isUnrestrictedFounderOrCeo(currentUser))) {
                        Toast.makeText(context, "🛡️ Family Room: Only invited Family Members can enter this room!", Toast.LENGTH_LONG).show()
                    } else {
                        val isVideo = targetRoom.category == "video_stream" || targetRoom.roomType == "video" || targetRoom.roomType == "video_pk" || targetRoom.isVideoRoom
                        db.collection("users").document(currentUserId).update("current_room", targetRoom.id)
                        activeAudioRoom = if (isVideo) targetRoom.copy(roomType = "video") else targetRoom.copy(roomType = "audio")
                    }
                }
            )
        }

        if (showDirectMessageDialog != null) {
            val target = showDirectMessageDialog!!
            showDirectMessageDialog = null
            activeChatPartner = target
        }

        // 6. Comments Sheet for Moments
        if (showCommentsMoment != null) {
            val moment = showCommentsMoment!!
            CommentsDialog(
                moment = moment,
                currentUser = currentUser,
                db = db,
                onDismiss = { showCommentsMoment = null },
                onOpenProfile = { userId ->
                    showCommentsMoment = null
                    if (userId == currentUser.uid || userId == currentUserId) {
                        selectedUserProfile = currentUser
                    } else {
                        db.collection("users").document(userId).get()
                            .addOnSuccessListener { snapshot ->
                                if (snapshot.exists()) {
                                    selectedUserProfile = parseUserProfileFromDoc(snapshot).copy(uid = snapshot.id)
                                } else {
                                    Toast.makeText(context, "This profile is no longer available.", Toast.LENGTH_SHORT).show()
                                }
                            }
                            .addOnFailureListener { error ->
                                Toast.makeText(context, "Could not load profile: ${error.localizedMessage}", Toast.LENGTH_LONG).show()
                            }
                    }
                }
            )
        }

        // 7. Mutual Match Celebration Dialog with Connected Hearts Animation
        if (matchedPartner != null) {
            MutualMatchCelebrationDialog(
                currentUser = currentUser,
                partner = matchedPartner!!,
                onChat = {
                    val partner = matchedPartner
                    matchedPartner = null
                    activeChatPartner = partner
                },
                onDismiss = { matchedPartner = null }
            )
        }

        // 8. Active 1-on-1 Chat Room (Advanced Intimacy & Media Engine)
        if (activeChatPartner != null) {
            Advanced1v1ChatScreen(
                currentUserId = currentUserId,
                currentUser = currentUser,
                partner = activeChatPartner!!,
                db = db,
                onDismiss = { activeChatPartner = null },
                onUpdateCurrentUser = { updated ->
                    currentUser = updated
                    saveProfileToPrefs(prefs, updated)
                },
                onJumpToRoom = { targetRoom ->
                    activeChatPartner = null
                    activeAudioRoom = resolveAndHealRoomForOpen(db, targetRoom)
                },
                onOpenVipService = {
                    activeChatPartner = null
                    showMainSubscriptionModal = true
                }
            )
        }

        // 8.5 Real-Time Incoming & Active Private Call Overlays (Works globally including inside Live Rooms)
        var incomingPrivateCallSession by remember { mutableStateOf<PrivateCallSession?>(null) }
        var activeGlobalPrivateCallSession by remember { mutableStateOf<PrivateCallSession?>(null) }

        val pendingCall = MainActivity.pendingAcceptedPrivateCall.value
        LaunchedEffect(pendingCall) {
            if (pendingCall != null) {
                activeGlobalPrivateCallSession = pendingCall
                MainActivity.pendingAcceptedPrivateCall.value = null
            }
        }

        var missedCallPopupSession by remember { mutableStateOf<PrivateCallSession?>(null) }
        val seenMissedCallIds = remember { mutableStateListOf<String>() }

        DisposableEffect(currentUserId, currentUser.blockedUserIds) {
            if (currentUserId.isBlank()) return@DisposableEffect onDispose {}
            val reg = db.collection("private_calls")
                .whereEqualTo("receiverUid", currentUserId)
                .whereEqualTo("status", "ringing")
                .addSnapshotListener { snap, _ ->
                    val ringing = snap?.documents
                        ?.mapNotNull { PrivateCallRepository.parseCallSession(it) }
                        ?.maxByOrNull { it.createdAt }
                    if (ringing != null && currentUser.blockedUserIds.contains(ringing.callerUid)) {
                        // Silently auto-decline any call from a blocked user
                        PrivateCallRepository.updateCallStatus(db, ringing.callId, "declined")
                        incomingPrivateCallSession = null
                        return@addSnapshotListener
                    }
                    incomingPrivateCallSession = if (ringing != null && activeGlobalPrivateCallSession?.callId != ringing.callId) {
                        ringing
                    } else {
                        null
                    }
                }
            val missedReg = db.collection("private_calls")
                .whereEqualTo("receiverUid", currentUserId)
                .whereEqualTo("status", "missed")
                .addSnapshotListener { snap, _ ->
                    val recentCutoff = System.currentTimeMillis() - 5 * 60 * 1000L
                    val latestMissed = snap?.documents
                        ?.mapNotNull { PrivateCallRepository.parseCallSession(it) }
                        ?.filter {
                            it.updatedAt >= recentCutoff &&
                                !currentUser.blockedUserIds.contains(it.callerUid) &&
                                !seenMissedCallIds.contains(it.callId)
                        }
                        ?.maxByOrNull { it.updatedAt }
                    if (latestMissed != null) {
                        seenMissedCallIds.add(latestMissed.callId)
                        missedCallPopupSession = latestMissed
                    }
                }
            onDispose {
                reg.remove()
                missedReg.remove()
            }
        }

        if (missedCallPopupSession != null && incomingPrivateCallSession == null && activeGlobalPrivateCallSession == null) {
            val missed = missedCallPopupSession!!
            AlertDialog(
                onDismissRequest = { missedCallPopupSession = null },
                containerColor = Color(0xFF1A1226),
                title = {
                    Text(
                        text = "📵 Missed Voice Call",
                        color = Color(0xFFFDA4AF),
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                },
                text = {
                    Text(
                        text = "You missed a call from ${missed.callerName.ifBlank { "User" }}. You can see it in your chat inbox.",
                        color = Color(0xFFE2E8F0),
                        fontSize = 13.sp
                    )
                },
                confirmButton = {
                    Button(
                        onClick = { missedCallPopupSession = null },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7C3AED))
                    ) {
                        Text("OK", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            )
        }

        if (incomingPrivateCallSession != null && activeGlobalPrivateCallSession == null) {
            val call = incomingPrivateCallSession!!
            IncomingCallInAppOverlay(
                callSession = call,
                onAccept = {
                    context.stopService(Intent(context, IncomingCallService::class.java))
                    PrivateCallRepository.updateCallStatus(db, call.callId, "accepted")
                    incomingPrivateCallSession = null
                    activeGlobalPrivateCallSession = call.copy(status = "accepted")
                },
                onDecline = {
                    context.stopService(Intent(context, IncomingCallService::class.java))
                    PrivateCallRepository.updateCallStatus(db, call.callId, "declined")
                    incomingPrivateCallSession = null
                }
            )
        }

        if (activeGlobalPrivateCallSession != null) {
            ActivePrivateCallOverlay(
                initialSession = activeGlobalPrivateCallSession!!,
                currentUserId = currentUserId,
                db = db,
                onCallEnded = { activeGlobalPrivateCallSession = null }
            )
        }

        // 9. In-App Auto-Update Notification Dialog
        if (availableAppUpdate != null) {
            AppUpdateDialog(
                updateInfo = availableAppUpdate!!,
                downloadProgress = updateDownloadProgress,
                downloadedBytes = updateDownloadedBytes,
                totalBytes = updateTotalBytes,
                isDownloading = isDownloadingUpdate,
                onUpdateClick = { info ->
                    isDownloadingUpdate = true
                    updateDownloadProgress = 0f
                    AppUpdateManager.downloadAndInstallApk(
                        context = context,
                        updateInfo = info,
                        onProgress = { progress, downloaded, total ->
                            updateDownloadProgress = progress
                            updateDownloadedBytes = downloaded
                            updateTotalBytes = total
                        },
                        onSuccess = {
                            isDownloadingUpdate = false
                            updateDownloadProgress = 1f
                        },
                        onError = { err ->
                            isDownloadingUpdate = false
                            updateDownloadProgress = -1f
                            Toast.makeText(context, err, Toast.LENGTH_LONG).show()
                        }
                    )
                },
                onDismiss = {
                    if (!availableAppUpdate!!.isForceUpdate) {
                        availableAppUpdate = null
                    }
                }
            )
        }

        // 10. First-Time Sign Up Welcome Bonus & 7-Day VIP 1 Celebration Dialog
        if (showWelcomeBonusDialog) {
            WelcomeBonusCelebrationDialog(
                onClaim = {
                    prefs.edit().putBoolean(WelcomeBonusManager.PREF_SHOW_WELCOME_DIALOG, false).apply()
                    showWelcomeBonusDialog = false
                }
            )
        }

        // 10B. Home Screen Re-Entry Promotional Share Banner (5s Auto-Dismiss + Cross Button) & 24h Official Inbox Delivery
        var showReEntryPromoBanner by remember { mutableStateOf(false) }
        var lastHandledBannerTrigger by remember { mutableIntStateOf(0) }
        val bannerTriggerVal = MainActivity.reEntryBannerTrigger.value
        LaunchedEffect(currentUserId, bannerTriggerVal) {
            if (currentUserId.isNotBlank()) {
                PromoShareBannerManager.ensureDailyOfficialPromoNotification(
                    context = context,
                    currentUserId = currentUserId,
                    db = db
                )
            }
            if (bannerTriggerVal > lastHandledBannerTrigger &&
                !showWelcomeBonusDialog &&
                (activeAudioRoom == null || isAudioRoomMinimized)
            ) {
                lastHandledBannerTrigger = bannerTriggerVal
                showReEntryPromoBanner = true
            }
        }
        if (showReEntryPromoBanner && !showWelcomeBonusDialog && (activeAudioRoom == null || isAudioRoomMinimized)) {
            ReEntryPromoBannerDialog(
                onDismiss = { showReEntryPromoBanner = false },
                onShareClick = {
                    PromoShareBannerManager.sharePromoBannerWithLink(context)
                }
            )
        }

        // Automated Diamond Spend & Recharge Milestone Rewards
        LaunchedEffect(currentUser.diamondsSpentCount) {
            AutomatedRewardManager.checkDiamondSpendMilestones(context, currentUser, db) {
                currentUser = it
            }
        }
        LaunchedEffect(currentUser.rechargeCount, currentUser.totalRoomTimeSeconds) {
            AutomatedRewardManager.checkRechargeMilestones(context, currentUser, db) {
                currentUser = it
            }
            AutomatedRewardManager.checkDailyEngagementAndLoginXp(context, currentUser, db) {
                currentUser = it
            }
        }

        // Automated Real-Time 3D Badges, Royal Honor Levels & Greeting Notifications
        LaunchedEffect(currentUser.wealthLevel, currentUser.charmLevel, currentUser.pkWins, currentUser.diamondsSpentCount) {
            HonorBadgeManager.checkAndUnlockBadges(context, currentUser, db) {
                currentUser = it
            }
        }

        // Interactive Level-Up Milestone Dialog (+10 Free Diamonds)
        val currentLevel = maxOf(currentUser.wealthLevel, currentUser.charmLevel)
        var lastKnownLevel by remember { mutableStateOf(prefs.getInt("last_known_level_${currentUser.uid}", currentLevel)) }
        var showLevelUpCelebration by remember { mutableStateOf(false) }

        LaunchedEffect(currentLevel) {
            if (currentLevel > lastKnownLevel && lastKnownLevel > 0) {
                showLevelUpCelebration = true
            }
            lastKnownLevel = currentLevel
            prefs.edit().putInt("last_known_level_${currentUser.uid}", currentLevel).apply()
        }

        if (showLevelUpCelebration) {
            LevelUpCelebrationDialog(
                newLevel = currentLevel,
                onClaimDiamonds = {
                    val newDiamonds = currentUser.diamonds + 10L
                    db.collection("users").document(currentUser.uid).update("diamonds", FieldValue.increment(10L))
                    currentUser = currentUser.copy(diamonds = newDiamonds)
                    showLevelUpCelebration = false
                    Toast.makeText(context, "🎉 +10 Diamonds Added to Your Wallet!", Toast.LENGTH_SHORT).show()
                }
            )
        }

        if (showAppCoinStoreModal) {
            CoinStoreTopUpDialog(
                currentUser = currentUser,
                onDismiss = { showAppCoinStoreModal = false },
                onOpenHelpDeskWithPackage = { pack ->
                    helpDeskPackageForStore = pack
                    showAppCoinStoreModal = false
                    showAppHelpDeskModal = true
                }
            )
        }

        if (showAppHelpDeskModal) {
            HelpDeskModal(
                currentUser = currentUser,
                prefilledPackage = helpDeskPackageForStore,
                onDismiss = { showAppHelpDeskModal = false }
            )
        }
    }
}

// -------------------------------------------------------------
// 1. INTENT ROOMS 2-COLUMN GRID (REQUIREMENT 1)
// -------------------------------------------------------------
@Composable
fun IntentRoomsGrid(
    categories: List<IntentCategory> = CATEGORY_LIST.filter { it.id != "all" },
    catalogRooms: List<RoomItem> = emptyList(),
    rooms: List<RoomItem> = emptyList(),
    allUsers: List<UserProfile>,
    onCreateRoom: () -> Unit = {},
    onOpenCategoryHub: (IntentCategory) -> Unit = {},
    onJoinRoom: (RoomItem) -> Unit = {}
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Live Intent Categories",
                    color = BrandGold,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp
                )
                Text(
                    text = "Explore ${categories.size} curated category hubs to meet active members and join live rooms.",
                    color = Color.Gray,
                    fontSize = 11.sp
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Button(
                onClick = onCreateRoom,
                colors = ButtonDefaults.buttonColors(containerColor = BrandCoral),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text("+ Host 🎙️", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(categories) { category ->
                val bannerUrl = getCategoryBanner(category.id)
                val isVipCategory = category.id == "vip_room"

                // Dynamic real-time active users in this category
                val activeCount = allUsers.count {
                    it.activeIntent == category.id || it.current_room == category.id || it.current_room.startsWith(category.id)
                }

                // Sub-rooms created under this category
                val categoryRooms = rooms.filter {
                    if (category.id == "video_stream") {
                        it.category == "video_stream" || it.roomType == "video" || it.roomType == "video_pk" || it.isVideoRoom
                    } else {
                        it.category == category.id
                    }
                }
                val subRoomsCount = categoryRooms.size
                val activeRoomsCount = categoryRooms.count { it.isHostLive }
                val isAnyRoomLive = activeRoomsCount > 0
                val totalRoomViewers = categoryRooms.filter { it.isHostLive }.sumOf { it.activeUserCount }
                val totalOnlineUsers = maxOf(activeCount, totalRoomViewers)
                val isAnyAudioPlaying = categoryRooms.any { it.isHostLive && it.isPlaying }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(224.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .border(
                            width = if (isVipCategory) 1.5.dp else 1.dp,
                            brush = if (isVipCategory) Brush.sweepGradient(listOf(BrandGold, Color(0xFFFFA000), BrandGold)) else Brush.linearGradient(listOf(BrandBorder, BrandBorder)),
                            shape = RoundedCornerShape(18.dp)
                        )
                        .clickable { onOpenCategoryHub(category) }
                ) {
                    // Fixed curated system background image (Read-only, system managed)
                    AsyncImage(
                        model = bannerUrl,
                        contentDescription = category.label,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )

                    // Dark gradient overlay
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Black.copy(alpha = 0.35f),
                                        Color.Black.copy(alpha = 0.88f)
                                    )
                                )
                            )
                    )

                    // Card Content
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        // Live active users counter chip & Sub-rooms badge / LIVE badge
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Room Live / Sub-rooms status
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(if (isAnyRoomLive) Color(0xFFFF1744).copy(alpha = 0.90f) else Color.Black.copy(alpha = 0.70f))
                                    .border(0.8.dp, if (isAnyRoomLive) BrandGold else Color.White.copy(alpha = 0.2f), RoundedCornerShape(50))
                                    .padding(horizontal = 7.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(if (isAnyRoomLive) Color.White else BrandGreen)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (isAnyRoomLive) "🔴 $activeRoomsCount Live" else if (subRoomsCount > 0) "🎙️ $subRoomsCount Rooms" else "✨ Lounge",
                                    color = Color.White,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            // Real-time online active members & viewers
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(Color.Black.copy(alpha = 0.75f))
                                    .border(0.8.dp, if (isVipCategory) BrandGold else BrandGreen.copy(alpha = 0.6f), RoundedCornerShape(50))
                                    .padding(horizontal = 7.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isVipCategory) "👑 VIP 1+" else "👥 $totalOnlineUsers Online",
                                    color = if (isVipCategory) BrandGold else Color.White,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        // Bottom Title, Colorful Large Equalizer & Enter Hub Button
                        Column {
                            Text(
                                text = category.label,
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            // 13 LIVE INTENT CATEGORIES VIBRANT COLORFUL LARGE EQUALIZER
                            CategoryEqualizerThemeVisualizer(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                isLive = isAnyRoomLive,
                                isPlaying = isAnyAudioPlaying
                            )

                            // Status Line
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 3.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isAnyRoomLive) "🔴 $activeRoomsCount Live Stream${if (activeRoomsCount > 1) "s" else ""}" else if (subRoomsCount > 0) "🎙️ $subRoomsCount Created" else "✨ Open Lounge",
                                    color = if (isAnyRoomLive) BrandGreen else BrandGold,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "🔥 $totalOnlineUsers Active",
                                    color = Color.LightGray,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            Spacer(modifier = Modifier.height(2.dp))

                            Button(
                                onClick = { onOpenCategoryHub(category) },
                                colors = ButtonDefaults.buttonColors(containerColor = BrandCoral),
                                shape = RoundedCornerShape(50),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                modifier = Modifier.fillMaxWidth().height(32.dp)
                            ) {
                                Text("Enter Hub 🚀", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------
// 2. ROOM MEMBERS DECK & TIER-BASED MESSAGING (REQUIREMENTS 2 & 3)
// -------------------------------------------------------------
@Composable
fun RoomMembersDeckDialog(
    room: RoomItem,
    currentUser: UserProfile,
    allUsers: List<UserProfile>,
    onDismiss: () -> Unit,
    onLike: (UserProfile) -> Unit,
    onChat: (UserProfile) -> Unit
) {
    // Real-time active members inside this room
    val activeMembers = remember(allUsers, room.id) {
        allUsers.filter { it.current_room == room.id && it.uid != currentUser.uid }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Scaffold(
            containerColor = BrandDark,
            topBar = {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(130.dp)
                ) {
                    AsyncImage(
                        model = room.banner_image_url,
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color.Transparent, BrandDark)
                                )
                            )
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier.background(Color.Black.copy(alpha = 0.5f), CircleShape)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "${room.title} ${room.emoji}",
                                    color = Color.White,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Black
                                )
                                Text(
                                    text = "🟢 ${activeMembers.size + 1} Active in Room",
                                    color = BrandGreen,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Button(
                            onClick = onDismiss,
                            colors = ButtonDefaults.buttonColors(containerColor = Color.Red.copy(alpha = 0.8f)),
                            shape = RoundedCornerShape(50),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.height(30.dp)
                        ) {
                            Text("Leave Room", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        ) { paddingValues ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(14.dp)
            ) {
                Text(
                    text = "Active Room Members Deck",
                    color = BrandCoral,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Like to match, or VIP/Platinum members can message instantly.",
                    color = Color.Gray,
                    fontSize = 11.sp
                )

                Spacer(modifier = Modifier.height(10.dp))

                if (activeMembers.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize().weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                "You are currently the only one here! 🙋",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                "Other members joining ${room.title} will appear here in real time.",
                                color = Color.Gray,
                                fontSize = 12.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize().weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(activeMembers) { member ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = BrandCard),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    AsyncImage(
                                        model = member.photo,
                                        contentDescription = null,
                                        modifier = Modifier
                                            .size(54.dp)
                                            .clip(CircleShape),
                                        contentScale = ContentScale.Crop
                                    )

                                    Spacer(modifier = Modifier.width(12.dp))

                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = "${member.name}, ${member.age}",
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 14.sp
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            // Tier Badge
                                            val isVip = member.getVipLevel() > 0
                                            val isPlatinum = member.isVipOrPlatinum() && member.getVipLevel() == 0
                                            if (isVip || isPlatinum) {
                                                Text(
                                                    text = if (isVip) "VIP ★" else "PLATINUM",
                                                    color = if (isVip) BrandGold else BrandCyan,
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    modifier = Modifier
                                                        .background(
                                                            (if (isVip) BrandGold else BrandCyan).copy(alpha = 0.15f),
                                                            RoundedCornerShape(4.dp)
                                                        )
                                                        .padding(horizontal = 4.dp, vertical = 1.dp)
                                                )
                                            }
                                        }

                                        Text(
                                            text = "📍 ${member.city} • ${member.activeIntent.replace('_', ' ')}",
                                            color = BrandOrange,
                                            fontSize = 11.sp
                                        )
                                        if (member.bio.isNotBlank()) {
                                            Text(
                                                text = member.bio,
                                                color = Color.LightGray,
                                                fontSize = 11.sp,
                                                maxLines = 1
                                            )
                                        }
                                    }

                                    // Action Buttons: Chat (Tier restricted) & Like
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        // Chat Button with Tier Lock Check
                                        val isChatUnlocked = currentUser.isVipOrPlatinum()
                                        IconButton(
                                            onClick = { onChat(member) },
                                            modifier = Modifier
                                                .size(38.dp)
                                                .background(
                                                    if (isChatUnlocked) BrandCyan.copy(alpha = 0.15f)
                                                    else Color.Gray.copy(alpha = 0.15f),
                                                    CircleShape
                                                )
                                        ) {
                                            Icon(
                                                imageVector = if (isChatUnlocked) Icons.Default.Chat else Icons.Default.Lock,
                                                contentDescription = "Chat",
                                                tint = if (isChatUnlocked) BrandCyan else Color.Gray,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }

                                        Spacer(modifier = Modifier.width(6.dp))

                                        // Real Like Button
                                        IconButton(
                                            onClick = { onLike(member) },
                                            modifier = Modifier
                                                .size(38.dp)
                                                .background(BrandCoral, CircleShape)
                                        ) {
                                            Icon(
                                                Icons.Default.Favorite,
                                                contentDescription = "Like",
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
            }
        }
    }
}

// -------------------------------------------------------------
// DISCOVER SCREEN CONTENT (CARD VIEW)
// -------------------------------------------------------------
@Composable
fun DiscoverScreenContent(
    profiles: List<UserProfile>,
    selectedCategory: String,
    currentUser: UserProfile,
    onSelectCategory: (String) -> Unit,
    onPass: (UserProfile) -> Unit,
    onSuperStar: (UserProfile) -> Unit,
    onDirectMessage: (UserProfile) -> Unit,
    onLike: (UserProfile) -> Unit
) {
    var currentIndex by remember { mutableIntStateOf(0) }
    val currentProfile = profiles.getOrNull(currentIndex)

    Column(modifier = Modifier.fillMaxSize().padding(12.dp)) {
        // Intent Categories Row
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(CATEGORY_LIST) { cat ->
                val isSelected = selectedCategory == cat.id
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(
                            if (isSelected) Brush.horizontalGradient(listOf(BrandCoral, BrandOrange))
                            else Brush.linearGradient(listOf(BrandCard, BrandCard))
                        )
                        .border(1.dp, if (isSelected) Color.Transparent else BrandBorder, RoundedCornerShape(50))
                        .clickable {
                            onSelectCategory(cat.id)
                            currentIndex = 0
                        }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = cat.label,
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (currentProfile != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(24.dp))
                    .border(1.dp, BrandBorder, RoundedCornerShape(24.dp))
            ) {
                AsyncImage(
                    model = currentProfile.photo,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )

                // Dark Bottom Gradient
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.95f)),
                                startY = 300f
                            )
                        )
                )

                // Info & 4 Action Buttons
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(16.dp)
                ) {
                    Text(
                        text = "🍷 ${currentProfile.activeIntent.replace('_', ' ').uppercase()}",
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .background(BrandCoral, RoundedCornerShape(50))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "${currentProfile.name}, ${currentProfile.age}",
                        color = Color.White,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    if (currentProfile.profession.isNotBlank()) {
                        Text(
                            text = "💼 ${currentProfile.profession} • 🎓 ${currentProfile.education}",
                            color = Color.LightGray,
                            fontSize = 11.sp
                        )
                    }
                    Text(
                        text = currentProfile.bio,
                        color = Color.White.copy(alpha = 0.9f),
                        fontSize = 12.sp,
                        maxLines = 2
                    )
                    val candLat = if (currentProfile.latitude != 0.0) currentProfile.latitude else (CITY_COORDINATES[currentProfile.city]?.first ?: 22.5726)
                    val candLon = if (currentProfile.longitude != 0.0) currentProfile.longitude else (CITY_COORDINATES[currentProfile.city]?.second ?: 88.3639)
                    val realDist = calculateDistanceKm(currentUser.latitude, currentUser.longitude, candLat, candLon)
                    val locationLabel = if (currentProfile.city.equals(currentUser.city, ignoreCase = true)) {
                        "📍 In your city (${currentProfile.city}) • $realDist km away"
                    } else {
                        "📍 ${currentProfile.locationName.ifBlank { currentProfile.city }} • $realDist km away"
                    }
                    Text(
                        text = locationLabel,
                        color = BrandOrange,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    // 4 Action Buttons: Pass, SuperStar, Direct Message, Like
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // 1. Pass (Dislike)
                        IconButton(
                            onClick = {
                                onPass(currentProfile)
                                currentIndex++
                            },
                            modifier = Modifier
                                .size(50.dp)
                                .background(Color.Black.copy(alpha = 0.7f), CircleShape)
                                .border(1.5.dp, Color.Red, CircleShape)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Pass", tint = Color.Red)
                        }

                        // 2. SuperStar
                        IconButton(
                            onClick = {
                                onSuperStar(currentProfile)
                                currentIndex++
                            },
                            modifier = Modifier
                                .size(50.dp)
                                .background(Color.Black.copy(alpha = 0.7f), CircleShape)
                                .border(1.5.dp, BrandGold, CircleShape)
                        ) {
                            Icon(Icons.Default.Star, contentDescription = "SuperStar", tint = BrandGold)
                        }

                        // 3. Direct Message (Tier restricted)
                        IconButton(
                            onClick = {
                                onDirectMessage(currentProfile)
                            },
                            modifier = Modifier
                                .size(50.dp)
                                .background(Color.Black.copy(alpha = 0.7f), CircleShape)
                                .border(
                                    1.5.dp,
                                    if (currentUser.isVipOrPlatinum()) BrandCyan else Color.Gray,
                                    CircleShape
                                )
                        ) {
                            Icon(
                                imageVector = if (currentUser.isVipOrPlatinum()) Icons.Default.Chat else Icons.Default.Lock,
                                contentDescription = "Direct Message",
                                tint = if (currentUser.isVipOrPlatinum()) BrandCyan else Color.Gray
                            )
                        }

                        // 4. Like
                        IconButton(
                            onClick = {
                                onLike(currentProfile)
                                currentIndex++
                            },
                            modifier = Modifier
                                .size(56.dp)
                                .background(
                                    Brush.horizontalGradient(listOf(BrandCoral, BrandOrange)),
                                    CircleShape
                                )
                        ) {
                            Icon(Icons.Default.Favorite, contentDescription = "Like", tint = Color.White)
                        }
                    }
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        Icons.Default.LocalFireDepartment,
                        contentDescription = null,
                        tint = BrandCoral,
                        modifier = Modifier.size(54.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        "No more profiles to discover!",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                    Text(
                        "Try expanding your distance or age filter in Settings, or join an Intent Room.",
                        color = Color.Gray,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = { currentIndex = 0 },
                        colors = ButtonDefaults.buttonColors(containerColor = BrandCoral)
                    ) {
                        Text("Reset Stack")
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------
// LIKES SCREEN CONTENT
// -------------------------------------------------------------
@Composable
fun LikesScreenContent(
    swipes: List<SwipeRecord>,
    db: FirebaseFirestore,
    currentUser: UserProfile,
    onOpenSubscription: () -> Unit,
    onMatchBack: (UserProfile) -> Unit
) {
    val likerProfiles = remember { mutableStateListOf<UserProfile>() }

    LaunchedEffect(swipes) {
        likerProfiles.clear()
        swipes.filter { it.action in listOf("like", "superstar") }.forEach { swipe ->
            db.collection("users").document(swipe.fromUserId).get().addOnSuccessListener { doc ->
                doc.toObject(UserProfile::class.java)?.let { likerProfiles.add(it) }
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Who Liked You", color = BrandCoral, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            if (!currentUser.isPaidSubscriber()) {
                Surface(
                    color = BrandGold.copy(alpha = 0.2f),
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, BrandGold)
                ) {
                    Text(
                        "👑 VIP FEATURE",
                        color = BrandGold,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(12.dp))

        if (!currentUser.isPaidSubscriber()) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 14.dp),
                colors = CardDefaults.cardColors(containerColor = BrandCard),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.5.dp, Brush.horizontalGradient(listOf(BrandGold, BrandCoral)))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("🔒", fontSize = 20.sp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            "Secret Admirers (${likerProfiles.size})",
                            color = BrandGold,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        "Free members cannot see who liked or visited their profile. Upgrade your membership to reveal photos, names, and match back instantly!",
                        color = Color.LightGray,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = onOpenSubscription,
                        colors = ButtonDefaults.buttonColors(containerColor = BrandGold),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Unlock Who Liked You 👑", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }
        }

        if (likerProfiles.isEmpty()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text("No incoming likes yet. Keep your profile active!", color = Color.Gray, fontSize = 13.sp)
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(likerProfiles) { liker ->
                    if (!currentUser.isPaidSubscriber()) {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenSubscription() },
                            colors = CardDefaults.cardColors(containerColor = BrandCard),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, BrandBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(50.dp)
                                        .clip(CircleShape)
                                        .background(BrandDark)
                                        .border(1.dp, BrandGold.copy(alpha = 0.5f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("🔒", fontSize = 22.sp)
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Someone Liked You", color = Color.White, fontWeight = FontWeight.Bold)
                                    Text("Upgrade to reveal profile", color = BrandGold, fontSize = 11.sp)
                                    Text("📍 Near you in ${liker.city}", color = Color.Gray, fontSize = 11.sp)
                                }
                                Button(
                                    onClick = onOpenSubscription,
                                    colors = ButtonDefaults.buttonColors(containerColor = BrandGold.copy(alpha = 0.2f)),
                                    border = BorderStroke(1.dp, BrandGold),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text("Unlock 🔒", color = BrandGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    } else {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = BrandCard)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AsyncImage(
                                    model = liker.photo,
                                    contentDescription = null,
                                    modifier = Modifier.size(50.dp).clip(CircleShape),
                                    contentScale = ContentScale.Crop
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${liker.name}, ${liker.age}", color = Color.White, fontWeight = FontWeight.Bold)
                                    Text("Intent: ${liker.activeIntent.replace('_', ' ')}", color = BrandOrange, fontSize = 11.sp)
                                    Text("📍 ${liker.city}", color = Color.Gray, fontSize = 11.sp)
                                }
                                Button(
                                    onClick = { onMatchBack(liker) },
                                    colors = ButtonDefaults.buttonColors(containerColor = BrandCoral)
                                ) {
                                    Text("Match Back", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------
// CHATS SCREEN CONTENT WITH INBOX BLOCK / UNBLOCK
// -------------------------------------------------------------
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ChatsScreenContent(
    matches: List<MatchItem>,
    currentUserId: String,
    currentUser: UserProfile,
    db: FirebaseFirestore,
    onOpenChat: (UserProfile) -> Unit,
    onToggleBlock: (UserProfile) -> Unit
) {
    val context = LocalContext.current
    val partnerMap = remember { mutableStateMapOf<String, UserProfile>() }
    var selectedActionMatch by remember { mutableStateOf<Pair<MatchItem, UserProfile>?>(null) }
    var selectedProfilePartner by remember { mutableStateOf<UserProfile?>(null) }
    val archivedMatchIds = remember { mutableStateListOf<String>() }

    // Real-time Official System Inbox Messages (Gift Rewards + Level Up Milestones from Firestore)
    val officialSystemMessages = remember { mutableStateListOf<NotificationItem>() }
    var openOfficialThread by remember { mutableStateOf<String?>(null) } // "rewards" or "level_up"

    DisposableEffect(currentUserId) {
        if (currentUserId.isBlank()) return@DisposableEffect onDispose {}
        val reg = db.collection("users").document(currentUserId)
            .collection("notifications")
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .limit(80)
            .addSnapshotListener { snap, _ ->
                if (snap != null) {
                    val parsed = snap.documents.mapNotNull { d ->
                        d.toObject(NotificationItem::class.java)?.let { item ->
                            if (item.id.isBlank()) item.copy(id = d.id) else item
                        }
                    }
                    officialSystemMessages.clear()
                    officialSystemMessages.addAll(parsed)
                }
            }
        onDispose { reg.remove() }
    }

    val rewardInboxMsgs = officialSystemMessages.filter {
        val t = it.type.lowercase()
        t == "gift_reward" || t == "creator_earning" || t == "gift_received"
    }
    val levelUpInboxMsgs = officialSystemMessages.filter {
        it.type.equals("level_up", ignoreCase = true)
    }
    val unreadRewardCount = rewardInboxMsgs.count { !it.isRead }
    val unreadLevelUpCount = levelUpInboxMsgs.count { !it.isRead }

    LaunchedEffect(matches) {
        matches.forEach { match ->
            val pId = match.users.firstOrNull { it != currentUserId }
            if (pId != null && !partnerMap.containsKey(pId)) {
                db.collection("users").document(pId).get().addOnSuccessListener { doc ->
                    doc.toObject(UserProfile::class.java)?.let { partnerMap[pId] = it }
                }
            }
        }
    }

    val visibleMatches = matches.filter { !archivedMatchIds.contains(it.matchId) }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Matches & Inbox", color = BrandCoral, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            if (archivedMatchIds.isNotEmpty()) {
                TextButton(onClick = { archivedMatchIds.clear() }) {
                    Text("Show Archived (${archivedMatchIds.size})", color = BrandGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        Spacer(modifier = Modifier.height(12.dp))

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // 1. Official Clickable Inbox Thread: Gift Rewards & Monetized Earnings (with Gift Thumbnail)
            item(key = "official_inbox_rewards") {
                val latestReward = rewardInboxMsgs.firstOrNull()
                val latestThumb = latestReward?.giftId?.let { giftThumbnailResourceId(it) } ?: 0
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            openOfficialThread = "rewards"
                            rewardInboxMsgs.filter { !it.isRead && it.id.isNotBlank() }.forEach { msg ->
                                db.collection("users").document(currentUserId)
                                    .collection("notifications").document(msg.id)
                                    .update("isRead", true)
                            }
                        },
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1432)),
                    border = BorderStroke(1.dp, BrandGold.copy(alpha = 0.55f)),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Brush.linearGradient(listOf(Color(0xFFFFD700), Color(0xFFFF4081))))
                                .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (latestThumb != 0) {
                                Image(
                                    painter = painterResource(id = latestThumb),
                                    contentDescription = latestReward?.giftName ?: "Gift Reward",
                                    modifier = Modifier.fillMaxSize().padding(3.dp).clip(RoundedCornerShape(10.dp)),
                                    contentScale = ContentScale.Crop
                                )
                            } else {
                                Text("🎁", fontSize = 22.sp)
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    "LiveTogather Rewards",
                                    color = BrandGold,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 14.sp
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Surface(
                                    color = BrandGold.copy(alpha = 0.2f),
                                    shape = RoundedCornerShape(4.dp)
                                ) {
                                    Text(
                                        "OFFICIAL",
                                        color = BrandGold,
                                        fontSize = 8.5.sp,
                                        fontWeight = FontWeight.Black,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                    )
                                }
                            }
                            Text(
                                text = latestReward?.message ?: "All received gifts & wallet credits appear here.",
                                color = Color(0xFFE2E8F0),
                                fontSize = 11.5.sp,
                                maxLines = 1,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                            )
                        }
                        if (unreadRewardCount > 0) {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(Color(0xFFFF2A55))
                                    .padding(horizontal = 7.dp, vertical = 2.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("$unreadRewardCount", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Black)
                            }
                        } else {
                            Text("›", color = BrandGold, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // 2. Official Clickable Inbox Thread: Level Up Milestones
            item(key = "official_inbox_level_up") {
                val latestLvl = levelUpInboxMsgs.firstOrNull()
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            openOfficialThread = "level_up"
                            levelUpInboxMsgs.filter { !it.isRead && it.id.isNotBlank() }.forEach { msg ->
                                db.collection("users").document(currentUserId)
                                    .collection("notifications").document(msg.id)
                                    .update("isRead", true)
                            }
                        },
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF151C36)),
                    border = BorderStroke(1.dp, Color(0xFF38BDF8).copy(alpha = 0.50f)),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Brush.linearGradient(listOf(Color(0xFF38BDF8), Color(0xFF8B5CF6)))),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("⭐", fontSize = 22.sp)
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    "LiveTogather Level Up",
                                    color = Color(0xFF7DD3FC),
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 14.sp
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Surface(
                                    color = Color(0xFF38BDF8).copy(alpha = 0.2f),
                                    shape = RoundedCornerShape(4.dp)
                                ) {
                                    Text(
                                        "SYSTEM",
                                        color = Color(0xFF7DD3FC),
                                        fontSize = 8.5.sp,
                                        fontWeight = FontWeight.Black,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                    )
                                }
                            }
                            Text(
                                text = latestLvl?.message ?: "Wealth & Charm level-up celebrations appear here.",
                                color = Color(0xFFE2E8F0),
                                fontSize = 11.5.sp,
                                maxLines = 1,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                            )
                        }
                        if (unreadLevelUpCount > 0) {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(Color(0xFF38BDF8))
                                    .padding(horizontal = 7.dp, vertical = 2.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("$unreadLevelUpCount", color = Color.Black, fontSize = 10.sp, fontWeight = FontWeight.Black)
                            }
                        } else {
                            Text("›", color = Color(0xFF7DD3FC), fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            if (visibleMatches.isEmpty()) {
                item(key = "empty_matches_hint") {
                    Box(modifier = Modifier.fillMaxWidth().padding(vertical = 28.dp), contentAlignment = Alignment.Center) {
                        Text("No personal chats yet. Like back profiles to start chatting!", color = Color.Gray, fontSize = 12.5.sp)
                    }
                }
            } else {
                items(visibleMatches) { match ->
                    val pId = match.users.firstOrNull { it != currentUserId }
                    val partner = partnerMap[pId]
                    if (partner != null) {
                        val isBlocked = currentUser.blockedUserIds.contains(partner.uid)
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .combinedClickable(
                                    onClick = { onOpenChat(partner) },
                                    onLongClick = { selectedActionMatch = Pair(match, partner) }
                                ),
                            colors = CardDefaults.cardColors(containerColor = BrandCard)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    AsyncImage(
                                        model = partner.photo,
                                        contentDescription = null,
                                        modifier = Modifier
                                            .size(46.dp)
                                            .clip(CircleShape)
                                            .clickable { selectedProfilePartner = partner },
                                        contentScale = ContentScale.Crop
                                    )
                                    if (partner.isUserOnline()) {
                                        Box(
                                            modifier = Modifier
                                                .size(12.dp)
                                                .clip(CircleShape)
                                                .background(Color(0xFF10B981))
                                                .border(1.5.dp, BrandCard, CircleShape)
                                                .align(Alignment.BottomEnd)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            partner.name,
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            modifier = Modifier.clickable { selectedProfilePartner = partner }
                                        )
                                        if (isBlocked) {
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                "[Blocked]",
                                                color = Color.Red,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier
                                                    .background(Color.Red.copy(alpha = 0.2f), RoundedCornerShape(4.dp))
                                                    .padding(horizontal = 4.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = match.lastMessage.ifBlank { "Tap to send a message" },
                                        color = Color.LightGray,
                                        fontSize = 12.sp,
                                        maxLines = 1,
                                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                    )
                                }

                                IconButton(
                                    onClick = { selectedActionMatch = Pair(match, partner) },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(Icons.Default.MoreVert, contentDescription = "Options", tint = Color.LightGray)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Official Clickable System Inbox Thread Dialog (Gift Rewards with Thumbnails & Level-Up Milestones)
    if (openOfficialThread != null) {
        val isRewardsThread = openOfficialThread == "rewards"
        val threadMsgs = if (isRewardsThread) rewardInboxMsgs else levelUpInboxMsgs
        Dialog(onDismissRequest = { openOfficialThread = null }) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.78f),
                colors = CardDefaults.cardColors(containerColor = BrandCard),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, if (isRewardsThread) BrandGold.copy(alpha = 0.55f) else Color(0xFF38BDF8).copy(alpha = 0.55f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isRewardsThread) "🎁 LiveTogather Rewards" else "⭐ LiveTogather Level Up",
                            color = if (isRewardsThread) BrandGold else Color(0xFF7DD3FC),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        TextButton(onClick = { openOfficialThread = null }) {
                            Text("Close", color = BrandCoral, fontWeight = FontWeight.Bold)
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    if (threadMsgs.isEmpty()) {
                        Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                            Text(
                                text = if (isRewardsThread) "No gift reward messages yet." else "No level-up messages yet.",
                                color = Color.Gray,
                                fontSize = 13.sp
                            )
                        }
                    } else {
                        val sdf = remember { java.text.SimpleDateFormat("dd MMM • hh:mm a", java.util.Locale.getDefault()) }
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(threadMsgs, key = { it.id.ifBlank { it.timestamp.toString() } }) { msg ->
                                val thumbRes = if (msg.giftId.isNotBlank()) giftThumbnailResourceId(msg.giftId) else 0
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            if (msg.senderId.isNotBlank() && msg.senderId != "system_livetogather" && msg.senderId != currentUserId) {
                                                db.collection("users").document(msg.senderId).get().addOnSuccessListener { doc ->
                                                    if (doc != null && doc.exists()) {
                                                        openOfficialThread = null
                                                        onOpenChat(parseUserProfileFromDoc(doc).copy(uid = doc.id))
                                                    }
                                                }
                                            } else {
                                                Toast.makeText(context, msg.message, Toast.LENGTH_LONG).show()
                                            }
                                        },
                                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1A142B)),
                                    border = BorderStroke(1.dp, if (isRewardsThread) BrandGold.copy(alpha = 0.35f) else Color(0xFF38BDF8).copy(alpha = 0.35f)),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (thumbRes != 0) {
                                            Image(
                                                painter = painterResource(id = thumbRes),
                                                contentDescription = msg.giftName.ifBlank { "Gift" },
                                                modifier = Modifier
                                                    .size(50.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .border(1.dp, BrandGold.copy(alpha = 0.7f), RoundedCornerShape(10.dp)),
                                                contentScale = ContentScale.Crop
                                            )
                                        } else {
                                            Box(
                                                modifier = Modifier
                                                    .size(46.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(if (isRewardsThread) BrandGold.copy(alpha = 0.18f) else Color(0xFF38BDF8).copy(alpha = 0.18f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(if (isRewardsThread) "🎁" else "⭐", fontSize = 22.sp)
                                            }
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = msg.title.ifBlank { if (isRewardsThread) "🎁 Gift Received!" else "⭐ Level Up!" },
                                                color = if (isRewardsThread) BrandGold else Color(0xFF7DD3FC),
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.sp
                                            )
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = msg.message,
                                                color = Color.White,
                                                fontSize = 12.sp,
                                                lineHeight = 16.sp
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = if (msg.timestamp > 0L) sdf.format(java.util.Date(msg.timestamp)) else "",
                                                color = Color.Gray,
                                                fontSize = 10.sp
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

    // Inbox Action Dialog (Archive, Clear Chat, Delete Conversation, Block, Report)
    if (selectedActionMatch != null) {
        val (selMatch, selPartner) = selectedActionMatch!!
        val isBlocked = currentUser.blockedUserIds.contains(selPartner.uid)

        AlertDialog(
            onDismissRequest = { selectedActionMatch = null },
            containerColor = BrandCard,
            shape = RoundedCornerShape(20.dp),
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AsyncImage(
                        model = selPartner.photo,
                        contentDescription = null,
                        modifier = Modifier.size(32.dp).clip(CircleShape),
                        contentScale = ContentScale.Crop
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(selPartner.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    // Archive Option
                    TextButton(
                        onClick = {
                            archivedMatchIds.add(selMatch.matchId)
                            selectedActionMatch = null
                            Toast.makeText(context, "Chat archived", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text("📁", fontSize = 16.sp)
                            Spacer(modifier = Modifier.width(12.dp))
                            Text("Archive Chat", color = Color.White, fontSize = 14.sp)
                        }
                    }

                    // Clear Chat History Option
                    TextButton(
                        onClick = {
                            db.collection("matches").document(selMatch.matchId).collection("messages").get()
                                .addOnSuccessListener { sn ->
                                    for (d in sn.documents) { d.reference.delete() }
                                    db.collection("matches").document(selMatch.matchId).update("lastMessage", "")
                                    Toast.makeText(context, "Chat history cleared", Toast.LENGTH_SHORT).show()
                                }
                            selectedActionMatch = null
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text("🧹", fontSize = 16.sp)
                            Spacer(modifier = Modifier.width(12.dp))
                            Text("Clear Chat History", color = Color.White, fontSize = 14.sp)
                        }
                    }

                    // Block / Unblock Option
                    TextButton(
                        onClick = {
                            onToggleBlock(selPartner)
                            selectedActionMatch = null
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(if (isBlocked) "✅" else "🚫", fontSize = 16.sp)
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                if (isBlocked) "Unblock User" else "Block User",
                                color = if (isBlocked) BrandGreen else Color(0xFFFF5252),
                                fontSize = 14.sp
                            )
                        }

                        if (selectedProfilePartner != null) {
                            val profile = selectedProfilePartner!!
                            RoomMemberProfileSheet(
                                member = RoomMember(
                                    uid = profile.uid,
                                    userId = profile.userId,
                                    name = profile.name,
                                    photoUrl = profile.photo,
                                    tier = if (profile.isVipOrPlatinum()) "VIP" else "Standard"
                                ),
                                userProfile = profile,
                                currentUser = currentUser,
                                isHost = false,
                                roomId = "",
                                db = db,
                                onDismiss = { selectedProfilePartner = null },
                                onLeaveRoom = { selectedProfilePartner = null },
                                onLike = {
                                    recordSwipe(db, currentUserId, profile.uid, "like")
                                    Toast.makeText(context, "Liked ${profile.name}!", Toast.LENGTH_SHORT).show()
                                },
                                onDirectMessage = {
                                    selectedProfilePartner = null
                                    onOpenChat(profile)
                                },
                                onRequestMessage = {
                                    selectedProfilePartner = null
                                    onOpenChat(profile)
                                },
                                onKickOut = {},
                                onBan = {},
                                onBlock = {
                                    onToggleBlock(profile)
                                    selectedProfilePartner = null
                                },
                                onTagMember = {},
                                showRoomActions = false
                            )
                        }
                    }

                    // Report User Option
                    TextButton(
                        onClick = {
                            val reportData = hashMapOf(
                                "reporterId" to currentUserId,
                                "reporterName" to currentUser.name,
                                "reportedUserId" to selPartner.uid,
                                "reportedUserName" to selPartner.name,
                                "reason" to "Reported from inbox",
                                "timestamp" to System.currentTimeMillis()
                            )
                            db.collection("reports").add(reportData)
                            Toast.makeText(context, "Report submitted. Thank you.", Toast.LENGTH_SHORT).show()
                            selectedActionMatch = null
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text("🚨", fontSize = 16.sp)
                            Spacer(modifier = Modifier.width(12.dp))
                            Text("Report User", color = Color(0xFFFF9100), fontSize = 14.sp)
                        }
                    }

                    HorizontalDivider(color = BrandBorder, thickness = 0.5.dp)

                    // Delete Conversation Option
                    TextButton(
                        onClick = {
                            db.collection("matches").document(selMatch.matchId).collection("messages").get()
                                .addOnSuccessListener { sn ->
                                    for (d in sn.documents) { d.reference.delete() }
                                    db.collection("matches").document(selMatch.matchId).delete()
                                    Toast.makeText(context, "Conversation deleted", Toast.LENGTH_SHORT).show()
                                }
                            selectedActionMatch = null
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text("🗑️", fontSize = 16.sp)
                            Spacer(modifier = Modifier.width(12.dp))
                            Text("Delete Conversation", color = Color.Red, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { selectedActionMatch = null }) {
                    Text("Close", color = Color.Gray)
                }
            }
        )
    }
}

// -------------------------------------------------------------
// MOMENTS SCREEN WITH UPLOAD, LIKES, AND COMMENTS
// -------------------------------------------------------------
@Composable
fun MomentsScreenContent(
    moments: List<MomentItem>,
    currentUserId: String,
    onOpenProfile: (String) -> Unit = {},
    onPostClick: () -> Unit,
    onLikeMoment: (MomentItem) -> Unit,
    onCommentMoment: (MomentItem) -> Unit,
    onEditMoment: (MomentItem) -> Unit = {},
    onDeleteMoment: (MomentItem) -> Unit = {}
) {
    var selectedGallery by remember { mutableStateOf<Pair<List<String>, Int>?>(null) }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
    ) {
        // Full-Screen Edge-to-Edge Bright Lavender-White Header (Zero Black Header!)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFFEDE7FF), Color(0xFFF6F3FF), Color.White)
                    )
                )
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Moments",
                color = Color(0xFF151726),
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Button(
                onClick = onPostClick,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7C3AED)),
                shape = RoundedCornerShape(50),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                modifier = Modifier.height(34.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Post Moment", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }

        HorizontalDivider(color = Color(0xFFF0F1F7), thickness = 1.dp)

        if (moments.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(bottom = 96.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("No moments posted yet. Be the first to share one!", color = Color(0xFF8B90A7), fontSize = 13.5.sp)
            }
        } else {
            val listState = rememberLazyListState()
            LaunchedEffect(moments.size) {
                if (moments.isNotEmpty()) {
                    listState.animateScrollToItem(0)
                }
            }
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 104.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(moments, key = { it.id }) { item ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = Color.White,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, Color(0xFFECEAF5)),
                        shadowElevation = 1.dp
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    AsyncImage(
                                        model = item.userPhoto.ifEmpty { "https://images.unsplash.com/photo-1534528741775-53994a69daeb?auto=format&fit=crop&w=800&q=80" },
                                        contentDescription = "View ${item.userName}'s profile",
                                        modifier = Modifier.size(38.dp).clip(CircleShape)
                                            .clickable { if (item.userId.isNotBlank()) onOpenProfile(item.userId) },
                                        contentScale = ContentScale.Crop
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.clickable {
                                        if (item.userId.isNotBlank()) onOpenProfile(item.userId)
                                    }) {
                                        Text(item.userName, color = Color(0xFF151726), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                        Text(formatRelativeTime(item.timestamp), color = Color(0xFF8B90A7), fontSize = 11.sp)
                                    }
                                }

                                if (item.userId == currentUserId) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(
                                            onClick = { onEditMoment(item) },
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(
                                                Icons.Default.Edit,
                                                contentDescription = "Edit Post",
                                                tint = Color(0xFF7C3AED),
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(2.dp))
                                        IconButton(
                                            onClick = { onDeleteMoment(item) },
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(
                                                Icons.Default.Delete,
                                                contentDescription = "Delete Post",
                                                tint = Color(0xFFDC2626),
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))
                            Text(item.caption, color = Color(0xFF262A3E), fontSize = 13.5.sp, lineHeight = 19.sp)
                            Spacer(modifier = Modifier.height(8.dp))

                            val displayPhotos = if (item.mediaUrls.isNotEmpty()) item.mediaUrls
                                else if (item.mediaUrl.isNotBlank()) listOf(item.mediaUrl)
                                else emptyList()

                            if (displayPhotos.size == 1) {
                                MomentMediaThumbnail(
                                    url = displayPhotos.first(),
                                    modifier = Modifier.fillMaxWidth().height(200.dp).clip(RoundedCornerShape(12.dp)),
                                    onClick = { selectedGallery = displayPhotos to 0 }
                                )
                            } else if (displayPhotos.size > 1) {
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(200.dp)
                                ) {
                                    itemsIndexed(displayPhotos) { index, mediaUrl ->
                                        MomentMediaThumbnail(
                                            url = mediaUrl,
                                            modifier = Modifier.fillParentMaxWidth(0.82f).fillMaxHeight().clip(RoundedCornerShape(12.dp)),
                                            onClick = { selectedGallery = displayPhotos to index }
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                val isLikedByMe = item.likedByUsers.contains(currentUserId)
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.clickable { onLikeMoment(item) }
                                ) {
                                    Icon(
                                        imageVector = if (isLikedByMe) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                        contentDescription = "Like",
                                        tint = if (isLikedByMe) Color(0xFFFF3B6B) else Color(0xFF8B90A7),
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("${item.likes}", color = Color(0xFF474C66), fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                                }

                                Spacer(modifier = Modifier.width(20.dp))

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.clickable { onCommentMoment(item) }
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ChatBubble,
                                        contentDescription = "Comment",
                                        tint = Color(0xFF8B90A7),
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("${item.commentCount}", color = Color(0xFF474C66), fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    selectedGallery?.let { (mediaUrls, initialPage) ->
        MomentGalleryViewer(
            mediaUrls = mediaUrls,
            initialPage = initialPage,
            onDismiss = { selectedGallery = null }
        )
    }
}

private fun isMomentVideo(url: String): Boolean {
    val path = Uri.parse(url).lastPathSegment.orEmpty().substringBefore('?')
    return listOf(".mp4", ".mov", ".webm", ".mkv", ".3gp")
        .any { path.endsWith(it, ignoreCase = true) }
}

@Composable
private fun MomentMediaThumbnail(url: String, modifier: Modifier = Modifier, onClick: (() -> Unit)? = null) {
    val mediaModifier = if (onClick != null) modifier.clickable(onClick = onClick) else modifier
    Box(modifier = mediaModifier, contentAlignment = Alignment.Center) {
        if (isMomentVideo(url)) {
            Box(Modifier.fillMaxSize().background(Color(0xFF17131A)))
            Icon(Icons.Default.PlayArrow, contentDescription = "Play video", tint = Color.White, modifier = Modifier.size(52.dp))
            Text(
                "VIDEO",
                color = Color.White,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.BottomStart).padding(10.dp)
            )
        } else {
            AsyncImage(
                model = url,
                contentDescription = "Open moment photo",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        }
    }
}

@Composable
private fun MomentGalleryViewer(mediaUrls: List<String>, initialPage: Int, onDismiss: () -> Unit) {
    val pagerState = rememberPagerState(initialPage = initialPage, pageCount = { mediaUrls.size })
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(Modifier.fillMaxSize().background(Color.Black)) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize(),
                key = { mediaUrls[it] }
            ) { page ->
                val url = mediaUrls[page]
                if (isMomentVideo(url)) {
                    if (page == pagerState.currentPage) {
                        AndroidView(
                            modifier = Modifier.fillMaxSize(),
                            factory = { viewContext ->
                                VideoView(viewContext).apply {
                                    setVideoURI(Uri.parse(url))
                                    val controller = MediaController(viewContext)
                                    controller.setAnchorView(this)
                                    setMediaController(controller)
                                    setOnPreparedListener { it.start() }
                                    setOnCompletionListener { start() }
                                }
                            },
                            onRelease = { it.stopPlayback() }
                        )
                    } else {
                        Box(Modifier.fillMaxSize().background(Color.Black))
                    }
                } else {
                    AsyncImage(
                        model = url,
                        contentDescription = "Moment media ${page + 1}",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Fit
                    )
                }
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.align(Alignment.TopEnd).padding(16.dp)
                    .background(Color.Black.copy(alpha = 0.6f), CircleShape)
            ) {
                Icon(Icons.Default.Close, contentDescription = "Close gallery", tint = Color.White)
            }
            Text(
                "${pagerState.currentPage + 1} / ${mediaUrls.size}",
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 24.dp)
                    .background(Color.Black.copy(alpha = 0.65f), RoundedCornerShape(16.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            )
        }
    }
}

// -------------------------------------------------------------
// PROFILE SCREEN CONTENT
// -------------------------------------------------------------
@Composable
fun ProfileScreenContent(
    currentUser: UserProfile,
    userMoments: List<MomentItem>,
    db: FirebaseFirestore,
    currentUserId: String,
    onNavigateToMoments: () -> Unit = {},
    onOpenUserChat: (UserProfile) -> Unit = {},
    onUpdateProfile: (UserProfile) -> Unit,
    onSelectPlan: (SubscriptionPlanItem) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenLocationSetup: () -> Unit = {},
    onLogout: () -> Unit,
    onDeleteAccount: () -> Unit,
    onShareMomentClick: () -> Unit = {},
    onEditMoment: (MomentItem) -> Unit = {},
    onDeleteMoment: (MomentItem) -> Unit = {},
    onOpenPrivacyPolicy: () -> Unit = {}
) {
    var showSocialConnectionsDialog by remember { mutableStateOf(false) }
    val activeIntimacyBonds = remember { mutableStateListOf<IntimacyBond>() }
    var showIntimacyRequestsModal by remember { mutableStateOf(false) }
    var selectedBondForDetails by remember { mutableStateOf<IntimacyBond?>(null) }
    var showAvatarClickOptions by remember { mutableStateOf(false) }
    var pendingIntimacyIncomingCount by remember { mutableIntStateOf(0) }
    val profileVisitorsList = remember { mutableStateListOf<Map<String, Any>>() }
    val receivedGiftsList = remember { mutableStateListOf<Map<String, Any>>() }
    var showVisitorsModal by remember { mutableStateOf(false) }
    var showReceivedGiftsModal by remember { mutableStateOf(false) }
    var showPaymentHelplineFromProfile by remember { mutableStateOf(false) }
    LaunchedEffect(currentUser.uid) {
        if (currentUser.uid.isNotBlank()) {
            db.collection("users").document(currentUser.uid)
                .collection("profile_visitors")
                .orderBy("visitedAt", Query.Direction.DESCENDING)
                .limit(50)
                .addSnapshotListener { snap, _ ->
                    if (snap != null) {
                        profileVisitorsList.clear()
                        profileVisitorsList.addAll(snap.documents.mapNotNull { it.data })
                    }
                }

            db.collection("users").document(currentUser.uid)
                .collection("received_gifts")
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .limit(100)
                .addSnapshotListener { snap, _ ->
                    if (snap != null) {
                        receivedGiftsList.clear()
                        receivedGiftsList.addAll(snap.documents.mapNotNull { it.data })
                    }
                }

            db.collection("intimacy_requests")
                .whereEqualTo("recipientUid", currentUser.uid)
                .whereEqualTo("status", "pending")
                .addSnapshotListener { snap, _ ->
                    pendingIntimacyIncomingCount = snap?.size() ?: 0
                }

            db.collection("intimacy_bonds")
                .whereEqualTo("status", "active")
                .addSnapshotListener { snapshot, _ ->
                    if (snapshot != null) {
                        val rawList = snapshot.documents.mapNotNull { it.toObject(IntimacyBond::class.java) }
                            .filter { it.user1Id == currentUser.uid || it.user2Id == currentUser.uid }
                        val grouped = rawList.groupBy { listOf(it.user1Id, it.user2Id).sorted().joinToString("_") }
                        val deduped = mutableListOf<IntimacyBond>()
                        for ((_, bonds) in grouped) {
                            if (bonds.size > 1) {
                                val newest = bonds.maxByOrNull { it.createdAt } ?: bonds.first()
                                deduped.add(newest)
                                bonds.filter { it.bondId != newest.bondId }.forEach { stale ->
                                    db.collection("intimacy_bonds").document(stale.bondId).delete()
                                }
                            } else {
                                deduped.add(bonds.first())
                            }
                        }
                        activeIntimacyBonds.clear()
                        activeIntimacyBonds.addAll(deduped)
                    }
                }
        }
    }
    val activeCoupleBond = activeIntimacyBonds.firstOrNull { it.bondType.equals("couple", ignoreCase = true) || it.bondType.equals("love", ignoreCase = true) || it.bondType.equals("proposal", ignoreCase = true) || it.bondType.equals("soulmate", ignoreCase = true) } ?: activeIntimacyBonds.firstOrNull()
    var selectedPartnerProfile by remember { mutableStateOf<UserProfile?>(null) }
    var socialConnectionsInitialTab by remember { mutableIntStateOf(0) }
    var isEditing by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }

    var name by remember(currentUser) { mutableStateOf(currentUser.name) }
    var age by remember(currentUser) { mutableStateOf(currentUser.age.toString()) }
    var city by remember(currentUser) { mutableStateOf(currentUser.city) }
    var hobbies by remember(currentUser) { mutableStateOf(currentUser.hobbies) }
    var bio by remember(currentUser) { mutableStateOf(currentUser.bio) }
    var profession by remember(currentUser) { mutableStateOf(currentUser.profession) }
    var education by remember(currentUser) { mutableStateOf(currentUser.education) }
    var photoUrl by remember(currentUser) { mutableStateOf(currentUser.photo) }
    var gender by remember(currentUser) { mutableStateOf(currentUser.gender) }
    var interestedIn by remember(currentUser) { mutableStateOf(currentUser.interestedIn) }
    val normalizedGender = gender.trim().lowercase()
    val isFemale = normalizedGender in listOf("woman", "women", "female")
    val isMale = normalizedGender in listOf("man", "men", "male")

    var showDeleteConfirmDialog by remember { mutableStateOf(false) }
    var showSubscriptionModal by remember { mutableStateOf(false) }
    var showCoinStoreModal by remember { mutableStateOf(false) }
    var showVipStatusDialog by remember { mutableStateOf(false) }
    var showSetPasswordDialog by remember { mutableStateOf(false) }
    var showHelpDeskModal by remember { mutableStateOf(false) }
    var showAdminDashboardModal by remember { mutableStateOf(false) }
    var helpDeskPrefilledPackage by remember { mutableStateOf<CoinPackageItem?>(null) }
    var isUploadingPhoto by remember { mutableStateOf(false) }
    var showLuxuryStoreModal by remember { mutableStateOf(false) }
    var showLuxuryAvatarModal by remember { mutableStateOf(false) }
    var showIntimacyRingPickerModal by remember { mutableStateOf(false) }
    var showVoiceVerificationModal by remember { mutableStateOf(false) }
    var showSelfieVerificationModal by remember { mutableStateOf(false) }
    var showVipCenterModal by remember { mutableStateOf(false) }
    var showMonthlyCardModal by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    val isKeyboardOpen = WindowInsets.isImeVisible
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            isUploadingPhoto = true
            coroutineScope.launch(Dispatchers.IO) {
                try {
                    // 1. Immediately compress & convert to Cloud Firestore Data URI (Base64 JPEG, ~18KB)
                    val firestoreDataUri = ImageUploadManager.convertImageToFirestoreDataUri(context, uri)
                    if (!firestoreDataUri.isNullOrBlank()) {
                        withContext(Dispatchers.Main) {
                            photoUrl = firestoreDataUri
                            val updatedProfile = currentUser.copy(uid = currentUserId, photo = firestoreDataUri)
                            onUpdateProfile(updatedProfile)
                            Toast.makeText(context, "Profile picture updated! 📸", Toast.LENGTH_SHORT).show()
                        }

                        // Persist directly to Cloud Firestore document
                        db.collection("users").document(currentUserId)
                            .set(mapOf("photo" to firestoreDataUri), SetOptions.merge())
                    } else {
                        withContext(Dispatchers.Main) {
                            Toast.makeText(context, "Could not process image. Please try another.", Toast.LENGTH_SHORT).show()
                        }
                    }
                } catch (e: Throwable) {
                    Log.e("Profile", "Image processing failed: ${e.message}", e)
                    withContext(Dispatchers.Main) {
                        Toast.makeText(context, "Failed to load image: ${e.message}", Toast.LENGTH_SHORT).show()
                    }
                } finally {
                    withContext(Dispatchers.Main) {
                        isUploadingPhoto = false
                    }
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BrandDark)
    ) {
        // 1. Dynamic Full-Screen Profile Background (Default: Fixed Golden Home BG; Equipped: 2.5s Auto-Sliding Carousel + Manual)
        var showChangeProfileBgDialog by remember { mutableStateOf(false) }
        val activeProfileBgs = remember(
            currentUser.profileBackgroundIds,
            currentUser.ownedProfileBackgrounds,
            currentUser.getVipLevel(),
            currentUser.personalBackgroundUrls,
            currentUser.personalBackgroundUnlockedUntil
        ) {
            resolveActiveProfileBackgroundIds(currentUser)
        }
        var profileBgIndex by remember(currentUser.uid, activeProfileBgs.size) { mutableIntStateOf(0) }
        val safeProfileBgIndex = if (activeProfileBgs.isEmpty()) 0 else ((profileBgIndex % activeProfileBgs.size) + activeProfileBgs.size) % activeProfileBgs.size

        ProfileDynamicBackgroundLayer(
            user = currentUser,
            currentIndex = safeProfileBgIndex,
            onIndexChange = { profileBgIndex = it },
            modifier = Modifier.fillMaxSize()
        )

        // Small Pencil "Change Background" Pill + Manual Carousel Controls (◀ 1/4 ▶)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .align(Alignment.TopStart)
                .statusBarsPadding()
                .padding(start = 16.dp, top = 46.dp)
                .zIndex(30f)
        ) {
            Surface(
                color = Color.Black.copy(alpha = 0.52f),
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, Color(0xFFFBBF24).copy(alpha = 0.75f)),
                shadowElevation = 4.dp,
                modifier = Modifier.clickable { showChangeProfileBgDialog = true }
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                ) {
                    Icon(Icons.Default.Edit, contentDescription = "Change Background", tint = Color(0xFFFBBF24), modifier = Modifier.size(12.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Change Background", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }

            if (activeProfileBgs.size > 1) {
                Surface(
                    color = Color.Black.copy(alpha = 0.52f),
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, Color(0xFFFBBF24).copy(alpha = 0.55f)),
                    shadowElevation = 4.dp
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(20.dp)
                                .clip(CircleShape)
                                .clickable {
                                    profileBgIndex = (safeProfileBgIndex - 1 + activeProfileBgs.size) % activeProfileBgs.size
                                }
                        ) {
                            Text("◀", color = Color(0xFFFBBF24), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        }
                        Text(
                            text = "${safeProfileBgIndex + 1}/${activeProfileBgs.size}",
                            color = Color.White,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(20.dp)
                                .clip(CircleShape)
                                .clickable {
                                    profileBgIndex = (safeProfileBgIndex + 1) % activeProfileBgs.size
                                }
                        ) {
                            Text("▶", color = Color(0xFFFBBF24), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        if (showChangeProfileBgDialog) {
            ChangeProfileBackgroundDialog(
                currentUser = currentUser,
                db = db,
                onUpdateUser = onUpdateProfile,
                onOpenVipCenter = { showVipCenterModal = true },
                onDismiss = { showChangeProfileBgDialog = false }
            )
        }

        // Live animated luxury frame: edge-to-edge, sits BEHIND all profile content
        // so every button / avatar / badge stays visible on top of it.
        if (currentUser.hasActiveProfileBorderFrame()) {
            LuxuryProfileBorderOverlay(
                frameId = currentUser.getEffectiveProfileBorderFrame(),
                modifier = Modifier.fillMaxSize()
            )
        }
        val mainProfileVipSlimRes = getVipSlimBorderDrawable(currentUser.getVipLevel().let { if (it in 1..5) it else 3 })
        if (mainProfileVipSlimRes != 0) {
            Image(
                painter = painterResource(id = mainProfileVipSlimRes),
                contentDescription = "VIP Slim Border",
                modifier = Modifier.fillMaxSize().zIndex(15f),
                contentScale = ContentScale.FillBounds
            )
        }

        // Fixed 3D Transparent Status & Wallet Bar (Sits on top of the border line at zIndex 30f)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .zIndex(30f),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = Color.Black.copy(alpha = 0.45f),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                shadowElevation = 4.dp
            ) {
                Text(
                    text = " @${(name.ifBlank { "member" }).lowercase().replace(" ", "_")} ",
                    color = Color.White,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Shimmering Compact 3D Diamonds Wallet Pill
                Surface(
                    color = Color.Black.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, Color(0xFFC084FC).copy(alpha = 0.6f)),
                    shadowElevation = 4.dp,
                    modifier = Modifier.clickable { showCoinStoreModal = true }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("💎", fontSize = 12.sp)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = formatCompactDiamonds(currentUser.diamonds),
                            color = Color(0xFFE9D5FF),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text("+", color = Color(0xFFC084FC), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }

                // Compact Coins Wallet Pill
                Surface(
                    color = Color.Black.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, Color(0xFFFFD700).copy(alpha = 0.6f)),
                    shadowElevation = 4.dp,
                    modifier = Modifier.clickable { showCoinStoreModal = true }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("🪙", fontSize = 12.sp)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = formatCompactDiamonds(currentUser.coins),
                            color = Color(0xFFFFD700),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                // Payment Helpline Quick Button (Easy 1-Tap Access)
                Surface(
                    color = Color(0xFF0E2A38).copy(alpha = 0.85f),
                    shape = CircleShape,
                    border = BorderStroke(1.dp, Color(0xFF22D3EE).copy(alpha = 0.7f)),
                    shadowElevation = 4.dp,
                    modifier = Modifier.size(34.dp).clickable { showPaymentHelplineFromProfile = true }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.SupportAgent, contentDescription = "Payment Help", tint = Color(0xFF22D3EE), modifier = Modifier.size(18.dp))
                    }
                }

                // Settings Button (3D Transparent)
                Surface(
                    color = Color.Black.copy(alpha = 0.45f),
                    shape = CircleShape,
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.3f)),
                    shadowElevation = 4.dp,
                    modifier = Modifier.size(34.dp).clickable { onOpenSettings() }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Settings, contentDescription = "Settings", tint = Color.White, modifier = Modifier.size(17.dp))
                    }
                }
            }
        }

        val profileScreenHeightDp = androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp
        if (showPaymentHelplineFromProfile) {
            PaymentHelplineChatDialog(
                currentUser = currentUser,
                db = db,
                onDismiss = { showPaymentHelplineFromProfile = false }
            )
        }
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .imePadding(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 48.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {

            // 1.5 SHEET RESTING POSITION: transparent spacer so the glowing white glass sheet opens at ~50% of the screen,
            // keeping the full fixed background character visible above. Dragging up slides smoothly over the backdrop.
            item {
                Spacer(modifier = Modifier.height((profileScreenHeightDp * 0.43f).dp))
            }

            // 2. SOULMATE / COUPLE DUAL-AVATAR HEADER & VOICE INTRO (MATCHING REFERENCE IMAGES)
            item {
                val hasSoulmate = currentUser.bestFriends.isNotEmpty()
                val partnerUid = currentUser.bestFriends.firstOrNull() ?: ""
                val isVoiceVerified = currentUser.voiceVerificationStatus == "verified" || currentUser.voiceIntroUrl.isNotBlank()
                val vipLvl = currentUser.getVipLevel()
                val vipCoverRes = getVipMobileBackgroundDrawable(if (vipLvl in 1..5) vipLvl else 3)
                Surface(
                    color = Color.Transparent,
                    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp, bottomStart = 22.dp, bottomEnd = 22.dp),
                    shadowElevation = 0.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(modifier = Modifier.fillMaxWidth().heightIn(min = 300.dp)) {
                        // Glowing semi-transparent white frosted glass sliding sheet (matches reference screenshots)
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp, bottomStart = 22.dp, bottomEnd = 22.dp))
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            Color.White.copy(alpha = 0.80f),
                                            Color.White.copy(alpha = 0.70f),
                                            Color.White.copy(alpha = 0.74f)
                                        )
                                    )
                                )
                                .border(
                                    1.4.dp,
                                    Color.White.copy(alpha = 0.92f),
                                    RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp, bottomStart = 22.dp, bottomEnd = 22.dp)
                                )
                        )
                        // Subtle top drag handle pill
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 8.dp)
                                .width(44.dp)
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(Color(0xFF94A3B8).copy(alpha = 0.65f))
                        )

                        // Content inside the card
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            // A. Top chips on cover (Voice Verification & Wealth Badge)
                            val effWealthLvl = currentUser.getEffectiveWealthLevel()
                            val wealthTier = currentUser.getWealthTierInfo()

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                var isPlayingTopVoice by remember { mutableStateOf(false) }
                                var topVoicePlayer by remember { mutableStateOf<android.media.MediaPlayer?>(null) }
                                DisposableEffect(Unit) {
                                    onDispose {
                                        try { topVoicePlayer?.release() } catch (_: Exception) {}
                                        topVoicePlayer = null
                                    }
                                }
                                val voicePrivBadge = when (currentUser.voicePrivacy) {
                                    "only_me" -> "🔒"
                                    "friends" -> "👥"
                                    else -> "🌐"
                                }
                                Surface(
                                    color = if (isVoiceVerified) Color(0xFF1E1033).copy(alpha = 0.9f) else Color(0xFF2A0D10).copy(alpha = 0.9f),
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, if (isVoiceVerified) Color(0xFFD8B4FE) else Color(0xFFFECACA)),
                                    modifier = Modifier.clickable { showVoiceVerificationModal = true }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(20.dp)
                                                .clip(CircleShape)
                                                .background(if (isVoiceVerified) Color(0xFF7E22CE) else Color(0xFFEF4444))
                                                .clickable {
                                                    if (!isVoiceVerified || !currentUser.voiceIntroUrl.startsWith("http", true)) {
                                                        showVoiceVerificationModal = true
                                                    } else if (isPlayingTopVoice) {
                                                        try { topVoicePlayer?.stop(); topVoicePlayer?.release() } catch (_: Exception) {}
                                                        topVoicePlayer = null
                                                        isPlayingTopVoice = false
                                                    } else {
                                                        try {
                                                            topVoicePlayer?.release()
                                                            topVoicePlayer = android.media.MediaPlayer().apply {
                                                                setDataSource(currentUser.voiceIntroUrl)
                                                                setOnPreparedListener { it.start(); isPlayingTopVoice = true }
                                                                setOnCompletionListener { isPlayingTopVoice = false; try { release() } catch (_: Exception) {}; topVoicePlayer = null }
                                                                setOnErrorListener { _, _, _ -> isPlayingTopVoice = false; true }
                                                                prepareAsync()
                                                            }
                                                        } catch (_: Exception) {
                                                            isPlayingTopVoice = false
                                                        }
                                                    }
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                if (isPlayingTopVoice) "⏹" else if (isVoiceVerified) "▶" else "🎙️",
                                                fontSize = 9.sp,
                                                color = Color.White
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = if (isVoiceVerified) "Verified Voice $voicePrivBadge" else "Voice Verification",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isVoiceVerified) Color(0xFFE9D5FF) else Color(0xFFFCA5A5)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(text = if (isVoiceVerified) "🌐" else "🔒", fontSize = 9.sp)
                                    }
                                }

                                Surface(
                                    color = Color(0xFF1E1728).copy(alpha = 0.9f),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(0.8.dp, Color(0xFFFDE68A))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(wealthTier.badgeIcon, fontSize = 11.sp)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("${wealthTier.tierName} • Lv.$effWealthLvl", fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFFFFD700))
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            // B. Center Avatar / Dual Couple Avatar Header
                            if (activeCoupleBond != null) {
                                val isU1 = activeCoupleBond.user1Id == currentUser.uid
                                val pUid = if (isU1) activeCoupleBond.user2Id else activeCoupleBond.user1Id
                                val pName = if (isU1) activeCoupleBond.user2Name else activeCoupleBond.user1Name
                                val pPhoto = if (isU1) activeCoupleBond.user2Photo else activeCoupleBond.user1Photo
                                val cLevel = activeCoupleBond.intimacyLevel

                                var partnerActiveFrame by remember { mutableStateOf("") }
                                var partnerVipLevel by remember { mutableIntStateOf(0) }
                                LaunchedEffect(pUid) {
                                    if (pUid.isNotBlank()) {
                                        db.collection("users").document(pUid).addSnapshotListener { snap, _ ->
                                            if (snap != null && snap.exists()) {
                                                partnerActiveFrame = snap.getString("activeFrame") ?: ""
                                                val pWealth = snap.getLong("wealthLevel")?.toInt() ?: 0
                                                val pPlan = snap.getString("plan") ?: ""
                                                partnerVipLevel = when {
                                                    pPlan.contains("VIP 4", true) -> 4
                                                    pPlan.contains("VIP 3", true) -> 3
                                                    pPlan.contains("VIP 2", true) -> 2
                                                    pPlan.contains("VIP 1", true) -> 1
                                                    else -> if (pWealth >= 50) 1 else 0
                                                }
                                            }
                                        }
                                    }
                                }

                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    // Connected Couple Avatars with Seamless 3D Rotating Video Ring Overlay
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 4.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        // Both profiles placed with ample spacing for frames & floating 3D Ring
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center
                                        ) {
                                            // Left: Current User with equipped FlowingAvatarFrame
                                            FlowingAvatarFrame(
                                                photoUrl = photoUrl.ifEmpty { "https://images.unsplash.com/photo-1534528741775-53994a69daeb?auto=format&fit=crop&w=800&q=80" },
                                                frameId = currentUser.activeFrame,
                                                avatarSize = 58.dp,
                                                frameSize = 118.dp,
                                                vipLevel = currentUser.getVipLevel(),
                                                showMicEffect = false,
                                                onClick = { showAvatarClickOptions = true }
                                            )

                                            // Tight, intimate connection between lovers
                                            Spacer(modifier = Modifier.width(20.dp))

                                            // Right: Partner with their real active avatar frame and VIP tier
                                            FlowingAvatarFrame(
                                                photoUrl = (pPhoto.ifBlank { "https://images.unsplash.com/photo-1517841905240-472988babdf9?auto=format&fit=crop&w=800&q=80" } as String),
                                                frameId = partnerActiveFrame,
                                                avatarSize = 58.dp,
                                                frameSize = 118.dp,
                                                vipLevel = partnerVipLevel,
                                                showMicEffect = false,
                                                onClick = {
                                                    db.collection("users").document(pUid).get().addOnSuccessListener { d ->
                                                        if (d.exists()) onOpenUserChat(parseUserProfileFromDoc(d).copy(uid = d.id))
                                                    }
                                                }
                                            )
                                        }

                                        val isCoupleBond = activeCoupleBond.bondType.equals("couple", ignoreCase = true) || activeCoupleBond.bondType.equals("love", ignoreCase = true) || activeCoupleBond.bondType.equals("proposal", ignoreCase = true)
                                        if (isCoupleBond) {
                                            // Exact Sent Proposal Ring / Couple Emblem Attachment Bridge
                                            IntimacyRingAttachmentBridge(
                                                activeRingId = activeCoupleBond.activeMicLinkId,
                                                modifier = Modifier.align(Alignment.Center).zIndex(50f),
                                                onClick = { showIntimacyRingPickerModal = true }
                                            )
                                        } else {
                                            // Bestie / Cyber Bond: Show exact sent Mic Link emblem (e.g. Twin Besties Crystal / Cyberpunk Plasma Reactor)
                                            val bestieLinkId = activeCoupleBond.activeMicLinkId.ifBlank {
                                                if (activeCoupleBond.bondType.equals("cyber", ignoreCase = true)) "mic_link_cyberpunk_reactor"
                                                else "mic_link_twin_besties"
                                            }
                                            val bestieThumbRes = getProposalRingThumbRes(bestieLinkId)
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.Center)
                                                    .zIndex(50f)
                                                    .size(48.dp)
                                                    .clip(CircleShape)
                                                    .background(Color(0xFF1E2235).copy(alpha = 0.92f))
                                                    .border(1.5.dp, Color(0xFF00E5FF), CircleShape)
                                                    .clickable { showIntimacyRingPickerModal = true },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Image(
                                                    painter = painterResource(id = bestieThumbRes),
                                                    contentDescription = "Active Mic Link",
                                                    modifier = Modifier.fillMaxSize().padding(3.dp).clip(CircleShape),
                                                    contentScale = ContentScale.Fit
                                                )
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(4.dp))
                                    val isCoupleBondForText = activeCoupleBond.bondType.equals("couple", ignoreCase = true) || activeCoupleBond.bondType.equals("love", ignoreCase = true) || activeCoupleBond.bondType.equals("proposal", ignoreCase = true)
                                    if (isCoupleBondForText) {
                                        Surface(
                                            color = Color(0xFF141122).copy(alpha = 0.85f),
                                            shape = RoundedCornerShape(12.dp),
                                            border = BorderStroke(0.8.dp, Color(0xFFFFD700).copy(alpha = 0.6f))
                                        ) {
                                            Text(
                                                text = "❤️ ${currentUser.name} & $pName ❤️",
                                                color = Color(0xFFFFD700),
                                                fontSize = 14.5.sp,
                                                fontWeight = FontWeight.Black,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                            )
                                        }
                                        Text(
                                            text = "💍 Royal Couple • Lv.$cLevel",
                                            color = Color(0xFFFF4081),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    } else {
                                        Text(
                                            text = "⭐ ${currentUser.name} & $pName ⭐",
                                            color = Color(0xFF00E5FF),
                                            fontSize = 14.5.sp,
                                            fontWeight = FontWeight.Black
                                        )
                                        Text(
                                            text = "🤝 Bestie • Lv.$cLevel",
                                            color = Color(0xFF00E676),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            } else {
                                // Single User Profile Header (Clean, Centered, Zero Dummy Data)
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    FlowingAvatarFrame(
                                        photoUrl = photoUrl.ifEmpty { "https://images.unsplash.com/photo-1534528741775-53994a69daeb?auto=format&fit=crop&w=800&q=80" },
                                        frameId = currentUser.activeFrame,
                                        avatarSize = 70.dp,
                                        frameSize = 140.dp,
                                        vipLevel = currentUser.getVipLevel(),
                                        showMicEffect = false,
                                        onClick = { showAvatarClickOptions = true }
                                    )
                                    if (currentUser.activeCrown.isNotBlank()) {
                                        val hasFrame = currentUser.activeFrame.isNotBlank()
                                        OverheadCrownBadge(
                                            crownId = currentUser.activeCrown,
                                            crownSize = if (hasFrame) 46.dp else 38.dp,
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .offset(
                                                    x = if (hasFrame) 16.dp else 8.dp,
                                                    y = if (hasFrame) (-22).dp else (-14).dp
                                                )
                                                .graphicsLayer(rotationZ = 14f)
                                        )
                                    }
                                    if (isUploadingPhoto) {
                                        Box(
                                            modifier = Modifier
                                                .size(70.dp)
                                                .clip(CircleShape)
                                                .background(Color.Black.copy(alpha = 0.55f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            CircularProgressIndicator(
                                                color = Color(0xFF7E22CE),
                                                modifier = Modifier.size(26.dp),
                                                strokeWidth = 2.dp
                                            )
                                        }
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(14.dp))

                            // C. USER IDENTITY, BADGES & COUNTERS
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                // User Name, Gender/Age, ID & Intimacy/Love Zone Box
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Surface(
                                                color = Color(0xFF141122).copy(alpha = 0.88f),
                                                shape = RoundedCornerShape(10.dp),
                                                border = BorderStroke(0.8.dp, if (vipLvl > 0) Color(0xFFFFD700).copy(alpha = 0.6f) else Color.White.copy(alpha = 0.25f))
                                            ) {
                                                Text(
                                                    text = name,
                                                    color = if (vipLvl > 0) Color(0xFFFFD700) else Color.White,
                                                    fontSize = 17.sp,
                                                    fontWeight = FontWeight.Black,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Surface(
                                                color = when {
                                                    isFemale -> Color(0xFFFCE7F3)
                                                    isMale -> Color(0xFFE0F2FE)
                                                    else -> Color(0xFFE5E7EB)
                                                },
                                                shape = RoundedCornerShape(12.dp)
                                            ) {
                                                Text(
                                                    text = "${when {
                                                        isFemale -> "♀ "
                                                        isMale -> "♂ "
                                                        else -> ""
                                                    }}$age",
                                                    color = when {
                                                        isFemale -> Color(0xFFDB2777)
                                                        isMale -> Color(0xFF0284C7)
                                                        else -> Color(0xFF374151)
                                                    },
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }

                                        Spacer(modifier = Modifier.height(4.dp))

                                        // 8-digit User ID Chip with Click-to-Copy
                                        val displayProfileUserId = remember(currentUser.userId, currentUser.uid) {
                                            val uidVal = currentUser.uid.ifBlank { currentUserId }
                                            if (currentUser.userId.isNotBlank() && currentUser.userId.length == 8 && currentUser.userId.all { it.isDigit() }) {
                                                currentUser.userId
                                            } else {
                                                (10000000 + kotlin.math.abs(uidVal.hashCode()) % 90000000).toString()
                                            }
                                        }

                                        Surface(
                                            color = Color(0xFF1E1728).copy(alpha = 0.85f),
                                            shape = RoundedCornerShape(8.dp),
                                            border = BorderStroke(0.8.dp, Color(0xFF4C3666)),
                                            modifier = Modifier.clickable {
                                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                                                val clip = android.content.ClipData.newPlainText("User ID", displayProfileUserId)
                                                clipboard.setPrimaryClip(clip)
                                                Toast.makeText(context, "User ID $displayProfileUserId copied! 📋", Toast.LENGTH_SHORT).show()
                                            }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text("ID: $displayProfileUserId", color = Color.White.copy(alpha = 0.85f), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Icon(Icons.Default.ContentCopy, contentDescription = "Copy", tint = Color(0xFFFFD700), modifier = Modifier.size(11.dp))
                                            }
                                        }

                                        Spacer(modifier = Modifier.height(6.dp))

                                        // Liveness Selfie Verification Badge ("Verify Yourself" / "Verified User" / "Re-verify Selfie")
                                        val isVerified = currentUser.isVerifiedUser
                                        val isPendingVerification = currentUser.verificationStatus.equals("pending", ignoreCase = true)
                                        val isDeclinedVerification = currentUser.verificationStatus.equals("declined", ignoreCase = true)
                                        var showDeclinedReverifyPopup by remember(currentUser.uid) { mutableStateOf(false) }
                                        var declinedPopupShownOnce by remember(currentUser.uid) { mutableStateOf(false) }

                                        LaunchedEffect(isDeclinedVerification) {
                                            if (isDeclinedVerification && !declinedPopupShownOnce) {
                                                declinedPopupShownOnce = true
                                                showDeclinedReverifyPopup = true
                                            }
                                        }

                                        if (showDeclinedReverifyPopup) {
                                            AlertDialog(
                                                onDismissRequest = { showDeclinedReverifyPopup = false },
                                                containerColor = Color(0xFF1A1226),
                                                title = {
                                                    Text(
                                                        text = "⚠️ Re-verify Selfie",
                                                        color = Color(0xFFFDA4AF),
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 16.sp
                                                    )
                                                },
                                                text = {
                                                    Text(
                                                        text = "Your selfie verification was declined. Please retake a clear photo in a good light area (no blur, full face visible) to re-verify your profile.",
                                                        color = Color(0xFFE2E8F0),
                                                        fontSize = 13.sp,
                                                        lineHeight = 19.sp
                                                    )
                                                },
                                                confirmButton = {
                                                    Button(
                                                        onClick = {
                                                            showDeclinedReverifyPopup = false
                                                            showSelfieVerificationModal = true
                                                        },
                                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981))
                                                    ) {
                                                        Text("📸 Re-verify Now", color = Color.White, fontWeight = FontWeight.Bold)
                                                    }
                                                },
                                                dismissButton = {
                                                    TextButton(onClick = { showDeclinedReverifyPopup = false }) {
                                                        Text("Close", color = Color(0xFF94A3B8))
                                                    }
                                                }
                                            )
                                        }

                                        Surface(
                                            color = when {
                                                isVerified -> Color(0xFF064E3B).copy(alpha = 0.9f)
                                                isPendingVerification -> Color(0xFF451A03).copy(alpha = 0.9f)
                                                isDeclinedVerification -> Color(0xFF4C0519).copy(alpha = 0.95f)
                                                else -> Color(0xFF2A0D1E).copy(alpha = 0.9f)
                                            },
                                            shape = RoundedCornerShape(10.dp),
                                            border = BorderStroke(
                                                1.dp,
                                                when {
                                                    isVerified -> Color(0xFF10B981)
                                                    isPendingVerification -> Color(0xFFF59E0B)
                                                    isDeclinedVerification -> Color(0xFFF43F5E)
                                                    else -> Color(0xFFFF4081)
                                                }
                                            ),
                                            modifier = Modifier.clickable { showSelfieVerificationModal = true }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    imageVector = when {
                                                        isVerified -> Icons.Default.CheckCircle
                                                        isPendingVerification -> Icons.Default.HourglassTop
                                                        else -> Icons.Default.CameraAlt
                                                    },
                                                    contentDescription = null,
                                                    tint = when {
                                                        isVerified -> Color(0xFF34D399)
                                                        isPendingVerification -> Color(0xFFFBBF24)
                                                        isDeclinedVerification -> Color(0xFFFDA4AF)
                                                        else -> Color(0xFFFF4081)
                                                    },
                                                    modifier = Modifier.size(13.dp)
                                                )
                                                Spacer(modifier = Modifier.width(5.dp))
                                                Text(
                                                    text = when {
                                                        isVerified -> "Verified User"
                                                        isPendingVerification -> "Verification Pending"
                                                        isDeclinedVerification -> "Re-verify Selfie"
                                                        else -> "Verify Yourself"
                                                    },
                                                    fontSize = 10.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = when {
                                                        isVerified -> Color(0xFF34D399)
                                                        isPendingVerification -> Color(0xFFFBBF24)
                                                        isDeclinedVerification -> Color(0xFFFDA4AF)
                                                        else -> Color.White
                                                    }
                                                )
                                                if (isVerified) {
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text("🟢", fontSize = 8.sp)
                                                } else if (!isPendingVerification) {
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text("📸", fontSize = 9.sp)
                                                }
                                            }
                                        }
                                    }

                                    // Intimacy & Love Zone Card (Only when active bond or incoming request exists)
                                    if (activeCoupleBond != null || pendingIntimacyIncomingCount > 0) {
                                    Surface(
                                        color = Color.White.copy(alpha = 0.08f),
                                        shape = RoundedCornerShape(16.dp),
                                        shadowElevation = 0.dp,
                                        modifier = Modifier.clickable { showIntimacyRequestsModal = true }
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Text(
                                                text = "Intimacy & Love Zone",
                                                color = Color.White.copy(alpha = 0.85f),
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Spacer(modifier = Modifier.height(3.dp))
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text("💎 💕 💍 💍", fontSize = 11.sp)
                                            }
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Surface(
                                                color = if (pendingIntimacyIncomingCount > 0) Color(0xFFFF1744) else Color(0xFFFF4081).copy(alpha = 0.25f),
                                                shape = RoundedCornerShape(50),
                                                border = BorderStroke(0.8.dp, if (pendingIntimacyIncomingCount > 0) Color.White else Color(0xFFFF4081))
                                            ) {
                                                Text(
                                                    text = if (pendingIntimacyIncomingCount > 0) "Acceptance Notification ($pendingIntimacyIncomingCount) 🔔" else "Acceptance Notification",
                                                    color = Color.White,
                                                    fontSize = 8.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                    }
                                }

                                if (currentUser.isFounder() || currentUser.officialRole.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Image(
                                        painter = painterResource(id = R.drawable.badge_livetogather_founder),
                                        contentDescription = "Role",
                                        modifier = Modifier
                                            .size(80.dp, 28.dp)
                                            .clickable { Toast.makeText(context, "${currentUser.getOfficialRoleTitle()} 👑", Toast.LENGTH_SHORT).show() },
                                        contentScale = ContentScale.Fit
                                    )
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                // 4 3D Badges (Wealth, Charm, PK, VIP)
                                val effWealthLvlVal = currentUser.getEffectiveWealthLevel()
                                val effCharmLvlVal = currentUser.getEffectiveCharmLevel()
                                val pkLvlVal = currentUser.getEffectivePkLevel()
                                val vipLvlVal = currentUser.getVipLevel()

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Surface(
                                        color = Color.Transparent,
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(1.2.dp, Brush.horizontalGradient(listOf(Color(0xFFFFD700), Color(0xFFFFA000)))),
                                        shadowElevation = 2.dp,
                                        modifier = Modifier.clip(RoundedCornerShape(8.dp))
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .background(Brush.horizontalGradient(listOf(Color(0xFF7C3AED), Color(0xFF5B21B6))))
                                                .padding(horizontal = 6.dp, vertical = 3.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Image(painter = painterResource(id = R.drawable.ic_wealth_shield_3d), contentDescription = null, modifier = Modifier.size(15.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Lv.$effWealthLvlVal", color = Color(0xFFFFD700), fontSize = 10.sp, fontWeight = FontWeight.Black)
                                        }
                                    }

                                    Surface(
                                        color = Color.Transparent,
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(1.2.dp, Brush.horizontalGradient(listOf(Color(0xFFF472B6), Color(0xFFEC4899)))),
                                        shadowElevation = 2.dp,
                                        modifier = Modifier.clip(RoundedCornerShape(8.dp))
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .background(Brush.horizontalGradient(listOf(Color(0xFFDB2777), Color(0xFF9D174D))))
                                                .padding(horizontal = 6.dp, vertical = 3.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Image(painter = painterResource(id = R.drawable.ic_charm_heart_3d), contentDescription = null, modifier = Modifier.size(15.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Lv.$effCharmLvlVal", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Black)
                                        }
                                    }

                                    Surface(
                                        color = Color.Transparent,
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(1.2.dp, Brush.horizontalGradient(listOf(Color(0xFFF59E0B), Color(0xFFD97706)))),
                                        shadowElevation = 2.dp,
                                        modifier = Modifier.clip(RoundedCornerShape(8.dp))
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .background(Brush.horizontalGradient(listOf(Color(0xFF1E293B), Color(0xFF0F172A))))
                                                .padding(horizontal = 6.dp, vertical = 3.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Image(painter = painterResource(id = R.drawable.ic_pk_flame_vs), contentDescription = null, modifier = Modifier.size(14.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Lv.$pkLvlVal", color = Color(0xFFFDE68A), fontSize = 10.sp, fontWeight = FontWeight.Black)
                                        }
                                    }

                                    if (vipLvlVal > 0) {
                                        Surface(
                                            color = Color.Transparent,
                                            shape = RoundedCornerShape(8.dp),
                                            border = BorderStroke(1.2.dp, Color(0xFFFFD700)),
                                            shadowElevation = 2.dp,
                                            modifier = Modifier.clip(RoundedCornerShape(8.dp))
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .background(Brush.horizontalGradient(listOf(Color(0xFF78350F), Color(0xFF451A03))))
                                                    .padding(horizontal = 6.dp, vertical = 3.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text("👑", fontSize = 10.sp)
                                                Spacer(modifier = Modifier.width(3.dp))
                                                Text("VIP $vipLvlVal", color = Color(0xFFFFD700), fontSize = 10.sp, fontWeight = FontWeight.Black)
                                            }
                                        }
                                    }
                                }

                                // 3D Equipped Badges & Honors Section (Matching Reference App Profile Section Image 1)
                                val userEquippedBadges = currentUser.equippedBadges
                                val userBadgeList = remember(userEquippedBadges, currentUser) {
                                    val list = mutableListOf<Pair<Int, String>>()
                                    if (currentUser.isFounder()) {
                                        list.add(R.drawable.badge_livetogather_founder to "LiveTogether Founder 👑")
                                    }
                                    val wTier = LevelBadgeSystem.getLevelTierInfo(effWealthLvlVal)
                                    list.add(wTier.badgeDrawableRes to "${wTier.tierName} Badge (Lv.$effWealthLvlVal)")

                                    userEquippedBadges.forEach { bId ->
                                        val bItem = HonorCatalog.findBadge(bId)
                                        if (bItem != null && !bItem.isCrown && list.none { it.first == bItem.drawableRes }) {
                                            list.add(bItem.drawableRes to bItem.title)
                                        }
                                    }
                                    if (currentUser.isFounder()) {
                                        listOf(
                                            "badge_honor_supreme_emperor", "badge_honor_grand_duke",
                                            "badge_honor_earl", "badge_honor_baron",
                                            "badge_honor_knight", "badge_cosmic_overlord_100",
                                            "badge_wealth_diamond", "badge_pk_unstoppable_warlord"
                                        ).forEach { bId ->
                                            val bItem = HonorCatalog.findBadge(bId)
                                            if (bItem != null && !bItem.isCrown && list.none { it.first == bItem.drawableRes }) {
                                                list.add(bItem.drawableRes to bItem.title)
                                            }
                                        }
                                    }
                                    list
                                }

                                if (userBadgeList.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    // Completely OPEN Badges Row (NO black card, NO header text, uniform 32.dp size)
                                    LazyRow(
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 4.dp, vertical = 2.dp)
                                    ) {
                                        items(userBadgeList) { (bRes, bTitle) ->
                                            Image(
                                                painter = painterResource(id = bRes),
                                                contentDescription = bTitle,
                                                modifier = Modifier
                                                    .size(36.dp)
                                                    .clickable {
                                                        Toast.makeText(context, bTitle, Toast.LENGTH_SHORT).show()
                                                    },
                                                contentScale = ContentScale.Fit
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                // Compact Glowing White Frosted Glass 4-Column Stats Bar: Followers | Following | Intimacy | Visitors
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(Color.White.copy(alpha = 0.68f))
                                        .border(1.dp, Color.White.copy(alpha = 0.92f), RoundedCornerShape(14.dp))
                                        .padding(vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceAround,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable {
                                                socialConnectionsInitialTab = 1
                                                showSocialConnectionsDialog = true
                                            }
                                    ) {
                                        Text(text = "${currentUser.followerCount}", color = Color(0xFF0F172A), fontSize = 14.sp, fontWeight = FontWeight.Black)
                                        Text(text = "Followers", color = Color(0xFF475569), fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                    Box(modifier = Modifier.width(1.dp).height(22.dp).background(Color(0xFFCBD5E1)))
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable {
                                                socialConnectionsInitialTab = 0
                                                showSocialConnectionsDialog = true
                                            }
                                    ) {
                                        Text(text = "${currentUser.followingCount}", color = Color(0xFF0F172A), fontSize = 14.sp, fontWeight = FontWeight.Black)
                                        Text(text = "Following", color = Color(0xFF475569), fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                    Box(modifier = Modifier.width(1.dp).height(22.dp).background(Color(0xFFCBD5E1)))
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable {
                                                showIntimacyRequestsModal = true
                                            }
                                    ) {
                                        Text(text = "${activeIntimacyBonds.size}", color = Color(0xFF0F172A), fontSize = 14.sp, fontWeight = FontWeight.Black)
                                        Text(text = "Intimacy", color = Color(0xFF475569), fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                    Box(modifier = Modifier.width(1.dp).height(22.dp).background(Color(0xFFCBD5E1)))
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable {
                                                showVisitorsModal = true
                                            }
                                    ) {
                                        Text(text = "${profileVisitorsList.size}", color = Color(0xFF0F172A), fontSize = 14.sp, fontWeight = FontWeight.Black)
                                        Text(text = "Visitors", color = Color(0xFF475569), fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                // Received Gifts Showcase Card (Real-time Firestore + Top Gifters & Gifting Level)
                                Surface(
                                    color = Color(0xFF231E46).copy(alpha = 0.92f),
                                    shape = RoundedCornerShape(16.dp),
                                    border = BorderStroke(1.dp, Color(0xFFF59E0B).copy(alpha = 0.55f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { showReceivedGiftsModal = true }
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "🎁 Received Gifts (${receivedGiftsList.size})",
                                                color = Color.White,
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.Black
                                            )
                                            Text(
                                                text = "View All ❯",
                                                color = Color(0xFFFFD700),
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(8.dp))
                                        if (receivedGiftsList.isEmpty()) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(Color(0xFF14102E).copy(alpha = 0.85f))
                                                    .padding(horizontal = 10.dp, vertical = 8.dp)
                                            ) {
                                                Text(
                                                    text = "✨ No gifts received yet • Live gifts from fans show here",
                                                    color = Color(0xFFE2E8F0),
                                                    fontSize = 10.5.sp
                                                )
                                            }
                                        } else {
                                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                items(receivedGiftsList.take(15)) { g ->
                                                    val gId = (g["giftId"] as? String).orEmpty()
                                                    val gEmoji = (g["giftEmoji"] as? String) ?: "🎁"
                                                    val gName = (g["giftName"] as? String) ?: "Gift"
                                                    val gSender = (g["senderName"] as? String) ?: "Fan"
                                                    val gQty = (g["quantity"] as? Number)?.toInt()?.coerceAtLeast(1) ?: 1
                                                    val catalogDrawable = remember(gId) {
                                                        ROOM_GIFT_CATALOG.find { it.id == gId }?.drawableResId
                                                            ?: VIDEO_GIFT_CATALOG.find { it.id == gId }?.thumbnailResId
                                                            ?: 0
                                                    }
                                                    Surface(
                                                        color = Color(0xFF14102E).copy(alpha = 0.9f),
                                                        shape = RoundedCornerShape(10.dp),
                                                        border = BorderStroke(0.8.dp, Color(0xFFFFD700).copy(alpha = 0.4f))
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            if (catalogDrawable != 0) {
                                                                Image(
                                                                    painter = painterResource(id = catalogDrawable),
                                                                    contentDescription = gName,
                                                                    contentScale = ContentScale.Fit,
                                                                    modifier = Modifier.size(28.dp).clip(RoundedCornerShape(6.dp))
                                                                )
                                                            } else {
                                                                Text(gEmoji, fontSize = 18.sp)
                                                            }
                                                            Spacer(modifier = Modifier.width(6.dp))
                                                            Column {
                                                                Text(
                                                                    text = if (gQty > 1) "$gName x$gQty" else gName,
                                                                    color = Color.White,
                                                                    fontSize = 10.sp,
                                                                    fontWeight = FontWeight.Bold,
                                                                    maxLines = 1
                                                                )
                                                                Text("by $gSender", color = Color(0xFFFBBF24), fontSize = 8.5.sp, maxLines = 1)
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                // Bio Quote Pill (High-Contrast Dark Obsidian Glass so text is 100% readable)
                                if (currentUser.bio.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Surface(
                                        color = Color(0xFF141122).copy(alpha = 0.88f),
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, Color(0xFFFFD700).copy(alpha = 0.45f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "❝ ${currentUser.bio} ❞",
                                            color = Color.White,
                                            fontSize = 12.sp,
                                            fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                                            fontWeight = FontWeight.Medium,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 3. REALISTIC 3D PRESTIGE MEDALS & USER LEVEL PROGRESS CARDS (ZERO DUMMY)
            item {
                val effWealthLvlVal = currentUser.getEffectiveWealthLevel()
                val effWealthXp = currentUser.getEffectiveWealthXp()
                val wealthTier = currentUser.getWealthTierInfo()
                val (minWealthXp, maxWealthXp) = LevelBadgeSystem.getXpThresholds(effWealthLvlVal)
                val wealthProgress = if (maxWealthXp > minWealthXp) {
                    ((effWealthXp - minWealthXp).toFloat() / (maxWealthXp - minWealthXp).toFloat()).coerceIn(0f, 1f)
                } else 1f

                val effCharmLvl = currentUser.getEffectiveCharmLevel()
                val effCharmXp = currentUser.getEffectiveCharmXp()
                val charmTier = currentUser.getCharmTierInfo()
                val (minCharmXp, maxCharmXp) = LevelBadgeSystem.getXpThresholds(effCharmLvl)
                val charmProgress = if (maxCharmXp > minCharmXp) {
                    ((effCharmXp - minCharmXp).toFloat() / (maxCharmXp - minCharmXp).toFloat()).coerceIn(0f, 1f)
                } else 1f

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Wealth Level Card with Real 3D Metallic Badge (Consistent Glowing White Frosted Glass)
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.74f)),
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.2.dp, Color.White.copy(alpha = 0.90f)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Image(
                                        painter = painterResource(id = wealthTier.badgeDrawableRes),
                                        contentDescription = wealthTier.tierName,
                                        modifier = Modifier.size(40.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text(
                                            text = "Wealth Level • Lv.$effWealthLvlVal",
                                            color = Color(0xFF0F172A),
                                            fontWeight = FontWeight.Black,
                                            fontSize = 12.5.sp,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = "${wealthTier.crownEmoji} ${wealthTier.tierName}",
                                            color = Color(0xFFB45309),
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1
                                        )
                                    }
                                }
                                Text(
                                    text = "${formatCompactDiamonds(effWealthXp)} / ${formatCompactDiamonds(maxWealthXp)} XP",
                                    color = Color(0xFF475569),
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            LinearProgressIndicator(
                                progress = { wealthProgress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp)),
                                color = wealthTier.gradientColors.first(),
                                trackColor = Color(0xFFCBD5E1)
                            )
                        }
                    }

                    // Charm Level Card (Consistent Glowing White Frosted Glass)
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.74f)),
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.2.dp, Color.White.copy(alpha = 0.90f)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Image(
                                        painter = painterResource(id = charmTier.badgeDrawableRes),
                                        contentDescription = charmTier.tierName,
                                        modifier = Modifier.size(40.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text(
                                            text = "Charm Level • Lv.$effCharmLvl",
                                            color = Color(0xFF0F172A),
                                            fontWeight = FontWeight.Black,
                                            fontSize = 12.5.sp,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = "${charmTier.crownEmoji} ${charmTier.tierName}",
                                            color = Color(0xFFBE185D),
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1
                                        )
                                    }
                                }
                                Text(
                                    text = "${formatCompactDiamonds(effCharmXp)} / ${formatCompactDiamonds(maxCharmXp)} XP",
                                    color = Color(0xFF475569),
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            LinearProgressIndicator(
                                progress = { charmProgress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp)),
                                color = charmTier.gradientColors.first(),
                                trackColor = Color(0xFFCBD5E1)
                            )
                        }
                    }
                }
            }

            // 4. INTIMACY BONDS SECTION (1/7 Active Grid - Frosted White Transparency)
            item {
                Surface(
                    color = Color.White.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.6f)),
                    shadowElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "💍 Intimacy Bonds (${activeIntimacyBonds.size}/7 Active)",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Black,
                                color = Color(0xFF0F172A)
                            )
                            Text(
                                text = "View All ❯",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF7C3AED)
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            val totalSlots = 7
                            items(totalSlots) { slotIndex ->
                                val bond = activeIntimacyBonds.getOrNull(slotIndex)
                                if (bond != null) {
                                    val isU1 = bond.user1Id == currentUser.uid
                                    val pUid = if (isU1) bond.user2Id else bond.user1Id
                                    val pName = if (isU1) bond.user2Name else bond.user1Name
                                    val pPhoto = if (isU1) bond.user2Photo else bond.user1Photo
                                    val isCoupleBond = bond.bondType.equals("couple", ignoreCase = true) || bond.bondType.equals("love", ignoreCase = true)
                                    val bondBadgeLabel = if (isCoupleBond) "💍 Couple Lv.${bond.intimacyLevel}" else "👥 Bestie Lv.${bond.intimacyLevel}"
                                    val bondBadgeColor = if (isCoupleBond) Color(0xFFE11D48) else Color(0xFF0D9488)
                                    val bondBorderColor = if (isCoupleBond) Color(0xFFFFD700) else Color(0xFF2DD4BF)

                                    Surface(
                                        color = Color.White.copy(alpha = 0.92f),
                                        shape = RoundedCornerShape(16.dp),
                                        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                                        modifier = Modifier
                                            .width(112.dp)
                                            .clickable {
                                                selectedBondForDetails = bond
                                            }
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(8.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                AsyncImage(
                                                    model = (pPhoto.ifBlank { "https://images.unsplash.com/photo-1534528741775-53994a69daeb?auto=format&fit=crop&w=400&q=80" } as String),
                                                    contentDescription = pName,
                                                    modifier = Modifier.size(46.dp).clip(CircleShape),
                                                    contentScale = ContentScale.Crop
                                                )
                                                // Mini spinning proposal ring
                                                val ringVideoRes = getProposalRingVideoRes(bond.activeMicLinkId.ifBlank { "proposal_ring_golden_rose" })
                                                Rotating3DRingVideoOverlay(
                                                    videoRes = ringVideoRes,
                                                    modifier = Modifier.size(36.dp).align(Alignment.BottomEnd).offset(x = 6.dp, y = 6.dp)
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text(pName, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A), maxLines = 1)
                                            val partnerDisplayId = Math.abs(pUid.hashCode() % 90000000 + 10000000).toString()
                                            Text("ID: $partnerDisplayId", fontSize = 8.5.sp, color = Color(0xFFD97706), fontWeight = FontWeight.SemiBold, maxLines = 1)
                                            Surface(
                                                color = bondBadgeColor.copy(alpha = 0.85f),
                                                shape = RoundedCornerShape(4.dp),
                                                modifier = Modifier.padding(top = 3.dp)
                                            ) {
                                                Text(bondBadgeLabel, fontSize = 8.sp, color = Color.White, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp))
                                            }
                                        }
                                    }
                                } else {
                                    Surface(
                                        color = Color(0xFFF1F5F9).copy(alpha = 0.85f),
                                        shape = RoundedCornerShape(16.dp),
                                        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                                        modifier = Modifier
                                            .width(112.dp)
                                            .clickable {
                                                Toast.makeText(context, "Send a Proposal Ring or Hangout in rooms to unlock this Intimacy Bond slot!", Toast.LENGTH_SHORT).show()
                                            }
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(vertical = 16.dp, horizontal = 8.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(42.dp)
                                                    .clip(CircleShape)
                                                    .background(Color.White.copy(alpha = 0.80f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text("+", fontSize = 20.sp, color = Color(0xFF64748B), fontWeight = FontWeight.Bold)
                                            }
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text("Empty Slot", fontSize = 9.5.sp, color = Color(0xFF64748B))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 5. MENU & SERVICES GRID (FEATURING THE DEDICATED STORE - Frosted White Transparency)
            item {
                Surface(
                    color = Color.White.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.6f)),
                    shadowElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "⚡ Menu & Services",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Black,
                            color = Color(0xFF0F172A)
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            // STORE BUTTON (SLEEK GLASS BUTTON)
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color(0xFF0F172A))
                                    .border(1.dp, Color(0xFF38BDF8), RoundedCornerShape(14.dp))
                                    .clickable { showLuxuryStoreModal = true }
                                    .padding(vertical = 10.dp)
                            ) {
                                Text("🏪", fontSize = 22.sp)
                                Spacer(modifier = Modifier.height(3.dp))
                                Text("Store", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF38BDF8))
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            // WALLET & TOP-UP BUTTON
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color(0xFFF3E8FF))
                                    .border(1.dp, Color(0xFFD8B4FE), RoundedCornerShape(14.dp))
                                    .clickable { showCoinStoreModal = true }
                                    .padding(vertical = 10.dp)
                            ) {
                                Text("💼", fontSize = 22.sp)
                                Spacer(modifier = Modifier.height(3.dp))
                                Text("Wallet", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF6B21A8))
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            // MONTHLY CARD BUTTON (MYSTIC SCORPIO SEASONAL DRAW)
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color(0xFFEEF2FF))
                                    .border(1.dp, Color(0xFF818CF8), RoundedCornerShape(14.dp))
                                    .clickable { showMonthlyCardModal = true }
                                    .padding(vertical = 10.dp)
                            ) {
                                Text("🦂", fontSize = 22.sp)
                                Spacer(modifier = Modifier.height(3.dp))
                                Text("Monthly", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF4338CA))
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            // VIP CENTER BUTTON (4-PIECE SUITE & CHAT FRAME)
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color(0xFFFDF2F8))
                                    .border(1.dp, Color(0xFFF43F5E), RoundedCornerShape(14.dp))
                                    .clickable { showVipCenterModal = true }
                                    .padding(vertical = 10.dp)
                            ) {
                                Text("👑", fontSize = 22.sp)
                                Spacer(modifier = Modifier.height(3.dp))
                                Text("VIP Center", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFFBE185D))
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            // REWARDS BUTTON
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color(0xFFF0FDF4))
                                    .border(1.dp, Color(0xFFBBF7D0), RoundedCornerShape(14.dp))
                                    .clickable {
                                        Toast.makeText(context, "🎁 Daily Rewards active! Keep chatting to earn diamonds.", Toast.LENGTH_SHORT).show()
                                    }
                                    .padding(vertical = 10.dp)
                            ) {
                                Text("🎁", fontSize = 22.sp)
                                Spacer(modifier = Modifier.height(3.dp))
                                Text("Rewards", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF15803D))
                            }
                        }
                    }
                }
            }

        // 5. Action Buttons (Instagram Style: Edit Profile, Share Profile, VIP Club)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Edit Profile Button (Opens Popup Dialog)
                Button(
                    onClick = {
                        name = currentUser.name
                        age = currentUser.age.toString()
                        city = currentUser.city
                        profession = currentUser.profession
                        education = currentUser.education
                        hobbies = currentUser.hobbies
                        bio = currentUser.bio
                        photoUrl = currentUser.photo
                        gender = currentUser.gender
                        interestedIn = currentUser.interestedIn
                        isEditing = true
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandCardSubtle),
                    border = BorderStroke(1.dp, BrandBorder),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                    modifier = Modifier.weight(1.3f).height(38.dp)
                ) {
                    Icon(Icons.Default.Edit, contentDescription = null, tint = BrandCoral, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("Edit Profile", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }

                // Share Profile Button (Replaces duplicate Settings button with native share intent)
                Button(
                    onClick = {
                        try {
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "LiveTogather Profile: ${currentUser.name}")
                                putExtra(Intent.EXTRA_TEXT, "Connect with ${currentUser.name} on LiveTogather! Join the hangout: https://livetogather.app/profile/${currentUser.uid}")
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "Share Profile"))
                        } catch (e: Exception) {
                            Toast.makeText(context, "Could not open share menu", Toast.LENGTH_SHORT).show()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandCardSubtle),
                    border = BorderStroke(1.dp, BrandBorder),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                    modifier = Modifier.weight(1f).height(38.dp)
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, tint = BrandGold, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Share", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }

                // VIP Club Pass
                Button(
                    onClick = { showVipStatusDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandCardSubtle),
                    border = BorderStroke(1.dp, Color(0xFF8B5CF6).copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                    modifier = Modifier.weight(1.1f).height(38.dp)
                ) {
                    Text("👑 VIP Club", color = Color(0xFFC084FC), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // 6. Professional & Lifestyle Attributes (Frosted White Transparency)
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.85f)),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("👑 ABOUT & LIFESTYLE", color = Color(0xFF7C3AED), fontSize = 11.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)

                    val locPrivacyLabel = when (currentUser.locationPrivacy) {
                        "only_me" -> "🔒 Only Me"
                        "friends" -> "👥 Friends"
                        else -> "🌐 Public"
                    }
                    ProfileAttributeRow(
                        icon = "📍",
                        label = "Location",
                        value = "${currentUser.city.ifBlank { "Kolkata" }} ($locPrivacyLabel)"
                    )
                    ProfileAttributeRow(icon = "💼", label = "Profession", value = profession.ifBlank { "Not specified" })
                    ProfileAttributeRow(icon = "🎓", label = "Education", value = education.ifBlank { "Graduate" })
                    ProfileAttributeRow(icon = "💬", label = "Looking for", value = interestedIn.ifBlank { "Everyone" })
                    ProfileAttributeRow(icon = "🗣️", label = "Languages", value = currentUser.languages.ifBlank { "English, Hindi" })

                    if (hobbies.isNotBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text("🏷️ Interests & Passions", color = BrandCoral, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            hobbies.split(",").map { it.trim() }.filter { it.isNotBlank() }.take(4).forEach { tag ->
                                Surface(
                                    color = BrandDark,
                                    shape = RoundedCornerShape(50),
                                    border = BorderStroke(0.5.dp, BrandBorder)
                                ) {
                                    Text(
                                        text = tag,
                                        color = Color.LightGray,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Medium,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 6b. Settings & Legal Card (Under user details card)
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = BrandCard),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, BrandBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        "⚙️ SETTINGS & LEGAL",
                        color = BrandCoral,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.sp
                    )

                    Surface(
                        color = BrandCardSubtle,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(0.8.dp, BrandBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenPrivacyPolicy() }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(BrandCoral.copy(alpha = 0.15f))
                                    .border(1.dp, BrandCoral.copy(alpha = 0.35f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Security,
                                    contentDescription = "Privacy Policy",
                                    tint = BrandCoral,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Privacy Policy",
                                    color = Color.White,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "How AYAD Creations protects your data",
                                    color = Color.LightGray,
                                    fontSize = 11.sp,
                                    lineHeight = 15.sp
                                )
                            }

                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
                                contentDescription = null,
                                tint = Color.Gray,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }

                    // Account Security: Set / Change Password
                    Surface(
                        color = BrandCardSubtle,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(0.8.dp, BrandBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showSetPasswordDialog = true }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(BrandCyan.copy(alpha = 0.15f))
                                    .border(1.dp, BrandCyan.copy(alpha = 0.35f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("🔐", fontSize = 18.sp)
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = if (currentUser.hasPasswordSet) "Change Login Password" else "Set Login Password",
                                        color = Color.White,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (currentUser.hasPasswordSet) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Surface(
                                            color = BrandGreen.copy(alpha = 0.2f),
                                            shape = RoundedCornerShape(4.dp),
                                            border = BorderStroke(1.dp, BrandGreen.copy(alpha = 0.5f))
                                        ) {
                                            Text(
                                                "Active",
                                                color = BrandGreen,
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = if (currentUser.hasPasswordSet) "Update your login password for email access" else "Set a password to log in with email on any device",
                                    color = Color.LightGray,
                                    fontSize = 11.sp,
                                    lineHeight = 15.sp
                                )
                            }

                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
                                contentDescription = null,
                                tint = Color.Gray,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }

                    // 1. Coin Store & Top-Up
                    Surface(
                        color = BrandCardSubtle,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(0.8.dp, BrandBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showCoinStoreModal = true }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(BrandGold.copy(alpha = 0.15f))
                                    .border(1.dp, Color(0xFF8B5CF6).copy(alpha = 0.35f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("💎", fontSize = 18.sp)
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Coin Store & Top-Up",
                                    color = Color.White,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Direct UPI payment with instant UTR verification",
                                    color = Color.LightGray,
                                    fontSize = 11.sp,
                                    lineHeight = 15.sp
                                )
                            }

                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
                                contentDescription = null,
                                tint = Color.Gray,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }

                    // 2. Help & Support Desk (UTR Submission & Tickets)
                    Surface(
                        color = BrandCardSubtle,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(0.8.dp, BrandBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                helpDeskPrefilledPackage = null
                                showHelpDeskModal = true
                            }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(BrandCoral.copy(alpha = 0.15f))
                                    .border(1.dp, BrandCoral.copy(alpha = 0.35f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("🎧", fontSize = 18.sp)
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Help & Support Desk",
                                    color = Color.White,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Verify payment UTR, report issues & view ticket status",
                                    color = Color.LightGray,
                                    fontSize = 11.sp,
                                    lineHeight = 15.sp
                                )
                            }

                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
                                contentDescription = null,
                                tint = Color.Gray,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }

                    // 3. Admin Approval Dashboard (Always accessible & visible in Profile)
                    var pendingReports by remember { mutableIntStateOf(0) }

                    LaunchedEffect(Unit) {
                        db.collection("reports")
                            .addSnapshotListener { snapshot, _ ->
                                if (snapshot != null) {
                                    pendingReports = snapshot.documents.count { doc ->
                                        val s = doc.getString("status") ?: "PENDING"
                                        s.equals("PENDING", ignoreCase = true)
                                    }
                                }
                            }
                    }

                    val activeAuthEmail = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.email
                        ?.takeIf { it.isNotBlank() } ?: currentUser.email
                    val isOwnerAdmin = activeAuthEmail.trim().equals("servicesecure822@gmail.com", ignoreCase = true)
                    if (isOwnerAdmin) {
                        val totalPending = pendingReports

                        Surface(
                            color = Color.White.copy(alpha = 0.85f),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.6f)),
                            shadowElevation = 2.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    showAdminDashboardModal = true
                                }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF31214B))
                                        .border(1.dp, Color(0xFF6D28D9), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("🛡️", fontSize = 18.sp)
                                }

                                Spacer(modifier = Modifier.width(12.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = "Admin Approvals Dashboard",
                                            color = Color(0xFF0F172A),
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        if (totalPending > 0) {
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Surface(
                                                color = BrandCoral,
                                                shape = RoundedCornerShape(4.dp)
                                            ) {
                                                Text(
                                                    text = "$totalPending PENDING",
                                                    color = Color.White,
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                )
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = if (totalPending > 0) {
                                            "🚨 $pendingReports reports pending"
                                        } else {
                                            "Founder & Staff Hub • User Management"
                                        },
                                        color = if (totalPending > 0) BrandCoral else Color(0xFF6D28D9),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Normal
                                    )
                                }

                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
                                    contentDescription = null,
                                    tint = Color(0xFF6D28D9),
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // MY POSTED MOMENTS
        item {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "MY POSTED MOMENTS (${userMoments.size})",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    TextButton(onClick = onShareMomentClick) {
                        Icon(Icons.Default.Add, contentDescription = null, tint = BrandCoral, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("+ Post Moment", color = BrandCoral, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))

                if (userMoments.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(BrandCard)
                            .border(1.dp, BrandBorder, RoundedCornerShape(12.dp))
                            .clickable { onShareMomentClick() }
                            .padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, tint = BrandCoral, modifier = Modifier.size(28.dp))
                            Spacer(modifier = Modifier.height(6.dp))
                            Text("No moments posted yet", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            Text("Tap here to share your first moment! 📸", color = Color.Gray, fontSize = 10.sp)
                        }
                    }
                } else {
                    // Instagram 3-Column Square Grid
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        userMoments.chunked(3).forEach { rowMoments ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                rowMoments.forEach { moment ->
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(1f)
                                            .clip(RoundedCornerShape(8.dp))
                                            .border(1.dp, BrandBorder, RoundedCornerShape(8.dp))
                                    ) {
                                        AsyncImage(
                                            model = moment.mediaUrl.ifBlank { "https://images.unsplash.com/photo-1517248135467-4c7edcad34c4?auto=format&fit=crop&w=600&q=80" },
                                            contentDescription = null,
                                            modifier = Modifier.fillMaxSize(),
                                            contentScale = ContentScale.Crop
                                        )
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(
                                                    Brush.verticalGradient(
                                                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.75f))
                                                    )
                                                )
                                        )
                                        // Edit & Delete chips on top-right
                                        Row(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(3.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(20.dp)
                                                    .clip(CircleShape)
                                                    .background(Color.Black.copy(alpha = 0.75f))
                                                    .clickable { onEditMoment(moment) },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(Icons.Default.Edit, contentDescription = "Edit", tint = Color.White, modifier = Modifier.size(10.dp))
                                            }
                                            Spacer(modifier = Modifier.width(3.dp))
                                            Box(
                                                modifier = Modifier
                                                    .size(20.dp)
                                                    .clip(CircleShape)
                                                    .background(Color.Black.copy(alpha = 0.75f))
                                                    .clickable { onDeleteMoment(moment) },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color.Red, modifier = Modifier.size(10.dp))
                                            }
                                        }
                                        // Likes count at bottom left
                                        Row(
                                            modifier = Modifier
                                                .align(Alignment.BottomStart)
                                                .padding(4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(Icons.Default.Favorite, contentDescription = null, tint = BrandCoral, modifier = Modifier.size(10.dp))
                                            Spacer(modifier = Modifier.width(3.dp))
                                            Text("${moment.likes}", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                                repeat(3 - rowMoments.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }

        // Safety & Account (Consistent Glowing White Frosted Glass)
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.76f)),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.2.dp, Color.White.copy(alpha = 0.90f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Safety & Account", color = Color(0xFF334155), fontSize = 12.sp, fontWeight = FontWeight.Bold)

                    // Logout Button
                    Button(
                        onClick = onLogout,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF1F5F9)),
                        border = BorderStroke(1.dp, Color(0xFFCBD5E1)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(46.dp)
                    ) {
                        Icon(Icons.Default.ExitToApp, contentDescription = null, tint = Color(0xFF0F172A), modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Log Out", color = Color(0xFF0F172A), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }

                    // Delete Account Button
                    Button(
                        onClick = { showDeleteConfirmDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFEE2E2)),
                        border = BorderStroke(1.dp, Color(0xFFFCA5A5)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(46.dp)
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = null, tint = Color(0xFFDC2626), modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Delete Account", color = Color(0xFFDC2626), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Safe bottom padding so Logout & Delete Account buttons are 100% visible above navigation bars
        item {
            Spacer(modifier = Modifier.navigationBarsPadding().height(140.dp))
        }
    }

}

    // Real-Time Profile Visitors Modal (Number visible to all; Detailed list unlocked for VIP Level 1+)
    if (showVisitorsModal) {
        val canViewVisitors = currentUser.getVipLevel() >= 1 || currentUser.isVipOrPlatinum() || currentUser.isAdmin || currentUser.isFounder()
        AlertDialog(
            onDismissRequest = { showVisitorsModal = false },
            containerColor = Color(0xFF141026),
            title = {
                Text(
                    text = "👁️ Profile Visitors (${profileVisitorsList.size})",
                    color = Color.White,
                    fontWeight = FontWeight.Black,
                    fontSize = 16.sp
                )
            },
            text = {
                if (!canViewVisitors) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("👑", fontSize = 36.sp)
                        Text(
                            text = "${profileVisitorsList.size} user(s) have visited your profile!",
                            color = Color(0xFFFFD700),
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp
                        )
                        Text(
                            text = "Upgrade to minimum VIP Level 1 to see who visited your profile in real time.",
                            color = Color.LightGray,
                            fontSize = 12.sp
                        )
                    }
                } else if (profileVisitorsList.isEmpty()) {
                    Text(
                        text = "No visitors yet. When users visit your profile, they will appear here in real time.",
                        color = Color.LightGray,
                        fontSize = 12.5.sp
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 320.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(profileVisitorsList) { v ->
                            val vUid = (v["visitorUid"] as? String) ?: ""
                            val vName = (v["visitorName"] as? String) ?: "Member"
                            val vPhoto = (v["visitorPhoto"] as? String) ?: ""
                            val vVip = ((v["visitorVipLevel"] as? Number)?.toInt()) ?: 0
                            Surface(
                                color = Color.White.copy(alpha = 0.08f),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.16f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (vUid.isNotBlank()) {
                                            db.collection("users").document(vUid).get().addOnSuccessListener { d ->
                                                if (d.exists()) {
                                                    showVisitorsModal = false
                                                    onOpenUserChat(parseUserProfileFromDoc(d).copy(uid = d.id))
                                                }
                                            }
                                        }
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    AsyncImage(
                                        model = vPhoto.ifBlank { "https://images.unsplash.com/photo-1534528741775-53994a69daeb?auto=format&fit=crop&w=200&q=80" },
                                        contentDescription = vName,
                                        modifier = Modifier.size(38.dp).clip(CircleShape),
                                        contentScale = ContentScale.Crop
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(vName, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                        Text(
                                            text = if (vVip > 0) "👑 VIP $vVip • Visited your profile" else "Visited your profile",
                                            color = if (vVip > 0) Color(0xFFFFD700) else Color.LightGray,
                                            fontSize = 10.5.sp
                                        )
                                    }
                                    Text("💬", fontSize = 16.sp)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                if (!canViewVisitors) {
                    Button(
                        onClick = {
                            showVisitorsModal = false
                            showVipCenterModal = true
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFD700))
                    ) {
                        Text("Unlock VIP 👑", color = Color.Black, fontWeight = FontWeight.Black)
                    }
                } else {
                    TextButton(onClick = { showVisitorsModal = false }) {
                        Text("Close", color = Color(0xFFFFD700), fontWeight = FontWeight.Bold)
                    }
                }
            },
            dismissButton = if (!canViewVisitors) {
                {
                    TextButton(onClick = { showVisitorsModal = false }) {
                        Text("Later", color = Color.Gray)
                    }
                }
            } else null
        )
    }

    // Real-Time Received Gifts & Gifting Level Modal
    if (showReceivedGiftsModal) {
        AlertDialog(
            onDismissRequest = { showReceivedGiftsModal = false },
            containerColor = Color(0xFF141026),
            title = {
                Column {
                    Text(
                        text = "🎁 Received Gifts (${receivedGiftsList.size})",
                        color = Color.White,
                        fontWeight = FontWeight.Black,
                        fontSize = 16.sp
                    )
                    Text(
                        text = "Gifting Charm Level: Lv.${currentUser.getEffectiveCharmLevel()} • ${currentUser.getCharmTierInfo().tierName}",
                        color = Color(0xFFFFD700),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            text = {
                if (receivedGiftsList.isEmpty()) {
                    Text(
                        text = "No gifts received yet. When fans send you gifts in rooms, top gifters and gift values will appear here in real time!",
                        color = Color.LightGray,
                        fontSize = 12.5.sp
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 320.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(receivedGiftsList) { g ->
                            val gId = (g["giftId"] as? String).orEmpty()
                            val gEmoji = (g["giftEmoji"] as? String) ?: "🎁"
                            val gName = (g["giftName"] as? String) ?: "Luxury Gift"
                            val gSender = (g["senderName"] as? String) ?: "Fan"
                            val gQty = (g["quantity"] as? Number)?.toInt()?.coerceAtLeast(1) ?: 1
                            val gValue = (g["diamondValue"] as? Number)?.toLong() ?: (g["cost"] as? Number)?.toLong() ?: 0L
                            val catalogDrawable = remember(gId) {
                                ROOM_GIFT_CATALOG.find { it.id == gId }?.drawableResId
                                    ?: VIDEO_GIFT_CATALOG.find { it.id == gId }?.thumbnailResId
                                    ?: 0
                            }
                            Surface(
                                color = Color.White.copy(alpha = 0.08f),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(0.8.dp, Color(0xFFF59E0B).copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (catalogDrawable != 0) {
                                        Image(
                                            painter = painterResource(id = catalogDrawable),
                                            contentDescription = gName,
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier.size(40.dp).clip(RoundedCornerShape(8.dp))
                                        )
                                    } else {
                                        Text(gEmoji, fontSize = 26.sp)
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (gQty > 1) "$gName  x$gQty" else gName,
                                            color = Color.White,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text("Sent by $gSender", color = Color(0xFFFBBF24), fontSize = 11.sp)
                                    }
                                    if (gValue > 0L) {
                                        Text("💎 %,d".format(gValue), color = Color(0xFFE9D5FF), fontSize = 11.5.sp, fontWeight = FontWeight.Black)
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showReceivedGiftsModal = false }) {
                    Text("Close", color = Color(0xFFFFD700), fontWeight = FontWeight.Bold)
                }
            }
        )
    }



    if (showDeleteConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmDialog = false },
            containerColor = BrandCard,
            title = { Text("Delete Account?", color = Color.Red, fontWeight = FontWeight.Bold) },
            text = { Text("This will permanently remove your profile, matches, and moments from LiveTogather.", color = Color.LightGray) },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirmDialog = false
                        onDeleteAccount()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Red)
                ) {
                    Text("Delete Permanently")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmDialog = false }) {
                    Text("Cancel", color = Color.Gray)
                }
            }
        )
    }

    if (showVipStatusDialog) {
        VipStatusAndPurchaseDialog(
            currentUser = currentUser,
            onDismiss = { showVipStatusDialog = false },
            onOpenCoinStore = {
                showVipStatusDialog = false
                showCoinStoreModal = true
            },
            onOpenSubscriptionPlans = {
                showVipStatusDialog = false
                showSubscriptionModal = true
            }
        )
    }

    if (showSubscriptionModal) {
        VipCenterDialog(
            currentUser = currentUser,
            db = db,
            onDismiss = { showSubscriptionModal = false },
            onOpenTopUp = {
                showSubscriptionModal = false
                showCoinStoreModal = true
            },
            onProfileUpdated = { updated -> onUpdateProfile(updated) }
        )
    }

    if (showLuxuryStoreModal) {
        LuxuryStoreDialog(
            currentUser = currentUser,
            db = db,
            onDismiss = { showLuxuryStoreModal = false },
            onOpenTopUp = { showCoinStoreModal = true },
            onProfileUpdated = { updated -> onUpdateProfile(updated) }
        )
    }

    if (showIntimacyRequestsModal) {
        IntimacyRequestsDialog(
            currentUser = currentUser,
            db = db,
            onDismiss = { showIntimacyRequestsModal = false },
            onBondCreated = { showIntimacyRequestsModal = false }
        )
    }

    if (selectedBondForDetails != null) {
        IntimacyBondDetailsDialog(
            bond = selectedBondForDetails!!,
            currentUser = currentUser,
            db = db,
            onDismiss = { selectedBondForDetails = null },
            onOpenChat = { partner ->
                selectedBondForDetails = null
                onOpenUserChat(partner)
            },
            onBondRemoved = {
                activeIntimacyBonds.remove(selectedBondForDetails)
                selectedBondForDetails = null
            }
        )
    }

    if (showVipCenterModal) {
        VipCenterDialog(
            currentUser = currentUser,
            db = db,
            onDismiss = { showVipCenterModal = false },
            onOpenTopUp = {
                showVipCenterModal = false
                showCoinStoreModal = true
            },
            onProfileUpdated = { updated -> onUpdateProfile(updated) }
        )
    }

    if (showMonthlyCardModal) {
        MonthlyCardDialog(
            currentUser = currentUser,
            db = db,
            onDismiss = { showMonthlyCardModal = false }
        )
    }

    if (showIntimacyRingPickerModal) {
        IntimacyRingPickerModal(
            activeBond = activeCoupleBond ?: IntimacyBond(
                bondId = "self_${currentUser.uid}",
                user1Id = currentUser.uid,
                user1Name = currentUser.name,
                user1Photo = currentUser.photo,
                bondType = "couple",
                activeMicLinkId = currentUser.activeIntimacyBadge.ifBlank { "proposal_ring_crimson_rose" }
            ),
            db = db,
            onDismiss = { showIntimacyRingPickerModal = false }
        )
    }

    if (showAvatarClickOptions) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showAvatarClickOptions = false },
            containerColor = Color(0xFF18122B),
            shape = RoundedCornerShape(20.dp),
            title = {
                Text(
                    text = "👑 Avatar & Dressing Center",
                    color = Color(0xFFFFD700),
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp
                )
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Customize your avatar picture, equip glowing animated frames, and configure VIP appearance:",
                        color = Color.White.copy(alpha = 0.8f),
                        fontSize = 12.5.sp
                    )

                    Button(
                        onClick = {
                            showAvatarClickOptions = false
                            showLuxuryStoreModal = true
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7E22CE)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("👑 Equip / Browse Avatar Frames", color = Color.White, fontWeight = FontWeight.Bold)
                    }

                    Button(
                        onClick = {
                            showAvatarClickOptions = false
                            showLuxuryAvatarModal = true
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("📷 Change Profile Picture", color = Color.White, fontWeight = FontWeight.Bold)
                    }

                    if (currentUser.getVipLevel() > 0 || currentUser.isVipOrPlatinum()) {
                        Button(
                            onClick = {
                                showAvatarClickOptions = false
                                showVipCenterModal = true
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD97706)),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("💎 VIP Dressing Suite (VIP ${currentUser.getVipLevel()})", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }

                    if (currentUser.activeFrame.isNotBlank()) {
                        OutlinedButton(
                            onClick = {
                                db.collection("users").document(currentUserId).update("activeFrame", "")
                                onUpdateProfile(currentUser.copy(activeFrame = ""))
                                showAvatarClickOptions = false
                                Toast.makeText(context, "Avatar Frame Removed", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.fillMaxWidth(),
                            border = BorderStroke(1.dp, Color(0xFFEF4444)),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("❌ Remove Equipped Frame", color = Color(0xFFEF4444), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showAvatarClickOptions = false }) {
                    Text("Close", color = Color.Gray)
                }
            }
        )
    }

    if (showLuxuryAvatarModal) {
        LuxuryAvatarPickerDialog(
            currentPhotoUrl = photoUrl,
            userLevel = currentUser.level,
            isVip = currentUser.isVipOrPlatinum(),
            userGender = currentUser.gender,
            onAvatarSelected = { preset ->
                photoUrl = preset.imageUrl
                val updatedProfile = currentUser.copy(uid = currentUserId, photo = preset.imageUrl)
                onUpdateProfile(updatedProfile)
                db.collection("users").document(currentUserId)
                    .set(mapOf("photo" to preset.imageUrl), SetOptions.merge())
                showLuxuryAvatarModal = false
            },
            onRequestCustomUpload = {
                showLuxuryAvatarModal = false
                imagePickerLauncher.launch("image/*")
            },
            onDismiss = { showLuxuryAvatarModal = false }
        )
    }

    if (showVoiceVerificationModal) {
        VoiceVerificationDialog(
            currentUser = currentUser,
            db = db,
            onDismiss = { showVoiceVerificationModal = false },
            onVerified = { updated ->
                onUpdateProfile(updated)
            }
        )
    }

    if (showSelfieVerificationModal) {
        SelfieVerificationDialog(
            currentUser = currentUser,
            db = db,
            onDismiss = { showSelfieVerificationModal = false },
            onVerifiedSubmitted = { updated ->
                onUpdateProfile(updated)
            }
        )
    }

    if (showSocialConnectionsDialog) {
        SocialConnectionsDialog(
            initialTab = socialConnectionsInitialTab,
            currentUser = currentUser,
            db = db,
            onDismiss = { showSocialConnectionsDialog = false },
            onOpenUserChat = { partner ->
                showSocialConnectionsDialog = false
                onOpenUserChat(partner)
            }
        )
    }

    if (showCoinStoreModal) {
        CoinStoreTopUpDialog(
            currentUser = currentUser,
            onDismiss = { showCoinStoreModal = false },
            onOpenHelpDeskWithPackage = { pack ->
                helpDeskPrefilledPackage = pack
                showHelpDeskModal = true
            }
        )
    }

    if (showHelpDeskModal) {
        HelpDeskModal(
            currentUser = currentUser,
            prefilledPackage = helpDeskPrefilledPackage,
            onDismiss = {
                showHelpDeskModal = false
                helpDeskPrefilledPackage = null
            }
        )
    }

    val currentAuthEmailForAdmin = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.email
        ?.takeIf { it.isNotBlank() } ?: currentUser.email
    if (showAdminDashboardModal && currentAuthEmailForAdmin.trim().equals("servicesecure822@gmail.com", ignoreCase = true)) {
        AdminApprovalDashboardModal(
            adminUser = currentUser.copy(isAdmin = true),
            onUpdateCurrentUser = { updated -> onUpdateProfile(updated) },
            onDismiss = { showAdminDashboardModal = false }
        )
    }

    if (showSetPasswordDialog) {
        var newPassword by remember { mutableStateOf("") }
        var confirmPassword by remember { mutableStateOf("") }
        var isNewPassVisible by remember { mutableStateOf(false) }
        var isConfirmPassVisible by remember { mutableStateOf(false) }
        var isSaving by remember { mutableStateOf(false) }
        val authEmail = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.email?.takeIf { it.isNotBlank() } ?: currentUser.email

        AlertDialog(
            onDismissRequest = { if (!isSaving) showSetPasswordDialog = false },
            containerColor = Color(0xFF1E1724),
            shape = RoundedCornerShape(20.dp),
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("🔐", fontSize = 22.sp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (currentUser.hasPasswordSet) "Change Login Password" else "Set Login Password",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = if (authEmail.isNotBlank())
                            "You can log in to LiveTogather using your email ($authEmail) and this password on any device."
                        else
                            "Create a secure password to log in to LiveTogather anytime.",
                        color = Color.LightGray,
                        fontSize = 12.sp,
                        lineHeight = 16.sp
                    )

                    OutlinedTextField(
                        value = newPassword,
                        onValueChange = { newPassword = it },
                        label = { Text("New Password (min 6 chars)", color = Color.Gray, fontSize = 12.sp) },
                        visualTransformation = if (isNewPassVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Next),
                        trailingIcon = {
                            IconButton(onClick = { isNewPassVisible = !isNewPassVisible }) {
                                Icon(
                                    imageVector = if (isNewPassVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                    contentDescription = "Toggle password visibility",
                                    tint = Color.Gray
                                )
                            }
                        },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = Color(0xFF8B5CF6),
                            unfocusedBorderColor = BrandBorder,
                            cursorColor = BrandGold
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = confirmPassword,
                        onValueChange = { confirmPassword = it },
                        label = { Text("Confirm Password", color = Color.Gray, fontSize = 12.sp) },
                        visualTransformation = if (isConfirmPassVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                        trailingIcon = {
                            IconButton(onClick = { isConfirmPassVisible = !isConfirmPassVisible }) {
                                Icon(
                                    imageVector = if (isConfirmPassVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                    contentDescription = "Toggle password visibility",
                                    tint = Color.Gray
                                )
                            }
                        },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = Color(0xFF8B5CF6),
                            unfocusedBorderColor = BrandBorder,
                            cursorColor = BrandGold
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (newPassword.isNotBlank() && newPassword.length < 6) {
                        Text(
                            text = "⚠️ Password must be at least 6 characters",
                            color = BrandCoral,
                            fontSize = 11.sp
                        )
                    } else if (newPassword.isNotBlank() && confirmPassword.isNotBlank() && newPassword != confirmPassword) {
                        Text(
                            text = "⚠️ Passwords do not match",
                            color = BrandCoral,
                            fontSize = 11.sp
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val pass = newPassword.trim()
                        val confirm = confirmPassword.trim()
                        if (pass.length < 6) {
                            Toast.makeText(context, "Password must be at least 6 characters", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        if (pass != confirm) {
                            Toast.makeText(context, "Passwords do not match", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        isSaving = true
                        val firebaseUser = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser
                        if (firebaseUser != null) {
                            firebaseUser.updatePassword(pass)
                                .addOnSuccessListener {
                                    db.collection("users").document(currentUserId)
                                        .update(mapOf("hasPasswordSet" to true))
                                    val prefs = context.getSharedPreferences("livetogather_user_prefs", Context.MODE_PRIVATE)
                                    prefs.edit().putBoolean("profile_has_password_set", true).apply()
                                    onUpdateProfile(currentUser.copy(hasPasswordSet = true))
                                    isSaving = false
                                    showSetPasswordDialog = false
                                    Toast.makeText(context, "Login password saved successfully! 🔐", Toast.LENGTH_LONG).show()
                                }
                                .addOnFailureListener { err ->
                                    isSaving = false
                                    Toast.makeText(context, "Error: ${err.localizedMessage ?: "Could not update password"}", Toast.LENGTH_LONG).show()
                                }
                        } else {
                            isSaving = false
                            Toast.makeText(context, "User session not found. Please log in again.", Toast.LENGTH_SHORT).show()
                        }
                    },
                    enabled = !isSaving && newPassword.length >= 6 && newPassword == confirmPassword,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BrandGold,
                        contentColor = Color.Black
                    ),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            color = Color.Black,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp)
                        )
                    } else {
                        Text("Save Password", fontWeight = FontWeight.Bold)
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showSetPasswordDialog = false },
                    enabled = !isSaving
                ) {
                    Text("Cancel", color = Color.Gray)
                }
            }
        )
    }

    // Modal Edit Profile Popup Dialog
    if (isEditing) {
        Dialog(
            onDismissRequest = { isEditing = false },
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                dismissOnBackPress = true,
                dismissOnClickOutside = true
            )
        ) {
            val view = LocalView.current
            SideEffect {
                var parent = view.parent
                while (parent != null && parent !is android.app.Dialog && parent !is DialogWindowProvider) {
                    parent = parent.parent
                }
                (parent as? DialogWindowProvider)?.window?.setSoftInputMode(
                    WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
                )
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = BrandDark),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, BrandBorder),
                modifier = Modifier
                    .fillMaxWidth(0.95f)
                    .fillMaxHeight(0.88f)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        keyboardController?.hide()
                        focusManager.clearFocus()
                    }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                ) {
                    // Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("✏️", fontSize = 18.sp)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                "Edit Royal Profile",
                                color = Color.White,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (isKeyboardOpen) {
                                Button(
                                    onClick = {
                                        keyboardController?.hide()
                                        focusManager.clearFocus()
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = BrandCardSubtle),
                                    border = BorderStroke(1.dp, BrandBorder),
                                    shape = RoundedCornerShape(20.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                    modifier = Modifier.height(28.dp)
                                ) {
                                    Text("⌨️ Done", color = BrandGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                            }
                            IconButton(
                                onClick = {
                                    keyboardController?.hide()
                                    focusManager.clearFocus()
                                    isEditing = false
                                },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.Gray)
                            }
                        }
                    }

                    HorizontalDivider(
                        color = BrandBorder,
                        modifier = Modifier.padding(vertical = 10.dp)
                    )

                    // Form Fields
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Photo Change Row inside Popup
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(BrandCard)
                                .padding(10.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                AsyncImage(
                                    model = photoUrl.ifEmpty { "https://images.unsplash.com/photo-1534528741775-53994a69daeb" },
                                    contentDescription = null,
                                    modifier = Modifier
                                        .size(52.dp)
                                        .clip(CircleShape)
                                        .border(1.5.dp, BrandCoral, CircleShape),
                                    contentScale = ContentScale.Crop
                                )
                                if (isUploadingPhoto) {
                                    CircularProgressIndicator(
                                        color = BrandCoral,
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.dp
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Profile Picture", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                Text("High-resolution photo for royal status", color = Color.Gray, fontSize = 10.sp)
                            }
                            Button(
                                onClick = { imagePickerLauncher.launch("image/*") },
                                enabled = !isUploadingPhoto,
                                colors = ButtonDefaults.buttonColors(containerColor = BrandCoral),
                                shape = RoundedCornerShape(50),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                modifier = Modifier.height(30.dp)
                            ) {
                                Icon(Icons.Default.CameraAlt, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Change", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            label = { Text("Full Name", color = Color.Gray, fontSize = 11.sp) },
                            colors = outlinedFieldColors(),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = age,
                                onValueChange = { age = it },
                                label = { Text("Age", color = Color.Gray, fontSize = 11.sp) },
                                colors = outlinedFieldColors(),
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                                keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = city,
                                onValueChange = { city = it },
                                label = { Text("City", color = Color.Gray, fontSize = 11.sp) },
                                colors = outlinedFieldColors(),
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                                keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                                modifier = Modifier.weight(1f)
                            )
                        }

                        // Manual Location & Area selector shortcut
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(BrandCardSubtle)
                                .border(1.dp, BrandBorder, RoundedCornerShape(8.dp))
                                .clickable { onOpenLocationSetup() }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("📍", fontSize = 13.sp)
                                Spacer(modifier = Modifier.width(6.dp))
                                Column {
                                    Text("Exact Real Location & Area", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                    Text("Select city, neighborhood & coordinates", color = Color.Gray, fontSize = 9.sp)
                                }
                            }
                            Text("Change ✏️", color = BrandCoral, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }

                        OutlinedTextField(
                            value = profession,
                            onValueChange = { profession = it },
                            label = { Text("Profession", color = Color.Gray, fontSize = 11.sp) },
                            colors = outlinedFieldColors(),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = education,
                            onValueChange = { education = it },
                            label = { Text("Education", color = Color.Gray, fontSize = 11.sp) },
                            colors = outlinedFieldColors(),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = hobbies,
                            onValueChange = { hobbies = it },
                            label = { Text("Interests & Hobbies (comma-separated)", color = Color.Gray, fontSize = 11.sp) },
                            colors = outlinedFieldColors(),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = bio,
                            onValueChange = { bio = it },
                            label = { Text("Bio / Status Quote", color = Color.Gray, fontSize = 11.sp) },
                            colors = outlinedFieldColors(),
                            modifier = Modifier.fillMaxWidth(),
                            maxLines = 3,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = {
                                keyboardController?.hide()
                                focusManager.clearFocus()
                            })
                        )

                        Text("Your Gender", color = BrandCoral, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            listOf("Female 👩", "Male 👨", "Non-binary 🧑").forEach { opt ->
                                val optVal = opt.substringBefore(' ').trim()
                                val isSelected = gender.equals(optVal, ignoreCase = true) || gender.equals(opt, ignoreCase = true)
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(50))
                                        .background(
                                            if (isSelected) Brush.horizontalGradient(listOf(BrandCoral, BrandOrange))
                                            else Brush.linearGradient(listOf(BrandCard, BrandCard))
                                        )
                                        .border(1.dp, if (isSelected) Color.Transparent else BrandBorder, RoundedCornerShape(50))
                                        .clickable {
                                            keyboardController?.hide()
                                            focusManager.clearFocus()
                                            gender = optVal
                                        }
                                        .padding(vertical = 7.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(opt, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        Text("Interested In", color = BrandCoral, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            listOf("Women 👩", "Men 👨", "Everyone 🌈").forEach { opt ->
                                val optVal = opt.substringBefore(' ').trim()
                                val isSelected = interestedIn.equals(optVal, ignoreCase = true) || interestedIn.equals(opt, ignoreCase = true)
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(50))
                                        .background(
                                            if (isSelected) Brush.horizontalGradient(listOf(BrandCoral, BrandOrange))
                                            else Brush.linearGradient(listOf(BrandCard, BrandCard))
                                        )
                                        .border(1.dp, if (isSelected) Color.Transparent else BrandBorder, RoundedCornerShape(50))
                                        .clickable {
                                            keyboardController?.hide()
                                            focusManager.clearFocus()
                                            interestedIn = optVal
                                        }
                                        .padding(vertical = 7.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(opt, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        if (isKeyboardOpen) {
                            OutlinedButton(
                                onClick = {
                                    keyboardController?.hide()
                                    focusManager.clearFocus()
                                },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = BrandGold),
                                border = BorderStroke(1.dp, Color(0xFF8B5CF6).copy(alpha = 0.6f)),
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.fillMaxWidth().height(36.dp)
                            ) {
                                Text("⌨️ Close Keyboard To Review & Save", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Action Buttons: Cancel and Save
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                keyboardController?.hide()
                                focusManager.clearFocus()
                                name = currentUser.name
                                age = currentUser.age.toString()
                                city = currentUser.city
                                profession = currentUser.profession
                                education = currentUser.education
                                hobbies = currentUser.hobbies
                                bio = currentUser.bio
                                photoUrl = currentUser.photo
                                gender = currentUser.gender
                                interestedIn = currentUser.interestedIn
                                isEditing = false
                            },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.LightGray),
                            border = BorderStroke(1.dp, Color.Gray),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).height(44.dp)
                        ) {
                            Text("Cancel", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }

                        Button(
                            onClick = {
                                if (isSaving) return@Button
                                keyboardController?.hide()
                                focusManager.clearFocus()
                                val targetName = name.trim().ifEmpty { currentUser.name }
                                val targetNameLower = targetName.lowercase()
                                val parsedAge = age.toIntOrNull() ?: currentUser.age
                                val rawPhoto = photoUrl.ifEmpty { currentUser.photo }
                                val safePhoto = if (rawPhoto.startsWith("file://") || rawPhoto.startsWith("content://")) {
                                    try {
                                        ImageUploadManager.convertImageToFirestoreDataUri(context, Uri.parse(rawPhoto)) ?: rawPhoto
                                    } catch (e: Throwable) {
                                        rawPhoto
                                    }
                                } else {
                                    rawPhoto
                                }
                                photoUrl = safePhoto

                                coroutineScope.launch {
                                    isSaving = true
                                    if (!targetName.equals(currentUser.name.trim(), ignoreCase = true)) {
                                        try {
                                            val existingDocs = db.collection("users")
                                                .whereEqualTo("nameLower", targetNameLower)
                                                .get()
                                                .await()
                                            val isTaken = existingDocs.documents.any { it.id != currentUserId } ||
                                                try {
                                                    val exactDocs = db.collection("users")
                                                        .whereEqualTo("name", targetName)
                                                        .get()
                                                        .await()
                                                    exactDocs.documents.any { it.id != currentUserId }
                                                } catch (_: Exception) { false }
                                            if (isTaken) {
                                                Toast.makeText(context, "This name is already in use, try different.", Toast.LENGTH_LONG).show()
                                                isSaving = false
                                                return@launch
                                            }
                                        } catch (e: Exception) {
                                            android.util.Log.w("MainActivity", "Name uniqueness check: ${e.message}")
                                        }
                                    }

                                    val targetCity = city.trim().ifEmpty { currentUser.city }
                                    val targetProfession = profession.trim()
                                    val targetEducation = education.trim()
                                    val targetHobbies = hobbies.trim()
                                    val targetBio = bio.trim()
                                    val profileUpdates = mapOf<String, Any>(
                                        "name" to targetName,
                                        "nameLower" to targetNameLower,
                                        "age" to parsedAge,
                                        "city" to targetCity,
                                        "profession" to targetProfession,
                                        "education" to targetEducation,
                                        "hobbies" to targetHobbies,
                                        "bio" to targetBio,
                                        "photo" to safePhoto,
                                        "gender" to gender,
                                        "interestedIn" to interestedIn
                                    )
                                    try {
                                        db.collection("users").document(currentUserId)
                                            .set(profileUpdates, SetOptions.merge())
                                            .await()
                                        val updated = currentUser.copy(
                                            uid = currentUserId,
                                            name = targetName,
                                            nameLower = targetNameLower,
                                            age = parsedAge,
                                            city = targetCity,
                                            profession = targetProfession,
                                            education = targetEducation,
                                            hobbies = targetHobbies,
                                            bio = targetBio,
                                            photo = safePhoto,
                                            gender = gender,
                                            interestedIn = interestedIn
                                        )
                                        name = targetName
                                        saveProfileToPrefs(
                                            context.getSharedPreferences("livetogather_user_prefs", Context.MODE_PRIVATE),
                                            updated
                                        )
                                        isEditing = false
                                        isSaving = false
                                        Toast.makeText(context, "Profile updated successfully! ✅", Toast.LENGTH_SHORT).show()
                                    } catch (e: Exception) {
                                        isSaving = false
                                        Toast.makeText(context, "Save failed: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
                                    }
                                }
                            },
                            enabled = !isSaving,
                            colors = ButtonDefaults.buttonColors(containerColor = BrandCoral),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).height(44.dp)
                        ) {
                            Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Save Changes", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ProfileStatItem(
    count: String,
    label: String,
    highlightColor: Color = Color.White
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = count,
            color = highlightColor,
            fontSize = 16.sp,
            fontWeight = FontWeight.ExtraBold
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            color = Color.Gray,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
fun ProfileAttributeRow(
    icon: String,
    label: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(icon, fontSize = 13.sp)
            Spacer(modifier = Modifier.width(8.dp))
            Text(label, color = Color(0xFF475569), fontSize = 12.sp, fontWeight = FontWeight.Medium)
        }
        Text(
            text = value,
            color = Color(0xFF0F172A),
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
fun MutualMatchCelebrationDialog(
    currentUser: UserProfile,
    partner: UserProfile,
    onChat: () -> Unit,
    onDismiss: () -> Unit
) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 850, easing = FastOutSlowInEasing)
        )
    }

    val infiniteTransition = rememberInfiniteTransition(label = "heartPulse")
    val heartScale by infiniteTransition.animateFloat(
        initialValue = 0.95f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scale"
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.88f))
                .clickable { onDismiss() },
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth(0.9f)
                    .clickable(enabled = false) {},
                shape = RoundedCornerShape(28.dp),
                color = BrandDark,
                border = BorderStroke(1.5.dp, Brush.linearGradient(listOf(BrandCoral, BrandGold, BrandOrange)))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Top Celebration Headline
                    Text(
                        text = "IT'S A MATCH! 🎉",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Black,
                        color = BrandGold,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = "You and ${partner.name} liked each other!",
                        color = Color.LightGray,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    // Animated Connected Hearts Arena
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(130.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        val travel = (1f - progress.value) * 120f

                        // Left Heart moving right
                        Icon(
                            imageVector = Icons.Default.Favorite,
                            contentDescription = null,
                            tint = BrandCoral,
                            modifier = Modifier
                                .size(50.dp)
                                .offset(x = (-travel).dp, y = (-20).dp)
                                .graphicsLayer {
                                    alpha = if (progress.value < 0.8f) 0.9f else (1f - (progress.value - 0.8f) * 5f).coerceAtLeast(0f)
                                }
                        )

                        // Right Heart moving left
                        Icon(
                            imageVector = Icons.Default.Favorite,
                            contentDescription = null,
                            tint = BrandOrange,
                            modifier = Modifier
                                .size(50.dp)
                                .offset(x = travel.dp, y = (-20).dp)
                                .graphicsLayer {
                                    alpha = if (progress.value < 0.8f) 0.9f else (1f - (progress.value - 0.8f) * 5f).coerceAtLeast(0f)
                                }
                        )

                        // Connected Pulsing Fusion Heart in the Center (Appears once hearts merge)
                        if (progress.value >= 0.7f) {
                            val mergeAlpha = ((progress.value - 0.7f) / 0.3f).coerceIn(0f, 1f)
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .graphicsLayer {
                                        scaleX = heartScale
                                        scaleY = heartScale
                                        alpha = mergeAlpha
                                    }
                            ) {
                                // Halo glow
                                Box(
                                    modifier = Modifier
                                        .size(90.dp)
                                        .clip(CircleShape)
                                        .background(
                                            Brush.radialGradient(
                                                listOf(BrandCoral.copy(alpha = 0.45f), Color.Transparent)
                                            )
                                        )
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Favorite,
                                        contentDescription = "Connected Hearts",
                                        tint = BrandCoral,
                                        modifier = Modifier.size(56.dp)
                                    )
                                    Spacer(modifier = Modifier.width(-16.dp))
                                    Icon(
                                        imageVector = Icons.Default.Favorite,
                                        contentDescription = "Connected Hearts",
                                        tint = BrandGold,
                                        modifier = Modifier.size(46.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Connected Avatars with Linking Bridge
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // User Avatar
                        Box(contentAlignment = Alignment.Center) {
                            AsyncImage(
                                model = currentUser.photo,
                                contentDescription = currentUser.name,
                                modifier = Modifier
                                    .size(68.dp)
                                    .clip(CircleShape)
                                    .border(2.5.dp, BrandCoral, CircleShape),
                                contentScale = ContentScale.Crop
                            )
                        }

                        // Connecting Beam / Heart Chain
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        ) {
                            Text(
                                text = "❤️ Connected ❤️",
                                color = BrandGold,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Box(
                                modifier = Modifier
                                    .width(48.dp)
                                    .height(2.dp)
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(BrandCoral, BrandGold, BrandOrange)
                                        )
                                    )
                            )
                        }

                        // Partner Avatar
                        Box(contentAlignment = Alignment.Center) {
                            AsyncImage(
                                model = partner.photo,
                                contentDescription = partner.name,
                                modifier = Modifier
                                    .size(68.dp)
                                    .clip(CircleShape)
                                    .border(2.5.dp, BrandOrange, CircleShape),
                                contentScale = ContentScale.Crop
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(26.dp))

                    // Send Instant Message Button
                    Button(
                        onClick = onChat,
                        colors = ButtonDefaults.buttonColors(containerColor = BrandCoral),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Send Instant Message 💬",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = Color.White
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Keep Exploring TextButton
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Keep Swiping 🔥",
                            color = Color.Gray,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SubscriptionPlansModal(
    currentPlan: String,
    customNotice: String? = null,
    onDismiss: () -> Unit,
    onSelectPlan: (SubscriptionPlanItem) -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .fillMaxHeight(0.85f),
            shape = RoundedCornerShape(24.dp),
            color = BrandDark,
            border = BorderStroke(1.5.dp, Brush.verticalGradient(listOf(BrandGold, BrandCoral)))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(18.dp)
            ) {
                // Modal Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(BrandCoral.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("💖", fontSize = 20.sp)
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                "Dating & Matching Passes",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            )
                            Text(
                                "Unlimited swipes, likes & direct messages (Dating Only)",
                                color = Color.LightGray,
                                fontSize = 11.sp
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(32.dp)
                            .background(BrandCard, CircleShape)
                    ) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = "Close",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                if (!customNotice.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        color = BrandCoral.copy(alpha = 0.15f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, BrandCoral.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = customNotice,
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(10.dp),
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Scrollable Plans List
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(SUBSCRIPTION_PLANS) { plan ->
                        val isSelected = currentPlan.equals(plan.title, ignoreCase = true)

                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isSelected) BrandGold.copy(alpha = 0.12f) else BrandCard
                            ),
                            border = BorderStroke(
                                if (isSelected) 1.5.dp else 1.dp,
                                if (isSelected) BrandGold else BrandBorder
                            )
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            plan.title,
                                            color = if (isSelected) BrandGold else Color.White,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp
                                        )
                                        if (plan.isPopular) {
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Surface(
                                                color = BrandCoral,
                                                shape = RoundedCornerShape(50)
                                            ) {
                                                Text(
                                                    "POPULAR 🔥",
                                                    color = Color.White,
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.Black,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }

                                    if (isSelected) {
                                        Surface(
                                            color = BrandGreen.copy(alpha = 0.2f),
                                            shape = RoundedCornerShape(50),
                                            border = BorderStroke(1.dp, BrandGreen)
                                        ) {
                                            Text(
                                                "ACTIVE PLAN ✓",
                                                color = BrandGreen,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(6.dp))

                                Row(verticalAlignment = Alignment.Bottom) {
                                    Text(
                                        plan.price,
                                        color = BrandCoral,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 22.sp
                                    )
                                    Text(
                                        plan.duration,
                                        color = Color.Gray,
                                        fontSize = 12.sp,
                                        modifier = Modifier.padding(bottom = 2.dp, start = 2.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.height(6.dp))

                                Text(
                                    plan.tagline,
                                    color = Color.LightGray,
                                    fontSize = 12.sp
                                )

                                if (plan.id == "dating_vip" || plan.price == "₹319") {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Surface(
                                        color = BrandCoral.copy(alpha = 0.12f),
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(1.dp, BrandCoral.copy(alpha = 0.4f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(8.dp)) {
                                            Text(
                                                text = "💖 Dating Only • Not for Live Broadcasting",
                                                color = BrandCoral,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 10.5.sp
                                            )
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = "This plan is only for dating. It does not belong to the broadcasting features.",
                                                color = Color(0xFFE2E8F0),
                                                fontSize = 10.sp,
                                                lineHeight = 13.sp
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                Button(
                                    onClick = { onSelectPlan(plan) },
                                    modifier = Modifier.fillMaxWidth().height(40.dp),
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isSelected) BrandGold else BrandCoral
                                    )
                                ) {
                                    Text(
                                        if (isSelected) "Active Dating Pass ✓" else "Choose ${plan.title} →",
                                        color = if (isSelected) Color.Black else Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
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

@Composable
fun SubscriptionPlanCard(
    plan: SubscriptionPlanItem,
    isSelected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(BrandCard)
            .border(
                1.5.dp,
                if (isSelected) BrandGold else BrandBorder,
                RoundedCornerShape(14.dp)
            )
            .clickable { onClick() }
            .padding(12.dp)
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    plan.title,
                    color = if (isSelected) BrandGold else Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
                if (isSelected) {
                    Icon(
                        Icons.Default.Check,
                        contentDescription = "Active",
                        tint = BrandGold,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    plan.price,
                    color = BrandCoral,
                    fontWeight = FontWeight.Black,
                    fontSize = 15.sp
                )
                Text(
                    plan.duration,
                    color = Color.Gray,
                    fontSize = 10.sp
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                plan.tagline,
                color = Color.LightGray,
                fontSize = 10.sp
            )
        }
    }
}

// -------------------------------------------------------------
// LOCATION SETUP & ONBOARDING DIALOG
// -------------------------------------------------------------
@Composable
fun LocationSetupDialog(
    currentUser: UserProfile,
    onDismiss: () -> Unit,
    onSaveLocation: (UserProfile) -> Unit
) {
    var selectedCity by remember { mutableStateOf(currentUser.city.ifBlank { "Kolkata" }) }
    var locationArea by remember { mutableStateOf(currentUser.locationName.ifBlank { "New Town" }) }
    var currentLat by remember { mutableDoubleStateOf(currentUser.latitude) }
    var currentLon by remember { mutableDoubleStateOf(currentUser.longitude) }
    var isDetectingLocation by remember { mutableStateOf(false) }
    var locationPrivacy by remember { mutableStateOf(currentUser.locationPrivacy.ifBlank { "public" }) }

    val context = LocalContext.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val isKeyboardOpen = WindowInsets.isImeVisible

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val fineGranted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true
        val coarseGranted = permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (fineGranted || coarseGranted) {
            isDetectingLocation = true
            try {
                val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
                val loc: Location? = if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
                    locationManager?.getLastKnownLocation(LocationManager.GPS_PROVIDER)
                        ?: locationManager?.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
                } else {
                    locationManager?.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
                }

                if (loc != null) {
                    currentLat = loc.latitude
                    currentLon = loc.longitude
                    try {
                        val geocoder = Geocoder(context, Locale.getDefault())
                        val addresses = geocoder.getFromLocation(loc.latitude, loc.longitude, 1)
                        if (!addresses.isNullOrEmpty()) {
                            val addr = addresses[0]
                            val locality = addr.locality ?: addr.subAdminArea ?: addr.adminArea ?: "Local Area"
                            val subLocality = addr.subLocality ?: addr.featureName ?: locality
                            selectedCity = locality
                            locationArea = "$subLocality, $locality"
                        }
                    } catch (e: Exception) {
                        Log.w("LocationSetup", "Geocoder error: ${e.message}")
                    }
                    Toast.makeText(context, "📍 Real GPS Location Detected!", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, "Location signal acquired. Selected $selectedCity.", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Log.e("LocationSetup", "Location detection error: ${e.message}")
                Toast.makeText(context, "Using $selectedCity coordinates.", Toast.LENGTH_SHORT).show()
            } finally {
                isDetectingLocation = false
            }
        } else {
            Toast.makeText(context, "Location permission not granted. You can pick your city below.", Toast.LENGTH_SHORT).show()
        }
    }

    Dialog(
        onDismissRequest = {
            if (isKeyboardOpen) {
                keyboardController?.hide()
                focusManager.clearFocus()
            } else {
                onDismiss()
            }
        },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = true,
            decorFitsSystemWindows = false
        )
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = BrandDark),
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, BrandBorder),
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(if (isKeyboardOpen) 0.95f else 0.85f)
                .imePadding()
                .navigationBarsPadding()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    keyboardController?.hide()
                    focusManager.clearFocus()
                }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(18.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("📍", fontSize = 20.sp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                "Real Location & Area",
                                color = Color.White,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "Required for real-time dating & distance matching",
                                color = Color.Gray,
                                fontSize = 11.sp
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (isKeyboardOpen) {
                            Button(
                                onClick = {
                                    keyboardController?.hide()
                                    focusManager.clearFocus()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = BrandCardSubtle),
                                border = BorderStroke(1.dp, BrandBorder),
                                shape = RoundedCornerShape(20.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                modifier = Modifier.height(28.dp)
                            ) {
                                Text("⌨️ Done", color = BrandGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                        }
                        IconButton(
                            onClick = {
                                keyboardController?.hide()
                                focusManager.clearFocus()
                                onDismiss()
                            },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.Gray)
                        }
                    }
                }

                HorizontalDivider(color = BrandBorder, modifier = Modifier.padding(vertical = 12.dp))

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Auto GPS Detection Button
                    Button(
                        onClick = {
                            locationPermissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = BrandCardSubtle),
                        border = BorderStroke(1.dp, BrandOrange.copy(alpha = 0.8f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(44.dp)
                    ) {
                        if (isDetectingLocation) {
                            CircularProgressIndicator(color = BrandOrange, modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Detecting Real GPS...", color = Color.White, fontSize = 12.sp)
                        } else {
                            Text("📍 Auto-Detect My Live Location (GPS)", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    Text("Selected City", color = BrandCoral, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    // City selector pills
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(CITY_COORDINATES.keys.toList()) { city ->
                            val isSelected = selectedCity.equals(city, ignoreCase = true)
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(
                                        if (isSelected) Brush.horizontalGradient(listOf(BrandCoral, BrandOrange))
                                        else Brush.linearGradient(listOf(BrandCard, BrandCard))
                                    )
                                    .border(1.dp, if (isSelected) Color.Transparent else BrandBorder, RoundedCornerShape(50))
                                    .clickable {
                                        selectedCity = city
                                        val coords = CITY_COORDINATES[city] ?: Pair(22.5726, 88.3639)
                                        currentLat = coords.first
                                        currentLon = coords.second
                                        val popularAreas = POPULAR_AREAS_BY_CITY[city]
                                        if (!popularAreas.isNullOrEmpty()) {
                                            locationArea = "${popularAreas.first()}, $city"
                                        } else {
                                            locationArea = city
                                        }
                                    }
                                    .padding(horizontal = 14.dp, vertical = 7.dp)
                            ) {
                                Text(
                                    text = city,
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }
                    }

                    // Popular Neighborhoods / Areas
                    val areas = POPULAR_AREAS_BY_CITY[selectedCity] ?: listOf("Central", "North", "South", "East", "West")
                    Text("Select Area in $selectedCity", color = BrandCoral, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        areas.forEach { area ->
                            val isSelected = locationArea.contains(area, ignoreCase = true)
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isSelected) BrandGold.copy(alpha = 0.2f) else BrandCardSubtle)
                                    .border(1.dp, if (isSelected) Color(0xFF8B5CF6) else BrandBorder, RoundedCornerShape(8.dp))
                                    .clickable {
                                        locationArea = "$area, $selectedCity"
                                    }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = area,
                                    color = if (isSelected) BrandGold else Color.LightGray,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }

                    // Specific Neighborhood / Street input
                    OutlinedTextField(
                        value = locationArea,
                        onValueChange = { locationArea = it },
                        label = { Text("Exact Area / Neighborhood", color = Color.Gray, fontSize = 11.sp) },
                        placeholder = { Text("e.g. New Town Action Area 1", color = Color.DarkGray, fontSize = 11.sp) },
                        colors = outlinedFieldColors(),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = {
                            keyboardController?.hide()
                            focusManager.clearFocus()
                        }),
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Current Coordinates summary badge
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(BrandCardSubtle)
                            .padding(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("🌐", fontSize = 14.sp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text("Real-Time Coordinates for Distance Calculation", color = Color.LightGray, fontSize = 10.sp)
                                Text(
                                    "Lat: ${String.format(Locale.US, "%.4f", currentLat)}, Lon: ${String.format(Locale.US, "%.4f", currentLon)}",
                                    color = BrandGreen,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Location Privacy Selector (Public, Friends, Only Me)
                    Text("🔒 Location Privacy", color = BrandGold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val privacyOptions = listOf(
                            Triple("public", "🌐 Public", "Everyone"),
                            Triple("friends", "👥 Friends", "Only friends"),
                            Triple("only_me", "🔒 Only Me", "Private")
                        )
                        privacyOptions.forEach { (key, label, desc) ->
                            val isSel = locationPrivacy == key
                            Surface(
                                color = if (isSel) Color(0xFF7E22CE) else BrandCardSubtle,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, if (isSel) Color(0xFF8B5CF6) else BrandBorder),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { locationPrivacy = key }
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = label,
                                        color = if (isSel) Color.White else Color.LightGray,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = desc,
                                        color = if (isSel) Color(0xFFFDE68A) else Color.Gray,
                                        fontSize = 8.5.sp
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Save button
                Button(
                    onClick = {
                        keyboardController?.hide()
                        focusManager.clearFocus()
                        val updated = currentUser.copy(
                            city = selectedCity.trim().ifBlank { "Kolkata" },
                            locationName = locationArea.trim().ifBlank { selectedCity },
                            latitude = if (currentLat != 0.0) currentLat else (CITY_COORDINATES[selectedCity]?.first ?: 22.5726),
                            longitude = if (currentLon != 0.0) currentLon else (CITY_COORDINATES[selectedCity]?.second ?: 88.3639),
                            isLocationSet = true,
                            locationPrivacy = locationPrivacy
                        )
                        onSaveLocation(updated)
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandCoral),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(44.dp)
                ) {
                    Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Confirm & Set Location", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// -------------------------------------------------------------
// SETTINGS DIALOG WITH TOPIC SELECTION
// -------------------------------------------------------------
// GALAXY GLOSSY BOTTOM NAVIGATION BAR WITH ANIMATED UNDERLINE
// -------------------------------------------------------------
@Composable
fun GalaxyGlossyBottomNavigationBar(
    currentScreen: String,
    onNavigate: (String) -> Unit
) {
    val items = listOf(
        Triple("discover", "Discover", Icons.Default.LocalFireDepartment),
        Triple("likes", "Likes", Icons.Default.Favorite),
        Triple("chats", "Chats", Icons.Default.ChatBubble),
        Triple("moments", "Moments", Icons.Default.CameraAlt),
        Triple("profile", "Profile", Icons.Default.Person)
    )

    // Animated Galaxy Cosmic Nebula Gradient & Pulse
    val infiniteTransition = rememberInfiniteTransition(label = "galaxyNavLoop")
    val cosmicShift by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "cosmicShift"
    )
    val starlightPulse by infiniteTransition.animateFloat(
        initialValue = 0.65f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "starlightPulse"
    )

    val galaxyGradient = Brush.horizontalGradient(
        colors = listOf(
            Color(0xFF0B061A), // Deep Cosmic Night
            Color(0xFF1B0B33), // Galactic Indigo
            Color(0xFF0F172A), // Midnight Space Blue
            Color(0xFF280C46), // Purple Stardust Nebula
            Color(0xFF0B061A)  // Deep Cosmic Night Loop
        ),
        startX = cosmicShift * 300f,
        endX = cosmicShift * 300f + 1000f
    )

    // Outer Container with Top Rounded Corners, Glossy Border & Navigation Bar insets
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
            .background(galaxyGradient)
            .border(
                width = 1.2.dp,
                brush = Brush.verticalGradient(
                    listOf(
                        Color(0xFFC084FC).copy(alpha = 0.55f * starlightPulse),
                        Color(0xFF38BDF8).copy(alpha = 0.25f),
                        Color.Transparent
                    )
                ),
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
            )
            .navigationBarsPadding()
    ) {
        // Specular Top Gloss Highlight Line
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.5.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Color.Transparent,
                            Color(0xFFE879F9).copy(alpha = 0.6f * starlightPulse),
                            Color(0xFF67E8F9).copy(alpha = 0.7f * starlightPulse),
                            Color.Transparent
                        )
                    )
                )
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEach { (route, label, icon) ->
                val selected = currentScreen == route

                // Animated Scale on Select
                val iconScale by animateFloatAsState(
                    targetValue = if (selected) 1.15f else 1.0f,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
                    label = "iconScale_$route"
                )

                // Animated Underline Width & Alpha
                val underlineWidth by animateDpAsState(
                    targetValue = if (selected) 28.dp else 0.dp,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
                    label = "underlineWidth_$route"
                )
                val underlineAlpha by animateFloatAsState(
                    targetValue = if (selected) 1.0f else 0.0f,
                    animationSpec = tween(durationMillis = 250),
                    label = "underlineAlpha_$route"
                )

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { onNavigate(route) }
                        .padding(vertical = 4.dp)
                ) {
                    // Icon Container with Subtle Glow
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(28.dp)
                            .graphicsLayer(scaleX = iconScale, scaleY = iconScale)
                    ) {
                        if (selected) {
                            // Soft Cosmic Aura Glow behind active icon
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.radialGradient(
                                            listOf(
                                                Color(0xFFFF3366).copy(alpha = 0.35f),
                                                Color.Transparent
                                            )
                                        )
                                    )
                            )
                        }
                        Icon(
                            imageVector = icon,
                            contentDescription = label,
                            tint = if (selected) Color(0xFFFF4B72) else Color.White.copy(alpha = 0.5f),
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(3.dp))

                    // Text Label
                    Text(
                        text = label,
                        fontSize = 10.sp,
                        fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
                        color = if (selected) Color.White else Color.White.copy(alpha = 0.5f)
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    // Animated Glowing Cosmic Underline Area
                    Box(
                        modifier = Modifier
                            .width(underlineWidth)
                            .height(3.dp)
                            .clip(RoundedCornerShape(50))
                            .alpha(underlineAlpha)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        Color(0xFFFF3366),
                                        Color(0xFFA855F7),
                                        Color(0xFF00E5FF)
                                    )
                                )
                            )
                    )
                }
            }
        }
    }
}

// -------------------------------------------------------------
@Composable
fun SettingsDialog(
    user: UserProfile,
    onDismiss: () -> Unit,
    onSave: (UserProfile) -> Unit,
    onOpenLocationSetup: () -> Unit = {},
    onOpenPrivacyPolicy: () -> Unit = {}
) {
    val context = LocalContext.current
    val db = remember { FirebaseFirestore.getInstance() }
    var showPaymentHelplineChat by remember { mutableStateOf(false) }

    // Existing settings state (100% preserved)
    var hasBio by remember { mutableStateOf(user.hasBio) }
    var locationName by remember { mutableStateOf(user.locationName) }
    var maxDistanceKm by remember { mutableFloatStateOf(user.maxDistanceKm.toFloat()) }
    var showFurtherAway by remember { mutableStateOf(user.showFurtherAway) }
    var interestedIn by remember { mutableStateOf(user.interestedIn) }
    var ageRangeStart by remember { mutableFloatStateOf(user.minAge.toFloat()) }
    var ageRangeEnd by remember { mutableFloatStateOf(user.maxAge.toFloat()) }
    var showOutsideAge by remember { mutableStateOf(user.showOutsideAge) }
    var visibilityMode by remember { mutableStateOf(user.visibilityMode) }
    var enableDiscovery by remember { mutableStateOf(user.enableDiscovery) }
    var myMove by remember { mutableStateOf(user.myMove) }
    var photoVerifiedChat by remember { mutableStateOf(user.photoVerifiedChat) }
    var locationPrivacy by remember { mutableStateOf(user.locationPrivacy.ifBlank { "public" }) }

    var interests by remember { mutableStateOf(user.interests.ifBlank { "Travel, Cafe, Night Drives" }) }
    var lookingFor by remember { mutableStateOf(user.lookingFor) }
    var openTo by remember { mutableStateOf(user.openTo) }
    var languages by remember { mutableStateOf(user.languages) }
    var zodiac by remember { mutableStateOf(user.zodiac) }
    var education by remember { mutableStateOf(user.education) }
    var familyPlans by remember { mutableStateOf(user.familyPlans) }
    var communicationStyle by remember { mutableStateOf(user.communicationStyle) }
    var loveStyle by remember { mutableStateOf(user.loveStyle) }
    var pets by remember { mutableStateOf(user.pets) }
    var drinking by remember { mutableStateOf(user.drinking) }
    var smoking by remember { mutableStateOf(user.smoking) }
    var workout by remember { mutableStateOf(user.workout) }
    var socialMedia by remember { mutableStateOf(user.socialMedia) }

    // Real-Time Firestore Bound Profile Command Hub states (Zero Dummy Data)
    var activeSubScreen by remember { mutableStateOf("main") } // "main", "blocked_list", "backpack", "followers", "level_details", "badge_rules"
    var liveBlockedUserIds by remember(user.uid) { mutableStateOf(user.blockedUserIds) }
    var blockedProfilesList by remember(user.uid) { mutableStateOf<List<UserProfile>>(emptyList()) }
    var isLoadingBlocked by remember { mutableStateOf(false) }

    var liveFollowerCount by remember(user.uid) { mutableStateOf(user.followerCount) }
    var liveFollowingCount by remember(user.uid) { mutableStateOf(user.followingCount) }
    var liveFollowersRecords by remember(user.uid) { mutableStateOf<List<FollowerRecord>>(emptyList()) }
    var liveWealthXp by remember(user.uid) { mutableLongStateOf(user.wealthXp) }
    var liveWealthLevel by remember(user.uid) { mutableStateOf(user.getEffectiveWealthLevel()) }
    var liveCharmLevel by remember(user.uid) { mutableStateOf(user.charmLevel.coerceAtLeast(1)) }
    var livePkLevel by remember(user.uid) { mutableStateOf(user.pkLevel.coerceAtLeast(1)) }
    var liveDiamonds by remember(user.uid) { mutableLongStateOf(user.diamonds) }
    var liveCoins by remember(user.uid) { mutableLongStateOf(user.coins) }
    var liveCountry by remember(user.uid) { mutableStateOf("India") }
    var liveOnlinePermission by remember(user.uid) { mutableStateOf("Everyone") }
    var liveRoomInvitePermission by remember(user.uid) { mutableStateOf("Everyone") }
    var liveOwnedFrames by remember(user.uid) { mutableStateOf(user.ownedFrames) }
    var liveOwnedMicEffects by remember(user.uid) { mutableStateOf(user.ownedMicEffects) }
    var liveOwnedChatFrames by remember(user.uid) { mutableStateOf(user.ownedChatFrames) }
    var liveActiveFrame by remember(user.uid) { mutableStateOf(user.activeFrame) }
    var showCountryEditModal by remember { mutableStateOf(false) }

    // 1. Real-Time Firestore Listener on users/{user.uid}
    DisposableEffect(user.uid) {
        if (user.uid.isBlank()) return@DisposableEffect onDispose {}
        val userReg = db.collection("users").document(user.uid)
            .addSnapshotListener { snap, _ ->
                if (snap != null && snap.exists()) {
                    @Suppress("UNCHECKED_CAST")
                    liveBlockedUserIds = (snap.get("blockedUserIds") as? List<String>) ?: emptyList()
                    liveWealthXp = snap.getLong("wealthXp") ?: user.wealthXp
                    liveWealthLevel = maxOf(
                        (snap.getLong("wealthLevel") ?: 1L).toInt(),
                        LevelBadgeSystem.calculateLevelFromXp(liveWealthXp)
                    )
                    liveCharmLevel = (snap.getLong("charmLevel") ?: 1L).toInt().coerceAtLeast(1)
                    livePkLevel = (snap.getLong("pkLevel") ?: 1L).toInt().coerceAtLeast(1)
                    liveDiamonds = snap.getLong("diamonds") ?: 0L
                    liveCoins = snap.getLong("coins") ?: 0L
                    val c = snap.getString("country")?.takeIf { it.isNotBlank() }
                        ?: java.util.Locale.getDefault().displayCountry.ifBlank { "India" }
                    liveCountry = c
                    liveOnlinePermission = snap.getString("onlineStatusPermission")?.takeIf { it.isNotBlank() } ?: "Everyone"
                    liveRoomInvitePermission = snap.getString("roomInvitePermission")?.takeIf { it.isNotBlank() } ?: "Everyone"
                    @Suppress("UNCHECKED_CAST")
                    liveOwnedFrames = (snap.get("ownedFrames") as? List<String>) ?: emptyList()
                    @Suppress("UNCHECKED_CAST")
                    liveOwnedMicEffects = (snap.get("ownedMicEffects") as? List<String>) ?: emptyList()
                    @Suppress("UNCHECKED_CAST")
                    liveOwnedChatFrames = (snap.get("ownedChatFrames") as? List<String>) ?: emptyList()
                    liveActiveFrame = snap.getString("activeFrame") ?: ""
                }
            }
        val folReg = db.collection("users").document(user.uid).collection("followers")
            .addSnapshotListener { snap, _ ->
                if (snap != null) {
                    liveFollowerCount = snap.size()
                    liveFollowersRecords = snap.documents.mapNotNull { doc ->
                        try {
                            doc.toObject(FollowerRecord::class.java)
                        } catch (_: Exception) {
                            null
                        }
                    }
                }
            }
        val followingReg = db.collection("users").document(user.uid).collection("following")
            .addSnapshotListener { snap, _ ->
                if (snap != null) {
                    liveFollowingCount = snap.size()
                }
            }
        onDispose {
            userReg.remove()
            folReg.remove()
            followingReg.remove()
        }
    }

    // 2. Real-Time Resolution of Blocked User Profiles from Firestore
    LaunchedEffect(liveBlockedUserIds, activeSubScreen) {
        val distinctIds = liveBlockedUserIds.filter { it.isNotBlank() }.distinct()
        if (distinctIds.isEmpty()) {
            blockedProfilesList = emptyList()
            isLoadingBlocked = false
        } else if (activeSubScreen == "blocked_list") {
            isLoadingBlocked = true
            val loaded = mutableListOf<UserProfile>()
            distinctIds.forEach { bUid ->
                db.collection("users").document(bUid).get()
                    .addOnSuccessListener { doc ->
                        val prof = try {
                            doc.toObject(UserProfile::class.java)?.copy(uid = doc.id)
                        } catch (_: Exception) {
                            null
                        } ?: UserProfile(
                            uid = bUid,
                            userId = bUid.take(8),
                            name = doc.getString("name")?.takeIf { it.isNotBlank() } ?: "User (${bUid.take(6)})",
                            photo = doc.getString("photo") ?: ""
                        )
                        loaded.add(prof)
                        blockedProfilesList = loaded.distinctBy { it.uid }
                        isLoadingBlocked = false
                    }
                    .addOnFailureListener {
                        isLoadingBlocked = false
                    }
            }
        }
    }

    val isKeyboardOpen = WindowInsets.isImeVisible
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    // Obsidian & Royal Gold Theme Palette (Exact Match with Room Profile Command Hub)
    val obsidianBg = Color(0xFF0E0D15)
    val cardObsidian = Color(0xFF181624)
    val rowObsidian = Color(0xFF1E1C2E)
    val goldPrimary = Color(0xFFF5C451)
    val goldBorder = Color(0x66F5C451)
    val subtleBorder = Color(0x26FFFFFF)
    val mutedText = Color(0xFFA3A0B8)

    val displayUserId = remember(user.userId, user.uid) {
        user.userId.ifBlank {
            if (user.uid.length >= 8) user.uid.take(8).uppercase() else user.uid.ifBlank { "USER" }
        }
    }
    val (currLevelStartXp, nextLevelReqXp) = remember(liveWealthLevel) {
        LevelBadgeSystem.getXpThresholds(liveWealthLevel)
    }
    val xpSpan = (nextLevelReqXp - currLevelStartXp).coerceAtLeast(1L)
    val xpProgress = ((liveWealthXp - currLevelStartXp).coerceAtLeast(0L).toFloat() / xpSpan.toFloat()).coerceIn(0f, 1f)

    fun saveAllSettingsAndClose() {
        val updated = user.copy(
            hasBio = hasBio,
            locationName = locationName,
            maxDistanceKm = maxDistanceKm.toInt(),
            showFurtherAway = showFurtherAway,
            interestedIn = interestedIn,
            minAge = ageRangeStart.toInt(),
            maxAge = ageRangeEnd.toInt(),
            showOutsideAge = showOutsideAge,
            visibilityMode = visibilityMode,
            enableDiscovery = enableDiscovery,
            myMove = myMove,
            photoVerifiedChat = photoVerifiedChat,
            interests = interests,
            lookingFor = lookingFor,
            openTo = openTo,
            languages = languages,
            zodiac = zodiac,
            education = education,
            familyPlans = familyPlans,
            communicationStyle = communicationStyle,
            loveStyle = loveStyle,
            pets = pets,
            drinking = drinking,
            smoking = smoking,
            workout = workout,
            socialMedia = socialMedia,
            locationPrivacy = locationPrivacy,
            blockedUserIds = liveBlockedUserIds
        )
        onSave(updated)
    }

    Dialog(
        onDismissRequest = {
            if (isKeyboardOpen) {
                keyboardController?.hide()
                focusManager.clearFocus()
            } else if (activeSubScreen != "main") {
                activeSubScreen = "main"
            } else {
                onDismiss()
            }
        },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = true,
            decorFitsSystemWindows = false
        )
    ) {
        Scaffold(
            containerColor = obsidianBg,
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .navigationBarsPadding()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    keyboardController?.hide()
                    focusManager.clearFocus()
                },
            topBar = {
                Surface(
                    color = cardObsidian,
                    border = BorderStroke(0.8.dp, goldBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (activeSubScreen != "main") {
                            IconButton(
                                onClick = { activeSubScreen = "main" },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Back",
                                    tint = goldPrimary
                                )
                            }
                        } else {
                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Close",
                                    tint = goldPrimary
                                )
                            }
                        }

                        Text(
                            text = when (activeSubScreen) {
                                "blocked_list" -> "Blocked list"
                                "backpack" -> "My Backpack & Frames"
                                "followers" -> "Followers ($liveFollowerCount)"
                                "level_details" -> "Personal Level & XP"
                                "badge_rules" -> "Personal Badge Rules"
                                else -> "Profile Command & Settings"
                            },
                            color = goldPrimary,
                            fontSize = 16.5.sp,
                            fontWeight = FontWeight.ExtraBold
                        )

                        IconButton(
                            onClick = { saveAllSettingsAndClose() },
                            modifier = Modifier
                                .size(34.dp)
                                .background(
                                    Brush.linearGradient(listOf(Color(0xFFFFE082), goldPrimary, Color(0xFFB47B12))),
                                    CircleShape
                                )
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Save",
                                tint = Color(0xFF140F04),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        ) { paddingValues ->
            // =========================================================================
            // SUB-SCREEN 1: REAL-TIME BLOCKED LIST (MANAGE & UNBLOCK USERS IN FIRESTORE)
            // =========================================================================
            if (activeSubScreen == "blocked_list") {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = cardObsidian,
                        border = BorderStroke(1.dp, goldBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "🚫 Real-Time Blocked Users (${liveBlockedUserIds.distinct().size})",
                                    color = goldPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = "Blocked users cannot send you messages, call you, or see you in Discovery.",
                                    color = mutedText,
                                    fontSize = 11.5.sp
                                )
                            }
                        }
                    }

                    val distinctBlocked = liveBlockedUserIds.filter { it.isNotBlank() }.distinct()
                    if (isLoadingBlocked) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("Loading real-time blocked list...", color = mutedText, fontSize = 13.sp)
                        }
                    } else if (distinctBlocked.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("🛡️", fontSize = 36.sp)
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Your Blocked List is empty",
                                    color = Color.White,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Any user you block from Chats, Profiles, or Rooms will appear here in real time.",
                                    color = mutedText,
                                    fontSize = 12.sp,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(distinctBlocked, key = { it }) { bUid ->
                                val resolvedProfile = blockedProfilesList.find { it.uid == bUid }
                                val bName = resolvedProfile?.name?.takeIf { it.isNotBlank() } ?: "User (${bUid.take(6)})"
                                val bPhoto = resolvedProfile?.photo.orEmpty()
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = rowObsidian,
                                    border = BorderStroke(1.dp, subtleBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            AsyncImage(
                                                model = bPhoto.ifBlank { "https://images.unsplash.com/photo-1534528741775-53994a69daeb" },
                                                contentDescription = bName,
                                                modifier = Modifier
                                                    .size(38.dp)
                                                    .clip(CircleShape)
                                                    .border(1.dp, goldPrimary, CircleShape),
                                                contentScale = ContentScale.Crop
                                            )
                                            Column {
                                                Text(
                                                    text = bName,
                                                    color = Color.White,
                                                    fontSize = 13.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "Blocked • ID: ${bUid.take(8).uppercase()}",
                                                    color = Color(0xFFFF6B6B),
                                                    fontSize = 11.sp
                                                )
                                            }
                                        }
                                        Button(
                                            onClick = {
                                                val updatedList = liveBlockedUserIds.filter { it != bUid }
                                                liveBlockedUserIds = updatedList
                                                if (user.uid.isNotBlank()) {
                                                    db.collection("users").document(user.uid)
                                                        .update("blockedUserIds", updatedList)
                                                }
                                                Toast.makeText(context, "✅ Unblocked $bName", Toast.LENGTH_SHORT).show()
                                            },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = goldPrimary,
                                                contentColor = Color.Black
                                            ),
                                            shape = RoundedCornerShape(10.dp),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                        ) {
                                            Text("Unblock", fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            // =========================================================================
            // SUB-SCREEN 2: MY BACKPACK & OWNED FRAMES (100% REAL-TIME FIRESTORE)
            // =========================================================================
            else if (activeSubScreen == "backpack") {
                val allItems = liveOwnedFrames.map { Triple("frame", it, "Avatar Frame: $it") } +
                    liveOwnedMicEffects.map { Triple("mic", it, "Mic Wave Effect: $it") } +
                    liveOwnedChatFrames.map { Triple("chat", it, "VIP Chat Frame: $it") }
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (allItems.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                text = "Your Backpack is currently empty.\nAny Avatar Frames, Chat Frames, or Mic Effects you unlock in real time will appear here.",
                                color = mutedText,
                                fontSize = 13.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(allItems) { (type, itemId, label) ->
                                val isEquipped = (type == "frame" && liveActiveFrame == itemId)
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = rowObsidian,
                                    border = BorderStroke(1.dp, if (isEquipped) goldPrimary else goldBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "🎒 $label",
                                            color = Color.White,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (type == "frame") {
                                            Button(
                                                onClick = {
                                                    val nextFrame = if (isEquipped) "" else itemId
                                                    liveActiveFrame = nextFrame
                                                    if (user.uid.isNotBlank()) {
                                                        db.collection("users").document(user.uid)
                                                            .update("activeFrame", nextFrame)
                                                    }
                                                    Toast.makeText(
                                                        context,
                                                        if (nextFrame.isBlank()) "Frame unequipped" else "Equipped $itemId!",
                                                        Toast.LENGTH_SHORT
                                                    ).show()
                                                },
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = if (isEquipped) Color(0xFF282012) else goldPrimary,
                                                    contentColor = if (isEquipped) goldPrimary else Color.Black
                                                ),
                                                shape = RoundedCornerShape(10.dp),
                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                                            ) {
                                                Text(
                                                    text = if (isEquipped) "Equipped ✓" else "Wear",
                                                    fontSize = 11.5.sp,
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
            // =========================================================================
            // SUB-SCREEN 3: REAL-TIME FOLLOWERS LIST
            // =========================================================================
            else if (activeSubScreen == "followers") {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                        .padding(16.dp)
                ) {
                    if (liveFollowersRecords.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("No followers yet.", color = mutedText, fontSize = 13.5.sp)
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(liveFollowersRecords) { fol ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = rowObsidian,
                                    border = BorderStroke(1.dp, subtleBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        AsyncImage(
                                            model = fol.photo.ifBlank { "https://images.unsplash.com/photo-1534528741775-53994a69daeb" },
                                            contentDescription = fol.name,
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(CircleShape)
                                                .border(1.dp, goldPrimary, CircleShape),
                                            contentScale = ContentScale.Crop
                                        )
                                        Text(
                                            text = fol.name.ifBlank { "Member" },
                                            color = Color.White,
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            // =========================================================================
            // SUB-SCREEN 4: PERSONAL LEVEL & XP PROGRESSION (REAL-TIME FIRESTORE)
            // =========================================================================
            else if (activeSubScreen == "level_details") {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = cardObsidian,
                            border = BorderStroke(1.2.dp, goldBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "🛡️ Personal Wealth Level: Lv.$liveWealthLevel",
                                    color = goldPrimary,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = "Current XP: $liveWealthXp / $nextLevelReqXp EXP ➔ Next: Lv.${(liveWealthLevel + 1).coerceAtMost(100)}",
                                    color = Color.White,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(Color(0xFF2C283E))
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(xpProgress.coerceAtLeast(0.04f))
                                            .height(8.dp)
                                            .clip(RoundedCornerShape(50))
                                            .background(
                                                Brush.horizontalGradient(
                                                    listOf(Color(0xFFFFE082), goldPrimary, Color(0xFF9333EA))
                                                )
                                            )
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("• Broadcaster Charm Level: Lv.$liveCharmLevel", color = Color.White, fontSize = 12.5.sp)
                                Text("• PK Battle Swords Level: Lv.$livePkLevel", color = Color.White, fontSize = 12.5.sp)
                                Text("• Live Wallet: $liveDiamonds 💎 Diamonds • $liveCoins 🪙 Coins", color = goldPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
            // =========================================================================
            // SUB-SCREEN 5: PERSONAL BADGE RULES
            // =========================================================================
            else if (activeSubScreen == "badge_rules") {
                val badgeRules = listOf(
                    "1. What is Personal Badge?" to "Your Personal Badge represents your real-time Wealth Level (Lv.$liveWealthLevel), Broadcaster Charm Level (Lv.$liveCharmLevel), and PK Battle Level (Lv.$livePkLevel) across LiveTogather.",
                    "2. How do I level up my badge?" to "Send gifts in rooms, stay active on mics, win PK battles, and complete daily room tasks to automatically upgrade your badge tier in real time.",
                    "3. Where is my badge displayed?" to "Your active badge is displayed on your Profile card, in Audio & Video room comment streams, on mic seats, and on leaderboards."
                )
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(badgeRules) { (t, b) ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = cardObsidian,
                            border = BorderStroke(1.dp, goldBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(t, color = goldPrimary, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(b, color = Color.White.copy(alpha = 0.9f), fontSize = 12.5.sp, lineHeight = 17.sp)
                            }
                        }
                    }
                }
            }
            // =========================================================================
            // MAIN PROFILE SETTINGS SCREEN (OBSIDIAN & ROYAL GOLD COMMAND HUB + ALL EXISTING SETTINGS)
            // =========================================================================
            else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // 1. TOP PROFILE COMMAND HEADER CARD (Matches Room Profile Header Card!)
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = cardObsidian,
                            border = BorderStroke(1.2.dp, goldBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(66.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .border(1.5.dp, goldPrimary, RoundedCornerShape(16.dp))
                                ) {
                                    AsyncImage(
                                        model = user.photo.ifBlank { "https://images.unsplash.com/photo-1534528741775-53994a69daeb" },
                                        contentDescription = user.name,
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Crop
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = user.name.ifBlank { "LiveTogather Member" },
                                        color = Color.White,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.clickable {
                                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
                                            clipboard?.setPrimaryClip(android.content.ClipData.newPlainText("User ID", displayUserId))
                                            Toast.makeText(context, "Copied ID: $displayUserId", Toast.LENGTH_SHORT).show()
                                        }
                                    ) {
                                        Text(
                                            text = "ID: $displayUserId",
                                            color = mutedText,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                        Text(text = "📋", fontSize = 11.sp)
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = Color(0xFF282012),
                                            border = BorderStroke(1.dp, goldPrimary),
                                            modifier = Modifier.clickable { activeSubScreen = "badge_rules" }
                                        ) {
                                            Text(
                                                text = "🛡️ Lv.$liveWealthLevel",
                                                color = goldPrimary,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = rowObsidian,
                                            border = BorderStroke(1.dp, subtleBorder)
                                        ) {
                                            Text(
                                                text = "💎 $liveDiamonds",
                                                color = Color.White,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 2. PERSONAL LEVEL PROGRESS BAR CARD (Matches Room Level Progress Bar Card!)
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = cardObsidian,
                            border = BorderStroke(1.dp, goldBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { activeSubScreen = "level_details" }
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Level",
                                        color = goldPrimary,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .border(1.dp, mutedText, CircleShape)
                                            .clickable { activeSubScreen = "level_details" },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text("?", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text("LV.$liveWealthLevel", color = goldPrimary, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(8.dp)
                                            .clip(RoundedCornerShape(50))
                                            .background(Color(0xFF2C283E))
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(xpProgress.coerceAtLeast(0.05f))
                                                .height(8.dp)
                                                .clip(RoundedCornerShape(50))
                                                .background(
                                                    Brush.horizontalGradient(
                                                        listOf(Color(0xFFFFE082), goldPrimary, Color(0xFF9333EA))
                                                    )
                                                )
                                        )
                                    }
                                    Text("LV.${(liveWealthLevel + 1).coerceAtMost(100)}", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                                Spacer(modifier = Modifier.height(5.dp))
                                Text(
                                    text = "$liveWealthXp / $nextLevelReqXp EXP",
                                    color = Color.White.copy(alpha = 0.88f),
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }

                    // 3. REAL-TIME ACCOUNT & PRIVACY COMMAND HUB ROWS (Matches Room Profile Settings Rows!)
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            // Row A: Blocked list (Real-Time Firestore)
                            val blockedCount = liveBlockedUserIds.filter { it.isNotBlank() }.distinct().size
                            ProfileCommandSettingRow(
                                label = "Blocked list",
                                valueText = if (blockedCount > 0) "View Blocked ($blockedCount)" else "View Blocked (0)",
                                valueColor = if (blockedCount > 0) Color(0xFFFF6B6B) else Color.White.copy(alpha = 0.88f),
                                onClick = { activeSubScreen = "blocked_list" }
                            )

                            // Row B: My backpack & frames (Real-Time Firestore)
                            val totalBackpackCount = liveOwnedFrames.size + liveOwnedMicEffects.size + liveOwnedChatFrames.size
                            ProfileCommandSettingRow(
                                label = "My backpack",
                                valueText = "$totalBackpackCount items",
                                onClick = { activeSubScreen = "backpack" }
                            )

                            // Row C: Follower & Following (Real-Time Firestore)
                            ProfileCommandSettingRow(
                                label = "Follower",
                                valueText = "$liveFollowerCount Followers • $liveFollowingCount Following",
                                onClick = { activeSubScreen = "followers" }
                            )

                            // Row D: Country (Real-Time Firestore)
                            val countryFlag = when {
                                liveCountry.equals("India", true) -> "🇮🇳"
                                liveCountry.equals("USA", true) || liveCountry.equals("United States", true) -> "🇺🇸"
                                liveCountry.equals("UK", true) || liveCountry.equals("United Kingdom", true) -> "🇬🇧"
                                else -> "🌍"
                            }
                            ProfileCommandSettingRow(
                                label = "Country",
                                valueText = "$countryFlag $liveCountry",
                                onClick = { showCountryEditModal = true }
                            )

                            // Row E: Personal badge & rules
                            ProfileCommandSettingRow(
                                label = "Personal badge",
                                valueText = "🛡️ Lv.$liveWealthLevel",
                                valueColor = goldPrimary,
                                onClick = { activeSubScreen = "badge_rules" }
                            )

                            // Row F: Online status permission (Everyone / Friends / Hidden)
                            ProfileCommandSettingRow(
                                label = "Online status permission",
                                valueText = liveOnlinePermission,
                                onClick = {
                                    val next = when (liveOnlinePermission) {
                                        "Everyone" -> "Friends"
                                        "Friends" -> "Hidden"
                                        else -> "Everyone"
                                    }
                                    liveOnlinePermission = next
                                    if (user.uid.isNotBlank()) {
                                        db.collection("users").document(user.uid)
                                            .update("onlineStatusPermission", next)
                                    }
                                    Toast.makeText(context, "Online status permission: $next", Toast.LENGTH_SHORT).show()
                                }
                            )

                            // Row G: Room & Mic invite permission (Everyone / Friends / No One)
                            ProfileCommandSettingRow(
                                label = "Room invite permission",
                                valueText = liveRoomInvitePermission,
                                onClick = {
                                    val next = when (liveRoomInvitePermission) {
                                        "Everyone" -> "Friends"
                                        "Friends" -> "No One"
                                        else -> "Everyone"
                                    }
                                    liveRoomInvitePermission = next
                                    if (user.uid.isNotBlank()) {
                                        db.collection("users").document(user.uid)
                                            .update("roomInvitePermission", next)
                                    }
                                    Toast.makeText(context, "Room invite permission: $next", Toast.LENGTH_SHORT).show()
                                }
                            )
                        }
                    }

                    // 4. EXISTING PROFILE ATTRIBUTES SECTION (100% Preserved, Restyled in Obsidian & Royal Gold)
                    item {
                        Text(
                            text = "Profile Attributes & Lifestyle",
                            color = goldPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(top = 6.dp, bottom = 4.dp)
                        )
                        Surface(
                            color = cardObsidian,
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.dp, goldBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Has a Bio", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                    Switch(
                                        checked = hasBio,
                                        onCheckedChange = { hasBio = it },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = Color.Black,
                                            checkedTrackColor = goldPrimary
                                        )
                                    )
                                }

                                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = subtleBorder)

                                SettingsAttributeRow("Interests", interests, SETTINGS_TOPIC_OPTIONS["Interests"] ?: emptyList()) { interests = it }
                                SettingsAttributeRow("Looking for", lookingFor, SETTINGS_TOPIC_OPTIONS["Looking for"] ?: emptyList()) { lookingFor = it }
                                SettingsAttributeRow("Open to...", openTo, SETTINGS_TOPIC_OPTIONS["Open to..."] ?: emptyList()) { openTo = it }
                                SettingsAttributeRow("Add languages", languages, SETTINGS_TOPIC_OPTIONS["Add languages"] ?: emptyList()) { languages = it }
                                SettingsAttributeRow("Zodiac", zodiac, SETTINGS_TOPIC_OPTIONS["Zodiac"] ?: emptyList()) { zodiac = it }
                                SettingsAttributeRow("Education", education, SETTINGS_TOPIC_OPTIONS["Education"] ?: emptyList()) { education = it }
                                SettingsAttributeRow("Family Plans", familyPlans, SETTINGS_TOPIC_OPTIONS["Family Plans"] ?: emptyList()) { familyPlans = it }
                                SettingsAttributeRow("Communication Style", communicationStyle, SETTINGS_TOPIC_OPTIONS["Communication Style"] ?: emptyList()) { communicationStyle = it }
                                SettingsAttributeRow("Love Style", loveStyle, SETTINGS_TOPIC_OPTIONS["Love Style"] ?: emptyList()) { loveStyle = it }
                                SettingsAttributeRow("Pets", pets, SETTINGS_TOPIC_OPTIONS["Pets"] ?: emptyList()) { pets = it }
                                SettingsAttributeRow("Drinking", drinking, SETTINGS_TOPIC_OPTIONS["Drinking"] ?: emptyList()) { drinking = it }
                                SettingsAttributeRow("Smoking", smoking, SETTINGS_TOPIC_OPTIONS["Smoking"] ?: emptyList()) { smoking = it }
                                SettingsAttributeRow("Workout", workout, SETTINGS_TOPIC_OPTIONS["Workout"] ?: emptyList()) { workout = it }
                                SettingsAttributeRow("Social Media", socialMedia, SETTINGS_TOPIC_OPTIONS["Social Media"] ?: emptyList()) { socialMedia = it }
                            }
                        }
                    }

                    // 5. EXISTING DISCOVERY SECTION (100% Preserved, Restyled in Obsidian & Royal Gold)
                    item {
                        Text(
                            text = "Discovery & Location",
                            color = goldPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(top = 6.dp, bottom = 4.dp)
                        )
                        Surface(
                            color = cardObsidian,
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.dp, goldBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onOpenLocationSetup() },
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Location & Area", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                        Text("Tap to change real GPS location & area.", color = mutedText, fontSize = 11.sp)
                                    }
                                    Text("📍 $locationName ✏️", color = goldPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                // Location Privacy Controls (Public / Friends / Only Me)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Location Privacy", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
                                        Text("Who can see your location", color = mutedText, fontSize = 10.5.sp)
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                        listOf(
                                            "public" to "🌐 Public",
                                            "friends" to "👥 Friends",
                                            "only_me" to "🔒 Only Me"
                                        ).forEach { (key, lbl) ->
                                            val isSel = locationPrivacy == key
                                            Surface(
                                                color = if (isSel) Color(0xFF282012) else rowObsidian,
                                                border = BorderStroke(1.dp, if (isSel) goldPrimary else subtleBorder),
                                                shape = RoundedCornerShape(8.dp),
                                                modifier = Modifier.clickable { locationPrivacy = key }
                                            ) {
                                                Text(
                                                    text = lbl,
                                                    color = if (isSel) goldPrimary else Color.White.copy(alpha = 0.8f),
                                                    fontSize = 10.sp,
                                                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                                )
                                            }
                                        }
                                    }
                                }

                                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = subtleBorder)

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Maximum Distance", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                    Text("${maxDistanceKm.toInt()} km", color = goldPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                }
                                Slider(
                                    value = maxDistanceKm,
                                    onValueChange = { maxDistanceKm = it },
                                    valueRange = 10f..120f,
                                    colors = SliderDefaults.colors(
                                        thumbColor = goldPrimary,
                                        activeTrackColor = goldPrimary,
                                        inactiveTrackColor = Color(0xFF2C283E)
                                    )
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Show people further away if I run out of profiles to see.", color = mutedText, fontSize = 11.5.sp, modifier = Modifier.weight(1f))
                                    Switch(
                                        checked = showFurtherAway,
                                        onCheckedChange = { showFurtherAway = it },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = Color.Black,
                                            checkedTrackColor = goldPrimary
                                        )
                                    )
                                }

                                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = subtleBorder)

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Interested In", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        listOf("Women", "Men", "Everyone").forEach { opt ->
                                            val isSel = interestedIn == opt
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = if (isSel) Color(0xFF282012) else rowObsidian,
                                                border = BorderStroke(1.dp, if (isSel) goldPrimary else subtleBorder),
                                                modifier = Modifier.clickable { interestedIn = opt }
                                            ) {
                                                Text(
                                                    text = opt,
                                                    color = if (isSel) goldPrimary else Color.White.copy(alpha = 0.8f),
                                                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                                                    fontSize = 12.sp,
                                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                                )
                                            }
                                        }
                                    }
                                }

                                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = subtleBorder)

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Age Range", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                    Text("${ageRangeStart.toInt()} - ${ageRangeEnd.toInt()}", color = goldPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                }
                                Slider(
                                    value = ageRangeEnd,
                                    onValueChange = { ageRangeEnd = it },
                                    valueRange = 21f..50f,
                                    colors = SliderDefaults.colors(
                                        thumbColor = goldPrimary,
                                        activeTrackColor = goldPrimary,
                                        inactiveTrackColor = Color(0xFF2C283E)
                                    )
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Show people slightly out of my preferred range if I run out of profiles to see", color = mutedText, fontSize = 11.5.sp, modifier = Modifier.weight(1f))
                                    Switch(
                                        checked = showOutsideAge,
                                        onCheckedChange = { showOutsideAge = it },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = Color.Black,
                                            checkedTrackColor = goldPrimary
                                        )
                                    )
                                }
                            }
                        }
                    }

                    // 6. EXISTING VISIBILITY SECTION (100% Preserved, Restyled in Obsidian & Royal Gold)
                    item {
                        Text(
                            text = "Control my visibility",
                            color = goldPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(top = 6.dp, bottom = 4.dp)
                        )
                        Surface(
                            color = cardObsidian,
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.dp, goldBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { visibilityMode = "Standard" },
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Standard", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                        Text("You will be discoverable in the card stack.", color = mutedText, fontSize = 11.5.sp)
                                    }
                                    if (visibilityMode == "Standard") {
                                        Icon(Icons.Default.Check, contentDescription = null, tint = goldPrimary)
                                    }
                                }

                                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = subtleBorder)

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { visibilityMode = "Incognito" },
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text("Incognito", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                "PLUS",
                                                color = Color.Black,
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                modifier = Modifier
                                                    .background(goldPrimary, RoundedCornerShape(4.dp))
                                                    .padding(horizontal = 5.dp, vertical = 1.dp)
                                            )
                                        }
                                        Text("You will be discoverable only by people you Like.", color = mutedText, fontSize = 11.5.sp)
                                    }
                                    if (visibilityMode == "Incognito") {
                                        Icon(Icons.Default.Check, contentDescription = null, tint = goldPrimary)
                                    }
                                }
                            }
                        }
                    }

                    // 7. EXISTING ENABLE DISCOVERY & MESSAGE CONTROLS + PRIVACY POLICY (100% Preserved, Restyled in Obsidian & Royal Gold)
                    item {
                        Text(
                            text = "Enable Discovery",
                            color = goldPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(top = 6.dp, bottom = 4.dp)
                        )
                        Surface(
                            color = cardObsidian,
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.dp, goldBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Enable Discovery", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                    Switch(
                                        checked = enableDiscovery,
                                        onCheckedChange = { enableDiscovery = it },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = Color.Black,
                                            checkedTrackColor = goldPrimary
                                        )
                                    )
                                }
                                Text(
                                    "When turned off, your profile will be hidden from the card stack and Discovery will be disabled. People you have already Liked may still see and match with you.",
                                    color = mutedText,
                                    fontSize = 11.5.sp
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "Control who messages you",
                            color = goldPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Spacer(modifier = Modifier.height(6.dp))

                        Surface(
                            color = cardObsidian,
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.dp, goldBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("My Move", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                        Text("Message your matches first to initiate conversation. They won't be able to message you until you do.", color = mutedText, fontSize = 11.5.sp)
                                    }
                                    Switch(
                                        checked = myMove,
                                        onCheckedChange = { myMove = it },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = Color.Black,
                                            checkedTrackColor = goldPrimary
                                        )
                                    )
                                }

                                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = subtleBorder)

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Photo Verified Chat", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                        Text("Photo Verified members can enable this to only receive messages from other Photo Verified profiles.", color = mutedText, fontSize = 11.5.sp)
                                    }
                                    Switch(
                                        checked = photoVerifiedChat,
                                        onCheckedChange = { photoVerifiedChat = it },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = Color.Black,
                                            checkedTrackColor = goldPrimary
                                        )
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "Payment Support",
                            color = goldPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Spacer(modifier = Modifier.height(6.dp))

                        Surface(
                            color = cardObsidian,
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.dp, goldBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { showPaymentHelplineChat = true },
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.SupportAgent,
                                            contentDescription = null,
                                            tint = Color(0xFF22D3EE),
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column {
                                            Text(
                                                text = "💳 Payment Helpline (Live Chat)",
                                                color = Color.White,
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 14.sp
                                            )
                                            Text(
                                                text = "Failed payments, withdrawals, UPI & refund help",
                                                color = mutedText,
                                                fontSize = 11.5.sp
                                            )
                                        }
                                    }

                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
                                        contentDescription = null,
                                        tint = goldPrimary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "Legal & Policies",
                            color = goldPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Spacer(modifier = Modifier.height(6.dp))

                        Surface(
                            color = cardObsidian,
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.dp, goldBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            onDismiss()
                                            onOpenPrivacyPolicy()
                                        },
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.Security,
                                            contentDescription = null,
                                            tint = goldPrimary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column {
                                            Text(
                                                text = "Privacy Policy",
                                                color = Color.White,
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 14.sp
                                            )
                                            Text(
                                                text = "How AYAD Creations protects your data",
                                                color = mutedText,
                                                fontSize = 11.5.sp
                                            )
                                        }
                                    }

                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
                                        contentDescription = null,
                                        tint = goldPrimary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(30.dp))
                    }
                }
            }
        }
    }

    if (showPaymentHelplineChat) {
        PaymentHelplineChatDialog(
            currentUser = user,
            db = db,
            onDismiss = { showPaymentHelplineChat = false }
        )
    }

    if (showCountryEditModal) {
        val detectedCountryName = remember(user.latitude, user.longitude) {
            val fromGeocoder = try {
                if (user.latitude != 0.0 || user.longitude != 0.0) {
                    @Suppress("DEPRECATION")
                    val addrs = android.location.Geocoder(context, java.util.Locale.ENGLISH)
                        .getFromLocation(user.latitude, user.longitude, 1)
                    addrs?.firstOrNull()?.countryName?.takeIf { it.isNotBlank() }
                } else null
            } catch (_: Exception) {
                null
            }
            val fromTelephony = try {
                val tm = context.getSystemService(android.content.Context.TELEPHONY_SERVICE) as? android.telephony.TelephonyManager
                val iso = tm?.networkCountryIso?.takeIf { it.isNotBlank() } ?: tm?.simCountryIso?.takeIf { it.isNotBlank() }
                if (!iso.isNullOrBlank()) java.util.Locale("", iso).getDisplayCountry(java.util.Locale.ENGLISH).takeIf { it.isNotBlank() } else null
            } catch (_: Exception) {
                null
            }
            fromGeocoder ?: fromTelephony ?: java.util.Locale.getDefault().getDisplayCountry(java.util.Locale.ENGLISH).ifBlank { "India" }
        }

        val worldCountries = remember(detectedCountryName) {
            val baseList = listOf(
                "India" to "🇮🇳",
                "United States" to "🇺🇸",
                "United Kingdom" to "🇬🇧",
                "United Arab Emirates" to "🇦🇪",
                "Saudi Arabia" to "🇸🇦",
                "Canada" to "🇨🇦",
                "Australia" to "🇦🇺",
                "Singapore" to "🇸🇬",
                "Malaysia" to "🇲🇾",
                "Nepal" to "🇳🇵",
                "Bangladesh" to "🇧🇩",
                "Pakistan" to "🇵🇰",
                "Indonesia" to "🇮🇩",
                "Philippines" to "🇵🇭",
                "Germany" to "🇩🇪",
                "France" to "🇫🇷",
                "Japan" to "🇯🇵",
                "South Korea" to "🇰🇷",
                "Brazil" to "🇧🇷",
                "South Africa" to "🇿🇦"
            )
            // Put detected GPS country at the very top
            baseList.sortedByDescending { it.first.equals(detectedCountryName, ignoreCase = true) }
        }

        // Auto-sync user's country strictly to navigation/GPS detected country on open
        LaunchedEffect(detectedCountryName) {
            if (detectedCountryName.isNotBlank() && !liveCountry.equals(detectedCountryName, ignoreCase = true)) {
                liveCountry = detectedCountryName
                if (user.uid.isNotBlank()) {
                    db.collection("users").document(user.uid).update("country", detectedCountryName)
                }
            }
        }

        Dialog(onDismissRequest = { showCountryEditModal = false }) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = cardObsidian,
                border = BorderStroke(1.2.dp, goldPrimary)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Country (Auto-Detected by Navigation)", color = goldPrimary, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                    Text(
                        text = "📍 Navigation Location: $detectedCountryName (Locked to your real GPS region)",
                        color = Color(0xFF4ADE80),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 300.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(worldCountries) { (cName, cFlag) ->
                            val isCurrentNavCountry = cName.equals(detectedCountryName, ignoreCase = true)
                            val isSelected = liveCountry.equals(cName, ignoreCase = true)
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) Color(0xFF282012) else rowObsidian,
                                border = BorderStroke(1.dp, if (isSelected) goldPrimary else subtleBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (isCurrentNavCountry) {
                                            liveCountry = detectedCountryName
                                            if (user.uid.isNotBlank()) {
                                                db.collection("users").document(user.uid).update("country", detectedCountryName)
                                            }
                                            Toast.makeText(context, "📍 Country synced via Navigation: $detectedCountryName", Toast.LENGTH_SHORT).show()
                                            showCountryEditModal = false
                                        } else {
                                            Toast.makeText(
                                                context,
                                                "📍 Navigation Locked: You are currently in $detectedCountryName. Other countries cannot be selected.",
                                                Toast.LENGTH_LONG
                                            ).show()
                                        }
                                    }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "$cFlag  $cName",
                                        color = if (isCurrentNavCountry) Color.White else mutedText.copy(alpha = 0.55f),
                                        fontSize = 13.sp,
                                        fontWeight = if (isCurrentNavCountry) FontWeight.ExtraBold else FontWeight.Medium
                                    )
                                    Text(
                                        text = if (isCurrentNavCountry) "📍 Auto GPS Active" else "🔒 Region Locked",
                                        color = if (isCurrentNavCountry) goldPrimary else mutedText.copy(alpha = 0.5f),
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        Button(
                            onClick = { showCountryEditModal = false },
                            colors = ButtonDefaults.buttonColors(containerColor = goldPrimary, contentColor = Color.Black)
                        ) {
                            Text("Done", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileCommandSettingRow(
    label: String,
    valueText: String = "",
    valueColor: Color = Color.White.copy(alpha = 0.88f),
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFF1E1C2E),
        border = BorderStroke(1.dp, Color(0x26FFFFFF)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                color = Color.White,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (valueText.isNotBlank()) {
                    Text(
                        text = valueText,
                        color = valueColor,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = null,
                    tint = Color(0xFFA3A0B8),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

// -------------------------------------------------------------
// SETTINGS ATTRIBUTE ROW WITH SELECTION DIALOG
// -------------------------------------------------------------
@Composable
fun SettingsAttributeRow(
    title: String,
    currentValue: String,
    options: List<String> = emptyList(),
    onValueChange: (String) -> Unit
) {
    var showSelectionDialog by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { showSelectionDialog = true }
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, color = Color.White, fontSize = 14.sp)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = currentValue.ifBlank { "Select" },
                color = Color.Gray,
                fontSize = 13.sp,
                maxLines = 1
            )
            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = Color.LightGray)
        }
    }

    if (showSelectionDialog) {
        SettingsTopicSelectionDialog(
            title = title,
            currentValue = currentValue,
            options = options.ifEmpty { listOf(currentValue) },
            onDismiss = { showSelectionDialog = false },
            onSelect = { selected ->
                onValueChange(selected)
                showSelectionDialog = false
            }
        )
    }
}

@Composable
fun SettingsTopicSelectionDialog(
    title: String,
    currentValue: String,
    options: List<String>,
    onDismiss: () -> Unit,
    onSelect: (String) -> Unit
) {
    var customText by remember { mutableStateOf("") }
    var showCustomInput by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.75f),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF160A29)),
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.2.dp, Color(0xFFC084FC).copy(alpha = 0.5f))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Select $title",
                        color = Color.White,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = Color(0xFFC084FC))
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = Color(0xFFEEEEEE))

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(options) { option ->
                        val isSelected = option.equals(currentValue, ignoreCase = true)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isSelected) Color(0xFFFFECEE) else Color.Transparent)
                                .clickable { onSelect(option) }
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = option,
                                color = if (isSelected) Color.Red else Color.Black,
                                fontSize = 14.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                            )
                            if (isSelected) {
                                Icon(Icons.Default.Check, contentDescription = null, tint = Color.Red, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = Color(0xFFEEEEEE))

                if (showCustomInput) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = customText,
                            onValueChange = { customText = it },
                            placeholder = { Text("Enter custom $title...", fontSize = 12.sp) },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.Black,
                                unfocusedTextColor = Color.Black
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                if (customText.isNotBlank()) {
                                    onSelect(customText.trim())
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color.Red)
                        ) {
                            Text("Save")
                        }
                    }
                } else {
                    TextButton(
                        onClick = { showCustomInput = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("+ Type Custom Option", color = Color.Red, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------
// NOTIFICATIONS DIALOG
// -------------------------------------------------------------
@Composable
fun NotificationsDialog(
    notifications: List<NotificationItem>,
    currentUserId: String = "",
    onDismiss: () -> Unit,
    onNotificationRead: ((String) -> Unit)? = null,
    onOpenRoom: ((String) -> Unit)? = null,
    onOpenChat: ((String) -> Unit)? = null,
    onOpenAdmin: ((Int) -> Unit)? = null,
    onOpenInbox: (() -> Unit)? = null,
    onOpenProfile: (() -> Unit)? = null,
    onMarkAllRead: () -> Unit
) {
    val context = LocalContext.current
    val inboxOnlyTypes = remember { setOf("gift_reward", "creator_earning", "gift_received", "level_up", "assistant_reward") }
    var notifFilter by remember { mutableStateOf("All") } // "All" or "Unread"
    val locallySeenIds = remember { mutableStateListOf<String>() }

    // Same recency-first logic as Inbox: newest notification ALWAYS #1 TOP
    val allVisible = notifications
        .filter { it.type.lowercase() !in inboxOnlyTypes }
        .sortedByDescending { it.timestamp }
    val visibleNotifications = if (notifFilter == "Unread") {
        allVisible.filter { !it.isRead && it.id !in locallySeenIds }
    } else {
        allVisible
    }

    // Same instant-seen sync logic as Inbox: entering Notifications clears unread state cleanly in Firestore & UI
    LaunchedEffect(allVisible.size) {
        val unseen = allVisible.filter { !it.isRead && it.id.isNotBlank() && it.id !in locallySeenIds }
        if (unseen.isNotEmpty()) {
            val db = FirebaseFirestore.getInstance()
            val batch = db.batch()
            unseen.take(300).forEach { item ->
                locallySeenIds.add(item.id)
                onNotificationRead?.invoke(item.id)
                batch.set(db.collection("notifications").document(item.id), mapOf("isRead" to true), SetOptions.merge())
                if (currentUserId.isNotBlank()) {
                    batch.set(
                        db.collection("users").document(currentUserId)
                            .collection("notifications").document(item.id),
                        mapOf("isRead" to true),
                        SetOptions.merge()
                    )
                }
            }
            batch.commit()
        }
    }

    val timeFormatter = remember { java.text.SimpleDateFormat("h:mm a", java.util.Locale.getDefault()) }
    val dateFormatter = remember { java.text.SimpleDateFormat("dd MMM", java.util.Locale.getDefault()) }
    val todayCal = remember { java.util.Calendar.getInstance() }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.White)
        ) {
            // Bright Lavender-to-White Seamless Top Header (matching ModernInboxScreen)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFFEDE7FF), Color(0xFFF6F3FF), Color.White)
                        )
                    )
                    .statusBarsPadding()
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onDismiss) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = Color(0xFF151726)
                            )
                        }
                        Text(
                            text = "Notifications",
                            color = Color(0xFF151726),
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 19.sp
                        )
                    }
                    TextButton(onClick = onMarkAllRead) {
                        Text(
                            text = "Clear All",
                            color = Color(0xFF7C3AED),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Clean Filter Pills (All / Unread)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("All", "Unread").forEach { tab ->
                        val isSel = notifFilter == tab
                        Surface(
                            color = if (isSel) Color(0xFF7C3AED) else Color(0xFFF2F0FA),
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.clickable { notifFilter = tab }
                        ) {
                            Text(
                                text = tab,
                                color = if (isSel) Color.White else Color(0xFF474C66),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = Color(0xFFF0F1F7), thickness = 1.dp)

            if (visibleNotifications.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .navigationBarsPadding(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.Notifications,
                            contentDescription = null,
                            tint = Color(0xFF7C3AED).copy(alpha = 0.35f),
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text("No notifications yet", color = Color(0xFF151726), fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("New room alerts, visits & updates appear here", color = Color(0xFF8B90A7), fontSize = 12.sp)
                    }
                }
            } else {
                // Seamless Borderless Notification List (NO heavy boxes — matches Inbox!)
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .navigationBarsPadding(),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    items(visibleNotifications, key = { it.id.ifBlank { "${it.timestamp}_${it.title}" } }) { notif ->
                        val isUnseen = !notif.isRead && notif.id !in locallySeenIds
                        val timeLabel = remember(notif.timestamp) {
                            if (notif.timestamp <= 0L) "" else {
                                val c = java.util.Calendar.getInstance().apply { timeInMillis = notif.timestamp }
                                if (c.get(java.util.Calendar.YEAR) == todayCal.get(java.util.Calendar.YEAR) &&
                                    c.get(java.util.Calendar.DAY_OF_YEAR) == todayCal.get(java.util.Calendar.DAY_OF_YEAR)
                                ) timeFormatter.format(java.util.Date(notif.timestamp))
                                else dateFormatter.format(java.util.Date(notif.timestamp))
                            }
                        }

                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(if (isUnseen) Color(0xFFF7F4FF) else Color.White)
                                    .clickable {
                                        if (!notif.isRead && notif.id.isNotBlank()) {
                                            if (notif.id !in locallySeenIds) locallySeenIds.add(notif.id)
                                            val db = FirebaseFirestore.getInstance()
                                            db.collection("notifications").document(notif.id).set(mapOf("isRead" to true), SetOptions.merge())
                                            if (currentUserId.isNotBlank()) {
                                                db.collection("users").document(currentUserId)
                                                    .collection("notifications").document(notif.id).set(mapOf("isRead" to true), SetOptions.merge())
                                            }
                                            onNotificationRead?.invoke(notif.id)
                                        }
                                        val t = notif.type.lowercase()
                                        when {
                                            t.contains("report") -> {
                                                onOpenAdmin?.invoke(1)
                                                onDismiss()
                                            }
                                            t.contains("payment") || t.contains("utr") || t.contains("pay_req") -> {
                                                onOpenAdmin?.invoke(0)
                                                onDismiss()
                                            }
                                            notif.roomId.isNotBlank() -> {
                                                onOpenRoom?.invoke(notif.roomId)
                                                onDismiss()
                                            }
                                            t.contains("intimacy") || t.contains("ring") || t.contains("purchase") || t.contains("vip") -> {
                                                onOpenProfile?.invoke()
                                                onDismiss()
                                            }
                                            notif.senderId.isNotBlank() && notif.senderId != "system_livetogather" && notif.senderId != currentUserId -> {
                                                onOpenChat?.invoke(notif.senderId)
                                                onDismiss()
                                            }
                                            else -> {
                                                onOpenInbox?.invoke()
                                                Toast.makeText(context, notif.message.ifBlank { notif.title }, Toast.LENGTH_SHORT).show()
                                                onDismiss()
                                            }
                                        }
                                    }
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val giftThumbnailResId = if (notif.giftId.isNotBlank()) {
                                    giftThumbnailResourceId(notif.giftId)
                                } else {
                                    0
                                }
                                if (giftThumbnailResId != 0) {
                                    Image(
                                        painter = painterResource(id = giftThumbnailResId),
                                        contentDescription = notif.giftName,
                                        modifier = Modifier.size(46.dp).clip(RoundedCornerShape(12.dp)),
                                        contentScale = ContentScale.Crop
                                    )
                                } else {
                                    AsyncImage(
                                        model = notif.senderPhoto.ifBlank { "https://images.unsplash.com/photo-1534528741775-53994a69daeb?auto=format&fit=crop&w=400&q=80" },
                                        contentDescription = null,
                                        modifier = Modifier.size(46.dp).clip(CircleShape),
                                        contentScale = ContentScale.Crop
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = notif.title.ifBlank { "LiveTogather Alert" },
                                        color = Color(0xFF151726),
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 14.5.sp,
                                        maxLines = 1,
                                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = notif.message,
                                        color = Color(0xFF6B7088),
                                        fontSize = 12.5.sp,
                                        maxLines = 2,
                                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(horizontalAlignment = Alignment.End) {
                                    if (timeLabel.isNotBlank()) {
                                        Text(
                                            text = timeLabel,
                                            color = Color(0xFF8B90A7),
                                            fontSize = 11.sp
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(5.dp))
                                    if (isUnseen) {
                                        Box(
                                            modifier = Modifier
                                                .size(9.dp)
                                                .clip(CircleShape)
                                                .background(Color(0xFFFF3B5C))
                                        )
                                    } else {
                                        Text("›", color = Color(0xFFB4B8C9), fontSize = 18.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                            HorizontalDivider(
                                color = Color(0xFFF0F1F7),
                                thickness = 0.8.dp,
                                modifier = Modifier.padding(start = 74.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------
// POST MOMENT DIALOG
// -------------------------------------------------------------
@Composable
fun PostMomentDialog(
    currentUser: UserProfile,
    onDismiss: () -> Unit,
    onPost: (List<String>, String) -> Unit
) {
    var caption by remember { mutableStateOf("") }
    val pickedMediaUrls = remember { mutableStateListOf<String>() }
    var isUploading by remember { mutableStateOf(false) }
    var uploadStatusText by remember { mutableStateOf("") }
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    val handleSelectedUris: (List<Uri>) -> Unit = { uris ->
        if (uris.isNotEmpty()) {
            isUploading = true
            uploadStatusText = "Checking media..."
            coroutineScope.launch(Dispatchers.IO) {
                try {
                    val batch = uris.take(6)
                    val newUrls = mutableListOf<String>()
                    var rejectedLongVideoSec: Int? = null
                    batch.forEachIndexed { index, uri ->
                        val mime = context.contentResolver.getType(uri).orEmpty().lowercase()
                        val isVideoPick = mime.startsWith("video/") || isInstagramMomentVideo(uri.toString())
                        if (isVideoPick) {
                            val (isValidDuration, durationSec) = validateReelVideoDuration(context, uri)
                            if (!isValidDuration) {
                                rejectedLongVideoSec = durationSec
                                return@forEachIndexed
                            }
                        }
                        withContext(Dispatchers.Main) {
                            uploadStatusText = "Uploading ${index + 1}/${batch.size}..."
                        }
                        val uploadedUrl = ImageUploadManager.uploadMomentMedia(context, uri) { pct ->
                            coroutineScope.launch(Dispatchers.Main) {
                                uploadStatusText = "Uploading ${index + 1}/${batch.size} ($pct%)..."
                            }
                        }
                        if (!uploadedUrl.isNullOrBlank()) {
                            newUrls.add(uploadedUrl)
                        }
                    }
                    withContext(Dispatchers.Main) {
                        if (rejectedLongVideoSec != null) {
                            Toast.makeText(
                                context,
                                "⚠️ Reel video maximum 90 seconds (1.5 min) allowed! Selected video is ${rejectedLongVideoSec}s.",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                        if (newUrls.isNotEmpty()) {
                            pickedMediaUrls.addAll(newUrls)
                            Toast.makeText(context, "${newUrls.size} media item(s) ready to share!", Toast.LENGTH_SHORT).show()
                        } else if (rejectedLongVideoSec == null) {
                            val errReason = ImageUploadManager.lastMomentUploadError?.take(90)
                            val msg = if (!errReason.isNullOrBlank()) "Upload failed: $errReason" else "Media upload failed. Choose a photo or ≤90s Reel video."
                            Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                        }
                    }
                } catch (e: Throwable) {
                    Log.e("Moments", "Media upload failed: ${e.message}", e)
                } finally {
                    withContext(Dispatchers.Main) {
                        isUploading = false
                        uploadStatusText = ""
                    }
                }
            }
        }
    }

    val multiMediaPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetMultipleContents()
    ) { uris: List<Uri> ->
        handleSelectedUris(uris)
    }

    val singleReelVideoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) handleSelectedUris(listOf(uri))
    }

    val isKeyboardOpen = WindowInsets.isImeVisible
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    val canPost = !isUploading && (pickedMediaUrls.isNotEmpty() || caption.isNotBlank())

    BackHandler(enabled = isKeyboardOpen) {
        keyboardController?.hide()
        focusManager.clearFocus()
    }

    Dialog(
        onDismissRequest = {
            if (isKeyboardOpen) {
                keyboardController?.hide()
                focusManager.clearFocus()
            } else if (!isUploading) {
                onDismiss()
            }
        },
        properties = DialogProperties(
            dismissOnBackPress = !isUploading && !isKeyboardOpen,
            dismissOnClickOutside = !isUploading
        )
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding(),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Share Moment or Reel", color = Color(0xFF151726), fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                    if (pickedMediaUrls.isNotEmpty()) {
                        Text("${pickedMediaUrls.size} Selected", color = Color(0xFF7C3AED), fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    }
                }

                OutlinedTextField(
                    value = caption,
                    onValueChange = { caption = it },
                    placeholder = { Text("Write a caption...", color = Color(0xFF8B90A7), fontSize = 13.sp) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color(0xFF151726),
                        unfocusedTextColor = Color(0xFF151726),
                        focusedBorderColor = Color(0xFF7C3AED),
                        unfocusedBorderColor = Color(0xFFE2E0F0),
                        focusedContainerColor = Color(0xFFF8F7FC),
                        unfocusedContainerColor = Color(0xFFF8F7FC)
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                if (pickedMediaUrls.isEmpty()) {
                    if (isUploading) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(132.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0xFFF6F3FF)),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CircularProgressIndicator(color = Color(0xFF7C3AED), modifier = Modifier.size(30.dp), strokeWidth = 3.dp)
                                Text(uploadStatusText.ifEmpty { "Uploading..." }, color = Color(0xFF151726), fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // Photos Picker
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(124.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color(0xFFF6F3FF))
                                    .border(1.dp, Color(0xFFE3DCFA), RoundedCornerShape(14.dp))
                                    .clickable(enabled = !isUploading) {
                                        multiMediaPickerLauncher.launch("image/*")
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(8.dp)) {
                                    Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, tint = Color(0xFF7C3AED), modifier = Modifier.size(30.dp))
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text("Photos", color = Color(0xFF151726), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                    Text("Up to 6 images", color = Color(0xFF8B90A7), fontSize = 10.5.sp)
                                }
                            }

                            // Reel Video Picker (Strict 1.5 min / 90 sec max!)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(124.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color(0xFFFFF1F5))
                                    .border(1.dp, Color(0xFFFBCFE8), RoundedCornerShape(14.dp))
                                    .clickable(enabled = !isUploading) {
                                        singleReelVideoPickerLauncher.launch("video/*")
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(8.dp)) {
                                    Text("🎬", fontSize = 26.sp)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text("Reel Video", color = Color(0xFF151726), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                    Text("Max 1.5 min (90s)", color = Color(0xFFFF2E63), fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                } else {
                    Column {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth().height(140.dp)
                        ) {
                            items(pickedMediaUrls) { url ->
                                Box(
                                    modifier = Modifier
                                        .size(130.dp, 140.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .border(1.dp, BrandBorder, RoundedCornerShape(12.dp))
                                ) {
                                    MomentMediaThumbnail(url, Modifier.fillMaxSize())
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(6.dp)
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .background(Color.Black.copy(alpha = 0.75f))
                                            .clickable(enabled = !isUploading) {
                                                pickedMediaUrls.remove(url)
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Default.Close, contentDescription = "Remove", tint = Color.White, modifier = Modifier.size(14.dp))
                                    }
                                }
                            }

                            if (pickedMediaUrls.size < 6) {
                                item {
                                    Box(
                                        modifier = Modifier
                                            .size(100.dp, 140.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(BrandCardSubtle)
                                            .border(1.dp, BrandBorder, RoundedCornerShape(12.dp))
                                            .clickable(enabled = !isUploading) {
                                                multiMediaPickerLauncher.launch("*/*")
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, tint = BrandCoral, modifier = Modifier.size(28.dp))
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text("+ Add More", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                        }
                                    }
                                }
                            }
                        }

                        if (isUploading) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(color = BrandCoral, modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(uploadStatusText.ifEmpty { "Uploading media..." }, color = BrandGold, fontSize = 11.sp)
                            }
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TextButton(onClick = onDismiss, enabled = !isUploading, modifier = Modifier.weight(1f)) {
                        Text("Cancel", color = Color.Gray)
                    }
                    Button(
                        onClick = {
                            if (canPost) {
                                val finalCaption = caption.trim().ifEmpty { "✨ Shared a moment" }
                                val finalUrls = if (pickedMediaUrls.isNotEmpty()) pickedMediaUrls.toList()
                                    else listOf("https://images.unsplash.com/photo-1517248135467-4c7edcad34c4?auto=format&fit=crop&w=600&q=80")
                                onPost(finalUrls, finalCaption)
                            }
                        },
                        enabled = canPost,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BrandCoral,
                            contentColor = Color.White,
                            disabledContainerColor = BrandCoral.copy(alpha = 0.35f),
                            disabledContentColor = Color.White.copy(alpha = 0.5f)
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = if (isUploading) "Uploading..." else "Post Now",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------
// EDIT MOMENT DIALOG
// -------------------------------------------------------------
@Composable
fun EditMomentDialog(
    moment: MomentItem,
    onDismiss: () -> Unit,
    onSave: (String, List<String>) -> Unit
) {
    var caption by remember { mutableStateOf(moment.caption) }
    val initialUrls = if (moment.mediaUrls.isNotEmpty()) moment.mediaUrls
        else if (moment.mediaUrl.isNotBlank()) listOf(moment.mediaUrl)
        else emptyList()
    val pickedMediaUrls = remember { mutableStateListOf<String>().apply { addAll(initialUrls) } }
    var isUploading by remember { mutableStateOf(false) }
    var uploadStatusText by remember { mutableStateOf("") }
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    val multiMediaPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetMultipleContents()
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            isUploading = true
            uploadStatusText = "Uploading 1/${uris.size}..."
            coroutineScope.launch(Dispatchers.IO) {
                try {
                    val remainingSlots = (6 - pickedMediaUrls.size).coerceAtLeast(0)
                    val batch = uris.take(remainingSlots)
                    val newUrls = mutableListOf<String>()
                    var rejectedLongVideoSec: Int? = null
                    batch.forEachIndexed { index, uri ->
                        val mime = context.contentResolver.getType(uri).orEmpty().lowercase()
                        val isVideoPick = mime.startsWith("video/") || isInstagramMomentVideo(uri.toString())
                        if (isVideoPick) {
                            val (isValidDuration, durationSec) = validateReelVideoDuration(context, uri)
                            if (!isValidDuration) {
                                rejectedLongVideoSec = durationSec
                                return@forEachIndexed
                            }
                        }
                        withContext(Dispatchers.Main) {
                            uploadStatusText = "Uploading ${index + 1}/${batch.size}..."
                        }
                        val uploadedUrl = ImageUploadManager.uploadMomentMedia(context, uri) { pct ->
                            coroutineScope.launch(Dispatchers.Main) {
                                uploadStatusText = "Uploading ${index + 1}/${batch.size} ($pct%)..."
                            }
                        }
                        if (!uploadedUrl.isNullOrBlank()) {
                            newUrls.add(uploadedUrl)
                        }
                    }
                    withContext(Dispatchers.Main) {
                        if (rejectedLongVideoSec != null) {
                            Toast.makeText(
                                context,
                                "⚠️ Reel video maximum 90 seconds (1.5 min) allowed! Selected video is ${rejectedLongVideoSec}s.",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                        if (newUrls.isNotEmpty()) {
                            pickedMediaUrls.addAll(newUrls)
                            Toast.makeText(context, "${newUrls.size} media item(s) added!", Toast.LENGTH_SHORT).show()
                        } else if (rejectedLongVideoSec == null) {
                            val errReason = ImageUploadManager.lastMomentUploadError?.take(90)
                            val msg = if (!errReason.isNullOrBlank()) "Upload failed: $errReason" else "Media upload failed. Choose a photo or ≤90s Reel video."
                            Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                        }
                    }
                } catch (e: Throwable) {
                    Log.e("Moments", "Image edit upload failed: ${e.message}", e)
                } finally {
                    withContext(Dispatchers.Main) {
                        isUploading = false
                        uploadStatusText = ""
                    }
                }
            }
        }
    }

    val isKeyboardOpen = WindowInsets.isImeVisible
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    Dialog(
        onDismissRequest = {
            if (isKeyboardOpen) {
                keyboardController?.hide()
                focusManager.clearFocus()
            } else if (!isUploading) {
                onDismiss()
            }
        },
        properties = DialogProperties(
            dismissOnBackPress = !isUploading,
            dismissOnClickOutside = !isUploading
        )
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = BrandCard),
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("✏️ Edit Moment", color = BrandCoral, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.Gray, modifier = Modifier.size(18.dp))
                    }
                }

                OutlinedTextField(
                    value = caption,
                    onValueChange = { caption = it },
                    placeholder = { Text("Update caption...", color = Color.Gray, fontSize = 12.sp) },
                    colors = outlinedFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                if (pickedMediaUrls.isNotEmpty()) {
                    Column {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth().height(140.dp)
                        ) {
                            items(pickedMediaUrls) { url ->
                                Box(
                                    modifier = Modifier
                                        .size(130.dp, 140.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .border(1.dp, BrandBorder, RoundedCornerShape(12.dp))
                                ) {
                                    MomentMediaThumbnail(url, Modifier.fillMaxSize())
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(6.dp)
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .background(Color.Black.copy(alpha = 0.75f))
                                            .clickable(enabled = !isUploading) {
                                                pickedMediaUrls.remove(url)
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Default.Close, contentDescription = "Remove", tint = Color.White, modifier = Modifier.size(14.dp))
                                    }
                                }
                            }

                            if (pickedMediaUrls.size < 6) {
                                item {
                                    Box(
                                        modifier = Modifier
                                            .size(100.dp, 140.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(BrandCardSubtle)
                                            .border(1.dp, BrandBorder, RoundedCornerShape(12.dp))
                                            .clickable(enabled = !isUploading) {
                                                multiMediaPickerLauncher.launch("*/*")
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, tint = BrandCoral, modifier = Modifier.size(28.dp))
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text("+ Add More", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                        }
                                    }
                                }
                            }
                        }

                        if (isUploading) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(color = BrandCoral, modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(uploadStatusText.ifEmpty { "Uploading media..." }, color = BrandGold, fontSize = 11.sp)
                            }
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(BrandCardSubtle)
                            .border(1.dp, BrandBorder, RoundedCornerShape(14.dp))
                            .clickable(enabled = !isUploading) {
                                multiMediaPickerLauncher.launch("*/*")
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        if (isUploading) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CircularProgressIndicator(
                                    color = BrandCoral,
                                    modifier = Modifier.size(32.dp),
                                    strokeWidth = 3.dp
                                )
                                Text(uploadStatusText.ifEmpty { "Uploading..." }, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        } else {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, tint = BrandCoral, modifier = Modifier.size(36.dp))
                                Spacer(modifier = Modifier.height(6.dp))
                                Text("Add Photos", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = onDismiss,
                        enabled = !isUploading,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, BrandBorder)
                    ) {
                        Text("Cancel", color = Color.White, fontSize = 12.sp)
                    }
                    Button(
                        onClick = {
                            if (!isUploading) {
                                onSave(caption.trim(), pickedMediaUrls.toList())
                            }
                        },
                        enabled = !isUploading,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BrandCoral,
                            contentColor = Color.White,
                            disabledContainerColor = BrandCoral.copy(alpha = 0.35f),
                            disabledContentColor = Color.White.copy(alpha = 0.5f)
                        ),
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(if (isUploading) "Saving..." else "Save Changes", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------
// DIRECT MESSAGE DIALOG
// -------------------------------------------------------------
@Composable
fun DirectMessageDialog(
    targetUser: UserProfile,
    isUnlocked: Boolean = true,
    currentUserDiamonds: Long = 0L,
    onDismiss: () -> Unit,
    onSend: (String) -> Unit,
    onUnlockAndSend: ((String) -> Unit)? = null
) {
    var messageText by remember { mutableStateOf("") }
    val isKeyboardOpen = WindowInsets.isImeVisible
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    Dialog(
        onDismissRequest = {
            if (isKeyboardOpen) {
                keyboardController?.hide()
                focusManager.clearFocus()
            } else {
                onDismiss()
            }
        },
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = true
        )
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = BrandCard),
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.5.dp, if (!isUnlocked) BrandGold else BrandBorder)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AsyncImage(
                        model = targetUser.photo,
                        contentDescription = null,
                        modifier = Modifier.size(42.dp).clip(CircleShape),
                        contentScale = ContentScale.Crop
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text("Message ${targetUser.name}", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Text(
                            text = if (!isUnlocked) "🎁 5,000 💎 Gift Required to Unlock" else "Send a direct note",
                            color = if (!isUnlocked) BrandGold else BrandOrange,
                            fontSize = 11.sp,
                            fontWeight = if (!isUnlocked) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }

                if (!isUnlocked) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = BrandGold.copy(alpha = 0.12f)),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, BrandGold.copy(alpha = 0.4f))
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = "🎁 Direct Chat Initiation Gift",
                                color = BrandGold,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Unlocking a direct chat requires gifting 5,000 💎 Diamonds to ${targetUser.name}.\nYour balance: %,d 💎".format(currentUserDiamonds),
                                color = Color.LightGray,
                                fontSize = 11.sp
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = messageText,
                    onValueChange = { messageText = it },
                    placeholder = { Text("Say something interesting...", color = Color.Gray, fontSize = 12.sp) },
                    colors = outlinedFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TextButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                        Text("Cancel", color = Color.Gray)
                    }
                    Button(
                        onClick = {
                            if (messageText.isNotBlank()) {
                                if (!isUnlocked && onUnlockAndSend != null) {
                                    onUnlockAndSend(messageText.trim())
                                } else {
                                    onSend(messageText.trim())
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = if (!isUnlocked) BrandGold else BrandCoral),
                        modifier = Modifier.weight(if (!isUnlocked) 1.6f else 1f)
                    ) {
                        Text(
                            text = if (!isUnlocked) "Unlock & Send 💎" else "Send",
                            fontWeight = FontWeight.Bold,
                            color = if (!isUnlocked) BrandDark else Color.White
                        )
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------
// COMMENTS DIALOG FOR MOMENTS
// -------------------------------------------------------------
@Composable
fun CommentsDialog(
    moment: MomentItem,
    currentUser: UserProfile,
    db: FirebaseFirestore,
    onDismiss: () -> Unit,
    onOpenProfile: (String) -> Unit = {}
) {
    val comments = remember { mutableStateListOf<CommentItem>() }
    var newCommentText by remember { mutableStateOf("") }

    LaunchedEffect(moment.id) {
        db.collection("moments").document(moment.id).collection("comments")
            .orderBy("timestamp", Query.Direction.ASCENDING)
            .addSnapshotListener { snapshot, _ ->
                if (snapshot != null) {
                    val list = snapshot.documents.mapNotNull { it.toObject(CommentItem::class.java) }
                    comments.clear()
                    comments.addAll(list)
                }
            }
    }
    val isKeyboardOpen = WindowInsets.isImeVisible
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    Dialog(
        onDismissRequest = {
            if (isKeyboardOpen) {
                keyboardController?.hide()
                focusManager.clearFocus()
            } else {
                onDismiss()
            }
        },
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = true
        )
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.75f),
            colors = CardDefaults.cardColors(containerColor = BrandCard),
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Comments (${comments.size})", color = BrandCoral, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.Gray)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                if (comments.isEmpty()) {
                    Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text("No comments yet. Write the first one!", color = Color.Gray, fontSize = 12.sp)
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(comments) { comment ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(BrandCardSubtle, RoundedCornerShape(10.dp))
                                    .padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AsyncImage(
                                    model = comment.userPhoto.ifEmpty { "https://images.unsplash.com/photo-1534528741775-53994a69daeb?auto=format&fit=crop&w=800&q=80" },
                                    contentDescription = null,
                                    modifier = Modifier.size(30.dp).clip(CircleShape)
                                        .clickable { if (comment.userId.isNotBlank()) onOpenProfile(comment.userId) },
                                    contentScale = ContentScale.Crop
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.clickable {
                                    if (comment.userId.isNotBlank()) onOpenProfile(comment.userId)
                                }) {
                                    Text(comment.userName, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    Text(comment.text, color = Color.LightGray, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextField(
                        value = newCommentText,
                        onValueChange = { newCommentText = it },
                        placeholder = { Text("Write a comment...", color = Color.Gray, fontSize = 12.sp) },
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = BrandDark,
                            unfocusedContainerColor = BrandDark,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = {
                            if (newCommentText.isNotBlank()) {
                                val cText = newCommentText.trim()
                                newCommentText = ""
                                val newComment = CommentItem(
                                    id = UUID.randomUUID().toString(),
                                    momentId = moment.id,
                                    userId = currentUser.uid,
                                    userName = currentUser.name.ifBlank { "You" },
                                    userPhoto = currentUser.photo,
                                    text = cText
                                )
                                comments.add(newComment)
                                db.collection("moments").document(moment.id).collection("comments").document(newComment.id).set(newComment)
                                db.collection("moments").document(moment.id).update("commentCount", moment.commentCount + 1)
                            }
                        }
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Post", tint = BrandCoral)
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------
// HELPER FUNCTIONS, PERSISTENCE & FIRESTORE ACTIONS
// -------------------------------------------------------------
@Composable
fun outlinedFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = BrandDark,
    unfocusedContainerColor = BrandDark,
    focusedTextColor = Color.White,
    unfocusedTextColor = Color.White,
    focusedBorderColor = BrandCoral,
    unfocusedBorderColor = BrandBorder
)

fun recordSwipe(db: FirebaseFirestore, fromUserId: String, toUserId: String, action: String) {
    val swipe = SwipeRecord(
        fromUserId = fromUserId,
        toUserId = toUserId,
        action = action,
        timestamp = System.currentTimeMillis()
    )
    val swipeId = "${fromUserId}_${toUserId}"
    db.collection("swipes").document(swipeId).set(swipe)
}

fun checkAndHandleMutualMatch(
    db: FirebaseFirestore,
    currentUser: UserProfile,
    partner: UserProfile,
    onMatch: () -> Unit
) {
    val isDummy = partner.uid.startsWith("dummy_")
    if (isDummy) {
        val matchId = listOf(currentUser.uid, partner.uid).sorted().joinToString("_")
        val match = MatchItem(
            matchId = matchId,
            users = listOf(currentUser.uid, partner.uid),
            matchedIntent = currentUser.activeIntent,
            lastMessage = "It's a Match! Say hello."
        )
        db.collection("matches").document(matchId).set(match)
        onMatch()
        return
    }

    val reverseSwipeId = "${partner.uid}_${currentUser.uid}"
    db.collection("swipes").document(reverseSwipeId).get().addOnSuccessListener { snapshot ->
        val action = snapshot.getString("action")
        if (action == "like" || action == "superstar") {
            val matchId = listOf(currentUser.uid, partner.uid).sorted().joinToString("_")
            val match = MatchItem(
                matchId = matchId,
                users = listOf(currentUser.uid, partner.uid),
                matchedIntent = currentUser.activeIntent,
                lastMessage = "It's a Match! Say hello."
            )
            db.collection("matches").document(matchId).set(match)

            sendNotification(
                db = db,
                targetUserId = partner.uid,
                sender = currentUser,
                type = "match",
                title = "🎉 New Match!",
                message = "You and ${currentUser.name} matched!"
            )
            onMatch()
        }
    }
}

fun sendNotification(
    db: FirebaseFirestore,
    targetUserId: String,
    sender: UserProfile,
    type: String,
    title: String,
    message: String
) {
    val notif = NotificationItem(
        id = UUID.randomUUID().toString(),
        targetUserId = targetUserId,
        senderId = sender.uid,
        senderName = sender.name,
        senderPhoto = sender.photo,
        type = type,
        title = title,
        message = message,
        timestamp = System.currentTimeMillis(),
        isRead = false
    )
    db.collection("notifications").document(notif.id).set(notif)
}

fun sendHostLiveNotification(
    db: FirebaseFirestore,
    hostId: String,
    hostName: String,
    hostPhoto: String,
    room: RoomItem
) {
    if (hostId.isBlank()) return
    db.collection("users").document(hostId).collection("followers")
        .get()
        .addOnSuccessListener { snapshot ->
            for (doc in snapshot.documents) {
                val followerUid = doc.id
                if (followerUid.isNotBlank() && followerUid != hostId) {
                    val notif = NotificationItem(
                        id = UUID.randomUUID().toString(),
                        targetUserId = followerUid,
                        senderId = hostId,
                        senderName = hostName,
                        senderPhoto = hostPhoto,
                        type = "LIVE",
                        title = "🔴 $hostName is LIVE!",
                        message = "Tap to join '${room.title.ifBlank { room.roomName }}' (Room ID: ${room.roomId})",
                        timestamp = System.currentTimeMillis(),
                        isRead = false,
                        roomId = room.id
                    )
                    db.collection("notifications").document(notif.id).set(notif)
                }
            }
        }
        .addOnFailureListener { e ->
            Log.e("MainActivity", "Failed to query followers for live notification: ${e.message}")
        }
}

fun toggleMomentLike(db: FirebaseFirestore, moment: MomentItem, currentUserId: String, currentUser: UserProfile? = null) {
    val isLiked = moment.likedByUsers.contains(currentUserId)
    val updatedList = if (isLiked) moment.likedByUsers - currentUserId else moment.likedByUsers + currentUserId
    val newLikesCount = updatedList.size
    db.collection("moments").document(moment.id).update(
        mapOf(
            "likedByUsers" to updatedList,
            "likes" to newLikesCount
        )
    )
    if (!isLiked && moment.userId.isNotBlank() && moment.userId != currentUserId && currentUser != null) {
        sendNotification(
            db = db,
            targetUserId = moment.userId,
            sender = currentUser,
            type = "like",
            title = "LiveTogather • New Like ❤️",
            message = "Greetings from LiveTogather! ${currentUser.name} liked your moment! ✨"
        )
    }
}

fun formatRelativeTime(timestamp: Long): String {
    if (timestamp <= 0L) return "Just now"
    val diff = System.currentTimeMillis() - timestamp
    if (diff < 0L) return "Just now"
    val seconds = diff / 1000
    val minutes = seconds / 60
    val hours = minutes / 60
    val days = hours / 24
    val weeks = days / 7
    return when {
        seconds < 45 -> "Just now"
        minutes < 60 -> "${minutes}m ago"
        hours < 24 -> "${hours}h ago"
        days < 7 -> "${days}d ago"
        weeks < 4 -> "${weeks}w ago"
        else -> {
            val sdf = SimpleDateFormat("dd MMM", Locale.getDefault())
            sdf.format(Date(timestamp))
        }
    }
}

fun seedInitialCommunityProfiles(db: FirebaseFirestore) {
    // Disabled: only real registered users are used in Discover
}

fun seedInitialMoments(db: FirebaseFirestore) {
    // Disabled: only real user moments are used in Moments feed
}

fun silentlyUpdateGpsLocation(
    context: Context,
    userId: String,
    currentUser: UserProfile,
    db: FirebaseFirestore,
    prefs: android.content.SharedPreferences,
    onProfileUpdated: (UserProfile) -> Unit
) {
    kotlinx.coroutines.CoroutineScope(Dispatchers.IO).launch {
        try {
            val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return@launch
            val hasFine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
            val hasCoarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
            if (!hasFine && !hasCoarse) return@launch

            val loc: Location? = if (hasFine) {
                locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER)
                    ?: locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
            } else {
                locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
            }

            if (loc != null) {
                processAndPersistGpsLocation(context, loc, userId, currentUser, db, prefs, onProfileUpdated)
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                try {
                    val provider = if (hasFine) LocationManager.GPS_PROVIDER else LocationManager.NETWORK_PROVIDER
                    locationManager.getCurrentLocation(provider, null, context.mainExecutor) { freshLoc ->
                        if (freshLoc != null) {
                            processAndPersistGpsLocation(context, freshLoc, userId, currentUser, db, prefs, onProfileUpdated)
                        }
                    }
                } catch (e: Exception) {
                    Log.w("MainActivity", "getCurrentLocation fallback notice: ${e.message}")
                }
            }
        } catch (e: Exception) {
            Log.w("MainActivity", "Silent background GPS error: ${e.message}")
        }
    }
}

private fun processAndPersistGpsLocation(
    context: Context,
    loc: Location,
    userId: String,
    currentUser: UserProfile,
    db: FirebaseFirestore,
    prefs: android.content.SharedPreferences,
    onProfileUpdated: (UserProfile) -> Unit
) {
    var detectedCity = currentUser.city
    var detectedArea = currentUser.locationName

    try {
        val geocoder = Geocoder(context, Locale.getDefault())
        @Suppress("DEPRECATION")
        val addresses = geocoder.getFromLocation(loc.latitude, loc.longitude, 1)
        if (!addresses.isNullOrEmpty()) {
            val addr = addresses[0]
            val locality = addr.locality ?: addr.subAdminArea ?: addr.adminArea
            val subLocality = addr.subLocality ?: addr.featureName ?: locality
            if (!locality.isNullOrBlank()) {
                detectedCity = locality
                detectedArea = if (!subLocality.isNullOrBlank() && subLocality != locality) {
                    "$subLocality, $locality"
                } else {
                    locality
                }
            }
        }
    } catch (e: Exception) {
        Log.w("MainActivity", "Geocoder background notice: ${e.message}")
    }

    val updatedUser = currentUser.copy(
        latitude = loc.latitude,
        longitude = loc.longitude,
        city = detectedCity.ifBlank { "Kolkata" },
        locationName = detectedArea.ifBlank { detectedCity.ifBlank { "Kolkata" } },
        isLocationSet = true
    )

    kotlinx.coroutines.CoroutineScope(Dispatchers.Main).launch {
        onProfileUpdated(updatedUser)
        saveProfileToPrefs(prefs, updatedUser)
    }

    if (userId.isNotBlank()) {
        db.collection("users").document(userId).set(
            mapOf(
                "latitude" to loc.latitude,
                "longitude" to loc.longitude,
                "city" to updatedUser.city,
                "locationName" to updatedUser.locationName,
                "isLocationSet" to true
            ),
            SetOptions.merge()
        )
    }
}


@Composable
fun Rotating3DRingVideoOverlay(
    modifier: Modifier = Modifier,
    videoRes: Int = R.raw.proposal_ring_crimson_rose,
    ringId: String = ""
) {
    val thumbRes = remember(videoRes, ringId) {
        if (ringId.isNotBlank()) getProposalRingThumbRes(ringId)
        else when (videoRes) {
            R.raw.proposal_ring_crimson_rose -> R.drawable.thumb_proposal_ring_crimson_rose
            R.raw.proposal_ring_velvet_rose -> R.drawable.thumb_proposal_ring_velvet_rose
            R.raw.proposal_ring_royal_floral -> R.drawable.thumb_proposal_ring_royal_floral
            R.raw.proposal_ring_sapphire_blossom -> R.drawable.thumb_proposal_ring_sapphire_blossom
            R.raw.proposal_ring_imperial_lotus -> R.drawable.thumb_proposal_ring_imperial_lotus
            R.raw.proposal_ring_golden_rose -> R.drawable.thumb_proposal_ring_golden_rose
            else -> R.drawable.thumb_proposal_ring_crimson_rose
        }
    }
    Image(
        painter = painterResource(id = thumbRes),
        contentDescription = "Proposal Ring",
        modifier = modifier,
        contentScale = ContentScale.Fit
    )
}

data class IntimacyRingDesign(
    val id: String,
    val name: String,
    val subtitle: String,
    val description: String,
    val drawableRes: Int,
    val primaryColor: Color = Color(0xFFFFD700),
    val secondaryColor: Color = Color(0xFFFF4081)
)

val LUXURY_INTIMACY_RINGS = listOf(
    IntimacyRingDesign(
        id = "proposal_ring_crimson_rose",
        name = "1. Crimson Rose Proposal Ring",
        subtitle = "Ruby Red Rose • 24K Gold & Diamond Band",
        description = "Romantic crimson rose ring with sparkling diamond band and pearl accents.",
        drawableRes = R.drawable.thumb_proposal_ring_crimson_rose,
        primaryColor = Color(0xFFE11D48),
        secondaryColor = Color(0xFFFFD700)
    ),
    IntimacyRingDesign(
        id = "proposal_ring_golden_rose",
        name = "2. Golden Rose Proposal Ring",
        subtitle = "24K Gold Petals • Pink Sapphire Solitaire",
        description = "Splendid 24K golden blooming rose ring with a radiant pink sapphire center.",
        drawableRes = R.drawable.thumb_proposal_ring_golden_rose,
        primaryColor = Color(0xFFFFD700),
        secondaryColor = Color(0xFFFFC107)
    ),
    IntimacyRingDesign(
        id = "proposal_ring_velvet_rose",
        name = "3. Royal Ruby Crown Ring",
        subtitle = "Heart-Cut Ruby • 24K Gold Imperial Crown",
        description = "Sovereign diamond-studded crown ring with a faceted ruby heart centerpiece.",
        drawableRes = R.drawable.thumb_proposal_ring_velvet_rose,
        primaryColor = Color(0xFFBE123C),
        secondaryColor = Color(0xFFFDA4AF)
    ),
    IntimacyRingDesign(
        id = "proposal_ring_royal_floral",
        name = "4. Rose Gold Solitaire Ring",
        subtitle = "Brilliant Solitaire • Infinity Diamond Band",
        description = "Intertwined rose-gold and pavé diamond infinity band with a brilliant solitaire.",
        drawableRes = R.drawable.thumb_proposal_ring_royal_floral,
        primaryColor = Color(0xFFFFD700),
        secondaryColor = Color(0xFFF59E0B)
    ),
    IntimacyRingDesign(
        id = "proposal_ring_sapphire_blossom",
        name = "5. Twin Hearts Diamond Ring",
        subtitle = "Twin Heart Diamonds • Interlocking Gold Band",
        description = "Dual white and pink heart-cut diamonds set on a multi-strand pavé gold band.",
        drawableRes = R.drawable.thumb_proposal_ring_sapphire_blossom,
        primaryColor = Color(0xFF2563EB),
        secondaryColor = Color(0xFF38BDF8)
    ),
    IntimacyRingDesign(
        id = "proposal_ring_imperial_lotus",
        name = "6. Golden Angel Wings Ring",
        subtitle = "24K Feathered Wings • Pear-Cut Diamond",
        description = "Majestic 24K gold angel wings embracing a dazzling pear-cut solitaire diamond.",
        drawableRes = R.drawable.thumb_proposal_ring_imperial_lotus,
        primaryColor = Color(0xFFFBBF24),
        secondaryColor = Color(0xFFEC4899)
    )
)

@Composable
fun IntimacyRingAttachmentBridge(
    activeRingId: String,
    modifier: Modifier = Modifier,
    ringSize: androidx.compose.ui.unit.Dp = 52.dp,
    onClick: () -> Unit = {}
) {
    val ring = LUXURY_INTIMACY_RINGS.find {
        it.id.equals(activeRingId, ignoreCase = true) ||
        activeRingId.contains(it.id.removePrefix("ring_"), ignoreCase = true)
    } ?: LUXURY_INTIMACY_RINGS.first()

    val ringIdToUse = activeRingId.ifBlank { ring.id }
    val thumbRes = getProposalRingThumbRes(ringIdToUse)

    val infiniteTransition = rememberInfiniteTransition(label = "RingBridgePulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    Box(
        modifier = modifier
            .size(ringSize)
            .zIndex(50f)
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() }
            ) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        // High-definition Solid Luxury 3D Ring with 100% Crisp Opacity
        Image(
            painter = painterResource(id = thumbRes),
            contentDescription = ring.name,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(
                    scaleX = pulseScale,
                    scaleY = pulseScale
                ),
            contentScale = ContentScale.Fit
        )
    }
}

@Composable
fun IntimacyRingPickerModal(
    activeBond: IntimacyBond,
    db: FirebaseFirestore,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var selectedRingId by remember { mutableStateOf(activeBond.activeMicLinkId.ifBlank { "ring_rose_gold_solitaire" }) }
    var isSaving by remember { mutableStateOf(false) }

    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF130E24)),
            border = BorderStroke(1.5.dp, Brush.linearGradient(listOf(Color(0xFFFFD700), Color(0xFFFF4081))))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "💍 Intimacy Rings & Attachments",
                            color = Color(0xFFFFD700),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Black
                        )
                        Text(
                            text = "Select 3D moving ring to attach between profiles",
                            color = Color(0xFFFF8DA1),
                            fontSize = 11.sp
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(LUXURY_INTIMACY_RINGS) { ring ->
                        val isSelected = selectedRingId.equals(ring.id, ignoreCase = true) ||
                                selectedRingId.contains(ring.id.removePrefix("ring_"), ignoreCase = true)

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (isSelected) Color(0xFFFFD700).copy(alpha = 0.15f) else Color(0xFF1A1432))
                                .border(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    brush = if (isSelected) Brush.linearGradient(listOf(ring.primaryColor, ring.secondaryColor)) else Brush.linearGradient(listOf(Color.White.copy(alpha = 0.1f), Color.White.copy(alpha = 0.05f))),
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable { selectedRingId = ring.id }
                                .padding(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // 3D Ring Preview Thumbnail
                                Box(
                                    modifier = Modifier
                                        .size(54.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.6f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Image(
                                        painter = painterResource(id = ring.drawableRes),
                                        contentDescription = ring.name,
                                        modifier = Modifier.size(46.dp),
                                        contentScale = ContentScale.Fit
                                    )
                                }

                                Spacer(modifier = Modifier.width(12.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = ring.name,
                                        color = if (isSelected) Color(0xFFFFD700) else Color.White,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = ring.subtitle,
                                        color = Color(0xFFFF8DA1),
                                        fontSize = 10.sp
                                    )
                                    Text(
                                        text = ring.description,
                                        color = Color.White.copy(alpha = 0.7f),
                                        fontSize = 9.sp,
                                        maxLines = 2,
                                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                    )
                                }

                                if (isSelected) {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFFFFD700)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Default.Check, contentDescription = "Selected", tint = Color.Black, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Button(
                    onClick = {
                        isSaving = true
                        val u1 = activeBond.user1Id
                        val u2 = activeBond.user2Id
                        val sortedKey = listOf(u1, u2).sorted().joinToString("_")

                        val batch = db.batch()
                        batch.update(db.collection("intimacy_bonds").document(activeBond.bondId), "activeMicLinkId", selectedRingId)
                        batch.set(db.collection("intimacy_bonds").document(sortedKey), mapOf("activeMicLinkId" to selectedRingId), SetOptions.merge())
                        batch.set(db.collection("intimacy_bonds").document("bond_$sortedKey"), mapOf("activeMicLinkId" to selectedRingId), SetOptions.merge())
                        if (u1.isNotBlank()) batch.set(db.collection("users").document(u1), mapOf("activeIntimacyBadge" to selectedRingId), SetOptions.merge())
                        if (u2.isNotBlank()) batch.set(db.collection("users").document(u2), mapOf("activeIntimacyBadge" to selectedRingId), SetOptions.merge())

                        batch.commit().addOnSuccessListener {
                            isSaving = false
                            Toast.makeText(context, "💍 Intimacy Ring Attached to Profile for Both Soulmates!", Toast.LENGTH_SHORT).show()
                            onDismiss()
                        }.addOnFailureListener {
                            isSaving = false
                            Toast.makeText(context, "Updated ring attachment!", Toast.LENGTH_SHORT).show()
                            onDismiss()
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                    contentPadding = PaddingValues()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(listOf(Color(0xFFFFD700), Color(0xFFFF4081))),
                                shape = RoundedCornerShape(12.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (isSaving) "Attaching..." else "Wear & Attach on Profile 💍",
                            color = Color.Black,
                            fontWeight = FontWeight.Black,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun IntimacyBondDetailsDialog(
    bond: IntimacyBond,
    currentUser: UserProfile,
    db: FirebaseFirestore,
    onDismiss: () -> Unit,
    onOpenChat: (UserProfile) -> Unit,
    onBondRemoved: () -> Unit
) {
    val context = LocalContext.current
    var showConfirmDelete by remember { mutableStateOf(false) }
    var isRemoving by remember { mutableStateOf(false) }

    val isU1 = bond.user1Id == currentUser.uid
    val pUid = if (isU1) bond.user2Id else bond.user1Id
    val pName = if (isU1) bond.user2Name else bond.user1Name
    val pPhoto = if (isU1) bond.user2Photo else bond.user1Photo
    val isCouple = bond.bondType.equals("couple", ignoreCase = true) || bond.bondType.equals("love", ignoreCase = true)
    val bondTitle = if (isCouple) "💍 Couple Intimacy Bond" else "👥 Bestie / Friendship Bond"

    if (showConfirmDelete) {
        AlertDialog(
            onDismissRequest = { if (!isRemoving) showConfirmDelete = false },
            title = { Text("Remove Intimacy Bond?", color = Color.White, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Are you sure you want to end and remove your $bondTitle with $pName? This bond slot will become empty.",
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        isRemoving = true
                        val u1 = bond.user1Id
                        val u2 = bond.user2Id
                        val sortedKey = if (u1 < u2) "${u1}_${u2}" else "${u2}_${u1}"
                        val batch = db.batch()
                        batch.delete(db.collection("intimacy_bonds").document(bond.bondId))
                        batch.delete(db.collection("intimacy_bonds").document(sortedKey))
                        batch.delete(db.collection("intimacy_bonds").document("bond_$sortedKey"))
                        if (u1.isNotBlank() && u2.isNotBlank()) {
                            batch.update(db.collection("users").document(u1), "bestFriends", com.google.firebase.firestore.FieldValue.arrayRemove(u2))
                            batch.update(db.collection("users").document(u2), "bestFriends", com.google.firebase.firestore.FieldValue.arrayRemove(u1))
                        }
                        batch.commit()
                            .addOnSuccessListener {
                                isRemoving = false
                                showConfirmDelete = false
                                Toast.makeText(context, "Intimacy bond with $pName permanently removed.", Toast.LENGTH_SHORT).show()
                                onBondRemoved()
                                onDismiss()
                            }
                            .addOnFailureListener { e ->
                                isRemoving = false
                                Toast.makeText(context, "Failed to remove: ${e.message}", Toast.LENGTH_SHORT).show()
                            }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444)),
                    enabled = !isRemoving
                ) {
                    Text(if (isRemoving) "Removing..." else "Yes, Remove", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showConfirmDelete = false },
                    enabled = !isRemoving
                ) {
                    Text("Cancel", color = Color.Gray)
                }
            },
            containerColor = Color(0xFF1E142B),
            shape = RoundedCornerShape(18.dp)
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = Color(0xFF140D20),
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.5.dp, Brush.horizontalGradient(if (isCouple) listOf(Color(0xFFFFD700), Color(0xFFFF4081)) else listOf(Color(0xFF2DD4BF), Color(0xFF6366F1)))),
            modifier = Modifier
                .fillMaxWidth(0.9f)
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Partner Avatar
                Box(
                    modifier = Modifier
                        .size(86.dp)
                        .clip(CircleShape)
                        .border(2.5.dp, if (isCouple) Color(0xFFFFD700) else Color(0xFF2DD4BF), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    AsyncImage(
                        model = (pPhoto.ifBlank { "https://images.unsplash.com/photo-1534528741775-53994a69daeb?auto=format&fit=crop&w=400&q=80" } as String),
                        contentDescription = pName,
                        modifier = Modifier.fillMaxSize().clip(CircleShape),
                        contentScale = ContentScale.Crop
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = pName,
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(4.dp))

                Surface(
                    color = if (isCouple) Color(0xFFE11D48) else Color(0xFF0D9488),
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = bondTitle,
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 3.dp)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Level", fontSize = 11.sp, color = Color.Gray)
                        Text("Lv.${bond.intimacyLevel}", fontSize = 16.sp, fontWeight = FontWeight.Black, color = Color(0xFFFFD700))
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Streak", fontSize = 11.sp, color = Color.Gray)
                        Text("🔥 ${bond.streakDays} Days", fontSize = 16.sp, fontWeight = FontWeight.Black, color = Color(0xFFFF9966))
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Chat button
                Button(
                    onClick = {
                        db.collection("users").document(pUid).get().addOnSuccessListener { d ->
                            if (d.exists()) {
                                onOpenChat(parseUserProfileFromDoc(d).copy(uid = d.id))
                                onDismiss()
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7C3AED)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().height(46.dp)
                ) {
                    Text("💬 Open Chat with $pName", color = Color.White, fontWeight = FontWeight.Bold)
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Remove Bond Button
                OutlinedButton(
                    onClick = { showConfirmDelete = true },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFEF4444)),
                    border = BorderStroke(1.dp, Color(0xFFEF4444)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().height(46.dp)
                ) {
                    Text("🗑️ Remove Intimacy Bond (रिमूव करें)", fontWeight = FontWeight.Bold)
                }

                Spacer(modifier = Modifier.height(8.dp))

                TextButton(onClick = onDismiss) {
                    Text("Close", color = Color.Gray)
                }
            }
        }
    }
}

@Composable
fun IntimacyRequestsDialog(
    currentUser: UserProfile,
    db: FirebaseFirestore,
    onDismiss: () -> Unit,
    onBondCreated: () -> Unit
) {
    val context = LocalContext.current
    val incomingRequests = remember { mutableStateListOf<Map<String, Any>>() }
    var isLoading by remember { mutableStateOf(true) }

    DisposableEffect(currentUser.uid) {
        val listener = db.collection("intimacy_requests")
            .whereEqualTo("status", "pending")
            .addSnapshotListener { snapshot, error ->
                isLoading = false
                if (snapshot != null) {
                    incomingRequests.clear()
                    snapshot.documents.forEach { doc ->
                        val data = doc.data?.toMutableMap() ?: mutableMapOf()
                        val rId = (data["receiverId"] as? String) ?: (data["recipientUid"] as? String) ?: ""
                        if (rId == currentUser.uid) {
                            data["docId"] = doc.id
                            incomingRequests.add(data)
                        }
                    }
                }
            }
        onDispose { listener.remove() }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = Color(0xFF140D20),
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.5.dp, Brush.horizontalGradient(listOf(Color(0xFFFFD700), Color(0xFFFF4081)))),
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .fillMaxHeight(0.75f)
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize().padding(18.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "💌 Intimacy & Love Zone",
                            color = Color(0xFFFFD700),
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Acceptance Notifications (${incomingRequests.size})",
                            color = Color.White.copy(alpha = 0.7f),
                            fontSize = 11.5.sp
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(32.dp).background(Color(0xFF26183B), CircleShape)
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White, modifier = Modifier.size(16.dp))
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                if (isLoading) {
                    Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = Color(0xFFFF4081))
                    }
                } else if (incomingRequests.isEmpty()) {
                    Box(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("💍", fontSize = 42.sp)
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "No Pending Acceptance Requests",
                                color = Color.White,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "When a friend sends you a Proposal Ring or Bestie Intimacy Request, it will appear here for you to accept!",
                                color = Color.White.copy(alpha = 0.6f),
                                fontSize = 11.5.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 24.dp)
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(incomingRequests, key = { it["docId"] as? String ?: UUID.randomUUID().toString() }) { req ->
                            val docId = req["docId"] as? String ?: ""
                            val senderId = req["senderId"] as? String ?: (req["senderUid"] as? String ?: "")
                            val senderName = req["senderName"] as? String ?: "Friend"
                            val senderPhoto = req["senderPhoto"] as? String ?: ""
                            val giftName = req["giftName"] as? String ?: "Intimacy Bond"
                            val bondType = req["bondType"] as? String ?: if (giftName.contains("Ring", ignoreCase = true)) "couple" else "bestie"

                            Surface(
                                color = Color(0xFF231636),
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, Color(0xFF3B2754))
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    AsyncImage(
                                        model = senderPhoto.ifBlank { "https://images.unsplash.com/photo-1534528741775-53994a69daeb?auto=format&fit=crop&w=400&q=80" },
                                        contentDescription = senderName,
                                        modifier = Modifier.size(50.dp).clip(CircleShape),
                                        contentScale = ContentScale.Crop
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(senderName, color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                                        Text("Sent: $giftName", color = Color(0xFFFFD700), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                        Text("Type: ${if (bondType == "couple") "💍 Couple" else "👥 Bestie"}", color = Color(0xFFFF4081), fontSize = 10.5.sp)
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Button(
                                            onClick = {
                                                val sortedKey = listOf(senderId, currentUser.uid).sorted().joinToString("_")
                                                val bondId = sortedKey
                                                val ringGiftId = ((req["giftId"] as? String) ?: (req["ringId"] as? String) ?: "proposal_ring_golden_rose").ifBlank { "proposal_ring_golden_rose" }
                                                val isProposalRing = ringGiftId.contains("ring", ignoreCase = true) || ringGiftId.contains("proposal", ignoreCase = true)
                                                val resolvedBondType = when {
                                                    isProposalRing -> "couple"
                                                    bondType.isNotBlank() -> bondType
                                                    ringGiftId.contains("bestie", ignoreCase = true) -> "bestie"
                                                    ringGiftId.contains("cyber", ignoreCase = true) -> "cyber"
                                                    else -> "couple"
                                                }
                                                val newBond = IntimacyBond(
                                                    bondId = bondId,
                                                    user1Id = senderId,
                                                    user2Id = currentUser.uid,
                                                    user1Name = senderName,
                                                    user2Name = currentUser.name,
                                                    user1Photo = senderPhoto,
                                                    user2Photo = currentUser.photo,
                                                    bondType = resolvedBondType,
                                                    intimacyLevel = 1,
                                                    streakDays = 1,
                                                    status = "active",
                                                    createdAt = System.currentTimeMillis(),
                                                    activeMicLinkId = ringGiftId
                                                )
                                                val batch = db.batch()
                                                batch.set(db.collection("intimacy_bonds").document(bondId), newBond)
                                                batch.set(db.collection("intimacy_bonds").document("bond_$bondId"), newBond)
                                                if (docId.isNotBlank()) {
                                                    batch.update(db.collection("intimacy_requests").document(docId), "status", "accepted")
                                                }
                                                // Link user bestFriends bidirectionally
                                                batch.update(db.collection("users").document(currentUser.uid), "bestFriends", com.google.firebase.firestore.FieldValue.arrayUnion(senderId))
                                                batch.update(db.collection("users").document(senderId), "bestFriends", com.google.firebase.firestore.FieldValue.arrayUnion(currentUser.uid))
                                                batch.set(db.collection("users").document(currentUser.uid), mapOf("activeIntimacyBadge" to ringGiftId), SetOptions.merge())
                                                batch.set(db.collection("users").document(senderId), mapOf("activeIntimacyBadge" to ringGiftId), SetOptions.merge())
                                                batch.commit().addOnSuccessListener {
                                                    Toast.makeText(context, "🎉 You & $senderName are now connected with Proposal Ring!", Toast.LENGTH_SHORT).show()
                                                    onBondCreated()
                                                }
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF16A34A)),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.height(32.dp)
                                        ) {
                                            Text("Accept", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                        }

                                        OutlinedButton(
                                            onClick = {
                                                if (docId.isNotBlank()) {
                                                    db.collection("intimacy_requests").document(docId).update("status", "declined")
                                                }
                                            },
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.Gray),
                                            border = BorderStroke(0.8.dp, Color.Gray),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.height(30.dp)
                                        ) {
                                            Text("Decline", fontSize = 10.sp, color = Color.LightGray)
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
}

private fun resolveAndHealRoomForOpen(
    db: FirebaseFirestore,
    room: RoomItem
): RoomItem {
    val isOriginalAudioCategory = room.category.isNotBlank() && room.category != "video_stream"
    val isCurrentlyVideo = room.category == "video_stream" || room.roomType == "video" || room.roomType == "video_pk" || room.isVideoRoom
    if (isOriginalAudioCategory && !room.isHostLive && isCurrentlyVideo) {
        val healUpdates = mapOf<String, Any>(
            "roomType" to "audio",
            "isVideoRoom" to false
        )
        db.collection("rooms").document(room.id).update(healUpdates)
        db.collection("intent_categories").document(room.category)
            .collection("rooms").document(room.id).update(healUpdates)
        return room.copy(roomType = "audio")
    }
    return if (isCurrentlyVideo) room.copy(roomType = "video", isWatchPartyActive = false) else if (room.roomType == "pk_battle") room else room.copy(roomType = "audio")
}
