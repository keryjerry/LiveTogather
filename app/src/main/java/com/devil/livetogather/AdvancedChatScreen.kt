package com.devil.livetogather

import androidx.compose.ui.res.painterResource
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextOverflow

import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import com.google.firebase.firestore.FieldValue

import android.app.Activity
import android.os.Build
import android.view.WindowManager
import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.VideoView
import android.widget.Toast
import android.util.Log
import android.widget.MediaController
import androidx.compose.ui.viewinterop.AndroidView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntOffset
import kotlin.math.roundToInt
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageMetadata
import com.google.firebase.storage.StorageReference
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.text.SimpleDateFormat
import kotlinx.coroutines.tasks.await

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Advanced1v1ChatScreen(
    currentUserId: String,
    currentUser: UserProfile,
    partner: UserProfile,
    db: FirebaseFirestore,
    onDismiss: () -> Unit,
    onUpdateCurrentUser: (UserProfile) -> Unit,
    onJumpToRoom: (RoomItem) -> Unit = {},
    onOpenVipService: () -> Unit = {}
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val matchId = remember(currentUserId, partner.uid) {
        listOf(currentUserId, partner.uid).sorted().joinToString("_")
    }

    // Real-Time Live Current User & Partner State Tracker
    var liveCurrentUser by remember(currentUserId) { mutableStateOf(currentUser) }
    LaunchedEffect(currentUser) {
        liveCurrentUser = currentUser
    }
    DisposableEffect(currentUserId) {
        if (currentUserId.isBlank()) return@DisposableEffect onDispose {}
        val listener = db.collection("users").document(currentUserId).addSnapshotListener { snap, _ ->
            if (snap != null && snap.exists()) {
                val u = parseUserProfileFromDoc(snap)
                if (u != null) {
                    liveCurrentUser = u
                    onUpdateCurrentUser(u)
                }
            }
        }
        onDispose { listener.remove() }
    }

    var livePartner by remember(partner.uid) { mutableStateOf(partner) }
    DisposableEffect(partner.uid) {
        if (partner.uid.isBlank()) return@DisposableEffect onDispose {}
        val listener = db.collection("users").document(partner.uid).addSnapshotListener { snap, _ ->
            if (snap != null && snap.exists()) {
                val u = parseUserProfileFromDoc(snap)
                if (u != null) {
                    livePartner = u
                }
            }
        }
        onDispose { listener.remove() }
    }

    var partnerActiveRoom by remember { mutableStateOf<RoomItem?>(null) }
    DisposableEffect(livePartner.current_room, livePartner.uid) {
        val targetRoomId = livePartner.current_room.trim()
        if (targetRoomId.isNotBlank()) {
            val listener = db.collection("rooms").document(targetRoomId).addSnapshotListener { snap, _ ->
                if (snap != null && snap.exists()) {
                    val r = parseRoomFromDoc(snap)
                    if (r != null && !r.isEnded && (r.isLive || r.isHostLive) &&
                        !r.statusMessage.equals("CLOSED", ignoreCase = true) &&
                        !r.statusMessage.equals("OFFLINE", ignoreCase = true)
                    ) {
                        partnerActiveRoom = r
                    } else {
                        partnerActiveRoom = null
                    }
                } else {
                    partnerActiveRoom = null
                }
            }
            onDispose { listener.remove() }
        } else if (livePartner.uid.isNotBlank()) {
            // Real-time fallback detection across live rooms (checks hostUid, hostId, AND active room members so older APKs are also detected!)
            val liveRoomsListener = db.collection("rooms")
                .whereEqualTo("isLive", true)
                .addSnapshotListener { snap, _ ->
                    val liveDocs = snap?.documents?.mapNotNull { parseRoomFromDoc(it) }?.filter { r ->
                        !r.isEnded && (r.isLive || r.isHostLive) &&
                            !r.statusMessage.equals("CLOSED", ignoreCase = true) &&
                            !r.statusMessage.equals("OFFLINE", ignoreCase = true) &&
                            !r.statusMessage.equals("DELETED", ignoreCase = true)
                    }.orEmpty()

                    val hostedLive = liveDocs.firstOrNull { r ->
                        r.hostUid == livePartner.uid || r.hostId == livePartner.uid
                    }
                    if (hostedLive != null) {
                        partnerActiveRoom = hostedLive
                    } else if (liveDocs.isNotEmpty()) {
                        var found = false
                        liveDocs.take(12).forEach { candidate ->
                            db.collection("rooms").document(candidate.id)
                                .collection("members").document(livePartner.uid)
                                .get()
                                .addOnSuccessListener { memSnap ->
                                    if (!found && memSnap.exists()) {
                                        found = true
                                        partnerActiveRoom = candidate
                                    }
                                }
                        }
                        if (!found) partnerActiveRoom = null
                    } else {
                        partnerActiveRoom = null
                    }
                }
            onDispose { liveRoomsListener.remove() }
        } else {
            partnerActiveRoom = null
            onDispose {}
        }
    }

    // Real-Time Blinking Online Indicator Animation
    val isPartnerOnline = livePartner.isUserOnline()
    val blinkAnim = rememberInfiniteTransition(label = "onlineBlink")
    val blinkAlpha by blinkAnim.animateFloat(
        initialValue = 0.35f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "blinkAlpha"
    )
    val blinkScale by blinkAnim.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "blinkScale"
    )

    // Real-time Private Call Permission State
    var callPermission by remember(matchId) { mutableStateOf<CallPermissionState?>(null) }
    var showCallUnlockDialog by remember { mutableStateOf(false) }
    var showCallPermissionDialog by remember { mutableStateOf(false) }
    var activePrivateCallSession by remember { mutableStateOf<PrivateCallSession?>(null) }
    DisposableEffect(matchId, currentUserId, partner.uid) {
        if (currentUserId.isBlank() || partner.uid.isBlank()) return@DisposableEffect onDispose {}
        val pairId = PrivateCallRepository.pairIdFor(currentUserId, partner.uid)
        val reg = db.collection("call_permissions").document(pairId)
            .addSnapshotListener { snap, _ ->
                callPermission = PrivateCallRepository.parsePermission(snap)
            }
        onDispose { reg.remove() }
    }

    // Guarantee that matches collection document exists with users array AND clear my unread count when opening chat
    LaunchedEffect(matchId) {
        if (currentUserId.isNotBlank() && partner.uid.isNotBlank()) {
            val matchRef = db.collection("matches").document(matchId)
            val ensureData = mapOf(
                "matchId" to matchId,
                "users" to listOf(currentUserId, partner.uid)
            )
            matchRef.set(ensureData, com.google.firebase.firestore.SetOptions.merge())
                .addOnSuccessListener {
                    matchRef.update("unreadCounts.$currentUserId", 0L)
                }
        }
    }

    // Real-time Chat State
    val chatMessages = remember { mutableStateListOf<ChatMessage>() }
    LaunchedEffect(matchId, chatMessages.size) {
        if (currentUserId.isNotBlank() && chatMessages.isNotEmpty()) {
            db.collection("matches").document(matchId)
                .update("unreadCounts.$currentUserId", 0L)
        }
    }
    var matchItem by remember { mutableStateOf<MatchItem?>(null) }
    var chatInput by remember { mutableStateOf("") }
    val isBlockedByMe = liveCurrentUser.blockedUserIds.contains(partner.uid) || currentUser.blockedUserIds.contains(partner.uid)
    val isBlockedByPartner = livePartner.blockedUserIds.contains(currentUserId)
    val isBlocked = isBlockedByMe
    val isEitherBlocked = isBlockedByMe || isBlockedByPartner

    // Mutual Follow State
    var isMutualFollow by remember { mutableStateOf<Boolean?>(null) }
    var amIFollowingPartner by remember { mutableStateOf(false) }
    var isPartnerFollowingMe by remember { mutableStateOf(false) }

    // Dialog & UI States
    var showChatMenu by remember { mutableStateOf(false) }
    var showClearConfirmDialog by remember { mutableStateOf(false) }
    var showReportConfirmDialog by remember { mutableStateOf(false) }
    var showChatGiftSheet by remember { mutableStateOf(false) }
    var lastMessageTimestamps by remember { mutableStateOf(listOf<Long>()) }
    var spamCooldownUntil by remember { mutableStateOf(0L) }
    var selectedUnlockGift by remember { mutableStateOf<StoreItem?>(null) }
    var isSubmittingUnlockGift by remember { mutableStateOf(false) }
    var showIntimacyCenterDialog by remember { mutableStateOf(false) }

    // Default strict FLAG_SECURE screenshot blocking with mutual consent toggle
    val currentActivity = context as? Activity
    val isScreenshotAllowed = matchItem?.screenshotAllowed == true
    DisposableEffect(isScreenshotAllowed, currentActivity) {
        if (currentActivity != null) {
            if (isScreenshotAllowed) {
                currentActivity.window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
            } else {
                currentActivity.window.setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)
            }
        }
        var captureCallback: Activity.ScreenCaptureCallback? = null
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE && currentActivity != null) {
            captureCallback = Activity.ScreenCaptureCallback {
                val sysMsg = ChatMessage(
                    senderId = "system",
                    text = "📸 ${currentUser.name} has taken a screenshot of this conversation",
                    type = "system",
                    timestamp = System.currentTimeMillis()
                )
                db.collection("matches").document(matchId).collection("messages").add(sysMsg)
            }
            try {
                currentActivity.registerScreenCaptureCallback(currentActivity.mainExecutor, captureCallback)
            } catch (e: Exception) {
                Log.w("AdvancedChat", "ScreenCaptureCallback error: ${e.message}")
            }
        }
        onDispose {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE && currentActivity != null && captureCallback != null) {
                try {
                    currentActivity.unregisterScreenCaptureCallback(captureCallback)
                } catch (e: Exception) {}
            }
            currentActivity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }

    var showProposalDialog by remember { mutableStateOf(false) }
    var showMediaTrustDialog by remember { mutableStateOf(false) }
    var showPartnerProfile by remember { mutableStateOf(false) }
    var playingVideoUrl by remember { mutableStateOf<String?>(null) }

    // Voice Note State
    var isRecordingVoice by remember { mutableStateOf(false) }
    var voiceRecordDuration by remember { mutableIntStateOf(0) }
    var currentlyPlayingUrl by remember { mutableStateOf<String?>(null) }

    // Image and video picker launcher
    val mediaPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            val mimeType = context.contentResolver.getType(uri)
                ?: android.webkit.MimeTypeMap.getSingleton()
                    .getMimeTypeFromExtension(android.webkit.MimeTypeMap.getFileExtensionFromUrl(uri.toString()))
                ?: ""
            if (!mimeType.startsWith("image/")) {
                Toast.makeText(context, "Video sharing is disabled in inbox. You can share photos and send luxury gifts.", Toast.LENGTH_SHORT).show()
                return@rememberLauncherForActivityResult
            } else {
                coroutineScope.launch {
                    var uploadedStorageRef: StorageReference? = null
                    try {
                        Toast.makeText(context, "Uploading media…", Toast.LENGTH_SHORT).show()
                        val extension = when {
                            mimeType.startsWith("image/") -> mimeType.substringAfter('/').substringBefore(';').ifBlank { "jpg" }
                            else -> mimeType.substringAfter('/').substringBefore(';').ifBlank { "mp4" }
                        }
                        val storageRef = FirebaseStorage.getInstance().reference
                            .child("matches/$matchId/messages/${UUID.randomUUID()}.$extension")
                        val metadata = StorageMetadata.Builder().setContentType(mimeType).build()
                        val uploadedMedia = storageRef.putFile(uri, metadata).await()
                        uploadedStorageRef = storageRef
                        val downloadUrl = uploadedMedia.storage.downloadUrl.await().toString()
                        val isImage = mimeType.startsWith("image/")
                        val messageText = if (isImage) "📷 Photo" else "🎥 Video"
                        val mediaMsg = ChatMessage(
                            senderId = currentUserId,
                            text = messageText,
                            type = if (isImage) "image" else "video",
                            mediaUrl = downloadUrl,
                            timestamp = System.currentTimeMillis(),
                            mediaMimeType = mimeType
                        )
                        val matchRef = db.collection("matches").document(matchId)
                        val batch = db.batch()
                        batch.set(matchRef.collection("messages").document(), mediaMsg)
                        batch.set(matchRef, mapOf(
                            "matchId" to matchId,
                            "users" to listOf(currentUserId, partner.uid),
                            "lastMessage" to messageText,
                            "lastSenderId" to currentUserId,
                            "lastMessageTimestamp" to mediaMsg.timestamp,
                            "timestamp" to mediaMsg.timestamp
                        ), SetOptions.merge())
                        batch.update(
                            matchRef,
                            "unreadCounts.${partner.uid}", com.google.firebase.firestore.FieldValue.increment(1L),
                            "unreadCounts.$currentUserId", 0L
                        )
                        batch.commit().await()
                        Toast.makeText(context, "Media sent! ✨", Toast.LENGTH_SHORT).show()
                    } catch (e: Exception) {
                        Log.e("AdvancedChat", "Failed to upload or send chat media", e)
                        try {
                            uploadedStorageRef?.delete()?.await()
                        } catch (cleanupError: Exception) {
                            Log.w("AdvancedChat", "Failed to remove unsent chat media", cleanupError)
                        }
                        Toast.makeText(context, "Failed to send media: ${e.localizedMessage ?: "Please try again."}", Toast.LENGTH_LONG).show()
                    }
                }
            }
        }
    }

    // Audio Permission Launcher
    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val started = ChatMediaEngine.startVoiceRecording(context)
            if (started) {
                isRecordingVoice = true
                voiceRecordDuration = 0
            }
        } else {
            Toast.makeText(context, "Microphone permission is required to record voice clips.", Toast.LENGTH_SHORT).show()
        }
    }

    // Timer for voice recording
    LaunchedEffect(isRecordingVoice) {
        if (isRecordingVoice) {
            while (isRecordingVoice) {
                delay(1000L)
                voiceRecordDuration += 1
            }
        }
    }

    DisposableEffect(matchId) {
        val matchListener = db.collection("matches").document(matchId)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    Log.e("AdvancedChat", "Failed to listen for match updates", error)
                } else if (snap != null && snap.exists()) {
                    matchItem = snap.toObject(MatchItem::class.java)
                }
            }
        val messagesListener = db.collection("matches").document(matchId).collection("messages")
            .orderBy("timestamp", Query.Direction.ASCENDING)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    Log.e("AdvancedChat", "Failed to listen for chat messages", error)
                } else if (snap != null) {
                    val msgs = snap.documents.mapNotNull { it.toObject(ChatMessage::class.java) }
                    chatMessages.clear()
                    chatMessages.addAll(msgs)
                }
            }
        onDispose {
            matchListener.remove()
            messagesListener.remove()
        }
    }

    // 3. Check Mutual Follow Status
    fun refreshFollowStatus() {
        if (partner.uid.startsWith("companion_")) {
            // For companion demo user, mutual follow is guaranteed & auto-synced
            isMutualFollow = true
            amIFollowingPartner = true
            isPartnerFollowingMe = true
            db.collection("users").document(currentUserId).collection("followers").document(partner.uid)
                .set(mapOf("uid" to partner.uid, "name" to partner.name, "timestamp" to System.currentTimeMillis()), SetOptions.merge())
            db.collection("users").document(partner.uid).collection("followers").document(currentUserId)
                .set(mapOf("uid" to currentUserId, "name" to currentUser.name, "timestamp" to System.currentTimeMillis()), SetOptions.merge())
        } else {
            ChatMediaEngine.checkMutualFollow(db, currentUserId, partner.uid) { isMutual, amIFollowing, partnerFollows ->
                isMutualFollow = isMutual
                amIFollowingPartner = amIFollowing
                isPartnerFollowingMe = partnerFollows
            }
        }
    }

    LaunchedEffect(currentUserId, partner.uid) {
        refreshFollowStatus()
    }

    val listState = rememberLazyListState()
    LaunchedEffect(chatMessages.size) {
        if (chatMessages.isNotEmpty()) {
            listState.animateScrollToItem(chatMessages.size - 1)
        }
    }

    val isChatUnlocked = (matchItem?.isUnlocked == true) || chatMessages.any { it.type == "unlock_gift" }
    val canMessageInChat = (isMutualFollow == true) || isChatUnlocked

    // Real-Time Screenshot Detection (Logs "<Name> took a screenshot!" in Chat Inbox)
    DisposableEffect(matchId, currentUserId) {
        val activity = context as? android.app.Activity
        var lastLoggedAt = 0L
        fun logScreenshotInChat() {
            val now = System.currentTimeMillis()
            if (now - lastLoggedAt < 3000L || matchId.isBlank() || currentUserId.isBlank()) return
            lastLoggedAt = now
            val who = liveCurrentUser.name.ifBlank { currentUser.name.ifBlank { "User" } }
            val msgId = "ss_${currentUserId}_$now"
            val ssText = "📸 $who took a screenshot!"
            db.collection("matches").document(matchId)
                .collection("messages").document(msgId)
                .set(
                    mapOf(
                        "id" to msgId,
                        "senderId" to currentUserId,
                        "senderName" to who,
                        "text" to ssText,
                        "type" to "system_screenshot",
                        "timestamp" to now,
                        "isRead" to false
                    )
                )
            db.collection("matches").document(matchId)
                .set(
                    mapOf(
                        "lastMessage" to ssText,
                        "lastMessageTime" to now,
                        "lastSenderId" to currentUserId
                    ),
                    com.google.firebase.firestore.SetOptions.merge()
                )
        }

        val screenCaptureCallback = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.UPSIDE_DOWN_CAKE && activity != null) {
            val cb = android.app.Activity.ScreenCaptureCallback {
                logScreenshotInChat()
            }
            try {
                activity.registerScreenCaptureCallback(context.mainExecutor, cb)
            } catch (_: Exception) {}
            cb
        } else null

        val contentObserver = if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val obs = object : android.database.ContentObserver(android.os.Handler(android.os.Looper.getMainLooper())) {
                override fun onChange(selfChange: Boolean, uri: android.net.Uri?) {
                    super.onChange(selfChange, uri)
                    if (uri != null && uri.toString().contains("images", ignoreCase = true)) {
                        logScreenshotInChat()
                    }
                }
            }
            try {
                context.contentResolver.registerContentObserver(
                    android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                    true,
                    obs
                )
            } catch (_: Exception) {}
            obs
        } else null

        onDispose {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.UPSIDE_DOWN_CAKE && activity != null && screenCaptureCallback != null) {
                try { activity.unregisterScreenCaptureCallback(screenCaptureCallback) } catch (_: Exception) {}
            }
            if (contentObserver != null) {
                try { context.contentResolver.unregisterContentObserver(contentObserver) } catch (_: Exception) {}
            }
        }
    }
    val currentIntimacyLevel = IntimacyXpEngine.calculateLevelFromXp(matchItem?.intimacyXp ?: 0L)
    val currentStreak = matchItem?.chatStreakDays ?: 1
    val canSendMedia = matchItem?.mediaSharingAllowed?.get(currentUserId) == true
    val isHeartUnlocked = currentStreak >= 2 || (matchItem?.intimacyXp ?: 0L) >= 100L
    val isDoubleHeartUnlocked = currentIntimacyLevel >= 5

    // Pulsing heart animation
    val infiniteTransition = rememberInfiniteTransition(label = "heart_pulse")
    val heartScale by infiniteTransition.animateFloat(
        initialValue = 0.95f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(650, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "heart_scale"
    )

    androidx.compose.ui.window.Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFFF7F5FF))
        ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
        ) {
            // -------------------------------------------------------------
            // 1. BRIGHT CHAT HEADER (BACK, AVATAR, STREAK BADGE, HEARTS & 3-DOTS)
            // -------------------------------------------------------------
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(listOf(Color(0xFFEDE7FF), Color(0xFFFFFFFF)))
                    )
                    .statusBarsPadding()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onDismiss) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color(0xFF151726))
                }

                Box(
                    modifier = Modifier.clickable { showPartnerProfile = true },
                    contentAlignment = Alignment.BottomEnd
                ) {
                    AsyncImage(
                        model = livePartner.photo.ifEmpty { "https://images.unsplash.com/photo-1534528741775-53994a69daeb" },
                        contentDescription = livePartner.name,
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .border(1.5.dp, if (isDoubleHeartUnlocked) Color(0xFFFF3B6B) else Color(0xFF7C3AED), CircleShape),
                        contentScale = ContentScale.Crop
                    )
                    Surface(
                        color = if (isPartnerOnline) Color(0xFF10B981).copy(alpha = blinkAlpha) else Color(0xFF94A3B8),
                        shape = CircleShape,
                        border = BorderStroke(1.5.dp, Color.White),
                        modifier = Modifier
                            .size(11.dp)
                            .graphicsLayer(scaleX = if (isPartnerOnline) blinkScale else 1f, scaleY = if (isPartnerOnline) blinkScale else 1f)
                    ) {}
                }

                Spacer(modifier = Modifier.width(10.dp))

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { showPartnerProfile = true }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = livePartner.name,
                            color = Color(0xFF151726),
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        BlueLevelBadgePill(level = livePartner.getEffectiveWealthLevel())
                        if (isBlocked) {
                            Text(
                                "[Blocked]",
                                color = Color(0xFFDC2626),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .background(Color(0xFFFEE2E2), RoundedCornerShape(4.dp))
                                    .padding(horizontal = 4.dp, vertical = 1.dp)
                            )
                        }
                    }

                    // Online Presence & Active Room Indicator (Hidden when blocked either way)
                    Text(
                        text = when {
                            isEitherBlocked -> "🚫 Blocked"
                            partnerActiveRoom != null -> "🎙️ In Room: ${partnerActiveRoom!!.title.take(14)}"
                            isPartnerOnline -> "🟢 Online"
                            else -> "⚪ Offline"
                        },
                        color = when {
                            isEitherBlocked -> Color(0xFFDC2626)
                            partnerActiveRoom != null -> Color(0xFFDB2777)
                            isPartnerOnline -> Color(0xFF059669)
                            else -> Color(0xFF8B90A7)
                        },
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    // Intimacy Streak & Level Badge
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Surface(
                            color = Color(0xFFFFF7E6),
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(0.8.dp, Color(0xFFF59E0B).copy(alpha = 0.55f))
                        ) {
                            Text(
                                text = "🔥 Day $currentStreak • Lv.$currentIntimacyLevel",
                                color = Color(0xFFB45309),
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    }
                }

                // Premium Private Call Trigger (Hidden & blocked when either user blocked the other)
                val isCallUnlocked = liveCurrentUser.isEligibleForPrivateCall()
                val permStatus = callPermission?.status ?: "none"
                val hasIncomingCallReq = permStatus == "pending" && callPermission?.receiverUid == currentUserId
                if (!isEitherBlocked) {
                    PremiumTopBarCallButton(
                        isUnlocked = isCallUnlocked,
                        permissionStatus = permStatus,
                        hasIncomingRequest = hasIncomingCallReq,
                        onClick = {
                            if (isEitherBlocked) return@PremiumTopBarCallButton
                            if (!isCallUnlocked) {
                                showCallUnlockDialog = true
                            } else if (permStatus == "accepted") {
                                PrivateCallRepository.startPrivateCall(
                                    db = db,
                                    caller = liveCurrentUser,
                                    receiver = livePartner,
                                    onSuccess = { session -> activePrivateCallSession = session },
                                    onError = { err -> Toast.makeText(context, err, Toast.LENGTH_SHORT).show() }
                                )
                            } else {
                                showCallPermissionDialog = true
                            }
                        }
                    )

                    // Heart Proposal Trigger Icon (Single Heart / Double Heart)
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 4.dp)
                            .clip(CircleShape)
                            .clickable {
                                if (isEitherBlocked) return@clickable
                                if (isHeartUnlocked) {
                                    showProposalDialog = true
                                } else {
                                    Toast.makeText(context, "Keep chatting to reach Level 2 and unlock Intimacy Proposal! ❤️", Toast.LENGTH_SHORT).show()
                                }
                            }
                            .padding(6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isDoubleHeartUnlocked) {
                            Text(
                                text = "💞",
                                fontSize = 22.sp,
                                modifier = Modifier.scale(heartScale)
                            )
                        } else if (isHeartUnlocked) {
                            Text(
                                text = "❤️",
                                fontSize = 20.sp,
                                modifier = Modifier.scale(heartScale)
                            )
                        } else {
                            Text(
                                text = "🤍",
                                fontSize = 18.sp,
                                color = Color.Gray.copy(alpha = 0.6f)
                            )
                        }
                    }
                }

                // 3-Dots Menu
                Box {
                    IconButton(onClick = { showChatMenu = true }) {
                        Icon(Icons.Default.MoreVert, contentDescription = "Options", tint = Color(0xFF151726))
                    }
                    DropdownMenu(
                        expanded = showChatMenu,
                        onDismissRequest = { showChatMenu = false },
                        modifier = Modifier.background(Color.White),
                        properties = androidx.compose.ui.window.PopupProperties(focusable = true)
                    ) {
                        DropdownMenuItem(
                            text = { Text("🧹 Clear Chat History", color = Color(0xFF151726), fontSize = 13.sp) },
                            onClick = {
                                showChatMenu = false
                                showClearConfirmDialog = true
                            }
                        )

                        val partnerAllowed = matchItem?.mediaSharingAllowed?.get(partner.uid) == true
                        DropdownMenuItem(
                            text = {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        if (partnerAllowed) "📷 Allow ${partner.name} Media: ON" else "📷 Allow ${partner.name} Media: OFF",
                                        color = if (partnerAllowed) Color(0xFF059669) else Color(0xFF475569),
                                        fontSize = 12.5.sp
                                    )
                                }
                            },
                            onClick = {
                                showChatMenu = false
                                val newSetting = !partnerAllowed
                                ChatMediaEngine.setMediaSharingPermission(db, matchId, partner.uid, newSetting) { success ->
                                    if (success) {
                                        Toast.makeText(context, if (newSetting) "Enabled photo sharing for ${partner.name}" else "Disabled photo sharing for ${partner.name}", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }
                        )

                        val isPermitted = matchItem?.screenshotAllowed == true
                        DropdownMenuItem(
                            text = {
                                Text(
                                    if (isPermitted) "🛡️ Screenshots: PERMITTED" else "🔒 Screenshots: BLOCKED (Default)",
                                    color = if (isPermitted) Color(0xFFD97706) else Color(0xFF059669),
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            },
                            onClick = {
                                showChatMenu = false
                                val newAllow = !isPermitted
                                db.collection("matches").document(matchId).update("screenshotAllowed", newAllow)
                                Toast.makeText(context, if (newAllow) "Screenshots temporarily permitted" else "Screenshots strictly blocked", Toast.LENGTH_SHORT).show()
                            }
                        )

                        DropdownMenuItem(
                            text = { Text("🚨 Report User", color = Color(0xFFEA580C), fontSize = 13.sp) },
                            onClick = {
                                showChatMenu = false
                                showReportConfirmDialog = true
                            }
                        )

                        HorizontalDivider(color = Color(0xFFEAE8F2), thickness = 0.8.dp)

                        DropdownMenuItem(
                            text = {
                                Text(
                                    if (isBlocked) "✅ Unblock User" else "🚫 Block User",
                                    color = if (isBlocked) Color(0xFF059669) else Color(0xFFDC2626),
                                    fontSize = 13.sp
                                )
                            },
                            onClick = {
                                showChatMenu = false
                                val nowBlocking = !isBlocked
                                val updatedBlocked = if (isBlocked) liveCurrentUser.blockedUserIds - partner.uid else (liveCurrentUser.blockedUserIds + partner.uid).distinct()
                                val updated = liveCurrentUser.copy(blockedUserIds = updatedBlocked)
                                onUpdateCurrentUser(updated)
                                db.collection("users").document(currentUserId).update("blockedUserIds", updatedBlocked)
                                if (nowBlocking) {
                                    // Immediately sever mutual follows & call permissions so blocked user cannot follow or call
                                    val pairId = PrivateCallRepository.pairIdFor(currentUserId, partner.uid)
                                    val batch = db.batch()
                                    batch.delete(db.collection("users").document(currentUserId).collection("following").document(partner.uid))
                                    batch.delete(db.collection("users").document(currentUserId).collection("followers").document(partner.uid))
                                    batch.delete(db.collection("users").document(partner.uid).collection("following").document(currentUserId))
                                    batch.delete(db.collection("users").document(partner.uid).collection("followers").document(currentUserId))
                                    batch.delete(db.collection("call_permissions").document(pairId))
                                    batch.commit()
                                }
                                Toast.makeText(context, if (isBlocked) "${partner.name} unblocked" else "${partner.name} blocked", Toast.LENGTH_SHORT).show()
                            }
                        )
                    }
                }
            }
            HorizontalDivider(color = Color(0xFFECEAF5), thickness = 1.dp)

            if (!isEitherBlocked && callPermission?.status == "pending" && callPermission?.receiverUid == currentUserId) {
                InChatCallPermissionBanner(
                    partnerName = livePartner.name,
                    onAccept = {
                        PrivateCallRepository.respondPermissionRequest(
                            db = db,
                            pairId = callPermission!!.pairId,
                            accept = true,
                            onSuccess = {
                                Toast.makeText(context, "Private calling unlocked with ${livePartner.name}!", Toast.LENGTH_SHORT).show()
                            }
                        )
                    },
                    onDecline = {
                        PrivateCallRepository.respondPermissionRequest(
                            db = db,
                            pairId = callPermission!!.pairId,
                            accept = false
                        )
                    }
                )
            }

            // -------------------------------------------------------------
            // 1.5 INBOX REAL-TIME ROOM JUMP EQUALIZER BANNER (Room Name + 8-Digit ID + Live Equalizer + Jump)
            // -------------------------------------------------------------
            if (partnerActiveRoom != null) {
                val currentTargetRoom = partnerActiveRoom!!
                val isHost = currentTargetRoom.hostUid == livePartner.uid || currentTargetRoom.hostId == livePartner.uid
                val publicRoomId = remember(currentTargetRoom.id, currentTargetRoom.roomId) {
                    when {
                        currentTargetRoom.roomId.length == 8 && currentTargetRoom.roomId.all { it.isDigit() } -> currentTargetRoom.roomId
                        currentTargetRoom.id.length == 8 && currentTargetRoom.id.all { it.isDigit() } -> currentTargetRoom.id
                        else -> (10000000 + kotlin.math.abs(currentTargetRoom.id.hashCode()) % 90000000).toString()
                    }
                }
                Surface(
                    color = Color(0xFF0F172A).copy(alpha = 0.72f),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(
                        1.4.dp,
                        Brush.horizontalGradient(
                            listOf(
                                Color(0xFFFF3D8B),
                                Color(0xFF8B5CF6),
                                Color(0xFF00E5FF)
                            )
                        )
                    ),
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                        .clickable {
                            onDismiss()
                            onJumpToRoom(currentTargetRoom)
                        }
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(60.dp)
                    ) {
                        // Full-width Long Glossy & Colorful Animated Equalizer Layer
                        DenseGalaAudioEqualizer(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 6.dp, vertical = 4.dp)
                                .alpha(0.84f),
                            barCount = 42,
                            styleTheme = "event_theme_cyber_neon"
                        )

                        // Glossy top-glass shine + subtle readability gradient
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            Color.White.copy(alpha = 0.16f),
                                            Color(0xFF0F172A).copy(alpha = 0.24f),
                                            Color(0xFF090D16).copy(alpha = 0.52f)
                                        )
                                    )
                                )
                        )

                        // Overlaid Room Name, Room Number & Jump Pill
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Surface(
                                        color = Color(0xFFFF1744).copy(alpha = 0.90f),
                                        shape = RoundedCornerShape(4.dp)
                                    ) {
                                        Text(
                                            text = if (isHost) "🔴 LIVE" else "🎙️ IN ROOM",
                                            color = Color.White,
                                            fontSize = 8.5.sp,
                                            fontWeight = FontWeight.Black,
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = currentTargetRoom.title.ifBlank { currentTargetRoom.roomName.ifBlank { "${livePartner.name}'s Voice Room" } },
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Room #$publicRoomId • ${livePartner.name} chatting now",
                                    color = Color(0xFFE0E7FF),
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            // Jump Action Pill
                            Button(
                                onClick = {
                                    onDismiss()
                                    onJumpToRoom(currentTargetRoom)
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEC4899).copy(alpha = 0.92f)),
                                shape = RoundedCornerShape(50),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                                modifier = Modifier.height(30.dp)
                            ) {
                                Text(
                                    text = "Jump 🚀",
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }
                        }
                    }
                }
            }

            // -------------------------------------------------------------
            // 2. CHAT MESSAGES LIST
            // -------------------------------------------------------------
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Mutual Follow Warning Banner inside chat if not mutual
                if (isMutualFollow == false) {
                    item {
                        Surface(
                            color = Color(0xFF2A1B38),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, Color(0xFFFF5252).copy(alpha = 0.6f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text("🔒 Mutual Follow Required", color = Color(0xFFFF5252), fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    "Both you and ${partner.name} must follow each other before chatting.",
                                    color = Color.White.copy(alpha = 0.75f),
                                    fontSize = 11.5.sp,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                if (!amIFollowingPartner) {
                                    Button(
                                        onClick = {
                                            ChatMediaEngine.followUser(db, currentUser, partner) { success ->
                                                if (success) {
                                                    Toast.makeText(context, "Followed ${partner.name}! 🌟", Toast.LENGTH_SHORT).show()
                                                    refreshFollowStatus()
                                                }
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = BrandCoral),
                                        shape = RoundedCornerShape(50)
                                    ) {
                                        Text("+ Follow ${partner.name}", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    }
                                } else {
                                    Text("⏳ You followed ${partner.name}. Waiting for follow back...", color = Color(0xFFFFD700), fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }

                // Luxury Gift First Message Unlock Section (Only required when NOT mutually following)
                if (isMutualFollow == false && !isChatUnlocked) {
                    item {
                        Surface(
                            color = Color(0xFF1A1226),
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.2.dp, Brush.horizontalGradient(listOf(Color(0xFFFFD700), Color(0xFFFF4081)))),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 10.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text("👑 Select Gift to Unlock Chat", color = Color(0xFFFFD700), fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    "Send a 5,000+ 💎 luxury gift to ${partner.name} to unlock permanent messaging. Gifts below 5,000 💎 cannot unlock.",
                                    color = Color.White.copy(alpha = 0.8f),
                                    fontSize = 11.5.sp,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text("Your Balance: ${currentUser.diamonds} 💎", color = Color(0xFF00E5FF), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.height(10.dp))

                                val unlockGiftList = listOf(
                                    Triple("Rose Proposal", 75000L, "🌹"),
                                    Triple("Princess Ruby", 65000L, "💎"),
                                    Triple("Lost Treasure", 90000L, "👑"),
                                    Triple("Royal Solitaire", 150000L, "💍"),
                                    Triple("Golden Heart", 5000L, "💖"),
                                    Triple("Sweet Heart", 2000L, "🤍"),
                                    Triple("Small Candy", 500L, "🍬")
                                )

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    unlockGiftList.forEach { (gName, gPrice, gEmoji) ->
                                        val isEligible = gPrice >= 5000L
                                        val isSelected = selectedUnlockGift?.name == gName
                                        Surface(
                                            color = if (isSelected) Color(0xFF381D4A) else if (isEligible) Color(0xFF221633) else Color(0xFF16131D),
                                            shape = RoundedCornerShape(12.dp),
                                            border = BorderStroke(
                                                1.dp,
                                                if (isSelected) Color(0xFFFFD700) else if (isEligible) Color(0xFF4A3860) else Color(0xFF26202E)
                                            ),
                                            modifier = Modifier
                                                .width(105.dp)
                                                .clickable(enabled = isEligible) {
                                                    selectedUnlockGift = StoreItem(
                                                        id = gName.lowercase().replace(" ", "_"),
                                                        name = gName,
                                                        category = "unlock_gift",
                                                        subCategory = "Unlock",
                                                        diamondPrice = gPrice,
                                                        iconEmoji = gEmoji
                                                    )
                                                }
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(8.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally
                                            ) {
                                                Text(gEmoji, fontSize = 24.sp)
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text(gName, color = if (isEligible) Color.White else Color.Gray, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                                Text("💎 $gPrice", color = if (isEligible) Color(0xFF00E5FF) else Color.DarkGray, fontSize = 9.5.sp)
                                                if (!isEligible) {
                                                    Spacer(modifier = Modifier.height(2.dp))
                                                    Text("🔒 Min 5k Req", color = Color(0xFFFF5252), fontSize = 8.sp, fontWeight = FontWeight.SemiBold)
                                                }
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(14.dp))

                                val giftToSend = selectedUnlockGift ?: StoreItem(id = "golden_heart", name = "Golden Heart", category = "unlock_gift", subCategory = "Unlock", diamondPrice = 5000L, iconEmoji = "💖")
                                Button(
                                    onClick = {
                                        if (isSubmittingUnlockGift) return@Button
                                        val effectiveDiamonds = maxOf(liveCurrentUser.diamonds, currentUser.diamonds)
                                        if (effectiveDiamonds < giftToSend.diamondPrice) {
                                            Toast.makeText(context, "Insufficient diamonds! Need ${giftToSend.diamondPrice} 💎", Toast.LENGTH_LONG).show()
                                            return@Button
                                        }
                                        isSubmittingUnlockGift = true
                                        ChatMediaEngine.unlockFirstMessageWithGift(
                                            db = db,
                                            matchId = matchId,
                                            sender = liveCurrentUser.copy(diamonds = effectiveDiamonds),
                                            receiver = partner,
                                            giftDiamonds = giftToSend.diamondPrice
                                        ) { success, msg ->
                                            isSubmittingUnlockGift = false
                                            Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                                            if (success) {
                                                onUpdateCurrentUser(currentUser.copy(diamonds = (currentUser.diamonds - giftToSend.diamondPrice).coerceAtLeast(0L)))
                                                // Post gift visual message
                                                val giftMsg = ChatMessage(
                                                    senderId = currentUserId,
                                                    text = "🎁 Sent ${giftToSend.name} & Unlocked Chat!",
                                                    type = "gift",
                                                    giftAmount = giftToSend.diamondPrice,
                                                    mediaUrl = giftToSend.iconEmoji,
                                                    timestamp = System.currentTimeMillis()
                                                )
                                                db.collection("matches").document(matchId).collection("messages").add(giftMsg)
                                            }
                                        }
                                    },
                                    enabled = !isSubmittingUnlockGift,
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFD700)),
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier.fillMaxWidth().height(42.dp)
                                ) {
                                    Text(
                                        "🎁 Send ${giftToSend.name} (${giftToSend.diamondPrice} 💎) & Unlock Chat",
                                        color = Color.Black,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 11.5.sp
                                    )
                                }
                            }
                        }
                    }
                }

                // Render Messages
                items(chatMessages) { msg ->
                    val isMe = msg.senderId == currentUserId

                    when (msg.type) {
                        "gift" -> {
                            val resolvedThumb = when {
                                msg.giftId.isNotBlank() && giftThumbnailResourceId(msg.giftId) != 0 -> giftThumbnailResourceId(msg.giftId)
                                msg.giftId.isNotBlank() && (msg.giftId.contains("ring", true) || msg.giftId.contains("proposal", true)) -> getProposalRingThumbRes(msg.giftId)
                                msg.giftId.isNotBlank() -> LuxuryStoreCatalog.allItems.firstOrNull { it.id == msg.giftId }?.drawableRes ?: 0
                                else -> 0
                            }
                            val timeStr = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(msg.timestamp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = if (isMe) Arrangement.End else Arrangement.Start
                            ) {
                                Surface(
                                    color = if (isMe) Color(0xFFF3EEFF) else Color.White,
                                    shape = RoundedCornerShape(16.dp),
                                    border = BorderStroke(1.2.dp, Color(0xFFF59E0B).copy(alpha = 0.7f)),
                                    modifier = Modifier.widthIn(min = 190.dp, max = 270.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (resolvedThumb != 0) {
                                            Image(
                                                painter = painterResource(id = resolvedThumb),
                                                contentDescription = msg.giftName.ifBlank { "Gift" },
                                                modifier = Modifier
                                                    .size(50.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .border(1.dp, Color(0xFFF59E0B).copy(alpha = 0.6f), RoundedCornerShape(10.dp)),
                                                contentScale = ContentScale.Crop
                                            )
                                        } else {
                                            Box(
                                                modifier = Modifier
                                                    .size(46.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(Color(0xFFFFF7E6)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text("🎁", fontSize = 24.sp)
                                            }
                                        }
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = msg.giftName.ifBlank { msg.text.removePrefix("🎁 Sent ").ifBlank { "Luxury Gift" } },
                                                color = Color(0xFFB45309),
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 13.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${msg.text} • %,d 💎".format(msg.giftAmount),
                                                color = Color(0xFF151726),
                                                fontSize = 11.5.sp,
                                                maxLines = 2
                                            )
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = timeStr,
                                                color = Color(0xFF8B90A7),
                                                fontSize = 9.5.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        "unlock_gift" -> {
                            // Luxury Unlock Announcement
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Surface(
                                    color = Color(0xFF2B1D0E),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, Color(0xFFFFD700).copy(alpha = 0.8f)),
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("👑", fontSize = 16.sp)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(msg.text, color = Color(0xFFFFD700), fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }

                        "room_invite" -> {
                            val targetRId = msg.inviteRoomId.ifBlank { msg.text.substringAfter("ID:", "").trim() }
                            val inviteTimeStr = remember(msg.timestamp) {
                                SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date(msg.timestamp))
                            }
                            RoomInvitationChatCard(
                                roomName = msg.inviteRoomName.ifBlank { msg.text.ifBlank { "Voice Hangout Room" } },
                                roomTag = msg.inviteRoomTag.ifBlank { "Chat" },
                                roomId = targetRId,
                                isMe = isMe,
                                timeStr = inviteTimeStr,
                                roomThumbnailUrl = msg.mediaUrl,
                                onJoinClick = {
                                    if (targetRId.isNotBlank()) {
                                        db.collection("rooms").document(targetRId).get()
                                            .addOnSuccessListener { snap ->
                                                val parsed = if (snap.exists()) parseRoomFromDoc(snap) else null
                                                if (parsed != null) {
                                                    onDismiss()
                                                    onJumpToRoom(parsed)
                                                } else {
                                                    Toast.makeText(context, "Room is currently offline.", Toast.LENGTH_SHORT).show()
                                                }
                                            }
                                            .addOnFailureListener {
                                                Toast.makeText(context, "Unable to join room.", Toast.LENGTH_SHORT).show()
                                            }
                                    }
                                }
                            )
                        }

                        "proposal" -> {
                            // Intimacy Proposal Card
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = if (isMe) Arrangement.End else Arrangement.Start
                            ) {
                                Surface(
                                    color = Color(0xFF261033),
                                    shape = RoundedCornerShape(16.dp),
                                    border = BorderStroke(1.5.dp, Color(0xFFFF4081)),
                                    modifier = Modifier.widthIn(max = 280.dp)
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text("💖 ${msg.proposalBondType.uppercase()} PROPOSAL", color = Color(0xFFFF4081), fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(msg.text, color = Color.White, fontSize = 12.5.sp)
                                        Spacer(modifier = Modifier.height(8.dp))

                                        when (msg.proposalStatus) {
                                            "pending" -> {
                                                if (!isMe) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                    ) {
                                                        Button(
                                                            onClick = {
                                                                val prop = IntimacyProposal(
                                                                    proposalId = "prop_${msg.timestamp}",
                                                                    matchId = matchId,
                                                                    senderUid = msg.senderId,
                                                                    senderName = partner.name,
                                                                    senderPhoto = partner.photo,
                                                                    receiverUid = currentUserId,
                                                                    receiverName = currentUser.name,
                                                                    receiverPhoto = currentUser.photo,
                                                                    bondType = msg.proposalBondType
                                                                )
                                                                ChatMediaEngine.respondToProposal(
                                                                    db = db,
                                                                    matchId = matchId,
                                                                    proposalId = "prop_${msg.timestamp}",
                                                                    proposal = prop,
                                                                    accept = true,
                                                                    currentUser = currentUser
                                                                ) { success, resultMsg ->
                                                                    Toast.makeText(context, resultMsg, Toast.LENGTH_LONG).show()
                                                                }
                                                            },
                                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF4081)),
                                                            shape = RoundedCornerShape(50),
                                                            modifier = Modifier.weight(1f)
                                                        ) {
                                                            Text("Accept 💖", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                                        }

                                                        OutlinedButton(
                                                            onClick = {
                                                                val prop = IntimacyProposal(senderUid = msg.senderId, receiverUid = currentUserId)
                                                                ChatMediaEngine.respondToProposal(db, matchId, "prop_${msg.timestamp}", prop, false, currentUser) { _, _ -> }
                                                            },
                                                            shape = RoundedCornerShape(50),
                                                            modifier = Modifier.weight(1f)
                                                        ) {
                                                            Text("Decline", color = Color.LightGray, fontSize = 11.sp)
                                                        }
                                                    }
                                                } else {
                                                    Text("⏳ Waiting for ${partner.name} to accept...", color = Color.White.copy(alpha = 0.6f), fontSize = 10.5.sp)
                                                }
                                            }
                                            "accepted" -> {
                                                Text("✅ Official Bond Active! ⚡ 3D Mic Link Connected", color = Color(0xFF00E676), fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                            }
                                            else -> {
                                                Text("❌ Proposal Declined", color = Color(0xFFFF5252), fontSize = 11.sp)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        "image" -> {
                            // Photo Bubble
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = if (isMe) Arrangement.End else Arrangement.Start
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(200.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(BrandCard)
                                        .border(1.dp, if (isMe) BrandCoral else Color.White.copy(alpha = 0.2f), RoundedCornerShape(14.dp))
                                ) {
                                    AsyncImage(
                                        model = msg.mediaUrl,
                                        contentDescription = "Photo",
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Crop
                                    )
                                }
                            }
                        }

                        "gift" -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = if (isMe) Arrangement.End else Arrangement.Start
                            ) {
                                Surface(
                                    color = Color(0xFF221330),
                                    shape = RoundedCornerShape(16.dp),
                                    border = BorderStroke(1.2.dp, Brush.horizontalGradient(listOf(Color(0xFFFFD700), Color(0xFFFF4081)))),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text(if (msg.mediaUrl.isNotBlank()) msg.mediaUrl else "🎁", fontSize = 30.sp)
                                        Column {
                                            Text(msg.text, color = Color(0xFFFFD700), fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                                            if (msg.giftAmount > 0) {
                                                Text("💎 ${msg.giftAmount} Diamonds Value", color = Color(0xFF00E5FF), fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        "system" -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Surface(
                                    color = Color.Black.copy(alpha = 0.55f),
                                    shape = RoundedCornerShape(50),
                                    border = BorderStroke(0.8.dp, Color(0xFFFF5252).copy(alpha = 0.6f)),
                                    modifier = Modifier.padding(vertical = 4.dp)
                                ) {
                                    Text(
                                        text = msg.text,
                                        color = Color(0xFFFF8A80),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        "audio" -> {
                            // Voice Note Audio Bubble
                            val isPlaying = currentlyPlayingUrl == msg.audioUrl
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = if (isMe) Arrangement.End else Arrangement.Start
                            ) {
                                Surface(
                                    color = if (isMe) Color(0xFF2E1742) else Color(0xFF1E2235),
                                    shape = RoundedCornerShape(16.dp),
                                    border = BorderStroke(1.dp, if (isMe) Color(0xFFFF4081) else Color(0xFF00E5FF)),
                                    modifier = Modifier.widthIn(min = 160.dp, max = 240.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        IconButton(
                                            onClick = {
                                                if (isPlaying) {
                                                    ChatMediaEngine.stopVoicePlayback()
                                                    currentlyPlayingUrl = null
                                                } else {
                                                    ChatMediaEngine.playVoiceNote(
                                                        context = context,
                                                        audioSource = msg.audioUrl,
                                                        onCompletion = { currentlyPlayingUrl = null },
                                                        onError = {
                                                            currentlyPlayingUrl = null
                                                            Toast.makeText(context, "Error playing audio", Toast.LENGTH_SHORT).show()
                                                        }
                                                    )
                                                    currentlyPlayingUrl = msg.audioUrl
                                                }
                                            },
                                            modifier = Modifier
                                                .size(34.dp)
                                                .background(if (isMe) Color(0xFFFF4081) else Color(0xFF00E5FF), CircleShape)
                                        ) {
                                            Icon(
                                                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                                contentDescription = "Play",
                                                tint = Color.White,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }

                                        Spacer(modifier = Modifier.width(8.dp))

                                        Column(modifier = Modifier.weight(1f)) {
                                            // Slender Waveform Visualization
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(16.dp),
                                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                val heights = listOf(6, 12, 16, 8, 14, 10, 16, 12, 8, 14, 6)
                                                heights.forEach { h ->
                                                    Box(
                                                        modifier = Modifier
                                                            .width(2.5.dp)
                                                            .height(if (isPlaying) (h * heartScale).dp else h.dp)
                                                            .clip(RoundedCornerShape(1.dp))
                                                            .background(if (isPlaying) Color(0xFFFFD700) else Color.White.copy(alpha = 0.6f))
                                                    )
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = if (msg.audioDurationSec > 0) "0:${String.format(Locale.getDefault(), "%02d", msg.audioDurationSec)}" else "Voice clip",
                                                color = Color.White.copy(alpha = 0.7f),
                                                fontSize = 9.5.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        else -> {
                            // Bright Mode Text Bubble (with VIP Styled Bubble preserved for VIP Frame users)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = if (isMe) Arrangement.End else Arrangement.Start
                            ) {
                                val effectiveFrameId = msg.chatFrameId.ifEmpty {
                                    if (isMe) currentUser.activeChatFrame else partner.activeChatFrame
                                }
                                val effectiveVipLvl = if (msg.vipLevel in 1..4) msg.vipLevel else if (isMe) currentUser.getVipLevel() else partner.getVipLevel()
                                val effectiveIsFounder = msg.isFounder || (if (isMe) currentUser.isFounder() else partner.isFounder())
                                val timeStr = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(msg.timestamp))
                                val hasVipBubble = effectiveFrameId.isNotBlank() || effectiveVipLvl in 1..5 || effectiveIsFounder

                                if (hasVipBubble) {
                                    VipStyledChatBubble(
                                        messageText = msg.text,
                                        avatarUrl = if (isMe) currentUser.photo else livePartner.photo,
                                        userName = if (isMe) currentUser.name else livePartner.name,
                                        isMe = isMe,
                                        chatFrameId = effectiveFrameId,
                                        vipLevel = effectiveVipLvl,
                                        isFounder = effectiveIsFounder,
                                        timestampText = timeStr
                                    )
                                } else {
                                    Surface(
                                        color = if (isMe) Color(0xFF7C3AED) else Color.White,
                                        shape = RoundedCornerShape(
                                            topStart = 18.dp,
                                            topEnd = 18.dp,
                                            bottomStart = if (isMe) 18.dp else 4.dp,
                                            bottomEnd = if (isMe) 4.dp else 18.dp
                                        ),
                                        border = if (isMe) null else BorderStroke(1.dp, Color(0xFFE6E2F5)),
                                        modifier = Modifier.widthIn(max = 270.dp)
                                    ) {
                                        Column(modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp)) {
                                            Text(
                                                text = msg.text,
                                                color = if (isMe) Color.White else Color(0xFF151726),
                                                fontSize = 14.sp,
                                                lineHeight = 19.sp
                                            )
                                            Spacer(modifier = Modifier.height(3.dp))
                                            Text(
                                                text = timeStr,
                                                color = if (isMe) Color.White.copy(alpha = 0.72f) else Color(0xFF8B90A7),
                                                fontSize = 10.sp,
                                                modifier = Modifier.align(Alignment.End)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // -------------------------------------------------------------
            // 3. WHATSAPP-STYLE BOTTOM INPUT BAR (Lifted above System Nav Bar)
            // -------------------------------------------------------------
            val doSendChatMessage = {
                val rawText = chatInput.trim()
                if (rawText.isNotBlank()) {
                    val (isAbuse, badWord) = AbuseFilterEngine.checkAbuse(rawText)
                    if (isAbuse) {
                        Toast.makeText(
                            context,
                            "🚫 Blocked: Inappropriate word ($badWord) is prohibited in LiveTogather!",
                            Toast.LENGTH_LONG
                        ).show()
                    } else {
                        // Aggressive shouting / all-caps check
                        val isAllCaps = rawText.length >= 6 && rawText == rawText.uppercase() && rawText.any { it.isLetter() }
                        val isExcessivePunctuation = rawText.count { it == '!' } >= 3 || rawText.count { it == '?' } >= 4
                        if (isAllCaps || isExcessivePunctuation) {
                            Toast.makeText(
                                context,
                                "⚠️ Message sent: Please communicate calmly without aggressive shouting or all-caps.",
                                Toast.LENGTH_SHORT
                            ).show()
                        }

                        chatInput = ""

                        val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
                        val lastDate = matchItem?.lastChatDate ?: ""
                        val isNewDay = lastDate != todayStr

                        val newStreak = if (isNewDay) (matchItem?.chatStreakDays ?: 0) + 1 else (matchItem?.chatStreakDays ?: 1)

                        val newMsg = ChatMessage(
                            senderId = currentUserId,
                            text = rawText,
                            type = "text",
                            chatFrameId = currentUser.activeChatFrame,
                            vipLevel = currentUser.getVipLevel(),
                            isFounder = currentUser.isFounder()
                        )
                        db.collection("matches").document(matchId).collection("messages").add(newMsg)

                        val sentTs = System.currentTimeMillis()
                        val matchRef = db.collection("matches").document(matchId)
                        matchRef.set(
                            mapOf(
                                "matchId" to matchId,
                                "users" to listOf(currentUserId, partner.uid),
                                "lastMessage" to rawText,
                                "lastSenderId" to currentUserId,
                                "lastMessageTimestamp" to sentTs,
                                "chatStreakDays" to newStreak,
                                "lastChatDate" to todayStr,
                                "timestamp" to sentTs
                            ),
                            SetOptions.merge()
                        ).addOnSuccessListener {
                            matchRef.update(
                                "unreadCounts.${partner.uid}", com.google.firebase.firestore.FieldValue.increment(1L),
                                "unreadCounts.$currentUserId", 0L
                            )
                        }
                        IntimacyXpEngine.recordDailyMessageProgress(
                            db = db,
                            matchId = matchId,
                            uid = currentUserId,
                            currentXp = matchItem?.intimacyXp ?: 0L
                        )
                    }
                }
            }

            HorizontalDivider(color = Color(0xFFECEAF5), thickness = 1.dp)
            Surface(
                color = Color.White,
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
            ) {
                if (isEitherBlocked) {
                    // Blocked state bar (enforced for BOTH blocker and blocked user)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = if (isBlockedByMe) "You have blocked ${partner.name}." else "You cannot message or call this user.",
                            color = Color(0xFFDC2626),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                } else if (!canMessageInChat) {
                    // Input locked until mutual follow OR 5,000 diamond unlock gift
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Default.Lock, contentDescription = "Locked", tint = Color(0xFF8B90A7), modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Follow each other for free chat, or send 5,000 💎 gift to unlock",
                            color = Color(0xFF64748B),
                            fontSize = 11.5.sp
                        )
                    }
                } else if (isRecordingVoice) {
                    // Active Voice Note Recording Bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFFFFF1F5))
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                color = Color.Red,
                                shape = CircleShape,
                                modifier = Modifier
                                    .size(12.dp)
                                    .scale(heartScale)
                            ) {}
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                "Recording... 0:${String.format(Locale.getDefault(), "%02d", voiceRecordDuration)}",
                                color = Color(0xFF151726),
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.5.sp
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(
                                onClick = {
                                    ChatMediaEngine.cancelVoiceRecording()
                                    isRecordingVoice = false
                                    voiceRecordDuration = 0
                                }
                            ) {
                                Text("Cancel ❌", color = Color.Gray, fontSize = 11.5.sp)
                            }

                            Button(
                                onClick = {
                                    val (file, dur) = ChatMediaEngine.stopVoiceRecording()
                                    isRecordingVoice = false
                                    voiceRecordDuration = 0
                                    if (file != null && file.exists()) {
                                        val dataUri = ChatMediaEngine.convertAudioFileToBase64DataUri(file)
                                        if (dataUri.isNotBlank()) {
                                            val voiceMsg = ChatMessage(
                                                senderId = currentUserId,
                                                text = "🎙️ Voice Clip (0:${String.format(Locale.getDefault(), "%02d", dur)})",
                                                type = "audio",
                                                audioUrl = dataUri,
                                                audioDurationSec = dur,
                                                timestamp = System.currentTimeMillis()
                                            )
                                            db.collection("matches").document(matchId).collection("messages").add(voiceMsg)
                                            val voiceTs = System.currentTimeMillis()
                                            val matchRef = db.collection("matches").document(matchId)
                                            matchRef.set(
                                                mapOf(
                                                    "matchId" to matchId,
                                                    "users" to listOf(currentUserId, partner.uid),
                                                    "lastMessage" to "🎙️ Voice note",
                                                    "lastSenderId" to currentUserId,
                                                    "lastMessageTimestamp" to voiceTs,
                                                    "timestamp" to voiceTs
                                                ),
                                                SetOptions.merge()
                                            ).addOnSuccessListener {
                                                matchRef.update(
                                                    "unreadCounts.${partner.uid}", com.google.firebase.firestore.FieldValue.increment(1L),
                                                    "unreadCounts.$currentUserId", 0L
                                                )
                                            }
                                            Toast.makeText(context, "Voice note sent! 🎙️", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E676)),
                                shape = RoundedCornerShape(50)
                            ) {
                                Text("Send 🚀", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
                            }
                        }
                    }
                } else {
                    // Standard Chat Input Bar (Attachment, Text Field, Mic & Dedicated Send Button)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // 1. Attachment Icon (Intimacy Lv.2+ & Conditional Trust Media Sharing)
                        IconButton(
                            onClick = {
                                if (!IntimacyXpEngine.isImageUnlocked(currentIntimacyLevel)) {
                                    Toast.makeText(context, "🔒 Reach Intimacy Lv.2 to unlock Image Messages!", Toast.LENGTH_SHORT).show()
                                } else if (canSendMedia) {
                                    mediaPickerLauncher.launch("image/*")
                                } else {
                                    showMediaTrustDialog = true
                                }
                            },
                            modifier = Modifier
                                .size(40.dp)
                                .background(Color(0xFFF2EEFF), CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AttachFile,
                                contentDescription = "Attach Media",
                                tint = if (canSendMedia) Color(0xFF7C3AED) else Color(0xFF64748B),
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(6.dp))

                        // In-Chat Luxury & Intimacy Gift Sheet Button (VIP frames excluded, diamond sharing blocked)
                        IconButton(
                            onClick = { showChatGiftSheet = true },
                            modifier = Modifier
                                .size(40.dp)
                                .background(
                                    Brush.sweepGradient(listOf(Color(0xFFFF1744), Color(0xFFFFB300), Color(0xFFFF4081), Color(0xFFFF1744))),
                                    CircleShape
                                )
                        ) {
                            Text("🎁", fontSize = 18.sp)
                        }

                        Spacer(modifier = Modifier.width(6.dp))

                        // 2. Rounded Text Field with Enter-to-Send (Bright Mode)
                        Surface(
                            color = Color(0xFFF4F3FA),
                            shape = RoundedCornerShape(24.dp),
                            border = BorderStroke(1.dp, Color(0xFFE5E2F5)),
                            modifier = Modifier.weight(1f)
                        ) {
                            TextField(
                                value = chatInput,
                                onValueChange = { chatInput = it },
                                placeholder = { Text("Type a message...", color = Color(0xFF8B90A7), fontSize = 13.sp) },
                                colors = TextFieldDefaults.colors(
                                    focusedContainerColor = Color.Transparent,
                                    unfocusedContainerColor = Color.Transparent,
                                    focusedTextColor = Color(0xFF151726),
                                    unfocusedTextColor = Color(0xFF151726),
                                    focusedIndicatorColor = Color.Transparent,
                                    unfocusedIndicatorColor = Color.Transparent
                                ),
                                maxLines = 4,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                                keyboardActions = KeyboardActions(
                                    onSend = { doSendChatMessage() }
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        Spacer(modifier = Modifier.width(6.dp))

                        // 3. Mic Button for Real-Time Voice Recording (Intimacy Lv.3+ Privilege)
                        IconButton(
                            onClick = {
                                if (!IntimacyXpEngine.isVoiceMessageUnlocked(currentIntimacyLevel)) {
                                    Toast.makeText(context, "🔒 Reach Intimacy Lv.3 to unlock Voice Messages!", Toast.LENGTH_SHORT).show()
                                    return@IconButton
                                }
                                val hasAudioPerm = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                                if (hasAudioPerm) {
                                    val started = ChatMediaEngine.startVoiceRecording(context)
                                    if (started) {
                                        isRecordingVoice = true
                                        voiceRecordDuration = 0
                                    }
                                } else {
                                    audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            },
                            modifier = Modifier
                                .size(40.dp)
                                .background(Color(0xFFF2EEFF), CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Mic,
                                contentDescription = "Record Voice Clip",
                                tint = Color(0xFF7C3AED),
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(6.dp))

                        // 4. Prominent Dedicated Send Button (Always Visible & Active Highlight)
                        val hasSendText = chatInput.trim().isNotEmpty()
                        IconButton(
                            onClick = { doSendChatMessage() },
                            enabled = hasSendText,
                            modifier = Modifier
                                .size(40.dp)
                                .background(
                                    if (hasSendText) Brush.linearGradient(listOf(Color(0xFF7C3AED), Color(0xFFEC4899)))
                                    else Brush.linearGradient(listOf(Color(0xFFF2EEFF), Color(0xFFF2EEFF))),
                                    CircleShape
                                )
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Send",
                                tint = if (hasSendText) Color.White else Color(0xFF94A3B8),
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }
        }

        // -------------------------------------------------------------
        // 4. SUB-DIALOGS & MODALS
        // -------------------------------------------------------------

        // Clear Chat Confirmation
        if (showClearConfirmDialog) {
            AlertDialog(
                onDismissRequest = { showClearConfirmDialog = false },
                containerColor = Color(0xFF1E1430),
                shape = RoundedCornerShape(20.dp),
                title = { Text("Clear Chat?", color = Color.White, fontWeight = FontWeight.Bold) },
                text = { Text("All messages in this chat will be cleared.", color = Color.LightGray, fontSize = 13.sp) },
                confirmButton = {
                    Button(
                        onClick = {
                            ChatMediaEngine.clearChatHistory(db, matchId) { success ->
                                if (success) {
                                    chatMessages.clear()
                                    Toast.makeText(context, "Chat cleared", Toast.LENGTH_SHORT).show()
                                }
                            }
                            showClearConfirmDialog = false
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = BrandCoral)
                    ) {
                        Text("Clear", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showClearConfirmDialog = false }) {
                        Text("Cancel", color = Color.Gray)
                    }
                }
            )
        }

        // Report User Confirmation
        if (showReportConfirmDialog) {
            AlertDialog(
                onDismissRequest = { showReportConfirmDialog = false },
                containerColor = Color(0xFF1E1430),
                shape = RoundedCornerShape(20.dp),
                title = { Text("Report User 🚨", color = Color(0xFFFF9100), fontWeight = FontWeight.Bold) },
                text = { Text("Are you sure you want to report ${partner.name} for abusive or inappropriate behavior?", color = Color.LightGray, fontSize = 13.sp) },
                confirmButton = {
                    Button(
                        onClick = {
                            ChatMediaEngine.reportUser(db, currentUserId, currentUser.name, partner.uid, partner.name, "Inappropriate chat behavior") { success ->
                                Toast.makeText(context, "Report submitted to moderators. Thank you.", Toast.LENGTH_LONG).show()
                            }
                            showReportConfirmDialog = false
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF9100))
                    ) {
                        Text("Report", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showReportConfirmDialog = false }) {
                        Text("Cancel", color = Color.Gray)
                    }
                }
            )
        }

        var heartOffsetX by remember { mutableFloatStateOf(0f) }
        var heartOffsetY by remember { mutableFloatStateOf(0f) }
        FloatingIntimacyHeartBadge(
            intimacyLevel = currentIntimacyLevel,
            onClick = { showIntimacyCenterDialog = true },
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 10.dp)
                .offset { IntOffset(heartOffsetX.roundToInt(), heartOffsetY.roundToInt()) }
                .pointerInput(Unit) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        heartOffsetX += dragAmount.x
                        heartOffsetY += dragAmount.y
                    }
                }
        )

        if (showIntimacyCenterDialog) {
            IntimacyCenterDialog(
                matchId = matchId,
                currentUser = liveCurrentUser,
                partner = livePartner,
                db = db,
                onDismiss = { showIntimacyCenterDialog = false },
                onInviteRelationship = { _ ->
                    showProposalDialog = true
                }
            )
        }

        // Media Trust Review Dialog (When partner has not enabled media sharing)
        if (showMediaTrustDialog) {
            AlertDialog(
                onDismissRequest = { showMediaTrustDialog = false },
                containerColor = Color(0xFF1E1430),
                shape = RoundedCornerShape(20.dp),
                title = { Text("🔒 Media Sharing Restricted", color = Color(0xFFFF5252), fontWeight = FontWeight.Bold) },
                text = {
                    Column {
                        Text(
                            text = "Your trust level is under review. You need to build more trust with ${partner.name} to unlock media sharing.",
                            color = Color.LightGray,
                            fontSize = 13.sp
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Tip: Keep chatting daily, or ask ${partner.name} to enable media permissions for you from their chat options menu.",
                            color = Color.White.copy(alpha = 0.6f),
                            fontSize = 11.sp
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            ChatMediaEngine.requestMediaSharingPermission(db, matchId, currentUserId, currentUser.name) {
                                Toast.makeText(context, "Permission request sent to ${partner.name} 📩", Toast.LENGTH_SHORT).show()
                            }
                            showMediaTrustDialog = false
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E5FF))
                    ) {
                        Text("Request Permission", color = Color.Black, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showMediaTrustDialog = false }) {
                        Text("Close", color = Color.Gray)
                    }
                }
            )
        }

        if (showCallUnlockDialog) {
            CallUnlockRequirementDialog(
                currentUser = liveCurrentUser,
                onDismiss = { showCallUnlockDialog = false },
                onOpenVip = {
                    showCallUnlockDialog = false
                    onOpenVipService()
                }
            )
        }

        if (showCallPermissionDialog) {
            CallPermissionRequestDialog(
                partner = livePartner,
                permissionState = callPermission,
                currentUserId = currentUserId,
                onSendRequest = {
                    PrivateCallRepository.sendPermissionRequest(
                        db = db,
                        currentUser = liveCurrentUser,
                        partner = livePartner,
                        onSuccess = {
                            showCallPermissionDialog = false
                            Toast.makeText(context, "Call Permission Request sent to ${livePartner.name}!", Toast.LENGTH_SHORT).show()
                        },
                        onError = { err -> Toast.makeText(context, err, Toast.LENGTH_SHORT).show() }
                    )
                },
                onAccept = {
                    callPermission?.pairId?.let { pairId ->
                        PrivateCallRepository.respondPermissionRequest(
                            db = db,
                            pairId = pairId,
                            accept = true,
                            onSuccess = {
                                showCallPermissionDialog = false
                                Toast.makeText(context, "Private calling unlocked! Tap Call to ring.", Toast.LENGTH_SHORT).show()
                            }
                        )
                    }
                },
                onDecline = {
                    callPermission?.pairId?.let { pairId ->
                        PrivateCallRepository.respondPermissionRequest(
                            db = db,
                            pairId = pairId,
                            accept = false,
                            onSuccess = { showCallPermissionDialog = false }
                        )
                    }
                },
                onDismiss = { showCallPermissionDialog = false }
            )
        }

        if (activePrivateCallSession != null) {
            ActivePrivateCallOverlay(
                initialSession = activePrivateCallSession!!,
                currentUserId = currentUserId,
                db = db,
                onCallEnded = { activePrivateCallSession = null }
            )
        }

        // Intimacy Proposal Dialog (Strict 7 Bonds Limit)
        if (showProposalDialog) {
            AlertDialog(
                onDismissRequest = { showProposalDialog = false },
                containerColor = Color(0xFF181028),
                shape = RoundedCornerShape(20.dp),
                title = { Text("💖 Propose Intimacy Bond", color = Color(0xFFFFD700), fontWeight = FontWeight.Bold) },
                text = {
                    Column {
                        Text(
                            text = "Propose an official bonded relationship with ${partner.name}. When accepted, your 3D Mic Link will ignite whenever you sit on stage together!",
                            color = Color.White.copy(alpha = 0.8f),
                            fontSize = 12.5.sp
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "⚠️ Maximum Limit: Each user can only have up to 7 Intimacy Bonds in total.",
                            color = Color(0xFFFF5252),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(14.dp))

                        val bondTypes = listOf(
                            Triple("bestie", "Twin Besties 🌸", "Twin glowing hearts with pavé diamonds"),
                            Triple("couple", "Royal Ruby Crown 👑", "Imperial ruby heart and 24K gold crown"),
                            Triple("soulmate", "Celestial Wings ✨", "Diamond heart with radiant angel wings"),
                            Triple("eternal", "Emerald Infinity 💚", "Lush emerald gemstone in eternity loop")
                        )

                        bondTypes.forEach { (type, label, desc) ->
                            Surface(
                                onClick = {
                                    showProposalDialog = false
                                    ChatMediaEngine.sendIntimacyProposal(
                                        db = db,
                                        matchId = matchId,
                                        sender = currentUser,
                                        receiver = partner,
                                        bondType = type
                                    ) { success, resultMsg ->
                                        Toast.makeText(context, resultMsg, Toast.LENGTH_LONG).show()
                                    }
                                },
                                color = Color(0xFF2B1D40),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, Color(0xFFFFD700).copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(label, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                                    Text(desc, color = Color.White.copy(alpha = 0.6f), fontSize = 10.sp)
                                }
                            }
                        }
                    }
                },
                confirmButton = {},
                dismissButton = {
                    TextButton(onClick = { showProposalDialog = false }) {
                        Text("Cancel", color = Color.Gray)
                    }
                }
            )
        }


        // In-Chat Luxury & Intimacy 3D Gifting Sheet (Matching UI Design Mockup)
        if (showChatGiftSheet) {
            Dialog(
                onDismissRequest = { showChatGiftSheet = false },
                properties = DialogProperties(usePlatformDefaultWidth = false)
            ) {
                var selectedGiftTab by remember { mutableIntStateOf(0) } // 0: 3D Gifts, 1: Intimacy & Rings, 2: Standard Frames
                var selectedQuantity by remember { mutableIntStateOf(1) } // 1x, 10x, 20x, 100x
                var selectedGiftId by remember { mutableStateOf("lamborghini_mp4") }
                val context = LocalContext.current

                // 3D Gifts from VIDEO_GIFT_CATALOG
                val videoGifts = remember { VIDEO_GIFT_CATALOG }
                // Intimacy Gifts
                val intimacyGifts = remember {
                    listOf(
                        VideoGiftItem("diamond_ring_proposal_mp4", "Diamond Proposal Ring", "💍", 40000L, "video_mp4", "Solitaire engagement ring in velvet box", R.raw.diamond_ring_proposal, R.drawable.thumb_diamond_ring_proposal),
                        VideoGiftItem("gift_single_rose", "Rose For Proposal", "🌹", 15000L, "micro_gift", "Romantic blooming velvet rose", 0, R.drawable.gift_single_rose),
                        VideoGiftItem("gift_pearl_necklace", "Princess Ruby Necklace", "📿", 65000L, "micro_gift", "Royal diamond gemstone necklace", 0, R.drawable.gift_pearl_necklace),
                        VideoGiftItem("gift_golden_crown", "Treasure For You", "👑", 80000L, "micro_gift", "Glittering royal crown & spark", 0, R.drawable.gift_golden_crown)
                    )
                }

                // Standard Non-VIP Frames
                val standardFrames = remember {
                    listOf(
                        StoreItem(id = "frame_classic_gold", name = "Golden Radiance Frame", category = "avatar_frame", subCategory = "Avatar Frame", diamondPrice = 25000L, iconEmoji = "🖼️", description = "Classic golden profile border"),
                        StoreItem(id = "frame_crystal_blue", name = "Crystal Cyan Frame", category = "avatar_frame", subCategory = "Avatar Frame", diamondPrice = 35000L, iconEmoji = "💎", description = "Glittering icy diamond border"),
                        StoreItem(id = "frame_rose_romance", name = "Ruby Rose Frame", category = "avatar_frame", subCategory = "Avatar Frame", diamondPrice = 45000L, iconEmoji = "🌹", description = "Romantic velvet rose border")
                    )
                }

                val currentSelectedCost: Long = when (selectedGiftTab) {
                    0 -> videoGifts.find { it.id == selectedGiftId }?.cost ?: 30000L
                    1 -> intimacyGifts.find { it.id == selectedGiftId }?.cost ?: 40000L
                    else -> standardFrames.find { it.id == selectedGiftId }?.diamondPrice ?: 25000L
                }
                val currentSelectedName: String = when (selectedGiftTab) {
                    0 -> videoGifts.find { it.id == selectedGiftId }?.name ?: "3D Gift"
                    1 -> intimacyGifts.find { it.id == selectedGiftId }?.name ?: "Proposal Ring"
                    else -> standardFrames.find { it.id == selectedGiftId }?.name ?: "Standard Frame"
                }
                val totalCost = currentSelectedCost * selectedQuantity

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF140D1E)),
                        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                        border = BorderStroke(1.5.dp, Color(0xFFFFD700).copy(alpha = 0.6f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillMaxHeight(0.65f)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(14.dp)
                        ) {
                            // Header
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("🎁", fontSize = 18.sp)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Luxury Gift Store",
                                        color = Color.White,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Surface(
                                        color = Color(0xFF261938),
                                        shape = RoundedCornerShape(50),
                                        border = BorderStroke(1.dp, Color(0xFFFFD700).copy(alpha = 0.5f))
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text("💎", fontSize = 11.sp)
                                            Spacer(modifier = Modifier.width(3.dp))
                                            Text(
                                                text = "%,d".format(currentUser.diamonds),
                                                color = Color(0xFFFFD700),
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Black
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    IconButton(onClick = { showChatGiftSheet = false }, modifier = Modifier.size(28.dp)) {
                                        Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.LightGray)
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            // Category Tabs
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf("🎁 3D Gifts", "💍 Intimacy & Rings", "🖼️ Frames").forEachIndexed { idx, label ->
                                    val isSelected = selectedGiftTab == idx
                                    Surface(
                                        color = if (isSelected) Color(0xFFFFD700) else Color.White.copy(alpha = 0.08f),
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(1.dp, if (isSelected) Color(0xFFFFD700) else Color.White.copy(alpha = 0.15f)),
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable {
                                                selectedGiftTab = idx
                                                selectedGiftId = when (idx) {
                                                    0 -> videoGifts.first().id
                                                    1 -> intimacyGifts.first().id
                                                    else -> standardFrames.first().id
                                                }
                                            }
                                    ) {
                                        Box(modifier = Modifier.padding(vertical = 7.dp), contentAlignment = Alignment.Center) {
                                            Text(
                                                text = label,
                                                color = if (isSelected) Color(0xFF1B1433) else Color.White,
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            // Grid
                            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                when (selectedGiftTab) {
                                    0 -> {
                                        LazyVerticalGrid(
                                            columns = GridCells.Fixed(3),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.fillMaxSize()
                                        ) {
                                            items(videoGifts) { gift ->
                                                val isSelected = selectedGiftId == gift.id
                                                Surface(
                                                    color = if (isSelected) Color(0xFF3B1E54) else Color(0xFF1E142B),
                                                    shape = RoundedCornerShape(14.dp),
                                                    border = BorderStroke(1.2.dp, if (isSelected) Color(0xFFFFD700) else Color.White.copy(alpha = 0.1f)),
                                                    modifier = Modifier.clickable { selectedGiftId = gift.id }
                                                ) {
                                                    Column(
                                                        modifier = Modifier.padding(6.dp),
                                                        horizontalAlignment = Alignment.CenterHorizontally
                                                    ) {
                                                        if (gift.thumbnailResId != 0) {
                                                            Image(
                                                                painter = painterResource(id = gift.thumbnailResId),
                                                                contentDescription = gift.name,
                                                                modifier = Modifier.size(54.dp).clip(CircleShape),
                                                                contentScale = ContentScale.Crop
                                                            )
                                                        } else {
                                                            Text(gift.emoji, fontSize = 34.sp)
                                                        }
                                                        Spacer(modifier = Modifier.height(4.dp))
                                                        Text(gift.name, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                                        Text("💎 %,d".format(gift.cost), color = Color(0xFFFFD700), fontSize = 9.sp, fontWeight = FontWeight.Black)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    1 -> {
                                        LazyVerticalGrid(
                                            columns = GridCells.Fixed(2),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.fillMaxSize()
                                        ) {
                                            items(intimacyGifts) { gift ->
                                                val isSelected = selectedGiftId == gift.id
                                                Surface(
                                                    color = if (isSelected) Color(0xFF3B1E54) else Color(0xFF1E142B),
                                                    shape = RoundedCornerShape(14.dp),
                                                    border = BorderStroke(1.2.dp, if (isSelected) Color(0xFFFFD700) else Color.White.copy(alpha = 0.1f)),
                                                    modifier = Modifier.clickable { selectedGiftId = gift.id }
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(8.dp),
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        if (gift.thumbnailResId != 0) {
                                                            Image(
                                                                painter = painterResource(id = gift.thumbnailResId),
                                                                contentDescription = gift.name,
                                                                modifier = Modifier.size(46.dp).clip(CircleShape),
                                                                contentScale = ContentScale.Crop
                                                            )
                                                        } else {
                                                            Text(gift.emoji, fontSize = 28.sp)
                                                        }
                                                        Spacer(modifier = Modifier.width(6.dp))
                                                        Column {
                                                            Text(gift.name, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                                            Text("💎 %,d".format(gift.cost), color = Color(0xFFFFD700), fontSize = 9.sp, fontWeight = FontWeight.Black)
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    2 -> {
                                        LazyVerticalGrid(
                                            columns = GridCells.Fixed(2),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.fillMaxSize()
                                        ) {
                                            items(standardFrames) { frameItem ->
                                                val isSelected = selectedGiftId == frameItem.id
                                                Surface(
                                                    color = if (isSelected) Color(0xFF3B1E54) else Color(0xFF1E142B),
                                                    shape = RoundedCornerShape(14.dp),
                                                    border = BorderStroke(1.2.dp, if (isSelected) Color(0xFFFFD700) else Color.White.copy(alpha = 0.1f)),
                                                    modifier = Modifier.clickable { selectedGiftId = frameItem.id }
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(8.dp),
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Text(frameItem.iconEmoji, fontSize = 28.sp)
                                                        Spacer(modifier = Modifier.width(6.dp))
                                                        Column {
                                                            Text(frameItem.name, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                                            Text("💎 %,d".format(frameItem.diamondPrice), color = Color(0xFFFFD700), fontSize = 9.sp, fontWeight = FontWeight.Black)
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            // Bottom Multiplier & Send Action Bar
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    listOf(1, 10, 20, 100).forEach { qty ->
                                        val isSelected = selectedQuantity == qty
                                        Surface(
                                            color = if (isSelected) Color(0xFFFFD700) else Color(0xFF261938),
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier.clickable { selectedQuantity = qty }
                                        ) {
                                            Text(
                                                text = "${qty}x",
                                                color = if (isSelected) Color(0xFF1B1433) else Color.White,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                            )
                                        }
                                    }
                                }

                                Button(
                                    onClick = {
                                        val effectiveDiamonds = maxOf(liveCurrentUser.diamonds, currentUser.diamonds)
                                        if (effectiveDiamonds < totalCost) {
                                            Toast.makeText(context, "Insufficient diamonds! Need %,d 💎".format(totalCost), Toast.LENGTH_SHORT).show()
                                            return@Button
                                        }
                                        showChatGiftSheet = false

                                        // Deduct from sender & increment wealth XP
                                        val nowTs = System.currentTimeMillis()
                                        val newBalance = effectiveDiamonds - totalCost
                                        val updatedSender = liveCurrentUser.copy(
                                            diamonds = newBalance,
                                            wealthXp = liveCurrentUser.wealthXp + (totalCost * 10L)
                                        )
                                        liveCurrentUser = updatedSender
                                        onUpdateCurrentUser(updatedSender)
                                        db.collection("users").document(currentUserId)
                                            .update(
                                                mapOf(
                                                    "diamonds" to newBalance,
                                                    "diamondsSpentCount" to FieldValue.increment(1L),
                                                    "wealthXp" to FieldValue.increment(totalCost * 10L)
                                                )
                                            )

                                        // Real-time financial settlement for partner:
                                        // Monetized Host -> 5%-8% level-based INR real-money commission
                                        // Normal User -> 70% deduction / 30% diamond wallet credit
                                        val isPartnerMonetized = livePartner.isHostMonetized
                                        val partnerCharmLevel = livePartner.getEffectiveCharmLevel()
                                        val partnerUpdates = mutableMapOf<String, Any>(
                                            "charmXp" to FieldValue.increment(totalCost * 10L)
                                        )
                                        if (selectedGiftTab == 2) {
                                            partnerUpdates["ownedFrames"] = FieldValue.arrayUnion(selectedGiftId)
                                        } else {
                                            partnerUpdates["backpack.$selectedGiftId"] = FieldValue.increment(selectedQuantity.toLong())
                                        }

                                        val notifId = java.util.UUID.randomUUID().toString()
                                        val inboxNotif = if (isPartnerMonetized) {
                                            val commPercent = LevelBadgeSystem.getHostCommissionPercent(livePartner.getEffectiveWealthLevel())
                                            val creatorDiamonds = (totalCost * (commPercent / 100.0)).toLong()
                                            val giftInr = totalCost * 0.01
                                            val inrEarned = kotlin.math.round((giftInr * (commPercent / 100.0)) * 100.0) / 100.0
                                            partnerUpdates["earningsInr"] = FieldValue.increment(inrEarned)
                                            partnerUpdates["totalEarningsInr"] = FieldValue.increment(inrEarned)
                                            if (creatorDiamonds > 0L) {
                                                partnerUpdates["diamonds"] = FieldValue.increment(creatorDiamonds)
                                            }

                                            val histId = java.util.UUID.randomUUID().toString()
                                            db.collection("users").document(partner.uid)
                                                .collection("gift_earnings_history").document(histId)
                                                .set(
                                                    mapOf(
                                                        "id" to histId,
                                                        "senderUid" to currentUserId,
                                                        "senderName" to currentUser.name,
                                                        "giftId" to selectedGiftId,
                                                        "giftName" to currentSelectedName,
                                                        "quantity" to selectedQuantity,
                                                        "grossDiamonds" to totalCost,
                                                        "commissionPercent" to commPercent,
                                                        "earningsInr" to inrEarned,
                                                        "timestamp" to nowTs
                                                    )
                                                )

                                            NotificationItem(
                                                id = notifId,
                                                targetUserId = partner.uid,
                                                senderId = currentUserId,
                                                senderName = currentUser.name,
                                                senderPhoto = currentUser.photo,
                                                type = "creator_earning",
                                                title = "💰 Host Gift Earning!",
                                                message = "${currentUser.name} sent you ${selectedQuantity}x $currentSelectedName in chat • +₹%.2f credited to your wallet!".format(inrEarned),
                                                timestamp = nowTs,
                                                isRead = false,
                                                giftId = selectedGiftId,
                                                giftName = currentSelectedName,
                                                diamondsReceived = 0L,
                                                earningsInr = inrEarned,
                                                giftEmoji = "🎁",
                                                quantity = selectedQuantity
                                            )
                                        } else {
                                            val netDiamonds = (totalCost * 0.15).toLong()
                                            if (netDiamonds > 0L) {
                                                partnerUpdates["diamonds"] = FieldValue.increment(netDiamonds)
                                            }
                                            NotificationItem(
                                                id = notifId,
                                                targetUserId = partner.uid,
                                                senderId = currentUserId,
                                                senderName = currentUser.name,
                                                senderPhoto = currentUser.photo,
                                                type = "gift_reward",
                                                title = "🎁 Gift Received!",
                                                message = "${currentUser.name} sent you ${selectedQuantity}x $currentSelectedName • +%,d 💎 added to your wallet!".format(netDiamonds),
                                                timestamp = nowTs,
                                                isRead = false,
                                                giftId = selectedGiftId,
                                                giftName = currentSelectedName,
                                                diamondsReceived = netDiamonds,
                                                earningsInr = 0.0,
                                                giftEmoji = "🎁",
                                                quantity = selectedQuantity
                                            )
                                        }

                                        db.collection("users").document(partner.uid).update(partnerUpdates)
                                        db.collection("users").document(partner.uid)
                                            .collection("notifications").document(notifId)
                                            .set(inboxNotif)
                                        db.collection("users").document(partner.uid)
                                            .collection("received_gifts").document(notifId)
                                            .set(
                                                mapOf(
                                                    "id" to notifId,
                                                    "giftId" to selectedGiftId,
                                                    "giftName" to currentSelectedName,
                                                    "senderId" to currentUserId,
                                                    "senderName" to currentUser.name,
                                                    "cost" to totalCost,
                                                    "quantity" to selectedQuantity,
                                                    "timestamp" to nowTs
                                                )
                                            )

                                        // Post Chat Message with exact giftId & giftName for thumbnail rendering
                                        val giftMessage = ChatMessage(
                                            senderId = currentUserId,
                                            text = "🎁 Sent ${selectedQuantity}x $currentSelectedName",
                                            type = "gift",
                                            giftAmount = totalCost,
                                            giftId = selectedGiftId,
                                            giftName = currentSelectedName,
                                            giftQuantity = selectedQuantity,
                                            mediaUrl = "🎁",
                                            timestamp = nowTs
                                        )
                                        db.collection("matches").document(matchId).collection("messages").add(giftMessage)
                                        val matchRef = db.collection("matches").document(matchId)
                                        matchRef.set(
                                            mapOf(
                                                "matchId" to matchId,
                                                "users" to listOf(currentUserId, partner.uid),
                                                "lastMessage" to "🎁 Sent ${selectedQuantity}x $currentSelectedName",
                                                "lastSenderId" to currentUserId,
                                                "lastMessageTimestamp" to nowTs,
                                                "timestamp" to nowTs
                                            ),
                                            SetOptions.merge()
                                        ).addOnSuccessListener {
                                            matchRef.update(
                                                "unreadCounts.${partner.uid}", com.google.firebase.firestore.FieldValue.increment(1L),
                                                "unreadCounts.$currentUserId", 0L
                                            )
                                        }

                                        Toast.makeText(context, "🎉 Sent ${selectedQuantity}x $currentSelectedName to ${partner.name}!", Toast.LENGTH_SHORT).show()
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                                    contentPadding = PaddingValues(0.dp),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .background(Brush.horizontalGradient(listOf(Color(0xFFE11D48), Color(0xFFF59E0B))))
                                            .padding(horizontal = 18.dp, vertical = 9.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text("SEND 🎁 (%,d 💎)".format(totalCost), color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (showPartnerProfile) {
            RoomMemberProfileSheet(
                member = RoomMember(
                    uid = partner.uid,
                    userId = partner.userId,
                    name = partner.name,
                    photoUrl = partner.photo,
                    tier = if (partner.isVipOrPlatinum()) "VIP" else "Standard"
                ),
                userProfile = partner,
                currentUser = currentUser,
                isHost = false,
                roomId = "",
                db = db,
                onDismiss = { showPartnerProfile = false },
                onLeaveRoom = { showPartnerProfile = false },
                onLike = { recordSwipe(db, currentUserId, partner.uid, "like") },
                onDirectMessage = { showPartnerProfile = false },
                onRequestMessage = { showPartnerProfile = false },
                onKickOut = {},
                onBan = {},
                onBlock = {
                    val updated = currentUser.copy(blockedUserIds = currentUser.blockedUserIds + partner.uid)
                    onUpdateCurrentUser(updated)
                    db.collection("users").document(currentUserId)
                        .update("blockedUserIds", updated.blockedUserIds)
                },
                onTagMember = {},
                showRoomActions = false
            )
        }
    }
}
}
