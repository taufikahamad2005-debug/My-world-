package com.example.data

import android.content.Context
import androidx.annotation.Keep
import androidx.compose.ui.graphics.Color
import com.example.R
import com.example.firebase.FirestoreErrorHandler
import com.example.firebase.OperationType
import com.google.firebase.auth.FirebaseAuth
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
import kotlin.math.ceil

const val FRAME_DURATION_30_DAYS_MS: Long = 30L * 24L * 60L * 60L * 1000L
const val DEFAULT_ROOM_BACKGROUND_THEME_ID: String = "obsidian_gold_palace"
const val SECONDARY_RESELLER_FRAME_ID: String = "secondary_reseller_frame"

data class VipAvatarFrameSpec(
    val id: String,
    val name: String,
    val subtitle: String,
    val price30DayDiamonds: Long,
    val pricePermanentDiamonds: Long,
    val primaryColor: Color,
    val secondaryColor: Color,
    val glowColor: Color,
    val badgeIcon: String,
    val isExclusiveResellerFrame: Boolean = false
)

data class RoomBackgroundThemeSpec(
    val id: String,
    val name: String,
    val subtitle: String,
    val isDefaultFree: Boolean,
    val price30DayDiamonds: Long,
    val pricePermanentDiamonds: Long,
    val skyTop: Color,
    val skyMid: Color,
    val skyBottom: Color,
    val accentPrimary: Color,
    val accentSecondary: Color,
    val particleColor: Color
)

@Keep
@IgnoreExtraProperties
data class UserFrameInventory(
    val ownedFrameIds: List<String> = emptyList(),
    val frameExpiriesMs: Map<String, Long> = emptyMap() // 0L = Permanent
) {
    fun isOwnedAndActive(frameId: String, nowMs: Long = System.currentTimeMillis()): Boolean {
        if (frameId.isBlank() || frameId !in ownedFrameIds) return false
        val expiry = frameExpiriesMs[frameId] ?: 0L
        return expiry == 0L || expiry > nowMs
    }

    fun expiryLabel(frameId: String, nowMs: Long = System.currentTimeMillis()): String {
        if (!isOwnedAndActive(frameId, nowMs)) return ""
        val expiry = frameExpiriesMs[frameId] ?: 0L
        if (expiry == 0L) return "Permanent"
        val remainingMs = (expiry - nowMs).coerceAtLeast(0L)
        val days = ceil(remainingMs.toDouble() / (24.0 * 60.0 * 60.0 * 1000.0)).toInt().coerceAtLeast(1)
        return "${days}d left"
    }
}

@Keep
@IgnoreExtraProperties
data class UserThemeInventory(
    val ownedThemeIds: List<String> = listOf(DEFAULT_ROOM_BACKGROUND_THEME_ID),
    val themeExpiriesMs: Map<String, Long> = mapOf(DEFAULT_ROOM_BACKGROUND_THEME_ID to 0L) // 0L = Permanent
) {
    fun isOwnedAndActive(themeId: String, nowMs: Long = System.currentTimeMillis()): Boolean {
        if (themeId == DEFAULT_ROOM_BACKGROUND_THEME_ID) return true
        if (themeId.isBlank() || themeId !in ownedThemeIds) return false
        val expiry = themeExpiriesMs[themeId] ?: 0L
        return expiry == 0L || expiry > nowMs
    }

    fun expiryLabel(themeId: String, nowMs: Long = System.currentTimeMillis()): String {
        if (themeId == DEFAULT_ROOM_BACKGROUND_THEME_ID) return "Default Free"
        if (!isOwnedAndActive(themeId, nowMs)) return ""
        val expiry = themeExpiriesMs[themeId] ?: 0L
        if (expiry == 0L) return "Permanent"
        val remainingMs = (expiry - nowMs).coerceAtLeast(0L)
        val days = ceil(remainingMs.toDouble() / (24.0 * 60.0 * 60.0 * 1000.0)).toInt().coerceAtLeast(1)
        return "${days}d left"
    }
}

