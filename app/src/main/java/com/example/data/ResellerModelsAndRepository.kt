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
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

const val DEFAULT_RESELLER_TITLE = "Official Diamond Seller"
const val MAX_SINGLE_TRANSFER_DIAMONDS = 10_000_000
const val MAX_RESELLER_STOCK = 1_000_000_000

const val LEDGER_TYPE_STOCK_LOAD = "ADMIN_STOCK_LOAD"
const val LEDGER_TYPE_STOCK_DEDUCT = "ADMIN_STOCK_DEDUCT"
const val LEDGER_TYPE_CUSTOMER_RECHARGE = "CUSTOMER_RECHARGE"

val ADMIN_STOCK_PRESETS = listOf(
    100_000,
    500_000,
    1_000_000,
    5_000_000,
    10_000_000
)

val RESELLER_QUICK_AMOUNTS = listOf(
    1_000,
    10_000,
    50_000,
    100_000,
    500_000,
    1_000_000
)

@Keep
@IgnoreExtraProperties
data class OfficialResellerRecord(
    val userId: String = "",
    val numericId: String = "",
    val nickname: String = "Official Seller",
    val initials: String = "OS",
    val avatarStartHex: Long = 0xFFF59E0BL,
    val avatarEndHex: Long = 0xFFD97706L,
    val photoURL: String = "",
    val svipLevel: Int = 0,
    val nobilityRank: Int = 0,
    val equippedFrame: String = "",
    val resellerTitle: String = DEFAULT_RESELLER_TITLE,
    val isSuperAdmin: Boolean = false,
    val updatedAtMs: Long = 0L
) {
    fun toUserProfile(): UserProfile = UserProfile(
        id = userId,
        numericId = numericId,
        name = nickname.ifBlank { "Official Seller" },
        avatar = AvatarVisual(
            initials = initials.ifBlank { "OS" },
            gradientStart = Color(avatarStartHex.toInt()),
            gradientEnd = Color(avatarEndHex.toInt()),
            ringColor = Color(0xFFF5C451),
            photoURL = photoURL
        ),
        roleBadge = if (isSuperAdmin) "Admin" else "Seller",
        vipTag = if (svipLevel > 0) "SVIP $svipLevel" else "Official Seller",
        isStar = true,
        followersLabel = "",
        genderAge = "",
        bio = resellerTitle.ifBlank { DEFAULT_RESELLER_TITLE },
        achievement = resellerTitle.ifBlank { DEFAULT_RESELLER_TITLE },
        honor = svipLevel * 1000,
        giftWealth = 0,
        svipLevel = svipLevel,
        nobilityRank = nobilityRank,
        equippedFrame = equippedFrame,
        isOfficialReseller = true,
        resellerTitle = resellerTitle.ifBlank { DEFAULT_RESELLER_TITLE }
    )
}

@Keep
@IgnoreExtraProperties
data class DiamondTransferRecord(
    val transferId: String = "",
    val senderUid: String = "",
    val senderName: String = "",
    val recipientUid: String = "",
    val recipientName: String = "",
    val recipientNumericId: String = "",
    val amount: Int = 0,
    val note: String = "",
    val isAdminMint: Boolean = false,
    val senderNewDiamonds: Int = 0,
    val timestampMs: Long = 0L
)

@Keep
@IgnoreExtraProperties
data class ResellerStockStats(
    val resellerStock: Int = 0,
    val totalCustomerRecharges: Int = 0
)

@Keep
@IgnoreExtraProperties
data class ResellerLedgerRecord(
    val txId: String = "",
    val type: String = LEDGER_TYPE_CUSTOMER_RECHARGE,
    val fromUid: String = "",
    val fromName: String = "",
    val toUid: String = "",
    val toNumericId: String = "",
    val toName: String = "",
    val amount: Int = 0,
    val note: String = "",
    val isAdminMint: Boolean = false,
    val senderNewStock: Int = 0,
    val targetNewStock: Int = 0,
    val timestampMs: Long = 0L
)

