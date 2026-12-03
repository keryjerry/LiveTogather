package com.devil.livetogather

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.util.Base64
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageMetadata
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.io.File

/**
 * Interactive 20-Second Voice Verification Modal.
 * Records real microphone audio (.m4a), supports real MediaPlayer playback,
 * uploads to Firebase Storage, and saves visibility privacy (everyone / friends / only_me).
 */
@Composable
fun VoiceVerificationDialog(
    currentUser: UserProfile,
    db: FirebaseFirestore,
    isMandatory: Boolean = false,
    onDismiss: () -> Unit,
    onVerified: (UserProfile) -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    val prompts = remember(currentUser.name) {
        val displayName = currentUser.name.ifBlank { "LiveTogather Member" }
        listOf(
            "Hi, I'm $displayName. I verify that this is my real voice and authentic profile on LiveTogather.",
            "Welcome to my hangout! This is my real voice, let's chat and connect in live lounges.",
            "I verify my identity on LiveTogather. What you hear is 100% genuine and authentic."
        )
    }

    val localAudioFile = remember(currentUser.uid) {
        val safeUid = currentUser.uid.ifBlank { "local_user" }
        File(context.cacheDir, "voice_verify_$safeUid.m4a")
    }

    val existingRemoteUrl = remember(currentUser.voiceIntroUrl) {
        currentUser.voiceIntroUrl.takeIf {
            it.startsWith("http", ignoreCase = true) || it.startsWith("data:audio/", ignoreCase = true)
        } ?: ""
    }

    var promptIndex by remember { mutableIntStateOf(0) }
    var isRecording by remember { mutableStateOf(false) }
    var hasNewRecording by remember { mutableStateOf(false) }
    var hasSavedAudio by remember { mutableStateOf(existingRemoteUrl.isNotBlank() || localAudioFile.exists()) }
    var isPlaying by remember { mutableStateOf(false) }
    var secondsElapsed by remember { mutableIntStateOf(0) }
    var isSubmitting by remember { mutableStateOf(false) }
    var selectedPrivacy by remember(currentUser.voicePrivacy, currentUser.isVoicePrivate) {
        mutableStateOf(
            when {
                currentUser.voicePrivacy in listOf("everyone", "friends", "only_me") -> currentUser.voicePrivacy
                currentUser.isVoicePrivate -> "only_me"
                else -> "everyone"
            }
        )
    }

    var mediaRecorder by remember { mutableStateOf<MediaRecorder?>(null) }
    var mediaPlayer by remember { mutableStateOf<MediaPlayer?>(null) }

    fun stopRecorderSafely() {
        try {
            mediaRecorder?.apply {
                stop()
                release()
            }
        } catch (_: Exception) {
            try { mediaRecorder?.release() } catch (_: Exception) {}
        }
        mediaRecorder = null
    }

    fun stopPlayerSafely() {
        try {
            mediaPlayer?.apply {
                if (isPlaying) stop()
                release()
            }
        } catch (_: Exception) {}
        mediaPlayer = null
        isPlaying = false
    }

    fun startRealRecording() {
        stopPlayerSafely()
        stopRecorderSafely()
        try {
            if (localAudioFile.exists()) localAudioFile.delete()
            val recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            recorder.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioEncodingBitRate(96000)
                setAudioSamplingRate(44100)
                setOutputFile(localAudioFile.absolutePath)
                prepare()
                start()
            }
            mediaRecorder = recorder
            secondsElapsed = 0
            hasNewRecording = false
            isRecording = true
        } catch (e: Exception) {
            stopRecorderSafely()
            isRecording = false
            Toast.makeText(context, "Mic error: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
        }
    }

    fun togglePlayback() {
        if (isPlaying) {
            stopPlayerSafely()
            return
        }
        val sourcePathOrUrl = when {
            hasNewRecording && localAudioFile.exists() -> localAudioFile.absolutePath
            localAudioFile.exists() && localAudioFile.length() > 100L -> localAudioFile.absolutePath
            existingRemoteUrl.startsWith("data:audio/", ignoreCase = true) -> {
                val base64Part = existingRemoteUrl.substringAfter("base64,", "")
                if (base64Part.isNotBlank()) {
                    try {
                        localAudioFile.writeBytes(Base64.decode(base64Part, Base64.DEFAULT))
                        localAudioFile.absolutePath
                    } catch (_: Exception) {
                        ""
                    }
                } else ""
            }
            existingRemoteUrl.isNotBlank() -> existingRemoteUrl
            else -> ""
        }
        if (sourcePathOrUrl.isBlank()) {
            Toast.makeText(context, "Please record your voice first.", Toast.LENGTH_SHORT).show()
            return
        }
        try {
            stopPlayerSafely()
            val player = MediaPlayer().apply {
                setDataSource(sourcePathOrUrl)
                setOnPreparedListener {
                    it.start()
                    isPlaying = true
                }
                setOnCompletionListener {
                    stopPlayerSafely()
                }
                setOnErrorListener { _, _, _ ->
                    stopPlayerSafely()
                    Toast.makeText(context, "Unable to play voice audio.", Toast.LENGTH_SHORT).show()
                    true
                }
                prepareAsync()
            }
            mediaPlayer = player
        } catch (e: Exception) {
            stopPlayerSafely()
            Toast.makeText(context, "Playback error: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startRealRecording()
        } else {
            Toast.makeText(context, "Microphone permission is required for voice verification.", Toast.LENGTH_LONG).show()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            stopRecorderSafely()
            stopPlayerSafely()
        }
    }

    // Timer loop for recording (up to 20 seconds)
    LaunchedEffect(isRecording) {
        if (isRecording) {
            while (isRecording && secondsElapsed < 20) {
                delay(1000L)
                secondsElapsed++
            }
            if (isRecording && secondsElapsed >= 20) {
                stopRecorderSafely()
                isRecording = false
                hasNewRecording = true
                hasSavedAudio = true
            }
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "VoicePulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (isRecording) 1.25f else 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "PulseScale"
    )

    Dialog(
        onDismissRequest = { if (!isSubmitting && !isMandatory) onDismiss() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = !isMandatory,
            dismissOnClickOutside = !isMandatory
        )
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF130E24)),
            shape = RoundedCornerShape(26.dp),
            border = BorderStroke(1.5.dp, Brush.linearGradient(listOf(Color(0xFFFFD700), Color(0xFF9333EA)))),
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Top Header Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFFFD700).copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("🎙️", fontSize = 16.sp)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = if (isMandatory) "Mandatory Voice Verification" else "Voice Verification",
                                color = Color.White,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Black
                            )
                            Text(
                                text = "Record & save your real voice",
                                color = Color(0xFFA78BFA),
                                fontSize = 10.sp
                            )
                        }
                    }
                    if (!isMandatory) {
                        IconButton(
                            onClick = { if (!isSubmitting) onDismiss() },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.Gray)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Prompt Sentence Card
                Surface(
                    color = Color(0xFF1D1536),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, Color(0xFF3E2C73)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "READ THIS ALOUD:",
                                color = Color(0xFFFFD700),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(enabled = !isRecording && !isSubmitting) {
                                        promptIndex = (promptIndex + 1) % prompts.size
                                    }
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = "Change Prompt", tint = Color(0xFF00E5FF), modifier = Modifier.size(12.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Switch", color = Color(0xFF00E5FF), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "\"${prompts[promptIndex]}\"",
                            color = Color.White,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Medium,
                            lineHeight = 20.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Pulsing Mic Button
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(96.dp)
                ) {
                    if (isRecording) {
                        Box(
                            modifier = Modifier
                                .size(92.dp)
                                .graphicsLayer {
                                    scaleX = pulseScale
                                    scaleY = pulseScale
                                }
                                .clip(CircleShape)
                                .background(Color(0xFFEF4444).copy(alpha = 0.28f))
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    if (isRecording) listOf(Color(0xFFEF4444), Color(0xFFB91C1C))
                                    else listOf(Color(0xFF9333EA), Color(0xFF6B21A8))
                                )
                            )
                            .border(2.dp, Color(0xFFFFD700).copy(alpha = 0.8f), CircleShape)
                            .clickable(enabled = !isSubmitting) {
                                if (isRecording) {
                                    if (secondsElapsed < 2) {
                                        Toast.makeText(context, "Please record at least 2 seconds.", Toast.LENGTH_SHORT).show()
                                    } else {
                                        stopRecorderSafely()
                                        isRecording = false
                                        hasNewRecording = true
                                        hasSavedAudio = true
                                    }
                                } else {
                                    val granted = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.RECORD_AUDIO
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (granted) {
                                        startRealRecording()
                                    } else {
                                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isRecording) Icons.Default.Stop else Icons.Default.Mic,
                            contentDescription = "Record Voice",
                            tint = Color.White,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = when {
                        isRecording -> "Recording: 00:${String.format("%02d", secondsElapsed)} / 00:20 (Tap to Stop)"
                        isPlaying -> "Playing Saved Voice..."
                        hasNewRecording -> "Recorded (${secondsElapsed.coerceAtLeast(2)}s) 🎙️✓"
                        hasSavedAudio -> "Saved Voice Ready — Tap Listen or Re-record"
                        else -> "Tap Microphone to Start Recording"
                    },
                    color = when {
                        isRecording -> Color(0xFFEF4444)
                        hasNewRecording || hasSavedAudio -> Color(0xFF10B981)
                        else -> Color(0xFFE2D6F6)
                    },
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(6.dp))

                LinearProgressIndicator(
                    progress = { (secondsElapsed / 20f).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth(0.75f)
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = if (isRecording) Color(0xFFEF4444) else Color(0xFF7E22CE),
                    trackColor = Color(0xFF26194A)
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Privacy Selector: Everyone / Only Friends / Only Me
                Text(
                    text = "WHO CAN LISTEN TO YOUR VOICE?",
                    color = Color(0xFFA78BFA),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.7.sp
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        "everyone" to "🌐 Everyone",
                        "friends" to "👥 Friends",
                        "only_me" to "🔒 Only Me"
                    ).forEach { (key, label) ->
                        val isSel = selectedPrivacy == key
                        Surface(
                            color = if (isSel) Color(0xFF7E22CE) else Color(0xFF1D1536),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, if (isSel) Color(0xFFFFD700) else Color(0xFF3E2C73)),
                            modifier = Modifier
                                .weight(1f)
                                .clickable(enabled = !isSubmitting) { selectedPrivacy = key }
                        ) {
                            Text(
                                text = label,
                                color = if (isSel) Color.White else Color(0xFFCBD5E1),
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                if (hasNewRecording || hasSavedAudio) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { togglePlayback() },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF26194A)),
                            border = BorderStroke(1.dp, Color(0xFF9333EA)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).height(42.dp)
                        ) {
                            Text(
                                if (isPlaying) "⏹️ Stop" else "▶️ Listen",
                                color = Color.White,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Button(
                            onClick = {
                                val granted = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) startRealRecording() else micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF26194A)),
                            border = BorderStroke(1.dp, Color(0xFF6B7280)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).height(42.dp)
                        ) {
                            Text("🔄 Retake", color = Color.LightGray, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Button(
                        onClick = {
                            if (isRecording) {
                                stopRecorderSafely()
                                isRecording = false
                                hasNewRecording = true
                            }
                            isSubmitting = true
                            coroutineScope.launch {
                                try {
                                    val uid = currentUser.uid.ifBlank {
                                        com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid ?: ""
                                    }
                                    if (uid.isBlank()) throw IllegalStateException("Please sign in again.")

                                    val finalUrl = if (hasNewRecording && localAudioFile.exists() && localAudioFile.length() > 100L) {
                                        uploadVoiceAudioWithFallback(uid, localAudioFile)
                                    } else {
                                        existingRemoteUrl.ifBlank { currentUser.voiceIntroUrl }
                                    }

                                    val dur = if (hasNewRecording) secondsElapsed.coerceAtLeast(2) else currentUser.voiceIntroDuration.coerceAtLeast(5)
                                    val isPriv = selectedPrivacy == "only_me"
                                    val updates = mapOf<String, Any>(
                                        "voiceVerificationStatus" to "verified",
                                        "voiceIntroUrl" to finalUrl,
                                        "voiceIntroDuration" to dur,
                                        "voicePrivacy" to selectedPrivacy,
                                        "isVoicePrivate" to isPriv,
                                        "hasBio" to true
                                    )
                                    db.collection("users").document(uid)
                                        .set(updates, SetOptions.merge())
                                        .await()

                                    val prefs = context.getSharedPreferences("livetogather_user_prefs", Context.MODE_PRIVATE)
                                    prefs.edit()
                                        .putString("profile_voice_verification_status", "verified")
                                        .putString("profile_voice_intro_url", finalUrl)
                                        .putString("profile_voice_privacy", selectedPrivacy)
                                        .apply()

                                    val updatedUser = currentUser.copy(
                                        uid = uid,
                                        voiceVerificationStatus = "verified",
                                        voiceIntroUrl = finalUrl,
                                        voiceIntroDuration = dur,
                                        voicePrivacy = selectedPrivacy,
                                        isVoicePrivate = isPriv
                                    )
                                    onVerified(updatedUser)
                                    Toast.makeText(context, "🎙️ Voice Verification Saved!", Toast.LENGTH_LONG).show()
                                    onDismiss()
                                } catch (e: Exception) {
                                    Toast.makeText(context, "Save failed: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
                                } finally {
                                    isSubmitting = false
                                }
                            }
                        },
                        enabled = !isSubmitting,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isSubmitting) "Saving Voice..." else "Save & Verify Voice 🛡️",
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                } else {
                    Text(
                        text = "🔒 Record at least 2 seconds to verify your voice. You can set who can listen (Everyone, Friends, or Only Me).",
                        color = Color(0xFF9E8FB0),
                        fontSize = 10.5.sp,
                        textAlign = TextAlign.Center,
                        lineHeight = 15.sp
                    )
                }
            }
        }
    }
}

private suspend fun uploadVoiceAudioWithFallback(uid: String, localAudioFile: File): String {
    val fileName = "voice_verifications/$uid/voice_intro_${System.currentTimeMillis()}.m4a"
    val metadata = StorageMetadata.Builder()
        .setContentType("audio/mp4")
        .build()
    val fileUri = Uri.fromFile(localAudioFile)

    val primaryError = try {
        val ref = FirebaseStorage.getInstance().reference.child(fileName)
        ref.putFile(fileUri, metadata).await()
        return ref.downloadUrl.await().toString()
    } catch (e: Exception) {
        e
    }

    try {
        val fallbackRef = FirebaseStorage.getInstance("gs://livetogather-ac204.appspot.com")
            .reference
            .child(fileName)
        fallbackRef.putFile(fileUri, metadata).await()
        return fallbackRef.downloadUrl.await().toString()
    } catch (_: Exception) {
        // Ignore and fall back to inline Data URI if Storage bucket is not provisioned yet.
    }

    val bytes = localAudioFile.readBytes()
    if (bytes.size <= 650_000) {
        return "data:audio/mp4;base64,${Base64.encodeToString(bytes, Base64.NO_WRAP)}"
    }
    throw primaryError
}