val OFFICIAL_VIP_AVATAR_FRAMES: List<VipAvatarFrameSpec> = listOf(
    VipAvatarFrameSpec(
        id = "golden_laurel",
        name = "Golden Laurel Ring",
        subtitle = "Shimmering metallic gold laurel wreath",
        price30DayDiamonds = 50_000L,
        pricePermanentDiamonds = 100_000L,
        primaryColor = Color(0xFFF5C451),
        secondaryColor = Color(0xFFFFE58F),
        glowColor = Color(0xFFFBBF24),
        badgeIcon = "🌿"
    ),
    VipAvatarFrameSpec(
        id = "crimson_dragon",
        name = "Crimson Dragon Halo",
        subtitle = "Orbiting ruby flame dragon energy halo",
        price30DayDiamonds = 200_000L,
        pricePermanentDiamonds = 400_000L,
        primaryColor = Color(0xFFEF4444),
        secondaryColor = Color(0xFFF97316),
        glowColor = Color(0xFFDC2626),
        badgeIcon = "🐉"
    ),
    VipAvatarFrameSpec(
        id = "celestial_phoenix",
        name = "Celestial Phoenix Wings",
        subtitle = "Radiant amber wings & rising ember sparks",
        price30DayDiamonds = 500_000L,
        pricePermanentDiamonds = 1_000_000L,
        primaryColor = Color(0xFFF59E0B),
        secondaryColor = Color(0xFFF43F5E),
        glowColor = Color(0xFFFB923C),
        badgeIcon = "🔥"
    ),
    VipAvatarFrameSpec(
        id = "emerald_royal",
        name = "Emerald Royal Crest",
        subtitle = "Faceted jade crown ring with sovereign gem",
        price30DayDiamonds = 1_000_000L,
        pricePermanentDiamonds = 2_000_000L,
        primaryColor = Color(0xFF10B981),
        secondaryColor = Color(0xFFF5C451),
        glowColor = Color(0xFF34D399),
        badgeIcon = "👑"
    ),
    VipAvatarFrameSpec(
        id = "obsidian_lightning",
        name = "Obsidian Lightning Crown",
        subtitle = "Crackling electric gold bolts & dark crest",
        price30DayDiamonds = 2_500_000L,
        pricePermanentDiamonds = 5_000_000L,
        primaryColor = Color(0xFF38BDF8),
        secondaryColor = Color(0xFFF5C451),
        glowColor = Color(0xFF7DD3FC),
        badgeIcon = "⚡"
    ),
    VipAvatarFrameSpec(
        id = "imperial_ssking",
        name = "Imperial SS-King Starlight",
        subtitle = "Supreme liquid starlight & twin imperial rings",
        price30DayDiamonds = 5_000_000L,
        pricePermanentDiamonds = 10_000_000L,
        primaryColor = Color(0xFFFFF3C4),
        secondaryColor = Color(0xFFA855F7),
        glowColor = Color(0xFFF5C451),
        badgeIcon = "✨"
    )
)

