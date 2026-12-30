package com.example.data

import android.content.Context
import androidx.annotation.Keep
import androidx.compose.ui.graphics.Color
import com.example.R
import com.example.firebase.FirestoreErrorHandler
import com.example.firebase.OperationType
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.Locale
import java.util.UUID

data class SvipTierSpec(
    val level: Int,
    val priceInr: Int,
    val title: String,
    val gradientStart: Color,
    val gradientMid: Color,
    val gradientEnd: Color,
    val glowColor: Color,
    val chatTextColor: Color,
    val perks: List<String>
) {
    val label: String get() = "SVIP $level"
    val hasSeatProtection: Boolean get() = level >= 1
}

/** Official 10-tier SVIP membership catalog matching firestore.rules pricing strictly. */
val OFFICIAL_SVIP_TIERS: List<SvipTierSpec> = listOf(
    SvipTierSpec(
        level = 1,
        priceInr = 1_000,
        title = "Emerald Nine-Tailed Spirit",
        gradientStart = Color(0xFF047857),
        gradientMid = Color(0xFFA7F3D0),
        gradientEnd = Color(0xFF065F46),
        glowColor = Color(0xFF10B981),
        chatTextColor = Color(0xFFA7F3D0),
        perks = listOf(
            "Emerald Nine-Tailed Spirit entry showcase",
            "Silver-green metallic [SVIP 1] shield banner",
            "Glowing emerald-silver mic-seat frame & ring",
            "Highlighted room chat notice & seat shield"
        )
    ),
    SvipTierSpec(
        level = 2,
        priceInr = 3_000,
        title = "Frost-Flame Wolf",
        gradientStart = Color(0xFF0369A1),
        gradientMid = Color(0xFF7DD3FC),
        gradientEnd = Color(0xFFB45309),
        glowColor = Color(0xFF38BDF8),
        chatTextColor = Color(0xFFBAE6FD),
        perks = listOf(
            "Frost-Flame Wolf entry showcase & lightning",
            "Blue-gold metallic [SVIP 2] shield banner",
            "Electric blue & frost-gold mic-seat frame",
            "Priority seat protection shield"
        )
    ),
    SvipTierSpec(
        level = 3,
        priceInr = 6_000,
        title = "Mystic Violet Serpent",
        gradientStart = Color(0xFF7E22CE),
        gradientMid = Color(0xFFE9D5FF),
        gradientEnd = Color(0xFF581C87),
        glowColor = Color(0xFFC084FC),
        chatTextColor = Color(0xFFE9D5FF),
        perks = listOf(
            "Mystic Violet Serpent coiling entry aura",
            "Royal violet metallic [SVIP 3] shield banner",
            "Lavender-magenta energy mic-seat frame",
            "Seat protection vs lower tiers"
        )
    ),
    SvipTierSpec(
        level = 4,
        priceInr = 8_000,
        title = "Crimson-Magenta Pegasus",
        gradientStart = Color(0xFFBE185D),
        gradientMid = Color(0xFFFBCFE8),
        gradientEnd = Color(0xFF9F1239),
        glowColor = Color(0xFFEC4899),
        chatTextColor = Color(0xFFFBCFE8),
        perks = listOf(
            "Crimson-Magenta winged Pegasus entry burst",
            "Ruby-magenta metallic [SVIP 4] shield banner",
            "Radiant pink-crimson mic-seat halo ring",
            "Exclusive SVIP gifts & VIP chat bubble"
        )
    ),
    SvipTierSpec(
        level = 5,
        priceInr = 9_500,
        title = "Blazing Inferno Phoenix",
        gradientStart = Color(0xFFEA580C),
        gradientMid = Color(0xFFFDE047),
        gradientEnd = Color(0xFF991B1B),
        glowColor = Color(0xFFFF6D00),
        chatTextColor = Color(0xFFFED7AA),
        perks = listOf(
            "Blazing Inferno Phoenix flame-wing entry",
            "Molten gold-crimson [SVIP 5] shield banner",
            "Fiery amber ember mic-seat frame & ring",
            "Elevated seat shield priority"
        )
    ),
    SvipTierSpec(
        level = 6,
        priceInr = 11_500,
        title = "Golden Flame Tiger",
        gradientStart = Color(0xFFB45309),
        gradientMid = Color(0xFFFDE68A),
        gradientEnd = Color(0xFF78350F),
        glowColor = Color(0xFFFBBF24),
        chatTextColor = Color(0xFFFEF3C7),
        perks = listOf(
            "Roaring Golden Flame Tiger solar entry",
            "Heavy sculpted gold [SVIP 6] shield banner",
            "Blazing amber-gold mic-seat halo ring",
            "Priority VIP chat & seat shield"
        )
    ),
    SvipTierSpec(
        level = 7,
        priceInr = 14_000,
        title = "Celestial Sun Lion",
        gradientStart = Color(0xFF6D28D9),
        gradientMid = Color(0xFFFFFBEB),
        gradientEnd = Color(0xFFD97706),
        glowColor = Color(0xFFFDE047),
        chatTextColor = Color(0xFFFFF7CD),
        perks = listOf(
            "Celestial Sun Lion starburst shockwave entry",
            "Ornate gold-purple [SVIP 7] royal banner",
            "Radiant white-gold mic-seat halo ring",
            "Anti-Mute / Anti-Kick seat shield"
        )
    ),
    SvipTierSpec(
        level = 8,
        priceInr = 16_000,
        title = "Infernal Gold-Black Dragon",
        gradientStart = Color(0xFF1C1917),
        gradientMid = Color(0xFFFACC15),
        gradientEnd = Color(0xFF78350F),
        glowColor = Color(0xFFF59E0B),
        chatTextColor = Color(0xFFFDE68A),
        perks = listOf(
            "Infernal Obsidian-Gold Dragon vortex entry",
            "Black-gold imperial [SVIP 8] shield banner",
            "Rotating crown obsidian-gold mic-seat frame",
            "Anti-Kick shield & Ghost Stealth Mode"
        )
    ),
    SvipTierSpec(
        level = 9,
        priceInr = 17_500,
        title = "Rainbow Imperial Dragon",
        gradientStart = Color(0xFF0891B2),
        gradientMid = Color(0xFFFDE047),
        gradientEnd = Color(0xFFBE123C),
        glowColor = Color(0xFF22D3EE),
        chatTextColor = Color(0xFFE0F2FE),
        perks = listOf(
            "Iridescent Rainbow Imperial Dragon entry",
            "Jeweled gold prismatic [SVIP 9] banner",
            "Multi-color crown & prism mic-seat aura",
            "All SVIP gifts, shield & Stealth Mode"
        )
    ),
    SvipTierSpec(
        level = 10,
        priceInr = 19_599,
        title = "Supreme Celestial Warrior",
        gradientStart = Color(0xFFFFD700),
        gradientMid = Color(0xFFFFFBEB),
        gradientEnd = Color(0xFFB45309),
        glowColor = Color(0xFFFFE066),
        chatTextColor = Color(0xFFFFF3B0),
        perks = listOf(
            "Full-screen Celestial Warrior & Twin Dragon",
            "Supreme diamond-gold [SVIP 10] crown banner",
            "Apex winged-gold crown mic-seat royal aura",
            "Max shield, Stealth Mode & all SVIP gifts"
        )
    )
)

