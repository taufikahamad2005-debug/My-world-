package com.example.data

import android.content.Context
import androidx.annotation.Keep
import androidx.compose.ui.graphics.Color
import com.example.firebase.FirestoreErrorHandler
import com.example.firebase.OperationType
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.firestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

const val FAMILY_CREATION_FEE_DIAMONDS = 500_000
const val FAMILY_CREATION_MIN_SVIP = 2
const val FAMILY_GLORY_WIN_REWARD = 5_000
const val FAMILY_NAME_MAX_LEN = 16
const val FAMILY_TAG_MAX_LEN = 4

enum class FamilyCrest(
    val id: String,
    val label: String,
    val emoji: String,
    val primaryColor: Color,
    val secondaryColor: Color
) {
    CROWN("CROWN", "Crown", "👑", Color(0xFFF5C451), Color(0xFFFFE58F)),
    DRAGON("DRAGON", "Dragon", "🐉", Color(0xFFEF4444), Color(0xFFF5C451)),
    PHOENIX("PHOENIX", "Phoenix", "🔥", Color(0xFFF97316), Color(0xFFFDE68A)),
    LION("LION", "Lion", "🦁", Color(0xFFD97706), Color(0xFFFEF08A)),
    SWORD("SWORD", "Sword", "⚔️", Color(0xFF60A5FA), Color(0xFFF5C451)),
    DIAMOND("DIAMOND", "Diamond", "💎", Color(0xFF67E8F9), Color(0xFFF5C451));

    companion object {
        fun fromId(raw: String?): FamilyCrest =
            entries.firstOrNull { it.id.equals(raw?.trim(), ignoreCase = true) } ?: CROWN
    }
}

enum class FamilyJoinMode(val id: String, val label: String) {
    OPEN("OPEN", "Open Join"),
    APPROVAL("APPROVAL", "Approval Required");

    companion object {
        fun fromId(raw: String?): FamilyJoinMode =
            if (raw.equals("APPROVAL", ignoreCase = true)) APPROVAL else OPEN
    }
}

enum class FamilyRole(val id: String, val label: String, val rankOrder: Int) {
    LEADER("LEADER", "Leader", 0),
    CO_LEADER("CO_LEADER", "Co-Leader", 1),
    ELITE("ELITE", "Elite", 2),
    MEMBER("MEMBER", "Member", 3);

    val canManageMembers: Boolean get() = this == LEADER || this == CO_LEADER

    companion object {
        fun fromId(raw: String?): FamilyRole =
            entries.firstOrNull { it.id.equals(raw?.trim(), ignoreCase = true) } ?: MEMBER
    }
}

@Keep
@IgnoreExtraProperties
data class RoyalFamilyRecord(
    val familyId: String = "",
    val name: String = "",
    val tag: String = "",
    val crest: String = FamilyCrest.CROWN.id,
    val motto: String = "",
    val joinMode: String = FamilyJoinMode.OPEN.id,
    val leaderUid: String = "",
    val leaderName: String = "",
    val monthlyDiamonds: Long = 0L,
    val gloryPoints: Long = 0L,
    val memberCount: Int = 1,
    val monthKey: String = currentFamilyMonthKey(),
    val createdAtMs: Long = 0L
) {
    val crestEnum: FamilyCrest get() = FamilyCrest.fromId(crest)
    val joinModeEnum: FamilyJoinMode get() = FamilyJoinMode.fromId(joinMode)
}

@Keep
@IgnoreExtraProperties
data class FamilyMemberRecord(
    val uid: String = "",
    val name: String = "Member",
    val numericId: String = "",
    val initials: String = "VM",
    val avatarStartHex: Long = 0xFF3B82F6L,
    val avatarEndHex: Long = 0xFF8B5CF6L,
    val photoURL: String = "",
    val svipLevel: Int = 0,
    val nobilityRank: Int = 0,
    val equippedFrame: String = "",
    val role: String = FamilyRole.MEMBER.id,
    val monthlyDiamonds: Long = 0L,
    val joinedAtMs: Long = 0L
) {
    val roleEnum: FamilyRole get() = FamilyRole.fromId(role)
}

