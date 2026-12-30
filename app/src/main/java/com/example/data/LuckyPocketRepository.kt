package com.example.data

import android.content.Context
import androidx.annotation.Keep
import com.example.R
import com.example.firebase.FirestoreErrorHandler
import com.example.firebase.OperationType
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.random.Random

@Keep
@IgnoreExtraProperties
data class LuckyPocketRecord(
    val pocketId: String = "",
    val roomId: String = "",
    val senderUid: String = "",
    val senderName: String = "",
    val senderInitials: String = "VM",
    val senderAvatarStartHex: Long = 0xFFEF4444L,
    val senderAvatarEndHex: Long = 0xFFF59E0BL,
    val message: String = "Best wishes! Grab fast!",
    val totalDiamonds: Int = 0,
    val totalCount: Int = 0,
    val remainingDiamonds: Int = 0,
    val remainingCount: Int = 0,
    val status: String = "active",
    val topClaimerUid: String = "",
    val topClaimerName: String = "",
    val topClaimAmount: Int = 0,
    val createdAtMs: Long = 0L
) {
    val isActive: Boolean get() = status == "active" && remainingCount > 0 && remainingDiamonds > 0
}

@Keep
@IgnoreExtraProperties
data class LuckyPocketClaimRecord(
    val roomId: String = "",
    val pocketId: String = "",
    val userId: String = "",
    val nickname: String = "",
    val initials: String = "VM",
    val avatarStartHex: Long = 0xFF3B82F6L,
    val avatarEndHex: Long = 0xFF8B5CF6L,
    val amount: Int = 0,
    val claimedAtMs: Long = 0L
)

data class LuckyPocketGrabResult(
    val pocketId: String,
    val amountClaimed: Int,
    val newDiamondBalance: Int,
    val isFinishedNow: Boolean
)

/**
 * Atomic Firestore repository for room Lucky Pockets (Diamond Drops) under
 * /rooms/{roomId}/luckyPockets/{pocketId} and immutable single-claim receipts under /claims/{uid}.
 */
class LuckyPocketRepository(context: Context) {