fun svipTierForLevel(level: Int): SvipTierSpec? =
    OFFICIAL_SVIP_TIERS.firstOrNull { it.level == level }

@Keep
@IgnoreExtraProperties
data class SvipOrderRecord(
    val orderId: String = "",
    val uid: String = "",
    val authUid: String = "",
    val userNumericId: String = "",
    val userEmail: String = "",
    val username: String = "",
    val svipLevel: Int = 1,
    val amountINR: Int = 1000,
    val paymentRef: String = "",
    val status: String = "pending",
    val reviewedByUid: String = "",
    val createdAtMs: Long = 0L,
    val updatedAtMs: Long = 0L
)

@Keep
@IgnoreExtraProperties
data class FollowTargetRecord(
    val targetUid: String = "",
    val numericId: String = "",
    val nickname: String = "",
    val initials: String = "VC",
    val avatarStartHex: Long = 0xFFF59E0BL,
    val avatarEndHex: Long = 0xFF9333EAL,
    val photoURL: String = "",
    val svipLevel: Int = 0,
    val createdAtMs: Long = 0L
)

@Keep
@IgnoreExtraProperties
data class GlobalPresenceRecord(
    val userId: String = "",
    val numericId: String = "",
    val nickname: String = "",
    val initials: String = "VC",
    val avatarStartHex: Long = 0xFFF59E0BL,
    val avatarEndHex: Long = 0xFF9333EAL,
    val photoURL: String = "",
    val svipLevel: Int = 0,
    val equippedFrame: String = "",
    val isOnline: Boolean = false,
    val currentRoomId: String = "",
    val currentRoomTitle: String = "",
    val lastActiveMs: Long = 0L
) {
    /** Treat presence stale if heartbeat stopped for more than 95 seconds. */
    fun isEffectivelyOnline(nowMs: Long = System.currentTimeMillis()): Boolean =
        isOnline && (lastActiveMs == 0L || (nowMs - lastActiveMs) <= PRESENCE_STALE_WINDOW_MS)

    fun toUserProfile(): UserProfile = UserProfile(
        id = userId,
        numericId = numericId,
        name = nickname.ifBlank { "Player" },
        avatar = AvatarVisual(
            initials = initials.ifBlank { "VC" },
            gradientStart = Color(avatarStartHex.toInt()),
            gradientEnd = Color(avatarEndHex.toInt()),
            ringColor = svipTierForLevel(svipLevel)?.glowColor ?: Color(0xFFF5C451),
            photoURL = photoURL
        ),
        roleBadge = if (svipLevel > 0) "SVIP $svipLevel" else "Member",
        vipTag = if (svipLevel > 0) "SVIP $svipLevel" else "",
        isStar = svipLevel >= 5,
        followersLabel = "",
        genderAge = "",
        bio = "",
        achievement = if (svipLevel > 0) "SVIP $svipLevel" else "Voice Club Member",
        honor = svipLevel * 1000,
        giftWealth = 0,
        svipLevel = svipLevel,
        equippedFrame = equippedFrame
    )

    companion object {
        const val PRESENCE_STALE_WINDOW_MS = 95_000L
    }
}