val OFFICIAL_ROOM_BACKGROUND_THEMES: List<RoomBackgroundThemeSpec> = listOf(
    RoomBackgroundThemeSpec(
        id = "obsidian_gold_palace",
        name = "Obsidian Gold Palace",
        subtitle = "Signature dark-obsidian arches & warm gold dust",
        isDefaultFree = true,
        price30DayDiamonds = 0L,
        pricePermanentDiamonds = 0L,
        skyTop = Color(0xFF0A0A10),
        skyMid = Color(0xFF16131E),
        skyBottom = Color(0xFF07070C),
        accentPrimary = Color(0xFFF5C451),
        accentSecondary = Color(0xFFB47B1A),
        particleColor = Color(0xFFFFE58F)
    ),
    RoomBackgroundThemeSpec(
        id = "midnight_royal_starfield",
        name = "Midnight Royal Starfield",
        subtitle = "Deep sapphire night sky & constellation shimmer",
        isDefaultFree = false,
        price30DayDiamonds = 100_000L,
        pricePermanentDiamonds = 200_000L,
        skyTop = Color(0xFF040817),
        skyMid = Color(0xFF0E1B3D),
        skyBottom = Color(0xFF060812),
        accentPrimary = Color(0xFF93C5FD),
        accentSecondary = Color(0xFFF5C451),
        particleColor = Color(0xFFE0F2FE)
    ),
    RoomBackgroundThemeSpec(
        id = "crimson_velvet_vip",
        name = "Crimson Velvet VIP Lounge",
        subtitle = "Plush ruby curtains & warm golden chandelier glow",
        isDefaultFree = false,
        price30DayDiamonds = 300_000L,
        pricePermanentDiamonds = 600_000L,
        skyTop = Color(0xFF16060A),
        skyMid = Color(0xFF330F1A),
        skyBottom = Color(0xFF0A0508),
        accentPrimary = Color(0xFFFB7185),
        accentSecondary = Color(0xFFF5C451),
        particleColor = Color(0xFFFDE68A)
    ),
    RoomBackgroundThemeSpec(
        id = "emerald_sultanate",
        name = "Emerald Sultanate Pavilion",
        subtitle = "Dark jade latticework & golden lantern halos",
        isDefaultFree = false,
        price30DayDiamonds = 600_000L,
        pricePermanentDiamonds = 1_200_000L,
        skyTop = Color(0xFF041410),
        skyMid = Color(0xFF0C2E24),
        skyBottom = Color(0xFF050B09),
        accentPrimary = Color(0xFF34D399),
        accentSecondary = Color(0xFFF5C451),
        particleColor = Color(0xFFA7F3D0)
    ),
    RoomBackgroundThemeSpec(
        id = "celestial_imperial_aurora",
        name = "Celestial Imperial Aurora",
        subtitle = "Violet-obsidian aurora silk & liquid starlight",
        isDefaultFree = false,
        price30DayDiamonds = 1_200_000L,
        pricePermanentDiamonds = 2_400_000L,
        skyTop = Color(0xFF0C061C),
        skyMid = Color(0xFF231144),
        skyBottom = Color(0xFF070510),
        accentPrimary = Color(0xFFC084FC),
        accentSecondary = Color(0xFFF5C451),
        particleColor = Color(0xFFFFF3C4)
    )
)

val SECONDARY_RESELLER_AVATAR_FRAME = VipAvatarFrameSpec(
    id = SECONDARY_RESELLER_FRAME_ID,
    name = "Secondary Reseller Frame",
    subtitle = "Exclusive Official Diamond Seller filigree & ribbon",
    price30DayDiamonds = 0L,
    pricePermanentDiamonds = 0L,
    primaryColor = Color(0xFFF5C451),
    secondaryColor = Color(0xFF67E8F9),
    glowColor = Color(0xFFFFE58F),
    badgeIcon = "💎",
    isExclusiveResellerFrame = true
)

fun vipAvatarFrameById(frameId: String?): VipAvatarFrameSpec? {
    if (frameId.isNullOrBlank()) return null
    if (frameId == SECONDARY_RESELLER_FRAME_ID) return SECONDARY_RESELLER_AVATAR_FRAME
    return OFFICIAL_VIP_AVATAR_FRAMES.firstOrNull { it.id == frameId }
}

/**
 * Computes which avatar frame to render for a user:
 * - Official Diamond Sellers automatically show "secondary_reseller_frame" when no other VIP frame is selected.
 * - Non-resellers never render "secondary_reseller_frame" even if stale metadata remains.
 */
fun resolveEffectiveFrameId(equippedFrameId: String?, isOfficialReseller: Boolean): String {
    val clean = equippedFrameId.orEmpty().trim()
    return when {
        isOfficialReseller && clean.isBlank() -> SECONDARY_RESELLER_FRAME_ID
        !isOfficialReseller && clean == SECONDARY_RESELLER_FRAME_ID -> ""
        else -> clean
    }
}

fun roomBackgroundThemeById(themeId: String?): RoomBackgroundThemeSpec {
    if (themeId.isNullOrBlank()) return OFFICIAL_ROOM_BACKGROUND_THEMES.first()
    return OFFICIAL_ROOM_BACKGROUND_THEMES.firstOrNull { it.id == themeId }
        ?: OFFICIAL_ROOM_BACKGROUND_THEMES.first()
}