    private val databaseId: String = context.getString(R.string.firestore_database_id)
    private val firestore: FirebaseFirestore by lazy { FirebaseFirestore.getInstance(databaseId) }
    private val auth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }

    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("User must be signed in")

    fun observeRoomLuckyPockets(roomId: String): Flow<List<LuckyPocketRecord>> {
        val path = "rooms/$roomId/luckyPockets"
        return firestore.collection("rooms").document(roomId)
            .collection("luckyPockets")
            .whereEqualTo("roomId", roomId)
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    val data = doc.data ?: return@mapNotNull null
                    val ts = doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    LuckyPocketRecord(
                        pocketId = (data["pocketId"] as? String) ?: doc.id,
                        roomId = (data["roomId"] as? String) ?: roomId,
                        senderUid = (data["senderUid"] as? String).orEmpty(),
                        senderName = (data["senderName"] as? String) ?: "Member",
                        senderInitials = (data["senderInitials"] as? String) ?: "VM",
                        senderAvatarStartHex = (data["senderAvatarStartHex"] as? Number)?.toLong() ?: 0xFFEF4444L,
                        senderAvatarEndHex = (data["senderAvatarEndHex"] as? Number)?.toLong() ?: 0xFFF59E0BL,
                        message = (data["message"] as? String) ?: "Best wishes! Grab fast!",
                        totalDiamonds = (data["totalDiamonds"] as? Number)?.toInt() ?: 0,
                        totalCount = (data["totalCount"] as? Number)?.toInt() ?: 0,
                        remainingDiamonds = (data["remainingDiamonds"] as? Number)?.toInt() ?: 0,
                        remainingCount = (data["remainingCount"] as? Number)?.toInt() ?: 0,
                        status = (data["status"] as? String) ?: "finished",
                        topClaimerUid = (data["topClaimerUid"] as? String).orEmpty(),
                        topClaimerName = (data["topClaimerName"] as? String).orEmpty(),
                        topClaimAmount = (data["topClaimAmount"] as? Number)?.toInt() ?: 0,
                        createdAtMs = ts?.toDate()?.time ?: System.currentTimeMillis()
                    )
                }.sortedByDescending { it.createdAtMs }.take(25)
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

    fun observePocketClaims(roomId: String, pocketId: String): Flow<List<LuckyPocketClaimRecord>> {
        val path = "rooms/$roomId/luckyPockets/$pocketId/claims"
        return firestore.collection("rooms").document(roomId)
            .collection("luckyPockets").document(pocketId)
            .collection("claims")
            .whereEqualTo("roomId", roomId)
            .whereEqualTo("pocketId", pocketId)
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    val data = doc.data ?: return@mapNotNull null
                    val ts = doc.getTimestamp("claimedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    LuckyPocketClaimRecord(
                        roomId = (data["roomId"] as? String) ?: roomId,
                        pocketId = (data["pocketId"] as? String) ?: pocketId,
                        userId = (data["userId"] as? String) ?: doc.id,
                        nickname = (data["nickname"] as? String) ?: "Member",
                        initials = (data["initials"] as? String) ?: "VM",
                        avatarStartHex = (data["avatarStartHex"] as? Number)?.toLong() ?: 0xFF3B82F6L,
                        avatarEndHex = (data["avatarEndHex"] as? Number)?.toLong() ?: 0xFF8B5CF6L,
                        amount = (data["amount"] as? Number)?.toInt() ?: 0,
                        claimedAtMs = ts?.toDate()?.time ?: System.currentTimeMillis()
                    )
                }.sortedByDescending { it.amount }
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

    /**
     * Atomically deducts totalDiamonds from the sender's wallet and creates a new Lucky Pocket
     * under /rooms/{roomId}/luckyPockets/{pocketId}.
     */
    suspend fun createLuckyPocket(
        roomId: String,
        profile: LiveUserProfileRecord,
        totalDiamonds: Int,
        recipientCount: Int,
        message: String
    ): Result<Pair<String, Int>> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val cleanTotal = totalDiamonds.coerceIn(1, 10_000_000)
        val cleanCount = recipientCount.coerceIn(1, 100)
        if (cleanTotal < cleanCount) {
            return Result.failure(IllegalArgumentException("Total diamonds must be at least $cleanCount (1 per person)"))
        }
        val cleanMessage = message.trim().take(100).ifBlank { "Best wishes! Grab fast!" }
        val pocketRef = firestore.collection("rooms").document(roomId)
            .collection("luckyPockets").document()
        val pocketId = pocketRef.id
        val userRef = firestore.collection("users").document(uid)
        val path = "rooms/$roomId/luckyPockets/$pocketId"

        return try {
            val newBalance = firestore.runTransaction { tx ->
                val userSnap = tx.get(userRef)
                if (!userSnap.exists()) {
                    throw IllegalStateException("User profile not found. Please wait a moment and try again.")
                }
                val currentBalance = (userSnap.get("diamonds") as? Number)?.toInt() ?: 0
                if (currentBalance < cleanTotal) {
                    throw IllegalStateException("Insufficient diamonds (have $currentBalance, need $cleanTotal)")
                }
                val updatedBalance = currentBalance - cleanTotal

                tx.update(
                    userRef,
                    mapOf(
                        "diamonds" to updatedBalance,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                tx.set(
                    pocketRef,
                    mapOf(
                        "roomId" to roomId,
                        "pocketId" to pocketId,
                        "senderUid" to uid,
                        "senderName" to profile.nickname.take(32).ifBlank { "Member" },
                        "senderInitials" to profile.initials.take(3).ifBlank { "VM" },
                        "senderAvatarStartHex" to profile.avatarStartHex,
                        "senderAvatarEndHex" to profile.avatarEndHex,
                        "message" to cleanMessage,
                        "totalDiamonds" to cleanTotal,
                        "totalCount" to cleanCount,
                        "remainingDiamonds" to cleanTotal,
                        "remainingCount" to cleanCount,
                        "status" to "active",
                        "topClaimerUid" to "",
                        "topClaimerName" to "",
                        "topClaimAmount" to 0,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                updatedBalance
            }.await()

            Result.success(pocketId to newBalance)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    /**
     * Atomically claims a random share (>= 1 diamond, final claimer gets exact remainder)
     * inside a single Firestore transaction so no user can claim twice and the pool never over-claims.
     */
    suspend fun claimLuckyPocket(
        roomId: String,
        pocketId: String,
        profile: LiveUserProfileRecord
    ): Result<LuckyPocketGrabResult> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val pocketRef = firestore.collection("rooms").document(roomId)
            .collection("luckyPockets").document(pocketId)
        val claimRef = pocketRef.collection("claims").document(uid)
        val userRef = firestore.collection("users").document(uid)
        val path = "rooms/$roomId/luckyPockets/$pocketId"

        return try {
            val result = firestore.runTransaction { tx ->
                // All reads MUST precede all writes in Firestore transactions
                val pocketSnap = tx.get(pocketRef)
                val claimSnap = tx.get(claimRef)
                val userSnap = tx.get(userRef)

                if (!pocketSnap.exists()) {
                    throw IllegalStateException("Lucky Pocket not found")
                }
                if (claimSnap.exists()) {
                    throw IllegalStateException("You already grabbed this Lucky Pocket!")
                }

                val data = pocketSnap.data ?: emptyMap<String, Any>()
                val status = (data["status"] as? String) ?: "finished"
                val remDiamonds = (data["remainingDiamonds"] as? Number)?.toInt() ?: 0
                val remCount = (data["remainingCount"] as? Number)?.toInt() ?: 0
                val existingTopUid = (data["topClaimerUid"] as? String).orEmpty()
                val existingTopName = (data["topClaimerName"] as? String).orEmpty()
                val existingTopAmount = (data["topClaimAmount"] as? Number)?.toInt() ?: 0

                if (status != "active" || remCount <= 0 || remDiamonds <= 0) {
                    throw IllegalStateException("All pockets have already been grabbed!")
                }

                val share = computeRandomShare(remDiamonds, remCount)
                val nextRemDiamonds = remDiamonds - share
                val nextRemCount = remCount - 1
                val isFinished = (nextRemCount == 0)
                val nextStatus = if (isFinished) "finished" else "active"

                val nextTopUid: String
                val nextTopName: String
                val nextTopAmount: Int
                if (share > existingTopAmount) {
                    nextTopUid = uid
                    nextTopName = profile.nickname.take(32).ifBlank { "Member" }
                    nextTopAmount = share
                } else {
                    nextTopUid = existingTopUid
                    nextTopName = existingTopName
                    nextTopAmount = existingTopAmount
                }

                if (!userSnap.exists()) {
                    throw IllegalStateException("User profile not found. Please wait a moment and try again.")
                }
                val currentBalance = (userSnap.get("diamonds") as? Number)?.toInt() ?: 0
                val nextBalance = (currentBalance.toLong() + share.toLong()).coerceIn(0L, 100_000_000L).toInt()

                tx.set(
                    claimRef,
                    mapOf(
                        "roomId" to roomId,
                        "pocketId" to pocketId,
                        "userId" to uid,
                        "nickname" to profile.nickname.take(32).ifBlank { "Member" },
                        "initials" to profile.initials.take(3).ifBlank { "VM" },
                        "avatarStartHex" to profile.avatarStartHex,
                        "avatarEndHex" to profile.avatarEndHex,
                        "amount" to share,
                        "claimedAt" to FieldValue.serverTimestamp()
                    )
                )

                tx.update(
                    pocketRef,
                    mapOf(
                        "remainingDiamonds" to nextRemDiamonds,
                        "remainingCount" to nextRemCount,
                        "status" to nextStatus,
                        "topClaimerUid" to nextTopUid,
                        "topClaimerName" to nextTopName,
                        "topClaimAmount" to nextTopAmount,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                tx.update(
                    userRef,
                    mapOf(
                        "diamonds" to nextBalance,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                LuckyPocketGrabResult(
                    pocketId = pocketId,
                    amountClaimed = share,
                    newDiamondBalance = nextBalance,
                    isFinishedNow = isFinished
                )
            }.await()

            Result.success(result)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /**
     * Double-average random split algorithm: guarantees minimum 1 diamond per claimer,
     * leaves >= 1 diamond for every remaining slot, and awards the exact remainder to the final claimer.
     */
    private fun computeRandomShare(remainingDiamonds: Int, remainingCount: Int): Int {
        if (remainingCount <= 1) return remainingDiamonds.coerceAtLeast(1)
        val maxAllowed = (remainingDiamonds - (remainingCount - 1)).coerceAtLeast(1)
        val doubleAvg = ((remainingDiamonds.toDouble() / remainingCount.toDouble()) * 2.0).toInt()
        val upperBound = doubleAvg.coerceIn(1, maxAllowed)
        return if (upperBound <= 1) 1 else Random.nextInt(1, upperBound + 1)
    }
}