@Keep
@IgnoreExtraProperties
data class FamilyJoinRequestRecord(
    val uid: String = "",
    val name: String = "Member",
    val numericId: String = "",
    val initials: String = "VM",
    val avatarStartHex: Long = 0xFF3B82F6L,
    val avatarEndHex: Long = 0xFF8B5CF6L,
    val photoURL: String = "",
    val svipLevel: Int = 0,
    val requestedAtMs: Long = 0L
)

@Keep
@IgnoreExtraProperties
data class FamilyChatMessageRecord(
    val id: String = "",
    val familyId: String = "",
    val authorUid: String = "",
    val authorName: String = "Member",
    val role: String = FamilyRole.MEMBER.id,
    val initials: String = "VM",
    val avatarStartHex: Long = 0xFF3B82F6L,
    val avatarEndHex: Long = 0xFF8B5CF6L,
    val photoURL: String = "",
    val svipLevel: Int = 0,
    val text: String = "",
    val createdAtMs: Long = 0L
)

fun currentFamilyMonthKey(nowMs: Long = System.currentTimeMillis()): String {
    val fmt = SimpleDateFormat("yyyy-MM", Locale.US)
    return fmt.format(Date(nowMs))
}

fun formatFamilyNumber(value: Long): String {
    val safe = value.coerceAtLeast(0L)
    return when {
        safe >= 1_000_000L -> {
            val m = safe / 1_000_000.0
            if (m % 1.0 == 0.0) String.format(Locale.US, "%.0fM", m)
            else String.format(Locale.US, "%.1fM", m)
        }
        safe >= 1_000L -> {
            val k = safe / 1_000.0
            if (k % 1.0 == 0.0) String.format(Locale.US, "%.0fK", k)
            else String.format(Locale.US, "%.1fK", k)
        }
        else -> safe.toString()
    }
}

class FamilyRepository(context: Context) {
    @Suppress("unused")
    private val appContext: Context = context.applicationContext
    private val auth: FirebaseAuth get() = Firebase.auth
    private val firestore: FirebaseFirestore get() = Firebase.firestore

    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Please sign in first.")

    private fun isCurrentUserAdmin(): Boolean {
        val u = auth.currentUser ?: return false
        return u.email?.equals(CoinRechargeRepository.ADMIN_EMAIL, ignoreCase = true) == true
    }