data class FollowedUserLiveEntry(
    val target: FollowTargetRecord,
    val presence: GlobalPresenceRecord?
) {
    val effectiveSvipLevel: Int
        get() = maxOf(target.svipLevel, presence?.svipLevel ?: 0)

    val effectivePhotoUrl: String
        get() = presence?.photoURL?.takeIf { it.isNotBlank() } ?: target.photoURL

    val effectiveName: String
        get() = presence?.nickname?.takeIf { it.isNotBlank() } ?: target.nickname

    val effectiveNumericId: String
        get() = presence?.numericId?.takeIf { it.isNotBlank() } ?: target.numericId

    val avatarVisual: AvatarVisual
        get() = AvatarVisual(
            initials = presence?.initials?.takeIf { it.isNotBlank() } ?: target.initials,
            gradientStart = Color((presence?.avatarStartHex ?: target.avatarStartHex).toInt()),
            gradientEnd = Color((presence?.avatarEndHex ?: target.avatarEndHex).toInt()),
            ringColor = svipTierForLevel(effectiveSvipLevel)?.glowColor ?: Color(0xFFF5C451),
            photoURL = effectivePhotoUrl
        )

    fun isOnlineNow(nowMs: Long = System.currentTimeMillis()): Boolean =
        presence?.isEffectivelyOnline(nowMs) == true

    fun activeRoomId(nowMs: Long = System.currentTimeMillis()): String =
        if (isOnlineNow(nowMs)) presence?.currentRoomId.orEmpty() else ""

    fun activeRoomTitle(nowMs: Long = System.currentTimeMillis()): String =
        if (isOnlineNow(nowMs)) presence?.currentRoomTitle.orEmpty() else ""

    fun toUserProfile(): UserProfile = UserProfile(
        id = target.targetUid,
        numericId = effectiveNumericId,
        name = effectiveName,
        avatar = avatarVisual,
        roleBadge = if (effectiveSvipLevel > 0) "SVIP $effectiveSvipLevel" else "Member",
        vipTag = if (effectiveSvipLevel > 0) "SVIP $effectiveSvipLevel" else "",
        isStar = effectiveSvipLevel >= 5,
        followersLabel = "",
        genderAge = "",
        bio = "",
        achievement = if (effectiveSvipLevel > 0) "SVIP $effectiveSvipLevel" else "Voice Club Member",
        honor = effectiveSvipLevel * 1000,
        giftWealth = 0,
        svipLevel = effectiveSvipLevel,
        equippedFrame = presence?.equippedFrame.orEmpty()
    )
}

