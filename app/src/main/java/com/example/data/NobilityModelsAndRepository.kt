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
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.NumberFormat
import java.util.Locale
import java.util.UUID

const val NOBILITY_CYCLE_DURATION_MS: Long = 30L * 24L * 60L * 60L * 1000L

data class NobilityRankSpec(
    val index: Int,
    val name: String,
    val unlockExp: Long,
    val monthlySafeExp: Long,
    val shortLabel: String,
    val crestEmoji: String,
    val primaryColor: Color,
    val secondaryColor: Color,
    val glowColor: Color,
    val isRoyalHighlight: Boolean = false
)

/** Official 10-Tier Nobility ("Nobel") progression (1 Diamond Sent = 1 Nobility EXP). */
val OFFICIAL_NOBILITY_RANKS: List<NobilityRankSpec> = listOf(
    NobilityRankSpec(
        index = 1,
        name = "Knight",
        unlockExp = 50_000L,
        monthlySafeExp = 25_000L,
        shortLabel = "50K",
        crestEmoji = "⚔️",
        primaryColor = Color(0xFF64748B),
        secondaryColor = Color(0xFFE2E8F0),
        glowColor = Color(0xFF94A3B8)
    ),
    NobilityRankSpec(
        index = 2,
        name = "Baron",
        unlockExp = 200_000L,
        monthlySafeExp = 100_000L,
        shortLabel = "2L",
        crestEmoji = "🛡️",
        primaryColor = Color(0xFF047857),
        secondaryColor = Color(0xFFA7F3D0),
        glowColor = Color(0xFF10B981)
    ),
    NobilityRankSpec(
        index = 3,
        name = "Viscount",
        unlockExp = 500_000L,
        monthlySafeExp = 250_000L,
        shortLabel = "5L",
        crestEmoji = "⚜️",
        primaryColor = Color(0xFF0369A1),
        secondaryColor = Color(0xFFBAE6FD),
        glowColor = Color(0xFF38BDF8)
    ),
    NobilityRankSpec(
        index = 4,
        name = "Count",
        unlockExp = 1_500_000L,
        monthlySafeExp = 750_000L,
        shortLabel = "15L",
        crestEmoji = "💠",
        primaryColor = Color(0xFF1D4ED8),
        secondaryColor = Color(0xFFBFDBFE),
        glowColor = Color(0xFF60A5FA)
    ),
    NobilityRankSpec(
        index = 5,
        name = "Marquis",
        unlockExp = 4_000_000L,
        monthlySafeExp = 2_000_000L,
        shortLabel = "40L",
        crestEmoji = "🔮",
        primaryColor = Color(0xFF7E22CE),
        secondaryColor = Color(0xFFE9D5FF),
        glowColor = Color(0xFFC084FC)
    ),
    NobilityRankSpec(
        index = 6,
        name = "Duke",
        unlockExp = 10_000_000L,
        monthlySafeExp = 5_000_000L,
        shortLabel = "1Cr",
        crestEmoji = "🦅",
        primaryColor = Color(0xFFBE123C),
        secondaryColor = Color(0xFFFECDD3),
        glowColor = Color(0xFFF43F5E)
    ),
    NobilityRankSpec(
        index = 7,
        name = "Royal Duke",
        unlockExp = 25_000_000L,
        monthlySafeExp = 12_500_000L,
        shortLabel = "2.5Cr",
        crestEmoji = "🦁",
        primaryColor = Color(0xFFEA580C),
        secondaryColor = Color(0xFFFDE68A),
        glowColor = Color(0xFFFB923C)
    ),
    NobilityRankSpec(
        index = 8,
        name = "King",
        unlockExp = 50_000_000L,
        monthlySafeExp = 25_000_000L,
        shortLabel = "5Cr",
        crestEmoji = "👑",
        primaryColor = Color(0xFFB45309),
        secondaryColor = Color(0xFFFEF08A),
        glowColor = Color(0xFFFACC15),
        isRoyalHighlight = true
    ),
    NobilityRankSpec(
        index = 9,
        name = "S-King",
        unlockExp = 100_000_000L,
        monthlySafeExp = 50_000_000L,
        shortLabel = "10Cr",
        crestEmoji = "🌟",
        primaryColor = Color(0xFF9D174D),
        secondaryColor = Color(0xFFFDE047),
        glowColor = Color(0xFFF59E0B),
        isRoyalHighlight = true
    ),
    NobilityRankSpec(
        index = 10,
        name = "SS-King",
        unlockExp = 250_000_000L,
        monthlySafeExp = 125_000_000L,
        shortLabel = "25Cr",
        crestEmoji = "💎",
        primaryColor = Color(0xFFFFD700),
        secondaryColor = Color(0xFFFFFFFF),
        glowColor = Color(0xFFFFE066),
        isRoyalHighlight = true
    )
)

