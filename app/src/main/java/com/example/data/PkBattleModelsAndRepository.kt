package com.example.data

import android.content.Context
import androidx.annotation.Keep
import com.example.firebase.FirestoreErrorHandler
import com.example.firebase.OperationType
import com.google.firebase.Firebase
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
import java.util.UUID

const val PK_DOUBLE_POINTS_WINDOW_MS = 60_000L

enum class PkBattleMode(val id: String, val label: String, val subtitle: String) {
    INTRA_ROOM(
        id = "INTRA_ROOM",
        label = "Team PK (6v6)",
        subtitle = "Left 6 seats (Crimson) vs Right 6 seats (Gold)"
    ),
    FAMILY_VS_FAMILY(
        id = "FAMILY_VS_FAMILY",
        label = "Family vs Family",
        subtitle = "Clash scores between two Royal Families / Rooms"
    );

    companion object {
        fun fromId(raw: String?): PkBattleMode =
            if (raw.equals("FAMILY_VS_FAMILY", ignoreCase = true)) FAMILY_VS_FAMILY else INTRA_ROOM
    }
}

enum class PkTeam(val id: String, val label: String) {
    CRIMSON("CRIMSON", "Crimson Team"),
    GOLD("GOLD", "Imperial Gold"),
    DRAW("DRAW", "Draw");

    companion object {
        fun fromId(raw: String?): PkTeam = when {
            raw.equals("CRIMSON", ignoreCase = true) -> CRIMSON
            raw.equals("GOLD", ignoreCase = true) -> GOLD
            else -> DRAW
        }
    }
}

/**
 * Seats 1,2,5,6,9,10 sit on columns 0..1 (LEFT 6 -> Crimson Team).
 * Seats 3,4,7,8,11,12 sit on columns 2..3 (RIGHT 6 -> Imperial Gold Team).
 */
fun pkTeamForSeatNumber(seatNumber: Int): PkTeam {
    if (seatNumber !in 1..12) return PkTeam.CRIMSON
    val colIndex = (seatNumber - 1) % 4
    return if (colIndex < 2) PkTeam.CRIMSON else PkTeam.GOLD
}

@Keep
@IgnoreExtraProperties
data class PkBattleRecord(
    val pkId: String = "",
    val roomId: String = "",
    val opponentRoomId: String = "",
    val hostUid: String = "",
    val mode: String = PkBattleMode.INTRA_ROOM.id,
    val status: String = "ACTIVE", // ACTIVE | ENDED
    val durationMinutes: Int = 5,
    val punishmentText: String = "Sing a song on mic",
    val startedAtMs: Long = 0L,
    val endsAtMs: Long = 0L,
    val crimsonScore: Long = 0L,
    val goldScore: Long = 0L,
    val crimsonLabel: String = "Crimson Team",
    val goldLabel: String = "Imperial Gold",
    val crimsonFamilyId: String = "",
    val goldFamilyId: String = "",
    val mvpUid: String = "",
    val mvpName: String = "",
    val mvpNumericId: String = "",
    val mvpDiamonds: Long = 0L,
    val mvpTeam: String = "",
    val mvpPhotoURL: String = "",
    val mvpInitials: String = "",
    val mvpAvatarStartHex: Long = 0xFF3B82F6L,
    val mvpAvatarEndHex: Long = 0xFF8B5CF6L,
    val winnerTeam: String = "",
    val gloryAwarded: Boolean = false,
    val lastGiftAtMs: Long = 0L,
    val lastGiftTeam: String = "",
    val lastGiftAmount: Long = 0L
) {
    val modeEnum: PkBattleMode get() = PkBattleMode.fromId(mode)
    val isEnded: Boolean get() = status.equals("ENDED", ignoreCase = true)

    fun isActive(nowMs: Long): Boolean = !isEnded && nowMs < endsAtMs
    fun remainingSeconds(nowMs: Long): Long = ((endsAtMs - nowMs).coerceAtLeast(0L) + 999L) / 1000L
    fun isDoublePoints(nowMs: Long): Boolean = isActive(nowMs) && (endsAtMs - nowMs) in 1L..PK_DOUBLE_POINTS_WINDOW_MS

    fun crimsonShare(): Float {
        val total = crimsonScore + goldScore
        if (total <= 0L) return 0.5f
        return (crimsonScore.toFloat() / total.toFloat()).coerceIn(0.08f, 0.92f)
    }

    fun computedWinnerTeam(): PkTeam = when {
        crimsonScore > goldScore -> PkTeam.CRIMSON
        goldScore > crimsonScore -> PkTeam.GOLD
        else -> PkTeam.DRAW
    }
}