fun formatBoutiqueDiamonds(value: Long): String {
    val safe = value.coerceAtLeast(0L)
    return when {
        safe >= 1_000_000L -> {
            val m = safe / 1_000_000.0
            val fmt = if (m % 1.0 == 0.0) String.format(Locale.US, "%.0fM", m)
            else String.format(Locale.US, "%.1fM", m)
            fmt
        }
        safe >= 1_000L -> {
            val k = safe / 1_000.0
            val fmt = if (k % 1.0 == 0.0) String.format(Locale.US, "%.0fK", k)
            else String.format(Locale.US, "%.1fK", k)
            fmt
        }
        else -> safe.toString()
    }
}

/**
 * Firestore repository for the Royal Boutique / Style Store:
 * - Owned Avatar Frames: /users/{uid}/inventory/frames
 * - Owned Room Themes:   /users/{uid}/inventory/themes
 * - Active Equipped Frame: /users/{uid} field `equippedFrame`
 * - Active Room Backdrop: /rooms/{roomId} field `backgroundThemeId`
 */
class RoyalBoutiqueRepository(context: Context) {

    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(
        context.getString(R.string.firestore_database_id)
    )

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        check(!uid.isNullOrBlank()) { "Sign in required to access Style Store." }
        return uid
    }

    fun observeMyFrameInventory(uid: String): Flow<UserFrameInventory> {
        val path = "users/$uid/inventory/frames"
        return firestore.collection("users").document(uid)
            .collection("inventory").document("frames")
            .snapshots()
            .map { snap ->
                val data = snap.data ?: return@map UserFrameInventory()
                val rawIds = (data["ownedFrameIds"] as? List<*>)
                    ?.mapNotNull { it as? String }
                    ?.distinct()
                    ?: emptyList()
                val rawExp = (data["frameExpiriesMs"] as? Map<*, *>)
                    ?.mapNotNull { (k, v) ->
                        val key = k as? String ?: return@mapNotNull null
                        val num = (v as? Number)?.toLong() ?: 0L
                        key to num
                    }?.toMap() ?: emptyMap()
                UserFrameInventory(
                    ownedFrameIds = rawIds,
                    frameExpiriesMs = rawExp
                )
            }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<com.google.firebase.firestore.FirebaseFirestoreException>()
                    .firstOrNull()
                if (error is CancellationException && fsError == null) throw error
                FirestoreErrorHandler.handleFirestoreError(fsError ?: error, OperationType.GET, path)
                emit(UserFrameInventory())
            }
    }

    fun observeMyThemeInventory(uid: String): Flow<UserThemeInventory> {
        val path = "users/$uid/inventory/themes"
        return firestore.collection("users").document(uid)
            .collection("inventory").document("themes")
            .snapshots()
            .map { snap ->
                val data = snap.data ?: return@map UserThemeInventory()
                val rawIds = (data["ownedThemeIds"] as? List<*>)
                    ?.mapNotNull { it as? String }
                    ?.toMutableSet()
                    ?: mutableSetOf()
                rawIds.add(DEFAULT_ROOM_BACKGROUND_THEME_ID)
                val rawExp = (data["themeExpiriesMs"] as? Map<*, *>)
                    ?.mapNotNull { (k, v) ->
                        val key = k as? String ?: return@mapNotNull null
                        val num = (v as? Number)?.toLong() ?: 0L
                        key to num
                    }?.toMap()?.toMutableMap() ?: mutableMapOf()
                rawExp[DEFAULT_ROOM_BACKGROUND_THEME_ID] = 0L
                UserThemeInventory(
                    ownedThemeIds = rawIds.toList(),
                    themeExpiriesMs = rawExp
                )
            }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<com.google.firebase.firestore.FirebaseFirestoreException>()
                    .firstOrNull()
                if (error is CancellationException && fsError == null) throw error
                FirestoreErrorHandler.handleFirestoreError(fsError ?: error, OperationType.GET, path)
                emit(UserThemeInventory())
            }
    }

    suspend fun purchaseFrame(
        frame: VipAvatarFrameSpec,
        isPermanent: Boolean,
        currentInventory: UserFrameInventory,
        currentDiamonds: Int
    ): Result<Pair<Int, UserFrameInventory>> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val price = if (isPermanent) frame.pricePermanentDiamonds else frame.price30DayDiamonds
        if (currentDiamonds.toLong() < price) {
            return Result.failure(IllegalStateException("Insufficient diamonds. Need ${formatBoutiqueDiamonds(price)}."))
        }
        val nowMs = System.currentTimeMillis()
        val prevExpiry = currentInventory.frameExpiriesMs[frame.id] ?: -1L
        val newExpiry = when {
            isPermanent -> 0L
            prevExpiry == 0L && frame.id in currentInventory.ownedFrameIds -> 0L
            prevExpiry > nowMs -> prevExpiry + FRAME_DURATION_30_DAYS_MS
            else -> nowMs + FRAME_DURATION_30_DAYS_MS
        }
        val updatedIds = (currentInventory.ownedFrameIds + frame.id).distinct()
        val updatedExpiries = currentInventory.frameExpiriesMs.toMutableMap().apply {
            this[frame.id] = newExpiry
        }
        val newBalance = (currentDiamonds.toLong() - price).coerceAtLeast(0L).toInt()
        val invRef = firestore.collection("users").document(uid)
            .collection("inventory").document("frames")
        val userRef = firestore.collection("users").document(uid)

        return try {
            val batch = firestore.batch()
            batch.set(
                invRef,
                mapOf(
                    "userId" to uid,
                    "ownedFrameIds" to updatedIds,
                    "frameExpiriesMs" to updatedExpiries,
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                SetOptions.merge()
            )
            batch.update(
                userRef,
                mapOf(
                    "diamonds" to newBalance,
                    "equippedFrame" to frame.id,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(newBalance to UserFrameInventory(updatedIds, updatedExpiries))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, "users/$uid/inventory/frames")
            Result.failure(e)
        }
    }

    suspend fun equipFrame(frameId: String): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val cleanId = if (vipAvatarFrameById(frameId) != null) frameId else ""
        return try {
            firestore.collection("users").document(uid).update(
                mapOf(
                    "equippedFrame" to cleanId,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            Result.failure(e)
        }
    }

    /**
     * Owner-scoped automatic sync for the exclusive "SECONDARY RESELLER" avatar frame
     * (keeps firestore.rules completely untouched by executing as the profile owner).
     * - Grant: unlocks SECONDARY_RESELLER_FRAME_ID permanently and auto-equips it if newly granted.
     * - Revoke: removes it from inventory and clears equippedFrame if it was active.
     */
    suspend fun syncExclusiveResellerFrame(
        isOfficialReseller: Boolean,
        currentInventory: UserFrameInventory,
        currentEquippedFrame: String
    ): Result<Pair<UserFrameInventory, String>?> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val hasFrame = SECONDARY_RESELLER_FRAME_ID in currentInventory.ownedFrameIds
        val isEquipped = currentEquippedFrame == SECONDARY_RESELLER_FRAME_ID
        val invRef = firestore.collection("users").document(uid)
            .collection("inventory").document("frames")
        val userRef = firestore.collection("users").document(uid)

        return try {
            if (isOfficialReseller) {
                if (hasFrame) return Result.success(null)
                val updatedIds = (currentInventory.ownedFrameIds + SECONDARY_RESELLER_FRAME_ID).distinct()
                val updatedExpiries = currentInventory.frameExpiriesMs.toMutableMap().apply {
                    this[SECONDARY_RESELLER_FRAME_ID] = 0L
                }
                val batch = firestore.batch()
                batch.set(
                    invRef,
                    mapOf(
                        "userId" to uid,
                        "ownedFrameIds" to updatedIds,
                        "frameExpiriesMs" to updatedExpiries,
                        "updatedAt" to FieldValue.serverTimestamp()
                    ),
                    SetOptions.merge()
                )
                batch.update(
                    userRef,
                    mapOf(
                        "equippedFrame" to SECONDARY_RESELLER_FRAME_ID,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.commit().await()
                Result.success(UserFrameInventory(updatedIds, updatedExpiries) to SECONDARY_RESELLER_FRAME_ID)
            } else {
                if (!hasFrame && !isEquipped) return Result.success(null)
                val updatedIds = currentInventory.ownedFrameIds.filterNot { it == SECONDARY_RESELLER_FRAME_ID }
                val updatedExpiries = currentInventory.frameExpiriesMs.toMutableMap().apply {
                    remove(SECONDARY_RESELLER_FRAME_ID)
                }
                val nextEquipped = if (isEquipped) "" else currentEquippedFrame
                val batch = firestore.batch()
                if (hasFrame) {
                    batch.set(
                        invRef,
                        mapOf(
                            "userId" to uid,
                            "ownedFrameIds" to updatedIds,
                            "frameExpiriesMs" to updatedExpiries,
                            "updatedAt" to FieldValue.serverTimestamp()
                        ),
                        SetOptions.merge()
                    )
                }
                if (isEquipped) {
                    batch.update(
                        userRef,
                        mapOf(
                            "equippedFrame" to "",
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.commit().await()
                Result.success(UserFrameInventory(updatedIds, updatedExpiries) to nextEquipped)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, "users/$uid/inventory/frames")
            Result.failure(e)
        }
    }

    suspend fun purchaseRoomTheme(
        theme: RoomBackgroundThemeSpec,
        isPermanent: Boolean,
        currentInventory: UserThemeInventory,
        currentDiamonds: Int
    ): Result<Pair<Int, UserThemeInventory>> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        if (theme.isDefaultFree) {
            return Result.success(currentDiamonds to currentInventory)
        }
        val price = if (isPermanent) theme.pricePermanentDiamonds else theme.price30DayDiamonds
        if (currentDiamonds.toLong() < price) {
            return Result.failure(IllegalStateException("Insufficient diamonds. Need ${formatBoutiqueDiamonds(price)}."))
        }
        val nowMs = System.currentTimeMillis()
        val prevExpiry = currentInventory.themeExpiriesMs[theme.id] ?: -1L
        val newExpiry = when {
            isPermanent -> 0L
            prevExpiry == 0L && theme.id in currentInventory.ownedThemeIds -> 0L
            prevExpiry > nowMs -> prevExpiry + FRAME_DURATION_30_DAYS_MS
            else -> nowMs + FRAME_DURATION_30_DAYS_MS
        }
        val updatedIds = (currentInventory.ownedThemeIds + DEFAULT_ROOM_BACKGROUND_THEME_ID + theme.id).distinct()
        val updatedExpiries = currentInventory.themeExpiriesMs.toMutableMap().apply {
            this[DEFAULT_ROOM_BACKGROUND_THEME_ID] = 0L
            this[theme.id] = newExpiry
        }
        val newBalance = (currentDiamonds.toLong() - price).coerceAtLeast(0L).toInt()
        val invRef = firestore.collection("users").document(uid)
            .collection("inventory").document("themes")
        val userRef = firestore.collection("users").document(uid)

        return try {
            val batch = firestore.batch()
            batch.set(
                invRef,
                mapOf(
                    "userId" to uid,
                    "ownedThemeIds" to updatedIds,
                    "themeExpiriesMs" to updatedExpiries,
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                SetOptions.merge()
            )
            batch.update(
                userRef,
                mapOf(
                    "diamonds" to newBalance,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(newBalance to UserThemeInventory(updatedIds, updatedExpiries))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, "users/$uid/inventory/themes")
            Result.failure(e)
        }
    }

    suspend fun applyRoomBackgroundTheme(
        roomId: String,
        themeId: String
    ): Result<Unit> {
        runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val resolved = roomBackgroundThemeById(themeId).id
        return try {
            firestore.collection("rooms").document(roomId).update(
                mapOf(
                    "backgroundThemeId" to resolved,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.UPDATE, "rooms/$roomId")
            Result.failure(e)
        }
    }
}