fun nobilityRankForIndex(index: Int): NobilityRankSpec? =
    OFFICIAL_NOBILITY_RANKS.firstOrNull { it.index == index }

fun nobilityRankNameForIndex(index: Int): String =
    nobilityRankForIndex(index)?.name ?: "None"

fun nobilityRankIndexForTotalExp(totalExp: Long): Int {
    var highest = 0
    for (spec in OFFICIAL_NOBILITY_RANKS) {
        if (totalExp >= spec.unlockExp) {
            highest = spec.index
        }
    }
    return highest
}

fun nextNobilityRankFor(currentIndex: Int): NobilityRankSpec? =
    OFFICIAL_NOBILITY_RANKS.firstOrNull { it.index == currentIndex + 1 }

@Keep
@IgnoreExtraProperties
data class NobilityStateRecord(
    val userId: String = "",
    val rankIndex: Int = 0,
    val rankName: String = "None",
    val totalExp: Long = 0L,
    val monthlyExp: Long = 0L,
    val cycleStartAtMs: Long = 0L,
    val cycleEndsAtMs: Long = 0L,
    val protectedBadge: Boolean = false,
    val updatedAtMs: Long = 0L
) {
    val currentSpec: NobilityRankSpec? get() = nobilityRankForIndex(rankIndex)
    val requiredSafeExp: Long get() = currentSpec?.monthlySafeExp ?: 0L
    val isSafeThisMonth: Boolean
        get() = if (rankIndex <= 0) false else (monthlyExp >= requiredSafeExp || protectedBadge)
    val remainingSafeExp: Long
        get() = if (rankIndex <= 0) 0L else (requiredSafeExp - monthlyExp).coerceAtLeast(0L)

    fun daysLeftInCycle(nowMs: Long = System.currentTimeMillis()): Int {
        if (cycleEndsAtMs <= nowMs) return 0
        val remainingMs = cycleEndsAtMs - nowMs
        return ((remainingMs + 86_399_999L) / 86_400_000L).toInt().coerceIn(0, 30)
    }

    fun safeProgressFraction(): Float {
        if (rankIndex <= 0) {
            val next = OFFICIAL_NOBILITY_RANKS.first()
            return (totalExp.toFloat() / next.unlockExp.toFloat()).coerceIn(0f, 1f)
        }
        val req = requiredSafeExp
        if (req <= 0L) return 1f
        return (monthlyExp.toFloat() / req.toFloat()).coerceIn(0f, 1f)
    }
}

enum class NobilityCycleOutcome {
    UNCHANGED,
    PROTECTED,
    DEMOTED
}

data class NobilityRolloverResult(
    val updatedState: NobilityStateRecord,
    val outcome: NobilityCycleOutcome,
    val previousRankName: String
)

/**
 * Pure 30-day monthly retention evaluator:
 * - If cycleEndsAtMs passed and monthlyExp >= requiredSafeExp -> rank stays SAFE, monthlyExp resets, protectedBadge = true.
 * - If cycleEndsAtMs passed and monthlyExp < requiredSafeExp -> drops 1 rank, monthlyExp resets, protectedBadge = false.
 */
