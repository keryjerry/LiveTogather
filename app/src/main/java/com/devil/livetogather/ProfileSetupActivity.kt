package com.devil.livetogather

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.util.*

private val DarkBackground = Color(0xFF0B090A)
private val CardBackground = Color(0xFF161214)
private val CoralAccent = Color(0xFFFF5E62)
private val OrangeAccent = Color(0xFFFF9966)
private val GoldAccent = Color(0xFFFFD700)
private val BorderColor = Color(0xFF2A2226)

class ProfileSetupActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Fast Check: if profile already exists in Firestore for this user, jump straight to MainActivity
        val auth = FirebaseAuth.getInstance()
        val user = auth.currentUser
        if (user != null) {
            val db = FirebaseFirestore.getInstance()
            val prefs = getSharedPreferences("livetogather_user_prefs", Context.MODE_PRIVATE)
            db.collection("users").document(user.uid).get(com.google.firebase.firestore.Source.SERVER)
                .addOnSuccessListener { doc ->
                    if (doc != null && doc.exists()) {
                        val profile = parseUserProfileFromDoc(doc)
                        if (profile.name.isNotBlank() && profile.voiceVerificationStatus == "verified") {
                            saveProfileToPrefs(prefs, profile)
                            val intent = Intent(this@ProfileSetupActivity, MainActivity::class.java)
                            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                            startActivity(intent)
                            finish()
                        }
                    }
                }
        }

        val imageLoader = coil.ImageLoader.Builder(this)
            .components {
                add(DataUriFetcher.Factory(this@ProfileSetupActivity))
                add(DataUriFetcher.StringFactory(this@ProfileSetupActivity))
            }
            .build()
        coil.Coil.setImageLoader(imageLoader)

        setContent {
            ProfileSetupScreen(
                onComplete = {
                    val intent = Intent(this@ProfileSetupActivity, MainActivity::class.java)
                    intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                    startActivity(intent)
                    finish()
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProfileSetupScreen(onComplete: () -> Unit) {
    val context = LocalContext.current
    val auth = remember { FirebaseAuth.getInstance() }
    val db = remember { FirebaseFirestore.getInstance() }
    val prefs = remember { context.getSharedPreferences("livetogather_user_prefs", Context.MODE_PRIVATE) }
    val coroutineScope = rememberCoroutineScope()

    val currentUid = auth.currentUser?.uid ?: prefs.getString("user_uid", "user_${UUID.randomUUID().toString().take(8)}") ?: ""
    val deviceId = remember {
        try {
            Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID) ?: ""
        } catch (e: Exception) {
            ""
        }
    }

    val initialName = auth.currentUser?.displayName ?: prefs.getString("profile_name", "") ?: ""
    val initialPhoto = auth.currentUser?.photoUrl?.toString() ?: prefs.getString("profile_photo", "https://images.unsplash.com/photo-1534528741775-53994a69daeb?auto=format&fit=crop&w=800&q=80") ?: ""

    var name by remember { mutableStateOf(initialName) }
    var ageText by remember { mutableStateOf(prefs.getInt("profile_age", 24).toString()) }
    var gender by remember { mutableStateOf(prefs.getString("profile_gender", "Woman") ?: "Woman") }
    var city by remember { mutableStateOf(prefs.getString("profile_city", "Kolkata") ?: "Kolkata") }
    var bio by remember { mutableStateOf(prefs.getString("profile_bio", "Love late-night coffee and spontaneous road trips 🚗") ?: "") }
    var interestedIn by remember { mutableStateOf(prefs.getString("profile_interested_in", "Everyone") ?: "Everyone") }
    var password by remember { mutableStateOf("") }
    var isPasswordVisible by remember { mutableStateOf(false) }
    var photoUrl by remember { mutableStateOf(initialPhoto) }
    var localAvatarUri by remember { mutableStateOf<Uri?>(null) }
    var isSaving by remember { mutableStateOf(false) }
    var isUploadingPhoto by remember { mutableStateOf(false) }
    var isDetectingGps by remember { mutableStateOf(false) }
    var showAvatarPickerDialog by remember { mutableStateOf(false) }
    var voiceVerified by remember { mutableStateOf(false) }
    var voiceIntroUrl by remember { mutableStateOf("") }
    var voiceIntroDuration by remember { mutableIntStateOf(20) }
    var voicePrivacy by remember { mutableStateOf("everyone") }
    var showMandatoryVoiceModal by remember { mutableStateOf(false) }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val fineGranted = permissions[android.Manifest.permission.ACCESS_FINE_LOCATION] == true
        val coarseGranted = permissions[android.Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (fineGranted || coarseGranted) {
            isDetectingGps = true
            coroutineScope.launch(Dispatchers.IO) {
                try {
                    val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as? android.location.LocationManager
                    val loc = if (androidx.core.content.ContextCompat.checkSelfPermission(context, android.Manifest.permission.ACCESS_FINE_LOCATION) == android.content.pm.PackageManager.PERMISSION_GRANTED) {
                        locationManager?.getLastKnownLocation(android.location.LocationManager.GPS_PROVIDER)
                            ?: locationManager?.getLastKnownLocation(android.location.LocationManager.NETWORK_PROVIDER)
                    } else {
                        locationManager?.getLastKnownLocation(android.location.LocationManager.NETWORK_PROVIDER)
                    }
                    if (loc != null) {
                        val geocoder = android.location.Geocoder(context, Locale.getDefault())
                        @Suppress("DEPRECATION")
                        val addresses = geocoder.getFromLocation(loc.latitude, loc.longitude, 1)
                        if (!addresses.isNullOrEmpty()) {
                            val addr = addresses[0]
                            val locality = addr.locality ?: addr.subAdminArea ?: addr.adminArea
                            val subLocality = addr.subLocality ?: addr.featureName ?: locality
                            withContext(Dispatchers.Main) {
                                if (!locality.isNullOrBlank()) {
                                    city = if (!subLocality.isNullOrBlank() && subLocality != locality) {
                                        "$subLocality, $locality"
                                    } else {
                                        locality
                                    }
                                    Toast.makeText(context, "📍 Detected: $city", Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                    }
                } catch (e: Exception) {
                    // silently handle
                } finally {
                    withContext(Dispatchers.Main) {
                        isDetectingGps = false
                    }
                }
            }
        }
    }

    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val isKeyboardOpen = WindowInsets.isImeVisible

    // Intercept back press when keyboard is open: dismiss keyboard & clear focus instead of exiting or falling back
    BackHandler(enabled = isKeyboardOpen) {
        keyboardController?.hide()
        focusManager.clearFocus()
    }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            localAvatarUri = uri
            photoUrl = uri.toString()
            isUploadingPhoto = true
            coroutineScope.launch(Dispatchers.IO) {
                try {
                    val firestoreDataUri = ImageUploadManager.convertImageToFirestoreDataUri(context, uri)
                    if (!firestoreDataUri.isNullOrBlank()) {
                        withContext(Dispatchers.Main) {
                            photoUrl = firestoreDataUri
                            Toast.makeText(context, "Photo uploaded! 📸", Toast.LENGTH_SHORT).show()
                        }
                    }
                } catch (e: Exception) {
                    withContext(Dispatchers.Main) {
                        Toast.makeText(context, "Failed to compress image, using original", Toast.LENGTH_SHORT).show()
                    }
                } finally {
                    withContext(Dispatchers.Main) {
                        isUploadingPhoto = false
                    }
                }
            }
        }
    }

    Scaffold(
        containerColor = DarkBackground,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Complete Your Profile",
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Black
                        )
                        Text(
                            text = "Step 2: Setup your public identity",
                            color = CoralAccent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                },
                actions = {
                    if (isKeyboardOpen) {
                        Button(
                            onClick = {
                                keyboardController?.hide()
                                focusManager.clearFocus()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = CoralAccent),
                            shape = RoundedCornerShape(20.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                            modifier = Modifier.height(30.dp)
                        ) {
                            Text("Done ⌨️", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = CardBackground,
                    titleContentColor = Color.White
                )
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .imePadding()
                .navigationBarsPadding()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    keyboardController?.hide()
                    focusManager.clearFocus()
                }
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Avatar Selector with Camera Badge
            Box(contentAlignment = Alignment.Center) {
                Box(
                    modifier = Modifier
                        .size(110.dp)
                        .clip(CircleShape)
                        .border(3.dp, Brush.horizontalGradient(listOf(CoralAccent, OrangeAccent)), CircleShape)
                        .padding(4.dp)
                ) {
                    AsyncImage(
                        model = localAvatarUri ?: photoUrl.ifEmpty { "https://images.unsplash.com/photo-1534528741775-53994a69daeb?auto=format&fit=crop&w=800&q=80" },
                        contentDescription = "Profile Photo",
                        imageLoader = coil.Coil.imageLoader(context),
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape),
                        contentScale = ContentScale.Crop
                    )
                }

                if (isUploadingPhoto) {
                    Box(
                        modifier = Modifier
                            .size(110.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.6f)),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = CoralAccent, modifier = Modifier.size(32.dp))
                    }
                }

                IconButton(
                    onClick = { showAvatarPickerDialog = true },
                    modifier = Modifier
                        .size(36.dp)
                        .align(Alignment.BottomEnd)
                        .background(CoralAccent, CircleShape)
                        .border(2.dp, DarkBackground, CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Default.CameraAlt,
                        contentDescription = "Change Photo",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF1E1E2F))
                    .clickable { showAvatarPickerDialog = true }
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text("👑", fontSize = 12.sp)
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Tap to choose from 20 HD Luxury Studio Avatars",
                    color = Color(0xFFFFD700),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            // Setup Form Card
            Card(
                colors = CardDefaults.cardColors(containerColor = CardBackground),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, BorderColor),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Display Name") },
                        placeholder = { Text("e.g. Maya") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CoralAccent,
                            unfocusedBorderColor = BorderColor,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedLabelColor = CoralAccent,
                            unfocusedLabelColor = Color.Gray
                        )
                    )

                    OutlinedTextField(
                        value = ageText,
                        onValueChange = { ageText = it.filter { ch -> ch.isDigit() }.take(2) },
                        label = { Text("Age (18+)") },
                        placeholder = { Text("24") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                        keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CoralAccent,
                            unfocusedBorderColor = BorderColor,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedLabelColor = CoralAccent,
                            unfocusedLabelColor = Color.Gray
                        )
                    )

                    // Gender Selection
                    Column {
                        Text("I am a:", color = Color.Gray, fontSize = 12.sp)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            listOf("Woman", "Man", "Non-binary").forEach { opt ->
                                val selected = gender == opt
                                Surface(
                                    color = if (selected) CoralAccent.copy(alpha = 0.2f) else DarkBackground,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, if (selected) CoralAccent else BorderColor),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable {
                                            keyboardController?.hide()
                                            focusManager.clearFocus()
                                            gender = opt
                                        }
                                ) {
                                    Text(
                                        text = opt,
                                        color = if (selected) CoralAccent else Color.LightGray,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                        fontSize = 12.sp,
                                        modifier = Modifier.padding(vertical = 10.dp),
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                    )
                                }
                            }
                        }
                    }

                    // Interested In
                    Column {
                        Text("Looking to meet:", color = Color.Gray, fontSize = 12.sp)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            listOf("Women", "Men", "Everyone").forEach { opt ->
                                val selected = interestedIn == opt
                                Surface(
                                    color = if (selected) OrangeAccent.copy(alpha = 0.2f) else DarkBackground,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, if (selected) OrangeAccent else BorderColor),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable {
                                            keyboardController?.hide()
                                            focusManager.clearFocus()
                                            interestedIn = opt
                                        }
                                ) {
                                    Text(
                                        text = opt,
                                        color = if (selected) OrangeAccent else Color.LightGray,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                        fontSize = 12.sp,
                                        modifier = Modifier.padding(vertical = 10.dp),
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                    )
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = city,
                        onValueChange = { city = it },
                        label = { Text("City / Neighborhood") },
                        placeholder = { Text("Kolkata") },
                        trailingIcon = {
                            IconButton(
                                onClick = {
                                    locationPermissionLauncher.launch(
                                        arrayOf(
                                            android.Manifest.permission.ACCESS_FINE_LOCATION,
                                            android.Manifest.permission.ACCESS_COARSE_LOCATION
                                        )
                                    )
                                }
                            ) {
                                if (isDetectingGps) {
                                    CircularProgressIndicator(color = CoralAccent, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.MyLocation,
                                        contentDescription = "Auto-Detect GPS",
                                        tint = CoralAccent
                                    )
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CoralAccent,
                            unfocusedBorderColor = BorderColor,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedLabelColor = CoralAccent,
                            unfocusedLabelColor = Color.Gray
                        )
                    )

                    OutlinedTextField(
                        value = bio,
                        onValueChange = { bio = it },
                        label = { Text("About You (Bio)") },
                        placeholder = { Text("Love late night drives & deep conversations...") },
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 3,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = {
                            keyboardController?.hide()
                            focusManager.clearFocus()
                        }),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CoralAccent,
                            unfocusedBorderColor = BorderColor,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedLabelColor = CoralAccent,
                            unfocusedLabelColor = Color.Gray
                        )
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    val hasExistingPasswordProvider = remember {
                        auth.currentUser?.providerData?.any { it.providerId == "password" } == true
                    }
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = {
                            Text(
                                if (hasExistingPasswordProvider) "Login Password (Optional — Already Set) 🔒"
                                else "Create Login Password (Mandatory) 🔒"
                            )
                        },
                        placeholder = { Text("Minimum 6 characters") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        visualTransformation = if (isPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { isPasswordVisible = !isPasswordVisible }) {
                                Icon(
                                    imageVector = if (isPasswordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                    contentDescription = if (isPasswordVisible) "Hide password" else "Show password",
                                    tint = Color.Gray
                                )
                            }
                        },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(onDone = {
                            keyboardController?.hide()
                            focusManager.clearFocus()
                        }),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = if (password.trim().length >= 6) Color(0xFF10B981) else Color(0xFF8B5CF6),
                            unfocusedBorderColor = if (password.trim().length >= 6) Color(0xFF10B981).copy(alpha = 0.7f) else BorderColor,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedLabelColor = if (password.trim().length >= 6) Color(0xFF10B981) else Color(0xFF8B5CF6),
                            unfocusedLabelColor = Color.Gray
                        )
                    )
                }
            }

            if (isKeyboardOpen) {
                OutlinedButton(
                    onClick = {
                        keyboardController?.hide()
                        focusManager.clearFocus()
                    },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = CoralAccent),
                    border = BorderStroke(1.dp, CoralAccent.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(50),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text("⌨️ Hide Keyboard To View All Options", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            // Mandatory Voice Verification Step
            Surface(
                color = if (voiceVerified) Color(0xFF0F291E) else Color(0xFF1F1426),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.2.dp, if (voiceVerified) Color(0xFF10B981) else GoldAccent.copy(alpha = 0.7f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showMandatoryVoiceModal = true }
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (voiceVerified) "🎙️ Voice Verified & Saved ✓" else "🎙️ Voice Verification (Mandatory)",
                            color = if (voiceVerified) Color(0xFF34D399) else GoldAccent,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (voiceVerified) "Tap to listen or change privacy ($voicePrivacy)" else "Record & save your voice before entering LiveTogether",
                            color = Color(0xFFCBD5E1),
                            fontSize = 11.5.sp
                        )
                    }
                    Surface(
                        color = if (voiceVerified) Color(0xFF10B981) else CoralAccent,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = if (voiceVerified) "Saved" else "Record",
                            color = Color.White,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            if (showMandatoryVoiceModal) {
                VoiceVerificationDialog(
                    currentUser = UserProfile(
                        uid = currentUid,
                        name = name.ifBlank { "Member" },
                        voiceVerificationStatus = if (voiceVerified) "verified" else "unverified",
                        voiceIntroUrl = voiceIntroUrl,
                        voiceIntroDuration = voiceIntroDuration,
                        voicePrivacy = voicePrivacy,
                        isVoicePrivate = voicePrivacy == "only_me"
                    ),
                    db = db,
                    isMandatory = !voiceVerified,
                    onDismiss = { showMandatoryVoiceModal = false },
                    onVerified = { updated ->
                        voiceVerified = true
                        voiceIntroUrl = updated.voiceIntroUrl
                        voiceIntroDuration = updated.voiceIntroDuration
                        voicePrivacy = updated.voicePrivacy
                        showMandatoryVoiceModal = false
                    }
                )
            }

            // Complete Setup Button
            Button(
                onClick = {
                    if (name.isBlank()) {
                        Toast.makeText(context, "Please enter your name", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    val ageVal = ageText.toIntOrNull() ?: 24
                    if (ageVal < 18) {
                        Toast.makeText(context, "You must be 18+ to use LiveTogether", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    val hasPasswordProvider = auth.currentUser?.providerData?.any { it.providerId == "password" } == true
                    if (!hasPasswordProvider && password.trim().length < 6) {
                        Toast.makeText(context, "Please enter a login password (min 6 characters) 🔒", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    if (isUploadingPhoto) {
                        Toast.makeText(context, "Optimizing photo, please wait a moment...", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    if (!voiceVerified) {
                        Toast.makeText(context, "🎙️ Mandatory: Please record & save your Voice Verification first!", Toast.LENGTH_LONG).show()
                        showMandatoryVoiceModal = true
                        return@Button
                    }

                    val targetName = name.trim()
                    val targetNameLower = targetName.lowercase()

                    coroutineScope.launch {
                        isSaving = true
                        val effectiveUid = auth.currentUser?.uid
                            ?: prefs.getString("user_uid", null)
                            ?: currentUid.ifBlank { "user_${UUID.randomUUID().toString().take(8)}" }

                        // Check if name is already taken in Firestore
                        try {
                            val existingDocs = db.collection("users")
                                .whereEqualTo("nameLower", targetNameLower)
                                .get()
                                .await()
                            val isTaken = existingDocs.documents.any { it.id != effectiveUid } ||
                                try {
                                    val exactDocs = db.collection("users")
                                        .whereEqualTo("name", targetName)
                                        .get()
                                        .await()
                                    exactDocs.documents.any { it.id != effectiveUid }
                                } catch (_: Exception) { false }

                            if (isTaken) {
                                Toast.makeText(context, "This name is already in use, try different.", Toast.LENGTH_LONG).show()
                                isSaving = false
                                return@launch
                            }
                        } catch (e: Exception) {
                            android.util.Log.w("ProfileSetup", "Unique name check error: ${e.message}")
                        }

                        try {
                            auth.currentUser?.updatePassword(password.trim())
                        } catch (e: Exception) {
                            android.util.Log.w("ProfileSetup", "updatePassword error: ${e.message}")
                        }

                        val generatedUserId = (10000000..99999999).random().toString()
                        val initialProfile = UserProfile(
                            uid = effectiveUid,
                            userId = generatedUserId,
                            email = auth.currentUser?.email?.trim() ?: prefs.getString("profile_email", "") ?: "",
                            deviceId = deviceId.ifBlank { WelcomeBonusManager.getDeviceId(context) },
                            name = targetName,
                            nameLower = targetNameLower,
                            age = ageVal,
                            gender = gender,
                            city = city.trim(),
                            photo = photoUrl,
                            bio = bio.trim(),
                            interestedIn = interestedIn,
                            isLocationSet = true,
                            locationName = city.trim(),
                            plan = "Free",
                            dailySwipeCount = 0,
                            lastSwipeDate = "",
                            hostTrialStartDate = System.currentTimeMillis(),
                            hasPasswordSet = true,
                            emailPrivacy = "only_me",
                            voiceVerificationStatus = "verified",
                            voiceIntroUrl = voiceIntroUrl,
                            voiceIntroDuration = voiceIntroDuration,
                            voicePrivacy = voicePrivacy,
                            isVoicePrivate = (voicePrivacy == "only_me")
                        )

                        // Single Device & IP Verification for First-Time Welcome Bonus
                        val profile = WelcomeBonusManager.checkAndApplyWelcomeBonus(context, effectiveUid, initialProfile)

                        // 1. Immediately persist to SharedPreferences (instant & offline safe)
                        saveProfileToPrefs(prefs, profile)
                        prefs.edit().putString("user_uid", effectiveUid).apply()

                        // 2. Persist to Firebase Firestore BEFORE entering MainActivity so name & uid are guaranteed live
                        // Note: Exclude restricted admin/VIP/monetization keys when updating an existing doc (e.g. created during Voice Verification)
                        var syncedToFirestore = false
                        val safeCoreMap = hashMapOf<String, Any>(
                            "uid" to profile.uid,
                            "userId" to profile.userId,
                            "email" to profile.email,
                            "deviceId" to profile.deviceId,
                            "name" to profile.name,
                            "nameLower" to profile.nameLower,
                            "age" to profile.age,
                            "gender" to profile.gender,
                            "city" to profile.city,
                            "photo" to profile.photo,
                            "bio" to profile.bio,
                            "interestedIn" to profile.interestedIn,
                            "isLocationSet" to profile.isLocationSet,
                            "locationName" to profile.locationName,
                            "plan" to profile.plan,
                            "dailySwipeCount" to profile.dailySwipeCount,
                            "lastSwipeDate" to profile.lastSwipeDate,
                            "hostTrialStartDate" to profile.hostTrialStartDate,
                            "hasPasswordSet" to profile.hasPasswordSet,
                            "emailPrivacy" to profile.emailPrivacy,
                            "voiceVerificationStatus" to profile.voiceVerificationStatus,
                            "voiceIntroUrl" to profile.voiceIntroUrl,
                            "voiceIntroDuration" to profile.voiceIntroDuration,
                            "voicePrivacy" to profile.voicePrivacy,
                            "isVoicePrivate" to profile.isVoicePrivate,
                            "diamonds" to profile.diamonds,
                            "coins" to profile.coins,
                            "activeFrame" to profile.activeFrame,
                            "ownedFrames" to profile.ownedFrames,
                            "vipTrialStartDate" to profile.vipTrialStartDate,
                            "vipTrialExpiryDate" to profile.vipTrialExpiryDate,
                            "createdAt" to System.currentTimeMillis(),
                            "hasClaimedWelcomeBonus" to profile.hasClaimedWelcomeBonus,
                            "signupIpAddress" to profile.signupIpAddress
                        )
                        try {
                            db.collection("users").document(effectiveUid)
                                .set(safeCoreMap, SetOptions.merge())
                                .await()
                            syncedToFirestore = true
                            android.util.Log.d("ProfileSetup", "Firestore profile created/updated successfully")
                        } catch (e: Exception) {
                            android.util.Log.w("ProfileSetup", "Primary Firestore profile write failed, retrying clean base profile: ${e.message}")
                            try {
                                val minimalSafeMap = hashMapOf<String, Any>(
                                    "uid" to profile.uid,
                                    "userId" to profile.userId,
                                    "email" to profile.email,
                                    "deviceId" to profile.deviceId,
                                    "name" to profile.name,
                                    "nameLower" to profile.nameLower,
                                    "age" to profile.age,
                                    "gender" to profile.gender,
                                    "city" to profile.city,
                                    "photo" to profile.photo,
                                    "bio" to profile.bio,
                                    "interestedIn" to profile.interestedIn,
                                    "isLocationSet" to profile.isLocationSet,
                                    "locationName" to profile.locationName,
                                    "hasPasswordSet" to profile.hasPasswordSet,
                                    "emailPrivacy" to profile.emailPrivacy,
                                    "voiceVerificationStatus" to profile.voiceVerificationStatus,
                                    "voiceIntroUrl" to profile.voiceIntroUrl,
                                    "voiceIntroDuration" to profile.voiceIntroDuration,
                                    "voicePrivacy" to profile.voicePrivacy,
                                    "isVoicePrivate" to profile.isVoicePrivate,
                                    "createdAt" to System.currentTimeMillis()
                                )
                                db.collection("users").document(effectiveUid)
                                    .set(minimalSafeMap, SetOptions.merge())
                                    .await()
                                saveProfileToPrefs(prefs, profile.copy(activeFrame = "", ownedFrames = emptyList(), diamonds = 0L, hasClaimedWelcomeBonus = false))
                                syncedToFirestore = true
                            } catch (fallbackErr: Exception) {
                                android.util.Log.e("ProfileSetup", "Fallback Firestore write error: ${fallbackErr.message}")
                            }
                        }

                        if (!syncedToFirestore) {
                            Toast.makeText(context, "Network error saving profile. Please try again.", Toast.LENGTH_LONG).show()
                            isSaving = false
                            return@launch
                        }

                        // 3. Immediately dismiss loading, show welcome Toast, and proceed to MainActivity
                        if (profile.hasClaimedWelcomeBonus) {
                            Toast.makeText(context, "🎉 Welcome Gift Unlocked: 1,000 Diamonds + VIP 1 Frame!", Toast.LENGTH_LONG).show()
                        } else {
                            Toast.makeText(context, "Welcome to LiveTogether, ${profile.name}! 🎉", Toast.LENGTH_SHORT).show()
                        }
                        isSaving = false
                        onComplete()
                    }
                },
                enabled = !isSaving,
                colors = ButtonDefaults.buttonColors(containerColor = CoralAccent),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                if (isSaving) {
                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp))
                } else {
                    Text(
                        text = "Complete Profile & Enter LiveTogether ➔",
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }

    if (showAvatarPickerDialog) {
        val userLevel = prefs.getInt("user_level", 1)
        val isVip = prefs.getBoolean("is_vip", false) || (prefs.getString("user_plan", "")?.contains("VIP", true) == true)
        LuxuryAvatarPickerDialog(
            currentPhotoUrl = photoUrl,
            userLevel = userLevel,
            isVip = isVip,
            userGender = gender,
            onAvatarSelected = { preset ->
                photoUrl = preset.imageUrl
                localAvatarUri = null
                showAvatarPickerDialog = false
            },
            onRequestCustomUpload = {
                showAvatarPickerDialog = false
                imagePickerLauncher.launch("image/*")
            },
            onDismiss = { showAvatarPickerDialog = false }
        )
    }
}