    fun observeTopFamilies(): Flow<List<RoyalFamilyRecord>> {
        val path = "families"
        return firestore.collection("families")
            .orderBy("monthlyDiamonds", Query.Direction.DESCENDING)
            .limit(50)
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { parseFamily(it) }
            }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<com.google.firebase.firestore.FirebaseFirestoreException>()
                    .firstOrNull()
                if (error is CancellationException && fsError == null) throw error
                FirestoreErrorHandler.handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                emit(emptyList())
            }
    }

    fun observeFamily(familyId: String): Flow<RoyalFamilyRecord?> {
        val path = "families/$familyId"
        return firestore.collection("families").document(familyId)
            .snapshots()
            .map { snap -> if (snap.exists()) parseFamily(snap) else null }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<com.google.firebase.firestore.FirebaseFirestoreException>()
                    .firstOrNull()
                if (error is CancellationException && fsError == null) throw error
                FirestoreErrorHandler.handleFirestoreError(fsError ?: error, OperationType.GET, path)
                emit(null)
            }
    }

    fun observeFamilyMembers(familyId: String): Flow<List<FamilyMemberRecord>> {
        val path = "families/$familyId/members"
        return firestore.collection("families").document(familyId)
            .collection("members")
            .limit(100)
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { parseMember(it) }
                    .sortedWith(
                        compareBy<FamilyMemberRecord> { it.roleEnum.rankOrder }
                            .thenByDescending { it.monthlyDiamonds }
                            .thenBy { it.name.lowercase() }
                    )
            }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<com.google.firebase.firestore.FirebaseFirestoreException>()
                    .firstOrNull()
                if (error is CancellationException && fsError == null) throw error
                FirestoreErrorHandler.handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                emit(emptyList())
            }
    }

    fun observeFamilyRequests(familyId: String): Flow<List<FamilyJoinRequestRecord>> {
        val path = "families/$familyId/requests"
        return firestore.collection("families").document(familyId)
            .collection("requests")
            .limit(50)
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { parseRequest(it) }
                    .sortedByDescending { it.requestedAtMs }
            }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<com.google.firebase.firestore.FirebaseFirestoreException>()
                    .firstOrNull()
                if (error is CancellationException && fsError == null) throw error
                FirestoreErrorHandler.handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                emit(emptyList())
            }
    }

    fun observeFamilyMessages(familyId: String): Flow<List<FamilyChatMessageRecord>> {
        val path = "families/$familyId/messages"
        return firestore.collection("families").document(familyId)
            .collection("messages")
            .orderBy("createdAt", Query.Direction.ASCENDING)
            .limitToLast(80)
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { parseMessage(it) }
            }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<com.google.firebase.firestore.FirebaseFirestoreException>()
                    .firstOrNull()
                if (error is CancellationException && fsError == null) throw error
                FirestoreErrorHandler.handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                emit(emptyList())
            }
    }

    suspend fun createFamily(
        profile: LiveUserProfileRecord,
        nameRaw: String,
        tagRaw: String,
        crest: FamilyCrest,
        mottoRaw: String,
        joinMode: FamilyJoinMode,
        currentDiamonds: Int
    ): Result<Pair<RoyalFamilyRecord, Int>> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val isAdmin = isCurrentUserAdmin()
        val cleanName = nameRaw.trim().take(FAMILY_NAME_MAX_LEN)
        val cleanTag = tagRaw.trim().uppercase(Locale.US).filter { it.isLetterOrDigit() }.take(FAMILY_TAG_MAX_LEN)
        val cleanMotto = mottoRaw.trim().take(120).ifBlank { "Stand united in DREAM WORLD." }

        if (cleanName.length < 2) return Result.failure(IllegalArgumentException("Family name must be at least 2 characters."))
        if (cleanTag.length < 2) return Result.failure(IllegalArgumentException("Family tag must be 2–4 letters or digits."))
        if (profile.familyId.isNotBlank()) {
            return Result.failure(IllegalStateException("Leave your current Royal Family before creating a new one."))
        }

        val chargeFee = !isAdmin && profile.svipLevel < FAMILY_CREATION_MIN_SVIP
        if (chargeFee && currentDiamonds < FAMILY_CREATION_FEE_DIAMONDS) {
            return Result.failure(IllegalStateException("Need SVIP 2+ or 500,000 Diamonds to create a Royal Family."))
        }
        val newBalance = if (chargeFee) (currentDiamonds - FAMILY_CREATION_FEE_DIAMONDS).coerceAtLeast(0) else currentDiamonds
        val familyId = "fam_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}"
        val monthKey = currentFamilyMonthKey()
        val nowMs = System.currentTimeMillis()

        val familyRef = firestore.collection("families").document(familyId)
        val memberRef = familyRef.collection("members").document(uid)
        val userRef = firestore.collection("users").document(uid)

        val record = RoyalFamilyRecord(
            familyId = familyId,
            name = cleanName,
            tag = cleanTag,
            crest = crest.id,
            motto = cleanMotto,
            joinMode = joinMode.id,
            leaderUid = uid,
            leaderName = com.example.ui.components.clampUnicodeCodePoints(profile.nickname.trim(), 40).ifBlank { "Founder" },
            monthlyDiamonds = 0L,
            gloryPoints = 0L,
            memberCount = 1,
            monthKey = monthKey,
            createdAtMs = nowMs
        )

        return try {
            val batch = firestore.batch()
            batch.set(
                familyRef,
                mapOf(
                    "familyId" to familyId,
                    "name" to cleanName,
                    "tag" to cleanTag,
                    "crest" to crest.id,
                    "motto" to cleanMotto,
                    "joinMode" to joinMode.id,
                    "leaderUid" to uid,
                    "leaderName" to record.leaderName,
                    "monthlyDiamonds" to 0L,
                    "gloryPoints" to 0L,
                    "memberCount" to 1,
                    "monthKey" to monthKey,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(memberRef, buildMemberMap(uid, profile, FamilyRole.LEADER))
            val userUpdates = mutableMapOf<String, Any>(
                "familyId" to familyId,
                "familyTag" to cleanTag,
                "familyCrest" to crest.id,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (chargeFee) {
                userUpdates["diamonds"] = newBalance
            }
            batch.update(userRef, userUpdates)
            batch.commit().await()
            Result.success(record to newBalance)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, "families/$familyId")
            Result.failure(e)
        }
    }

    suspend fun joinFamilyOpen(
        family: RoyalFamilyRecord,
        profile: LiveUserProfileRecord
    ): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        if (profile.familyId.isNotBlank() && profile.familyId != family.familyId) {
            return Result.failure(IllegalStateException("Leave your current Royal Family first."))
        }
        val familyRef = firestore.collection("families").document(family.familyId)
        val memberRef = familyRef.collection("members").document(uid)
        val userRef = firestore.collection("users").document(uid)
        return try {
            firestore.runTransaction { tx ->
                val memberSnap = tx.get(memberRef)
                if (!memberSnap.exists()) {
                    tx.set(memberRef, buildMemberMap(uid, profile, FamilyRole.MEMBER))
                    tx.update(
                        familyRef,
                        mapOf(
                            "memberCount" to FieldValue.increment(1L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                tx.update(
                    userRef,
                    mapOf(
                        "familyId" to family.familyId,
                        "familyTag" to family.tag.take(FAMILY_TAG_MAX_LEN),
                        "familyCrest" to family.crest,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, "families/${family.familyId}/members/$uid")
            Result.failure(e)
        }
    }

    suspend fun requestJoinFamily(
        familyId: String,
        profile: LiveUserProfileRecord
    ): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val reqRef = firestore.collection("families").document(familyId)
            .collection("requests").document(uid)
        return try {
            reqRef.set(
                mapOf(
                    "uid" to uid,
                    "name" to com.example.ui.components.clampUnicodeCodePoints(profile.nickname.trim(), 40).ifBlank { "Member" },
                    "numericId" to profile.numericId.takeIf { VoiceClubFirestoreRepository.isValidNumericUserId(it) }.orEmpty(),
                    "initials" to profile.initials.take(3).ifBlank { "VM" },
                    "avatarStartHex" to profile.avatarStartHex,
                    "avatarEndHex" to profile.avatarEndHex,
                    "photoURL" to profile.photoURL,
                    "svipLevel" to profile.svipLevel.coerceIn(0, 10),
                    "requestedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.CREATE, "families/$familyId/requests/$uid")
            Result.failure(e)
        }
    }

    suspend fun approveJoinRequest(
        family: RoyalFamilyRecord,
        request: FamilyJoinRequestRecord
    ): Result<Unit> {
        runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val familyRef = firestore.collection("families").document(family.familyId)
        val memberRef = familyRef.collection("members").document(request.uid)
        val reqRef = familyRef.collection("requests").document(request.uid)
        return try {
            val batch = firestore.batch()
            batch.set(
                memberRef,
                mapOf(
                    "uid" to request.uid,
                    "name" to com.example.ui.components.clampUnicodeCodePoints(request.name.trim(), 40),
                    "numericId" to request.numericId,
                    "initials" to request.initials.take(3),
                    "avatarStartHex" to request.avatarStartHex,
                    "avatarEndHex" to request.avatarEndHex,
                    "photoURL" to request.photoURL,
                    "svipLevel" to request.svipLevel.coerceIn(0, 10),
                    "nobilityRank" to 0,
                    "equippedFrame" to "",
                    "role" to FamilyRole.MEMBER.id,
                    "monthlyDiamonds" to 0L,
                    "joinedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.delete(reqRef)
            batch.update(
                familyRef,
                mapOf(
                    "memberCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, "families/${family.familyId}/members/${request.uid}")
            Result.failure(e)
        }
    }

    suspend fun rejectJoinRequest(familyId: String, targetUid: String): Result<Unit> {
        runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        return try {
            firestore.collection("families").document(familyId)
                .collection("requests").document(targetUid)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.DELETE, "families/$familyId/requests/$targetUid")
            Result.failure(e)
        }
    }

    suspend fun updateMemberRole(
        familyId: String,
        targetUid: String,
        newRole: FamilyRole
    ): Result<Unit> {
        runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        return try {
            firestore.collection("families").document(familyId)
                .collection("members").document(targetUid)
                .update("role", newRole.id).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.UPDATE, "families/$familyId/members/$targetUid")
            Result.failure(e)
        }
    }

    suspend fun leaveFamily(familyId: String): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val familyRef = firestore.collection("families").document(familyId)
        val memberRef = familyRef.collection("members").document(uid)
        val userRef = firestore.collection("users").document(uid)
        return try {
            firestore.runTransaction { tx ->
                val famSnap = tx.get(familyRef)
                val memberSnap = tx.get(memberRef)
                if (memberSnap.exists()) {
                    tx.delete(memberRef)
                    val curCount = (famSnap.getLong("memberCount") ?: 1L).coerceAtLeast(1L)
                    tx.update(
                        familyRef,
                        mapOf(
                            "memberCount" to (curCount - 1L).coerceAtLeast(0L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                tx.update(
                    userRef,
                    mapOf(
                        "familyId" to "",
                        "familyTag" to "",
                        "familyCrest" to "",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, "families/$familyId/members/$uid")
            Result.failure(e)
        }
    }

    suspend fun kickMember(familyId: String, targetUid: String): Result<Unit> {
        runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val familyRef = firestore.collection("families").document(familyId)
        val memberRef = familyRef.collection("members").document(targetUid)
        return try {
            firestore.runTransaction { tx ->
                val famSnap = tx.get(familyRef)
                val memberSnap = tx.get(memberRef)
                if (memberSnap.exists()) {
                    tx.delete(memberRef)
                    val curCount = (famSnap.getLong("memberCount") ?: 1L).coerceAtLeast(1L)
                    tx.update(
                        familyRef,
                        mapOf(
                            "memberCount" to (curCount - 1L).coerceAtLeast(0L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.DELETE, "families/$familyId/members/$targetUid")
            Result.failure(e)
        }
    }

    suspend fun syncMyFamilyMembership(familyId: String, uid: String): RoyalFamilyRecord? {
        return try {
            val famSnap = firestore.collection("families").document(familyId).get().await()
            if (!famSnap.exists()) return null
            val memberSnap = firestore.collection("families").document(familyId)
                .collection("members").document(uid).get().await()
            if (!memberSnap.exists()) return null
            parseFamily(famSnap)
        } catch (_: Exception) {
            null
        }
    }

    suspend fun clearMyFamilyFields(): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        return try {
            firestore.collection("users").document(uid).update(
                mapOf(
                    "familyId" to "",
                    "familyTag" to "",
                    "familyCrest" to "",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun applyApprovedFamilyToMe(family: RoyalFamilyRecord): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        return try {
            firestore.collection("users").document(uid).update(
                mapOf(
                    "familyId" to family.familyId,
                    "familyTag" to family.tag.take(FAMILY_TAG_MAX_LEN),
                    "familyCrest" to family.crest,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun sendFamilyMessage(
        familyId: String,
        profile: LiveUserProfileRecord,
        role: FamilyRole,
        textRaw: String
    ): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val clean = textRaw.trim().take(280)
        if (clean.isEmpty()) return Result.success(Unit)
        val path = "families/$familyId/messages"
        return try {
            firestore.collection("families").document(familyId)
                .collection("messages")
                .add(
                    mapOf(
                        "familyId" to familyId,
                        "authorUid" to uid,
                        "authorName" to com.example.ui.components.clampUnicodeCodePoints(profile.nickname.trim(), 40).ifBlank { "Member" },
                        "role" to role.id,
                        "initials" to profile.initials.take(3).ifBlank { "VM" },
                        "avatarStartHex" to profile.avatarStartHex,
                        "avatarEndHex" to profile.avatarEndHex,
                        "photoURL" to profile.photoURL,
                        "svipLevel" to profile.svipLevel.coerceIn(0, 10),
                        "text" to clean,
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

    suspend fun recordMemberGiftDiamonds(
        familyId: String,
        diamondValue: Long
    ) {
        if (familyId.isBlank() || diamondValue <= 0L) return
        val uid = runCatching { requireUserId() }.getOrElse { return }
        val famRef = firestore.collection("families").document(familyId)
        val memberRef = famRef.collection("members").document(uid)
        try {
            val batch = firestore.batch()
            batch.update(
                famRef,
                mapOf(
                    "monthlyDiamonds" to FieldValue.increment(diamondValue),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                memberRef,
                mapOf(
                    "monthlyDiamonds" to FieldValue.increment(diamondValue)
                ),
                SetOptions.merge()
            )
            batch.commit().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.UPDATE, "families/$familyId")
        }
    }

    suspend fun awardFamilyGlory(familyId: String, points: Long = FAMILY_GLORY_WIN_REWARD.toLong()) {
        if (familyId.isBlank() || points <= 0L) return
        try {
            firestore.collection("families").document(familyId).update(
                mapOf(
                    "gloryPoints" to FieldValue.increment(points),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.UPDATE, "families/$familyId")
        }
    }

    private fun buildMemberMap(
        uid: String,
        profile: LiveUserProfileRecord,
        role: FamilyRole
    ): Map<String, Any> = mapOf(
        "uid" to uid,
        "name" to com.example.ui.components.clampUnicodeCodePoints(profile.nickname.trim(), 40).ifBlank { "Member" },
        "numericId" to profile.numericId.takeIf { VoiceClubFirestoreRepository.isValidNumericUserId(it) }.orEmpty(),
        "initials" to profile.initials.take(3).ifBlank { "VM" },
        "avatarStartHex" to profile.avatarStartHex,
        "avatarEndHex" to profile.avatarEndHex,
        "photoURL" to profile.photoURL,
        "svipLevel" to profile.svipLevel.coerceIn(0, 10),
        "nobilityRank" to profile.nobilityRank.coerceIn(0, 10),
        "equippedFrame" to profile.equippedFrame.take(40),
        "role" to role.id,
        "monthlyDiamonds" to 0L,
        "joinedAt" to FieldValue.serverTimestamp()
    )

    private fun parseFamily(snap: DocumentSnapshot): RoyalFamilyRecord? {
        val data = snap.data ?: return null
        return RoyalFamilyRecord(
            familyId = (data["familyId"] as? String).orEmpty().ifBlank { snap.id },
            name = (data["name"] as? String).orEmpty(),
            tag = (data["tag"] as? String).orEmpty(),
            crest = (data["crest"] as? String).orEmpty().ifBlank { FamilyCrest.CROWN.id },
            motto = (data["motto"] as? String).orEmpty(),
            joinMode = (data["joinMode"] as? String).orEmpty().ifBlank { FamilyJoinMode.OPEN.id },
            leaderUid = (data["leaderUid"] as? String).orEmpty(),
            leaderName = (data["leaderName"] as? String).orEmpty(),
            monthlyDiamonds = (data["monthlyDiamonds"] as? Number)?.toLong()?.coerceAtLeast(0L) ?: 0L,
            gloryPoints = (data["gloryPoints"] as? Number)?.toLong()?.coerceAtLeast(0L) ?: 0L,
            memberCount = (data["memberCount"] as? Number)?.toInt()?.coerceAtLeast(0) ?: 1,
            monthKey = (data["monthKey"] as? String).orEmpty().ifBlank { currentFamilyMonthKey() },
            createdAtMs = (data["createdAt"] as? Timestamp)?.toDate()?.time ?: 0L
        )
    }

    private fun parseMember(snap: DocumentSnapshot): FamilyMemberRecord? {
        val data = snap.data ?: return null
        return FamilyMemberRecord(
            uid = (data["uid"] as? String).orEmpty().ifBlank { snap.id },
            name = (data["name"] as? String).orEmpty().ifBlank { "Member" },
            numericId = (data["numericId"] as? String).orEmpty(),
            initials = (data["initials"] as? String).orEmpty().ifBlank { "VM" },
            avatarStartHex = (data["avatarStartHex"] as? Number)?.toLong() ?: 0xFF3B82F6L,
            avatarEndHex = (data["avatarEndHex"] as? Number)?.toLong() ?: 0xFF8B5CF6L,
            photoURL = (data["photoURL"] as? String).orEmpty(),
            svipLevel = (data["svipLevel"] as? Number)?.toInt()?.coerceIn(0, 10) ?: 0,
            nobilityRank = (data["nobilityRank"] as? Number)?.toInt()?.coerceIn(0, 10) ?: 0,
            equippedFrame = (data["equippedFrame"] as? String).orEmpty(),
            role = (data["role"] as? String).orEmpty().ifBlank { FamilyRole.MEMBER.id },
            monthlyDiamonds = (data["monthlyDiamonds"] as? Number)?.toLong()?.coerceAtLeast(0L) ?: 0L,
            joinedAtMs = (data["joinedAt"] as? Timestamp)?.toDate()?.time ?: 0L
        )
    }

    private fun parseRequest(snap: DocumentSnapshot): FamilyJoinRequestRecord? {
        val data = snap.data ?: return null
        return FamilyJoinRequestRecord(
            uid = (data["uid"] as? String).orEmpty().ifBlank { snap.id },
            name = (data["name"] as? String).orEmpty().ifBlank { "Member" },
            numericId = (data["numericId"] as? String).orEmpty(),
            initials = (data["initials"] as? String).orEmpty().ifBlank { "VM" },
            avatarStartHex = (data["avatarStartHex"] as? Number)?.toLong() ?: 0xFF3B82F6L,
            avatarEndHex = (data["avatarEndHex"] as? Number)?.toLong() ?: 0xFF8B5CF6L,
            photoURL = (data["photoURL"] as? String).orEmpty(),
            svipLevel = (data["svipLevel"] as? Number)?.toInt()?.coerceIn(0, 10) ?: 0,
            requestedAtMs = (data["requestedAt"] as? Timestamp)?.toDate()?.time ?: 0L
        )
    }

    private fun parseMessage(snap: DocumentSnapshot): FamilyChatMessageRecord? {
        val data = snap.data ?: return null
        return FamilyChatMessageRecord(
            id = snap.id,
            familyId = (data["familyId"] as? String).orEmpty(),
            authorUid = (data["authorUid"] as? String).orEmpty(),
            authorName = (data["authorName"] as? String).orEmpty().ifBlank { "Member" },
            role = (data["role"] as? String).orEmpty().ifBlank { FamilyRole.MEMBER.id },
            initials = (data["initials"] as? String).orEmpty().ifBlank { "VM" },
            avatarStartHex = (data["avatarStartHex"] as? Number)?.toLong() ?: 0xFF3B82F6L,
            avatarEndHex = (data["avatarEndHex"] as? Number)?.toLong() ?: 0xFF8B5CF6L,
            photoURL = (data["photoURL"] as? String).orEmpty(),
            svipLevel = (data["svipLevel"] as? Number)?.toInt()?.coerceIn(0, 10) ?: 0,
            text = (data["text"] as? String).orEmpty(),
            createdAtMs = (data["createdAt"] as? Timestamp)?.toDate()?.time ?: 0L
        )
    }
}