fun evaluateNobilityMonthlyCycle(
    current: NobilityStateRecord,
    nowMs: Long = System.currentTimeMillis()
): NobilityRolloverResult {
    if (current.cycleEndsAtMs <= 0L || current.cycleStartAtMs <= 0L) {
        return NobilityRolloverResult(
            updatedState = current.copy(
                cycleStartAtMs = nowMs,
                cycleEndsAtMs = nowMs + NOBILITY_CYCLE_DURATION_MS,
                updatedAtMs = nowMs
            ),
            outcome = NobilityCycleOutcome.UNCHANGED,
            previousRankName = current.rankName
        )
    }
    if (nowMs < current.cycleEndsAtMs) {
        return NobilityRolloverResult(current, NobilityCycleOutcome.UNCHANGED, current.rankName)
    }
    val prevName = current.rankName
    return if (current.rankIndex > 0) {
        val required = nobilityRankForIndex(current.rankIndex)?.monthlySafeExp ?: 0L
        if (current.monthlyExp >= required) {
            NobilityRolloverResult(
                updatedState = current.copy(
                    monthlyExp = 0L,
                    cycleStartAtMs = nowMs,
                    cycleEndsAtMs = nowMs + NOBILITY_CYCLE_DURATION_MS,
                    protectedBadge = true,
                    updatedAtMs = nowMs
                ),
                outcome = NobilityCycleOutcome.PROTECTED,
                previousRankName = prevName
            )
        } else {
            val newIdx = (current.rankIndex - 1).coerceAtLeast(0)
            NobilityRolloverResult(
                updatedState = current.copy(
                    rankIndex = newIdx,
                    rankName = nobilityRankNameForIndex(newIdx),
                    monthlyExp = 0L,
                    cycleStartAtMs = nowMs,
                    cycleEndsAtMs = nowMs + NOBILITY_CYCLE_DURATION_MS,
                    protectedBadge = false,
                    updatedAtMs = nowMs
                ),
                outcome = NobilityCycleOutcome.DEMOTED,
                previousRankName = prevName
            )
        }
    } else {
        NobilityRolloverResult(
            updatedState = current.copy(
                monthlyExp = 0L,
                cycleStartAtMs = nowMs,
                cycleEndsAtMs = nowMs + NOBILITY_CYCLE_DURATION_MS,
                protectedBadge = false,
                updatedAtMs = nowMs
            ),
            outcome = NobilityCycleOutcome.UNCHANGED,
            previousRankName = prevName
        )
    }
}

@Keep
@IgnoreExtraProperties
data class GlobalAnnouncementRecord(
    val id: String = "",
    val type: String = "nobilityAscension",
    val senderUid: String = "",
    val username: String = "",
    val numericId: String = "",
    val rankIndex: Int = 1,
    val rankName: String = "Knight",
    val message: String = "",
    val createdAtMs: Long = 0L
)

fun formatCompactNobilityExp(exp: Long): String {
    val nf = NumberFormat.getIntegerInstance(Locale("en", "IN"))
    return nf.format(exp)
}

/**
 * Firestore Repository for the 10-Tier Nobility ("Nobel") Title System,
 * Monthly 30-Day Retention Protection, Admin Rank Assignment, and Global Royal Ticker.
 */
