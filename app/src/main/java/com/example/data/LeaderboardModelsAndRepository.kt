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
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

enum class LeaderboardScope(val label: String) {
    ROOM("This Room"),
    GLOBAL("Global")
}

enum class LeaderboardTimeframe(val label: String) {
    DAILY("Today"),
    WEEKLY("This Week")
}

@Keep
@IgnoreExtraProperties
data class LeaderboardEntry(
    val uid: String = "",
    val name: String = "",
    val numericId: String = "",
    val photoURL: String = "",
    val initials: String = "VM",
    val avatarStartHex: Long = 0xFF3B82F6L,
    val avatarEndHex: Long = 0xFF8B5CF6L,
    val svipLevel: Int = 0,
    val nobilityRank: String = "None",
    val equippedFrame: String = "",
    val totalDiamonds: Long = 0L
) {
    val nobilityRankIndex: Int
        get() = nobilityRankIndexFromName(nobilityRank)

    fun toUserProfile(rankLabel: String = ""): UserProfile {
        val ringColor = svipTierForLevel(svipLevel)?.glowColor
            ?: nobilityRankForIndex(nobilityRankIndex)?.glowColor
            ?: Color(0xFFF5C451)
        return UserProfile(
            id = uid,
            numericId = numericId,
            name = name.ifBlank { "Voice Member" },
            avatar = AvatarVisual(
                initials = initials.ifBlank { name.take(2).uppercase(Locale.US).ifBlank { "VM" } },
                gradientStart = Color(avatarStartHex),
                gradientEnd = Color(avatarEndHex),
                ringColor = ringColor,
                photoURL = photoURL
            ),
            roleBadge = rankLabel.ifBlank { if (svipLevel > 0) "SVIP $svipLevel" else "Gifter" },
            vipTag = if (svipLevel > 0) "SVIP $svipLevel" else if (nobilityRankIndex > 0) nobilityRank else "Live",
            isStar = svipLevel >= 5 || nobilityRankIndex >= 6,
            followersLabel = "Live",
            genderAge = "✦ Live",
            country = "India",
            isMember = true,
            bio = "${formatLeaderboardDiamonds(totalDiamonds)} Diamonds gifted",
            achievement = if (rankLabel.isNotBlank()) rankLabel else "Top Gifter",
            honor = 0,
            giftWealth = totalDiamonds.coerceAtMost(Int.MAX_VALUE.toLong()).toInt(),
            svipLevel = svipLevel.coerceIn(0, 10),
            nobilityRank = nobilityRankIndex,
            equippedFrame = equippedFrame
        )
    }
}

fun nobilityRankIndexFromName(raw: String): Int {
    val clean = raw.trim()
    if (clean.isEmpty() || clean.equals("None", ignoreCase = true)) return 0
    clean.toIntOrNull()?.let { return it.coerceIn(0, 10) }
    return OFFICIAL_NOBILITY_RANKS.firstOrNull { it.name.equals(clean, ignoreCase = true) }?.index ?: 0
}

fun formatLeaderboardDiamonds(value: Long): String {
    val safe = value.coerceAtLeast(0L)
    return when {
        safe >= 1_000_000_000L -> trimCompact(safe / 1_000_000_000.0, "B")
        safe >= 1_000_000L -> trimCompact(safe / 1_000_000.0, "M")
        safe >= 1_000L -> trimCompact(safe / 1_000.0, "K")
        else -> safe.toString()
    }
}

private fun trimCompact(num: Double, suffix: String): String {
    val rounded = if (num >= 100.0) {
        String.format(Locale.US, "%.0f", num)
    } else {
        String.format(Locale.US, "%.1f", num).removeSuffix(".0")
    }
    return "$rounded$suffix"
}

