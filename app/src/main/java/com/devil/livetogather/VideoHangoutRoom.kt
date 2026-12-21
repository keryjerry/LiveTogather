@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
package com.devil.livetogather

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.util.Log
import android.view.SurfaceView
import android.view.TextureView
import android.view.WindowManager
import android.widget.Toast
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.zIndex
import kotlin.math.roundToInt
import androidx.core.content.ContextCompat
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.SetOptions
import androidx.compose.animation.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import coil.compose.AsyncImage
import com.devil.livetogather.agora.AgoraVideoManager
import com.devil.livetogather.ui.theme.*
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.UUID

/**
 * Production-ready Real-time Live Video Streaming Hangout Room.
 * Connects directly to Agora Video RTC & Cloud Firestore with:
 * - 1P Solo 1080p Stream
 * - 2P 50/50 Split PK Battle with dynamic score bar, VS badge & timer
 * - 4P 2x2 Grid Video Stream with Co-host request seat tiles
 * - Edge-to-edge UI, sleek top-bar, 6 standard bottom action buttons
 * - Zero dummy data; completely live Firestore & Agora synced
 */
@Composable
fun VideoHangoutRoomDialog(
    initialRoom: RoomItem,
    currentUser: UserProfile,
    allProfiles: List<UserProfile>,
    db: FirebaseFirestore,
    onDismiss: () -> Unit,
    onDirectChat: (UserProfile) -> Unit = {},
    isMinimized: Boolean = false,
    onMinimize: () -> Unit = {},
    onMaximize: () -> Unit = {},
    onConvertToAudio: ((RoomItem) -> Unit)? = null
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    // Real-Time Room State
    var room by remember { mutableStateOf(initialRoom) }
    if (room.id.isBlank()) {
        LaunchedEffect(Unit) { onDismiss() }
        return
    }

    val displayRoomId = remember(room.roomId, room.id) {
        val raw = room.roomId
        if (raw.isNotBlank() && raw.all { it.isDigit() } && raw.length == 8) {
            raw
        } else if (room.id.length == 8 && room.id.all { it.isDigit() }) {
            room.id
        } else {
            (10000000 + kotlin.math.abs(room.id.hashCode()) % 90000000).toString()
        }
    }

    val currentUserId = currentUser.uid
    val hostCandidateId = room.hostUid.ifBlank { room.hostId }
    val isUserHost = currentUserId.isNotBlank() && currentUserId == hostCandidateId
    var isUserCoHost by remember { mutableStateOf(false) }

    // Active Members / Viewers List
    val activeMembers = remember { mutableStateListOf<RoomMember>() }
    val remoteVideoUids = remember { mutableStateListOf<Int>() }

    // Floating reaction emojis
    val floatingEmojis = remember { mutableStateListOf<Pair<String, Long>>() }

    // Modals & Sheets
    var showSafetyWarningDialog by remember { mutableStateOf(isUserHost) }
    var showExitOrKeepDialog by remember { mutableStateOf(false) }
    var showRoomSettingsDialog by remember { mutableStateOf(false) }
    var showRoomInfoOnlyDialog by remember { mutableStateOf(false) }
    var showShareInviteDialog by remember { mutableStateOf(false) }
    var showCommentInputDialog by remember { mutableStateOf(false) }
    var showInRoomInboxDialog by remember { mutableStateOf(false) }
    var inRoomUnreadInboxCount by remember { mutableIntStateOf(0) }
    var inRoomInboxPopupText by remember { mutableStateOf<String?>(null) }
    var showFamilyLevelDialog by remember { mutableStateOf(false) }
    var showInRoomGameLauncher by remember { mutableStateOf(false) }
    var activeInRoomGame by remember { mutableStateOf<InRoomGameState?>(null) }

    // Top 5 Transparent Voice Mics State (Real-Time Firestore + Agora Audio Sync)
    val videoMicSeats = remember(room.id) {
        mutableStateListOf<MicSeat>().apply {
            addAll((0 until VideoMicRepository.SEAT_COUNT).map { MicSeat(seatIndex = it, label = "Mic ${it + 1}") })
        }
    }
    var seatAgoraUids by remember(room.id) { mutableStateOf<Map<Int, String>>(emptyMap()) }
    var talkingVoiceUids by remember(room.id) { mutableStateOf<Set<String>>(emptySet()) }
    var adminSelectedMicSeat by remember { mutableStateOf<MicSeat?>(null) }
    var speakerSelectedMicSeat by remember { mutableStateOf<MicSeat?>(null) }
    var inviteTargetSeatIndex by remember { mutableStateOf<Int?>(null) }
    var pendingMicInvite by remember { mutableStateOf<VideoMicInvite?>(null) }
    val isRoomAdminOrHost = isUserHost || room.adminUserIds.contains(currentUserId) || currentUser.hasRoomModerationAuthority()
    val myVideoMicSeat = videoMicSeats.firstOrNull { it.uid == currentUserId && currentUserId.isNotBlank() }

    DisposableEffect(currentUser.uid) {
        if (currentUser.uid.isBlank()) return@DisposableEffect onDispose {}
        var isInitialSnapshot = true
        val seenMatchState = mutableMapOf<String, Pair<Long, String>>()
        val locallyUnreadCounts = mutableMapOf<String, Int>()
        val reg = db.collection("matches")
            .whereArrayContains("users", currentUser.uid)
            .addSnapshotListener { snap, _ ->
                if (snap != null) {
                    var totalUnread = 0
                    var newestPopupText: String? = null
                    snap.documents.forEach { d ->
                        val sender = d.getString("lastSenderId") ?: ""
                        val msgText = d.getString("lastMessage") ?: ""
                        val ts = maxOf(d.getLong("lastMessageTimestamp") ?: 0L, d.getLong("timestamp") ?: 0L)
                        @Suppress("UNCHECKED_CAST")
                        val unreadMap = d.get("unreadCounts") as? Map<String, Any>
                        val hasUnreadField = unreadMap?.containsKey(currentUser.uid) == true
                        val docUnread = (unreadMap?.get(currentUser.uid) as? Number)?.toInt() ?: 0

                        if (hasUnreadField && docUnread == 0) {
                            locallyUnreadCounts.remove(d.id)
                        } else if (docUnread > 0) {
                            locallyUnreadCounts[d.id] = maxOf(docUnread, locallyUnreadCounts[d.id] ?: 0)
                        }

                        val prev = seenMatchState[d.id]
                        if (!isInitialSnapshot && sender.isNotBlank() && sender != currentUser.uid) {
                            val isNewIncoming = prev == null || ts > prev.first || (msgText.isNotBlank() && msgText != prev.second)
                            if (isNewIncoming) {
                                newestPopupText = msgText.ifBlank { "New message" }
                                locallyUnreadCounts[d.id] = maxOf(docUnread, (locallyUnreadCounts[d.id] ?: 0) + 1)
                            }
                        }
                        seenMatchState[d.id] = Pair(ts, msgText)
                        totalUnread += maxOf(docUnread, locallyUnreadCounts[d.id] ?: 0)
                    }
                    isInitialSnapshot = false
                    inRoomUnreadInboxCount = totalUnread
                    if (newestPopupText != null && !showInRoomInboxDialog) {
                        inRoomInboxPopupText = newestPopupText
                        Toast.makeText(context, "🔴 New Inbox message: $newestPopupText", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        onDispose { reg.remove() }
    }
    var showGiftStoreDialog by remember { mutableStateOf(false) }
    var giftCenterRecipient by remember { mutableStateOf<RoomMember?>(null) }
    var pendingIntimacyRequest by remember { mutableStateOf<Map<String, Any>?>(null) }
    var showLuxuryStoreDialog by remember { mutableStateOf(false) }
    var intimacyStoreItemToSend by remember { mutableStateOf<StoreItem?>(null) }
    var isSendingIntimacyStoreItem by remember { mutableStateOf(false) }
    var showTrackSelectorDialog by remember { mutableStateOf(false) }
    var showEmojiTray by remember { mutableStateOf(false) }
    var activeGiftEvent by remember { mutableStateOf<GiftEvent?>(null) }
    var lastPlayedGiftEventId by remember { mutableStateOf("") }
    var isFollowingHost by remember { mutableStateOf(false) }
    var hostFollowerCount by remember(room.id) { mutableStateOf(0) }
    var showFollowCelebrationDialog by remember { mutableStateOf(false) }
    var showAllViewersDialog by remember { mutableStateOf(false) }
    var pendingVideoInvite by remember { mutableStateOf<Map<String, Any>?>(null) }
    val pendingStageRequests = remember { mutableStateListOf<Map<String, Any>>() }

    DisposableEffect(room.id, currentUser.uid) {
        if (room.id.isBlank() || currentUser.uid.isBlank()) return@DisposableEffect onDispose {}
        val listener = db.collection("intimacy_requests")
            .whereEqualTo("recipientUid", currentUser.uid)
            .whereEqualTo("status", "pending")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.e("VideoHangoutRoom", "Failed to listen for intimacy requests", error)
                    return@addSnapshotListener
                }
                pendingIntimacyRequest = snapshot?.documents
                    ?.firstOrNull { it.getString("roomId") == room.id }
                    ?.data
            }
        onDispose { listener.remove() }
    }

    // Audio & Mic States
    var isMuted by remember { mutableStateOf(!isUserHost) }
    var isSpeakerOn by remember { mutableStateOf(true) }
    var isCameraOff by remember { mutableStateOf(false) }

    // Diamonds and Frame Sync
    var userDiamonds by remember { mutableStateOf(currentUser.diamonds) }
    var activeUserFrame by remember { mutableStateOf(currentUser.activeFrame) }
    var userOwnedFrames by remember { mutableStateOf(currentUser.ownedFrames) }
    var userHasRecharged by remember { mutableStateOf(currentUser.hasRecharged) }
    var userRechargeCount by remember { mutableStateOf(currentUser.rechargeCount) }
    var userTotalRoomTimeSeconds by remember { mutableStateOf(currentUser.totalRoomTimeSeconds) }
    var currentRoomStaySeconds by remember(room.id) { mutableStateOf(0L) }
    var lastObservedWealthLevel by remember(currentUser.uid, room.id) { mutableStateOf(-1) }
    val levelUpEventQueue = remember(room.id) { mutableStateListOf<RoomLevelUpEvent>() }
    val seenLevelUpCommentIds = remember(room.id) { mutableSetOf<String>() }
    val pendingRevealLevelUpIds = remember(room.id) { mutableStateListOf<String>() }
    var showGuestLimitExpiredDialog by remember { mutableStateOf(false) }
    var showRingLevelGatePopup by remember { mutableStateOf(false) }
    var isVideoGateBlocked by remember(room.id) { mutableStateOf(false) }
    var videoFreeWatchSeconds by remember(room.id) { mutableStateOf(0L) }

    // Comments State
    val liveComments = remember { mutableStateListOf<LiveRoomComment>() }
    var commentInputText by remember { mutableStateOf("") }
    val commentsListState = rememberLazyListState()

    // PK Battle Supporters
    val blueSupporters = remember { mutableStateListOf<PkSupporter>() }
    val redSupporters = remember { mutableStateListOf<PkSupporter>() }

    // Agora UIDs - Guaranteed Unique Per Device/Installation
    val localAgoraUid = remember(currentUser.userId, currentUser.uid) {
        val prefs = context.getSharedPreferences("livetogather_agora_session", Context.MODE_PRIVATE)
        var devUid = prefs.getInt("agora_device_uid", 0)
        if (devUid <= 0) {
            devUid = (1000000 + kotlin.random.Random.nextInt(8999999))
            prefs.edit().putInt("agora_device_uid", devUid).apply()
        }
        devUid
    }

    val coHosts = activeMembers.filter { m ->
        val targetHostId = room.hostUid.ifBlank { room.hostId }
        m.uid.isNotBlank() && m.uid != targetHostId && (m.role == "co_host" || m.role == "broadcaster")
    }

    // Determine active layout dynamically:
    // If room.isPkActive == true -> "pk_battle" (2P Split with timer & tug-of-war bar)
    // Else dynamic multi-guest based on total broadcasters (Host + coHosts): 1P, 2P, 3P, 4P
    val activeLayout by remember {
        derivedStateOf {
            if (room.isPkActive) {
                "pk_battle"
            } else {
                val guestCount = coHosts.size
                when {
                    guestCount >= 3 -> "4p" // Host on top, 3 guests below
                    guestCount == 2 -> "3p" // Host on top, 2 guests below
                    guestCount == 1 -> "2p" // Host on top, 1 guest below
                    else -> "1p" // Solo Host fullscreen
                }
            }
        }
    }

    var selectedMemberForProfile by remember { mutableStateOf<RoomMember?>(null) }

    // Camera and Audio Permissions Launcher
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    var hasAudioPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val cam = perms[Manifest.permission.CAMERA] ?: (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
        val aud = perms[Manifest.permission.RECORD_AUDIO] ?: (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED)
        hasCameraPermission = cam
        hasAudioPermission = aud
        if (cam && (isUserHost || isUserCoHost)) {
            AgoraVideoManager.setBroadcasterRole(true)
        }
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission || !hasAudioPermission) {
            permissionLauncher.launch(
                arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
            )
        }
    }

    // 1. Initialize Agora Video RTC & Join Channel
    DisposableEffect(displayRoomId, hasCameraPermission) {
        val initialRoleBroadcaster = isUserHost || isUserCoHost
        AgoraVideoManager.setEventListener(object : AgoraVideoManager.VideoEventListener {
            override fun onUserJoined(uid: Int) {
                if (!remoteVideoUids.contains(uid)) {
                    remoteVideoUids.add(uid)
                }
            }

            override fun onFirstRemoteVideoDecoded(uid: Int, width: Int, height: Int, elapsed: Int) {
                if (!remoteVideoUids.contains(uid)) {
                    remoteVideoUids.add(uid)
                }
            }

            override fun onUserOffline(uid: Int, reason: Int) {
                remoteVideoUids.remove(uid)
            }

            override fun onAudioVolumeIndication(
                speakers: Array<out io.agora.rtc2.IRtcEngineEventHandler.AudioVolumeInfo>?,
                totalVolume: Int
            ) {
                val active = mutableSetOf<String>()
                speakers?.forEach { sp ->
                    if (sp.volume > 15) {
                        if (sp.uid == 0) {
                            if (currentUserId.isNotBlank()) active.add(currentUserId)
                        } else {
                            seatAgoraUids[sp.uid]?.let { uidStr -> active.add(uidStr) }
                        }
                    }
                }
                talkingVoiceUids = active
            }
        })

        AgoraVideoManager.joinRoom(
            context = context,
            roomId = displayRoomId,
            uid = localAgoraUid,
            isBroadcaster = initialRoleBroadcaster,
            startMuted = !initialRoleBroadcaster
        )

        onDispose {
            AgoraVideoManager.setEventListener(null)
            AgoraVideoManager.leaveRoom()
        }
    }

    // 1.5 Real-Time Top 5 Voice Mics Firestore Listener & Agora Audio Role Sync
    DisposableEffect(room.id, currentUserId) {
        if (room.id.isBlank()) return@DisposableEffect onDispose {}
        val micsReg = db.collection("rooms").document(room.id).collection("video_mics")
            .addSnapshotListener { snap, _ ->
                val parsed = VideoMicRepository.parseSeats(snap)
                videoMicSeats.clear()
                videoMicSeats.addAll(parsed)
                seatAgoraUids = VideoMicRepository.parseSeatAgoraUids(snap)
            }
        val inviteReg = if (currentUserId.isNotBlank()) {
            db.collection("rooms").document(room.id).collection("video_mic_invites")
                .document(currentUserId)
                .addSnapshotListener { snap, _ ->
                    if (snap != null && snap.exists()) {
                        pendingMicInvite = VideoMicInvite(
                            targetUid = snap.getString("targetUid") ?: currentUserId,
                            seatIndex = (snap.getLong("seatIndex") ?: 0L).toInt(),
                            invitedBy = snap.getString("invitedBy") ?: room.hostName,
                            timestamp = snap.getLong("timestamp") ?: 0L
                        )
                    } else {
                        pendingMicInvite = null
                    }
                }
        } else null

        onDispose {
            micsReg.remove()
            inviteReg?.remove()
            val seated = videoMicSeats.firstOrNull { it.uid == currentUserId }
            if (seated != null) {
                VideoMicRepository.vacateSeat(db, room.id, seated.seatIndex, isLocked = seated.isLocked)
            }
        }
    }

    LaunchedEffect(myVideoMicSeat?.seatIndex, myVideoMicSeat?.isMuted, isUserHost, isUserCoHost) {
        if (!isUserHost && !isUserCoHost) {
            AgoraVideoManager.setVoiceMicRole(
                onMic = myVideoMicSeat != null,
                muted = myVideoMicSeat?.isMuted == true,
                keepVideoPublished = false
            )
        } else if (myVideoMicSeat != null) {
            AgoraVideoManager.setMuted(myVideoMicSeat.isMuted)
        }
    }

    // 2. Real-Time Room Document Listener (rooms/{roomId})
    DisposableEffect(room.id) {
        if (room.id.isBlank()) return@DisposableEffect onDispose {}
        val roomRef = db.collection("rooms").document(room.id)
        val roomListener = roomRef.addSnapshotListener { snapshot, error ->
            if (error != null) return@addSnapshotListener
            if (snapshot == null || !snapshot.exists()) {
                if (!isUserHost) {
                    Toast.makeText(context, "🔴 The host has closed this live room.", Toast.LENGTH_LONG).show()
                    AgoraVideoManager.leaveRoom()
                    onDismiss()
                }
                return@addSnapshotListener
            }
            val updated = parseRoomFromDoc(snapshot)
            // Real-Time Mode Conversion Check (Video -> Audio)
            if (updated.roomType == "audio" || (!updated.isVideoRoom && updated.roomType != "video" && updated.roomType != "video_pk")) {
                AgoraVideoManager.leaveRoom()
                onConvertToAudio?.invoke(updated)
                return@addSnapshotListener
            }
            // Real-Time Room Close Check: When host goes OFFLINE or exits, dismiss viewers from the live stage
            if (!updated.isLive || updated.isEnded || updated.statusMessage.equals("OFFLINE", ignoreCase = true) || updated.statusMessage.equals("CLOSED", ignoreCase = true) || updated.statusMessage.equals("ENDED", ignoreCase = true) || (!updated.isHostLive && !isUserHost)) {
                if (!isUserHost) {
                    db.collection("users").document(currentUser.uid).update("current_room", "")
                    Toast.makeText(context, "🔴 The host has ended this live broadcast.", Toast.LENGTH_LONG).show()
                    AgoraVideoManager.leaveRoom()
                    onDismiss()
                }
                return@addSnapshotListener
            }
            room = updated

            // Real-Time Global Music Synchronizer across all devices
            if (updated.isPlaying && updated.nowPlayingUrl.isNotBlank()) {
                val trackStartedAt = snapshot.getLong("trackStartedAt") ?: updated.trackStartedAt
                val elapsedMs = if (trackStartedAt > 0L) {
                    (System.currentTimeMillis() - trackStartedAt).toInt().coerceAtLeast(0)
                } else {
                    updated.playbackPosition.toInt().coerceAtLeast(0)
                }

                if (AudioPlayerManager.currentTrackUrlState.value != updated.nowPlayingUrl || !AudioPlayerManager.isPlayingState.value) {
                    AudioPlayerManager.play(context, updated.nowPlayingUrl, updated.nowPlayingTitle, updated.nowPlayingArtworkUrl, initialSeekMs = elapsedMs)
                } else {
                    val currentLocalPos = AudioPlayerManager.currentPositionMsState.value
                    val dur = AudioPlayerManager.durationMsState.value
                    val targetPos = if (dur > 0) (elapsedMs % dur) else elapsedMs
                    if (kotlin.math.abs(currentLocalPos - targetPos) > 4000) {
                        AudioPlayerManager.seekTo(targetPos)
                    }
                }
            } else if (!updated.isPlaying && AudioPlayerManager.isPlayingState.value) {
                AudioPlayerManager.pause()
            }
        }
        onDispose {
            AudioPlayerManager.pause()
            roomListener.remove()
        }
    }

    // 3. Real-Time Room Members Listener (rooms/{roomId}/members)
    DisposableEffect(room.id) {
        if (room.id.isBlank()) return@DisposableEffect onDispose {}
        val membersRef = db.collection("rooms").document(room.id).collection("members")
        val membersListener = membersRef.addSnapshotListener { snapshot, error ->
            if (error != null) return@addSnapshotListener
            if (snapshot != null) {
                val list = snapshot.documents.mapNotNull { it.toObject(RoomMember::class.java) }
                activeMembers.clear()
                activeMembers.addAll(list)
                // Check if user is registered as co-host (Host is NEVER co-host)
                val myMember = list.find { it.uid == currentUserId }
                val isCoHostRole = (myMember?.role == "co_host") && !isUserHost
                if (isCoHostRole != isUserCoHost) {
                    isUserCoHost = isCoHostRole
                    AgoraVideoManager.setBroadcasterRole(isUserHost || isCoHostRole)
                    if (!isUserHost && !isCoHostRole) {
                        AgoraVideoManager.setCameraOff(true)
                    } else if (isCoHostRole) {
                        AgoraVideoManager.setCameraOff(false)
                    }
                }
            }
        }

        // Register current user in room members
        val myMember = RoomMember(
            uid = currentUser.uid,
            userId = currentUser.userId,
            name = currentUser.name,
            photoUrl = currentUser.photo,
            role = if (isUserHost) "host" else "viewer",
            joinedAt = System.currentTimeMillis()
        )
        membersRef.document(currentUser.uid).set(myMember)
        // Also store agoraUid for cross-device UID lookup
        membersRef.document(currentUser.uid).update("agoraUid", localAgoraUid)

        // If host, store hostAgoraUid in room document for remote video mapping
        if (isUserHost) {
            db.collection("rooms").document(room.id).update(
                mapOf(
                    "hostAgoraUid" to localAgoraUid,
                    "isLive" to true,
                    "isHostLive" to true,
                    "isEnded" to false,
                    "endedAt" to 0L,
                    "statusMessage" to "LIVE NOW"
                )
            )
            // Wipe stale live comments from previous sessions
            db.collection("rooms").document(room.id).collection("live_comments").get()
                .addOnSuccessListener { snaps ->
                    if (snaps != null && !snaps.isEmpty) {
                        val batch = db.batch()
                        for (doc in snaps.documents) {
                            batch.delete(doc.reference)
                        }
                        batch.commit()
                    }
                }
        }

        onDispose {
            membersRef.document(currentUser.uid).delete()
            membersListener.remove()
        }
    }

    val roomSessionStartMs = remember(room.id) { System.currentTimeMillis() - 2000L }

    // 4. Real-Time Live Comments Listener (rooms/{roomId}/live_comments)
    DisposableEffect(room.id) {
        if (room.id.isBlank()) return@DisposableEffect onDispose {}
        val commentsListener = db.collection("rooms").document(room.id)
            .collection("live_comments")
            .orderBy("timestamp", Query.Direction.ASCENDING)
            .limitToLast(30)
            .addSnapshotListener { snapshot, error ->
                if (error != null) return@addSnapshotListener
                if (snapshot != null) {
                    val list = snapshot.documents.mapNotNull { it.toObject(LiveRoomComment::class.java) }
                        .filter { comment ->
                            if (isUserHost) comment.timestamp >= roomSessionStartMs else true
                        }
                    val nowMs = System.currentTimeMillis()
                    list.forEach { c ->
                        if (RoomLevelUpEngine.isLevelUpSystemComment(c)) {
                            val eventKey = c.id.ifBlank { "${c.userId}_${c.timestamp}" }
                            if (eventKey !in seenLevelUpCommentIds) {
                                seenLevelUpCommentIds.add(eventKey)
                                if (nowMs - c.timestamp < 15_000L && c.timestamp >= roomSessionStartMs - 5_000L) {
                                    if (eventKey !in pendingRevealLevelUpIds) {
                                        pendingRevealLevelUpIds.add(eventKey)
                                    }
                                    levelUpEventQueue.add(RoomLevelUpEngine.toEvent(c))
                                }
                            }
                        }
                    }
                    val previousSize = liveComments.size
                    val previousLastId = liveComments.lastOrNull()?.id
                    val newLastId = list.lastOrNull()?.id
                    if (list.size != previousSize || newLastId != previousLastId) {
                        liveComments.clear()
                        liveComments.addAll(list)
                        val visibleCount = list.count { c ->
                            val k = c.id.ifBlank { "${c.userId}_${c.timestamp}" }
                            k !in pendingRevealLevelUpIds
                        }
                        if (visibleCount > 0 && list.size >= previousSize) {
                            coroutineScope.launch {
                                commentsListState.animateScrollToItem(visibleCount - 1)
                            }
                        }
                    }
                }
            }
        onDispose {
            commentsListener.remove()
            if (isUserHost && room.id.isNotBlank()) {
                db.collection("rooms").document(room.id).collection("live_comments").get()
                    .addOnSuccessListener { snaps ->
                        if (snaps != null && !snaps.isEmpty) {
                            val batch = db.batch()
                            for (doc in snaps.documents) {
                                batch.delete(doc.reference)
                            }
                            batch.commit()
                        }
                    }
            }
        }
    }

    // 5. Real-Time Gift Events Listener (rooms/{roomId}/gift_events)
    DisposableEffect(room.id) {
        if (room.id.isBlank()) return@DisposableEffect onDispose {}
        val giftsListener = db.collection("rooms").document(room.id)
            .collection("gift_events")
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .limit(1)
            .addSnapshotListener { snapshot, _ ->
                if (snapshot != null && !snapshot.isEmpty) {
                    val latest = snapshot.documents[0].toObject(GiftEvent::class.java)
                    if (latest != null) {
                        val now = System.currentTimeMillis()
                        if (now - latest.timestamp < 15000L && latest.id.isNotBlank() && latest.id != lastPlayedGiftEventId && latest.id != activeGiftEvent?.id) {
                            val isPlayingVideoGift = activeGiftEvent?.let {
                                it.animationType.equals("video_mp4", ignoreCase = true) ||
                                    it.giftId.endsWith("_mp4", ignoreCase = true) ||
                                    it.giftId.startsWith("hindi_romantic_", ignoreCase = true) ||
                                    it.giftId.startsWith("proposal_ring_", ignoreCase = true) ||
                                    VIDEO_GIFT_CATALOG.any { g -> g.id == it.giftId }
                            } ?: false
                            if (!isPlayingVideoGift) {
                                lastPlayedGiftEventId = latest.id
                                activeGiftEvent = latest
                            }
                        }
                    }
                }
            }
        onDispose { giftsListener.remove() }
    }

    // 6. User Diamonds, Wealth & Per-Room Stay Real-Time Listener
    DisposableEffect(currentUser.uid, room.id) {
        if (currentUser.uid.isBlank()) {
            return@DisposableEffect onDispose {}
        }
        val safeRoomKey = RoomLevelUpEngine.sanitizeRoomKey(room.id)
        val userReg = db.collection("users").document(currentUser.uid)
            .addSnapshotListener { snap, _ ->
                if (snap != null && snap.exists()) {
                    userDiamonds = snap.getLong("diamonds") ?: snap.getLong("coins") ?: 0L
                        activeUserFrame = snap.getString("activeFrame") ?: ""
                        userHasRecharged = snap.getBoolean("hasRecharged") ?: false
                        userRechargeCount = snap.getLong("rechargeCount")?.toInt() ?: 0
                        userTotalRoomTimeSeconds = snap.getLong("totalRoomTimeSeconds") ?: 0L
                        @Suppress("UNCHECKED_CAST")
                        val stayMap = snap.get("roomStaySecondsMap") as? Map<String, Any>
                        val remoteRoomStay = (stayMap?.get(safeRoomKey) as? Number)?.toLong() ?: 0L
                        if (remoteRoomStay > currentRoomStaySeconds) {
                            currentRoomStaySeconds = remoteRoomStay
                        }
                        val snapWealthXp = snap.getLong("wealthXp") ?: 0L
                        val snapWealthLvl = maxOf(
                            (snap.getLong("wealthLevel") ?: 1L).toInt(),
                            LevelBadgeSystem.calculateLevelFromXp(snapWealthXp)
                        )
                        if (lastObservedWealthLevel == -1) {
                            lastObservedWealthLevel = snapWealthLvl
                        } else if (snapWealthLvl > lastObservedWealthLevel) {
                            lastObservedWealthLevel = snapWealthLvl
                            if (room.id.isNotBlank()) {
                                RoomLevelUpEngine.dispatchRoomLevelUpComment(
                                    db = db,
                                    roomId = room.id,
                                    currentUser = currentUser,
                                    newLevel = snapWealthLvl,
                                    isRoomStayLevel = false,
                                    xpBonus = 0L
                                )
                            }
                        }
                        @Suppress("UNCHECKED_CAST")
                        userOwnedFrames = (snap.get("ownedFrames") as? List<String>) ?: emptyList()
                    }
                }
        onDispose { userReg.remove() }
    }

    // Live Room Time Tracking, Per-Room 5-Minute Level-Up Engine & Video 2-Minute Free Gate
    LaunchedEffect(currentUser.uid, room.id, userHasRecharged, userRechargeCount, userDiamonds, currentUser.diamonds) {
        val isFirstTimeFreeGuest = !userHasRecharged && !currentUser.hasRecharged
            && userRechargeCount == 0 && currentUser.rechargeCount == 0
            && userDiamonds <= 0L && currentUser.diamonds <= 0L
            && currentUser.getVipLevel() == 0 && !currentUser.isVipOrPlatinum()
            && !currentUser.isFounder() && !currentUser.isCeo() && !currentUser.isStaffMember()
            && room.hostId != currentUser.uid && room.hostUid != currentUser.uid

        if (!isFirstTimeFreeGuest && isVideoGateBlocked) {
            isVideoGateBlocked = false
            showGuestLimitExpiredDialog = false
            AgoraVideoManager.setRemoteStreamsBlocked(false)
        }

        while (true) {
            delay(10000L) // every 10 seconds
            val newTime = userTotalRoomTimeSeconds + 10L
            val newRoomStay = currentRoomStaySeconds + 10L
            videoFreeWatchSeconds += 10L
            userTotalRoomTimeSeconds = newTime
            currentRoomStaySeconds = newRoomStay

            AutomatedRewardManager.checkRoomTimeRewards(
                context = context,
                profile = currentUser.copy(totalRoomTimeSeconds = newTime, diamonds = userDiamonds),
                db = db,
                onUpdateProfile = { userDiamonds = it.diamonds }
            )

            if (currentUser.uid.isNotBlank() && room.id.isNotBlank()) {
                RoomLevelUpEngine.recordRoomStayTick(
                    context = context,
                    db = db,
                    roomId = room.id,
                    currentUser = currentUser,
                    newRoomStaySeconds = newRoomStay
                )
            }

            // STRICTLY apply 2-minute (120s) limit ONLY to video stream viewers without recharge/balance
            if (isFirstTimeFreeGuest && videoFreeWatchSeconds >= 120L) {
                isVideoGateBlocked = true
                showGuestLimitExpiredDialog = true
                AgoraVideoManager.setRemoteStreamsBlocked(true)
                break
            }
        }
    }

    // 7. Room Follow State Listener (Separate from User Followers — strictly scoped to rooms/{roomId}/followers)
    DisposableEffect(room.id, currentUserId) {
        hostFollowerCount = 0
        isFollowingHost = false
        if (room.id.isBlank()) {
            return@DisposableEffect onDispose {}
        }
        val followReg = if (currentUserId.isNotBlank()) {
            db.collection("rooms").document(room.id)
                .collection("followers").document(currentUserId)
                .addSnapshotListener { snap, _ ->
                    isFollowingHost = snap != null && snap.exists()
                }
        } else null
        val countReg = db.collection("rooms").document(room.id)
            .collection("followers")
            .addSnapshotListener { snapshot, _ ->
                if (snapshot != null) {
                    val realFollowers = snapshot.documents.filter { doc ->
                        val id = doc.id
                        id.isNotBlank() &&
                            !id.startsWith("companion_", ignoreCase = true) &&
                            !id.startsWith("dummy_", ignoreCase = true) &&
                            !id.startsWith("seed_", ignoreCase = true) &&
                            !id.startsWith("bot_", ignoreCase = true)
                    }
                    if (hostFollowerCount != realFollowers.size) {
                        hostFollowerCount = realFollowers.size
                        if (isUserHost) {
                            db.collection("rooms").document(room.id)
                                .update("roomFollowerCount", realFollowers.size)
                        }
                    }
                }
            }
        onDispose {
            followReg?.remove()
            countReg.remove()
        }
    }

    // 8. PK Supporters Listener (rooms/{roomId}/pk_supporters)
    DisposableEffect(room.id, room.isPkActive) {
        if (room.id.isBlank() || !room.isPkActive) return@DisposableEffect onDispose {}
        val pkRef = db.collection("rooms").document(room.id).collection("pk_supporters")
        val pkListener = pkRef.orderBy("points", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, _ ->
                if (snapshot != null) {
                    val list = snapshot.documents.mapNotNull { doc ->
                        val team = doc.getString("team") ?: "blue"
                        val uid = doc.getString("uid") ?: ""
                        val name = doc.getString("name") ?: ""
                        val photo = doc.getString("photo") ?: ""
                        val points = doc.getLong("points") ?: 0L
                        Pair(team, PkSupporter(uid = uid, name = name, photo = photo, points = points))
                    }
                    blueSupporters.clear()
                    blueSupporters.addAll(list.filter { it.first == "blue" }.map { it.second }.take(3))
                    redSupporters.clear()
                    redSupporters.addAll(list.filter { it.first == "red" }.map { it.second }.take(3))
                }
            }
        onDispose { pkListener.remove() }
    }

    // 9. Real-Time Video Invites Listener for Viewer
    DisposableEffect(room.id, currentUser.uid, isUserHost) {
        if (room.id.isBlank() || isUserHost) return@DisposableEffect onDispose {}
        val docRef = db.collection("rooms").document(room.id).collection("video_invites").document(currentUser.uid)
        val listener = docRef.addSnapshotListener { snap, err ->
            if (err == null && snap != null && snap.exists() && snap.getString("status") == "pending") {
                pendingVideoInvite = snap.data
            } else {
                pendingVideoInvite = null
            }
        }
        onDispose { listener.remove() }
    }

    // 10. Real-Time Stage Join Requests Listener for Host
    DisposableEffect(room.id, isUserHost) {
        if (room.id.isBlank() || !isUserHost) return@DisposableEffect onDispose {}
        val colRef = db.collection("rooms").document(room.id).collection("stage_requests")
        val listener = colRef.whereEqualTo("status", "pending").addSnapshotListener { snap, err ->
            if (err == null && snap != null) {
                pendingStageRequests.clear()
                pendingStageRequests.addAll(snap.documents.mapNotNull { it.data })
            }
        }
        onDispose { listener.remove() }
    }

    // Helper functions for sending comments & PK controls
    fun sendComment(message: String) {
        if (message.isBlank()) return
        val isInsufficientBalanceViewer = !userHasRecharged && !currentUser.hasRecharged
            && userRechargeCount == 0 && currentUser.rechargeCount == 0
            && userDiamonds <= 0L && currentUser.diamonds <= 0L
            && currentUser.getVipLevel() == 0 && !currentUser.isVipOrPlatinum()
            && !currentUser.isFounder() && !currentUser.isCeo() && !currentUser.isStaffMember()
            && room.hostId != currentUser.uid && room.hostUid != currentUser.uid
        if (isInsufficientBalanceViewer) {
            Toast.makeText(context, "💎 Insufficient balance! Recharge ₹59 or add diamonds to chat in live video.", Toast.LENGTH_LONG).show()
            if (videoFreeWatchSeconds >= 120L) {
                showGuestLimitExpiredDialog = true
            } else {
                showGiftStoreDialog = true
            }
            return
        }
        val cleanMsg = message.trim()
        val badWord = AbuseFilterEngine.findAbusiveWord(cleanMsg)
        if (badWord != null) {
            Toast.makeText(context, "🚫 Blocked: Inappropriate language ($badWord) is prohibited in LiveTogather!", Toast.LENGTH_SHORT).show()
            return
        }
        val now = System.currentTimeMillis()
        val commenterLevel = currentUser.getEffectiveWealthLevel()
        val commenterTier = if (currentUser.getVipLevel() > 0) "VIP" else if (currentUser.isVipOrPlatinum()) "Platinum" else "Standard"

        val commentItem = LiveRoomComment(
            id = UUID.randomUUID().toString(),
            roomId = room.id,
            userId = currentUser.uid,
            userName = currentUser.name,
            userPhoto = currentUser.photo,
            tier = commenterTier,
            message = message.trim(),
            timestamp = now,
            chatFrameId = currentUser.activeChatFrame,
            vipLevel = currentUser.getVipLevel(),
            isFounder = currentUser.isFounder()
        )
        db.collection("rooms").document(room.id).collection("live_comments")
            .document(commentItem.id).set(commentItem)
    }

    fun startPkBattle() {
        val now = System.currentTimeMillis()
        val curHostId = room.hostUid.ifBlank { room.hostId }
        val curHostName = room.hostName.ifBlank { "Host" }
        val curHostPhoto = room.hostPhotoUrl

        val existingChallenger = activeMembers.find { (it.role == "co_host" || it.uid != curHostId) && it.uid.isNotBlank() && it.uid != curHostId }
        val validExistingUid = room.pkHost2Uid.takeIf { it.isNotBlank() && it != "guest_challenger" && it != curHostId }
        val finalChallengerUid = validExistingUid ?: (existingChallenger?.uid ?: "guest_challenger")
        val finalChallengerName = if (validExistingUid != null && room.pkHost2Name.isNotBlank() && room.pkHost2Name != curHostName) room.pkHost2Name else (existingChallenger?.name ?: "Challenger Star")
        val finalChallengerPhoto = if (validExistingUid != null && room.pkHost2Photo.isNotBlank()) room.pkHost2Photo else (existingChallenger?.photoUrl ?: "https://images.unsplash.com/photo-1507003211169-0a1dd7228f2d")

        val updates = mapOf<String, Any>(
            "isPkActive" to true,
            "videoLayout" to "2p",
            "pkHost1Uid" to curHostId,
            "pkHost1Name" to curHostName,
            "pkHost1Photo" to curHostPhoto,
            "pkHost1Score" to 0L,
            "pkHost2Uid" to finalChallengerUid,
            "pkHost2Name" to finalChallengerName,
            "pkHost2Photo" to finalChallengerPhoto,
            "pkHost2Score" to 0L,
            "pkStartTime" to now,
            "pkDurationSec" to 300,
            "pkStatus" to "active",
            "pkWinnerUid" to ""
        )
        db.collection("rooms").document(room.id).update(updates)
        Toast.makeText(context, "⚔️ 5-Minute Live PK Battle Commenced! Let's Go! 🔥", Toast.LENGTH_SHORT).show()
    }

    fun endPkBattle() {
        val winnerUid = if (room.pkHost1Score > room.pkHost2Score) room.pkHost1Uid
        else if (room.pkHost2Score > room.pkHost1Score) room.pkHost2Uid
        else ""

        val updates = mapOf<String, Any>(
            "isPkActive" to false,
            "pkStatus" to "ended",
            "pkStartTime" to 0L,
            "pkWinnerUid" to winnerUid
        )
        db.collection("rooms").document(room.id).update(updates)

        if (winnerUid.isNotBlank() && winnerUid != "guest_challenger") {
            val winScore = if (winnerUid == room.pkHost1Uid) room.pkHost1Score else room.pkHost2Score
            val userRef = db.collection("users").document(winnerUid)
            userRef.get().addOnSuccessListener { winSnap ->
                if (winSnap != null && winSnap.exists()) {
                    val currentWins = (winSnap.getLong("pkWins") ?: 0L).toInt() + 1
                    val currentScore = (winSnap.getLong("pkScore") ?: 0L) + winScore
                    val newPkLvl = maxOf(LevelBadgeSystem.calculatePkLevel(currentWins), currentWins).coerceIn(1, 50)
                    val newBadgeId = PkBadgeSystem.badgeIdForLevel(newPkLvl)
                    @Suppress("UNCHECKED_CAST")
                    val prevEquipped = (winSnap.get("equippedBadges") as? List<String>) ?: emptyList()
                    val updatedEquipped = (prevEquipped.filterNot { it.startsWith("badge_pk_win_lv_") } + newBadgeId).distinct()
                    userRef.update(
                        mapOf(
                            "pkWins" to currentWins,
                            "pkScore" to currentScore,
                            "pkLevel" to newPkLvl,
                            "unlockedBadges" to FieldValue.arrayUnion(newBadgeId),
                            "equippedBadges" to updatedEquipped
                        )
                    )
                }
            }
        }
        Toast.makeText(context, "⚔️ PK Battle Concluded!", Toast.LENGTH_SHORT).show()
    }

    fun executeExit() {
        val targetHost = room.hostUid.ifBlank { room.hostId }
        if (isUserHost || (currentUserId.isNotBlank() && targetHost == currentUserId)) {
            val shouldRevertToAudio = room.category.isNotBlank() && room.category != "video_stream"
            val updates = mutableMapOf<String, Any>(
                "isHostLive" to false,
                "isLive" to false,
                "statusMessage" to "OFFLINE",
                "isEnded" to true,
                "endedAt" to System.currentTimeMillis(),
                "isPlaying" to false
            )
            if (shouldRevertToAudio) {
                updates["roomType"] = "audio"
                updates["isVideoRoom"] = false
            }
            db.collection("rooms").document(room.id).update(updates)
            if (room.category.isNotBlank()) {
                db.collection("intent_categories").document(room.category)
                    .collection("rooms").document(room.id).update(updates)
            }
            // Wipe live comments so no history remains when room is closed
            db.collection("rooms").document(room.id).collection("live_comments").get()
                .addOnSuccessListener { snaps ->
                    if (snaps != null && !snaps.isEmpty) {
                        val batch = db.batch()
                        for (doc in snaps.documents) {
                            batch.delete(doc.reference)
                        }
                        batch.commit()
                    }
                }
        } else if (isUserCoHost) {
            // Revert co-host role in members back to viewer
            db.collection("rooms").document(room.id)
                .collection("members").document(currentUser.uid).update("role", "viewer")
        }
        db.collection("rooms").document(room.id).collection("members").document(currentUser.uid).delete()
        db.collection("users").document(currentUser.uid).update("current_room", "")
        AgoraVideoManager.leaveRoom()
        onDismiss()
    }

    fun toggleFollowHost() {
        val targetHostId = room.hostUid.ifBlank { room.hostId }
        if (room.id.isBlank() || currentUserId.isBlank() || targetHostId == currentUserId) return

        val followDoc = db.collection("rooms").document(room.id)
            .collection("followers").document(currentUserId)

        if (isFollowingHost) {
            followDoc.delete().addOnSuccessListener {
                isFollowingHost = false
                hostFollowerCount = (hostFollowerCount - 1).coerceAtLeast(0)
                db.collection("rooms").document(room.id).update("roomFollowerCount", FieldValue.increment(-1))
                Toast.makeText(context, "Unfollowed Room", Toast.LENGTH_SHORT).show()
            }.addOnFailureListener { err ->
                Toast.makeText(context, "Unfollow failed: ${err.localizedMessage ?: "Permission error"}", Toast.LENGTH_SHORT).show()
            }
        } else {
            val record = FollowerRecord(
                uid = currentUserId,
                name = currentUser.name,
                photo = currentUser.photo,
                timestamp = System.currentTimeMillis()
            )
            followDoc.set(record).addOnSuccessListener {
                isFollowingHost = true
                hostFollowerCount += 1
                showFollowCelebrationDialog = true
                db.collection("rooms").document(room.id).update("roomFollowerCount", FieldValue.increment(1))
                val followCommentId = UUID.randomUUID().toString()
                val followerDisplayName = currentUser.name.ifBlank { "Member" }
                val followComment = LiveRoomComment(
                    id = followCommentId,
                    roomId = room.id,
                    userId = currentUserId,
                    userName = followerDisplayName,
                    userPhoto = currentUser.photo,
                    tier = "Follow",
                    message = "⭐ $followerDisplayName followed the room!",
                    timestamp = System.currentTimeMillis(),
                    vipLevel = currentUser.getVipLevel()
                )
                db.collection("rooms").document(room.id)
                    .collection("live_comments").document(followCommentId)
                    .set(followComment)
                Toast.makeText(context, "⭐ Followed Room!", Toast.LENGTH_SHORT).show()
            }.addOnFailureListener { err ->
                Toast.makeText(context, "Follow failed: ${err.localizedMessage ?: "Permission error"}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun switchLayout(newLayout: String) {
        if (!isUserHost) {
            Toast.makeText(context, "Only room host can switch stream layout!", Toast.LENGTH_SHORT).show()
            return
        }
        db.collection("rooms").document(room.id).update("videoLayout", newLayout)
        Toast.makeText(context, "Layout switched to $newLayout", Toast.LENGTH_SHORT).show()
    }

    // Minimized Floating PIP Mode for Video Room
    if (isMinimized) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .wrapContentSize(Alignment.BottomEnd)
                .padding(16.dp)
        ) {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF18101E).copy(alpha = 0.95f)),
                border = BorderStroke(1.5.dp, Brush.sweepGradient(listOf(BrandCoral, BrandGold, BrandCoral))),
                elevation = CardDefaults.cardElevation(defaultElevation = 14.dp),
                modifier = Modifier
                    .size(width = 150.dp, height = 150.dp)
                    .clickable { onMaximize() }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .background(Color.Red.copy(alpha = 0.85f), RoundedCornerShape(50))
                                .padding(horizontal = 5.dp, vertical = 1.dp)
                        ) {
                            Box(modifier = Modifier.size(5.dp).clip(CircleShape).background(Color.White))
                            Spacer(modifier = Modifier.width(3.dp))
                            Text("📹 LIVE", color = Color.White, fontSize = 7.sp, fontWeight = FontWeight.Black)
                        }
                        IconButton(
                            onClick = {
                                executeExit()
                            },
                            modifier = Modifier.size(20.dp)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Exit", tint = Color.Gray, modifier = Modifier.size(14.dp))
                        }
                    }
                    Text(
                        text = room.title.take(18),
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "👥 ${activeMembers.size} viewers",
                        color = BrandGold,
                        fontSize = 9.sp
                    )
                    Text(
                        text = "Tap to expand",
                        color = Color.Gray,
                        fontSize = 8.sp
                    )
                }
            }
        }
        return
    }

    // Full-screen Dialog
    Dialog(
        onDismissRequest = { showExitOrKeepDialog = true },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = false,
            dismissOnClickOutside = false,
            decorFitsSystemWindows = false
        )
    ) {
        val dialogWindow = (LocalView.current.parent as? DialogWindowProvider)?.window
        SideEffect {
            dialogWindow?.setLayout(
                android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                android.view.ViewGroup.LayoutParams.MATCH_PARENT
            )
            dialogWindow?.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
            dialogWindow?.statusBarColor = android.graphics.Color.TRANSPARENT
            dialogWindow?.navigationBarColor = android.graphics.Color.TRANSPARENT
        }

        BackHandler { showExitOrKeepDialog = true }

        val giftTargetRegistry = remember { GiftTargetRegistry() }
        CompositionLocalProvider(LocalGiftTargetRegistry provides giftTargetRegistry) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            // -------------------------------------------------------------
            // LAYER 1: VIDEO STREAMS (PK Battle Mode vs Automatic Dynamic Multi-Guest 1P/2P/3P/4P)
            // -------------------------------------------------------------
            if (activeLayout == "pk_battle") {
                VideoLayout2P(
                    room = room,
                    isUserHost = isUserHost,
                    isUserCoHost = isUserCoHost,
                    remoteUids = remoteVideoUids,
                    activeMembers = activeMembers,
                    blueSupporters = blueSupporters,
                    redSupporters = redSupporters,
                    onRequestJoinPk = {
                        if (!isUserHost && !isUserCoHost) {
                            isUserCoHost = true
                            AgoraVideoManager.setBroadcasterRole(true)
                            db.collection("rooms").document(room.id)
                                .collection("members").document(currentUserId)
                                .update("role", "co_host")
                            db.collection("rooms").document(room.id).update(
                                mapOf(
                                    "pkHost2Uid" to currentUserId,
                                    "pkHost2Name" to currentUser.name,
                                    "pkHost2Photo" to currentUser.photo
                                )
                            )
                            Toast.makeText(context, "⚔️ Joined PK Battle Stage!", Toast.LENGTH_SHORT).show()
                        }
                    },
                    onStartPk = { startPkBattle() },
                    onEndPk = { endPkBattle() }
                )
            } else {
                DynamicMultiGuestVideoLayout(
                    room = room,
                    isUserHost = isUserHost,
                    currentUserId = currentUserId,
                    remoteVideoUids = remoteVideoUids,
                    activeMembers = activeMembers,
                    onRemoveGuest = { guest ->
                        if (isUserHost) {
                            db.collection("rooms").document(room.id)
                                .collection("members").document(guest.uid)
                                .update("role", "viewer")
                            Toast.makeText(context, "📹 ${guest.name} removed from video stage", Toast.LENGTH_SHORT).show()
                        }
                    }
                )
            }

            // -------------------------------------------------------------
            // LAYER 2: TOP BAR CONTROLS
            // -------------------------------------------------------------
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Top-Left: Host Avatar Pill & 18+ Badge (Stable Bounded Layout - Never Shifts Controls)
                    Row(
                        modifier = Modifier.weight(1f, fill = false),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Surface(
                            color = Color.Black.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, Color(0xFF8B5CF6).copy(alpha = 0.5f)),
                            modifier = Modifier
                                .height(38.dp)
                                .clickable {
                                    showRoomInfoOnlyDialog = true
                                }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(start = 2.dp, end = 7.dp)
                            ) {
                                Box(modifier = Modifier.size(34.dp), contentAlignment = Alignment.Center) {
                                    AsyncImage(
                                        model = room.hostPhotoUrl.ifBlank { "https://images.unsplash.com/photo-1534528741775-53994a69daeb" },
                                        contentDescription = "Host Avatar",
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(CircleShape),
                                        contentScale = ContentScale.Crop
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .border(1.2.dp, Color(0xFF8B5CF6), CircleShape)
                                    )
                                }
                                Spacer(modifier = Modifier.width(5.dp))
                                Column(modifier = Modifier.widthIn(max = 95.dp)) {
                                    Text(
                                        text = room.title.ifBlank { room.roomName.ifBlank { "Live Video Stream" } },
                                        color = Color.White,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = "👑 ${room.hostName.ifBlank { "Host" }}",
                                            color = Color.LightGray,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        Text(
                                            text = " • ID: $displayRoomId • 👥 $hostFollowerCount",
                                            color = Color(0xFFC084FC),
                                            fontSize = 8.5.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }

                                // Circular '+' Follow Icon Button right on Top-Left Host Header Pill (Visible on EVERY Video Room)
                                Spacer(modifier = Modifier.width(5.dp))
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (isFollowingHost && !isUserHost) {
                                                Brush.horizontalGradient(listOf(Color(0xFF15803D), Color(0xFF22C55E)))
                                            } else {
                                                Brush.horizontalGradient(listOf(Color(0xFF7C3AED), Color(0xFF2563EB)))
                                            }
                                        )
                                        .border(
                                            width = 1.dp,
                                            color = if (isFollowingHost && !isUserHost) Color(0xFF86EFAC) else Color.White.copy(alpha = 0.75f),
                                            shape = CircleShape
                                        )
                                        .clickable {
                                            if (isUserHost) {
                                                Toast.makeText(context, "👑 Your Live Room • 👥 $hostFollowerCount Room Followers", Toast.LENGTH_SHORT).show()
                                            } else {
                                                toggleFollowHost()
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isFollowingHost && !isUserHost) {
                                        Text(
                                            text = "✓",
                                            color = Color.White,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Black
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Default.Add,
                                            contentDescription = "Follow Room",
                                            tint = Color.White,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }

                                if (isUserHost) {
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Surface(
                                        color = Color(0xFFFF1744).copy(alpha = 0.25f),
                                        shape = RoundedCornerShape(50),
                                        border = BorderStroke(0.8.dp, Color(0xFFFF1744))
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.5.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(5.dp)
                                                    .clip(CircleShape)
                                                    .background(Color(0xFFFF1744))
                                            )
                                            Spacer(modifier = Modifier.width(3.dp))
                                            Text(
                                                text = "LIVE",
                                                color = Color.White,
                                                fontSize = 8.5.sp,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Surface(
                            color = Color(0xFFFF1744).copy(alpha = 0.25f),
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(0.8.dp, Color(0xFFFF1744).copy(alpha = 0.8f))
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.5.dp)
                            ) {
                                Text("🔞 18+", color = Color(0xFFFF5252), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    // Top-Right: Share, Viewers, PK Battle, Settings, Power (Exact Audio Room Layout & Spacing - Zero Touching)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.padding(end = 2.dp)
                    ) {
                        // 0. Share / Invite Friends Button (Exact Audio Room Top Bar Position)
                        IconButton(
                            onClick = { showShareInviteDialog = true },
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = "Share",
                                tint = BrandGold,
                                modifier = Modifier.size(15.dp)
                            )
                        }

                        // 1. Viewer Count Badge (Tap opens list)
                        Surface(
                            color = Color.Black.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                            modifier = Modifier.clickable { showAllViewersDialog = true }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Visibility,
                                    contentDescription = "Live Viewers",
                                    tint = Color.LightGray,
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = "${activeMembers.size.coerceAtLeast(1)}",
                                    color = Color.White,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        if (isUserHost) {
                            // 2. Host PK Battle Button (Exact Audio Room 30.dp Dark Circle + Red/Gold Border)
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(if (room.isPkActive) Color(0xFFFF1744) else BrandCard.copy(alpha = 0.85f))
                                    .border(1.dp, if (room.isPkActive) BrandGold else Color(0xFFFF5252).copy(alpha = 0.8f), CircleShape)
                                    .clickable {
                                        if (room.isPkActive) endPkBattle() else startPkBattle()
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (room.isPkActive) "🔥" else "⚔️",
                                    fontSize = 13.sp
                                )
                            }

                            // 3. Host 3-Dots Settings Menu
                            IconButton(
                                onClick = { showRoomSettingsDialog = true },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.MoreVert,
                                    contentDescription = "Host Settings",
                                    tint = Color.White,
                                    modifier = Modifier.size(19.dp)
                                )
                            }

                            // 4. Host Power Exit Button (Confirms Live End)
                            IconButton(
                                onClick = { showExitOrKeepDialog = true },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PowerSettingsNew,
                                    contentDescription = "End Live Stream",
                                    tint = Color(0xFFFF5252),
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        } else {
                            // VIEWER CONTROLS:
                            // A. Viewer 3-Dots Options (Leave Stage if on stage, Report, Share, Info)
                            IconButton(
                                onClick = { showRoomSettingsDialog = true },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.MoreVert,
                                    contentDescription = "Stream Options",
                                    tint = Color.White,
                                    modifier = Modifier.size(19.dp)
                                )
                            }

                            // B. Clean Leave Stream Button (Close 'X')
                            IconButton(
                                onClick = {
                                    AgoraVideoManager.leaveRoom()
                                    onDismiss()
                                },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Leave Stream",
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }

                // TOP 5 TRANSPARENT VOICE MICS ROW (Directly below top header buttons)
                VideoRoomTopMicsRow(
                    seats = videoMicSeats,
                    talkingUids = talkingVoiceUids,
                    currentUserId = currentUserId,
                    onSeatClick = { seat ->
                        when {
                            isRoomAdminOrHost -> adminSelectedMicSeat = seat
                            seat.uid == currentUserId && currentUserId.isNotBlank() -> speakerSelectedMicSeat = seat
                            seat.uid.isNotBlank() -> {
                                val member = activeMembers.find { it.uid == seat.uid } ?: RoomMember(
                                    uid = seat.uid,
                                    name = seat.name,
                                    photoUrl = seat.photo
                                )
                                selectedMemberForProfile = member
                            }
                            seat.isLocked -> Toast.makeText(context, "🔒 Mic ${seat.seatIndex + 1} is locked by host.", Toast.LENGTH_SHORT).show()
                            else -> {
                                VideoMicRepository.joinSeat(
                                    db = db,
                                    roomId = room.id,
                                    seatIndex = seat.seatIndex,
                                    user = currentUser,
                                    allSeats = videoMicSeats,
                                    agoraUid = localAgoraUid
                                )
                            }
                        }
                    }
                )
            }

            // -------------------------------------------------------------
            // LAYER 3: LIVE COMMENT STREAM & FLOATING EMOJIS (Bottom-Left)
            // -------------------------------------------------------------
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth(0.78f)
                    .padding(start = 12.dp, bottom = 68.dp)
            ) {
                LazyColumn(
                    state = commentsListState,
                    modifier = Modifier
                        .heightIn(max = 180.dp)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(
                        liveComments.filter { c ->
                            val key = c.id.ifBlank { "${c.userId}_${c.timestamp}" }
                            key !in pendingRevealLevelUpIds
                        }
                    ) { comment ->
                        if (RoomLevelUpEngine.isLevelUpSystemComment(comment)) {
                            RoomLevelUpSystemCommentCard(
                                comment = comment,
                                onClick = {
                                    val member = activeMembers.find { it.uid == comment.userId } ?: RoomMember(
                                        uid = comment.userId,
                                        name = comment.userName,
                                        photoUrl = comment.userPhoto,
                                        tier = comment.tier
                                    )
                                    selectedMemberForProfile = member
                                },
                                modifier = Modifier.padding(vertical = 2.dp)
                            )
                            return@items
                        }
                        val commenterProfile = (if (comment.userId == currentUser.uid) currentUser else null)
                            ?: allProfiles.find { it.uid == comment.userId || it.name.equals(comment.userName, true) }
                        val isCommenterHost = comment.userId == room.hostId || (room.hostName.isNotBlank() && comment.userName.equals(room.hostName, true))
                        val isCommenterAdmin = room.adminUserIds.contains(comment.userId) || commenterProfile?.isAdmin == true

                        val commenterLevel = commenterProfile?.getEffectiveWealthLevel()
                            ?: if (comment.userId == currentUser.uid) currentUser.getEffectiveWealthLevel()
                            else if (comment.userName.contains("Yasmin", true) || comment.userName.contains("Warsi", true)) 35
                            else if (comment.userName.contains("Devil", true)) 70
                            else if (comment.tier.contains("VIP", true)) 31
                            else if (comment.tier.contains("Platinum", true)) 20
                            else 17

                        val commenterCharm = commenterProfile?.getEffectiveCharmLevel()
                            ?: if (comment.userId == currentUser.uid) currentUser.getEffectiveCharmLevel()
                            else if (commenterLevel >= 70) 70
                            else if (commenterLevel >= 35) 35
                            else 15

                        val commenterPkLevel = commenterProfile?.getEffectivePkLevel()
                            ?: if (comment.userId == currentUser.uid) currentUser.getEffectivePkLevel()
                            else 1

                        val commenterMedal = (commenterProfile?.followerCount?.takeIf { it > 0 })
                            ?: if (comment.userId == currentUser.uid && currentUser.followerCount > 0) currentUser.followerCount
                            else if (commenterLevel >= 70) 99
                            else if (commenterLevel >= 35) 28
                            else 11

                        val avatarUrl = comment.userPhoto.ifEmpty { commenterProfile?.photo ?: "" }
                            .ifEmpty { "https://images.unsplash.com/photo-1534528741775-53994a69daeb" }

                        val isCommentFounder = comment.isFounder || commenterProfile?.isFounder() == true || (comment.userId == currentUser.uid && currentUser.isFounder())
                        val commentVipLevel = if (comment.vipLevel > 0) comment.vipLevel else (commenterProfile?.getVipLevel() ?: if (comment.userId == currentUser.uid) currentUser.getVipLevel() else 0)
                        val isEntranceMessage = comment.message.contains("entered the room") || comment.message.startsWith("✨ Welcome") || comment.message.contains("to the room!")

                        if (isEntranceMessage) {
                            VipRoomChatBarEntry(
                                userName = comment.userName,
                                avatarUrl = avatarUrl,
                                vipLevel = commentVipLevel,
                                isFounder = isCommentFounder,
                                actionText = comment.message,
                                modifier = Modifier.padding(vertical = 2.dp)
                            )
                        } else {
                            val commenterAvatarFrame = commenterProfile?.activeFrame?.ifEmpty {
                                if (isCommentFounder) "frame_livetogather_founder" else ""
                            } ?: if (isCommentFounder) "frame_livetogather_founder" else ""

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        val member = activeMembers.find { it.uid == comment.userId } ?: RoomMember(
                                            uid = comment.userId,
                                            name = comment.userName,
                                            photoUrl = avatarUrl,
                                            tier = comment.tier
                                        )
                                        selectedMemberForProfile = member
                                    }
                                    .padding(vertical = 2.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                // 1. User Avatar (Clean circular photo on left)
                                AsyncImage(
                                    model = avatarUrl.ifEmpty { "https://images.unsplash.com/photo-1534528741775-53994a69daeb" },
                                    contentDescription = "User Avatar",
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .border(1.dp, Color(0x33FFFFFF), CircleShape),
                                    contentScale = ContentScale.Crop
                                )
                                Spacer(modifier = Modifier.width(7.dp))

                                Column(
                                    verticalArrangement = Arrangement.spacedBy(3.dp),
                                    modifier = Modifier.weight(1f, fill = false)
                                ) {
                                    // Line 1: User Display Name & Host/Admin Badge
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Text(
                                            text = comment.userName,
                                            color = if (comment.tier == "VIP") BrandGold else Color.White,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (isCommenterHost) {
                                            Box(
                                                modifier = Modifier
                                                    .size(16.dp)
                                                    .clip(RoundedCornerShape(4.dp))
                                                    .background(
                                                        Brush.linearGradient(
                                                            listOf(Color(0xFFFF9800), Color(0xFFFFB74D))
                                                        )
                                                    ),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Home,
                                                    contentDescription = "Host",
                                                    tint = Color.White,
                                                    modifier = Modifier.size(11.dp)
                                                )
                                            }
                                        } else if (isCommenterAdmin) {
                                            Box(
                                                modifier = Modifier
                                                    .size(16.dp)
                                                    .clip(RoundedCornerShape(4.dp))
                                                    .background(
                                                        Brush.linearGradient(
                                                            listOf(Color(0xFF1E88E5), Color(0xFF42A5F5))
                                                        )
                                                    ),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Shield,
                                                    contentDescription = "Admin",
                                                    tint = Color.White,
                                                    modifier = Modifier.size(11.dp)
                                                )
                                            }
                                        }
                                    }                                    // Line 2: Ornate Luxury Chat Bubble Container
                                    val commentFrameId = comment.chatFrameId.ifEmpty { commenterProfile?.activeChatFrame ?: "" }
                                    val vipChatFrameItem = getVipChatFrame(commentFrameId, commentVipLevel, isCommentFounder)

                                    if (vipChatFrameItem != null) {
                                        VipStyledChatBubble(
                                            messageText = comment.message,
                                            isMe = comment.userId == currentUser.uid,
                                            chatFrameId = commentFrameId,
                                            vipLevel = commentVipLevel,
                                            isFounder = isCommentFounder && !vipChatFrameItem.id.startsWith("chat_frame_"),
                                            avatarUrl = comment.userPhoto
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(Color.Black.copy(alpha = 0.55f))
                                                .border(0.5.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(10.dp))
                                                .padding(horizontal = 10.dp, vertical = 5.dp)
                                        ) {
                                            Text(
                                                text = comment.message,
                                                color = Color.White,
                                                fontSize = 12.sp,
                                                lineHeight = 16.sp
                                            )
                                        }
                                    }


                                    // Line 3: 3D Badges Row (All badges placed strictly UNDER the chat frame)
                                    UserChatBadgesRow(
                                        userProfile = commenterProfile,
                                        level = commenterLevel,
                                        charm = commenterCharm,
                                        pkLevel = commenterPkLevel,
                                        medal = commenterMedal,
                                        isFounder = isCommentFounder,
                                        isCeo = commenterProfile?.isCeo() == true,
                                        vipLevel = commentVipLevel
                                    )


                                }
                            }
                        }
                    }
                }
            }

            // RIGHT-SIDE COLLAPSIBLE FLOATING ACTION DOCK (Matches Audio Room Structure: Family Level, Store Bag, 3D Games, Gift Box)
            if (!inRoomInboxPopupText.isNullOrBlank()) {
                InRoomInboxAlertPopup(
                    messageText = inRoomInboxPopupText!!,
                    unreadCount = inRoomUnreadInboxCount.coerceAtLeast(1),
                    onOpenInbox = {
                        inRoomInboxPopupText = null
                        showInRoomInboxDialog = true
                    },
                    onDismiss = { inRoomInboxPopupText = null },
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .navigationBarsPadding()
                        .padding(end = 56.dp, bottom = 78.dp)
                        .zIndex(45f)
                )
            }

            if (activeInRoomGame == null) {
                var isRightActionDockCollapsed by remember { mutableStateOf(false) }
                val rightDockScrollState = rememberScrollState()

                Column(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .navigationBarsPadding()
                        .padding(end = 10.dp, bottom = 86.dp)
                        .zIndex(25f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (!isRightActionDockCollapsed) {
                        Surface(
                            shape = CircleShape,
                            color = Color(0xD9111827),
                            border = BorderStroke(1.dp, Color(0x9994A3B8)),
                            shadowElevation = 4.dp,
                            modifier = Modifier
                                .size(28.dp)
                                .clickable { isRightActionDockCollapsed = true }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.KeyboardArrowDown,
                                    contentDescription = "Hide Action Buttons",
                                    tint = Color(0xFFE2E8F0),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                    }

                    AnimatedVisibility(
                        visible = !isRightActionDockCollapsed,
                        enter = slideInVertically(initialOffsetY = { it }) + expandVertically(expandFrom = Alignment.Bottom) + fadeIn(),
                        exit = slideOutVertically(targetOffsetY = { it }) + shrinkVertically(shrinkTowards = Alignment.Bottom) + fadeOut()
                    ) {
                        Column(
                            modifier = Modifier
                                .heightIn(max = 320.dp)
                                .verticalScroll(rightDockScrollState),
                            verticalArrangement = Arrangement.spacedBy(9.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            // 0. FLOATING 4-SQUARE ROOMS HUB BUTTON (Exact Audio Room Match)
                            FloatingFourSquareRoomHubButton(
                                isCinemaActive = false,
                                isFamilyRoomActive = room.isFamilyRoom,
                                isVideoRoomActive = true,
                                onClick = { showRoomSettingsDialog = true }
                            )

                            // 0B. FLIP CAMERA BUTTON (Host / Co-Host — keeps Top Bar identical to Audio Room)
                            if (isUserHost || isUserCoHost) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF1E293B).copy(alpha = 0.9f))
                                        .border(1.2.dp, BrandGold.copy(alpha = 0.8f), CircleShape)
                                        .clickable { AgoraVideoManager.switchCamera() },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.FlipCameraAndroid,
                                        contentDescription = "Switch Camera",
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }

                            // 0C. MUSIC SELECTOR BUTTON (Moved up into Dock so it never overlaps Gift Box)
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.sweepGradient(
                                            listOf(
                                                Color(0xFF8E24AA),
                                                Color(0xFFFF4081),
                                                BrandGold,
                                                Color(0xFF8E24AA)
                                            )
                                        )
                                    )
                                    .border(1.2.dp, BrandGold, CircleShape)
                                    .clickable {
                                        if (!isUserHost && !currentUser.isOfficialAdmin()) {
                                            Toast.makeText(context, "Only room host or admin can select music 🎵", Toast.LENGTH_SHORT).show()
                                        } else {
                                            showTrackSelectorDialog = true
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text("🎵", fontSize = 19.sp)
                            }

                            if (room.isFamilyRoom) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF4C1D95).copy(alpha = 0.92f))
                                        .border(1.2.dp, Color(0xFFF59E0B), CircleShape)
                                        .clickable { showFamilyLevelDialog = true },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("🏆", fontSize = 18.sp)
                                }
                            }

                            // 1. LUXURY STORE / BAG BUTTON (Intimacy Gifts, Frames, Rings)
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF7E22CE).copy(alpha = 0.88f))
                                    .border(1.2.dp, BrandGold, CircleShape)
                                    .clickable { showLuxuryStoreDialog = true },
                                contentAlignment = Alignment.Center
                            ) {
                                Text("🛍️", fontSize = 18.sp)
                            }

                            // 2. IN-ROOM 3D GAME CLUB LAUNCHER BUTTON
                            Animated3DGameLauncherButton(
                                onClick = { showInRoomGameLauncher = true }
                            )

                            // 3. GIFT STORE BUTTON
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.sweepGradient(
                                            listOf(
                                                Color(0xFFFF1744),
                                                Color(0xFFFFB300),
                                                Color(0xFFFF4081),
                                                Color(0xFFFF1744)
                                            )
                                        )
                                    )
                                    .border(1.2.dp, BrandGold, CircleShape)
                                    .clickable { showGiftStoreDialog = true },
                                contentAlignment = Alignment.Center
                            ) {
                                Text("🎁", fontSize = 19.sp)
                            }
                        }
                    }

                    if (isRightActionDockCollapsed) {
                        Surface(
                            shape = CircleShape,
                            color = Color(0xE6111827),
                            border = BorderStroke(1.2.dp, BrandGold.copy(alpha = 0.8f)),
                            shadowElevation = 6.dp,
                            modifier = Modifier
                                .size(34.dp)
                                .clickable { isRightActionDockCollapsed = false }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.KeyboardArrowUp,
                                    contentDescription = "Show Action Buttons",
                                    tint = BrandGold,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }
            }

            // -------------------------------------------------------------
            // LAYER 4: BOTTOM ACTION TOOLBAR (Exact Audio Room 5-Button Layout: Comment, Mic/Request, Volume, Inbox, Emoji)
            // -------------------------------------------------------------
            Surface(
                color = Color.Black.copy(alpha = 0.75f),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // 1. Comment Button with "Comment" label
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.clickable {
                            val isInsufficientBalanceViewer = !userHasRecharged && !currentUser.hasRecharged
                                && userRechargeCount == 0 && currentUser.rechargeCount == 0
                                && userDiamonds <= 0L && currentUser.diamonds <= 0L
                                && currentUser.getVipLevel() == 0 && !currentUser.isVipOrPlatinum()
                                && !currentUser.isFounder() && !currentUser.isCeo() && !currentUser.isStaffMember()
                                && room.hostId != currentUser.uid && room.hostUid != currentUser.uid
                            if (isInsufficientBalanceViewer) {
                                Toast.makeText(context, "💎 Insufficient balance! Recharge to unlock video chat.", Toast.LENGTH_LONG).show()
                                showGiftStoreDialog = true
                            } else {
                                showCommentInputDialog = true
                            }
                        }
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.55f))
                                .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.ChatBubbleOutline,
                                contentDescription = "Comment",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text("Comment", color = Color.White.copy(alpha = 0.9f), fontSize = 9.sp, fontWeight = FontWeight.SemiBold)
                    }

                    // 2. Stage Mic / Request Button
                    if (isUserHost || isUserCoHost) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(if (isMuted) Color(0xFF281518) else Color.Black.copy(alpha = 0.55f))
                                .border(1.dp, if (isMuted) Color(0xFFFF5252).copy(alpha = 0.85f) else Color.White.copy(alpha = 0.25f), CircleShape)
                                .clickable {
                                    isMuted = !isMuted
                                    AgoraVideoManager.setMuted(isMuted)
                                    Toast.makeText(context, if (isMuted) "Microphone Muted 🔇" else "Microphone Live 🎙️", Toast.LENGTH_SHORT).show()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isMuted) Icons.Default.MicOff else Icons.Default.Mic,
                                contentDescription = "Mic",
                                tint = if (isMuted) Color(0xFFFF8A80) else Color.White,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    } else {
                        // Audience Viewer: "✋ Request Stage" Button
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(Color(0xFF00E5FF), Color(0xFF2979FF))))
                                .border(1.dp, Color(0xFF00E5FF), CircleShape)
                                .clickable {
                                    db.collection("rooms").document(room.id)
                                        .collection("stage_requests").document(currentUserId)
                                        .set(
                                            mapOf(
                                                "uid" to currentUserId,
                                                "name" to currentUser.name,
                                                "photo" to currentUser.photo,
                                                "status" to "pending",
                                                "timestamp" to System.currentTimeMillis()
                                            )
                                        )
                                    Toast.makeText(context, "✋ Request to join stage sent to Host!", Toast.LENGTH_SHORT).show()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text("✋", fontSize = 16.sp)
                        }
                    }

                    // 3. Audio Speaker / Volume Button with "Volume" label
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.clickable {
                            isSpeakerOn = !isSpeakerOn
                            Toast.makeText(context, if (isSpeakerOn) "Speaker Output 🔊" else "Earpiece Output 🔇", Toast.LENGTH_SHORT).show()
                        }
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(if (!isSpeakerOn) Color(0xFF251A1D) else Color.Black.copy(alpha = 0.55f))
                                .border(1.dp, if (!isSpeakerOn) Color.Red.copy(alpha = 0.8f) else Color.White.copy(alpha = 0.25f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isSpeakerOn) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                                contentDescription = "Volume",
                                tint = if (isSpeakerOn) BrandCyan else Color(0xFFFF8A80),
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text("Volume", color = if (!isSpeakerOn) Color(0xFFFF8A80) else Color.White.copy(alpha = 0.9f), fontSize = 9.sp, fontWeight = FontWeight.SemiBold)
                    }

                    // 4. Stylish Inbox Button with "Inbox" label & Real-Time Unread Badge
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.clickable {
                            inRoomInboxPopupText = null
                            showInRoomInboxDialog = true
                        }
                    ) {
                        Box(modifier = Modifier.size(38.dp)) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                                    .background(Brush.linearGradient(listOf(Color(0xFF6D28D9), Color(0xFFEC4899))))
                                    .border(1.2.dp, BrandGold, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Inbox", tint = Color.White, modifier = Modifier.size(17.dp))
                            }
                            if (inRoomUnreadInboxCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFFFF1744))
                                        .border(1.dp, Color.White, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (inRoomUnreadInboxCount > 9) "9+" else "$inRoomUnreadInboxCount",
                                        color = Color.White,
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.Black
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text("Inbox", color = BrandGold, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    }

                    // 5. Live Emoji Reaction Button with "Emoji" label (Available for BOTH Host & Viewer - Exact Audio Room Match)
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.clickable { showEmojiTray = !showEmojiTray }
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(if (showEmojiTray) BrandGold.copy(alpha = 0.35f) else Color.Black.copy(alpha = 0.55f))
                                .border(1.dp, if (showEmojiTray) BrandGold else Color.White.copy(alpha = 0.25f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("😊", fontSize = 17.sp)
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text("Emoji", color = if (showEmojiTray) BrandGold else Color.White.copy(alpha = 0.9f), fontSize = 9.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            // -------------------------------------------------------------
            // LAYER 4B: ROUND FLOATABLE DRAGGABLE MUSIC EQUALIZER PIP
            // -------------------------------------------------------------
            if (room.isPlaying || room.nowPlayingUrl.isNotBlank() || AudioPlayerManager.isPlayingState.value) {
                FloatingMusicEqualizerPlayer(
                    room = room,
                    isPlaying = AudioPlayerManager.isPlayingState.value,
                    trackTitle = AudioPlayerManager.currentTrackTitleState.value.ifEmpty { room.nowPlayingTitle },
                    trackArtist = room.nowPlayingArtist,
                    artworkUrl = AudioPlayerManager.currentTrackArtworkUrlState.value.ifEmpty { room.nowPlayingArtworkUrl },
                    isHostOrAdmin = isUserHost || currentUser.isOfficialAdmin(),
                    onTogglePlay = {
                        if (!isUserHost && !currentUser.isOfficialAdmin()) {
                            Toast.makeText(context, "Only room host or admin can control music 🎵", Toast.LENGTH_SHORT).show()
                        } else {
                            val willPlay = !AudioPlayerManager.isPlayingState.value
                            val now = System.currentTimeMillis()
                            val curPos = AudioPlayerManager.currentPositionMsState.value
                            val trackStarted = if (willPlay) (now - curPos) else 0L
                            if (willPlay) {
                                if (AudioPlayerManager.currentTrackUrlState.value.isNotBlank()) {
                                    AudioPlayerManager.resume(context)
                                } else {
                                    val defaultUrl = room.nowPlayingUrl.ifEmpty { CURATED_HANGOUT_TRACKS[0].url }
                                    val defaultTitle = room.nowPlayingTitle.ifEmpty { CURATED_HANGOUT_TRACKS[0].title }
                                    val defaultArt = room.nowPlayingArtworkUrl.ifEmpty { CURATED_HANGOUT_TRACKS[0].artworkUrl }
                                    AudioPlayerManager.play(context, defaultUrl, defaultTitle, defaultArt, initialSeekMs = curPos)
                                }
                            } else {
                                AudioPlayerManager.pause()
                            }
                            room = room.copy(isPlaying = willPlay, trackStartedAt = trackStarted, playbackPosition = curPos.toLong())
                            db.collection("rooms").document(room.id).set(
                                mapOf(
                                    "isPlaying" to willPlay,
                                    "trackStartedAt" to trackStarted,
                                    "playbackPosition" to curPos.toLong(),
                                    "nowPlayingTitle" to AudioPlayerManager.currentTrackTitleState.value.ifEmpty { room.nowPlayingTitle },
                                    "nowPlayingArtist" to room.nowPlayingArtist,
                                    "nowPlayingUrl" to AudioPlayerManager.currentTrackUrlState.value.ifEmpty { room.nowPlayingUrl },
                                    "nowPlayingArtworkUrl" to AudioPlayerManager.currentTrackArtworkUrlState.value.ifEmpty { room.nowPlayingArtworkUrl }
                                ),
                                SetOptions.merge()
                            )
                        }
                    },
                    onOpenSearch = {
                        if (!isUserHost && !currentUser.isOfficialAdmin()) {
                            Toast.makeText(context, "Only room host or admin can select music 🎵", Toast.LENGTH_SHORT).show()
                        } else {
                            showTrackSelectorDialog = true
                        }
                    },
                    onStopMusic = {
                        if (!isUserHost && !currentUser.isOfficialAdmin()) {
                            Toast.makeText(context, "Only room host or admin can stop music 🛑", Toast.LENGTH_SHORT).show()
                        } else {
                            AudioPlayerManager.stop()
                            room = room.copy(isPlaying = false, nowPlayingUrl = "", nowPlayingTitle = "")
                            db.collection("rooms").document(room.id).set(
                                mapOf(
                                    "isPlaying" to false,
                                    "nowPlayingUrl" to "",
                                    "nowPlayingTitle" to "",
                                    "trackStartedAt" to 0L,
                                    "playbackPosition" to 0L
                                ),
                                SetOptions.merge()
                            )
                        }
                    }
                )
            }

            // -------------------------------------------------------------
            // LAYER 5: FLOATING FLYING EMOJIS OVERLAY
            // -------------------------------------------------------------
            floatingEmojis.toList().forEach { item ->
                key(item.second) {
                    FloatingReactionEmoji(
                        emoji = item.first,
                        onFinished = { floatingEmojis.remove(item) }
                    )
                }
            }

            // -------------------------------------------------------------
            // LAYER 5B: LUXURY 2.8s IN-ROOM LEVEL-UP CELEBRATION POPUP OVERLAY
            // -------------------------------------------------------------
            levelUpEventQueue.firstOrNull()?.let { levelUpEvent ->
                RoomLevelUpCelebrationPopup(
                    event = levelUpEvent,
                    isCurrentUser = levelUpEvent.userId == currentUser.uid,
                    onFinished = {
                        pendingRevealLevelUpIds.remove(levelUpEvent.id)
                        levelUpEventQueue.removeAll { it.id == levelUpEvent.id }
                        val visibleCount = liveComments.count { c ->
                            val k = c.id.ifBlank { "${c.userId}_${c.timestamp}" }
                            k !in pendingRevealLevelUpIds
                        }
                        if (visibleCount > 0) {
                            coroutineScope.launch {
                                commentsListState.animateScrollToItem(visibleCount - 1)
                            }
                        }
                    },
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 92.dp)
                )
            }

            // LAYER 6: FULL-SCREEN 3D GIFT ANIMATION OVERLAY
            // -------------------------------------------------------------
            activeGiftEvent?.let { giftEvent ->
                FullScreenGiftAnimationOverlay(
                    giftEvent = giftEvent,
                    onDismiss = { activeGiftEvent = null },
                    isVideoRoom = true
                )
            }

            // -------------------------------------------------------------
            // LAYER 7: EMOJI TRAY POPUP
            // -------------------------------------------------------------
            AnimatedVisibility(
                visible = showEmojiTray,
                enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 66.dp)
            ) {
                Surface(
                    color = Color.Black.copy(alpha = 0.88f),
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.dp, BrandGold.copy(alpha = 0.5f)),
                    modifier = Modifier.padding(horizontal = 16.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val reactionList = listOf("❤️", "🔥", "👑", "🚀", "💎", "⚔️", "👍", "🎉")
                        reactionList.forEach { emo ->
                            Text(
                                text = emo,
                                fontSize = 22.sp,
                                modifier = Modifier
                                    .clickable {
                                        floatingEmojis.add(emo to System.currentTimeMillis())
                                        sendComment(emo)
                                    }
                            )
                        }

                        // Clear All Flying Emojis
                        Surface(
                            color = Color(0xFFFF1744).copy(alpha = 0.25f),
                            shape = CircleShape,
                            border = BorderStroke(1.dp, Color(0xFFFF1744).copy(alpha = 0.6f)),
                            modifier = Modifier
                                .size(28.dp)
                                .clickable {
                                    floatingEmojis.clear()
                                    Toast.makeText(context, "Cleared reaction emojis 🧹", Toast.LENGTH_SHORT).show()
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text("❌", fontSize = 12.sp)
                            }
                        }
                    }
                }
            }

            // -------------------------------------------------------------
            // LAYER 8: HOST INCOMING STAGE JOIN REQUESTS BANNER
            // -------------------------------------------------------------
            if (isUserHost && pendingStageRequests.isNotEmpty()) {
                val firstReq = pendingStageRequests.first()
                val reqUid = firstReq["uid"] as? String ?: ""
                val reqName = firstReq["name"] as? String ?: "A viewer"
                val reqPhoto = firstReq["photo"] as? String ?: ""

                Surface(
                    color = Color(0xFF1A1A2E).copy(alpha = 0.95f),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.2.dp, BrandGold),
                    shadowElevation = 8.dp,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 110.dp, start = 16.dp, end = 16.dp)
                        .fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AsyncImage(
                            model = reqPhoto.ifBlank { "https://images.unsplash.com/photo-1534528741775-53994a69daeb" },
                            contentDescription = null,
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .border(1.5.dp, BrandGold, CircleShape),
                            contentScale = ContentScale.Crop
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "✋ $reqName",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                            Text(
                                text = "Wants to join the video stage",
                                color = Color.LightGray,
                                fontSize = 11.sp
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        // Decline Button
                        IconButton(
                            onClick = {
                                db.collection("rooms").document(room.id)
                                    .collection("stage_requests").document(reqUid).delete()
                                pendingStageRequests.removeAll { (it["uid"] as? String) == reqUid }
                            },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Text("❌", fontSize = 14.sp)
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        // Accept Button
                        Button(
                            onClick = {
                                db.collection("rooms").document(room.id)
                                    .collection("members").document(reqUid).update("role", "co_host")
                                db.collection("rooms").document(room.id)
                                    .collection("stage_requests").document(reqUid).delete()
                                pendingStageRequests.removeAll { (it["uid"] as? String) == reqUid }
                                Toast.makeText(context, "Accepted $reqName to video stage! 📹", Toast.LENGTH_SHORT).show()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E676)),
                            shape = RoundedCornerShape(20.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text("Accept", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                }
            }

            // -------------------------------------------------------------
            // MODALS & DIALOGS
            // -------------------------------------------------------------
            if (showSafetyWarningDialog) {
                androidx.compose.ui.window.Dialog(
                    onDismissRequest = {
                        showSafetyWarningDialog = false
                        onDismiss()
                    },
                    properties = androidx.compose.ui.window.DialogProperties(dismissOnBackPress = true, dismissOnClickOutside = false)
                ) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = Color(0xFF130924),
                        border = BorderStroke(1.5.dp, Color(0xFFFF5252))
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("🛡️", fontSize = 36.sp)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "LiveTogather Safety & Content Policy",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Before starting video streaming, you must agree to the community safety rules:\n\n" +
                                       "• 🔞 18+ STRICT POLICY: Broadcasters must be at least 18 years old.\n" +
                                       "• 🚫 ZERO TOLERANCE: Nudity, pornography, sexually explicit gestures, or vulgar behavior are strictly prohibited and will result in instant permanent device ban.\n" +
                                       "• ⚠️ HARASSMENT: Hate speech, violence, or bullying is never tolerated.",
                                color = Color(0xFFE2E8F0),
                                fontSize = 12.sp,
                                lineHeight = 16.sp
                            )
                            Spacer(modifier = Modifier.height(18.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        showSafetyWarningDialog = false
                                        onDismiss()
                                    },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, Color.Gray)
                                ) {
                                    Text("Decline", color = Color.Gray, fontSize = 12.sp)
                                }
                                Button(
                                    onClick = {
                                        showSafetyWarningDialog = false
                                    },
                                    modifier = Modifier.weight(1f),
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E676)),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text("Agree & Go Live", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }

            if (showExitOrKeepDialog) {
                RoomExitOptionsDialog(
                    roomTitle = room.title,
                    isHost = isUserHost,
                    onDismiss = { showExitOrKeepDialog = false },
                    onKeep = {
                        showExitOrKeepDialog = false
                        onMinimize()
                    },
                    onExit = {
                        showExitOrKeepDialog = false
                        executeExit()
                    }
                )
            }

            if (showCommentInputDialog) {
                val focusRequester = remember { FocusRequester() }
                val keyboardController = LocalSoftwareKeyboardController.current
                val focusManager = LocalFocusManager.current

                LaunchedEffect(Unit) {
                    delay(120)
                    focusRequester.requestFocus()
                    keyboardController?.show()
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.5f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            showCommentInputDialog = false
                            keyboardController?.hide()
                        }
                        .imePadding()
                ) {
                        Surface(
                            color = BrandCard,
                            shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
                            border = BorderStroke(1.dp, BrandBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .align(Alignment.BottomCenter)
                                .imePadding()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                BasicTextField(
                                    value = commentInputText,
                                    onValueChange = { commentInputText = it },
                                    modifier = Modifier
                                        .weight(1f)
                                        .focusRequester(focusRequester)
                                        .background(BrandDark, RoundedCornerShape(20.dp))
                                        .border(1.dp, BrandBorder, RoundedCornerShape(20.dp))
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    textStyle = TextStyle(color = Color.White, fontSize = 13.sp),
                                    cursorBrush = SolidColor(BrandCoral),
                                    keyboardOptions = KeyboardOptions(
                                        capitalization = KeyboardCapitalization.Sentences,
                                        imeAction = ImeAction.Send
                                    ),
                                    keyboardActions = KeyboardActions(
                                        onSend = {
                                            if (commentInputText.isNotBlank()) {
                                                sendComment(commentInputText)
                                                commentInputText = ""
                                                showCommentInputDialog = false
                                                keyboardController?.hide()
                                            }
                                        }
                                    )
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                IconButton(
                                    onClick = {
                                        if (commentInputText.isNotBlank()) {
                                            sendComment(commentInputText)
                                            commentInputText = ""
                                            showCommentInputDialog = false
                                            keyboardController?.hide()
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Send,
                                        contentDescription = "Send",
                                        tint = BrandCoral
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (showInRoomInboxDialog) {
                SyncedBrightInRoomInboxDialog(
                    currentUser = currentUser,
                    allProfiles = allProfiles,
                    activeMembers = activeMembers,
                    db = db,
                    onDismiss = { showInRoomInboxDialog = false }
                )
            }

            if (showShareInviteDialog) {
                InviteFollowersDialog(
                    currentUser = currentUser,
                    room = room,
                    db = db,
                    onDismiss = { showShareInviteDialog = false }
                )
            }

            if (showFamilyLevelDialog) {
                FamilyLevelCenterDialog(
                    room = room,
                    currentUser = currentUser,
                    db = db,
                    onDismiss = { showFamilyLevelDialog = false }
                )
            }

            if (showInRoomGameLauncher) {
                InRoomGameLauncherDialog(
                    roomId = room.id,
                    onDismiss = { showInRoomGameLauncher = false },
                    onGameSelected = { gameType ->
                        showInRoomGameLauncher = false
                        RoomLevelUpEngine.addRoomActivityXp(
                            db = db,
                            roomId = room.id,
                            category = room.category,
                            xpDelta = 50L
                        )
                        if (room.isFamilyRoom && currentUser.uid.isNotBlank()) {
                            val famAction = when (gameType) {
                                "truth_dare" -> "truth_dare"
                                "draw_guess" -> "draw_guess"
                                else -> "truth_dare"
                            }
                            FamilyLevelEngine.recordFamilyActionXp(
                                db = db,
                                roomId = room.id,
                                uid = currentUser.uid,
                                name = currentUser.name.ifBlank { "Member" },
                                photoUrl = currentUser.photo,
                                actionKey = famAction,
                                xpDelta = 90L
                            )
                        }
                        activeInRoomGame = launchInRoomGame(
                            roomId = room.id,
                            gameType = gameType,
                            currentUser = currentUser,
                            db = db,
                            allProfiles = allProfiles
                        )
                    },
                    onCarromSelected = { maxPlayers, betDiamonds ->
                        showInRoomGameLauncher = false
                        RoomLevelUpEngine.addRoomActivityXp(
                            db = db,
                            roomId = room.id,
                            category = room.category,
                            xpDelta = (betDiamonds.toLong().coerceAtLeast(10L) * 2L)
                        )
                        activeInRoomGame = launchInRoomGame(
                            roomId = room.id,
                            gameType = "carrom",
                            currentUser = currentUser,
                            db = db,
                            maxPlayers = maxPlayers,
                            betDiamonds = betDiamonds,
                            allProfiles = allProfiles
                        )
                    }
                )
            }

            if (activeInRoomGame != null) {
                InRoomGameArenaOverlay(
                    roomId = room.id,
                    gameState = activeInRoomGame!!,
                    currentUser = currentUser,
                    isHost = isUserHost,
                    isAdmin = false,
                    allProfiles = allProfiles,
                    liveComments = liveComments,
                    db = db,
                    onClose = { activeInRoomGame = null }
                )
            }

            if (showRingLevelGatePopup) {
                AlertDialog(
                    onDismissRequest = { showRingLevelGatePopup = false },
                    containerColor = BrandCard,
                    title = {
                        Text(
                            "💍 Intimacy Ring Locked (Lv. 30 Required)",
                            color = BrandGold,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 16.sp
                        )
                    },
                    text = {
                        Text(
                            "Sending an Intimacy / Proposal Ring requires Wealth Level 30 or higher.\n\nYour current level: Lv. ${currentUser.getEffectiveWealthLevel()}\nRequired level: Lv. 30",
                            color = Color.White,
                            fontSize = 13.sp
                        )
                    },
                    confirmButton = {
                        Button(
                            onClick = { showRingLevelGatePopup = false },
                            colors = ButtonDefaults.buttonColors(containerColor = BrandCoral)
                        ) {
                            Text("Got It", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                )
            }

            if (showGuestLimitExpiredDialog) {
                RoomRechargePaywallModal(
                    title = "2-Minute Free Video Preview Ended",
                    description = "You have used your 2-minute free video stream preview. Recharge ₹59 or maintain a diamond balance to continue watching and chatting.",
                    onDismiss = {
                        showGuestLimitExpiredDialog = false
                        AgoraVideoManager.setRemoteStreamsBlocked(false)
                        onDismiss()
                    },
                    onRecharge = {
                        showGuestLimitExpiredDialog = false
                        showGiftStoreDialog = true
                    }
                )
            }

            if (showLuxuryStoreDialog) {
                LuxuryStoreDialog(
                    currentUser = currentUser.copy(activeFrame = activeUserFrame, ownedFrames = userOwnedFrames, diamonds = userDiamonds),
                    db = db,
                    onDismiss = { showLuxuryStoreDialog = false },
                    onProfileUpdated = { updated ->
                        activeUserFrame = updated.activeFrame
                        userOwnedFrames = updated.ownedFrames
                        userDiamonds = updated.diamonds
                    },
                    onSendIntimacyItem = { intimacyStoreItemToSend = it },
                    onOpenTopUp = {
                        showGiftStoreDialog = true
                    }
                )
            }

            intimacyStoreItemToSend?.let { item ->
                AlertDialog(
                    onDismissRequest = {
                        if (!isSendingIntimacyStoreItem) intimacyStoreItemToSend = null
                    },
                    title = { Text("Send ${item.name}", color = Color.White) },
                    text = {
                        LazyColumn(
                            modifier = Modifier.heightIn(max = 360.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val recipients = activeMembers.filter {
                                it.uid.isNotBlank() && it.uid != currentUser.uid
                            }
                            if (recipients.isEmpty()) {
                                item { Text("No other room members are available.", color = Color.LightGray) }
                            }
                            items(recipients) { recipient ->
                                OutlinedButton(
                                    onClick = {
                                        if (isSendingIntimacyStoreItem) return@OutlinedButton
                                        isSendingIntimacyStoreItem = true
                                        val requestId = UUID.randomUUID().toString()
                                        val senderRef = db.collection("users").document(currentUser.uid)
                                        val requestRef = db.collection("intimacy_requests").document(requestId)
                                        db.runTransaction { transaction ->
                                            val sender = transaction.get(senderRef)
                                            if (!sender.exists()) {
                                                throw IllegalStateException("Sender profile is unavailable.")
                                            }
                                            val balance = sender.getLong("diamonds") ?: 0L
                                            if (balance < item.diamondPrice) return@runTransaction null
                                            val newBalance = balance - item.diamondPrice
                                            transaction.update(
                                                senderRef,
                                                mapOf(
                                                    "diamonds" to newBalance,
                                                    "diamondsSpentCount" to FieldValue.increment(1),
                                                    "wealthXp" to FieldValue.increment(item.diamondPrice * 10L)
                                                )
                                            )
                                            val bondType = when {
                                                item.id.contains("bestie", true) -> "bestie"
                                                item.id.contains("soulmate", true) -> "soulmate"
                                                item.id.contains("eternal", true) -> "eternal"
                                                item.id.contains("cyber", true) -> "cyber"
                                                else -> "couple"
                                            }
                                            transaction.set(
                                                requestRef,
                                                mapOf(
                                                    "id" to requestId,
                                                    "requestType" to "mic_link",
                                                    "roomId" to room.id,
                                                    "senderUid" to currentUser.uid,
                                                    "senderName" to currentUser.name,
                                                    "senderPhoto" to currentUser.photo,
                                                    "recipientUid" to recipient.uid,
                                                    "recipientName" to recipient.name,
                                                    "recipientPhoto" to recipient.photoUrl,
                                                    "giftId" to item.id,
                                                    "giftName" to item.name,
                                                    "giftEmoji" to item.iconEmoji,
                                                    "bondType" to bondType,
                                                    "status" to "pending",
                                                    "timestamp" to System.currentTimeMillis()
                                                )
                                            )
                                            newBalance
                                        }.addOnSuccessListener { updatedBalance ->
                                            isSendingIntimacyStoreItem = false
                                            if (updatedBalance != null) {
                                                userDiamonds = updatedBalance
                                                intimacyStoreItemToSend = null
                                                Toast.makeText(
                                                    context,
                                                    "${item.name} sent to ${recipient.name} for acceptance.",
                                                    Toast.LENGTH_LONG
                                                ).show()
                                            } else {
                                                Toast.makeText(
                                                    context,
                                                    "You need ${item.diamondPrice} diamonds to send this link.",
                                                    Toast.LENGTH_LONG
                                                ).show()
                                            }
                                        }.addOnFailureListener { error ->
                                            isSendingIntimacyStoreItem = false
                                            Log.e("VideoHangoutRoom", "Failed to send intimacy item ${item.id}", error)
                                            Toast.makeText(
                                                context,
                                                "Could not send request: ${error.localizedMessage ?: "Please try again."}",
                                                Toast.LENGTH_LONG
                                            ).show()
                                        }
                                    },
                                    enabled = !isSendingIntimacyStoreItem,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("${recipient.name}  •  ${recipient.role}", color = Color.White)
                                }
                            }
                        }
                    },
                    confirmButton = {
                        TextButton(
                            onClick = { intimacyStoreItemToSend = null },
                            enabled = !isSendingIntimacyStoreItem
                        ) { Text("Cancel", color = Color.LightGray) }
                    },
                    containerColor = BrandCard,
                    shape = RoundedCornerShape(18.dp)
                )
            }

            if (pendingIntimacyRequest != null) {
                IntimacyGiftingAcceptanceDialog(
                    requestData = pendingIntimacyRequest!!,
                    currentUser = currentUser,
                    db = db,
                    onDismiss = { pendingIntimacyRequest = null }
                )
            }

            if (showGiftStoreDialog) {
                GiftStoreDialog(
                    currentDiamonds = userDiamonds,
                    activeFrame = activeUserFrame,
                    ownedFrames = userOwnedFrames,
                    currentUser = currentUser,
                    roomId = room.id,
                    fixedGiftRecipient = giftCenterRecipient,
                    onDismiss = {
                        showGiftStoreDialog = false
                        giftCenterRecipient = null
                    },
                    onDiamondsRecharged = { added ->
                        val newTotal = userDiamonds + added
                        db.collection("users").document(currentUser.uid).update("diamonds", newTotal)
                        userDiamonds = newTotal
                        Toast.makeText(context, "🎉 Recharged $added Diamonds!", Toast.LENGTH_SHORT).show()
                    },
                    onBuyFrame = { frameId, cost ->
                        if (userDiamonds >= cost) {
                            val newDiamonds = userDiamonds - cost
                            val newOwned = (userOwnedFrames + frameId).distinct()
                            db.collection("users").document(currentUser.uid).update(
                                mapOf(
                                    "diamonds" to newDiamonds,
                                    "ownedFrames" to newOwned,
                                    "activeFrame" to frameId
                                )
                            )
                            userDiamonds = newDiamonds
                            userOwnedFrames = newOwned
                            activeUserFrame = frameId
                            Toast.makeText(context, "👑 Frame Purchased & Equipped!", Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(context, "⚠️ Insufficient Diamonds!", Toast.LENGTH_SHORT).show()
                        }
                    },
                    onApplyFrame = { frameId ->
                        val target = if (activeUserFrame == frameId) "" else frameId
                        db.collection("users").document(currentUser.uid).update("activeFrame", target)
                        activeUserFrame = target
                    },
                    onSendGift = { giftItem, selectedRecipientUid, selectedRecipientName ->
                        val isRingGift = giftItem.id.contains("ring", true) || giftItem.id.contains("proposal", true)
                        if (isRingGift && currentUser.getEffectiveWealthLevel() < 30 && !currentUser.isFounder()) {
                            showRingLevelGatePopup = true
                            return@GiftStoreDialog
                        }
                        val recipientUid = selectedRecipientUid.ifBlank { room.hostUid.ifBlank { room.hostId } }
                        if (recipientUid.isBlank() || recipientUid == currentUser.uid) {
                            Toast.makeText(context, "Select a valid gift recipient.", Toast.LENGTH_SHORT).show()
                        } else {
                            // Close Gift Store Dialog IMMEDIATELY & start instant local playback (0ms delay)
                            showGiftStoreDialog = false
                            giftCenterRecipient = null
                            val localGiftEventId = "local_${UUID.randomUUID()}"
                            lastPlayedGiftEventId = localGiftEventId
                            activeGiftEvent = GiftEvent(
                                id = localGiftEventId,
                                roomId = room.id,
                                senderId = currentUser.uid,
                                senderName = currentUser.name,
                                senderPhoto = currentUser.photo,
                                giftId = giftItem.id,
                                giftName = giftItem.name,
                                giftEmoji = giftItem.emoji,
                                cost = giftItem.cost,
                                animationType = giftItem.animationType,
                                timestamp = System.currentTimeMillis(),
                                targetUserName = selectedRecipientName.ifBlank { room.hostName },
                                drawableResId = giftItem.thumbnailResId
                            )
                            GiftTransactionService.sendGift(
                                roomId = room.id,
                                giftId = giftItem.id,
                                recipientUids = listOf(recipientUid),
                                quantity = 1,
                                fromBackpack = false
                            ).addOnSuccessListener { result ->
                                userDiamonds = result.senderDiamonds ?: userDiamonds.toLong()
                                lastPlayedGiftEventId = result.event.id
                                if (activeGiftEvent == null) {
                                    activeGiftEvent = result.event
                                }
                                if (giftItem.id.contains("intimacy", true) || giftItem.id.contains("ring", true) ||
                                    giftItem.id.contains("proposal", true) || giftItem.id.contains("couple", true) ||
                                    giftItem.id.contains("bestie", true) || giftItem.id.contains("necklace", true)) {
                                    val requestId = UUID.randomUUID().toString()
                                    val request = mapOf<String, Any?>(
                                        "id" to requestId, "requestType" to "mic_link", "roomId" to room.id,
                                        "senderUid" to currentUser.uid, "senderName" to currentUser.name,
                                        "senderPhoto" to currentUser.photo, "recipientUid" to recipientUid,
                                        "recipientName" to selectedRecipientName.ifBlank { room.hostName },
                                        "recipientPhoto" to (
                                            activeMembers.firstOrNull { it.uid == recipientUid }?.photoUrl
                                                ?: allProfiles.firstOrNull { it.uid == recipientUid }?.photo.orEmpty()
                                            ),
                                        "giftId" to giftItem.id, "giftName" to giftItem.name,
                                        "giftEmoji" to giftItem.emoji,
                                        "bondType" to when {
                                            giftItem.id.contains("bestie", true) -> "bestie"
                                            giftItem.id.contains("soulmate", true) -> "soulmate"
                                            giftItem.id.contains("eternal", true) -> "eternal"
                                            else -> "couple"
                                        },
                                        "status" to "pending", "timestamp" to System.currentTimeMillis()
                                    )
                                    db.collection("intimacy_requests").document(requestId).set(request)
                                        .addOnFailureListener { error ->
                                            Log.e("VideoHangoutRoom", "Failed to send intimacy request.", error)
                                            Toast.makeText(context, "Gift sent, but intimacy request failed.", Toast.LENGTH_LONG).show()
                                        }
                                }
                                if (room.isPkActive) {
                                    db.collection("rooms").document(room.id).update(
                                        "pkHost1Score", com.google.firebase.firestore.FieldValue.increment(giftItem.cost)
                                    ).addOnFailureListener { error ->
                                        Log.e("VideoHangoutRoom", "Failed to update PK gift score.", error)
                                    }
                                    db.collection("rooms").document(room.id).collection("pk_supporters")
                                        .document(currentUser.uid).set(
                                            mapOf(
                                                "uid" to currentUser.uid,
                                                "name" to currentUser.name,
                                                "photo" to currentUser.photo,
                                                "points" to giftItem.cost,
                                                "team" to "blue"
                                            )
                                        ).addOnFailureListener { error ->
                                            Log.e("VideoHangoutRoom", "Failed to update PK gift supporter.", error)
                                        }
                                }
                                Toast.makeText(context, "Sent ${giftItem.name}.", Toast.LENGTH_SHORT).show()
                            }.addOnFailureListener { error ->
                                if (activeGiftEvent?.id == localGiftEventId) {
                                    activeGiftEvent = null
                                }
                                Log.e("VideoHangoutRoom", "Gift transaction failed.", error)
                                Toast.makeText(context, error.localizedMessage ?: "Could not send gift.", Toast.LENGTH_LONG).show()
                            }
                        }
                    },
                    micSeats = remember(room, activeMembers) {
                        val list = mutableListOf(
                            MicSeat(seatIndex = 0, label = "Host 👑", uid = room.hostUid.ifBlank { room.hostId }, name = room.hostName.ifBlank { "Host" }, photo = room.hostPhotoUrl)
                        )
                        val otherBroadcasters = activeMembers.filter { (it.role == "co_host" || it.role == "host") && it.uid != (room.hostUid.ifBlank { room.hostId }) }
                        otherBroadcasters.forEachIndexed { idx, m ->
                            list.add(MicSeat(seatIndex = idx + 1, label = "Co-Host 🎙️", uid = m.uid, name = m.name, photo = m.photoUrl))
                        }
                        if (list.size == 1 && room.isPkActive && room.pkHost2Uid.isNotBlank()) {
                            list.add(MicSeat(seatIndex = 1, label = "PK Challenger ⚔️", uid = room.pkHost2Uid, name = room.pkHost2Name.ifBlank { "Challenger" }, photo = room.pkHost2Photo))
                        }
                        list
                    },
                    onSendMicroGift = { giftItem, quantity, targetSeatIndex, targetUserName, fromBackpack ->
                        val hostUid = room.hostUid.ifBlank { room.hostId }
                        val recipientUids = if (targetSeatIndex >= 0) {
                            val seatUid = when (targetSeatIndex) {
                                0 -> hostUid
                                1 -> room.pkHost2Uid.ifBlank { activeMembers.firstOrNull { it.role == "co_host" }?.uid.orEmpty() }
                                else -> ""
                            }
                            seatUid.takeIf { it.isNotBlank() && it != currentUser.uid }?.let(::listOf).orEmpty()
                        } else {
                            (listOf(hostUid) + activeMembers.filter { it.role == "co_host" || it.role == "host" }.map { it.uid })
                                .filter { it.isNotBlank() && it != currentUser.uid }.distinct()
                        }
                        if (recipientUids.isEmpty()) {
                            Toast.makeText(context, "No eligible gift recipient is seated.", Toast.LENGTH_SHORT).show()
                        } else {
                            showGiftStoreDialog = false
                            val totalCost = giftItem.cost * quantity * recipientUids.size
                            GiftTransactionService.sendGift(
                                roomId = room.id,
                                giftId = giftItem.id,
                                recipientUids = recipientUids,
                                quantity = quantity,
                                fromBackpack = fromBackpack,
                                targetMicSeatIndex = targetSeatIndex
                            ).addOnSuccessListener { result ->
                                result.senderDiamonds?.let { userDiamonds = it }
                                activeGiftEvent = result.event.copy(
                                    drawableResId = giftItem.drawableResId,
                                    targetUserName = targetUserName
                                )
                                if (room.isPkActive) {
                                    val perRecipientCost = giftItem.cost * quantity
                                    val pkScoreUpdates = mutableMapOf<String, Any>()
                                    var blueDelta = 0L
                                    var redDelta = 0L
                                    recipientUids.forEach { rUid ->
                                        if (rUid.isNotBlank()) {
                                            pkScoreUpdates["pkParticipantScores.$rUid"] = com.google.firebase.firestore.FieldValue.increment(perRecipientCost)
                                            if (rUid == room.pkHost2Uid && room.pkHost2Uid.isNotBlank()) {
                                                redDelta += perRecipientCost
                                            } else {
                                                blueDelta += perRecipientCost
                                            }
                                        }
                                    }
                                    if (blueDelta > 0L) pkScoreUpdates["pkHost1Score"] = com.google.firebase.firestore.FieldValue.increment(blueDelta)
                                    if (redDelta > 0L) pkScoreUpdates["pkHost2Score"] = com.google.firebase.firestore.FieldValue.increment(redDelta)
                                    if (pkScoreUpdates.isNotEmpty()) {
                                        db.collection("rooms").document(room.id).update(pkScoreUpdates)
                                            .addOnFailureListener { error -> Log.e("VideoHangoutRoom", "Failed to update PK gift score.", error) }
                                    }
                                }
                                showGiftStoreDialog = false
                            }.addOnFailureListener { error ->
                                Log.e("VideoHangoutRoom", "Micro gift transaction failed.", error)
                                Toast.makeText(context, error.localizedMessage ?: "Could not send gift.", Toast.LENGTH_LONG).show()
                            }
                        }
                    },
                    onClaimStarterGifts = {
                        val starterPack = mapOf(
                            "gift_single_rose" to 5,
                            "gift_firecracker_bomb" to 1
                        )
                        db.collection("users").document(currentUser.uid).update("backpack", starterPack)
                        Toast.makeText(context, "🎉 Starter Gifts Claimed! 5x Roses & 1x Firecracker Bomb added to your Backpack!", Toast.LENGTH_SHORT).show()
                    }
                )
            }

            if (showTrackSelectorDialog) {
                TrackSelectorDialog(
                    onDismiss = { showTrackSelectorDialog = false },
                    onSelectTrack = { title, artist, category, url, artworkUrl ->
                        val now = System.currentTimeMillis()
                        db.collection("rooms").document(room.id).set(
                            mapOf(
                                "currentPlayingTrack" to title,
                                "nowPlayingTitle" to title,
                                "nowPlayingArtist" to artist,
                                "nowPlayingUrl" to url,
                                "nowPlayingArtworkUrl" to artworkUrl,
                                "isPlaying" to true,
                                "trackStartedAt" to now,
                                "playbackPosition" to 0L
                            ),
                            SetOptions.merge()
                        )
                        room = room.copy(
                            nowPlayingTitle = title,
                            nowPlayingArtist = artist,
                            nowPlayingUrl = url,
                            nowPlayingArtworkUrl = artworkUrl,
                            isPlaying = true,
                            trackStartedAt = now,
                            playbackPosition = 0L
                        )
                        AudioPlayerManager.play(context, url, title, artworkUrl, initialSeekMs = 0)
                        showTrackSelectorDialog = false
                        Toast.makeText(context, "Streaming: $title by $artist 🎵", Toast.LENGTH_SHORT).show()
                    }
                )
            }

            if (showRoomInfoOnlyDialog) {
                RoomInfoOnlyDialog(
                    room = room,
                    displayRoomId = displayRoomId,
                    roomPhotoUrl = room.hostPhotoUrl,
                    currentRoomLevel = 1,
                    hostFollowerCount = 0,
                    targetHostId = room.hostUid.ifBlank { room.hostId },
                    canEditRoom = isUserHost || currentUser.hasRoomModerationAuthority(),
                    db = db,
                    onOpenEditRoomSettings = { showRoomSettingsDialog = true },
                    onDismiss = { showRoomInfoOnlyDialog = false },
                    currentUser = currentUser,
                    onRoomUpdated = { updatedRoom -> room = updatedRoom }
                )
            }

            // Top 5 Voice Mic Dialogs (Host Admin / Speaker Control / Invite / Accept)
            adminSelectedMicSeat?.let { seat ->
                VideoMicHostAdminDialog(
                    seat = seat,
                    onToggleMute = { VideoMicRepository.toggleMuteSeat(db, room.id, seat.seatIndex, seat.isMuted) },
                    onRemoveUser = { VideoMicRepository.vacateSeat(db, room.id, seat.seatIndex, isLocked = seat.isLocked) },
                    onToggleLock = { VideoMicRepository.toggleLockSeat(db, room.id, seat.seatIndex, seat.isLocked) },
                    onInviteListener = { inviteTargetSeatIndex = seat.seatIndex },
                    onDismiss = { adminSelectedMicSeat = null }
                )
            }

            speakerSelectedMicSeat?.let { seat ->
                VideoMicSpeakerControlDialog(
                    seat = seat,
                    onToggleMuteSelf = { VideoMicRepository.toggleMuteSeat(db, room.id, seat.seatIndex, seat.isMuted) },
                    onLeaveMic = { VideoMicRepository.vacateSeat(db, room.id, seat.seatIndex, isLocked = seat.isLocked) },
                    onDismiss = { speakerSelectedMicSeat = null }
                )
            }

            inviteTargetSeatIndex?.let { targetSeatIdx ->
                val seatedUids = videoMicSeats.mapNotNull { it.uid.takeIf(String::isNotBlank) }.toSet()
                val candidates = activeMembers.filter { it.uid.isNotBlank() && it.uid != currentUserId && it.uid !in seatedUids }
                VideoMicInviteListenerDialog(
                    seatIndex = targetSeatIdx,
                    candidates = candidates,
                    onInvite = { member ->
                        VideoMicRepository.sendInvite(db, room.id, targetSeatIdx, member.uid, currentUser.name)
                        Toast.makeText(context, "Invited ${member.name} to Mic ${targetSeatIdx + 1}", Toast.LENGTH_SHORT).show()
                    },
                    onDismiss = { inviteTargetSeatIndex = null }
                )
            }

            pendingMicInvite?.let { invite ->
                VideoMicInviteAcceptDialog(
                    invite = invite,
                    onAccept = {
                        VideoMicRepository.clearInvite(db, room.id, currentUserId)
                        VideoMicRepository.joinSeat(
                            db = db,
                            roomId = room.id,
                            seatIndex = invite.seatIndex,
                            user = currentUser,
                            allSeats = videoMicSeats,
                            agoraUid = localAgoraUid
                        )
                        pendingMicInvite = null
                    },
                    onDecline = {
                        VideoMicRepository.clearInvite(db, room.id, currentUserId)
                        pendingMicInvite = null
                    }
                )
            }

            if (showRoomSettingsDialog) {
                if (isUserHost) {
                    VideoRoomSettingsSheet(
                        room = room,
                        isHost = true,
                        currentUser = currentUser,
                        activeMembers = activeMembers,
                        db = db,
                        currentLayout = activeLayout,
                        onSwitchLayout = { switchLayout(it) },
                        onStartPk = { startPkBattle() },
                        onEndPk = { endPkBattle() },
                        onGoLive = {
                            AgoraVideoManager.setCameraOff(false)
                            AgoraVideoManager.setMuted(false)
                        },
                        onSetOffline = {
                            AgoraVideoManager.setCameraOff(true)
                            AgoraVideoManager.setMuted(true)
                        },
                        onUpdateTheme = { newTheme ->
                            room = room.copy(banner_image_url = newTheme)
                        },
                        onConvertToAudio = {
                            AgoraVideoManager.leaveRoom()
                            onConvertToAudio?.invoke(it)
                        },
                        onDismiss = { showRoomSettingsDialog = false }
                    )
                } else {
                    ViewerRoomMenuDialog(
                        room = room,
                        currentUser = currentUser,
                        isCoHost = isUserCoHost,
                        onRequestJoinStage = {
                            db.collection("rooms").document(room.id)
                                .collection("stage_requests").document(currentUser.uid)
                                .set(
                                    mapOf(
                                        "uid" to currentUser.uid,
                                        "name" to currentUser.name,
                                        "photo" to currentUser.photo,
                                        "status" to "pending",
                                        "timestamp" to System.currentTimeMillis()
                                    )
                                )
                            Toast.makeText(context, "✋ Request to join stage sent to Host!", Toast.LENGTH_SHORT).show()
                            showRoomSettingsDialog = false
                        },
                        onLeaveStage = {
                            isUserCoHost = false
                            AgoraVideoManager.setCameraOff(true)
                            AgoraVideoManager.setBroadcasterRole(false)
                            db.collection("rooms").document(room.id)
                                .collection("members").document(currentUser.uid)
                                .update("role", "viewer")
                            Toast.makeText(context, "📹 You stepped down from the video stage", Toast.LENGTH_SHORT).show()
                            showRoomSettingsDialog = false
                        },
                        onShareRoom = {
                            showRoomSettingsDialog = false
                            showShareInviteDialog = true
                        },
                        onReportRoom = {
                            val report = ReportTicket(
                                reportId = UUID.randomUUID().toString(),
                                reportedUid = room.hostUid.ifBlank { room.hostId },
                                reportedUserId = room.hostId,
                                reportedName = room.hostName,
                                reportedPhoto = room.hostPhotoUrl,
                                reporterUid = currentUser.uid,
                                reporterUserId = currentUser.userId,
                                reporterName = currentUser.name,
                                reason = "Inappropriate content in live stream",
                                details = "Reported from live room ${room.id}",
                                timestamp = System.currentTimeMillis()
                            )
                            db.collection("reports").document(report.reportId).set(report)
                            // Send real-time notification to Admins
                            val notifId = "report_${report.reportId}"
                            val adminNotif = NotificationItem(
                                id = notifId,
                                targetUserId = "admin",
                                senderId = currentUser.uid,
                                senderName = currentUser.name,
                                senderPhoto = currentUser.photo,
                                type = "user_reported",
                                title = "🚨 Room Reported: ${room.hostName}",
                                message = "${currentUser.name} reported room ${room.id} (${room.title}) for inappropriate content.",
                                timestamp = System.currentTimeMillis(),
                                isRead = false,
                                roomId = room.id
                            )
                            db.collection("notifications").document(notifId).set(adminNotif)
                            db.collection("notifications").document("${notifId}_founder").set(adminNotif.copy(id = "${notifId}_founder", targetUserId = "founder"))
                            Toast.makeText(context, "🚩 Report submitted. Moderation team notified.", Toast.LENGTH_SHORT).show()
                            showRoomSettingsDialog = false
                        },
                        onLeaveRoom = {
                            showRoomSettingsDialog = false
                            showExitOrKeepDialog = true
                        },
                        onDismiss = { showRoomSettingsDialog = false }
                    )
                }
            }

            if (selectedMemberForProfile != null) {
                val targetUid = selectedMemberForProfile!!.uid
                val targetProfile = allProfiles.find { it.uid == targetUid } ?: (if (targetUid == currentUser.uid) currentUser else null)
                RoomMemberProfileSheet(
                    member = selectedMemberForProfile!!,
                    userProfile = targetProfile,
                    currentUser = currentUser,
                    isHost = isUserHost,
                    roomId = room.id,
                    db = db,
                    onDismiss = { selectedMemberForProfile = null },
                    onOpenGiftCenter = { target ->
                        selectedMemberForProfile = null
                        giftCenterRecipient = target
                        showGiftStoreDialog = true
                    },
                    onLeaveRoom = {
                        selectedMemberForProfile = null
                        onDismiss()
                    },
                    onLike = {
                        Toast.makeText(context, "Liked ${selectedMemberForProfile?.name}! ❤️", Toast.LENGTH_SHORT).show()
                    },
                    onDirectMessage = {
                        val profile = targetProfile
                        if (profile != null) {
                            selectedMemberForProfile = null
                            onDirectChat(profile)
                        }
                    },
                    onRequestMessage = {
                        val profile = targetProfile
                        if (profile != null) {
                            selectedMemberForProfile = null
                            onDirectChat(profile)
                        }
                    },
                    onKickOut = { m: RoomMember ->
                        db.collection("rooms").document(room.id)
                            .collection("members").document(m.uid).delete()
                        selectedMemberForProfile = null
                    },
                    onBan = { m: RoomMember ->
                        db.collection("rooms").document(room.id)
                            .update("bannedUserIds", FieldValue.arrayUnion(m.uid))
                        selectedMemberForProfile = null
                    },
                    onBlock = { m: RoomMember ->
                        db.collection("users").document(currentUser.uid)
                            .update("blockedUsers", FieldValue.arrayUnion(m.uid))
                        selectedMemberForProfile = null
                    },
                    onTagMember = { name: String ->
                        commentInputText = "@$name "
                        showCommentInputDialog = true
                        selectedMemberForProfile = null
                    },
                    roomAdminUserIds = room.adminUserIds,
                    onToggleAdmin = null,
                    onInviteToVideo = { target: RoomMember ->
                        db.collection("rooms").document(room.id)
                            .collection("video_invites").document(target.uid)
                            .set(
                                mapOf(
                                    "inviteeUid" to target.uid,
                                    "inviterUid" to currentUser.uid,
                                    "inviterName" to currentUser.name,
                                    "status" to "pending",
                                    "timestamp" to System.currentTimeMillis()
                                )
                            )
                        Toast.makeText(context, "📹 Invitation sent to ${target.name}!", Toast.LENGTH_SHORT).show()
                    }
                )
            }

            if (showAllViewersDialog) {
                AllRoomViewersDialog(
                    viewers = activeMembers.filter { it.uid !in room.kickedUserIds && it.uid !in room.bannedUserIds },
                    currentUser = currentUser,
                    isHost = isUserHost,
                    isVideoRoom = true,
                    onSelectMember = { member: RoomMember ->
                        selectedMemberForProfile = member
                        showAllViewersDialog = false
                    },
                    onInviteToVideo = { member: RoomMember ->
                        db.collection("rooms").document(room.id)
                            .collection("video_invites").document(member.uid)
                            .set(
                                mapOf(
                                    "inviteeUid" to member.uid,
                                    "inviterUid" to currentUser.uid,
                                    "inviterName" to currentUser.name,
                                    "status" to "pending",
                                    "timestamp" to System.currentTimeMillis()
                                )
                            )
                        Toast.makeText(context, "📹 Invitation sent to ${member.name}!", Toast.LENGTH_SHORT).show()
                    },
                    onKickOut = { targetMember: RoomMember ->
                        db.collection("rooms").document(room.id)
                            .collection("members").document(targetMember.uid).delete()
                    },
                    onBan = { targetMember: RoomMember ->
                        db.collection("rooms").document(room.id)
                            .update("bannedUserIds", FieldValue.arrayUnion(targetMember.uid))
                        db.collection("rooms").document(room.id)
                            .collection("members").document(targetMember.uid).delete()
                    },
                    onDismiss = { showAllViewersDialog = false }
                )
            }

            if (pendingVideoInvite != null) {
                val inviterName = pendingVideoInvite!!["inviterName"] as? String ?: "Host"
                AlertDialog(
                    onDismissRequest = {
                        db.collection("rooms").document(room.id)
                            .collection("video_invites").document(currentUser.uid).delete()
                        pendingVideoInvite = null
                    },
                    containerColor = BrandCard,
                    title = {
                        Text("📹 Video Stage Invitation", color = Color.White, fontWeight = FontWeight.Bold)
                    },
                    text = {
                        Text(
                            "$inviterName invited you to join the live video stage as a broadcaster!",
                            color = Color.LightGray
                        )
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                isUserCoHost = true
                                AgoraVideoManager.setBroadcasterRole(true)
                                db.collection("rooms").document(room.id)
                                    .collection("members").document(currentUser.uid).update(
                                        mapOf(
                                            "role" to "co_host",
                                            "agoraUid" to localAgoraUid
                                        )
                                    )
                                db.collection("rooms").document(room.id).update(
                                    mapOf(
                                        "coHostUid" to currentUser.uid,
                                        "coHostName" to currentUser.name,
                                        "coHostPhoto" to currentUser.photo,
                                        "coHostAgoraUid" to localAgoraUid
                                    )
                                )
                                db.collection("rooms").document(room.id)
                                    .collection("video_invites").document(currentUser.uid).delete()
                                pendingVideoInvite = null
                                Toast.makeText(context, "📹 Joined video stage!", Toast.LENGTH_SHORT).show()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = BrandCoral)
                        ) {
                            Text("Accept & Go Live", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    },
                    dismissButton = {
                        TextButton(
                            onClick = {
                                db.collection("rooms").document(room.id)
                                    .collection("video_invites").document(currentUser.uid).delete()
                                pendingVideoInvite = null
                            }
                        ) {
                            Text("Decline", color = Color.Gray)
                        }
                    }
                )
            }
        }
        }
    }

// -------------------------------------------------------------
// DYNAMIC MULTI-GUEST VIDEO LAYOUT (1P, 2P, 3P, 4P AUTOMATIC)
// -------------------------------------------------------------
@Composable
fun VideoStreamCell(
    member: RoomMember,
    isHostSlot: Boolean,
    isLocalUser: Boolean,
    remoteUids: List<Int>,
    isOffline: Boolean = false,
    onRemove: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val giftTargetRegistry = LocalGiftTargetRegistry.current
    Box(
        modifier = modifier
            .background(Color(0xFF0F172A))
            .onGloballyPositioned { coords ->
                val pos = coords.positionInRoot()
                val size = coords.size
                giftTargetRegistry?.register(
                    seatIndex = if (isHostSlot) 0 else -1,
                    uid = member.uid,
                    centerInRoot = Offset(pos.x + size.width / 2f, pos.y + size.height / 2f)
                )
            }
    ) {
        if (isOffline && isHostSlot) {
            // Clean Offline / Paused Standby Card
            Box(
                modifier = Modifier.fillMaxSize().background(Color(0xFF0A0E1A)),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(16.dp)) {
                    AsyncImage(
                        model = member.photoUrl.ifBlank { "https://images.unsplash.com/photo-1534528741775-53994a69daeb" },
                        contentDescription = null,
                        modifier = Modifier
                            .size(70.dp)
                            .clip(CircleShape)
                            .border(1.5.dp, BrandGold, CircleShape),
                        contentScale = ContentScale.Crop
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "⏳ Stream Paused",
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Host is currently offline. Stay tuned!",
                        color = Color.Gray,
                        fontSize = 11.sp
                    )
                }
            }
        } else if (isLocalUser) {
            // Local Broadcaster Camera View
            AndroidView(
                factory = { ctx ->
                    TextureView(ctx).also {
                        AgoraVideoManager.setupLocalVideo(it)
                    }
                },
                update = {
                    AgoraVideoManager.setupLocalVideo(it)
                },
                modifier = Modifier.fillMaxSize()
            )
        } else {
            // Remote Video View
            val targetUid = if (member.agoraUid > 0 && remoteUids.contains(member.agoraUid)) {
                member.agoraUid
            } else {
                remoteUids.find { it == member.agoraUid } ?: remoteUids.firstOrNull() ?: 0
            }

            if (targetUid > 0) {
                key(targetUid) {
                    AndroidView(
                        factory = { ctx ->
                            TextureView(ctx).also {
                                AgoraVideoManager.setupRemoteVideo(it, targetUid)
                            }
                        },
                        update = {
                            AgoraVideoManager.setupRemoteVideo(it, targetUid)
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            } else {
                // Connecting / Avatar Placeholder (NEVER a black dead box)
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    AsyncImage(
                        model = member.photoUrl.ifBlank { "https://images.unsplash.com/photo-1534528741775-53994a69daeb" },
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.55f))
                    )
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = BrandCoral, modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (isHostSlot) "Connecting host stream..." else "Connecting video...",
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 10.sp
                        )
                    }
                }
            }
        }

        // Bottom label: Only show for guest/co-host video seats in multi-stream grid; host name is already at top room header
        if (!isHostSlot && member.name.isNotBlank()) {
            Surface(
                color = Color.Black.copy(alpha = 0.65f),
                shape = RoundedCornerShape(4.dp),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(6.dp)
            ) {
                Text(
                    text = "📹 ${member.name}",
                    color = Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }

        // Host control: Remove guest from stage button
        if (onRemove != null) {
            Surface(
                color = Color.Black.copy(alpha = 0.75f),
                shape = CircleShape,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .clickable { onRemove() }
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Remove Guest",
                    tint = Color.White,
                    modifier = Modifier
                        .size(20.dp)
                        .padding(3.dp)
                )
            }
        }
    }
}

@Composable
fun DynamicMultiGuestVideoLayout(
    room: RoomItem,
    isUserHost: Boolean,
    currentUserId: String,
    remoteVideoUids: List<Int>,
    activeMembers: List<RoomMember>,
    onRemoveGuest: ((RoomMember) -> Unit)? = null
) {
    val targetHostId = room.hostUid.ifBlank { room.hostId }
    val hostMember = activeMembers.find { it.uid == targetHostId } ?: RoomMember(
        uid = targetHostId,
        name = room.hostName.ifBlank { "Host" },
        photoUrl = room.hostPhotoUrl,
        role = "host",
        agoraUid = 0
    )
    val guestMembers = activeMembers.filter { m ->
        val mUid = m.uid.ifBlank { m.userId }
        mUid.isNotBlank() && mUid != targetHostId && (m.role == "co_host" || m.role == "broadcaster")
    }.take(3)

    val isOffline = !room.isHostLive || room.statusMessage.equals("OFFLINE", ignoreCase = true)

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        when (guestMembers.size) {
            0 -> {
                // 1P: Solo Host Fullscreen
                VideoStreamCell(
                    member = hostMember,
                    isHostSlot = true,
                    isLocalUser = isUserHost,
                    remoteUids = remoteVideoUids,
                    isOffline = isOffline,
                    modifier = Modifier.fillMaxSize()
                )
            }
            1 -> {
                // 2P: Top 50% Host, Bottom 50% Guest 1
                Column(modifier = Modifier.fillMaxSize()) {
                    VideoStreamCell(
                        member = hostMember,
                        isHostSlot = true,
                        isLocalUser = isUserHost,
                        remoteUids = remoteVideoUids,
                        isOffline = isOffline,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .border(0.5.dp, Color(0xFF1E293B))
                    )
                    VideoStreamCell(
                        member = guestMembers[0],
                        isHostSlot = false,
                        isLocalUser = guestMembers[0].uid == currentUserId,
                        remoteUids = remoteVideoUids,
                        onRemove = if (isUserHost) { { onRemoveGuest?.invoke(guestMembers[0]) } } else null,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .border(0.5.dp, Color(0xFF1E293B))
                    )
                }
            }
            2 -> {
                // 3P: Top 50% Host, Bottom 50% split 2 columns (Guest 1 & Guest 2)
                Column(modifier = Modifier.fillMaxSize()) {
                    VideoStreamCell(
                        member = hostMember,
                        isHostSlot = true,
                        isLocalUser = isUserHost,
                        remoteUids = remoteVideoUids,
                        isOffline = isOffline,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .border(0.5.dp, Color(0xFF1E293B))
                    )
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        VideoStreamCell(
                            member = guestMembers[0],
                            isHostSlot = false,
                            isLocalUser = guestMembers[0].uid == currentUserId,
                            remoteUids = remoteVideoUids,
                            onRemove = if (isUserHost) { { onRemoveGuest?.invoke(guestMembers[0]) } } else null,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .border(0.5.dp, Color(0xFF1E293B))
                        )
                        VideoStreamCell(
                            member = guestMembers[1],
                            isHostSlot = false,
                            isLocalUser = guestMembers[1].uid == currentUserId,
                            remoteUids = remoteVideoUids,
                            onRemove = if (isUserHost) { { onRemoveGuest?.invoke(guestMembers[1]) } } else null,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .border(0.5.dp, Color(0xFF1E293B))
                        )
                    }
                }
            }
            else -> {
                // 4P: Top 50% Host, Bottom 50% split 3 columns (Guest 1, Guest 2, Guest 3)
                Column(modifier = Modifier.fillMaxSize()) {
                    VideoStreamCell(
                        member = hostMember,
                        isHostSlot = true,
                        isLocalUser = isUserHost,
                        remoteUids = remoteVideoUids,
                        isOffline = isOffline,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .border(0.5.dp, Color(0xFF1E293B))
                    )
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        VideoStreamCell(
                            member = guestMembers[0],
                            isHostSlot = false,
                            isLocalUser = guestMembers[0].uid == currentUserId,
                            remoteUids = remoteVideoUids,
                            onRemove = if (isUserHost) { { onRemoveGuest?.invoke(guestMembers[0]) } } else null,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .border(0.5.dp, Color(0xFF1E293B))
                        )
                        VideoStreamCell(
                            member = guestMembers[1],
                            isHostSlot = false,
                            isLocalUser = guestMembers[1].uid == currentUserId,
                            remoteUids = remoteVideoUids,
                            onRemove = if (isUserHost) { { onRemoveGuest?.invoke(guestMembers[1]) } } else null,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .border(0.5.dp, Color(0xFF1E293B))
                        )
                        VideoStreamCell(
                            member = guestMembers[2],
                            isHostSlot = false,
                            isLocalUser = guestMembers[2].uid == currentUserId,
                            remoteUids = remoteVideoUids,
                            onRemove = if (isUserHost) { { onRemoveGuest?.invoke(guestMembers[2]) } } else null,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .border(0.5.dp, Color(0xFF1E293B))
                        )
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------
// LAYOUT 1: 1P (SOLO 1080P FULLSCREEN STREAM)
// -------------------------------------------------------------
@Composable
fun VideoLayout1P(
    room: RoomItem,
    isUserHost: Boolean,
    remoteUids: List<Int>
) {
    Box(modifier = Modifier.fillMaxSize()) {
        if (isUserHost) {
            // Local Host Video Preview Fullscreen
            AndroidView(
                factory = { ctx ->
                    TextureView(ctx).also {
                        AgoraVideoManager.setupLocalVideo(it)
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        } else {
            // Remote Host Video
            val targetUid = remoteUids.firstOrNull() ?: 0
            if (targetUid != 0) {
                key(targetUid) {
                    AndroidView(
                        factory = { ctx ->
                            TextureView(ctx).also {
                                AgoraVideoManager.setupRemoteVideo(it, targetUid)
                            }
                        },
                        update = {
                            AgoraVideoManager.setupRemoteVideo(it, targetUid)
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            } else {
                // Connecting / Host Banner Placeholder
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFF101018)),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        AsyncImage(
                            model = room.hostPhotoUrl.ifBlank { "https://images.unsplash.com/photo-1534528741775-53994a69daeb" },
                            contentDescription = null,
                            modifier = Modifier
                                .size(96.dp)
                                .clip(CircleShape)
                                .border(2.dp, BrandGold, CircleShape),
                            contentScale = ContentScale.Crop
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "${room.hostName} is Live 📹",
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Connecting live HD video stream...",
                            color = Color.Gray,
                            fontSize = 11.sp
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        CircularProgressIndicator(
                            color = BrandCoral,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------
// LAYOUT 2: 2P (50/50 TOP & BOTTOM HORIZONTAL SPLIT PK BATTLE)
// -------------------------------------------------------------
@Composable
fun VideoLayout2P(
    room: RoomItem,
    isUserHost: Boolean,
    isUserCoHost: Boolean = false,
    remoteUids: List<Int>,
    activeMembers: List<RoomMember> = emptyList(),
    blueSupporters: List<PkSupporter>,
    redSupporters: List<PkSupporter>,
    onRequestJoinPk: () -> Unit = {},
    onStartPk: () -> Unit,
    onEndPk: () -> Unit
) {
    val scoreBlue = room.pkHost1Score.coerceAtLeast(0L)
    val scoreRed = room.pkHost2Score.coerceAtLeast(0L)
    val totalScore = scoreBlue + scoreRed
    val targetRatio = if (totalScore == 0L) 0.5f else (scoreBlue.toFloat() / totalScore.toFloat()).coerceIn(0.12f, 0.88f)
    val animatedBlueRatio by animateFloatAsState(targetValue = targetRatio, animationSpec = tween(500), label = "pk_split_bar")

    var currentTimeMs by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(room.pkStartTime) {
        while (true) {
            delay(1000L)
            currentTimeMs = System.currentTimeMillis()
        }
    }
    val totalDurationMs = (room.pkDurationSec.coerceAtLeast(60)) * 1000L
    // When PK hasn't started (pkStartTime == 0), show full timer duration instead of 00:00
    val isPkTimerActive = room.pkStartTime > 0L && room.isPkActive
    val elapsedMs = if (isPkTimerActive) (currentTimeMs - room.pkStartTime).coerceAtLeast(0L) else 0L
    val remainingSec = ((totalDurationMs - elapsedMs) / 1000L).coerceAtLeast(0L)
    val timerFormatted = String.format("%02d:%02d", remainingSec / 60, remainingSec % 60)

    val hostMember = activeMembers.find { it.role == "host" || it.uid == room.hostUid || it.uid == room.hostId }
    val hostAgoraUid = hostMember?.agoraUid ?: 0

    val challengerMember = activeMembers.find { it.role == "co_host" || it.uid == room.pkHost2Uid || (it.uid.isNotBlank() && it.uid != room.hostUid) }
    val challengerAgoraUid = challengerMember?.agoraUid ?: 0

    // Resolve Blue (Host) Remote UID (if current user is not host)
    val blueUid = if (isUserHost) 0 else {
        if (hostAgoraUid > 0 && remoteUids.contains(hostAgoraUid)) {
            hostAgoraUid
        } else {
            remoteUids.firstOrNull() ?: 0
        }
    }

    // Resolve Red (Challenger) Remote UID (if current user is not co-host)
    val redUid = if (isUserCoHost) 0 else {
        if (challengerAgoraUid > 0 && remoteUids.contains(challengerAgoraUid)) {
            challengerAgoraUid
        } else if (isUserHost) {
            remoteUids.firstOrNull() ?: 0
        } else {
            remoteUids.find { it != blueUid } ?: 0
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // TOP & BOTTOM 50/50 Horizontal Split
        Column(modifier = Modifier.fillMaxSize()) {
            // TOP HALF: BLUE TEAM (Host)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .border(1.5.dp, Color(0xFF2979FF))
            ) {
                if (isUserHost) {
                    key("local_host_video") {
                        AndroidView(
                            factory = { ctx ->
                                TextureView(ctx).also {
                                    AgoraVideoManager.setupLocalVideo(it)
                                }
                            },
                            update = {
                                AgoraVideoManager.setupLocalVideo(it)
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                } else {
                    if (blueUid != 0) {
                        key(blueUid) {
                            AndroidView(
                                factory = { ctx ->
                                    TextureView(ctx).also {
                                        AgoraVideoManager.setupRemoteVideo(it, blueUid)
                                    }
                                },
                                update = {
                                    AgoraVideoManager.setupRemoteVideo(it, blueUid)
                                },
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    } else {
                        Box(modifier = Modifier.fillMaxSize()) {
                            AsyncImage(
                                model = room.hostPhotoUrl,
                                contentDescription = null,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.7f))
                                        )
                                    )
                            )
                            Text(
                                text = "Connecting host live stream...",
                                color = Color.White.copy(alpha = 0.8f),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .padding(8.dp)
                            )
                        }
                    }
                }

                // Team Blue Badge (Only shown during active PK Battle)
                if (room.isPkActive) {
                    Surface(
                        color = Color(0xFF0D47A1).copy(alpha = 0.85f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, Color(0xFF00E5FF)),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("👑 BLUE: ", color = Color(0xFF00E5FF), fontSize = 10.sp, fontWeight = FontWeight.Black)
                            Text("${room.pkHost1Score}", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // BOTTOM HALF: RED TEAM (Challenger)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .border(1.5.dp, Color(0xFFFF1744))
            ) {
                if (isUserCoHost) {
                    key("local_challenger_video") {
                        AndroidView(
                            factory = { ctx ->
                                TextureView(ctx).also {
                                    AgoraVideoManager.setupLocalVideo(it)
                                }
                            },
                            update = {
                                AgoraVideoManager.setupLocalVideo(it)
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                } else {
                    if (redUid != 0) {
                        key(redUid) {
                            AndroidView(
                                factory = { ctx ->
                                    TextureView(ctx).also {
                                        AgoraVideoManager.setupRemoteVideo(it, redUid)
                                    }
                                },
                                update = {
                                    AgoraVideoManager.setupRemoteVideo(it, redUid)
                                },
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    } else if (room.pkHost2Photo.isNotBlank()) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            AsyncImage(
                                model = room.pkHost2Photo,
                                contentDescription = null,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.7f))
                                        )
                                    )
                            )
                            Text(
                                text = "Connecting challenger video...",
                                color = Color.White.copy(alpha = 0.8f),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .padding(8.dp)
                            )
                        }
                    } else {
                        // Clean "Waiting for Challenger" Stage
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color(0xFF1E0A10), Color(0xFF0F0508))
                                    )
                                )
                                .clickable(enabled = !isUserHost) {
                                    onRequestJoinPk()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(16.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = Color(0xFFFF1744).copy(alpha = 0.18f),
                                    border = BorderStroke(1.5.dp, Color(0xFFFF1744).copy(alpha = 0.6f)),
                                    modifier = Modifier.size(52.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text("⚔️", fontSize = 24.sp)
                                    }
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Challenger Slot",
                                    color = Color.White,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = if (isUserHost) "Waiting for challenger..." else "Tap to Join Battle",
                                    color = if (isUserHost) Color.White.copy(alpha = 0.6f) else Color(0xFFFF5252),
                                    fontSize = 11.sp,
                                    fontWeight = if (isUserHost) FontWeight.Normal else FontWeight.Bold,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }

                // Team Red Badge (Only shown during active PK Battle)
                if (room.isPkActive) {
                    Surface(
                        color = Color(0xFFB71C1C).copy(alpha = 0.85f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, Color(0xFFFF5252)),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("${room.pkHost2Score} ", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            Text("🔥 RED", color = Color(0xFFFF5252), fontSize = 10.sp, fontWeight = FontWeight.Black)
                        }
                    }
                }
            }
        }

        // CENTER OVERLAY: PK BATTLE STATUS & TUG-OF-WAR BAR (Only shown when PK Battle is manually started)
        if (room.isPkActive) {
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .fillMaxWidth(0.92f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    color = Color.Black.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.2.dp, Brush.horizontalGradient(listOf(Color(0xFF00E5FF), Color(0xFFFF1744))))
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Header Timer
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("⚔️ LIVE PK BATTLE", color = BrandGold, fontSize = 11.sp, fontWeight = FontWeight.Black)
                            Surface(
                                color = Color(0xFFFF1744).copy(alpha = 0.3f),
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(0.8.dp, Color(0xFFFF1744))
                            ) {
                                Text(
                                    text = "⏱️ $timerFormatted",
                                    color = Color.White,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }

                        val isPkEnded = room.pkStatus == "ended"
                        if (isPkEnded) {
                            Spacer(modifier = Modifier.height(4.dp))
                            val winTxt = when {
                                scoreBlue > scoreRed -> "🎉 CONGRATULATIONS! ${room.pkHost1Name.ifBlank { "Blue" }} VICTORY (${"%,d".format(scoreBlue)} 💎) • ${room.pkHost2Name.ifBlank { "Red" }} DEFEATED"
                                scoreRed > scoreBlue -> "🎉 CONGRATULATIONS! ${room.pkHost2Name.ifBlank { "Red" }} VICTORY (${"%,d".format(scoreRed)} 💎) • ${room.pkHost1Name.ifBlank { "Blue" }} DEFEATED"
                                else -> "🤝 PK DRAW! Both tied at ${"%,d".format(scoreBlue)} 💎"
                            }
                            Text(winTxt, color = BrandGold, fontSize = 10.sp, fontWeight = FontWeight.Black)
                        }
                        Spacer(modifier = Modifier.height(4.dp))

                        // Tug-of-War Score Bar
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(14.dp)
                                .clip(RoundedCornerShape(50))
                                .background(Color.DarkGray)
                        ) {
                            Row(modifier = Modifier.fillMaxSize()) {
                                Box(
                                    modifier = Modifier
                                        .weight(animatedBlueRatio)
                                        .fillMaxHeight()
                                        .background(Brush.horizontalGradient(listOf(Color(0xFF0D47A1), Color(0xFF00E5FF))))
                                )
                                Box(
                                    modifier = Modifier
                                        .weight(1f - animatedBlueRatio)
                                        .fillMaxHeight()
                                        .background(Brush.horizontalGradient(listOf(Color(0xFFFF1744), Color(0xFFB71C1C))))
                                )
                            }
                            Text(
                                text = "⚡ VS ⚡",
                                color = Color.White,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Black,
                                modifier = Modifier.align(Alignment.Center)
                            )
                        }
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------
// LAYOUT 2.5: 3P (TRI-CAST: TOP 50% HOST, BOTTOM 50% SPLIT FOR 2 GUESTS)
// -------------------------------------------------------------
@Composable
fun VideoLayout3P(
    room: RoomItem,
    isUserHost: Boolean,
    isUserCoHost: Boolean,
    currentUserId: String,
    remoteUids: List<Int>,
    activeMembers: List<RoomMember>,
    onRequestJoin: () -> Unit
) {
    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // TOP HALF (50%): Host Video (Full Width)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .border(1.dp, BrandGold.copy(alpha = 0.7f))
            ) {
                if (isUserHost) {
                    AndroidView(
                        factory = { ctx ->
                            SurfaceView(ctx).apply {
                                AgoraVideoManager.setupLocalVideo(this)
                            }
                        },
                        update = {
                            AgoraVideoManager.setupLocalVideo(it)
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    val hostUid = remoteUids.firstOrNull() ?: 0
                    if (hostUid != 0) {
                        AndroidView(
                            factory = { ctx ->
                                SurfaceView(ctx).apply {
                                    AgoraVideoManager.setupRemoteVideo(this, hostUid)
                                }
                            },
                            update = {
                                AgoraVideoManager.setupRemoteVideo(it, hostUid)
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        AsyncImage(
                            model = room.hostPhotoUrl,
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    }
                }
                Surface(
                    color = Color.Black.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier.align(Alignment.BottomStart).padding(6.dp)
                ) {
                    Text(
                        text = "👑 ${room.hostName} (Host)",
                        color = BrandGold,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                    )
                }
            }

            // BOTTOM HALF (50%): 2 Guests Side-by-Side (50/50 Width)
            Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                // Guest 1 (Bottom Left)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .border(1.dp, Color.White.copy(alpha = 0.15f))
                ) {
                    val coHost1Uid = remoteUids.getOrNull(if (isUserHost) 0 else 1) ?: 0
                    if (coHost1Uid != 0) {
                        AndroidView(
                            factory = { ctx ->
                                SurfaceView(ctx).apply {
                                    AgoraVideoManager.setupRemoteVideo(this, coHost1Uid)
                                }
                            },
                            update = {
                                AgoraVideoManager.setupRemoteVideo(it, coHost1Uid)
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    } else if (isUserCoHost) {
                        AndroidView(
                            factory = { ctx ->
                                SurfaceView(ctx).apply {
                                    AgoraVideoManager.setupLocalVideo(this)
                                }
                            },
                            update = {
                                AgoraVideoManager.setupLocalVideo(it)
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        EmptyCoHostSeat(onRequestJoin = onRequestJoin)
                    }
                }

                // Guest 2 (Bottom Right)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .border(1.dp, Color.White.copy(alpha = 0.15f))
                ) {
                    val coHost2Uid = remoteUids.getOrNull(if (isUserHost) 1 else 2) ?: 0
                    if (coHost2Uid != 0) {
                        AndroidView(
                            factory = { ctx ->
                                SurfaceView(ctx).apply {
                                    AgoraVideoManager.setupRemoteVideo(this, coHost2Uid)
                                }
                            },
                            update = {
                                AgoraVideoManager.setupRemoteVideo(it, coHost2Uid)
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        EmptyCoHostSeat(onRequestJoin = onRequestJoin)
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------
// LAYOUT 3: 4P (2x2 GRID VIDEO STREAM)
// -------------------------------------------------------------
@Composable
fun VideoLayout4P(
    room: RoomItem,
    isUserHost: Boolean,
    isUserCoHost: Boolean,
    currentUserId: String,
    remoteUids: List<Int>,
    activeMembers: List<RoomMember>,
    onRequestJoin: () -> Unit
) {
    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // TOP ROW (Cell 1 & Cell 2)
            Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                // Cell 1: Host Video
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .border(1.dp, BrandGold.copy(alpha = 0.7f))
                ) {
                    if (isUserHost) {
                        AndroidView(
                            factory = { ctx ->
                                SurfaceView(ctx).apply {
                                    AgoraVideoManager.setupLocalVideo(this)
                                }
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        val hostUid = remoteUids.firstOrNull() ?: 0
                        if (hostUid != 0) {
                            AndroidView(
                                factory = { ctx ->
                                    SurfaceView(ctx).apply {
                                        AgoraVideoManager.setupRemoteVideo(this, hostUid)
                                    }
                                },
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            AsyncImage(
                                model = room.hostPhotoUrl,
                                contentDescription = null,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        }
                    }
                    Surface(
                        color = Color.Black.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier.align(Alignment.BottomStart).padding(6.dp)
                    ) {
                        Text(
                            text = "👑 ${room.hostName}",
                            color = BrandGold,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                        )
                    }
                }

                // Cell 2: Co-Host 1 / Empty Seat
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .border(1.dp, Color.White.copy(alpha = 0.15f))
                ) {
                    val coHost1Uid = remoteUids.getOrNull(if (isUserHost) 0 else 1) ?: 0
                    if (coHost1Uid != 0) {
                        AndroidView(
                            factory = { ctx ->
                                SurfaceView(ctx).apply {
                                    AgoraVideoManager.setupRemoteVideo(this, coHost1Uid)
                                }
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    } else if (isUserCoHost) {
                        AndroidView(
                            factory = { ctx ->
                                SurfaceView(ctx).apply {
                                    AgoraVideoManager.setupLocalVideo(this)
                                }
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        EmptyCoHostSeat(onRequestJoin = onRequestJoin)
                    }
                }
            }

            // BOTTOM ROW (Cell 3 & Cell 4)
            Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                // Cell 3: Co-Host 2 / Empty Seat
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .border(1.dp, Color.White.copy(alpha = 0.15f))
                ) {
                    val coHost2Uid = remoteUids.getOrNull(if (isUserHost) 1 else 2) ?: 0
                    if (coHost2Uid != 0) {
                        AndroidView(
                            factory = { ctx ->
                                SurfaceView(ctx).apply {
                                    AgoraVideoManager.setupRemoteVideo(this, coHost2Uid)
                                }
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        EmptyCoHostSeat(onRequestJoin = onRequestJoin)
                    }
                }

                // Cell 4: Co-Host 3 / Empty Seat
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .border(1.dp, Color.White.copy(alpha = 0.15f))
                ) {
                    val coHost3Uid = remoteUids.getOrNull(if (isUserHost) 2 else 3) ?: 0
                    if (coHost3Uid != 0) {
                        AndroidView(
                            factory = { ctx ->
                                SurfaceView(ctx).apply {
                                    AgoraVideoManager.setupRemoteVideo(this, coHost3Uid)
                                }
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        EmptyCoHostSeat(onRequestJoin = onRequestJoin)
                    }
                }
            }
        }
    }
}

@Composable
fun EmptyCoHostSeat(onRequestJoin: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF13131C))
            .clickable { onRequestJoin() },
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.08f))
                    .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text("➕", fontSize = 18.sp)
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text("Tap to Join", color = Color.Gray, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        }
    }
}

// -------------------------------------------------------------
// FLOATING REACTION EMOJI ANIMATION
// -------------------------------------------------------------
@Composable
fun FloatingReactionEmoji(
    emoji: String,
    onFinished: () -> Unit = {}
) {
    val offsetY = remember { Animatable(0f) }
    val animAlpha = remember { Animatable(1f) }
    val animScale = remember { Animatable(0.6f) }

    LaunchedEffect(Unit) {
        launch {
            animScale.animateTo(1.2f, tween(300, easing = FastOutSlowInEasing))
        }
        launch {
            offsetY.animateTo(-380f, tween(2200, easing = LinearEasing))
        }
        launch {
            delay(1200L)
            animAlpha.animateTo(0f, tween(1000, easing = LinearEasing))
        }
        delay(2250L)
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(end = 40.dp, bottom = 90.dp),
        contentAlignment = Alignment.BottomEnd
    ) {
        Text(
            text = emoji,
            fontSize = 28.sp,
            modifier = Modifier
                .offset(y = offsetY.value.dp)
                .alpha(animAlpha.value)
                .scale(animScale.value)
        )
    }
}

// -------------------------------------------------------------
// VIEWER ROOM OPTIONS DIALOG
// -------------------------------------------------------------
@Composable
fun ViewerRoomMenuDialog(
    room: RoomItem,
    currentUser: UserProfile,
    isCoHost: Boolean = false,
    onRequestJoinStage: () -> Unit,
    onLeaveStage: () -> Unit = {},
    onShareRoom: () -> Unit = {},
    onReportRoom: () -> Unit,
    onLeaveRoom: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = true
        )
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF0E0D15)),
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.4.dp, Color(0x66F5C451)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "📹 Viewer Command & Options",
                        color = Color(0xFFF5C451),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = Color(0xFFF5C451), modifier = Modifier.size(18.dp))
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                if (isCoHost) {
                    // Option for Guest currently on stage: Step Down
                    Surface(
                        color = Color(0xFF2E1515),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, Color(0xFFFF5252).copy(alpha = 0.7f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onLeaveStage() }
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = Color(0xFFFF5252).copy(alpha = 0.2f),
                                modifier = Modifier.size(38.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Default.Close, contentDescription = null, tint = Color(0xFFFF5252), modifier = Modifier.size(20.dp))
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Leave Video Stage 📹",
                                    color = Color(0xFFFF8A80),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Step down from video call and return to audience",
                                    color = Color.LightGray,
                                    fontSize = 10.sp
                                )
                            }
                        }
                    }
                } else {
                    // Option for Audience Viewer: Request to Join Stage
                    Surface(
                        color = BrandCardSubtle,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, BrandCoral.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onRequestJoinStage() }
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = BrandCoral.copy(alpha = 0.2f),
                                modifier = Modifier.size(38.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Default.Videocam, contentDescription = null, tint = BrandCoral, modifier = Modifier.size(20.dp))
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Request to Join Broadcast 📹",
                                    color = Color.White,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Send live request to host to join video stage",
                                    color = Color.Gray,
                                    fontSize = 10.sp
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Share Stream Option
                Surface(
                    color = BrandCardSubtle,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, BrandBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onShareRoom() }
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = BrandCyan.copy(alpha = 0.2f),
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.Share, contentDescription = null, tint = BrandCyan, modifier = Modifier.size(20.dp))
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Share Live Stream 🔗",
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Invite friends to watch this live broadcast",
                                color = Color.Gray,
                                fontSize = 10.sp
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // 2. Report Stream
                Surface(
                    color = BrandCardSubtle,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, BrandBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onReportRoom() }
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color.Red.copy(alpha = 0.18f),
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.Flag, contentDescription = null, tint = Color.Red, modifier = Modifier.size(20.dp))
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Report Stream / Room 🚩",
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Notify moderation team of inappropriate content",
                                color = Color.Gray,
                                fontSize = 10.sp
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // 3. Leave Room
                Surface(
                    color = BrandCardSubtle,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, BrandBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onLeaveRoom() }
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color.Gray.copy(alpha = 0.2f),
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.ExitToApp, contentDescription = null, tint = Color.LightGray, modifier = Modifier.size(20.dp))
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Leave Live Room 🚪",
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Exit or minimize player",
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

// -------------------------------------------------------------
// -------------------------------------------------------------
// VIDEO ROOM SETTINGS BOTTOM SHEET (UNIFIED DARK LUXURY DESIGN)
// -------------------------------------------------------------
@Composable
fun VideoRoomSettingsSheet(
    room: RoomItem,
    isHost: Boolean,
    currentUser: UserProfile,
    activeMembers: List<RoomMember>,
    db: FirebaseFirestore,
    currentLayout: String,
    onSwitchLayout: (String) -> Unit,
    onStartPk: () -> Unit,
    onEndPk: () -> Unit,
    onGoLive: () -> Unit = {},
    onSetOffline: () -> Unit = {},
    onUpdateTheme: (String) -> Unit = {},
    onConvertToAudio: ((RoomItem) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var announcementText by remember { mutableStateOf(room.announcement) }
    var isRoomLocked by remember { mutableStateOf(room.isLocked) }
    var isRoomVip by remember { mutableStateOf(room.privacy == "vip_only" || room.isVipRoom) }
    var scheduledTimeText by remember { mutableStateOf(room.scheduledTime) }
    var selectedPrivacy by remember { mutableStateOf(room.privacy) }
    var isUploadingTheme by remember { mutableStateOf(false) }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            isUploadingTheme = true
            coroutineScope.launch {
                val themeUrl = ImageUploadManager.uploadImage(context, uri, "rooms") ?: uri.toString()
                onUpdateTheme(themeUrl)
                db.collection("rooms").document(room.id).update("banner_image_url", themeUrl)
                Toast.makeText(context, "Theme updated from gallery!", Toast.LENGTH_SHORT).show()
                isUploadingTheme = false
            }
        }
    }

    val obsidianBg = Color(0xFF0E0D15)
    val cardObsidian = Color(0xFF181624)
    val rowObsidian = Color(0xFF1E1C2E)
    val goldPrimary = Color(0xFFF5C451)
    val goldBorder = Color(0x66F5C451)
    val subtleBorder = Color(0x26FFFFFF)
    val mutedText = Color(0xFFA3A0B8)

    var showFullRoomProfileHub by remember { mutableStateOf(false) }
    var liveKickedIds by remember(room.id) { mutableStateOf(room.kickedUserIds) }
    var liveBannedIds by remember(room.id) { mutableStateOf(room.bannedUserIds) }
    var liveRoomXp by remember(room.id) { mutableLongStateOf(0L) }
    var liveRoomLvl by remember(room.id) { mutableStateOf(1) }
    var liveFollowerCount by remember(room.id) { mutableStateOf(0) }
    var showBlockedSubView by remember { mutableStateOf(false) }
    var blockedUserNames by remember(room.id) { mutableStateOf<Map<String, String>>(emptyMap()) }

    DisposableEffect(room.id) {
        if (room.id.isBlank()) return@DisposableEffect onDispose {}
        val rReg = db.collection("rooms").document(room.id).addSnapshotListener { snap, _ ->
            if (snap != null && snap.exists()) {
                @Suppress("UNCHECKED_CAST")
                liveKickedIds = (snap.get("kickedUserIds") as? List<String>) ?: emptyList()
                @Suppress("UNCHECKED_CAST")
                liveBannedIds = (snap.get("bannedUserIds") as? List<String>) ?: emptyList()
                val dXp = snap.getLong("roomActivityXp") ?: 0L
                if (dXp > liveRoomXp) liveRoomXp = dXp
                val dLvl = (snap.getLong("roomLevel") ?: 1L).toInt()
                liveRoomLvl = maxOf(liveRoomLvl, dLvl, RoomLevelUpEngine.calculateOfficialRoomPersonalLevel(liveRoomXp))
            }
        }
        val mReg = db.collection("rooms").document(room.id).collection("games").document("room_level_meta")
            .addSnapshotListener { snap, _ ->
                if (snap != null && snap.exists()) {
                    val mXp = snap.getLong("roomActivityXp") ?: 0L
                    if (mXp > liveRoomXp) liveRoomXp = mXp
                    val mLvl = (snap.getLong("roomLevel") ?: 1L).toInt()
                    liveRoomLvl = maxOf(liveRoomLvl, mLvl, RoomLevelUpEngine.calculateOfficialRoomPersonalLevel(liveRoomXp))
                }
            }
        val fReg = db.collection("rooms").document(room.id).collection("followers").addSnapshotListener { snap, _ ->
            if (snap != null) {
                liveFollowerCount = snap.documents.count { doc ->
                    val id = doc.id
                    id.isNotBlank() &&
                        !id.startsWith("companion_", ignoreCase = true) &&
                        !id.startsWith("dummy_", ignoreCase = true) &&
                        !id.startsWith("seed_", ignoreCase = true) &&
                        !id.startsWith("bot_", ignoreCase = true)
                }
            }
        }
        onDispose {
            rReg.remove()
            mReg.remove()
            fReg?.remove()
        }
    }

    LaunchedEffect(liveKickedIds, liveBannedIds, showBlockedSubView) {
        val allB = (liveKickedIds + liveBannedIds).distinct()
        if (showBlockedSubView && allB.isNotEmpty()) {
            val map = mutableMapOf<String, String>()
            allB.forEach { uid ->
                db.collection("users").document(uid).get().addOnSuccessListener { d ->
                    map[uid] = d?.getString("name")?.takeIf { it.isNotBlank() } ?: "User (${uid.take(6)})"
                    blockedUserNames = map.toMap()
                }
            }
        }
    }

    val displayRoomId = remember(room.roomId, room.id) {
        if (room.roomId.length == 8 && room.roomId.all { it.isDigit() }) room.roomId
        else (10000000 + kotlin.math.abs(room.id.hashCode()) % 90000000).toString()
    }
    val nextTargetXp = RoomLevelUpEngine.getNextRoomLevelThreshold(liveRoomLvl)
    val startXp = RoomLevelUpEngine.getThresholdForRoomLevel(liveRoomLvl)
    val lvlProgress = ((liveRoomXp - startXp).coerceAtLeast(0L).toFloat() / (nextTargetXp - startXp).coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)

    if (showFullRoomProfileHub) {
        RoomInfoOnlyDialog(
            room = room,
            displayRoomId = displayRoomId,
            roomPhotoUrl = room.hostPhotoUrl,
            currentRoomLevel = liveRoomLvl,
            hostFollowerCount = liveFollowerCount,
            targetHostId = room.hostUid.ifBlank { room.hostId },
            canEditRoom = isHost || currentUser.hasRoomModerationAuthority(),
            db = db,
            onOpenEditRoomSettings = { showFullRoomProfileHub = false },
            onDismiss = { showFullRoomProfileHub = false },
            currentUser = currentUser
        )
    }

    Dialog(
        onDismissRequest = {
            if (showBlockedSubView) showBlockedSubView = false else onDismiss()
        },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = true
        )
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = obsidianBg),
            shape = RoundedCornerShape(26.dp),
            border = BorderStroke(1.4.dp, goldBorder),
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .fillMaxHeight(0.88f)
                .padding(vertical = 8.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (showBlockedSubView) {
                            IconButton(onClick = { showBlockedSubView = false }, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = goldPrimary)
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                        }
                        Text(
                            text = if (showBlockedSubView) "Blocked list (Kick Out)" else "⚙️ Video Room Command & Settings",
                            color = goldPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = goldPrimary)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // 00-TOP: OBSIDIAN & ROYAL GOLD ROOM PROFILE HEADER + LEVEL BAR + BLOCKED LIST ROW
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = cardObsidian,
                                border = BorderStroke(1.2.dp, goldBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { showFullRoomProfileHub = true }
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(58.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .border(1.4.dp, goldPrimary, RoundedCornerShape(14.dp))
                                    ) {
                                        AsyncImage(
                                            model = room.hostPhotoUrl.ifBlank { "https://images.unsplash.com/photo-1534528741775-53994a69daeb" },
                                            contentDescription = room.title,
                                            modifier = Modifier.fillMaxSize(),
                                            contentScale = ContentScale.Crop
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = room.title.ifBlank { room.roomName.ifBlank { "Live Video Room" } },
                                            color = Color.White,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "ID: $displayRoomId  •  👥 $liveFollowerCount Followers",
                                            color = mutedText,
                                            fontSize = 11.5.sp
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text("LV.$liveRoomLvl", color = goldPrimary, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(6.dp)
                                                    .clip(RoundedCornerShape(50))
                                                    .background(Color(0xFF2C283E))
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth(lvlProgress.coerceAtLeast(0.05f))
                                                        .height(6.dp)
                                                        .clip(RoundedCornerShape(50))
                                                        .background(Brush.horizontalGradient(listOf(Color(0xFFFFE082), goldPrimary, Color(0xFF9333EA))))
                                                )
                                            }
                                            Text("LV.${(liveRoomLvl + 1).coerceAtMost(100)}", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }

                            val blockedCount = (liveKickedIds + liveBannedIds).distinct().size
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = rowObsidian,
                                border = BorderStroke(1.dp, subtleBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { showFullRoomProfileHub = true }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("🚫 Blocked list (Kick Out) & Full Room Profile", color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        text = "Blocked ($blockedCount) ›",
                                        color = if (blockedCount > 0) Color(0xFFFF6B6B) else goldPrimary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    // 00. ROOM MODE CONVERSION: VIDEO STREAM -> AUDIO LOUNGE (HOST & ADMIN)
                    val canConvertMode = isHost || currentUser.isAdmin || currentUser.isOfficialAdmin(currentUser.uid) || currentUser.uid in room.adminUserIds
                    if (canConvertMode) {
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = Color(0xFF1B1F2C)),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.08f))
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text("🎙️ Room Mode Conversion", color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text("Switch broadcast mode to multi-mic Audio Lounge. All viewers and stage participants transition seamlessly.", color = Color.White.copy(alpha = 0.6f), fontSize = 11.sp)
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Button(
                                        onClick = {
                                            val finalTitle = room.title.ifBlank { "${room.hostName}'s Audio Lounge" }
                                            val updates = mapOf<String, Any>(
                                                "roomType" to "audio",
                                                "isVideoRoom" to false,
                                                "title" to finalTitle
                                            )
                                            db.collection("rooms").document(room.id).update(updates)
                                            if (room.category.isNotBlank()) {
                                                db.collection("intent_categories").document(room.category)
                                                    .collection("rooms").document(room.id).update(updates)
                                            }
                                            val sysComment = LiveRoomComment(
                                                id = UUID.randomUUID().toString(),
                                                roomId = room.id,
                                                userId = currentUser.uid,
                                                userName = "🔄 SYSTEM",
                                                message = "Room mode converted to Audio Lounge by ${currentUser.name}",
                                                timestamp = System.currentTimeMillis()
                                            )
                                            db.collection("rooms").document(room.id).collection("live_comments").document(sysComment.id).set(sysComment)
                                            Toast.makeText(context, "🎙️ Converting room to Audio Lounge...", Toast.LENGTH_SHORT).show()
                                            onDismiss()
                                            onConvertToAudio?.invoke(room.copy(roomType = "audio", title = finalTitle))
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF262C3E)),
                                        border = BorderStroke(1.dp, Color(0xFF3F4B6B)),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.fillMaxWidth().height(40.dp)
                                    ) {
                                        Text("🔄 Convert to Audio Lounge 🎙️", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }

                    if (isHost) {
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = Color(0xFF1B1F2C)),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.08f))
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text("⚔️ Live Room PK Battle Controls", color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text("Challenge a co-host or guest to a 5-minute Tug-of-War battle.", color = Color.White.copy(alpha = 0.6f), fontSize = 11.sp)
                                    Spacer(modifier = Modifier.height(10.dp))

                                    if (!room.isPkActive) {
                                        Button(
                                            onClick = {
                                                onStartPk()
                                                onDismiss()
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF232938)),
                                            border = BorderStroke(1.dp, Color(0xFF334155)),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.fillMaxWidth().height(40.dp)
                                        ) {
                                            Text("Start 5-Minute PK Battle", color = Color(0xFFF8FAFC), fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                                        }
                                    } else {
                                        Button(
                                            onClick = {
                                                onEndPk()
                                                onDismiss()
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF232938)),
                                            border = BorderStroke(1.dp, Color(0xFF334155)),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.fillMaxWidth().height(40.dp)
                                        ) {
                                            Text("Conclude Active PK Battle", color = Color(0xFFF8FAFC), fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 2. ROOM ANNOUNCEMENT
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF1B1F2C)),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.08f))
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("📢 Room Announcement", color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                                    if (isHost && announcementText.isNotBlank()) {
                                        Text(
                                            text = "Clear",
                                            color = Color(0xFF94A3B8),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.clickable {
                                                announcementText = ""
                                                db.collection("rooms").document(room.id).update("announcement", "")
                                                Toast.makeText(context, "Announcement cleared", Toast.LENGTH_SHORT).show()
                                            }
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("Pinned in room and broadcast in live comments.", color = Color.White.copy(alpha = 0.6f), fontSize = 11.sp)
                                Spacer(modifier = Modifier.height(10.dp))
                                if (isHost) {
                                    OutlinedTextField(
                                        value = announcementText,
                                        onValueChange = { announcementText = it },
                                        placeholder = { Text("Write announcement (e.g. Welcome to our live stream! 🎉)", color = Color.Gray, fontSize = 11.sp) },
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedTextColor = Color.White,
                                            unfocusedTextColor = Color.White,
                                            focusedBorderColor = Color(0xFF475569),
                                            unfocusedBorderColor = Color.White.copy(alpha = 0.12f),
                                            focusedContainerColor = Color(0xFF12151E),
                                            unfocusedContainerColor = Color(0xFF12151E)
                                        ),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Button(
                                        onClick = {
                                            if (announcementText.isNotBlank()) {
                                                db.collection("rooms").document(room.id).update("announcement", announcementText.trim())
                                                val comment = LiveRoomComment(
                                                    id = UUID.randomUUID().toString(),
                                                    roomId = room.id,
                                                    userId = currentUser.uid,
                                                    userName = "📢 ANNOUNCEMENT",
                                                    message = announcementText.trim(),
                                                    timestamp = System.currentTimeMillis()
                                                )
                                                db.collection("rooms").document(room.id)
                                                    .collection("live_comments").document(comment.id).set(comment)
                                                Toast.makeText(context, "Announcement broadcasted! 📢", Toast.LENGTH_SHORT).show()
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF232938)),
                                        border = BorderStroke(1.dp, Color(0xFF334155)),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.fillMaxWidth().height(40.dp)
                                    ) {
                                        Text("Broadcast Announcement", color = Color(0xFFF8FAFC), fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                                    }
                                } else {
                                    Text(
                                        text = if (room.announcement.isNotBlank()) room.announcement else "No active announcement at this moment.",
                                        color = if (room.announcement.isNotBlank()) Color.White else Color.Gray,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }
                    }

                    // 3. LIVE / OFFLINE BROADCAST STATUS
                    if (isHost) {
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = Color(0xFF1B1F2C)),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.08f))
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text("🔴 Live Broadcast Status", color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text("Toggle your live room state for followers", color = Color.White.copy(alpha = 0.6f), fontSize = 11.sp)
                                    Spacer(modifier = Modifier.height(10.dp))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Button(
                                            onClick = {
                                                onGoLive()
                                                val liveUpdates = mapOf<String, Any>(
                                                    "isHostLive" to true,
                                                    "isLive" to true,
                                                    "statusMessage" to "LIVE NOW"
                                                )
                                                db.collection("rooms").document(room.id).update(liveUpdates)
                                                if (room.category.isNotBlank()) {
                                                    db.collection("intent_categories").document(room.category)
                                                        .collection("rooms").document(room.id).update(liveUpdates)
                                                }
                                                db.collection("users").document(currentUser.uid).update(
                                                    mapOf(
                                                        "isLive" to true,
                                                        "activeRoomId" to room.id,
                                                        "current_room" to room.id
                                                    )
                                                )
                                                broadcastLiveNotificationToFollowers(
                                                    db = db,
                                                    hostId = room.hostId,
                                                    hostName = room.hostName,
                                                    hostPhoto = room.hostPhotoUrl,
                                                    room = room
                                                )
                                                Toast.makeText(context, "Room is now LIVE! Video publishing enabled.", Toast.LENGTH_SHORT).show()
                                            },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = if (room.isHostLive) Color(0xFF232938) else Color(0xFF1A1E29)
                                            ),
                                            border = BorderStroke(1.dp, if (room.isHostLive) Color(0xFF64748B) else Color.White.copy(alpha = 0.1f)),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.weight(1f).height(40.dp)
                                        ) {
                                            Text("Go Live", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = if (room.isHostLive) Color(0xFFF8FAFC) else Color(0xFF94A3B8))
                                        }

                                        Button(
                                            onClick = {
                                                onSetOffline()
                                                val shouldRevertToAudio = room.category.isNotBlank() && room.category != "video_stream"
                                                val offlineUpdates = mutableMapOf<String, Any>(
                                                    "isHostLive" to false,
                                                    "statusMessage" to "OFFLINE"
                                                )
                                                if (shouldRevertToAudio) {
                                                    offlineUpdates["roomType"] = "audio"
                                                    offlineUpdates["isVideoRoom"] = false
                                                }
                                                db.collection("rooms").document(room.id).update(offlineUpdates)
                                                if (room.category.isNotBlank()) {
                                                    db.collection("intent_categories").document(room.category)
                                                        .collection("rooms").document(room.id).update(offlineUpdates)
                                                }
                                                Toast.makeText(context, "Stream paused. Room status set to OFFLINE.", Toast.LENGTH_SHORT).show()
                                            },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = if (!room.isHostLive) Color(0xFF232938) else Color(0xFF1F2432)
                                            ),
                                            border = BorderStroke(1.dp, if (!room.isHostLive) Color(0xFF64748B) else Color.White.copy(alpha = 0.1f)),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.weight(1f).height(40.dp)
                                        ) {
                                            Text("Set Offline", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = if (!room.isHostLive) Color(0xFFF8FAFC) else Color(0xFF94A3B8))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 4. SCHEDULE TIMING
                    if (isHost) {
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = Color(0xFF1B1F2C)),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.08f))
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text("⏰ Live Timing Schedule", color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text("Notify users when you will be live next (e.g. Tonight 9:00 PM)", color = Color.White.copy(alpha = 0.6f), fontSize = 11.sp)
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        OutlinedTextField(
                                            value = scheduledTimeText,
                                            onValueChange = { scheduledTimeText = it },
                                            placeholder = { Text("e.g. Tonight 9:30 PM", color = Color.Gray, fontSize = 11.sp) },
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedTextColor = Color.White,
                                                unfocusedTextColor = Color.White,
                                                focusedBorderColor = Color(0xFF4A5568),
                                                unfocusedBorderColor = Color.White.copy(alpha = 0.12f),
                                                focusedContainerColor = Color(0xFF12151E),
                                                unfocusedContainerColor = Color(0xFF12151E)
                                            ),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Button(
                                            onClick = {
                                                db.collection("rooms").document(room.id).update("scheduledTime", scheduledTimeText.trim())
                                                Toast.makeText(context, "Schedule timing saved!", Toast.LENGTH_SHORT).show()
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF262C3E)),
                                            border = BorderStroke(1.dp, Color(0xFF3F4B6B)),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.height(40.dp)
                                        ) {
                                            Text("Save", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 5. ROOM PRIVACY & ACCESS CONTROLS
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF1B1F2C)),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.08f))
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text("🔒 Room Access & Privacy", color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.height(8.dp))
                                listOf(
                                    "public" to "🌐 Public (Open to everyone)",
                                    "vip_only" to "⭐ VIP & Platinum Only",
                                    "private" to "🔒 Invite Only"
                                ).forEach { (key, label) ->
                                    val isSelected = selectedPrivacy == key
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (isSelected) Color(0xFF22293A) else Color.Transparent)
                                            .border(
                                                1.dp,
                                                if (isSelected) Color(0xFF3F4E70) else Color.Transparent,
                                                RoundedCornerShape(8.dp)
                                            )
                                            .clickable {
                                                if (isHost) {
                                                    selectedPrivacy = key
                                                    db.collection("rooms").document(room.id).update("privacy", key)
                                                    Toast.makeText(context, "Privacy set to: $label", Toast.LENGTH_SHORT).show()
                                                }
                                            }
                                            .padding(vertical = 8.dp, horizontal = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        RadioButton(
                                            selected = isSelected,
                                            onClick = {
                                                if (isHost) {
                                                    selectedPrivacy = key
                                                    db.collection("rooms").document(room.id).update("privacy", key)
                                                }
                                            },
                                            colors = RadioButtonDefaults.colors(selectedColor = Color(0xFF94A3B8))
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(label, color = if (isSelected) Color.White else Color.LightGray, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                                    }
                                }

                                if (isHost) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    HorizontalDivider(color = Color.White.copy(alpha = 0.1f))
                                    Spacer(modifier = Modifier.height(10.dp))

                                    // Lock Room Toggle
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("🔒 Lock Room", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                            Text(
                                                text = if (isRoomLocked) "Room is currently locked" else "Room is open for everyone",
                                                color = Color(0xFF94A3B8),
                                                fontSize = 10.sp
                                            )
                                        }
                                        Switch(
                                            checked = isRoomLocked,
                                            onCheckedChange = { locked ->
                                                isRoomLocked = locked
                                                db.collection("rooms").document(room.id).update("isLocked", locked)
                                                Toast.makeText(context, if (locked) "Room is now locked 🔒" else "Room is now unlocked 🔓", Toast.LENGTH_SHORT).show()
                                            },
                                            colors = SwitchDefaults.colors(
                                                checkedThumbColor = Color.White,
                                                checkedTrackColor = Color(0xFF475569)
                                            )
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(8.dp))

                                    // Room Premium (VIP) Toggle
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("⭐ Room Premium (VIP)", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                            Text(
                                                text = if (isRoomVip) "Exclusive VIP room mode enabled" else "Standard room mode",
                                                color = Color(0xFF94A3B8),
                                                fontSize = 10.sp
                                            )
                                        }
                                        Switch(
                                            checked = isRoomVip,
                                            onCheckedChange = { vip ->
                                                isRoomVip = vip
                                                db.collection("rooms").document(room.id).update(
                                                    mapOf(
                                                        "isVipRoom" to vip,
                                                        "privacy" to if (vip) "vip_only" else "public"
                                                    )
                                                )
                                                Toast.makeText(context, if (vip) "Room set to Premium VIP ⭐" else "Room set to Standard Mode", Toast.LENGTH_SHORT).show()
                                            },
                                            colors = SwitchDefaults.colors(
                                                checkedThumbColor = Color.White,
                                                checkedTrackColor = Color(0xFF475569)
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 6. ROOM THEME CUSTOMIZER
                    if (isHost) {
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = Color(0xFF1B1F2C)),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.08f))
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("🎨 Room Theme & Background", color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                                        Button(
                                            onClick = { imagePickerLauncher.launch("image/*") },
                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF262C3E)),
                                            border = BorderStroke(1.dp, Color(0xFF3F4B6B)),
                                            shape = RoundedCornerShape(50),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                            modifier = Modifier.height(28.dp)
                                        ) {
                                            Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Pick from Phone", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items(ROOM_THEME_PRESETS) { preset ->
                                            val isCurrent = room.banner_image_url == preset.imageUrl
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                modifier = Modifier.clickable {
                                                    onUpdateTheme(preset.imageUrl)
                                                    db.collection("rooms").document(room.id).update("banner_image_url", preset.imageUrl)
                                                    Toast.makeText(context, "Theme set to: ${preset.name}", Toast.LENGTH_SHORT).show()
                                                }
                                            ) {
                                                AsyncImage(
                                                    model = if (preset.imageUrl == "vip_royal_stage") R.drawable.vip_royal_stage else preset.imageUrl,
                                                    contentDescription = preset.name,
                                                    modifier = Modifier
                                                        .size(64.dp)
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .border(
                                                            1.5.dp,
                                                            if (isCurrent) Color(0xFF8B5CF6) else Color.White.copy(alpha = 0.1f),
                                                            RoundedCornerShape(10.dp)
                                                        ),
                                                    contentScale = ContentScale.Crop
                                                )
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text(
                                                    text = preset.name.take(10),
                                                    color = if (isCurrent) Color(0xFFC084FC) else Color.Gray,
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 7. MEMBER MODERATION (KICK & BAN)
                    if (isHost) {
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = Color(0xFF1B1F2C)),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.08f))
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text("🛡️ Room Member Moderation", color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text("Manage active members in your live room", color = Color.White.copy(alpha = 0.6f), fontSize = 11.sp)
                                    Spacer(modifier = Modifier.height(10.dp))

                                    val nonHostMembers = activeMembers.filter { it.uid != room.hostId }
                                    if (nonHostMembers.isEmpty()) {
                                        Text("No other viewers currently in this room.", color = Color.Gray, fontSize = 11.sp)
                                    } else {
                                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            nonHostMembers.forEach { member ->
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .background(Color(0xFF12151E), RoundedCornerShape(10.dp))
                                                        .border(0.6.dp, Color.White.copy(alpha = 0.06f), RoundedCornerShape(10.dp))
                                                        .padding(8.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                        AsyncImage(
                                                            model = member.photoUrl,
                                                            contentDescription = null,
                                                            modifier = Modifier.size(32.dp).clip(CircleShape),
                                                            contentScale = ContentScale.Crop
                                                        )
                                                        Spacer(modifier = Modifier.width(8.dp))
                                                        Column {
                                                            Text(member.name, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                                            Text(member.tier, color = BrandGold, fontSize = 9.sp)
                                                        }
                                                    }

                                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                        OutlinedButton(
                                                            onClick = {
                                                                val targetVip = member.vipLevel
                                                                val isTargetFounder = member.isFounder
                                                                if ((isTargetFounder || targetVip >= 4) && !currentUser.isFounder()) {
                                                                    val title = if (isTargetFounder) "Founder 👑" else "VIP $targetVip 🛡️"
                                                                    Toast.makeText(context, "🛡️ $title has Sovereign Immunity. Cannot kick!", Toast.LENGTH_SHORT).show()
                                                                } else {
                                                                    db.collection("rooms").document(room.id)
                                                                        .collection("members").document(member.uid).delete()
                                                                    db.collection("rooms").document(room.id)
                                                                        .update("kickedUserIds", FieldValue.arrayUnion(member.uid))
                                                                    Toast.makeText(context, "${member.name} removed.", Toast.LENGTH_SHORT).show()
                                                                }
                                                            },
                                                            border = BorderStroke(1.dp, Color(0xFFFFB74D).copy(alpha = 0.6f)),
                                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                                            modifier = Modifier.height(28.dp)
                                                        ) {
                                                            Text("Kick", color = Color(0xFFFFB74D), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                                        }

                                                        Button(
                                                            onClick = {
                                                                val targetVip = member.vipLevel
                                                                val isTargetFounder = member.isFounder
                                                                if ((isTargetFounder || targetVip >= 4) && !currentUser.isFounder()) {
                                                                    val title = if (isTargetFounder) "Founder 👑" else "VIP $targetVip 🛡️"
                                                                    Toast.makeText(context, "🛡️ $title has Sovereign Immunity. Cannot ban!", Toast.LENGTH_SHORT).show()
                                                                } else {
                                                                    db.collection("rooms").document(room.id)
                                                                        .collection("members").document(member.uid).delete()
                                                                    db.collection("rooms").document(room.id)
                                                                        .update("bannedUserIds", FieldValue.arrayUnion(member.uid))
                                                                    Toast.makeText(context, "${member.name} banned.", Toast.LENGTH_SHORT).show()
                                                                }
                                                            },
                                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF8C2424)),
                                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                                            modifier = Modifier.height(28.dp)
                                                        ) {
                                                            Text("Ban", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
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

                    if (!isHost) {
                        item {
                            Text(
                                text = "You are watching as an audience viewer in this HD live broadcast.",
                                color = Color.LightGray,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(8.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