data class ResellerLookupPreview(
    val uid: String,
    val numericId: String,
    val nickname: String,
    val initials: String,
    val avatarStartHex: Long,
    val avatarEndHex: Long,
    val photoURL: String,
    val svipLevel: Int,
    val nobilityRank: Int,
    val isOfficialReseller: Boolean,
    val resellerTitle: String
) {
    fun toAvatarVisual(): AvatarVisual = AvatarVisual(
        initials = initials.ifBlank { "VM" },
        gradientStart = Color(avatarStartHex.toInt()),
        gradientEnd = Color(avatarEndHex.toInt()),
        ringColor = svipTierForLevel(svipLevel)?.glowColor ?: Color(0xFFF5C451),
        photoURL = photoURL
    )
}

class DiamondResellerRepository(context: Context) {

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

    /** Public directory of verified Official Diamond Sellers (Super Admin pinned #1). */
    fun observeOfficialResellers(): Flow<List<OfficialResellerRecord>> {
        val path = "officialResellers"
        return firestore.collection("officialResellers")
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull(::parseOfficialReseller)
                    .sortedWith(
                        compareByDescending<OfficialResellerRecord> { it.isSuperAdmin }
                            .thenByDescending { it.svipLevel }
                            .thenBy { it.nickname.lowercase() }
                    )
            }
            .catch { e ->
                if (e is CancellationException) throw e
                FirestoreErrorHandler.handleFirestoreError(e, OperationType.LIST, path)
                emit(emptyList())
            }
    }

    /** Live transfer receipt history for the current user (sent + received) or all transfers for Admin. */
    fun observeTransferHistory(uid: String, isAdmin: Boolean): Flow<List<DiamondTransferRecord>> {
        if (isAdmin) {
            return firestore.collection("diamondTransfers")
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .limit(60)
                .snapshots()
                .map { snap -> snap.documents.mapNotNull(::parseTransfer) }
                .catch { e ->
                    if (e is CancellationException) throw e
                    FirestoreErrorHandler.handleFirestoreError(e, OperationType.LIST, "diamondTransfers")
                    emit(emptyList())
                }
        }
        val sentFlow = firestore.collection("diamondTransfers")
            .whereEqualTo("senderUid", uid)
            .snapshots()
            .map { snap -> snap.documents.mapNotNull(::parseTransfer) }
            .catch { e ->
                if (e is CancellationException) throw e
                emit(emptyList())
            }
        val receivedFlow = firestore.collection("diamondTransfers")
            .whereEqualTo("recipientUid", uid)
            .snapshots()
            .map { snap -> snap.documents.mapNotNull(::parseTransfer) }
            .catch { e ->
                if (e is CancellationException) throw e
                emit(emptyList())
            }
        return combine(sentFlow, receivedFlow) { sent, received ->
            (sent + received)
                .distinctBy { it.transferId }
                .sortedByDescending { it.timestampMs }
                .take(60)
        }
    }

    /** Live 2-tier reseller ledger (/resellerLedger) for Admin (all) or reseller/customer (fromUid / toUid). */
    fun observeResellerLedger(uid: String, isAdmin: Boolean): Flow<List<ResellerLedgerRecord>> {
        if (isAdmin) {
            return firestore.collection("resellerLedger")
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .limit(100)
                .snapshots()
                .map { snap -> snap.documents.mapNotNull(::parseLedgerRecord) }
                .catch { e ->
                    if (e is CancellationException) throw e
                    FirestoreErrorHandler.handleFirestoreError(e, OperationType.LIST, "resellerLedger")
                    emit(emptyList())
                }
        }
        val sentFlow = firestore.collection("resellerLedger")
            .whereEqualTo("fromUid", uid)
            .snapshots()
            .map { snap -> snap.documents.mapNotNull(::parseLedgerRecord) }
            .catch { e ->
                if (e is CancellationException) throw e
                emit(emptyList())
            }
        val receivedFlow = firestore.collection("resellerLedger")
            .whereEqualTo("toUid", uid)
            .snapshots()
            .map { snap -> snap.documents.mapNotNull(::parseLedgerRecord) }
            .catch { e ->
                if (e is CancellationException) throw e
                emit(emptyList())
            }
        return combine(sentFlow, receivedFlow) { sent, received ->
            (sent + received)
                .distinctBy { it.txId }
                .sortedByDescending { it.timestampMs }
                .take(100)
        }
    }

    /** Admin-only live snapshot of every Official Reseller's exact remaining resellerStock and recharge count. */
    fun observeAllResellerBalancesForAdmin(): Flow<Map<String, ResellerStockStats>> {
        if (!isCurrentUserAdmin()) return kotlinx.coroutines.flow.flowOf(emptyMap())
        return firestore.collection("users")
            .whereEqualTo("isOfficialReseller", true)
            .snapshots()
            .map { snap ->
                snap.documents.associate { doc ->
                    doc.id to ResellerStockStats(
                        resellerStock = (doc.getLong("resellerStock") ?: 0L).toInt().coerceAtLeast(0),
                        totalCustomerRecharges = (doc.getLong("totalCustomerRecharges") ?: 0L).toInt().coerceAtLeast(0)
                    )
                }
            }
            .catch { e ->
                if (e is CancellationException) throw e
                FirestoreErrorHandler.handleFirestoreError(e, OperationType.LIST, "users")
                emit(emptyMap())
            }
    }

    /** Looks up a user publicly via their permanent 7-digit numeric ID (zero PII exposed). */
    suspend fun lookupUserByNumericId(rawNumericId: String): Result<ResellerLookupPreview> {
        val numericId = rawNumericId.trim()
        if (!VoiceClubFirestoreRepository.isValidNumericUserId(numericId)) {
            return Result.failure(IllegalArgumentException("Enter a valid 7-digit User ID."))
        }
        val path = "userIds/$numericId"
        return try {
            val snap = firestore.collection("userIds").document(numericId).get().await()
            if (!snap.exists()) {
                return Result.failure(IllegalStateException("No user found with ID $numericId."))
            }
            val uid = snap.getString("authUid").orEmpty()
            if (uid.isBlank()) {
                return Result.failure(IllegalStateException("User record is incomplete."))
            }
            Result.success(
                ResellerLookupPreview(
                    uid = uid,
                    numericId = numericId,
                    nickname = snap.getString("nickname").orEmpty().ifBlank { "Member" },
                    initials = snap.getString("initials").orEmpty().ifBlank { "VM" },
                    avatarStartHex = snap.getLong("avatarStartHex") ?: 0xFF3B82F6L,
                    avatarEndHex = snap.getLong("avatarEndHex") ?: 0xFF8B5CF6L,
                    photoURL = snap.getString("photoURL").orEmpty(),
                    svipLevel = (snap.getLong("svipLevel") ?: 0L).toInt().coerceIn(0, 10),
                    nobilityRank = (snap.getLong("nobilityRank") ?: 0L).toInt().coerceIn(0, 10),
                    isOfficialReseller = snap.getBoolean("isOfficialReseller") ?: false,
                    resellerTitle = snap.getString("resellerTitle").orEmpty().ifBlank { DEFAULT_RESELLER_TITLE }
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    /** Ensures the Super Admin always appears pinned #1 in /officialResellers. */
    suspend fun syncAdminAsOfficialReseller(profile: LiveUserProfileRecord) {
        if (!isCurrentUserAdmin()) return
        val uid = runCatching { requireUserId() }.getOrElse { return }
        val safeNumeric = profile.numericId.takeIf { VoiceClubFirestoreRepository.isValidNumericUserId(it) }.orEmpty()
        try {
            val payload = mapOf(
                "userId" to uid,
                "numericId" to safeNumeric,
                "nickname" to profile.nickname.trim().take(32).ifBlank { "Super Admin" },
                "initials" to profile.initials.trim().take(3).ifBlank { "SA" },
                "avatarStartHex" to profile.avatarStartHex,
                "avatarEndHex" to profile.avatarEndHex,
                "photoURL" to profile.photoURL,
                "svipLevel" to profile.svipLevel.coerceIn(0, 10),
                "nobilityRank" to profile.nobilityRank.coerceIn(0, 10),
                "equippedFrame" to resolveEffectiveFrameId(profile.equippedFrame, true),
                "resellerTitle" to DEFAULT_RESELLER_TITLE,
                "isSuperAdmin" to true,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val batch = firestore.batch()
            batch.set(firestore.collection("officialResellers").document(uid), payload, SetOptions.merge())
            batch.update(
                firestore.collection("users").document(uid),
                mapOf(
                    "isOfficialReseller" to true,
                    "resellerTitle" to DEFAULT_RESELLER_TITLE,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (safeNumeric.isNotBlank()) {
                batch.update(
                    firestore.collection("userIds").document(safeNumeric),
                    mapOf(
                        "isOfficialReseller" to true,
                        "resellerTitle" to DEFAULT_RESELLER_TITLE,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, "officialResellers/$uid")
        }
    }

    /** Super Admin grants or revokes Official Reseller status for a target user found by 7-digit ID. */
    suspend fun setOfficialResellerStatus(
        target: ResellerLookupPreview,
        grant: Boolean,
        resellerTitleRaw: String = DEFAULT_RESELLER_TITLE
    ): Result<String> {
        if (!isCurrentUserAdmin()) {
            return Result.failure(SecurityException("Only the Super Admin can manage Official Resellers."))
        }
        val title = if (grant) resellerTitleRaw.trim().take(40).ifBlank { DEFAULT_RESELLER_TITLE } else ""
        val path = "officialResellers/${target.uid}"
        return try {
            val userRef = firestore.collection("users").document(target.uid)
            val idxRef = firestore.collection("userIds").document(target.numericId)
            val resellerRef = firestore.collection("officialResellers").document(target.uid)
            val targetSnap = userRef.get().await()
            val equippedFrame = targetSnap.getString("equippedFrame").orEmpty().take(40)
            val isTargetAdmin = targetSnap.getString("email")
                ?.equals(CoinRechargeRepository.ADMIN_EMAIL, ignoreCase = true) == true

            val batch = firestore.batch()
            batch.update(
                userRef,
                mapOf(
                    "isOfficialReseller" to grant,
                    "resellerTitle" to title,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                idxRef,
                mapOf(
                    "isOfficialReseller" to grant,
                    "resellerTitle" to title,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val grantedFrame = if (equippedFrame.isBlank()) SECONDARY_RESELLER_FRAME_ID else equippedFrame
            if (grant) {
                batch.set(
                    resellerRef,
                    mapOf(
                        "userId" to target.uid,
                        "numericId" to target.numericId,
                        "nickname" to target.nickname.take(32),
                        "initials" to target.initials.take(3),
                        "avatarStartHex" to target.avatarStartHex,
                        "avatarEndHex" to target.avatarEndHex,
                        "photoURL" to target.photoURL,
                        "svipLevel" to target.svipLevel.coerceIn(0, 10),
                        "nobilityRank" to target.nobilityRank.coerceIn(0, 10),
                        "equippedFrame" to grantedFrame,
                        "resellerTitle" to title,
                        "isSuperAdmin" to isTargetAdmin,
                        "updatedAt" to FieldValue.serverTimestamp()
                    ),
                    SetOptions.merge()
                )
            } else {
                batch.delete(resellerRef)
            }
            batch.commit().await()
            Result.success(target.nickname)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    /**
     * Atomic diamond transfer using Firestore runTransaction + FieldValue.increment on recipient
     * (so non-admin resellers NEVER read another user's private /users/{uid} email/wallet doc).
     * Creates a permanent immutable receipt at /diamondTransfers/{transferId}.
     */
    suspend fun transferDiamonds(
        senderProfile: LiveUserProfileRecord,
        recipient: ResellerLookupPreview,
        amount: Int,
        noteRaw: String,
        isAdminMint: Boolean = false
    ): Result<DiamondTransferRecord> {
        val senderUid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val isAdmin = isCurrentUserAdmin()
        if (amount <= 0 || amount > MAX_SINGLE_TRANSFER_DIAMONDS) {
            return Result.failure(IllegalArgumentException("Amount must be between 1 and 10,000,000 Diamonds."))
        }
        if (isAdminMint && !isAdmin) {
            return Result.failure(SecurityException("Only the Super Admin can mint stock directly."))
        }
        if (!isAdminMint && recipient.uid == senderUid) {
            return Result.failure(IllegalArgumentException("You cannot transfer Diamonds to your own account."))
        }
        val cleanNote = noteRaw.trim().take(80)
        val transferId = "tx_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(8)}"
        val senderRef = firestore.collection("users").document(senderUid)
        val recipientRef = firestore.collection("users").document(recipient.uid)
        val transferRef = firestore.collection("diamondTransfers").document(transferId)
        val senderName = senderProfile.nickname.trim().take(32).ifBlank { "Official Seller" }

        return try {
            val senderNewDiamonds = firestore.runTransaction { tx ->
                val senderSnap = tx.get(senderRef)
                val senderOld = (senderSnap.getLong("diamonds") ?: 0L).toInt().coerceAtLeast(0)
                val newSenderBal = if (isAdminMint) {
                    senderOld
                } else {
                    if (senderOld < amount) {
                        throw IllegalStateException("Insufficient Diamonds. Current balance: $senderOld")
                    }
                    senderOld - amount
                }

                if (!isAdminMint) {
                    tx.update(
                        senderRef,
                        mapOf(
                            "diamonds" to newSenderBal,
                            "coins" to newSenderBal,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                tx.update(
                    recipientRef,
                    mapOf(
                        "diamonds" to FieldValue.increment(amount.toLong()),
                        "coins" to FieldValue.increment(amount.toLong()),
                        "lastTransferId" to transferId,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                tx.set(
                    transferRef,
                    mapOf(
                        "transferId" to transferId,
                        "senderUid" to senderUid,
                        "senderName" to senderName,
                        "recipientUid" to recipient.uid,
                        "recipientName" to recipient.nickname.take(32),
                        "recipientNumericId" to recipient.numericId,
                        "amount" to amount,
                        "note" to cleanNote,
                        "isAdminMint" to isAdminMint,
                        "senderNewDiamonds" to newSenderBal,
                        "timestamp" to FieldValue.serverTimestamp()
                    )
                )
                newSenderBal
            }.await()

            Result.success(
                DiamondTransferRecord(
                    transferId = transferId,
                    senderUid = senderUid,
                    senderName = senderName,
                    recipientUid = recipient.uid,
                    recipientName = recipient.nickname,
                    recipientNumericId = recipient.numericId,
                    amount = amount,
                    note = cleanNote,
                    isAdminMint = isAdminMint,
                    senderNewDiamonds = senderNewDiamonds,
                    timestampMs = System.currentTimeMillis()
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, "diamondTransfers/$transferId")
            Result.failure(e)
        }
    }

    /**
     * Super Admin loads or deducts business recharge stock directly on a reseller's separate
     * `resellerStock` wallet (never touches personal gifting `diamonds`), logging an immutable
     * ADMIN_STOCK_LOAD or ADMIN_STOCK_DEDUCT receipt in `/resellerLedger/{txId}`.
     */
    suspend fun adminAdjustResellerStock(
        adminProfile: LiveUserProfileRecord,
        target: ResellerLookupPreview,
        amount: Int,
        isDeduct: Boolean,
        noteRaw: String = ""
    ): Result<ResellerLedgerRecord> {
        val adminUid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        if (!isCurrentUserAdmin()) {
            return Result.failure(SecurityException("Only the Super Admin can manage reseller stock."))
        }
        if (amount <= 0 || amount > MAX_SINGLE_TRANSFER_DIAMONDS) {
            return Result.failure(IllegalArgumentException("Amount must be between 1 and 10,000,000."))
        }
        val cleanNote = noteRaw.trim().take(80).ifBlank {
            if (isDeduct) "Admin stock adjustment" else "Admin stock load"
        }
        val txType = if (isDeduct) LEDGER_TYPE_STOCK_DEDUCT else LEDGER_TYPE_STOCK_LOAD
        val txId = "led_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(8)}"
        val adminName = adminProfile.nickname.trim().take(32).ifBlank { "Super Admin" }
        val targetRef = firestore.collection("users").document(target.uid)
        val ledgerRef = firestore.collection("resellerLedger").document(txId)

        return try {
            val targetNewStock = firestore.runTransaction { tx ->
                val targetSnap = tx.get(targetRef)
                if (!targetSnap.exists()) {
                    throw IllegalStateException("Target user record not found.")
                }
                val oldStock = (targetSnap.getLong("resellerStock") ?: 0L).toLong().coerceAtLeast(0L)
                val newStockLong = if (isDeduct) {
                    if (oldStock < amount.toLong()) {
                        throw IllegalStateException("Insufficient reseller stock to deduct. Available: $oldStock")
                    }
                    oldStock - amount.toLong()
                } else {
                    (oldStock + amount.toLong()).coerceAtMost(MAX_RESELLER_STOCK.toLong())
                }
                val newStock = newStockLong.toInt()
                tx.update(
                    targetRef,
                    mapOf(
                        "resellerStock" to newStock,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(
                    ledgerRef,
                    mapOf(
                        "txId" to txId,
                        "type" to txType,
                        "fromUid" to adminUid,
                        "fromName" to adminName,
                        "toUid" to target.uid,
                        "toNumericId" to target.numericId,
                        "toName" to target.nickname.take(32),
                        "amount" to amount,
                        "note" to cleanNote,
                        "isAdminMint" to !isDeduct,
                        "senderNewStock" to 0,
                        "targetNewStock" to newStock,
                        "timestamp" to FieldValue.serverTimestamp()
                    )
                )
                newStock
            }.await()

            Result.success(
                ResellerLedgerRecord(
                    txId = txId,
                    type = txType,
                    fromUid = adminUid,
                    fromName = adminName,
                    toUid = target.uid,
                    toNumericId = target.numericId,
                    toName = target.nickname,
                    amount = amount,
                    note = cleanNote,
                    isAdminMint = !isDeduct,
                    senderNewStock = 0,
                    targetNewStock = targetNewStock,
                    timestampMs = System.currentTimeMillis()
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, "resellerLedger/$txId")
            Result.failure(e)
        }
    }

    /**
     * Atomic 2-tier customer recharge from the reseller's separate `resellerStock` wallet
     * (never touches the reseller's personal gifting `diamonds`). Reads ONLY senderRef so
     * non-admin resellers never read customer PII docs. Uses FieldValue.increment on recipientRef.
     */
    suspend fun rechargeCustomerFromStock(
        senderProfile: LiveUserProfileRecord,
        recipient: ResellerLookupPreview,
        amount: Int,
        noteRaw: String,
        isAdminMint: Boolean = false
    ): Result<ResellerLedgerRecord> {
        val senderUid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val isAdmin = isCurrentUserAdmin()
        if (amount <= 0 || amount > MAX_SINGLE_TRANSFER_DIAMONDS) {
            return Result.failure(IllegalArgumentException("Amount must be between 1 and 10,000,000 Diamonds."))
        }
        if (isAdminMint && !isAdmin) {
            return Result.failure(SecurityException("Only the Super Admin can direct mint Diamonds."))
        }
        if (!isAdminMint && recipient.uid == senderUid) {
            return Result.failure(IllegalArgumentException("You cannot recharge your own account from stock."))
        }
        val cleanNote = noteRaw.trim().take(80).ifBlank { "Customer Recharge" }
        val txId = "led_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(8)}"
        val senderRef = firestore.collection("users").document(senderUid)
        val recipientRef = firestore.collection("users").document(recipient.uid)
        val ledgerRef = firestore.collection("resellerLedger").document(txId)
        val senderName = senderProfile.nickname.trim().take(32).ifBlank { "Official Seller" }

        return try {
            val senderNewStock = firestore.runTransaction { tx ->
                val senderSnap = tx.get(senderRef)
                val oldStock = (senderSnap.getLong("resellerStock") ?: 0L).toInt().coerceAtLeast(0)
                val newStock = if (isAdminMint) {
                    oldStock
                } else {
                    if (oldStock < amount) {
                        throw IllegalStateException("Insufficient Reseller Stock. Available: $oldStock")
                    }
                    oldStock - amount
                }

                if (!isAdminMint) {
                    tx.update(
                        senderRef,
                        mapOf(
                            "resellerStock" to newStock,
                            "totalCustomerRecharges" to FieldValue.increment(1L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                tx.update(
                    recipientRef,
                    mapOf(
                        "diamonds" to FieldValue.increment(amount.toLong()),
                        "coins" to FieldValue.increment(amount.toLong()),
                        "lastTransferId" to txId,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                tx.set(
                    ledgerRef,
                    mapOf(
                        "txId" to txId,
                        "type" to LEDGER_TYPE_CUSTOMER_RECHARGE,
                        "fromUid" to senderUid,
                        "fromName" to senderName,
                        "toUid" to recipient.uid,
                        "toNumericId" to recipient.numericId,
                        "toName" to recipient.nickname.take(32),
                        "amount" to amount,
                        "note" to cleanNote,
                        "isAdminMint" to isAdminMint,
                        "senderNewStock" to newStock,
                        "targetNewStock" to 0,
                        "timestamp" to FieldValue.serverTimestamp()
                    )
                )
                newStock
            }.await()

            Result.success(
                ResellerLedgerRecord(
                    txId = txId,
                    type = LEDGER_TYPE_CUSTOMER_RECHARGE,
                    fromUid = senderUid,
                    fromName = senderName,
                    toUid = recipient.uid,
                    toNumericId = recipient.numericId,
                    toName = recipient.nickname,
                    amount = amount,
                    note = cleanNote,
                    isAdminMint = isAdminMint,
                    senderNewStock = senderNewStock,
                    targetNewStock = 0,
                    timestampMs = System.currentTimeMillis()
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, "resellerLedger/$txId")
            Result.failure(e)
        }
    }

    private fun parseOfficialReseller(doc: DocumentSnapshot): OfficialResellerRecord? {
        val uid = doc.getString("userId") ?: doc.id
        if (uid.isBlank()) return null
        return OfficialResellerRecord(
            userId = uid,
            numericId = doc.getString("numericId").orEmpty(),
            nickname = doc.getString("nickname").orEmpty().ifBlank { "Official Seller" },
            initials = doc.getString("initials").orEmpty().ifBlank { "OS" },
            avatarStartHex = doc.getLong("avatarStartHex") ?: 0xFFF59E0BL,
            avatarEndHex = doc.getLong("avatarEndHex") ?: 0xFFD97706L,
            photoURL = doc.getString("photoURL").orEmpty(),
            svipLevel = (doc.getLong("svipLevel") ?: 0L).toInt().coerceIn(0, 10),
            nobilityRank = (doc.getLong("nobilityRank") ?: 0L).toInt().coerceIn(0, 10),
            equippedFrame = doc.getString("equippedFrame").orEmpty(),
            resellerTitle = doc.getString("resellerTitle").orEmpty().ifBlank { DEFAULT_RESELLER_TITLE },
            isSuperAdmin = doc.getBoolean("isSuperAdmin") ?: false,
            updatedAtMs = doc.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?.toDate()?.time ?: 0L
        )
    }

    private fun parseTransfer(doc: DocumentSnapshot): DiamondTransferRecord? {
        val id = doc.getString("transferId") ?: doc.id
        if (id.isBlank()) return null
        return DiamondTransferRecord(
            transferId = id,
            senderUid = doc.getString("senderUid").orEmpty(),
            senderName = doc.getString("senderName").orEmpty(),
            recipientUid = doc.getString("recipientUid").orEmpty(),
            recipientName = doc.getString("recipientName").orEmpty(),
            recipientNumericId = doc.getString("recipientNumericId").orEmpty(),
            amount = (doc.getLong("amount") ?: 0L).toInt().coerceAtLeast(0),
            note = doc.getString("note").orEmpty(),
            isAdminMint = doc.getBoolean("isAdminMint") ?: false,
            senderNewDiamonds = (doc.getLong("senderNewDiamonds") ?: 0L).toInt().coerceAtLeast(0),
            timestampMs = doc.getTimestamp("timestamp", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?.toDate()?.time ?: 0L
        )
    }

    private fun parseLedgerRecord(doc: DocumentSnapshot): ResellerLedgerRecord? {
        val id = doc.getString("txId") ?: doc.id
        if (id.isBlank()) return null
        return ResellerLedgerRecord(
            txId = id,
            type = doc.getString("type").orEmpty().ifBlank { LEDGER_TYPE_CUSTOMER_RECHARGE },
            fromUid = doc.getString("fromUid").orEmpty(),
            fromName = doc.getString("fromName").orEmpty(),
            toUid = doc.getString("toUid").orEmpty(),
            toNumericId = doc.getString("toNumericId").orEmpty(),
            toName = doc.getString("toName").orEmpty(),
            amount = (doc.getLong("amount") ?: 0L).toInt().coerceAtLeast(0),
            note = doc.getString("note").orEmpty(),
            isAdminMint = doc.getBoolean("isAdminMint") ?: false,
            senderNewStock = (doc.getLong("senderNewStock") ?: 0L).toInt().coerceAtLeast(0),
            targetNewStock = (doc.getLong("targetNewStock") ?: 0L).toInt().coerceAtLeast(0),
            timestampMs = doc.getTimestamp("timestamp", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?.toDate()?.time ?: 0L
        )
    }
}