object LeaderboardDateKeys {
    fun currentDailyKey(nowMs: Long = System.currentTimeMillis()): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return fmt.format(Date(nowMs))
    }

    fun currentWeeklyKey(nowMs: Long = System.currentTimeMillis()): String {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"), Locale.US).apply {
            firstDayOfWeek = Calendar.MONDAY
            minimalDaysInFirstWeek = 4
            timeInMillis = nowMs
        }
        val week = cal.get(Calendar.WEEK_OF_YEAR)
        var year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH)
        if (month == Calendar.JANUARY && week >= 52) {
            year -= 1
        } else if (month == Calendar.DECEMBER && week == 1) {
            year += 1
        }
        return String.format(Locale.US, "%04d-W%02d", year, week)
    }
}

/**
 * Real-time Room & Global "Top Gifters" Leaderboard Repository backed by Firestore:
 * - /leaderboards/rooms/{roomId}/daily/{YYYY-MM-DD}/{uid}
 * - /leaderboards/rooms/{roomId}/weekly/{YYYY-Www}/{uid}
 * - /leaderboards/global/daily/{YYYY-MM-DD}/{uid}
 * - /leaderboards/global/weekly/{YYYY-Www}/{uid}
 */
class LeaderboardRepository(context: Context) {

    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(
        context.getString(R.string.firestore_database_id)
    )

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        check(!uid.isNullOrBlank()) { "Sign in required for leaderboard updates." }
        return uid
    }

    private fun DocumentSnapshot.toLeaderboardEntry(): LeaderboardEntry? {
        val data = data ?: return null
        val uid = (data["uid"] as? String).orEmpty().ifBlank { id }
        if (uid.isBlank()) return null
        val nobRaw = data["nobilityRank"]
        val nobilityName = when (nobRaw) {
            is String -> nobRaw.ifBlank { "None" }
            is Number -> nobilityRankNameForIndex(nobRaw.toInt().coerceIn(0, 10))
            else -> "None"
        }
        return LeaderboardEntry(
            uid = uid,
            name = (data["name"] as? String).orEmpty().ifBlank { "Voice Member" },
            numericId = (data["numericId"] as? String).orEmpty(),
            photoURL = (data["photoURL"] as? String).orEmpty(),
            initials = (data["initials"] as? String).orEmpty().ifBlank { "VM" },
            avatarStartHex = (data["avatarStartHex"] as? Number)?.toLong() ?: 0xFF3B82F6L,
            avatarEndHex = (data["avatarEndHex"] as? Number)?.toLong() ?: 0xFF8B5CF6L,
            svipLevel = (data["svipLevel"] as? Number)?.toInt()?.coerceIn(0, 10) ?: 0,
            nobilityRank = nobilityName,
            equippedFrame = (data["equippedFrame"] as? String).orEmpty(),
            totalDiamonds = (data["totalDiamonds"] as? Number)?.toLong()?.coerceAtLeast(0L) ?: 0L
        )
    }

    private fun observeTopCollection(
        path: String,
        collectionRef: com.google.firebase.firestore.CollectionReference,
        limit: Long
    ): Flow<List<LeaderboardEntry>> {
        return collectionRef
            .orderBy("totalDiamonds", Query.Direction.DESCENDING)
            .limit(limit)
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { it.toLeaderboardEntry() }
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

    fun observeRoomDailyTop(
        roomId: String,
        dateKey: String = LeaderboardDateKeys.currentDailyKey(),
        limit: Long = 50L
    ): Flow<List<LeaderboardEntry>> {
        val path = "leaderboards/rooms/$roomId/daily/$dateKey"
        val ref = firestore.collection("leaderboards")
            .document("rooms")
            .collection(roomId)
            .document("daily")
            .collection(dateKey)
        return observeTopCollection(path, ref, limit)
    }

    fun observeRoomWeeklyTop(
        roomId: String,
        weekKey: String = LeaderboardDateKeys.currentWeeklyKey(),
        limit: Long = 50L
    ): Flow<List<LeaderboardEntry>> {
        val path = "leaderboards/rooms/$roomId/weekly/$weekKey"
        val ref = firestore.collection("leaderboards")
            .document("rooms")
            .collection(roomId)
            .document("weekly")
            .collection(weekKey)
        return observeTopCollection(path, ref, limit)
    }

    fun observeGlobalDailyTop(
        dateKey: String = LeaderboardDateKeys.currentDailyKey(),
        limit: Long = 50L
    ): Flow<List<LeaderboardEntry>> {
        val path = "leaderboards/global/all/daily/$dateKey"
        val ref = firestore.collection("leaderboards")
            .document("global")
            .collection("all")
            .document("daily")
            .collection(dateKey)
        return observeTopCollection(path, ref, limit)
    }

    fun observeGlobalWeeklyTop(
        weekKey: String = LeaderboardDateKeys.currentWeeklyKey(),
        limit: Long = 50L
    ): Flow<List<LeaderboardEntry>> {
        val path = "leaderboards/global/all/weekly/$weekKey"
        val ref = firestore.collection("leaderboards")
            .document("global")
            .collection("all")
            .document("weekly")
            .collection(weekKey)
        return observeTopCollection(path, ref, limit)
    }

    /**
     * Atomically increments the sender's gift contribution score across all 4 leaderboard paths
     * in a single Firestore WriteBatch using FieldValue.increment(diamondValue).
     */
    suspend fun recordGiftContribution(
        roomId: String,
        profile: LiveUserProfileRecord,
        diamondValue: Long,
        nobilityRankIndex: Int = profile.nobilityRank
    ): Result<Unit> {
        if (diamondValue <= 0L || roomId.isBlank()) return Result.success(Unit)
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val dateKey = LeaderboardDateKeys.currentDailyKey()
        val weekKey = LeaderboardDateKeys.currentWeeklyKey()
        val safeNumericId = if (Regex("^[1-9][0-9]{6}$").matches(profile.numericId)) profile.numericId else ""
        val payload = hashMapOf<String, Any>(
            "uid" to uid,
            "name" to com.example.ui.components.clampUnicodeCodePoints(profile.nickname.trim(), 40).ifBlank { "Voice Member" },
            "numericId" to safeNumericId,
            "photoURL" to profile.photoURL,
            "initials" to profile.initials.trim().take(3).ifBlank { "VM" },
            "avatarStartHex" to profile.avatarStartHex,
            "avatarEndHex" to profile.avatarEndHex,
            "svipLevel" to profile.svipLevel.coerceIn(0, 10),
            "nobilityRank" to nobilityRankNameForIndex(nobilityRankIndex.coerceIn(0, 10)),
            "equippedFrame" to profile.equippedFrame.take(40),
            "totalDiamonds" to FieldValue.increment(diamondValue),
            "updatedAt" to FieldValue.serverTimestamp()
        )

        return try {
            val batch = firestore.batch()
            val roomDailyRef = firestore.collection("leaderboards")
                .document("rooms").collection(roomId)
                .document("daily").collection(dateKey).document(uid)
            val roomWeeklyRef = firestore.collection("leaderboards")
                .document("rooms").collection(roomId)
                .document("weekly").collection(weekKey).document(uid)
            val globalDailyRef = firestore.collection("leaderboards")
                .document("global").collection("all")
                .document("daily").collection(dateKey).document(uid)
            val globalWeeklyRef = firestore.collection("leaderboards")
                .document("global").collection("all")
                .document("weekly").collection(weekKey).document(uid)

            batch.set(roomDailyRef, payload, SetOptions.merge())
            batch.set(roomWeeklyRef, payload, SetOptions.merge())
            batch.set(globalDailyRef, payload, SetOptions.merge())
            batch.set(globalWeeklyRef, payload, SetOptions.merge())
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(
                e,
                OperationType.WRITE,
                "leaderboards/rooms/$roomId/daily/$dateKey/$uid"
            )
            Result.failure(e)
        }
    }
}
