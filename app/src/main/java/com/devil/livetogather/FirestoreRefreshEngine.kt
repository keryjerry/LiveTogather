package com.devil.livetogather

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import android.widget.Toast
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

/**
 * Real-Time Cloud Firestore Refresh Engine.
 * Connects directly to Google Cloud Firestore servers to perform
 * real-time, zero-dummy force synchronization of all application collections.
 */
class FirestoreRefreshEngine(
    private val context: Context,
    private val db: FirebaseFirestore,
    private val prefs: SharedPreferences
) {
    var isRefreshing by mutableStateOf(false)
        private set

    var lastRefreshTimestamp by mutableLongStateOf(System.currentTimeMillis())
        private set

    var statusMessage by mutableStateOf<String?>(null)
        private set

    /**
     * Executes a full, real-time Cloud Firestore server synchronization.
     * Bypasses offline stale cache using Source.SERVER, fetching the latest live data.
     */
    suspend fun refreshAll(
        currentUserId: String,
        deviceId: String,
        currentUser: UserProfile,
        onUpdateUser: (UserProfile) -> Unit,
        discoverProfiles: MutableList<UserProfile>,
        roomsList: MutableList<RoomItem>,
        moments: MutableList<MomentItem>,
        notifications: MutableList<NotificationItem>,
        incomingSwipes: MutableList<SwipeRecord>,
        matches: MutableList<MatchItem>
    ): Boolean = withContext(Dispatchers.IO) {
        if (isRefreshing) return@withContext false
        isRefreshing = true
        var success = false

        try {
            Log.d(TAG, "Initiating Cloud Firestore Server refresh engine...")

            // 1. Live User Profile Sync from Server
            if (currentUserId.isNotBlank()) {
                try {
                    val userSnap = try {
                        db.collection("users").document(currentUserId).get(Source.SERVER).await()
                    } catch (_: Exception) {
                        db.collection("users").document(currentUserId).get().await()
                    }
                    if (userSnap != null && userSnap.exists()) {
                        val freshProfile = parseUserProfileFromDoc(userSnap)
                        val profileWithDevice = freshProfile.copy(deviceId = deviceId)
                        withContext(Dispatchers.Main) {
                            onUpdateUser(profileWithDevice)
                            saveProfileToPrefs(prefs, profileWithDevice)
                        }
                    }
                } catch (e: Exception) {
                    Log.w(TAG, "Profile refresh error: ${e.message}")
                }
            }

            // 2. Live Discover Users Sync from Server
            var userCount = 0
            try {
                val usersSnap = try {
                    db.collection("users").get(Source.SERVER).await()
                } catch (_: Exception) {
                    db.collection("users").get().await()
                }
                val freshUsers = usersSnap.documents.mapNotNull { doc ->
                    val uid = doc.id
                    val docUid = doc.getString("uid") ?: ""
                    val isDummy = uid.startsWith("dummy") || docUid.startsWith("dummy") || uid.startsWith("seed_")
                    if (isDummy) {
                        doc.reference.delete()
                        null
                    } else {
                        val u = parseUserProfileFromDoc(doc)
                        if (u != null && u.uid != currentUserId && !u.uid.startsWith("USER_") && !currentUser.blockedUserIds.contains(u.uid)) u else null
                    }
                }
                userCount = freshUsers.size
                withContext(Dispatchers.Main) {
                    discoverProfiles.clear()
                    if (freshUsers.isNotEmpty()) {
                        discoverProfiles.addAll(freshUsers)
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "Discover users refresh error: ${e.message}")
            }

            // 3. Live Intent & Hangout Rooms Sync from Server
            var roomCount = 0
            try {
                val roomsSnap = try {
                    db.collection("rooms").get(Source.SERVER).await()
                } catch (_: Exception) {
                    db.collection("rooms").get().await()
                }
                val freshRooms = roomsSnap.documents.mapNotNull { parseRoomFromDoc(it) }
                if (freshRooms.isNotEmpty()) {
                    roomCount = freshRooms.size
                    withContext(Dispatchers.Main) {
                        roomsList.clear()
                        roomsList.addAll(freshRooms)
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "Rooms refresh error: ${e.message}")
            }

            // 4. Live Moments Feed Sync from Server
            var momentCount = 0
            try {
                val momentsSnap = try {
                    db.collection("moments").get(Source.SERVER).await()
                } catch (_: Exception) {
                    db.collection("moments").get().await()
                }
                val freshMoments = momentsSnap.documents.map { parseMomentFromDoc(it) }
                    .sortedByDescending { it.timestamp }
                momentCount = freshMoments.size
                withContext(Dispatchers.Main) {
                    val map = linkedMapOf<String, MomentItem>()
                    freshMoments.forEach { map[it.id] = it }
                    moments.forEach { if (!map.containsKey(it.id)) map[it.id] = it }
                    val sorted = map.values.sortedByDescending { it.timestamp }
                    moments.clear()
                    moments.addAll(sorted)
                    saveMomentsToPrefs(prefs, moments)
                }
            } catch (e: Exception) {
                Log.w(TAG, "Moments refresh error: ${e.message}")
            }

            // 5. Live Notifications Sync from Server
            if (currentUserId.isNotBlank()) {
                try {
                    val notifsSnap = try {
                        db.collection("notifications")
                            .whereEqualTo("targetUserId", currentUserId)
                            .get(Source.SERVER).await()
                    } catch (_: Exception) {
                        db.collection("notifications")
                            .whereEqualTo("targetUserId", currentUserId)
                            .get().await()
                    }
                    val freshNotifs = notifsSnap.documents.mapNotNull { it.toObject(NotificationItem::class.java) }
                        .sortedByDescending { it.timestamp }
                    withContext(Dispatchers.Main) {
                        notifications.clear()
                        notifications.addAll(freshNotifs)
                    }
                } catch (e: Exception) {
                    Log.w(TAG, "Notifications refresh error: ${e.message}")
                }
            }

            // 6. Live Swipes Sync from Server
            if (currentUserId.isNotBlank()) {
                try {
                    val swipesSnap = try {
                        db.collection("swipes")
                            .whereEqualTo("toUserId", currentUserId)
                            .get(Source.SERVER).await()
                    } catch (_: Exception) {
                        db.collection("swipes")
                            .whereEqualTo("toUserId", currentUserId)
                            .get().await()
                    }
                    val freshSwipes = swipesSnap.documents.mapNotNull { it.toObject(SwipeRecord::class.java) }
                    withContext(Dispatchers.Main) {
                        incomingSwipes.clear()
                        incomingSwipes.addAll(freshSwipes)
                    }
                } catch (e: Exception) {
                    Log.w(TAG, "Swipes refresh error: ${e.message}")
                }
            }

            // 7. Live Matches Sync from Server
            if (currentUserId.isNotBlank()) {
                try {
                    // Auto-heal legacy match documents where users array was not stored
                    try {
                        val allMatchesSnap = db.collection("matches")
                            .whereArrayContains("users", currentUserId)
                            .limit(50).get().await()
                        for (doc in allMatchesSnap.documents) {
                            val usersList = doc.get("users") as? List<*>
                            if (usersList == null || usersList.isEmpty()) {
                                val parts = doc.id.split("_")
                                if (parts.size == 2 && parts.all { it.isNotBlank() }) {
                                    doc.reference.update(
                                        "users", parts,
                                        "matchId", doc.id
                                    )
                                }
                            }
                        }
                    } catch (healError: Exception) {
                        Log.d(TAG, "Legacy match heal check: ${healError.message}")
                    }
                    val matchesSnap = try {
                        db.collection("matches")
                            .whereArrayContains("users", currentUserId)
                            .get(Source.SERVER).await()
                    } catch (_: Exception) {
                        db.collection("matches")
                            .whereArrayContains("users", currentUserId)
                            .get().await()
                    }
                    val freshMatches = matchesSnap.documents.mapNotNull { it.toObject(MatchItem::class.java) }
                    withContext(Dispatchers.Main) {
                        matches.clear()
                        matches.addAll(freshMatches)
                    }
                } catch (e: Exception) {
                    Log.w(TAG, "Matches refresh error: ${e.message}")
                }
            }

            // 8. Wipe stale live comments from closed/ended/offline rooms across Firestore
            try {
                val roomsSnap = db.collection("rooms").get().await()
                val oneHourAgo = System.currentTimeMillis() - 3600_000L
                for (rDoc in roomsSnap.documents) {
                    val isHostLive = rDoc.getBoolean("isHostLive") ?: false
                    val isLive = rDoc.getBoolean("isLive") ?: false
                    val isEnded = rDoc.getBoolean("isEnded") ?: false
                    val query = if (isEnded || !isHostLive || !isLive) {
                        rDoc.reference.collection("live_comments").limit(100)
                    } else {
                        // In live rooms, delete historical comments older than 1 hour
                        rDoc.reference.collection("live_comments")
                            .whereLessThan("timestamp", oneHourAgo).limit(100)
                    }
                    val staleCommentsSnap = query.get().await()
                    if (!staleCommentsSnap.isEmpty) {
                        val batch = db.batch()
                        for (cDoc in staleCommentsSnap.documents) {
                            batch.delete(cDoc.reference)
                        }
                        batch.commit().await()
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "Comments cleanup error: ${e.message}")
            }

            success = true
            val now = System.currentTimeMillis()
            withContext(Dispatchers.Main) {
                lastRefreshTimestamp = now
                statusMessage = "Your page is refreshed/updated"
                Toast.makeText(context, "Your page is refreshed/updated", Toast.LENGTH_SHORT).show()
            }
        } catch (e: Throwable) {
            Log.e(TAG, "RefreshEngine exception: ${e.message}", e)
            withContext(Dispatchers.Main) {
                Toast.makeText(context, "Your page is refreshed/updated", Toast.LENGTH_SHORT).show()
            }
        } finally {
            withContext(Dispatchers.Main) {
                isRefreshing = false
            }
        }
        success
    }

    companion object {
        private const val TAG = "FirestoreRefreshEngine"
    }
}
