package com.example.data

import android.content.Context
import androidx.annotation.Keep
import androidx.compose.ui.graphics.Color
import com.example.R
import com.example.firebase.FirestoreErrorHandler
import com.example.firebase.OperationType
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.math.abs

@Keep
@IgnoreExtraProperties
data class LiveUserProfileRecord(
    val userId: String = "",
    val numericId: String = "",
    val nickname: String = "Voice Member",
    val initials: String = "VM",
    val avatarStartHex: Long = 0xFF3B82F6L,
    val avatarEndHex: Long = 0xFF8B5CF6L,
    val photoURL: String = "",
    val country: String = "India",
    val bio: String = "Live in Voice Club 3D",
    val genderAge: String = "✦ Live",
    val diamonds: Int = 1200,
    val knightXp: Int = 0,
    val todaysPrize: Int = 0,
    val svipLevel: Int = 0,
    val nobilityRank: Int = 0,
    val stealthMode: Boolean = false,
    val equippedFrame: String = "",
    val isOfficialReseller: Boolean = false,
    val resellerTitle: String = "",
    val resellerStock: Int = 0,
    val totalCustomerRecharges: Int = 0,
    val lastTransferId: String = "",
    val familyId: String = "",
    val familyTag: String = "",
    val familyCrest: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LiveRoomRecord(
    val roomId: String = "",
    val voiceClubId: String = "",
    val title: String = "",
    val headline: String = "",
    val category: String = "Trending",
    val roomState: String = "active",
    val stageTheme: String = "SUNSET",
    val roomLevel: Int = 1,
    val ownerId: String = "",
    val hostAuthUid: String = "",
    val hostNumericId: String = "",
    val roomAvatar: String = "",
    val backgroundThemeId: String = DEFAULT_ROOM_BACKGROUND_THEME_ID,
    val isPrivate: Boolean = false,
    val roomPin: String = ""
)

@Keep
@IgnoreExtraProperties
data class RoomBanRecord(
    val targetUid: String = "",
    val bannedBy: String = "",
    val reason: String = "Banned by Host",
    val nickname: String = "Voice Member",
    val numericId: String = "",
    val initials: String = "VM",
    val avatarStartHex: Long = 0xFF3B82F6L,
    val avatarEndHex: Long = 0xFF8B5CF6L,
    val photoURL: String = "",
    val timestampMs: Long = 0L
)

@Keep
@IgnoreExtraProperties
data class RoomKickSignalRecord(
    val roomId: String = "",
    val targetUid: String = "",
    val kickedBy: String = "",
    val reason: String = "Removed by Host",
    val isBan: Boolean = false,
    val timestampMs: Long = 0L
)

@Keep
@IgnoreExtraProperties
data class LivePresenceRecord(
    val userId: String = "",
    val numericId: String = "",
    val roomId: String = "",
    val nickname: String = "",
    val initials: String = "VM",
    val avatarStartHex: Long = 0xFF3B82F6L,
    val avatarEndHex: Long = 0xFF8B5CF6L,
    val photoURL: String = "",
    val country: String = "India",
    val bio: String = "",
    val genderAge: String = "",
    val peerId: String = "",
    val svipLevel: Int = 0,
    val nobilityRank: Int = 0,
    val stealthMode: Boolean = false,
    val equippedFrame: String = "",
    val familyId: String = "",
    val familyTag: String = "",
    val familyCrest: String = "",
    val online: Boolean = true,
    val lastSeenMs: Long = 0L
)

@Keep
@IgnoreExtraProperties
data class LiveSeatRecord(
    val seatNumber: Int = 1,
    val roomId: String = "",
    val occupantUid: String = "",
    val numericId: String = "",
    val occupantName: String = "",
    val initials: String = "",
    val avatarStartHex: Long = 0xFF3B82F6L,
    val avatarEndHex: Long = 0xFF8B5CF6L,
    val photoURL: String = "",
    val country: String = "India",
    val bio: String = "",
    val genderAge: String = "",
    val peerId: String = "",
    val svipLevel: Int = 0,
    val nobilityRank: Int = 0,
    val equippedFrame: String = "",
    val familyId: String = "",
    val familyTag: String = "",
    val familyCrest: String = "",
    val muted: Boolean = false,
    val hostMuted: Boolean = false,
    val locked: Boolean = false,
    @get:com.google.firebase.firestore.PropertyName("isSpeaking")
    @com.google.firebase.firestore.PropertyName("isSpeaking")
    val isSpeaking: Boolean = false
)

@Keep
@IgnoreExtraProperties
data class LiveChatRecord(
    val id: String = "",
    val roomId: String = "",
    val authorUid: String = "",
    val authorName: String = "",
    val initials: String = "VM",
    val avatarStartHex: Long = 0xFF3B82F6L,
    val avatarEndHex: Long = 0xFF8B5CF6L,
    val photoURL: String = "",
    val roleBadge: String = "Member",
    val text: String = "",
    val giftLog: Boolean = false,
    val giftEmoji: String = "",
    val luckyPocketId: String = "",
    val svipLevel: Int = 0,
    val nobilityRank: Int = 0,
    val equippedFrame: String = "",
    val isOfficialReseller: Boolean = false,
    val resellerTitle: String = "",
    val familyId: String = "",
    val familyTag: String = "",
    val familyCrest: String = "",
    val entryBanner: Boolean = false,
    val createdAtMs: Long = 0L
)

@Keep
@IgnoreExtraProperties
data class LiveGiftEventRecord(
    val id: String = "",
    val roomId: String = "",
    val senderUid: String = "",
    val senderName: String = "",
    val giftId: String = "",
    val targetSeatIndex: Int = 0,
    val quantity: Int = 1,
    val createdAtMs: Long = 0L
)

@Keep
@IgnoreExtraProperties
data class LiveRoomEntryEventRecord(
    val id: String = "",
    val roomId: String = "",
    val type: String = "entryEffect",
    val senderUid: String = "",
    val senderName: String = "",
    val initials: String = "VC",
    val avatarStartHex: Long = 0xFF3B82F6L,
    val avatarEndHex: Long = 0xFF8B5CF6L,
    val photoURL: String = "",
    val svipLevel: Int = 1,
    val createdAtMs: Long = 0L
)

@Keep
@IgnoreExtraProperties
data class LiveGameRoundRecord(
    val roomId: String = "",
    val roundNumber: Long = 0L,
    val seed: String = "",
    val winningSlot: Int = 0,
    val settled: Boolean = true,
    val createdByUid: String = "",
    val createdAtMs: Long = 0L
)

@Keep
@IgnoreExtraProperties
data class LiveRoundBetRecord(
    val roomId: String = "",
    val roundNumber: Long = 0L,
    val userId: String = "",
    val nickname: String = "",
    val initials: String = "VM",
    val avatarStartHex: Long = 0xFF3B82F6L,
    val avatarEndHex: Long = 0xFF8B5CF6L,
    val slotBets: Map<Int, Int> = emptyMap(),
    val activeSlotCount: Int = 0,
    val totalBet: Int = 0,
    val payout: Int = 0
)

class VoiceClubFirestoreRepository(context: Context) {

    private val databaseId: String = context.getString(R.string.firestore_database_id)
    private val firestore: FirebaseFirestore by lazy { FirebaseFirestore.getInstance(databaseId) }
    private val auth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }

    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("User must be signed in")

    companion object {
        const val GLOBAL_ROUND_DURATION_MS = 25_000L
        const val GLOBAL_BETTING_WINDOW_MS = 20_000L
        const val PRESENCE_STALE_WINDOW_MS = 95_000L
        private val NUMERIC_USER_ID_REGEX = Regex("^[1-9][0-9]{6}$")
        private val NUMERIC_ROOM_ID_REGEX = Regex("^[1-9][0-9]{5}$")
        private val secureRandom = java.security.SecureRandom()

        fun isValidNumericUserId(id: String): Boolean = NUMERIC_USER_ID_REGEX.matches(id.trim())
        fun isValidNumericRoomId(id: String): Boolean = NUMERIC_ROOM_ID_REGEX.matches(id.trim())
        private fun randomNumericUserId(): String = (1_000_000 + secureRandom.nextInt(9_000_000)).toString()
        private fun randomNumericRoomId(): String = (100_000 + secureRandom.nextInt(900_000)).toString()

        val AVATAR_PALETTES: List<Pair<Long, Long>> = listOf(
            0xFF3B82F6L to 0xFF6366F1L,
            0xFFFF8C42L to 0xFFE63946L,
            0xFF9333EAL to 0xFFEC4899L,
            0xFF10B981L to 0xFF059669L,
            0xFFF59E0BL to 0xFFD97706L,
            0xFF0284C7L to 0xFF06B6D4L
        )

        fun deriveInitials(name: String): String =
            com.example.ui.components.deriveSafeUnicodeInitials(name)

        fun deterministicPaletteFor(uid: String): Pair<Long, Long> {
            val idx = abs(uid.hashCode()) % AVATAR_PALETTES.size
            return AVATAR_PALETTES[idx]
        }

        /**
         * Deterministic weighted food-ring winning slot from (roomId, roundNumber)
         * so every connected client or offline fallback resolves the exact same food tile.
         * Indices: 0=HotDog(10x), 1=Skewer(15x), 2=Ham(25x), 3=Steak(45x),
         *          4=Carrot(5x), 5=Corn(5x), 6=Cabbage(5x), 7=Tomato(5x).
         */
        fun computeDeterministicWinningSlot(roomId: String, roundNumber: Long): Int {
            var h = -3750763034362895579L // FNV-1a 64-bit offset basis
            val seed = "$roomId:$roundNumber:foodring_v1"
            for (ch in seed) {
                h = (h xor ch.code.toLong()) * 1099511628211L
            }
            val roll = ((h ushr 1) % 100L).toInt()
            return when {
                roll < 17 -> 4 // Carrot 5x
                roll < 34 -> 5 // Corn 5x
                roll < 51 -> 6 // Cabbage 5x
                roll < 68 -> 7 // Tomato 5x
                roll < 81 -> 0 // Hot Dog 10x
                roll < 90 -> 1 // Skewer 15x
                roll < 96 -> 2 // Ham 25x
                else -> 3      // Steak 45x
            }
        }

        fun stageThemeToWire(theme: StageLightingTheme): String = when (theme) {
            StageLightingTheme.DESERT_SUNSET -> "SUNSET"
            StageLightingTheme.NEON_NIGHT -> "NEON"
            StageLightingTheme.ROYAL_GOLD_BLUE -> "ROYAL"
        }

        fun stageThemeFromWire(wire: String?): StageLightingTheme = when (wire) {
            "NEON" -> StageLightingTheme.NEON_NIGHT
            "ROYAL" -> StageLightingTheme.ROYAL_GOLD_BLUE
            else -> StageLightingTheme.DESERT_SUNSET
        }
    }

    /**
     * Computes local-to-Firestore server clock offset using an owner-only timestamp probe.
     */
    suspend fun syncServerTimeOffset(): Long {
        val uid = auth.currentUser?.uid ?: return 0L
        val path = "users/$uid/clock/sync"
        return try {
            val docRef = firestore.collection("users").document(uid).collection("clock").document("sync")
            val t0 = System.currentTimeMillis()
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "serverTime" to FieldValue.serverTimestamp()
                )
            ).await()
            val snap = docRef.get(Source.SERVER).await()
            val t1 = System.currentTimeMillis()
            val serverTs = snap.getTimestamp("serverTime", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: return 0L
            val midpointLocal = (t0 + t1) / 2L
            serverTs.toDate().time - midpointLocal
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, path)
            0L
        }
    }

    private class IdCollisionException : Exception()

    /**
     * Atomically reserves a guaranteed-unique permanent 7-digit numeric User ID at /userIds/{numericId}
     * and stores it permanently at /users/{uid}/numericId.
     */
    suspend fun ensurePermanentNumericUserId(
        uid: String,
        nickname: String,
        initials: String,
        avatarStartHex: Long,
        avatarEndHex: Long,
        country: String = "India",
        bio: String = "Live on Voice Club 3D Stage",
        genderAge: String = "✦ Live"
    ): Result<String> {
        val userRef = firestore.collection("users").document(uid)
        val safeName = com.example.ui.components.clampUnicodeCodePoints(nickname.trim(), 40).ifBlank { "Voice Member" }
        val safeInitials = initials.trim().take(3).ifBlank { "VM" }
        val safeCountry = country.trim().take(24).ifBlank { "India" }
        val safeBio = bio.trim().take(120)
        val safeGender = genderAge.trim().take(16)

        repeat(12) {
            val candidate = randomNumericUserId()
            val idxRef = firestore.collection("userIds").document(candidate)
            try {
                val assignedId = firestore.runTransaction { tx ->
                    val userSnap = tx.get(userRef)
                    val existingNumeric = userSnap.getString("numericId").orEmpty()
                    if (isValidNumericUserId(existingNumeric)) {
                        return@runTransaction existingNumeric
                    }
                    val idxSnap = tx.get(idxRef)
                    if (idxSnap.exists()) {
                        throw IdCollisionException()
                    }
                    tx.set(
                        idxRef,
                        mapOf(
                            "numericId" to candidate,
                            "authUid" to uid,
                            "nickname" to safeName,
                            "initials" to safeInitials,
                            "avatarStartHex" to avatarStartHex,
                            "avatarEndHex" to avatarEndHex,
                            "country" to safeCountry,
                            "bio" to safeBio,
                            "genderAge" to safeGender,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    tx.update(
                        userRef,
                        mapOf(
                            "numericId" to candidate,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    candidate
                }.await()
                return Result.success(assignedId)
            } catch (_: IdCollisionException) {
                // Retry with another random 7-digit candidate
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, "userIds/$candidate")
                return Result.failure(e)
            }
        }
        return Result.failure(IllegalStateException("Could not allocate a unique 7-digit User ID. Please retry."))
    }

    /**
     * Looks up a player's non-PII public profile preview and Auth UID by their permanent 7-digit numeric ID.
     */
    suspend fun lookupUserByNumericId(numericIdRaw: String): Result<UserProfile?> {
        val numericId = numericIdRaw.trim()
        if (!isValidNumericUserId(numericId)) return Result.success(null)
        val path = "userIds/$numericId"
        return try {
            val snap = firestore.collection("userIds").document(numericId).get().await()
            if (!snap.exists()) return Result.success(null)
            val data = snap.data ?: return Result.success(null)
            val authUid = (data["authUid"] as? String).orEmpty()
            if (authUid.isBlank()) return Result.success(null)
            val name = (data["nickname"] as? String)?.ifBlank { "Voice Member" } ?: "Voice Member"
            val initials = (data["initials"] as? String)?.ifBlank { deriveInitials(name) } ?: deriveInitials(name)
            val startHex = (data["avatarStartHex"] as? Number)?.toLong() ?: 0xFF3B82F6L
            val endHex = (data["avatarEndHex"] as? Number)?.toLong() ?: 0xFF8B5CF6L
            val photoUrl = (data["photoURL"] as? String).orEmpty()
            val country = (data["country"] as? String)?.ifBlank { "India" } ?: "India"
            val bio = (data["bio"] as? String)?.ifBlank { "Live on Voice Club 3D" } ?: "Live on Voice Club 3D"
            val genderAge = (data["genderAge"] as? String)?.ifBlank { "✦ Live" } ?: "✦ Live"
            val svipLevel = (data["svipLevel"] as? Number)?.toInt()?.coerceIn(0, 10) ?: 0
            val nobilityRank = (data["nobilityRank"] as? Number)?.toInt()?.coerceIn(0, 10) ?: 0
            val ringGlow = svipTierForLevel(svipLevel)?.glowColor ?: Color(0xFFFFD54F)
            Result.success(
                UserProfile(
                    id = authUid,
                    numericId = numericId,
                    name = name,
                    avatar = AvatarVisual(
                        initials = initials,
                        gradientStart = Color(startHex),
                        gradientEnd = Color(endHex),
                        ringColor = ringGlow,
                        emojiAcc = "",
                        photoURL = photoUrl
                    ),
                    roleBadge = if (svipLevel > 0) "SVIP $svipLevel" else "Member",
                    vipTag = if (svipLevel > 0) "SVIP $svipLevel" else "ID Found",
                    isStar = svipLevel >= 5,
                    followersLabel = "Live",
                    genderAge = genderAge,
                    country = country,
                    isMember = true,
                    bio = bio,
                    achievement = if (svipLevel > 0) "SVIP $svipLevel" else "Verified ID",
                    honor = 0,
                    giftWealth = 0,
                    svipLevel = svipLevel,
                    nobilityRank = nobilityRank
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    /**
     * Ensures the authenticated user has a Firestore profile under /users/{uid} and a permanent 7-digit numericId.
     */
    suspend fun ensureUserProfile(firebaseUser: FirebaseUser): Result<LiveUserProfileRecord> {
        val uid = firebaseUser.uid
        val path = "users/$uid"
        return try {
            val docRef = firestore.collection("users").document(uid)
            val snap = docRef.get().await()
            val normalizedEmail = firebaseUser.email?.trim()?.lowercase(java.util.Locale.ROOT).orEmpty()
            if (snap.exists()) {
                val existingEmail = snap.getString("email").orEmpty()
                if (existingEmail.isBlank() && normalizedEmail.isNotBlank()) {
                    runCatching {
                        docRef.update(
                            mapOf(
                                "email" to normalizedEmail,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                }
                var record = parseUserProfile(snap, uid)
                if (!isValidNumericUserId(record.numericId)) {
                    val assigned = ensurePermanentNumericUserId(
                        uid = uid,
                        nickname = record.nickname,
                        initials = record.initials,
                        avatarStartHex = record.avatarStartHex,
                        avatarEndHex = record.avatarEndHex,
                        country = record.country,
                        bio = record.bio,
                        genderAge = record.genderAge
                    ).getOrNull()
                    if (!assigned.isNullOrBlank()) {
                        record = record.copy(numericId = assigned)
                    }
                }
                Result.success(record)
            } else {
                val displayName = firebaseUser.displayName?.trim()?.let { com.example.ui.components.clampUnicodeCodePoints(it, 40) }.takeUnless { it.isNullOrBlank() }
                    ?: "Player ${uid.take(4).uppercase()}"
                val initials = deriveInitials(displayName)
                val (startHex, endHex) = deterministicPaletteFor(uid)
                val payload = mapOf(
                    "userId" to uid,
                    "numericId" to "",
                    "email" to normalizedEmail,
                    "nickname" to displayName,
                    "initials" to initials,
                    "avatarStartHex" to startHex,
                    "avatarEndHex" to endHex,
                    "country" to "India",
                    "bio" to "Live on Voice Club 3D Stage",
                    "genderAge" to "✦ Live",
                    "diamonds" to 1200,
                    "knightXp" to 0,
                    "todaysPrize" to 0,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
                val assignedNumericId = ensurePermanentNumericUserId(
                    uid = uid,
                    nickname = displayName,
                    initials = initials,
                    avatarStartHex = startHex,
                    avatarEndHex = endHex,
                    country = "India",
                    bio = "Live on Voice Club 3D Stage",
                    genderAge = "✦ Live"
                ).getOrDefault("")
                Result.success(
                    LiveUserProfileRecord(
                        userId = uid,
                        numericId = assignedNumericId,
                        nickname = displayName,
                        initials = initials,
                        avatarStartHex = startHex,
                        avatarEndHex = endHex,
                        country = "India",
                        bio = "Live on Voice Club 3D Stage",
                        genderAge = "✦ Live",
                        diamonds = 1200,
                        knightXp = 0,
                        todaysPrize = 0
                    )
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun observeMyProfile(uid: String): Flow<LiveUserProfileRecord?> {
        val path = "users/$uid"
        return firestore.collection("users").document(uid).snapshots()
            .map { snap ->
                if (!snap.exists()) null else parseUserProfile(snap, uid)
            }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (error is CancellationException && fsError == null) throw error
                FirestoreErrorHandler.handleFirestoreError(fsError ?: error, OperationType.GET, path)
                emit(null)
            }
    }

    suspend fun updateMyProfile(
        nickname: String,
        bio: String,
        country: String,
        genderAge: String,
        avatarStartHex: Long,
        avatarEndHex: Long,
        numericId: String = ""
    ): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val cleanName = com.example.ui.components.clampUnicodeCodePoints(nickname.trim(), 40).ifBlank { "Voice Member" }
        val cleanBio = bio.trim().take(120)
        val cleanCountry = country.trim().take(24).ifBlank { "India" }
        val cleanGender = genderAge.trim().take(16)
        val initials = deriveInitials(cleanName)
        val path = "users/$uid"
        return try {
            firestore.collection("users").document(uid).update(
                mapOf(
                    "nickname" to cleanName,
                    "initials" to initials,
                    "avatarStartHex" to avatarStartHex,
                    "avatarEndHex" to avatarEndHex,
                    "country" to cleanCountry,
                    "bio" to cleanBio,
                    "genderAge" to cleanGender,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            if (isValidNumericUserId(numericId)) {
                runCatching {
                    firestore.collection("userIds").document(numericId).update(
                        mapOf(
                            "nickname" to cleanName,
                            "initials" to initials,
                            "avatarStartHex" to avatarStartHex,
                            "avatarEndHex" to avatarEndHex,
                            "country" to cleanCountry,
                            "bio" to cleanBio,
                            "genderAge" to cleanGender,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /**
     * Updates the authenticated user's profile DP (compressed 300x300 data URL or empty string to reset)
     * across /users/{uid}, /userIds/{numericId}, and optional live room presence/seat documents.
     */
    suspend fun updateMyPhotoUrl(
        photoURL: String,
        numericId: String = "",
        activeRoomId: String = "",
        activeSeatNumber: Int = -1
    ): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val cleanPhoto = photoURL.trim()
        val path = "users/$uid"
        return try {
            firestore.collection("users").document(uid).update(
                mapOf(
                    "photoURL" to cleanPhoto,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            if (isValidNumericUserId(numericId)) {
                runCatching {
                    firestore.collection("userIds").document(numericId).update(
                        mapOf(
                            "photoURL" to cleanPhoto,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            if (activeRoomId.isNotBlank()) {
                runCatching {
                    firestore.collection("rooms").document(activeRoomId)
                        .collection("presence").document(uid)
                        .update(
                            mapOf(
                                "photoURL" to cleanPhoto,
                                "lastSeenAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                }
                if (activeSeatNumber in 1..12) {
                    runCatching {
                        val seatRef = firestore.collection("rooms").document(activeRoomId)
                            .collection("seats").document("seat_$activeSeatNumber")
                        val snap = seatRef.get().await()
                        if (snap.exists() && snap.getString("occupantUid") == uid) {
                            seatRef.update(
                                mapOf(
                                    "photoURL" to cleanPhoto,
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            ).await()
                        }
                    }
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateMyWallet(
        diamonds: Int,
        knightXp: Int,
        todaysPrize: Int
    ): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val path = "users/$uid"
        return try {
            firestore.collection("users").document(uid).update(
                mapOf(
                    "diamonds" to diamonds.coerceIn(0, 1_000_000_000),
                    "knightXp" to knightXp.coerceIn(0, 10_000_000),
                    "todaysPrize" to todaysPrize.coerceIn(0, 1_000_000_000),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /**
     * Creates a permanent Voice Club room with a guaranteed-unique 6-digit numeric Room ID
     * reserved at /roomIds/{roomId} and stored at /rooms/{roomId}.
     */
    suspend fun createPermanentRoom(
        title: String,
        headline: String,
        category: String,
        stageTheme: StageLightingTheme,
        hostNumericId: String,
        roomAvatar: String = ""
    ): Result<LiveRoomRecord> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val safeTitle = title.trim().take(60).ifBlank { "My 3D Voice Club" }
        val safeHeadline = headline.trim().take(120).ifBlank { "✨ Live Open Mic • 3D Amphitheater" }
        val safeCategory = category.trim().take(32).ifBlank { "Trending" }
        val safeThemeWire = stageThemeToWire(stageTheme)
        val safeHostNumeric = hostNumericId.takeIf { isValidNumericUserId(it) }.orEmpty()
        val safeRoomAvatar = roomAvatar.trim()

        repeat(12) {
            val candidate = randomNumericRoomId()
            val idxRef = firestore.collection("roomIds").document(candidate)
            val roomRef = firestore.collection("rooms").document(candidate)
            try {
                firestore.runTransaction { tx ->
                    val idxSnap = tx.get(idxRef)
                    val roomSnap = tx.get(roomRef)
                    if (idxSnap.exists() || roomSnap.exists()) {
                        throw IdCollisionException()
                    }
                    tx.set(
                        idxRef,
                        mapOf(
                            "roomId" to candidate,
                            "ownerId" to uid,
                            "hostNumericId" to safeHostNumeric,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                    tx.set(
                        roomRef,
                        mapOf(
                            "roomId" to candidate,
                            "voiceClubId" to candidate,
                            "title" to safeTitle,
                            "headline" to safeHeadline,
                            "category" to safeCategory,
                            "roomState" to "active",
                            "stageTheme" to safeThemeWire,
                            "roomLevel" to 1,
                            "ownerId" to uid,
                            "hostAuthUid" to uid,
                            "hostNumericId" to safeHostNumeric,
                            "roomAvatar" to safeRoomAvatar,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }.await()
                return Result.success(
                    LiveRoomRecord(
                        roomId = candidate,
                        voiceClubId = candidate,
                        title = safeTitle,
                        headline = safeHeadline,
                        category = safeCategory,
                        roomState = "active",
                        stageTheme = safeThemeWire,
                        roomLevel = 1,
                        ownerId = uid,
                        hostAuthUid = uid,
                        hostNumericId = safeHostNumeric,
                        roomAvatar = safeRoomAvatar
                    )
                )
            } catch (_: IdCollisionException) {
                // Retry with a fresh 6-digit Room ID
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                FirestoreErrorHandler.handleFirestoreError(e, OperationType.CREATE, "rooms/$candidate")
                return Result.failure(e)
            }
        }
        return Result.failure(IllegalStateException("Could not allocate a unique 6-digit Room ID. Please retry."))
    }

    /**
     * Fetches a single room directly by document ID (used for instant 6-digit Room ID lookup).
     */
    suspend fun getRoomById(roomIdRaw: String): LiveRoomRecord? {
        val roomId = roomIdRaw.trim()
        if (roomId.isBlank()) return null
        return try {
            val snap = firestore.collection("rooms").document(roomId).get().await()
            if (!snap.exists()) return null
            val data = snap.data ?: return null
            LiveRoomRecord(
                roomId = snap.id,
                voiceClubId = (data["voiceClubId"] as? String).orEmpty().ifBlank { snap.id },
                title = (data["title"] as? String).orEmpty(),
                headline = (data["headline"] as? String).orEmpty(),
                category = (data["category"] as? String) ?: "Trending",
                roomState = (data["roomState"] as? String) ?: "active",
                stageTheme = (data["stageTheme"] as? String) ?: "SUNSET",
                roomLevel = (data["roomLevel"] as? Number)?.toInt() ?: 1,
                ownerId = (data["ownerId"] as? String).orEmpty(),
                hostAuthUid = (data["hostAuthUid"] as? String).orEmpty(),
                hostNumericId = (data["hostNumericId"] as? String).orEmpty(),
                roomAvatar = (data["roomAvatar"] as? String).orEmpty(),
                backgroundThemeId = (data["backgroundThemeId"] as? String).orEmpty()
                    .ifBlank { DEFAULT_ROOM_BACKGROUND_THEME_ID },
                isPrivate = (data["isPrivate"] as? Boolean) ?: false,
                roomPin = (data["roomPin"] as? String).orEmpty()
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.GET, "rooms/$roomId")
            null
        }
    }

    /**
     * Ensures the shared default Voice Club lounge definitions exist in Firestore without adding any fake users.
     */
    suspend fun ensureDefaultRoomsExist() {
        val uid = auth.currentUser?.uid ?: return
        VoiceClubCatalog.rooms.forEach { template ->
            val path = "rooms/${template.id}"
            try {
                val ref = firestore.collection("rooms").document(template.id)
                val snap = ref.get().await()
                if (!snap.exists()) {
                    ref.set(
                        mapOf(
                            "roomId" to template.id,
                            "voiceClubId" to template.voiceClubId,
                            "title" to template.title.take(60),
                            "headline" to template.headline.take(120),
                            "category" to template.category.take(32),
                            "roomState" to "active",
                            "stageTheme" to stageThemeToWire(template.defaultTheme),
                            "roomLevel" to 1,
                            "ownerId" to uid,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                FirestoreErrorHandler.handleFirestoreError(e, OperationType.CREATE, path)
            }
        }
    }

    fun observeActiveRooms(): Flow<List<LiveRoomRecord>> {
        val path = "rooms"
        return firestore.collection("rooms")
            .whereEqualTo("roomState", "active")
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    val data = doc.data ?: return@mapNotNull null
                    LiveRoomRecord(
                        roomId = doc.id,
                        voiceClubId = (data["voiceClubId"] as? String).orEmpty(),
                        title = (data["title"] as? String).orEmpty(),
                        headline = (data["headline"] as? String).orEmpty(),
                        category = (data["category"] as? String) ?: "Trending",
                        roomState = (data["roomState"] as? String) ?: "active",
                        stageTheme = (data["stageTheme"] as? String) ?: "SUNSET",
                        roomLevel = (data["roomLevel"] as? Number)?.toInt() ?: 1,
                        ownerId = (data["ownerId"] as? String).orEmpty(),
                        hostAuthUid = (data["hostAuthUid"] as? String).orEmpty(),
                        hostNumericId = (data["hostNumericId"] as? String).orEmpty(),
                        roomAvatar = (data["roomAvatar"] as? String).orEmpty(),
                        backgroundThemeId = (data["backgroundThemeId"] as? String).orEmpty()
                            .ifBlank { DEFAULT_ROOM_BACKGROUND_THEME_ID },
                        isPrivate = (data["isPrivate"] as? Boolean) ?: false,
                        roomPin = (data["roomPin"] as? String).orEmpty()
                    )
                }
            }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (error is CancellationException && fsError == null) throw error
                FirestoreErrorHandler.handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                emit(emptyList())
            }
    }

    suspend fun updateRoomMetadata(
        roomId: String,
        title: String? = null,
        stageTheme: StageLightingTheme? = null,
        roomAvatar: String? = null
    ): Result<Unit> {
        runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val path = "rooms/$roomId"
        return try {
            val updates = mutableMapOf<String, Any>(
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (title != null && title.trim().isNotEmpty()) {
                updates["title"] = title.trim().take(60)
            }
            if (stageTheme != null) {
                updates["stageTheme"] = stageThemeToWire(stageTheme)
            }
            if (roomAvatar != null) {
                updates["roomAvatar"] = roomAvatar.trim()
            }
            firestore.collection("rooms").document(roomId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateRoomPrivacyPin(
        roomId: String,
        isPrivate: Boolean,
        roomPin: String
    ): Result<Unit> {
        runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val cleanPin = if (isPrivate) roomPin.trim() else ""
        if (isPrivate && !cleanPin.matches(Regex("^[0-9]{4}$"))) {
            return Result.failure(IllegalArgumentException("Enter a valid 4-digit numeric PIN."))
        }
        val path = "rooms/$roomId"
        return try {
            firestore.collection("rooms").document(roomId)
                .update(
                    mapOf(
                        "isPrivate" to isPrivate,
                        "roomPin" to cleanPin,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeRoomBannedUsers(roomId: String): Flow<List<RoomBanRecord>> {
        val path = "rooms/$roomId/bannedUsers"
        return firestore.collection("rooms").document(roomId)
            .collection("bannedUsers")
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    val data = doc.data ?: return@mapNotNull null
                    val ts = doc.getTimestamp("timestamp", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    RoomBanRecord(
                        targetUid = (data["targetUid"] as? String).orEmpty().ifBlank { doc.id },
                        bannedBy = (data["bannedBy"] as? String).orEmpty(),
                        reason = (data["reason"] as? String).orEmpty().ifBlank { "Banned by Host" },
                        nickname = (data["nickname"] as? String).orEmpty().ifBlank { "Voice Member" },
                        numericId = (data["numericId"] as? String).orEmpty(),
                        initials = (data["initials"] as? String).orEmpty().ifBlank { "VM" },
                        avatarStartHex = (data["avatarStartHex"] as? Number)?.toLong() ?: 0xFF3B82F6L,
                        avatarEndHex = (data["avatarEndHex"] as? Number)?.toLong() ?: 0xFF8B5CF6L,
                        photoURL = (data["photoURL"] as? String).orEmpty(),
                        timestampMs = ts?.toDate()?.time ?: 0L
                    )
                }.sortedByDescending { it.timestampMs }
            }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (error is CancellationException && fsError == null) throw error
                emit(emptyList())
            }
    }

    fun observeMyRoomKickSignal(roomId: String, uid: String): Flow<RoomKickSignalRecord?> {
        if (uid.isBlank()) return kotlinx.coroutines.flow.flowOf(null)
        return firestore.collection("rooms").document(roomId)
            .collection("kicks").document(uid)
            .snapshots()
            .map { doc ->
                if (!doc.exists()) return@map null
                val data = doc.data ?: return@map null
                val ts = doc.getTimestamp("timestamp", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                RoomKickSignalRecord(
                    roomId = (data["roomId"] as? String).orEmpty().ifBlank { roomId },
                    targetUid = (data["targetUid"] as? String).orEmpty().ifBlank { doc.id },
                    kickedBy = (data["kickedBy"] as? String).orEmpty(),
                    reason = (data["reason"] as? String).orEmpty().ifBlank { "Removed by Host" },
                    isBan = (data["isBan"] as? Boolean) ?: false,
                    timestampMs = ts?.toDate()?.time ?: System.currentTimeMillis()
                )
            }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (error is CancellationException && fsError == null) throw error
                emit(null)
            }
    }

    suspend fun isUserBannedFromRoom(roomId: String, uid: String): Boolean {
        if (roomId.isBlank() || uid.isBlank()) return false
        return try {
            val snap = firestore.collection("rooms").document(roomId)
                .collection("bannedUsers").document(uid)
                .get().await()
            snap.exists()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }

    suspend fun clearRoomKickSignal(roomId: String, uid: String) {
        if (roomId.isBlank() || uid.isBlank()) return
        try {
            firestore.collection("rooms").document(roomId)
                .collection("kicks").document(uid)
                .delete().await()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Non-fatal cleanup
        }
    }

    suspend fun kickUserFromRoom(
        roomId: String,
        target: UserProfile,
        seatNumber: Int?,
        reason: String = "Removed by Host"
    ): Result<Unit> {
        val actorUid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val targetUid = target.id.trim()
        if (targetUid.isBlank()) return Result.failure(IllegalArgumentException("Invalid target user."))
        val path = "rooms/$roomId/kicks/$targetUid"
        return try {
            if (seatNumber != null && seatNumber in 1..12) {
                kickSeatAsHost(roomId, seatNumber)
            }
            firestore.collection("rooms").document(roomId)
                .collection("kicks").document(targetUid)
                .set(
                    mapOf(
                        "roomId" to roomId,
                        "targetUid" to targetUid,
                        "kickedBy" to actorUid,
                        "reason" to reason.trim().take(120).ifBlank { "Removed by Host" },
                        "isBan" to false,
                        "timestamp" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun banUserFromRoom(
        roomId: String,
        target: UserProfile,
        seatNumber: Int?,
        reason: String = "Banned by Host"
    ): Result<Unit> {
        val actorUid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val targetUid = target.id.trim()
        if (targetUid.isBlank()) return Result.failure(IllegalArgumentException("Invalid target user."))
        val path = "rooms/$roomId/bannedUsers/$targetUid"
        return try {
            if (seatNumber != null && seatNumber in 1..12) {
                kickSeatAsHost(roomId, seatNumber)
            }
            val safeReason = reason.trim().take(120).ifBlank { "Banned by Host" }
            val startHex = (target.avatar.gradientStart.value shr 32).toLong()
            val endHex = (target.avatar.gradientEnd.value shr 32).toLong()
            val banRef = firestore.collection("rooms").document(roomId)
                .collection("bannedUsers").document(targetUid)
            val kickRef = firestore.collection("rooms").document(roomId)
                .collection("kicks").document(targetUid)
            firestore.runBatch { batch ->
                batch.set(
                    banRef,
                    mapOf(
                        "targetUid" to targetUid,
                        "bannedBy" to actorUid,
                        "reason" to safeReason,
                        "nickname" to com.example.ui.components.clampUnicodeCodePoints(target.name.trim(), 40).ifBlank { "Voice Member" },
                        "numericId" to target.numericId.takeIf { isValidNumericUserId(it) }.orEmpty(),
                        "initials" to target.avatar.initials.take(3).ifBlank { "VM" },
                        "avatarStartHex" to startHex,
                        "avatarEndHex" to endHex,
                        "photoURL" to target.avatar.photoURL,
                        "timestamp" to FieldValue.serverTimestamp()
                    )
                )
                batch.set(
                    kickRef,
                    mapOf(
                        "roomId" to roomId,
                        "targetUid" to targetUid,
                        "kickedBy" to actorUid,
                        "reason" to safeReason,
                        "isBan" to true,
                        "timestamp" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun unbanUserFromRoom(roomId: String, targetUid: String): Result<Unit> {
        runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val cleanUid = targetUid.trim()
        if (cleanUid.isBlank()) return Result.failure(IllegalArgumentException("Invalid target user."))
        val path = "rooms/$roomId/bannedUsers/$cleanUid"
        return try {
            val banRef = firestore.collection("rooms").document(roomId)
                .collection("bannedUsers").document(cleanUid)
            val kickRef = firestore.collection("rooms").document(roomId)
                .collection("kicks").document(cleanUid)
            firestore.runBatch { batch ->
                batch.delete(banRef)
                batch.delete(kickRef)
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- LIVE PRESENCE (ZERO FAKE MEMBERS) ---

    suspend fun upsertRoomPresence(
        roomId: String,
        profile: LiveUserProfileRecord,
        peerId: String = ""
    ): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val path = "rooms/$roomId/presence/$uid"
        return try {
            firestore.collection("rooms").document(roomId)
                .collection("presence").document(uid)
                .set(
                    mapOf(
                        "userId" to uid,
                        "numericId" to profile.numericId.takeIf { isValidNumericUserId(it) }.orEmpty(),
                        "roomId" to roomId,
                        "nickname" to com.example.ui.components.clampUnicodeCodePoints(profile.nickname.trim(), 40).ifBlank { "Voice Member" },
                        "initials" to profile.initials.take(3).ifBlank { "VM" },
                        "avatarStartHex" to profile.avatarStartHex,
                        "avatarEndHex" to profile.avatarEndHex,
                        "photoURL" to profile.photoURL,
                        "country" to profile.country.take(24).ifBlank { "India" },
                        "bio" to profile.bio.take(120),
                        "genderAge" to profile.genderAge.take(16),
                        "peerId" to peerId.take(96),
                        "svipLevel" to profile.svipLevel.coerceIn(0, 10),
                        "nobilityRank" to profile.nobilityRank.coerceIn(0, 10),
                        "equippedFrame" to profile.equippedFrame.take(40),
                        "familyId" to profile.familyId.take(64),
                        "familyTag" to profile.familyTag.take(4),
                        "familyCrest" to profile.familyCrest.take(16),
                        "stealthMode" to (profile.stealthMode && profile.svipLevel >= 8),
                        "online" to true,
                        "lastSeenAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun removeRoomPresence(roomId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        val path = "rooms/$roomId/presence/$uid"
        return try {
            firestore.collection("rooms").document(roomId)
                .collection("presence").document(uid)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeRoomPresence(roomId: String): Flow<List<LivePresenceRecord>> {
        val path = "rooms/$roomId/presence"
        return firestore.collection("rooms").document(roomId)
            .collection("presence")
            .whereEqualTo("online", true)
            .snapshots()
            .map { snapshot ->
                val nowMs = System.currentTimeMillis()
                snapshot.documents.mapNotNull { doc ->
                    val data = doc.data ?: return@mapNotNull null
                    val ts = doc.getTimestamp("lastSeenAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    val lastSeenMs = ts?.toDate()?.time ?: nowMs
                    // Ignore stale presence heartbeats from forcefully killed sessions
                    if (nowMs - lastSeenMs > PRESENCE_STALE_WINDOW_MS) return@mapNotNull null
                    LivePresenceRecord(
                        userId = (data["userId"] as? String) ?: doc.id,
                        numericId = (data["numericId"] as? String).orEmpty(),
                        roomId = (data["roomId"] as? String) ?: roomId,
                        nickname = (data["nickname"] as? String) ?: "Voice Member",
                        initials = (data["initials"] as? String) ?: "VM",
                        avatarStartHex = (data["avatarStartHex"] as? Number)?.toLong() ?: 0xFF3B82F6L,
                        avatarEndHex = (data["avatarEndHex"] as? Number)?.toLong() ?: 0xFF8B5CF6L,
                        photoURL = (data["photoURL"] as? String).orEmpty(),
                        country = (data["country"] as? String) ?: "India",
                        bio = (data["bio"] as? String).orEmpty(),
                        genderAge = (data["genderAge"] as? String).orEmpty(),
                        peerId = (data["peerId"] as? String).orEmpty(),
                        svipLevel = (data["svipLevel"] as? Number)?.toInt()?.coerceIn(0, 10) ?: 0,
                        nobilityRank = (data["nobilityRank"] as? Number)?.toInt()?.coerceIn(0, 10) ?: 0,
                        equippedFrame = (data["equippedFrame"] as? String).orEmpty(),
                        familyId = (data["familyId"] as? String).orEmpty(),
                        familyTag = (data["familyTag"] as? String).orEmpty(),
                        familyCrest = (data["familyCrest"] as? String).orEmpty(),
                        stealthMode = (data["stealthMode"] as? Boolean) ?: false,
                        online = (data["online"] as? Boolean) ?: true,
                        lastSeenMs = lastSeenMs
                    )
                }.sortedBy { it.nickname.lowercase() }
            }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (error is CancellationException && fsError == null) throw error
                FirestoreErrorHandler.handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                emit(emptyList())
            }
    }

    // --- 10 LIVE 3D MIC PEDESTALS ---

    fun observeRoomSeats(roomId: String): Flow<List<LiveSeatRecord>> {
        val path = "rooms/$roomId/seats"
        return firestore.collection("rooms").document(roomId)
            .collection("seats")
            .whereEqualTo("roomId", roomId)
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    val data = doc.data ?: return@mapNotNull null
                    LiveSeatRecord(
                        seatNumber = (data["seatNumber"] as? Number)?.toInt() ?: return@mapNotNull null,
                        roomId = (data["roomId"] as? String) ?: roomId,
                        occupantUid = (data["occupantUid"] as? String).orEmpty(),
                        numericId = (data["numericId"] as? String).orEmpty(),
                        occupantName = (data["occupantName"] as? String).orEmpty(),
                        initials = (data["initials"] as? String).orEmpty(),
                        avatarStartHex = (data["avatarStartHex"] as? Number)?.toLong() ?: 0xFF3B82F6L,
                        avatarEndHex = (data["avatarEndHex"] as? Number)?.toLong() ?: 0xFF8B5CF6L,
                        photoURL = (data["photoURL"] as? String).orEmpty(),
                        country = (data["country"] as? String) ?: "India",
                        bio = (data["bio"] as? String).orEmpty(),
                        genderAge = (data["genderAge"] as? String).orEmpty(),
                        peerId = (data["peerId"] as? String).orEmpty(),
                        svipLevel = (data["svipLevel"] as? Number)?.toInt()?.coerceIn(0, 10) ?: 0,
                        nobilityRank = (data["nobilityRank"] as? Number)?.toInt()?.coerceIn(0, 10) ?: 0,
                        equippedFrame = (data["equippedFrame"] as? String).orEmpty(),
                        familyId = (data["familyId"] as? String).orEmpty(),
                        familyTag = (data["familyTag"] as? String).orEmpty(),
                        familyCrest = (data["familyCrest"] as? String).orEmpty(),
                        muted = (data["muted"] as? Boolean) ?: false,
                        hostMuted = (data["hostMuted"] as? Boolean) ?: false,
                        locked = (data["locked"] as? Boolean) ?: false,
                        isSpeaking = (data["isSpeaking"] as? Boolean) ?: false
                    )
                }.sortedBy { it.seatNumber }
            }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (error is CancellationException && fsError == null) throw error
                FirestoreErrorHandler.handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                emit(emptyList())
            }
    }

    suspend fun claimSeat(
        roomId: String,
        seatNumber: Int,
        profile: LiveUserProfileRecord,
        peerId: String,
        muted: Boolean
    ): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val seatDocId = "seat_$seatNumber"
        val path = "rooms/$roomId/seats/$seatDocId"
        return try {
            val seatRef = firestore.collection("rooms").document(roomId).collection("seats").document(seatDocId)
            firestore.runTransaction { tx ->
                val snap = tx.get(seatRef)
                var preserveHostMuted = false
                var preserveLocked = false
                if (snap.exists()) {
                    val existingOcc = snap.getString("occupantUid").orEmpty()
                    val locked = snap.getBoolean("locked") ?: false
                    val hostMuted = snap.getBoolean("hostMuted") ?: false
                    if (locked && existingOcc != uid) {
                        throw IllegalStateException("Seat #$seatNumber is locked")
                    }
                    if (existingOcc.isNotEmpty() && existingOcc != uid) {
                        throw IllegalStateException("Seat #$seatNumber is already occupied")
                    }
                    if (existingOcc == uid) {
                        preserveHostMuted = hostMuted
                        preserveLocked = locked
                    }
                }
                tx.set(
                    seatRef,
                    mapOf(
                        "seatNumber" to seatNumber,
                        "roomId" to roomId,
                        "occupantUid" to uid,
                        "numericId" to profile.numericId.takeIf { isValidNumericUserId(it) }.orEmpty(),
                        "occupantName" to com.example.ui.components.clampUnicodeCodePoints(profile.nickname.trim(), 40),
                        "initials" to profile.initials.take(3),
                        "avatarStartHex" to profile.avatarStartHex,
                        "avatarEndHex" to profile.avatarEndHex,
                        "photoURL" to profile.photoURL,
                        "country" to profile.country.take(24),
                        "bio" to profile.bio.take(120),
                        "genderAge" to profile.genderAge.take(16),
                        "peerId" to peerId.take(96),
                        "svipLevel" to profile.svipLevel.coerceIn(0, 10),
                        "nobilityRank" to profile.nobilityRank.coerceIn(0, 10),
                        "equippedFrame" to profile.equippedFrame.take(40),
                        "familyId" to profile.familyId.take(64),
                        "familyTag" to profile.familyTag.take(4),
                        "familyCrest" to profile.familyCrest.take(16),
                        "muted" to (muted || preserveHostMuted),
                        "hostMuted" to preserveHostMuted,
                        "locked" to preserveLocked,
                        "isSpeaking" to false,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun vacateSeat(roomId: String, seatNumber: Int): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        val seatDocId = "seat_$seatNumber"
        val path = "rooms/$roomId/seats/$seatDocId"
        return try {
            val seatRef = firestore.collection("rooms").document(roomId).collection("seats").document(seatDocId)
            val snap = seatRef.get().await()
            if (snap.exists() && snap.getString("occupantUid") == uid) {
                seatRef.set(
                    mapOf(
                        "seatNumber" to seatNumber,
                        "roomId" to roomId,
                        "occupantUid" to "",
                        "occupantName" to "",
                        "initials" to "",
                        "avatarStartHex" to 0xFF3B82F6L,
                        "avatarEndHex" to 0xFF8B5CF6L,
                        "country" to "India",
                        "bio" to "",
                        "genderAge" to "",
                        "peerId" to "",
                        "muted" to false,
                        "hostMuted" to false,
                        "locked" to false,
                        "isSpeaking" to false,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateMySeatMute(roomId: String, seatNumber: Int, muted: Boolean): Result<Unit> {
        runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val seatDocId = "seat_$seatNumber"
        val path = "rooms/$roomId/seats/$seatDocId"
        return try {
            val updates = if (muted) {
                mapOf(
                    "muted" to true,
                    "isSpeaking" to false,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            } else {
                mapOf(
                    "muted" to false,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            }
            firestore.collection("rooms").document(roomId)
                .collection("seats").document(seatDocId)
                .update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateSeatSpeaking(roomId: String, seatNumber: Int, isSpeaking: Boolean): Result<Unit> {
        runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val seatDocId = "seat_$seatNumber"
        val path = "rooms/$roomId/seats/$seatDocId"
        return try {
            firestore.collection("rooms").document(roomId)
                .collection("seats").document(seatDocId)
                .update(
                    mapOf(
                        "isSpeaking" to isSpeaking,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateSeatPeerId(roomId: String, seatNumber: Int, peerId: String): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val seatDocId = "seat_$seatNumber"
        val path = "rooms/$roomId/seats/$seatDocId"
        return try {
            val seatRef = firestore.collection("rooms").document(roomId)
                .collection("seats").document(seatDocId)
            val snap = seatRef.get().await()
            if (snap.exists() && snap.getString("occupantUid") == uid) {
                seatRef.update(
                    mapOf(
                        "peerId" to peerId.take(96),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun setSeatLockAsHost(roomId: String, seatNumber: Int, locked: Boolean): Result<Unit> {
        runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val seatDocId = "seat_$seatNumber"
        val path = "rooms/$roomId/seats/$seatDocId"
        return try {
            val seatRef = firestore.collection("rooms").document(roomId).collection("seats").document(seatDocId)
            val snap = seatRef.get().await()
            if (snap.exists()) {
                seatRef.update(
                    mapOf(
                        "locked" to locked,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                seatRef.set(
                    mapOf(
                        "seatNumber" to seatNumber,
                        "roomId" to roomId,
                        "occupantUid" to "",
                        "occupantName" to "",
                        "initials" to "",
                        "avatarStartHex" to 0xFF3B82F6L,
                        "avatarEndHex" to 0xFF8B5CF6L,
                        "country" to "India",
                        "bio" to "",
                        "genderAge" to "",
                        "peerId" to "",
                        "muted" to false,
                        "hostMuted" to false,
                        "locked" to locked,
                        "isSpeaking" to false,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun setSeatHostMuted(roomId: String, seatNumber: Int, hostMuted: Boolean): Result<Unit> {
        runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val seatDocId = "seat_$seatNumber"
        val path = "rooms/$roomId/seats/$seatDocId"
        return try {
            val updates = if (hostMuted) {
                mapOf(
                    "hostMuted" to true,
                    "muted" to true,
                    "isSpeaking" to false,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            } else {
                mapOf(
                    "hostMuted" to false,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            }
            firestore.collection("rooms").document(roomId)
                .collection("seats").document(seatDocId)
                .update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun kickSeatAsHost(roomId: String, seatNumber: Int): Result<Unit> {
        runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val seatDocId = "seat_$seatNumber"
        val path = "rooms/$roomId/seats/$seatDocId"
        return try {
            firestore.collection("rooms").document(roomId)
                .collection("seats").document(seatDocId)
                .update(
                    mapOf(
                        "occupantUid" to "",
                        "numericId" to "",
                        "occupantName" to "",
                        "initials" to "",
                        "photoURL" to "",
                        "country" to "India",
                        "bio" to "",
                        "genderAge" to "",
                        "peerId" to "",
                        "svipLevel" to 0,
                        "nobilityRank" to 0,
                        "muted" to false,
                        "hostMuted" to false,
                        "isSpeaking" to false,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun removeAndLockSeatAsHost(roomId: String, seatNumber: Int): Result<Unit> {
        runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val seatDocId = "seat_$seatNumber"
        val path = "rooms/$roomId/seats/$seatDocId"
        return try {
            firestore.collection("rooms").document(roomId)
                .collection("seats").document(seatDocId)
                .update(
                    mapOf(
                        "occupantUid" to "",
                        "numericId" to "",
                        "occupantName" to "",
                        "initials" to "",
                        "photoURL" to "",
                        "country" to "India",
                        "bio" to "",
                        "genderAge" to "",
                        "peerId" to "",
                        "svipLevel" to 0,
                        "nobilityRank" to 0,
                        "muted" to false,
                        "hostMuted" to false,
                        "locked" to true,
                        "isSpeaking" to false,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateStealthMode(enabled: Boolean): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val path = "users/$uid"
        return try {
            firestore.collection("users").document(uid)
                .update(
                    mapOf(
                        "stealthMode" to enabled,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- LIVE CHAT & 3D GIFT BROADCASTS ---

    fun observeRoomMessages(roomId: String): Flow<List<LiveChatRecord>> {
        val path = "rooms/$roomId/messages"
        return firestore.collection("rooms").document(roomId)
            .collection("messages")
            .whereEqualTo("roomId", roomId)
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    val data = doc.data ?: return@mapNotNull null
                    val ts = doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    LiveChatRecord(
                        id = doc.id,
                        roomId = (data["roomId"] as? String) ?: roomId,
                        authorUid = (data["authorUid"] as? String).orEmpty(),
                        authorName = (data["authorName"] as? String) ?: "Member",
                        initials = (data["initials"] as? String) ?: "VM",
                        avatarStartHex = (data["avatarStartHex"] as? Number)?.toLong() ?: 0xFF3B82F6L,
                        avatarEndHex = (data["avatarEndHex"] as? Number)?.toLong() ?: 0xFF8B5CF6L,
                        photoURL = (data["photoURL"] as? String).orEmpty(),
                        roleBadge = (data["roleBadge"] as? String) ?: "Member",
                        text = (data["text"] as? String).orEmpty(),
                        giftLog = (data["giftLog"] as? Boolean) ?: false,
                        giftEmoji = (data["giftEmoji"] as? String).orEmpty(),
                        luckyPocketId = (data["luckyPocketId"] as? String).orEmpty(),
                        svipLevel = (data["svipLevel"] as? Number)?.toInt()?.coerceIn(0, 10) ?: 0,
                        nobilityRank = (data["nobilityRank"] as? Number)?.toInt()?.coerceIn(0, 10) ?: 0,
                        equippedFrame = (data["equippedFrame"] as? String).orEmpty(),
                        isOfficialReseller = (data["isOfficialReseller"] as? Boolean) ?: false,
                        resellerTitle = (data["resellerTitle"] as? String).orEmpty(),
                        familyId = (data["familyId"] as? String).orEmpty(),
                        familyTag = (data["familyTag"] as? String).orEmpty(),
                        familyCrest = (data["familyCrest"] as? String).orEmpty(),
                        entryBanner = (data["entryBanner"] as? Boolean) ?: false,
                        createdAtMs = ts?.toDate()?.time ?: System.currentTimeMillis()
                    )
                }.sortedBy { it.createdAtMs }.takeLast(45)
            }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (error is CancellationException && fsError == null) throw error
                FirestoreErrorHandler.handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                emit(emptyList())
            }
    }

    suspend fun sendRoomMessage(
        roomId: String,
        profile: LiveUserProfileRecord,
        roleBadge: String,
        text: String,
        giftLog: Boolean = false,
        giftEmoji: String = "",
        luckyPocketId: String = "",
        svipLevel: Int = profile.svipLevel,
        nobilityRank: Int = profile.nobilityRank,
        entryBanner: Boolean = false
    ): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val cleanText = text.trim().take(280)
        if (cleanText.isEmpty()) return Result.success(Unit)
        val path = "rooms/$roomId/messages"
        return try {
            val payload = mutableMapOf<String, Any>(
                "roomId" to roomId,
                "authorUid" to uid,
                "authorName" to com.example.ui.components.clampUnicodeCodePoints(profile.nickname.trim(), 40).ifBlank { "Member" },
                "initials" to profile.initials.take(3).ifBlank { "VM" },
                "avatarStartHex" to profile.avatarStartHex,
                "avatarEndHex" to profile.avatarEndHex,
                "photoURL" to profile.photoURL,
                "roleBadge" to roleBadge.take(16),
                "text" to cleanText,
                "giftLog" to giftLog,
                "giftEmoji" to giftEmoji.take(12),
                "svipLevel" to svipLevel.coerceIn(0, 10),
                "nobilityRank" to nobilityRank.coerceIn(0, 10),
                "equippedFrame" to profile.equippedFrame.take(40),
                "isOfficialReseller" to profile.isOfficialReseller,
                "resellerTitle" to profile.resellerTitle.take(40),
                "familyId" to profile.familyId.take(64),
                "familyTag" to profile.familyTag.take(4),
                "familyCrest" to profile.familyCrest.take(16),
                "entryBanner" to entryBanner,
                "createdAt" to FieldValue.serverTimestamp()
            )
            if (luckyPocketId.isNotBlank()) {
                payload["luckyPocketId"] = luckyPocketId.take(64)
            }
            firestore.collection("rooms").document(roomId).collection("messages").add(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun observeRoomGifts(roomId: String): Flow<List<LiveGiftEventRecord>> {
        val path = "rooms/$roomId/gifts"
        return firestore.collection("rooms").document(roomId)
            .collection("gifts")
            .whereEqualTo("roomId", roomId)
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    val data = doc.data ?: return@mapNotNull null
                    val ts = doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    LiveGiftEventRecord(
                        id = doc.id,
                        roomId = (data["roomId"] as? String) ?: roomId,
                        senderUid = (data["senderUid"] as? String).orEmpty(),
                        senderName = (data["senderName"] as? String) ?: "Member",
                        giftId = (data["giftId"] as? String) ?: "kiss",
                        targetSeatIndex = (data["targetSeatIndex"] as? Number)?.toInt() ?: 0,
                        quantity = (data["quantity"] as? Number)?.toInt() ?: 1,
                        createdAtMs = ts?.toDate()?.time ?: System.currentTimeMillis()
                    )
                }.sortedBy { it.createdAtMs }.takeLast(12)
            }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (error is CancellationException && fsError == null) throw error
                FirestoreErrorHandler.handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                emit(emptyList())
            }
    }

    suspend fun broadcastGiftEvent(
        roomId: String,
        profile: LiveUserProfileRecord,
        giftId: String,
        targetSeatIndex: Int,
        quantity: Int
    ): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val path = "rooms/$roomId/gifts"
        return try {
            firestore.collection("rooms").document(roomId).collection("gifts").add(
                mapOf(
                    "roomId" to roomId,
                    "senderUid" to uid,
                    "senderName" to com.example.ui.components.clampUnicodeCodePoints(profile.nickname.trim(), 40).ifBlank { "Member" },
                    "giftId" to giftId.take(32),
                    "targetSeatIndex" to targetSeatIndex.coerceIn(0, 11),
                    "quantity" to quantity.coerceIn(1, 999),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun observeRoomEntryEvents(roomId: String): Flow<List<LiveRoomEntryEventRecord>> {
        val path = "rooms/$roomId/events"
        return firestore.collection("rooms").document(roomId)
            .collection("events")
            .whereEqualTo("roomId", roomId)
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    val data = doc.data ?: return@mapNotNull null
                    val type = (data["type"] as? String).orEmpty()
                    if (type != "entryEffect") return@mapNotNull null
                    val ts = doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    LiveRoomEntryEventRecord(
                        id = doc.id,
                        roomId = (data["roomId"] as? String) ?: roomId,
                        type = type,
                        senderUid = (data["senderUid"] as? String).orEmpty(),
                        senderName = (data["senderName"] as? String) ?: "Member",
                        initials = (data["initials"] as? String) ?: "VC",
                        avatarStartHex = (data["avatarStartHex"] as? Number)?.toLong() ?: 0xFF3B82F6L,
                        avatarEndHex = (data["avatarEndHex"] as? Number)?.toLong() ?: 0xFF8B5CF6L,
                        photoURL = (data["photoURL"] as? String).orEmpty(),
                        svipLevel = ((data["svipLevel"] as? Number)?.toInt() ?: 1).coerceIn(1, 10),
                        createdAtMs = ts?.toDate()?.time ?: System.currentTimeMillis()
                    )
                }.sortedBy { it.createdAtMs }.takeLast(12)
            }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (error is CancellationException && fsError == null) throw error
                FirestoreErrorHandler.handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                emit(emptyList())
            }
    }

    suspend fun broadcastRoomEntryEvent(
        roomId: String,
        eventId: String,
        profile: LiveUserProfileRecord,
        svipLevel: Int
    ): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val path = "rooms/$roomId/events/$eventId"
        return try {
            val payload = mapOf(
                "roomId" to roomId,
                "type" to "entryEffect",
                "senderUid" to uid,
                "senderName" to com.example.ui.components.clampUnicodeCodePoints(profile.nickname.trim(), 40).ifBlank { "Member" },
                "initials" to profile.initials.take(3).ifBlank { "VC" },
                "avatarStartHex" to profile.avatarStartHex,
                "avatarEndHex" to profile.avatarEndHex,
                "photoURL" to profile.photoURL,
                "svipLevel" to svipLevel.coerceIn(1, 10),
                "createdAt" to FieldValue.serverTimestamp()
            )
            firestore.collection("rooms").document(roomId)
                .collection("events").document(eventId)
                .set(payload)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- SYNCHRONIZED 25-SECOND GLOBAL FOOD-RING GAME ROUNDS & LIVE BETS ---

    suspend fun settleOrFetchGameRound(
        roomId: String,
        roundNumber: Long
    ): Result<LiveGameRoundRecord> {
        val uid = auth.currentUser?.uid
        val roundId = "round_$roundNumber"
        val fallbackWinner = computeDeterministicWinningSlot(roomId, roundNumber)
        val seed = "$roomId:$roundNumber"
        if (uid == null) {
            return Result.success(
                LiveGameRoundRecord(
                    roomId = roomId,
                    roundNumber = roundNumber,
                    seed = seed,
                    winningSlot = fallbackWinner,
                    settled = true,
                    createdByUid = ""
                )
            )
        }
        val path = "rooms/$roomId/rounds/$roundId"
        return try {
            val roundRef = firestore.collection("rooms").document(roomId)
                .collection("rounds").document(roundId)
            val record = firestore.runTransaction { tx ->
                val snap = tx.get(roundRef)
                if (snap.exists()) {
                    val data = snap.data ?: emptyMap<String, Any>()
                    LiveGameRoundRecord(
                        roomId = (data["roomId"] as? String) ?: roomId,
                        roundNumber = (data["roundNumber"] as? Number)?.toLong() ?: roundNumber,
                        seed = (data["seed"] as? String) ?: seed,
                        winningSlot = (data["winningSlot"] as? Number)?.toInt() ?: fallbackWinner,
                        settled = (data["settled"] as? Boolean) ?: true,
                        createdByUid = (data["createdByUid"] as? String).orEmpty()
                    )
                } else {
                    tx.set(
                        roundRef,
                        mapOf(
                            "roomId" to roomId,
                            "roundNumber" to roundNumber,
                            "seed" to seed,
                            "winningSlot" to fallbackWinner,
                            "settled" to true,
                            "createdByUid" to uid,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                    LiveGameRoundRecord(
                        roomId = roomId,
                        roundNumber = roundNumber,
                        seed = seed,
                        winningSlot = fallbackWinner,
                        settled = true,
                        createdByUid = uid
                    )
                }
            }.await()
            Result.success(record)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, path)
            // Deterministic offline fallback guarantees identical slot across devices
            Result.success(
                LiveGameRoundRecord(
                    roomId = roomId,
                    roundNumber = roundNumber,
                    seed = seed,
                    winningSlot = fallbackWinner,
                    settled = true,
                    createdByUid = uid
                )
            )
        }
    }

    fun observeRoomGameRounds(roomId: String): Flow<List<LiveGameRoundRecord>> {
        val path = "rooms/$roomId/rounds"
        return firestore.collection("rooms").document(roomId)
            .collection("rounds")
            .whereEqualTo("roomId", roomId)
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    val data = doc.data ?: return@mapNotNull null
                    val ts = doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    LiveGameRoundRecord(
                        roomId = (data["roomId"] as? String) ?: roomId,
                        roundNumber = (data["roundNumber"] as? Number)?.toLong() ?: return@mapNotNull null,
                        seed = (data["seed"] as? String).orEmpty(),
                        winningSlot = (data["winningSlot"] as? Number)?.toInt() ?: 0,
                        settled = (data["settled"] as? Boolean) ?: true,
                        createdByUid = (data["createdByUid"] as? String).orEmpty(),
                        createdAtMs = ts?.toDate()?.time ?: 0L
                    )
                }.sortedByDescending { it.roundNumber }.take(12)
            }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (error is CancellationException && fsError == null) throw error
                FirestoreErrorHandler.handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                emit(emptyList())
            }
    }

    suspend fun upsertMyRoundBet(
        roomId: String,
        roundNumber: Long,
        profile: LiveUserProfileRecord,
        slotBets: Map<Int, Int>,
        payout: Int
    ): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val activeSlots = (0..7).count { (slotBets[it] ?: 0) > 0 }
        if (activeSlots > 6) {
            return Result.failure(IllegalArgumentException("Max 6 slots per round exceeded"))
        }
        val roundId = "round_$roundNumber"
        val path = "rooms/$roomId/rounds/$roundId/bets/$uid"
        val totalBet = (0..7).sumOf { (slotBets[it] ?: 0).coerceAtLeast(0).toLong() }
        if (totalBet > 3_000_000L) {
            return Result.failure(IllegalArgumentException("Max round bet of 3M Diamonds exceeded"))
        }
        return try {
            firestore.collection("rooms").document(roomId)
                .collection("rounds").document(roundId)
                .collection("bets").document(uid)
                .set(
                    mapOf(
                        "roomId" to roomId,
                        "roundNumber" to roundNumber,
                        "userId" to uid,
                        "nickname" to com.example.ui.components.clampUnicodeCodePoints(profile.nickname.trim(), 40).ifBlank { "Member" },
                        "initials" to profile.initials.take(3).ifBlank { "VM" },
                        "avatarStartHex" to profile.avatarStartHex,
                        "avatarEndHex" to profile.avatarEndHex,
                        "slot0" to (slotBets[0] ?: 0).coerceIn(0, 3_000_000),
                        "slot1" to (slotBets[1] ?: 0).coerceIn(0, 3_000_000),
                        "slot2" to (slotBets[2] ?: 0).coerceIn(0, 3_000_000),
                        "slot3" to (slotBets[3] ?: 0).coerceIn(0, 3_000_000),
                        "slot4" to (slotBets[4] ?: 0).coerceIn(0, 3_000_000),
                        "slot5" to (slotBets[5] ?: 0).coerceIn(0, 3_000_000),
                        "slot6" to (slotBets[6] ?: 0).coerceIn(0, 3_000_000),
                        "slot7" to (slotBets[7] ?: 0).coerceIn(0, 3_000_000),
                        "activeSlotCount" to activeSlots,
                        "totalBet" to totalBet.toInt().coerceIn(0, 3_000_000),
                        "payout" to payout.coerceIn(0, 1_000_000_000),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeRoundBets(roomId: String, roundNumber: Long): Flow<List<LiveRoundBetRecord>> {
        val roundId = "round_$roundNumber"
        val path = "rooms/$roomId/rounds/$roundId/bets"
        return firestore.collection("rooms").document(roomId)
            .collection("rounds").document(roundId)
            .collection("bets")
            .whereEqualTo("roomId", roomId)
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    val data = doc.data ?: return@mapNotNull null
                    val slots = (0..7).associateWith { idx ->
                        (data["slot$idx"] as? Number)?.toInt() ?: 0
                    }.filterValues { it > 0 }
                    LiveRoundBetRecord(
                        roomId = (data["roomId"] as? String) ?: roomId,
                        roundNumber = (data["roundNumber"] as? Number)?.toLong() ?: roundNumber,
                        userId = (data["userId"] as? String) ?: doc.id,
                        nickname = (data["nickname"] as? String) ?: "Player",
                        initials = (data["initials"] as? String) ?: "PL",
                        avatarStartHex = (data["avatarStartHex"] as? Number)?.toLong() ?: 0xFF3B82F6L,
                        avatarEndHex = (data["avatarEndHex"] as? Number)?.toLong() ?: 0xFF8B5CF6L,
                        slotBets = slots,
                        activeSlotCount = (data["activeSlotCount"] as? Number)?.toInt() ?: slots.size,
                        totalBet = (data["totalBet"] as? Number)?.toInt() ?: 0,
                        payout = (data["payout"] as? Number)?.toInt() ?: 0
                    )
                }
            }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (error is CancellationException && fsError == null) throw error
                FirestoreErrorHandler.handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                emit(emptyList())
            }
    }

    private fun parseUserProfile(snap: DocumentSnapshot, uid: String): LiveUserProfileRecord {
        val data = snap.data ?: emptyMap<String, Any>()
        return LiveUserProfileRecord(
            userId = (data["userId"] as? String) ?: uid,
            numericId = (data["numericId"] as? String).orEmpty(),
            nickname = (data["nickname"] as? String) ?: "Voice Member",
            initials = (data["initials"] as? String) ?: "VM",
            avatarStartHex = (data["avatarStartHex"] as? Number)?.toLong() ?: 0xFF3B82F6L,
            avatarEndHex = (data["avatarEndHex"] as? Number)?.toLong() ?: 0xFF8B5CF6L,
            photoURL = (data["photoURL"] as? String).orEmpty(),
            country = (data["country"] as? String) ?: "India",
            bio = (data["bio"] as? String) ?: "",
            genderAge = (data["genderAge"] as? String) ?: "✦ Live",
            diamonds = (data["diamonds"] as? Number)?.toInt() ?: 1200,
            knightXp = (data["knightXp"] as? Number)?.toInt() ?: 0,
            todaysPrize = (data["todaysPrize"] as? Number)?.toInt() ?: 0,
            svipLevel = (data["svipLevel"] as? Number)?.toInt()?.coerceIn(0, 10) ?: 0,
            nobilityRank = (data["nobilityRank"] as? Number)?.toInt()?.coerceIn(0, 10) ?: 0,
            stealthMode = (data["stealthMode"] as? Boolean) ?: false,
            equippedFrame = (data["equippedFrame"] as? String).orEmpty(),
            isOfficialReseller = (data["isOfficialReseller"] as? Boolean) ?: false,
            resellerTitle = (data["resellerTitle"] as? String).orEmpty(),
            resellerStock = (data["resellerStock"] as? Number)?.toInt()?.coerceAtLeast(0) ?: 0,
            totalCustomerRecharges = (data["totalCustomerRecharges"] as? Number)?.toInt()?.coerceAtLeast(0) ?: 0,
            lastTransferId = (data["lastTransferId"] as? String).orEmpty(),
            familyId = (data["familyId"] as? String).orEmpty(),
            familyTag = (data["familyTag"] as? String).orEmpty(),
            familyCrest = (data["familyCrest"] as? String).orEmpty(),
            createdAt = snap.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
            updatedAt = snap.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        )
    }
}

fun LiveUserProfileRecord.toUserProfile(roleBadge: String = "Member"): UserProfile {
    val startColor = Color(avatarStartHex)
    val endColor = Color(avatarEndHex)
    val ringColor = svipTierForLevel(svipLevel)?.glowColor ?: Color(0xFFFFD54F)
    return UserProfile(
        id = userId,
        numericId = numericId,
        name = nickname,
        avatar = AvatarVisual(
            initials = initials.ifBlank { "VM" },
            gradientStart = startColor,
            gradientEnd = endColor,
            ringColor = ringColor,
            emojiAcc = "",
            photoURL = photoURL
        ),
        roleBadge = roleBadge,
        vipTag = if (svipLevel > 0) "SVIP $svipLevel" else "Live",
        isStar = roleBadge == "Host" || svipLevel >= 5,
        followersLabel = "Live",
        genderAge = genderAge.ifBlank { "✦ Live" },
        country = country.ifBlank { "India" },
        isMember = true,
        bio = bio.ifBlank { "Live on Voice Club 3D" },
        achievement = if (svipLevel > 0) "SVIP $svipLevel" else if (todaysPrize > 0) "Winner" else "Explorer",
        honor = knightXp,
        giftWealth = diamonds,
        svipLevel = svipLevel,
        nobilityRank = nobilityRank,
        stealthMode = stealthMode,
        equippedFrame = equippedFrame,
        isOfficialReseller = isOfficialReseller,
        resellerTitle = resellerTitle,
        familyId = familyId,
        familyTag = familyTag,
        familyCrest = familyCrest,
        coupleSlot = null,
        friendSlots = emptyList()
    )
}

fun LivePresenceRecord.toUserProfile(roleBadge: String = "Member"): UserProfile {
    val ringColor = svipTierForLevel(svipLevel)?.glowColor ?: Color(0xFF60A5FA)
    return UserProfile(
        id = userId,
        numericId = numericId,
        name = nickname,
        avatar = AvatarVisual(
            initials = initials.ifBlank { "VM" },
            gradientStart = Color(avatarStartHex),
            gradientEnd = Color(avatarEndHex),
            ringColor = ringColor,
            emojiAcc = "",
            photoURL = photoURL
        ),
        roleBadge = roleBadge,
        vipTag = if (svipLevel > 0) "SVIP $svipLevel" else "Online",
        isStar = roleBadge == "Host" || svipLevel >= 5,
        followersLabel = "Online",
        genderAge = genderAge.ifBlank { "✦ Live" },
        country = country.ifBlank { "India" },
        isMember = true,
        bio = bio.ifBlank { "Online in Voice Club" },
        achievement = if (svipLevel > 0) "SVIP $svipLevel" else "Live",
        honor = 0,
        giftWealth = 0,
        svipLevel = svipLevel,
        nobilityRank = nobilityRank,
        stealthMode = stealthMode,
        equippedFrame = equippedFrame,
        familyId = familyId,
        familyTag = familyTag,
        familyCrest = familyCrest,
        coupleSlot = null,
        friendSlots = emptyList()
    )
}
