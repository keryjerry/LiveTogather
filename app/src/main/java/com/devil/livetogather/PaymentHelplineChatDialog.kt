package com.devil.livetogather

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.google.firebase.storage.FirebaseStorage
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class SupportChatMessage(
    val id: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val senderRole: String = "user",
    val text: String = "",
    val imageUrl: String = "",
    val timestamp: Long = 0L
)

private val PAYMENT_ISSUE_OPTIONS = listOf(
    "Payment Failed / Amount Deducted",
    "Withdrawal Pending / Not Received",
    "Incorrect Payout Amount",
    "UPI / Bank Details Issue",
    "VIP / Subscription Not Activated",
    "Refund / Double Payment Request"
)

@Composable
fun PaymentHelplineChatDialog(
    currentUser: UserProfile,
    db: FirebaseFirestore,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val chatOwnerUid = remember(currentUser.uid) {
        FirebaseAuth.getInstance().currentUser?.uid?.takeIf { it.isNotBlank() } ?: currentUser.uid
    }
    val displayUserId = remember(currentUser.userId, chatOwnerUid) {
        currentUser.userId.ifBlank { chatOwnerUid }
    }
    var isAgentOnline by remember { mutableStateOf(false) }
    var autoReplyEnabled by remember { mutableStateOf(true) }
    var autoReplyMessage by remember {
        mutableStateOf("Thank you for contacting LiveTogather Helpline! No support agent is available right now. Please wait — an agent will reply shortly.")
    }
    var selectedIssue by remember { mutableStateOf("") }
    var messageInput by remember { mutableStateOf("") }
    var isSending by remember { mutableStateOf(false) }
    var isUploadingPhoto by remember { mutableStateOf(false) }
    val messages = remember { mutableStateListOf<SupportChatMessage>() }
    val listState = rememberLazyListState()
    val timeFormatter = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()) }

    // Real-time listener for Agent Availability & Automation Settings
    DisposableEffect(Unit) {
        val reg = db.collection("support_settings").document("helpline")
            .addSnapshotListener { snap, _ ->
                if (snap != null && snap.exists()) {
                    isAgentOnline = snap.getBoolean("isAgentOnline") ?: false
                    autoReplyEnabled = snap.getBoolean("autoReplyEnabled") ?: true
                    val customMsg = snap.getString("autoReplyMessage")
                    if (!customMsg.isNullOrBlank()) autoReplyMessage = customMsg
                }
            }
        onDispose { reg.remove() }
    }

    // Real-time listener for User's Helpline Chat Messages
    DisposableEffect(chatOwnerUid) {
        if (chatOwnerUid.isBlank()) return@DisposableEffect onDispose {}
        val chatDocRef = db.collection("support_chats").document(chatOwnerUid)
        val chatReg = chatDocRef.addSnapshotListener { snap, _ ->
            if (snap != null && snap.exists()) {
                val cat = snap.getString("issueCategory")
                if (!cat.isNullOrBlank() && selectedIssue.isBlank()) {
                    selectedIssue = cat
                }
            }
        }
        val msgReg = chatDocRef.collection("messages")
            .addSnapshotListener { snap, _ ->
                if (snap != null) {
                    val loaded = snap.documents.map { d ->
                        SupportChatMessage(
                            id = d.id,
                            senderId = d.getString("senderId") ?: "",
                            senderName = d.getString("senderName") ?: "",
                            senderRole = d.getString("senderRole") ?: "user",
                            text = d.getString("text") ?: "",
                            imageUrl = d.getString("imageUrl") ?: d.getString("mediaUrl") ?: d.getString("photoUrl") ?: "",
                            timestamp = d.getLong("timestamp") ?: 0L
                        )
                    }.sortedBy { it.timestamp }
                    messages.clear()
                    messages.addAll(loaded)
                }
            }
        onDispose {
            chatReg.remove()
            msgReg.remove()
        }
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    fun sendUserMessage(text: String, issueTag: String = selectedIssue, imageUrl: String = "") {
        val trimmed = text.trim()
        if ((trimmed.isBlank() && imageUrl.isBlank()) || chatOwnerUid.isBlank() || isSending) return
        isSending = true
        val now = System.currentTimeMillis()
        val chatRef = db.collection("support_chats").document(chatOwnerUid)
        val activeCategory = issueTag.ifBlank { "Payment Issue" }
        val userEmail = FirebaseAuth.getInstance().currentUser?.email ?: ""
        val previewMsg = when {
            trimmed.isNotBlank() && imageUrl.isNotBlank() -> "📷 $trimmed"
            imageUrl.isNotBlank() -> "📷 Shared a screenshot / photo"
            else -> trimmed
        }

        val threadUpdate = hashMapOf<String, Any>(
            "userId" to chatOwnerUid,
            "displayUserId" to displayUserId,
            "userName" to currentUser.name.ifBlank { "User" },
            "userPhoto" to currentUser.photo,
            "userEmail" to userEmail,
            "issueCategory" to activeCategory,
            "status" to if (isAgentOnline) "OPEN" else "WAITING",
            "lastMessage" to previewMsg,
            "lastSenderRole" to "user",
            "unreadByAdmin" to FieldValue.increment(1),
            "updatedAt" to now
        )

        val msgPayload = hashMapOf<String, Any>(
            "senderId" to chatOwnerUid,
            "senderName" to currentUser.name.ifBlank { "User" },
            "senderRole" to "user",
            "text" to trimmed,
            "timestamp" to now
        )
        if (imageUrl.isNotBlank()) {
            msgPayload["imageUrl"] = imageUrl
            msgPayload["mediaType"] = "image"
        }

        chatRef.set(threadUpdate, SetOptions.merge())
            .addOnSuccessListener {
                chatRef.collection("messages").add(msgPayload)
                    .addOnSuccessListener {
                        if (!isAgentOnline && autoReplyEnabled) {
                            val botNow = now + 250L
                            val botPayload = hashMapOf(
                                "senderId" to chatOwnerUid,
                                "senderName" to "Helpline Auto-Assistant",
                                "senderRole" to "bot",
                                "text" to autoReplyMessage,
                                "timestamp" to botNow
                            )
                            chatRef.collection("messages").add(botPayload)
                            chatRef.set(
                                mapOf(
                                    "status" to "WAITING",
                                    "lastMessage" to autoReplyMessage,
                                    "lastSenderRole" to "bot",
                                    "autoRepliedAt" to botNow,
                                    "updatedAt" to botNow
                                ),
                                SetOptions.merge()
                            )
                        }
                        messageInput = ""
                        isSending = false
                        keyboardController?.hide()
                    }
                    .addOnFailureListener { e ->
                        isSending = false
                        Toast.makeText(context, "Message error: ${e.message}", Toast.LENGTH_SHORT).show()
                    }
            }
            .addOnFailureListener { e ->
                isSending = false
                Toast.makeText(context, "Failed to send: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri == null || chatOwnerUid.isBlank() || isUploadingPhoto) return@rememberLauncherForActivityResult
        isUploadingPhoto = true
        Toast.makeText(context, "Uploading screenshot...", Toast.LENGTH_SHORT).show()
        val storageRef = FirebaseStorage.getInstance().reference
            .child("support_chats/$chatOwnerUid/img_${System.currentTimeMillis()}.jpg")
        storageRef.putFile(uri)
            .continueWithTask { task ->
                if (!task.isSuccessful) {
                    throw task.exception ?: Exception("Upload failed")
                }
                storageRef.downloadUrl
            }
            .addOnSuccessListener { downloadUri ->
                isUploadingPhoto = false
                val caption = messageInput.trim()
                sendUserMessage(text = caption, issueTag = selectedIssue, imageUrl = downloadUri.toString())
            }
            .addOnFailureListener { e ->
                isUploadingPhoto = false
                Toast.makeText(context, "Photo upload failed: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.65f))
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 10.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                color = Color(0xFF0D0A16),
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.dp, Color(0xFF2A2244)),
                modifier = Modifier.fillMaxSize()
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Header
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF151024))
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF8B5CF6).copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SupportAgent,
                                    contentDescription = "Payment Helpline",
                                    tint = Color(0xFF22D3EE),
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "💳 Payment Helpline",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                )
                                Text(
                                    text = if (isAgentOnline) "🟢 Support Agent Online" else "🟡 Agents Offline • Auto-Wait Active",
                                    color = if (isAgentOnline) Color(0xFF34D399) else Color(0xFFFBBF24),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                        }
                    }

                    // 6 Payment Issue Quick-Tap Options
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF120E1E))
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = "Select payment issue (${currentUser.name.ifBlank { "User" }} • ID: $displayUserId):",
                            color = Color(0xFFCBD5E1),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(PAYMENT_ISSUE_OPTIONS) { option ->
                                val isSelected = selectedIssue == option
                                Surface(
                                    color = if (isSelected) Color(0xFF7C3AED) else Color(0xFF1B152D),
                                    shape = RoundedCornerShape(16.dp),
                                    border = BorderStroke(
                                        1.dp,
                                        if (isSelected) Color(0xFFA78BFA) else Color(0xFF2E254B)
                                    ),
                                    modifier = Modifier.clickable {
                                        selectedIssue = option
                                        sendUserMessage("Need help with: $option", option)
                                    }
                                ) {
                                    Text(
                                        text = option,
                                        color = Color.White,
                                        fontSize = 11.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Full Scrollable Real-Time Messages Feed
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (messages.isEmpty()) {
                            item {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 36.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "Tap any payment issue above or type your message below to connect with our Payment Helpline.",
                                        color = Color(0xFF94A3B8),
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        } else {
                            items(messages, key = { it.id }) { msg ->
                                val isUser = msg.senderRole == "user"
                                val isBot = msg.senderRole == "bot"
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
                                ) {
                                    Surface(
                                        color = when {
                                            isUser -> Color(0xFF7C3AED)
                                            isBot -> Color(0xFF451A03)
                                            else -> Color(0xFF1E293B)
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        border = if (isBot) BorderStroke(0.8.dp, Color(0xFFF59E0B).copy(alpha = 0.5f)) else null,
                                        modifier = Modifier.widthIn(max = 280.dp)
                                    ) {
                                        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = if (isUser) "You" else msg.senderName.ifBlank { "Support Agent" },
                                                    color = if (isBot) Color(0xFFFCD34D) else Color.White.copy(alpha = 0.72f),
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                if (msg.timestamp > 0L) {
                                                    Spacer(modifier = Modifier.width(8.dp))
                                                    Text(
                                                        text = timeFormatter.format(Date(msg.timestamp)),
                                                        color = Color.White.copy(alpha = 0.55f),
                                                        fontSize = 9.sp
                                                    )
                                                }
                                            }
                                            if (msg.imageUrl.isNotBlank()) {
                                                Spacer(modifier = Modifier.height(6.dp))
                                                AsyncImage(
                                                    model = msg.imageUrl,
                                                    contentDescription = "Shared screenshot",
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .heightIn(min = 120.dp, max = 220.dp)
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .background(Color.Black.copy(alpha = 0.3f))
                                                )
                                            }
                                            if (msg.text.isNotBlank()) {
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text(
                                                    text = msg.text,
                                                    color = Color.White,
                                                    fontSize = 12.5.sp
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Bottom Reply Input (Always stays above keyboard via imePadding)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF151024))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { photoPickerLauncher.launch("image/*") },
                            enabled = !isUploadingPhoto && !isSending,
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF231B38))
                        ) {
                            if (isUploadingPhoto) {
                                CircularProgressIndicator(
                                    color = Color(0xFF22D3EE),
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.AddPhotoAlternate,
                                    contentDescription = "Attach Screenshot or Photo",
                                    tint = Color(0xFF22D3EE),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        OutlinedTextField(
                            value = messageInput,
                            onValueChange = { messageInput = it },
                            placeholder = {
                                Text("Describe your payment issue...", color = Color(0xFF64748B), fontSize = 12.sp)
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(onSend = { sendUserMessage(messageInput) }),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedBorderColor = Color(0xFF8B5CF6),
                                unfocusedBorderColor = Color(0xFF2A2244),
                                focusedContainerColor = Color(0xFF0D0A16),
                                unfocusedContainerColor = Color(0xFF0D0A16)
                            ),
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        IconButton(
                            onClick = { sendUserMessage(messageInput) },
                            enabled = messageInput.isNotBlank() && !isSending,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(if (messageInput.isNotBlank()) Color(0xFF7C3AED) else Color(0xFF2A2244))
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Send",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