class SvipRepository(context: Context) {

    private val databaseId: String = context.getString(R.string.firestore_database_id)
    private val firestore: FirebaseFirestore by lazy { FirebaseFirestore.getInstance(databaseId) }
    private val auth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }

    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Please sign in to continue.")

    fun isCurrentUserAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        return user.email?.trim()?.equals(CoinRechargeRepository.ADMIN_EMAIL, ignoreCase = true) == true &&
            user.isEmailVerified
    }

    fun observeMySvipOrders(uid: String): Flow<List<SvipOrderRecord>> {
        val path = "svipOrders"
        return firestore.collection("svipOrders")
            .whereEqualTo("uid", uid)
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull(::parseOrder)
                    .sortedByDescending { it.createdAtMs }
            }
            .catch { e ->
                if (e is CancellationException) throw e
                FirestoreErrorHandler.handleFirestoreError(e, OperationType.LIST, path)
                emit(emptyList())
            }
    }

    fun observeAllPendingSvipOrders(): Flow<List<SvipOrderRecord>> {
        val path = "svipOrders"
        return firestore.collection("svipOrders")
            .whereEqualTo("status", "pending")
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull(::parseOrder)
                    .sortedByDescending { it.createdAtMs }
            }
            .catch { e ->
                if (e is CancellationException) throw e
                FirestoreErrorHandler.handleFirestoreError(e, OperationType.LIST, path)
                emit(emptyList())
            }
    }

    suspend fun submitSvipOrder(
        tier: SvipTierSpec,
        username: String,
        paymentRefRaw: String,
        userNumericId: String = ""
    ): Result<String> {
        val orderId = "svip_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}"
        val path = "svipOrders/$orderId"
        return try {
            val uid = requireUserId()
            val utr = paymentRefRaw.trim()
            if (!CoinRechargeRepository.isValidUtr(utr)) {
                return Result.failure(IllegalArgumentException("Enter a valid 12-digit UTR / Payment Reference ID."))
            }
            val safeEmail = auth.currentUser?.email?.trim()?.lowercase(Locale.ROOT).orEmpty().take(120)
            val safeUsername = username.trim().take(40).ifBlank { "Player ${uid.take(4).uppercase()}" }
            val safeNumericId = userNumericId.trim()
                .takeIf { VoiceClubFirestoreRepository.isValidNumericUserId(it) }.orEmpty()
            val payload = mapOf(
                "orderId" to orderId,
                "uid" to uid,
                "authUid" to uid,
                "userNumericId" to safeNumericId,
                "userEmail" to safeEmail,
                "username" to safeUsername,
                "svipLevel" to tier.level,
                "amountINR" to tier.priceInr,
                "paymentRef" to utr,
                "utr" to utr,
                "status" to "pending",
                "reviewedByUid" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            firestore.collection("svipOrders").document(orderId).set(payload).await()
            Result.success(orderId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun approveSvipOrder(orderId: String): Result<Int> {
        val path = "svipOrders/$orderId"
        return try {
            val adminUid = requireUserId()
            if (!isCurrentUserAdmin()) {
                return Result.failure(SecurityException("Only the admin can approve SVIP orders."))
            }
            val orderRef = firestore.collection("svipOrders").document(orderId)
            val grantedLevel = firestore.runTransaction { tx ->
                val orderSnap = tx.get(orderRef)
                if (!orderSnap.exists()) throw IllegalStateException("SVIP order not found.")
                if (orderSnap.getString("status") != "pending") {
                    throw IllegalStateException("SVIP order has already been reviewed.")
                }
                val targetUid = orderSnap.getString("uid").orEmpty()
                if (targetUid.isBlank()) throw IllegalStateException("Order is missing user ID.")
                val purchasedLevel = (orderSnap.getLong("svipLevel") ?: 0L).toInt().coerceIn(1, 10)

                val userRef = firestore.collection("users").document(targetUid)
                val userSnap = tx.get(userRef)
                if (!userSnap.exists()) throw IllegalStateException("User profile not found for UID: $targetUid")
                val numericId = userSnap.getString("numericId").orEmpty()
                    .ifBlank { orderSnap.getString("userNumericId").orEmpty() }
                val indexRef = if (VoiceClubFirestoreRepository.isValidNumericUserId(numericId)) {
                    firestore.collection("userIds").document(numericId)
                } else null
                val indexSnap = indexRef?.let { tx.get(it) }

                tx.update(
                    userRef,
                    mapOf(
                        "svipLevel" to purchasedLevel,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                if (indexRef != null && indexSnap != null && indexSnap.exists()) {
                    tx.update(
                        indexRef,
                        mapOf(
                            "svipLevel" to purchasedLevel,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                tx.update(
                    orderRef,
                    mapOf(
                        "status" to "approved",
                        "reviewedByUid" to adminUid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                purchasedLevel
            }.await()
            Result.success(grantedLevel)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun rejectSvipOrder(orderId: String): Result<Unit> {
        val path = "svipOrders/$orderId"
        return try {
            val adminUid = requireUserId()
            if (!isCurrentUserAdmin()) {
                return Result.failure(SecurityException("Only the admin can reject SVIP orders."))
            }
            val orderRef = firestore.collection("svipOrders").document(orderId)
            firestore.runTransaction { tx ->
                val orderSnap = tx.get(orderRef)
                if (!orderSnap.exists()) throw IllegalStateException("SVIP order not found.")
                if (orderSnap.getString("status") != "pending") {
                    throw IllegalStateException("SVIP order has already been reviewed.")
                }
                tx.update(
                    orderRef,
                    mapOf(
                        "status" to "rejected",
                        "reviewedByUid" to adminUid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /** Direct admin grant accepting a 7-digit numeric User ID, email, or Firebase Auth UID. */
    suspend fun directAdminGrantSvip(targetIdentifierRaw: String, svipLevel: Int): Result<Int> {
        val identifier = targetIdentifierRaw.trim()
        val initialPath = "users/$identifier"
        return try {
            requireUserId()
            if (!isCurrentUserAdmin()) {
                return Result.failure(SecurityException("Only the admin can grant SVIP."))
            }
            if (identifier.isBlank()) {
                return Result.failure(IllegalArgumentException("Enter a valid 7-digit User ID, Email, or UID."))
            }
            if (svipLevel !in 0..10) {
                return Result.failure(IllegalArgumentException("SVIP level must be between 0 and 10."))
            }

            val resolvedUid = when {
                VoiceClubFirestoreRepository.isValidNumericUserId(identifier) -> {
                    val idxSnap = firestore.collection("userIds").document(identifier).get().await()
                    if (!idxSnap.exists()) {
                        return Result.failure(IllegalStateException("No player found with User ID: $identifier"))
                    }
                    idxSnap.getString("authUid")?.takeIf { it.isNotBlank() }
                        ?: return Result.failure(IllegalStateException("Invalid index entry for User ID: $identifier"))
                }
                identifier.contains("@") -> {
                    val querySnap = firestore.collection("users")
                        .whereEqualTo("email", identifier.lowercase(Locale.ROOT))
                        .limit(1)
                        .get()
                        .await()
                    querySnap.documents.firstOrNull()?.id
                        ?: return Result.failure(IllegalStateException("No user found with email: $identifier"))
                }
                else -> identifier
            }

            val userRef = firestore.collection("users").document(resolvedUid)
            val updatedLevel = firestore.runTransaction { tx ->
                val snap = tx.get(userRef)
                if (!snap.exists()) throw IllegalStateException("No user found with ID: $resolvedUid")
                val numericId = snap.getString("numericId").orEmpty()
                val indexRef = if (VoiceClubFirestoreRepository.isValidNumericUserId(numericId)) {
                    firestore.collection("userIds").document(numericId)
                } else null
                val indexSnap = indexRef?.let { tx.get(it) }

                tx.update(
                    userRef,
                    mapOf(
                        "svipLevel" to svipLevel,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                if (indexRef != null && indexSnap != null && indexSnap.exists()) {
                    tx.update(
                        indexRef,
                        mapOf(
                            "svipLevel" to svipLevel,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                svipLevel
            }.await()
            Result.success(updatedLevel)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.UPDATE, initialPath)
            Result.failure(e)
        }
    }

    private fun parseOrder(snap: DocumentSnapshot): SvipOrderRecord? {
        val orderId = snap.getString("orderId") ?: snap.id
        if (orderId.isBlank()) return null
        val ref = snap.getString("utr")?.takeIf { it.isNotBlank() }
            ?: snap.getString("paymentRef").orEmpty()
        val uid = snap.getString("uid").orEmpty()
        return SvipOrderRecord(
            orderId = orderId,
            uid = uid,
            authUid = snap.getString("authUid")?.takeIf { it.isNotBlank() } ?: uid,
            userNumericId = snap.getString("userNumericId").orEmpty(),
            userEmail = snap.getString("userEmail").orEmpty(),
            username = snap.getString("username").orEmpty(),
            svipLevel = (snap.getLong("svipLevel") ?: 1L).toInt().coerceIn(1, 10),
            amountINR = (snap.getLong("amountINR") ?: 0L).toInt(),
            paymentRef = ref,
            status = snap.getString("status") ?: "pending",
            reviewedByUid = snap.getString("reviewedByUid").orEmpty(),
            createdAtMs = snap.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?.toDate()?.time ?: 0L,
            updatedAtMs = snap.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?.toDate()?.time ?: 0L
        )
    }
}

class SocialPresenceRepository(context: Context) {

    private val databaseId: String = context.getString(R.string.firestore_database_id)
    private val firestore: FirebaseFirestore by lazy { FirebaseFirestore.getInstance(databaseId) }
    private val auth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }

    private fun currentUidOrNull(): String? = auth.currentUser?.uid

    fun observeFollowing(userId: String): Flow<List<FollowTargetRecord>> {
        val path = "users/$userId/following"
        return firestore.collection("users").document(userId)
            .collection("following")
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull { doc ->
                    val targetUid = doc.getString("targetUid") ?: doc.id
                    if (targetUid.isBlank()) return@mapNotNull null
                    FollowTargetRecord(
                        targetUid = targetUid,
                        numericId = doc.getString("numericId").orEmpty(),
                        nickname = doc.getString("nickname").orEmpty().ifBlank { "Player" },
                        initials = doc.getString("initials").orEmpty().ifBlank { "VC" },
                        avatarStartHex = doc.getLong("avatarStartHex") ?: 0xFFF59E0BL,
                        avatarEndHex = doc.getLong("avatarEndHex") ?: 0xFF9333EAL,
                        photoURL = doc.getString("photoURL").orEmpty(),
                        svipLevel = (doc.getLong("svipLevel") ?: 0L).toInt().coerceIn(0, 10),
                        createdAtMs = doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            ?.toDate()?.time ?: 0L
                    )
                }.sortedByDescending { it.createdAtMs }
            }
            .catch { e ->
                if (e is CancellationException) throw e
                FirestoreErrorHandler.handleFirestoreError(e, OperationType.LIST, path)
                emit(emptyList())
            }
    }

    fun observeFollowersCount(userId: String): Flow<Int> {
        val path = "users/$userId/followers"
        return firestore.collection("users").document(userId)
            .collection("followers")
            .snapshots()
            .map { it.size() }
            .catch { e ->
                if (e is CancellationException) throw e
                FirestoreErrorHandler.handleFirestoreError(e, OperationType.LIST, path)
                emit(0)
            }
    }

    fun observeFollowingCount(userId: String): Flow<Int> {
        val path = "users/$userId/following"
        return firestore.collection("users").document(userId)
            .collection("following")
            .snapshots()
            .map { it.size() }
            .catch { e ->
                if (e is CancellationException) throw e
                FirestoreErrorHandler.handleFirestoreError(e, OperationType.LIST, path)
                emit(0)
            }
    }

    suspend fun followUser(
        myProfile: LiveUserProfileRecord,
        target: UserProfile
    ): Result<Unit> {
        val uid = currentUidOrNull() ?: return Result.failure(IllegalStateException("Please sign in first."))
        if (target.id.isBlank() || target.id == uid) return Result.success(Unit)
        val path = "users/$uid/following/${target.id}"
        return try {
            val safeTargetNumeric = target.numericId.trim()
                .takeIf { VoiceClubFirestoreRepository.isValidNumericUserId(it) }.orEmpty()
            val safeMyNumeric = myProfile.numericId.trim()
                .takeIf { VoiceClubFirestoreRepository.isValidNumericUserId(it) }.orEmpty()
            val targetPayload = mapOf(
                "targetUid" to target.id,
                "numericId" to safeTargetNumeric,
                "nickname" to target.name.trim().take(32).ifBlank { "Player" },
                "initials" to target.avatar.initials.trim().take(3).ifBlank { "VC" },
                "avatarStartHex" to target.avatar.gradientStart.value.toLong(),
                "avatarEndHex" to target.avatar.gradientEnd.value.toLong(),
                "photoURL" to target.avatar.photoURL,
                "svipLevel" to target.svipLevel.coerceIn(0, 10),
                "createdAt" to FieldValue.serverTimestamp()
            )
            // Note: Compose Color.value is packed ULong — convert cleanly via argb helper
            val fixedTargetPayload = targetPayload + mapOf(
                "avatarStartHex" to colorToArgbLong(target.avatar.gradientStart),
                "avatarEndHex" to colorToArgbLong(target.avatar.gradientEnd)
            )
            val followerPayload = mapOf(
                "followerUid" to uid,
                "numericId" to safeMyNumeric,
                "nickname" to myProfile.nickname.trim().take(32).ifBlank { "Player" },
                "initials" to myProfile.initials.trim().take(3).ifBlank { "VC" },
                "avatarStartHex" to myProfile.avatarStartHex,
                "avatarEndHex" to myProfile.avatarEndHex,
                "photoURL" to myProfile.photoURL,
                "svipLevel" to myProfile.svipLevel.coerceIn(0, 10),
                "createdAt" to FieldValue.serverTimestamp()
            )
            val batch = firestore.batch()
            val followingRef = firestore.collection("users").document(uid)
                .collection("following").document(target.id)
            val followerRef = firestore.collection("users").document(target.id)
                .collection("followers").document(uid)
            batch.set(followingRef, fixedTargetPayload)
            batch.set(followerRef, followerPayload)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun unfollowUser(targetUid: String): Result<Unit> {
        val uid = currentUidOrNull() ?: return Result.failure(IllegalStateException("Please sign in first."))
        if (targetUid.isBlank()) return Result.success(Unit)
        val path = "users/$uid/following/$targetUid"
        return try {
            val batch = firestore.batch()
            val followingRef = firestore.collection("users").document(uid)
                .collection("following").document(targetUid)
            val followerRef = firestore.collection("users").document(targetUid)
                .collection("followers").document(uid)
            batch.delete(followingRef)
            batch.delete(followerRef)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeOnlineGlobalPresence(): Flow<Map<String, GlobalPresenceRecord>> {
        val path = "presence"
        return firestore.collection("presence")
            .whereEqualTo("isOnline", true)
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull(::parseGlobalPresence)
                    .associateBy { it.userId }
            }
            .catch { e ->
                if (e is CancellationException) throw e
                FirestoreErrorHandler.handleFirestoreError(e, OperationType.LIST, path)
                emit(emptyMap())
            }
    }

    suspend fun upsertGlobalPresence(
        profile: LiveUserProfileRecord,
        isOnline: Boolean,
        currentRoomId: String = "",
        currentRoomTitle: String = ""
    ) {
        val uid = currentUidOrNull() ?: return
        val path = "presence/$uid"
        try {
            val safeNumeric = profile.numericId.trim()
                .takeIf { VoiceClubFirestoreRepository.isValidNumericUserId(it) }.orEmpty()
            val payload = mapOf(
                "userId" to uid,
                "numericId" to safeNumeric,
                "nickname" to profile.nickname.trim().take(32).ifBlank { "Player" },
                "initials" to profile.initials.trim().take(3).ifBlank { "VC" },
                "avatarStartHex" to profile.avatarStartHex,
                "avatarEndHex" to profile.avatarEndHex,
                "photoURL" to profile.photoURL,
                "svipLevel" to profile.svipLevel.coerceIn(0, 10),
                "equippedFrame" to profile.equippedFrame.trim().take(40),
                "isOnline" to isOnline,
                "currentRoomId" to (if (isOnline) currentRoomId.trim().take(64) else ""),
                "currentRoomTitle" to (if (isOnline) currentRoomTitle.trim().take(64) else ""),
                "lastActive" to FieldValue.serverTimestamp()
            )
            firestore.collection("presence").document(uid)
                .set(payload, SetOptions.merge())
                .await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, path)
        }
    }

    private fun parseGlobalPresence(doc: DocumentSnapshot): GlobalPresenceRecord? {
        val userId = doc.getString("userId") ?: doc.id
        if (userId.isBlank()) return null
        return GlobalPresenceRecord(
            userId = userId,
            numericId = doc.getString("numericId").orEmpty(),
            nickname = doc.getString("nickname").orEmpty(),
            initials = doc.getString("initials").orEmpty().ifBlank { "VC" },
            avatarStartHex = doc.getLong("avatarStartHex") ?: 0xFFF59E0BL,
            avatarEndHex = doc.getLong("avatarEndHex") ?: 0xFF9333EAL,
            photoURL = doc.getString("photoURL").orEmpty(),
            svipLevel = (doc.getLong("svipLevel") ?: 0L).toInt().coerceIn(0, 10),
            equippedFrame = doc.getString("equippedFrame").orEmpty().take(40),
            isOnline = doc.getBoolean("isOnline") ?: false,
            currentRoomId = doc.getString("currentRoomId").orEmpty(),
            currentRoomTitle = doc.getString("currentRoomTitle").orEmpty(),
            lastActiveMs = doc.getTimestamp("lastActive", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?.toDate()?.time ?: 0L
        )
    }

    private fun colorToArgbLong(color: Color): Long {
        val a = (color.alpha * 255f).toInt().coerceIn(0, 255)
        val r = (color.red * 255f).toInt().coerceIn(0, 255)
        val g = (color.green * 255f).toInt().coerceIn(0, 255)
        val b = (color.blue * 255f).toInt().coerceIn(0, 255)
        return ((a shl 24) or (r shl 16) or (g shl 8) or b).toLong()
    }
}