fun formatPkCountdown(remainingSeconds: Long): String {
    val safe = remainingSeconds.coerceAtLeast(0L)
    val m = safe / 60L
    val s = safe % 60L
    return String.format(java.util.Locale.US, "%02d:%02d", m, s)
}

class PkBattleRepository(context: Context) {
    @Suppress("unused")
    private val appContext: Context = context.applicationContext
    private val auth: FirebaseAuth get() = Firebase.auth
    private val firestore: FirebaseFirestore get() = Firebase.firestore

    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Please sign in first.")

    fun observeActivePkForRoom(roomId: String): Flow<PkBattleRecord?> {
        val path = "pkBattles"
        return firestore.collection("pkBattles")
            .orderBy("startedAtMs", Query.Direction.DESCENDING)
            .limit(20)
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { parsePk(it) }
                    .firstOrNull { it.roomId == roomId || (it.opponentRoomId.isNotBlank() && it.opponentRoomId == roomId) }
            }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<com.google.firebase.firestore.FirebaseFirestoreException>()
                    .firstOrNull()
                if (error is CancellationException && fsError == null) throw error
                FirestoreErrorHandler.handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                emit(null)
            }
    }

    suspend fun startPkBattle(
        roomId: String,
        mode: PkBattleMode,
        durationMinutes: Int,
        punishmentRaw: String,
        crimsonLabel: String,
        goldLabel: String,
        crimsonFamilyId: String = "",
        goldFamilyId: String = "",
        opponentRoomId: String = ""
    ): Result<PkBattleRecord> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val safeDuration = durationMinutes.coerceIn(5, 15)
        val nowMs = System.currentTimeMillis()
        val endsAtMs = nowMs + safeDuration * 60_000L
        val pkId = "pk_${nowMs}_${UUID.randomUUID().toString().take(6)}"
        val cleanPunishment = punishmentRaw.trim().take(80).ifBlank { "Sing a song on mic" }
        val cleanCrimsonLabel = crimsonLabel.trim().take(24).ifBlank { "Crimson Team" }
        val cleanGoldLabel = goldLabel.trim().take(24).ifBlank { "Imperial Gold" }

        val record = PkBattleRecord(
            pkId = pkId,
            roomId = roomId,
            opponentRoomId = opponentRoomId.trim().take(64),
            hostUid = uid,
            mode = mode.id,
            status = "ACTIVE",
            durationMinutes = safeDuration,
            punishmentText = cleanPunishment,
            startedAtMs = nowMs,
            endsAtMs = endsAtMs,
            crimsonScore = 0L,
            goldScore = 0L,
            crimsonLabel = cleanCrimsonLabel,
            goldLabel = cleanGoldLabel,
            crimsonFamilyId = crimsonFamilyId.trim().take(64),
            goldFamilyId = goldFamilyId.trim().take(64)
        )

        return try {
            firestore.collection("pkBattles").document(pkId).set(
                mapOf(
                    "pkId" to pkId,
                    "roomId" to roomId,
                    "opponentRoomId" to record.opponentRoomId,
                    "hostUid" to uid,
                    "mode" to record.mode,
                    "status" to "ACTIVE",
                    "durationMinutes" to safeDuration,
                    "punishmentText" to cleanPunishment,
                    "startedAtMs" to nowMs,
                    "endsAtMs" to endsAtMs,
                    "crimsonScore" to 0L,
                    "goldScore" to 0L,
                    "crimsonLabel" to cleanCrimsonLabel,
                    "goldLabel" to cleanGoldLabel,
                    "crimsonFamilyId" to record.crimsonFamilyId,
                    "goldFamilyId" to record.goldFamilyId,
                    "mvpUid" to "",
                    "mvpName" to "",
                    "mvpNumericId" to "",
                    "mvpDiamonds" to 0L,
                    "mvpTeam" to "",
                    "mvpPhotoURL" to "",
                    "mvpInitials" to "",
                    "mvpAvatarStartHex" to 0xFF3B82F6L,
                    "mvpAvatarEndHex" to 0xFF8B5CF6L,
                    "winnerTeam" to "",
                    "gloryAwarded" to false,
                    "lastGiftAtMs" to 0L,
                    "lastGiftTeam" to "",
                    "lastGiftAmount" to 0L,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(record)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.CREATE, "pkBattles/$pkId")
            Result.failure(e)
        }
    }

    suspend fun recordPkGiftContribution(
        battle: PkBattleRecord,
        senderProfile: LiveUserProfileRecord,
        team: PkTeam,
        diamondValue: Long,
        nowMs: Long = System.currentTimeMillis()
    ): Pair<Long, Boolean>? {
        if (!battle.isActive(nowMs) || diamondValue <= 0L) return null
        val uid = runCatching { requireUserId() }.getOrElse { return null }
        val isDouble = battle.isDoublePoints(nowMs)
        val effectivePoints = if (isDouble) diamondValue * 2L else diamondValue
        val resolvedTeam = if (team == PkTeam.GOLD) PkTeam.GOLD else PkTeam.CRIMSON

        val pkRef = firestore.collection("pkBattles").document(battle.pkId)
        val contribRef = pkRef.collection("contributors").document(uid)

        return try {
            firestore.runTransaction { tx ->
                val pkSnap = tx.get(pkRef)
                if (!pkSnap.exists()) return@runTransaction null
                val status = pkSnap.getString("status").orEmpty()
                val endsAt = pkSnap.getLong("endsAtMs") ?: 0L
                if (status != "ACTIVE" || nowMs >= endsAt) return@runTransaction null

                val contribSnap = tx.get(contribRef)
                val prevUserTotal = contribSnap.getLong("points") ?: 0L
                val newUserTotal = prevUserTotal + effectivePoints
                val currentMvpDiamonds = pkSnap.getLong("mvpDiamonds") ?: 0L

                val pkUpdates = mutableMapOf<String, Any>(
                    "lastGiftAtMs" to nowMs,
                    "lastGiftTeam" to resolvedTeam.id,
                    "lastGiftAmount" to effectivePoints,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (resolvedTeam == PkTeam.CRIMSON) {
                    pkUpdates["crimsonScore"] = (pkSnap.getLong("crimsonScore") ?: 0L) + effectivePoints
                } else {
                    pkUpdates["goldScore"] = (pkSnap.getLong("goldScore") ?: 0L) + effectivePoints
                }
                if (newUserTotal >= currentMvpDiamonds) {
                    pkUpdates["mvpUid"] = uid
                    pkUpdates["mvpName"] = com.example.ui.components.clampUnicodeCodePoints(senderProfile.nickname.trim(), 40).ifBlank { "Member" }
                    pkUpdates["mvpNumericId"] = senderProfile.numericId.take(16)
                    pkUpdates["mvpDiamonds"] = newUserTotal
                    pkUpdates["mvpTeam"] = resolvedTeam.id
                    pkUpdates["mvpPhotoURL"] = senderProfile.photoURL
                    pkUpdates["mvpInitials"] = senderProfile.initials.take(3).ifBlank { "VM" }
                    pkUpdates["mvpAvatarStartHex"] = senderProfile.avatarStartHex
                    pkUpdates["mvpAvatarEndHex"] = senderProfile.avatarEndHex
                }
                tx.update(pkRef, pkUpdates)
                tx.set(
                    contribRef,
                    mapOf(
                        "uid" to uid,
                        "name" to com.example.ui.components.clampUnicodeCodePoints(senderProfile.nickname.trim(), 40).ifBlank { "Member" },
                        "team" to resolvedTeam.id,
                        "points" to newUserTotal,
                        "updatedAt" to FieldValue.serverTimestamp()
                    ),
                    SetOptions.merge()
                )
                effectivePoints to isDouble
            }.await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.UPDATE, "pkBattles/${battle.pkId}")
            null
        }
    }

    suspend fun finalizePkBattle(battle: PkBattleRecord): Result<PkBattleRecord> {
        runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val pkRef = firestore.collection("pkBattles").document(battle.pkId)
        return try {
            val result = firestore.runTransaction { tx ->
                val snap = tx.get(pkRef)
                if (!snap.exists()) return@runTransaction null
                val parsed = parsePk(snap) ?: return@runTransaction null
                if (parsed.isEnded && parsed.gloryAwarded) return@runTransaction parsed

                val winner = parsed.computedWinnerTeam()
                tx.update(
                    pkRef,
                    mapOf(
                        "status" to "ENDED",
                        "winnerTeam" to winner.id,
                        "gloryAwarded" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                parsed.copy(status = "ENDED", winnerTeam = winner.id, gloryAwarded = true)
            }.await()
            if (result != null) Result.success(result) else Result.failure(IllegalStateException("PK battle not found"))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.UPDATE, "pkBattles/${battle.pkId}")
            Result.failure(e)
        }
    }

    private fun parsePk(snap: DocumentSnapshot): PkBattleRecord? {
        val data = snap.data ?: return null
        return PkBattleRecord(
            pkId = (data["pkId"] as? String).orEmpty().ifBlank { snap.id },
            roomId = (data["roomId"] as? String).orEmpty(),
            opponentRoomId = (data["opponentRoomId"] as? String).orEmpty(),
            hostUid = (data["hostUid"] as? String).orEmpty(),
            mode = (data["mode"] as? String).orEmpty().ifBlank { PkBattleMode.INTRA_ROOM.id },
            status = (data["status"] as? String).orEmpty().ifBlank { "ACTIVE" },
            durationMinutes = (data["durationMinutes"] as? Number)?.toInt()?.coerceIn(5, 15) ?: 5,
            punishmentText = (data["punishmentText"] as? String).orEmpty(),
            startedAtMs = (data["startedAtMs"] as? Number)?.toLong() ?: 0L,
            endsAtMs = (data["endsAtMs"] as? Number)?.toLong() ?: 0L,
            crimsonScore = (data["crimsonScore"] as? Number)?.toLong()?.coerceAtLeast(0L) ?: 0L,
            goldScore = (data["goldScore"] as? Number)?.toLong()?.coerceAtLeast(0L) ?: 0L,
            crimsonLabel = (data["crimsonLabel"] as? String).orEmpty().ifBlank { "Crimson Team" },
            goldLabel = (data["goldLabel"] as? String).orEmpty().ifBlank { "Imperial Gold" },
            crimsonFamilyId = (data["crimsonFamilyId"] as? String).orEmpty(),
            goldFamilyId = (data["goldFamilyId"] as? String).orEmpty(),
            mvpUid = (data["mvpUid"] as? String).orEmpty(),
            mvpName = (data["mvpName"] as? String).orEmpty(),
            mvpNumericId = (data["mvpNumericId"] as? String).orEmpty(),
            mvpDiamonds = (data["mvpDiamonds"] as? Number)?.toLong()?.coerceAtLeast(0L) ?: 0L,
            mvpTeam = (data["mvpTeam"] as? String).orEmpty(),
            mvpPhotoURL = (data["mvpPhotoURL"] as? String).orEmpty(),
            mvpInitials = (data["mvpInitials"] as? String).orEmpty(),
            mvpAvatarStartHex = (data["mvpAvatarStartHex"] as? Number)?.toLong() ?: 0xFF3B82F6L,
            mvpAvatarEndHex = (data["mvpAvatarEndHex"] as? Number)?.toLong() ?: 0xFF8B5CF6L,
            winnerTeam = (data["winnerTeam"] as? String).orEmpty(),
            gloryAwarded = (data["gloryAwarded"] as? Boolean) ?: false,
            lastGiftAtMs = (data["lastGiftAtMs"] as? Number)?.toLong() ?: 0L,
            lastGiftTeam = (data["lastGiftTeam"] as? String).orEmpty(),
            lastGiftAmount = (data["lastGiftAmount"] as? Number)?.toLong() ?: 0L
        )
    }
}