class NobilityRepository(private val context: Context) {
    private val databaseId: String by lazy { context.getString(R.string.firestore_database_id) }
    private val firestore: FirebaseFirestore by lazy {
        FirebaseFirestore.getInstance(databaseId)
    }
    private val auth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }

    private fun nobilityDoc(uid: String) =
        firestore.collection("users").document(uid).collection("nobility").document("current")

    fun observeMyNobility(uid: String): Flow<NobilityStateRecord> {
        return nobilityDoc(uid)
            .snapshots()
            .map { snap -> parseNobilityDoc(uid, snap) }
            .catch { error ->
                if (error is CancellationException) throw error
                FirestoreErrorHandler.handleFirestoreError(error, OperationType.GET, "users/$uid/nobility/current")
                emit(NobilityStateRecord(userId = uid))
            }
    }

    fun observeGlobalAnnouncements(): Flow<List<GlobalAnnouncementRecord>> {
        return firestore.collection("globalAnnouncements")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(8)
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull { doc ->
                    val data = doc.data ?: return@mapNotNull null
                    GlobalAnnouncementRecord(
                        id = doc.id,
                        type = (data["type"] as? String) ?: "nobilityAscension",
                        senderUid = (data["senderUid"] as? String) ?: "",
                        username = (data["username"] as? String) ?: "Player",
                        numericId = (data["numericId"] as? String) ?: "",
                        rankIndex = ((data["rankIndex"] as? Number)?.toInt() ?: 0).coerceIn(0, 10),
                        rankName = (data["rankName"] as? String) ?: "",
                        message = (data["message"] as? String) ?: "",
                        createdAtMs = (data["createdAt"] as? com.google.firebase.Timestamp)?.toDate()?.time ?: 0L
                    )
                }
            }
            .catch { error ->
                if (error is CancellationException) throw error
                FirestoreErrorHandler.handleFirestoreError(error, OperationType.LIST, "globalAnnouncements")
                emit(emptyList())
            }
    }

    suspend fun getOrInitMyNobility(uid: String): NobilityStateRecord {
        val now = System.currentTimeMillis()
        val snap = runCatching { nobilityDoc(uid).get().await() }.getOrNull()
        if (snap == null || !snap.exists()) {
            val fresh = NobilityStateRecord(
                userId = uid,
                rankIndex = 0,
                rankName = "None",
                totalExp = 0L,
                monthlyExp = 0L,
                cycleStartAtMs = now,
                cycleEndsAtMs = now + NOBILITY_CYCLE_DURATION_MS,
                protectedBadge = false,
                updatedAtMs = now
            )
            saveNobilityDoc(uid, fresh)
            return fresh
        }
        val parsed = parseNobilityDoc(uid, snap)
        val rollover = evaluateNobilityMonthlyCycle(parsed, now)
        if (rollover.outcome != NobilityCycleOutcome.UNCHANGED || parsed.cycleEndsAtMs <= 0L) {
            saveNobilityDoc(uid, rollover.updatedState)
            syncMirroredNobilityRank(uid, rollover.updatedState.rankIndex)
        }
        return rollover.updatedState
    }

    /**
     * Records diamond gift EXP (1 Diamond = 1 Nobility EXP), runs 30-day cycle rollover check,
     * promotes rank if thresholds are crossed, and mirrors nobilityRank onto profile + userIds.
     * Returns pair of (updatedState, promotedFromIndexOrNull).
     */
    suspend fun recordGiftExp(
        uid: String,
        diamondsSent: Long,
        userNumericId: String,
        username: String
    ): Pair<NobilityStateRecord, Int?> {
        if (diamondsSent <= 0L || uid.isBlank()) {
            return getOrInitMyNobility(uid) to null
        }
        val now = System.currentTimeMillis()
        val current = getOrInitMyNobility(uid)
        val rolled = evaluateNobilityMonthlyCycle(current, now).updatedState

        val newTotal = (rolled.totalExp + diamondsSent).coerceAtMost(10_000_000_000L)
        val newMonthly = (rolled.monthlyExp + diamondsSent).coerceAtMost(10_000_000_000L)
        val thresholdRank = nobilityRankIndexForTotalExp(newTotal)
        val prevRank = rolled.rankIndex
        val newRank = maxOf(prevRank, thresholdRank).coerceIn(0, 10)
        val spec = nobilityRankForIndex(newRank)
        val isNowProtected = newRank > 0 && spec != null && newMonthly >= spec.monthlySafeExp

        val updated = rolled.copy(
            rankIndex = newRank,
            rankName = nobilityRankNameForIndex(newRank),
            totalExp = newTotal,
            monthlyExp = newMonthly,
            cycleStartAtMs = if (prevRank == 0 && newRank > 0) now else rolled.cycleStartAtMs,
            cycleEndsAtMs = if (prevRank == 0 && newRank > 0) now + NOBILITY_CYCLE_DURATION_MS else rolled.cycleEndsAtMs,
            protectedBadge = if (isNowProtected) true else rolled.protectedBadge,
            updatedAtMs = now
        )
        saveNobilityDoc(uid, updated)
        if (newRank != prevRank) {
            syncMirroredNobilityRank(uid, newRank, userNumericId)
            broadcastNobilityAscension(
                senderUid = uid,
                username = username,
                numericId = userNumericId,
                rankIndex = newRank
            )
            return updated to prevRank
        }
        return updated to null
    }

    suspend fun saveNobilityDoc(uid: String, state: NobilityStateRecord): Result<Unit> = runCatching {
        val payload = hashMapOf<String, Any>(
            "userId" to uid,
            "rankIndex" to state.rankIndex.coerceIn(0, 10),
            "rankName" to nobilityRankNameForIndex(state.rankIndex.coerceIn(0, 10)),
            "totalExp" to state.totalExp.coerceAtLeast(0L),
            "monthlyExp" to state.monthlyExp.coerceAtLeast(0L),
            "cycleStartAtMs" to state.cycleStartAtMs.coerceAtLeast(0L),
            "cycleEndsAtMs" to state.cycleEndsAtMs.coerceAtLeast(0L),
            "protectedBadge" to state.protectedBadge,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        nobilityDoc(uid).set(payload, SetOptions.merge()).await()
        Unit
    }.onFailure { err ->
        if (err is CancellationException) throw err
        FirestoreErrorHandler.handleFirestoreError(err, OperationType.WRITE, "users/$uid/nobility/current")
    }

    private suspend fun syncMirroredNobilityRank(
        uid: String,
        rankIndex: Int,
        knownNumericId: String = ""
    ) {
        val clamped = rankIndex.coerceIn(0, 10)
        runCatching {
            firestore.collection("users").document(uid)
                .update(
                    mapOf(
                        "nobilityRank" to clamped,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
        }
        val numId = knownNumericId.ifBlank {
            runCatching {
                firestore.collection("users").document(uid).get().await().getString("numericId").orEmpty()
            }.getOrDefault("")
        }
        if (numId.matches(Regex("^[1-9][0-9]{6}$"))) {
            runCatching {
                firestore.collection("userIds").document(numId)
                    .update(
                        mapOf(
                            "nobilityRank" to clamped,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
            }
        }
    }

    suspend fun broadcastNobilityAscension(
        senderUid: String,
        username: String,
        numericId: String,
        rankIndex: Int
    ): Result<Unit> = runCatching {
        val clamped = rankIndex.coerceIn(1, 10)
        val rankName = nobilityRankNameForIndex(clamped)
        val safeName = username.trim().ifBlank { "Player" }.take(32)
        val annId = "nobel_${System.currentTimeMillis()}_${UUID.randomUUID().toString().replace("-", "").take(6)}"
        val payload = hashMapOf<String, Any>(
            "type" to "nobilityAscension",
            "senderUid" to senderUid,
            "username" to safeName,
            "numericId" to if (numericId.matches(Regex("^[1-9][0-9]{6}$"))) numericId else "",
            "rankIndex" to clamped,
            "rankName" to rankName,
            "message" to "$safeName has ascended to the Royal Nobility of $rankName!",
            "createdAt" to FieldValue.serverTimestamp()
        )
        firestore.collection("globalAnnouncements").document(annId).set(payload).await()
        Unit
    }.onFailure { err ->
        if (err is CancellationException) throw err
        FirestoreErrorHandler.handleFirestoreError(err, OperationType.CREATE, "globalAnnouncements")
    }

    suspend fun broadcastMegaWin(
        senderUid: String,
        username: String,
        numericId: String,
        formattedAmount: String,
        rankIndex: Int = 0
    ): Result<Unit> = runCatching {
        val safeName = username.trim().ifBlank { "Player" }.take(32)
        val clampedRank = rankIndex.coerceIn(0, 10)
        val annId = "megawin_${System.currentTimeMillis()}_${UUID.randomUUID().toString().replace("-", "").take(6)}"
        val payload = hashMapOf<String, Any>(
            "type" to "megaWin",
            "senderUid" to senderUid,
            "username" to safeName,
            "numericId" to if (numericId.matches(Regex("^[1-9][0-9]{6}$"))) numericId else "",
            "rankIndex" to clampedRank,
            "rankName" to if (clampedRank > 0) nobilityRankNameForIndex(clampedRank) else "Greedy Wheel",
            "message" to "MEGA WIN! $safeName won $formattedAmount Diamonds in Greedy Wheel!",
            "createdAt" to FieldValue.serverTimestamp()
        )
        firestore.collection("globalAnnouncements").document(annId).set(payload).await()
        Unit
    }.onFailure { err ->
        if (err is CancellationException) throw err
        FirestoreErrorHandler.handleFirestoreError(err, OperationType.CREATE, "globalAnnouncements")
    }

    /**
     * Super Admin tool: assign or revoke any user's Nobility rank (0..10) by 7-digit User ID,
     * Email, or Auth UID.
     */
    suspend fun directAdminAssignNobility(
        targetIdentifierRaw: String,
        newRankIndex: Int
    ): Result<Pair<String, Int>> = runCatching {
        val adminUid = auth.currentUser?.uid ?: error("Sign in required.")
        val target = targetIdentifierRaw.trim()
        require(target.isNotEmpty()) { "Enter a 7-digit User ID, Email, or Auth UID." }
        val clampedRank = newRankIndex.coerceIn(0, 10)

        var targetUid = ""
        var targetNumericId = ""
        var targetName = "Player"

        if (target.matches(Regex("^[1-9][0-9]{6}$"))) {
            val idxDoc = firestore.collection("userIds").document(target).get().await()
            if (idxDoc.exists()) {
                targetUid = idxDoc.getString("authUid").orEmpty()
                targetNumericId = target
                targetName = idxDoc.getString("nickname").orEmpty().ifBlank { "Player" }
            }
        }
        if (targetUid.isBlank() && target.contains("@")) {
            val q = firestore.collection("users")
                .whereEqualTo("email", target.lowercase(Locale.US))
                .limit(1)
                .get()
                .await()
            val doc = q.documents.firstOrNull()
            if (doc != null) {
                targetUid = doc.id
                targetNumericId = doc.getString("numericId").orEmpty()
                targetName = doc.getString("nickname").orEmpty().ifBlank { "Player" }
            }
        }
        if (targetUid.isBlank()) {
            val doc = firestore.collection("users").document(target).get().await()
            if (doc.exists()) {
                targetUid = doc.id
                targetNumericId = doc.getString("numericId").orEmpty()
                targetName = doc.getString("nickname").orEmpty().ifBlank { "Player" }
            }
        }
        require(targetUid.isNotBlank()) { "No user found matching '$target'." }

        val existingSnap = runCatching { nobilityDoc(targetUid).get().await() }.getOrNull()
        val now = System.currentTimeMillis()
        val existingState = if (existingSnap != null && existingSnap.exists()) {
            parseNobilityDoc(targetUid, existingSnap)
        } else {
            NobilityStateRecord(
                userId = targetUid,
                cycleStartAtMs = now,
                cycleEndsAtMs = now + NOBILITY_CYCLE_DURATION_MS
            )
        }
        val spec = nobilityRankForIndex(clampedRank)
        val updated = existingState.copy(
            rankIndex = clampedRank,
            rankName = nobilityRankNameForIndex(clampedRank),
            totalExp = maxOf(existingState.totalExp, spec?.unlockExp ?: 0L),
            cycleStartAtMs = now,
            cycleEndsAtMs = now + NOBILITY_CYCLE_DURATION_MS,
            protectedBadge = clampedRank > 0,
            updatedAtMs = now
        )
        saveNobilityDoc(targetUid, updated).getOrThrow()
        syncMirroredNobilityRank(targetUid, clampedRank, targetNumericId)

        if (clampedRank > 0) {
            broadcastNobilityAscension(
                senderUid = adminUid,
                username = targetName,
                numericId = targetNumericId,
                rankIndex = clampedRank
            )
        }
        targetName to clampedRank
    }.onFailure { err ->
        if (err is CancellationException) throw err
        FirestoreErrorHandler.handleFirestoreError(err, OperationType.UPDATE, "users/nobility/adminAssign")
    }

    private fun parseNobilityDoc(uid: String, snap: DocumentSnapshot): NobilityStateRecord {
        val data = snap.data ?: return NobilityStateRecord(userId = uid)
        val idx = ((data["rankIndex"] as? Number)?.toInt() ?: 0).coerceIn(0, 10)
        return NobilityStateRecord(
            userId = uid,
            rankIndex = idx,
            rankName = (data["rankName"] as? String)?.ifBlank { nobilityRankNameForIndex(idx) }
                ?: nobilityRankNameForIndex(idx),
            totalExp = ((data["totalExp"] as? Number)?.toLong() ?: 0L).coerceAtLeast(0L),
            monthlyExp = ((data["monthlyExp"] as? Number)?.toLong() ?: 0L).coerceAtLeast(0L),
            cycleStartAtMs = ((data["cycleStartAtMs"] as? Number)?.toLong() ?: 0L).coerceAtLeast(0L),
            cycleEndsAtMs = ((data["cycleEndsAtMs"] as? Number)?.toLong() ?: 0L).coerceAtLeast(0L),
            protectedBadge = (data["protectedBadge"] as? Boolean) ?: false,
            updatedAtMs = (data["updatedAt"] as? com.google.firebase.Timestamp)?.toDate()?.time ?: 0L
        )
    }
}
