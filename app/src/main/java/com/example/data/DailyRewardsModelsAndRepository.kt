package com.example.data

import android.content.Context
import androidx.annotation.Keep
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
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

const val GOLDEN_LAUREL_FRAME_ID: String = "golden_laurel"
const val TRIAL_DURATION_3_DAYS_MS: Long = 3L * 24L * 60L * 60L * 1000L

const val TASK_ID_STAY_ROOM_10M: String = "stay_10m"
const val TASK_ID_SEND_GIFT: String = "send_gift"
const val TASK_ID_PLAY_DELICIOUS: String = "play_delicious"
const val TASK_ID_FOLLOW_OR_DM: String = "follow_or_dm"

data class DailyCheckInRewardSpec(
    val day: Int,
    val baseDiamonds: Long,
    val bonusLabel: String? = null,
    val grantsGoldenLaurelTrial: Boolean = false
)

val OFFICIAL_7DAY_CHECKIN_REWARDS: List<DailyCheckInRewardSpec> = listOf(
    DailyCheckInRewardSpec(day = 1, baseDiamonds = 500L),
    DailyCheckInRewardSpec(day = 2, baseDiamonds = 1_000L),
    DailyCheckInRewardSpec(day = 3, baseDiamonds = 2_000L),
    DailyCheckInRewardSpec(day = 4, baseDiamonds = 3_500L),
    DailyCheckInRewardSpec(day = 5, baseDiamonds = 5_000L),
    DailyCheckInRewardSpec(day = 6, baseDiamonds = 8_000L),
    DailyCheckInRewardSpec(
        day = 7,
        baseDiamonds = 20_000L,
        bonusLabel = "3-Day Golden Laurel",
        grantsGoldenLaurelTrial = true
    )
)

data class DailyTaskSpec(
    val id: String,
    val title: String,
    val subtitle: String,
    val targetCount: Int,
    val baseDiamonds: Long,
    val emoji: String
)

val OFFICIAL_DAILY_VIP_TASKS: List<DailyTaskSpec> = listOf(
    DailyTaskSpec(
        id = TASK_ID_STAY_ROOM_10M,
        title = "Stay in any Voice Room",
        subtitle = "Spend 10 active minutes inside any room",
        targetCount = 10,
        baseDiamonds = 1_500L,
        emoji = "🎙️"
    ),
    DailyTaskSpec(
        id = TASK_ID_SEND_GIFT,
        title = "Send 1 Diamond Gift",
        subtitle = "Gift any user inside a Voice Room",
        targetCount = 1,
        baseDiamonds = 1_000L,
        emoji = "🎁"
    ),
    DailyTaskSpec(
        id = TASK_ID_PLAY_DELICIOUS,
        title = "Play 1 Round of Delicious",
        subtitle = "Place any bet in the Delicious wheel game",
        targetCount = 1,
        baseDiamonds = 1_000L,
        emoji = "🍕"
    ),
    DailyTaskSpec(
        id = TASK_ID_FOLLOW_OR_DM,
        title = "Follow or Message Request",
        subtitle = "Follow 1 user or send a DM request",
        targetCount = 1,
        baseDiamonds = 500L,
        emoji = "💌"
    )
)

fun currentCalendarDateKey(nowMs: Long = System.currentTimeMillis()): String {
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    sdf.timeZone = TimeZone.getDefault()
    return sdf.format(Date(nowMs))
}

fun previousCalendarDateKey(nowMs: Long = System.currentTimeMillis()): String {
    val cal = Calendar.getInstance(TimeZone.getDefault())
    cal.timeInMillis = nowMs
    cal.add(Calendar.DAY_OF_YEAR, -1)
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    sdf.timeZone = TimeZone.getDefault()
    return sdf.format(cal.time)
}

fun formatRewardDiamonds(amount: Long): String =
    java.text.NumberFormat.getIntegerInstance(Locale.US).format(amount.coerceAtLeast(0L))

@Keep
@IgnoreExtraProperties
data class DailyCheckInState(
    val streakDay: Int = 0,          // Last claimed streak day (0 if never claimed)
    val lastClaimDate: String = "",  // YYYY-MM-DD
    val totalClaims: Int = 0,
    val isLoaded: Boolean = false
) {
    fun hasClaimedToday(todayKey: String = currentCalendarDateKey()): Boolean =
        lastClaimDate == todayKey && streakDay in 1..7

    /**
     * Returns the streak day (1..7) that will be claimed today if not yet claimed,
     * or the day already claimed today if already claimed.
     * Automatically resets to Day 1 if the user missed a calendar day.
     */
    fun activeStreakDay(
        todayKey: String = currentCalendarDateKey(),
        yesterdayKey: String = previousCalendarDateKey()
    ): Int {
        if (lastClaimDate == todayKey && streakDay in 1..7) return streakDay
        if (lastClaimDate == yesterdayKey && streakDay in 1..6) return streakDay + 1
        return 1
    }

    /**
     * True if a given grid day card (1..7) is already completed/claimed in the current cycle.
     */
    fun isDayClaimedInCycle(
        day: Int,
        todayKey: String = currentCalendarDateKey(),
        yesterdayKey: String = previousCalendarDateKey()
    ): Boolean {
        if (lastClaimDate == todayKey && streakDay in 1..7) return day <= streakDay
        if (lastClaimDate == yesterdayKey && streakDay in 1..6) return day <= streakDay
        return false
    }
}

@Keep
@IgnoreExtraProperties
data class DailyTasksState(
    val dateKey: String = currentCalendarDateKey(),
    val roomMinutes: Int = 0,
    val giftCount: Int = 0,
    val deliciousRounds: Int = 0,
    val socialActions: Int = 0,
    val claimedTaskIds: List<String> = emptyList(),
    val isLoaded: Boolean = false
) {
    fun progressFor(taskId: String): Int = when (taskId) {
        TASK_ID_STAY_ROOM_10M -> roomMinutes.coerceAtLeast(0)
        TASK_ID_SEND_GIFT -> giftCount.coerceAtLeast(0)
        TASK_ID_PLAY_DELICIOUS -> deliciousRounds.coerceAtLeast(0)
        TASK_ID_FOLLOW_OR_DM -> socialActions.coerceAtLeast(0)
        else -> 0
    }

    fun isTaskComplete(spec: DailyTaskSpec): Boolean = progressFor(spec.id) >= spec.targetCount

    fun isTaskClaimed(taskId: String): Boolean = taskId in claimedTaskIds

    fun isTaskReadyToClaim(spec: DailyTaskSpec): Boolean =
        isTaskComplete(spec) && !isTaskClaimed(spec.id)

    fun readyToClaimCount(): Int = OFFICIAL_DAILY_VIP_TASKS.count { isTaskReadyToClaim(it) }
}

data class DailyCheckInClaimResult(
    val newDiamonds: Int,
    val claimedDay: Int,
    val creditedDiamonds: Long,
    val updatedState: DailyCheckInState,
    val updatedFrameInventory: UserFrameInventory?,
    val autoEquippedFrameId: String?
)

data class DailyTaskClaimResult(
    val newDiamonds: Int,
    val taskId: String,
    val creditedDiamonds: Long,
    val updatedTasks: DailyTasksState
)

/**
 * Firestore repository for 7-Day Daily Check-in Streak & Daily VIP Tasks:
 * - Check-in state: /users/{uid}/dailyCheckIn/state
 * - Daily tasks:    /users/{uid}/dailyTasks/{YYYY-MM-DD}
 */
class DailyRewardsRepository(context: Context) {

    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(
        context.getString(R.string.firestore_database_id)
    )

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        check(!uid.isNullOrBlank()) { "Sign in required for Daily Rewards." }
        return uid
    }

    fun observeDailyCheckIn(uid: String): Flow<DailyCheckInState> {
        val path = "users/$uid/dailyCheckIn/state"
        return firestore.collection("users").document(uid)
            .collection("dailyCheckIn").document("state")
            .snapshots()
            .map { snap ->
                val data = snap.data ?: return@map DailyCheckInState(isLoaded = true)
                DailyCheckInState(
                    streakDay = (data["streakDay"] as? Number)?.toInt()?.coerceIn(0, 7) ?: 0,
                    lastClaimDate = (data["lastClaimDate"] as? String).orEmpty(),
                    totalClaims = (data["totalClaims"] as? Number)?.toInt()?.coerceAtLeast(0) ?: 0,
                    isLoaded = true
                )
            }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<com.google.firebase.firestore.FirebaseFirestoreException>()
                    .firstOrNull()
                if (error is CancellationException && fsError == null) throw error
                FirestoreErrorHandler.handleFirestoreError(fsError ?: error, OperationType.GET, path)
                emit(DailyCheckInState(isLoaded = true))
            }
    }

    fun observeDailyTasks(uid: String, dateKey: String): Flow<DailyTasksState> {
        val path = "users/$uid/dailyTasks/$dateKey"
        return firestore.collection("users").document(uid)
            .collection("dailyTasks").document(dateKey)
            .snapshots()
            .map { snap ->
                val data = snap.data ?: return@map DailyTasksState(dateKey = dateKey, isLoaded = true)
                val claimed = (data["claimedTaskIds"] as? List<*>)
                    ?.mapNotNull { it as? String }
                    ?.distinct()
                    ?: emptyList()
                DailyTasksState(
                    dateKey = (data["dateKey"] as? String).orEmpty().ifBlank { dateKey },
                    roomMinutes = (data["roomMinutes"] as? Number)?.toInt()?.coerceAtLeast(0) ?: 0,
                    giftCount = (data["giftCount"] as? Number)?.toInt()?.coerceAtLeast(0) ?: 0,
                    deliciousRounds = (data["deliciousRounds"] as? Number)?.toInt()?.coerceAtLeast(0) ?: 0,
                    socialActions = (data["socialActions"] as? Number)?.toInt()?.coerceAtLeast(0) ?: 0,
                    claimedTaskIds = claimed,
                    isLoaded = true
                )
            }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<com.google.firebase.firestore.FirebaseFirestoreException>()
                    .firstOrNull()
                if (error is CancellationException && fsError == null) throw error
                FirestoreErrorHandler.handleFirestoreError(fsError ?: error, OperationType.GET, path)
                emit(DailyTasksState(dateKey = dateKey, isLoaded = true))
            }
    }

    suspend fun claimDailyCheckIn(
        currentState: DailyCheckInState,
        currentDiamonds: Int,
        svipLevel: Int,
        currentFrameInventory: UserFrameInventory,
        currentEquippedFrame: String
    ): Result<DailyCheckInClaimResult> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val todayKey = currentCalendarDateKey()
        val yesterdayKey = previousCalendarDateKey()

        if (currentState.hasClaimedToday(todayKey)) {
            return Result.failure(IllegalStateException("Today's check-in reward is already claimed."))
        }

        val targetDay = currentState.activeStreakDay(todayKey, yesterdayKey)
        val spec = OFFICIAL_7DAY_CHECKIN_REWARDS.firstOrNull { it.day == targetDay }
            ?: OFFICIAL_7DAY_CHECKIN_REWARDS.first()
        val multiplier = if (svipLevel in 1..10) 2L else 1L
        val credited = spec.baseDiamonds * multiplier
        val newBalance = (currentDiamonds.toLong() + credited).coerceAtMost(1_000_000_000L).toInt()
        val nextTotalClaims = (currentState.totalClaims + 1).coerceAtMost(100_000)

        val checkInRef = firestore.collection("users").document(uid)
            .collection("dailyCheckIn").document("state")
        val userRef = firestore.collection("users").document(uid)

        var updatedFrameInv: UserFrameInventory? = null
        var autoEquippedFrame: String? = null

        return try {
            val batch = firestore.batch()
            batch.set(
                checkInRef,
                mapOf(
                    "userId" to uid,
                    "streakDay" to targetDay,
                    "lastClaimDate" to todayKey,
                    "totalClaims" to nextTotalClaims,
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                SetOptions.merge()
            )

            val userUpdates = mutableMapOf<String, Any>(
                "diamonds" to newBalance,
                "updatedAt" to FieldValue.serverTimestamp()
            )

            if (spec.grantsGoldenLaurelTrial) {
                val nowMs = System.currentTimeMillis()
                val prevExpiry = currentFrameInventory.frameExpiriesMs[GOLDEN_LAUREL_FRAME_ID] ?: -1L
                val isAlreadyPermanent = prevExpiry == 0L && GOLDEN_LAUREL_FRAME_ID in currentFrameInventory.ownedFrameIds
                val newExpiry = when {
                    isAlreadyPermanent -> 0L
                    prevExpiry > nowMs -> prevExpiry + TRIAL_DURATION_3_DAYS_MS
                    else -> nowMs + TRIAL_DURATION_3_DAYS_MS
                }
                val updatedIds = (currentFrameInventory.ownedFrameIds + GOLDEN_LAUREL_FRAME_ID).distinct()
                val updatedExpiries = currentFrameInventory.frameExpiriesMs.toMutableMap().apply {
                    this[GOLDEN_LAUREL_FRAME_ID] = newExpiry
                }
                updatedFrameInv = UserFrameInventory(updatedIds, updatedExpiries)
                val invRef = firestore.collection("users").document(uid)
                    .collection("inventory").document("frames")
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
                if (currentEquippedFrame.isBlank()) {
                    userUpdates["equippedFrame"] = GOLDEN_LAUREL_FRAME_ID
                    autoEquippedFrame = GOLDEN_LAUREL_FRAME_ID
                }
            }

            batch.update(userRef, userUpdates)
            batch.commit().await()

            Result.success(
                DailyCheckInClaimResult(
                    newDiamonds = newBalance,
                    claimedDay = targetDay,
                    creditedDiamonds = credited,
                    updatedState = DailyCheckInState(
                        streakDay = targetDay,
                        lastClaimDate = todayKey,
                        totalClaims = nextTotalClaims,
                        isLoaded = true
                    ),
                    updatedFrameInventory = updatedFrameInv,
                    autoEquippedFrameId = autoEquippedFrame
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, "users/$uid/dailyCheckIn/state")
            Result.failure(e)
        }
    }

    suspend fun recordTaskProgress(
        currentTasks: DailyTasksState,
        taskId: String,
        incrementBy: Int = 1
    ): Result<DailyTasksState> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val todayKey = currentCalendarDateKey()
        val base = if (currentTasks.dateKey == todayKey) currentTasks else DailyTasksState(dateKey = todayKey, isLoaded = true)
        val delta = incrementBy.coerceAtLeast(1)

        val next = when (taskId) {
            TASK_ID_STAY_ROOM_10M -> base.copy(roomMinutes = (base.roomMinutes + delta).coerceAtMost(1440))
            TASK_ID_SEND_GIFT -> base.copy(giftCount = (base.giftCount + delta).coerceAtMost(10000))
            TASK_ID_PLAY_DELICIOUS -> base.copy(deliciousRounds = (base.deliciousRounds + delta).coerceAtMost(10000))
            TASK_ID_FOLLOW_OR_DM -> base.copy(socialActions = (base.socialActions + delta).coerceAtMost(10000))
            else -> return Result.success(base)
        }

        val docRef = firestore.collection("users").document(uid)
            .collection("dailyTasks").document(todayKey)
        return try {
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "dateKey" to todayKey,
                    "roomMinutes" to next.roomMinutes,
                    "giftCount" to next.giftCount,
                    "deliciousRounds" to next.deliciousRounds,
                    "socialActions" to next.socialActions,
                    "claimedTaskIds" to next.claimedTaskIds,
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                SetOptions.merge()
            ).await()
            Result.success(next)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, "users/$uid/dailyTasks/$todayKey")
            Result.failure(e)
        }
    }

    suspend fun claimDailyTaskReward(
        currentTasks: DailyTasksState,
        spec: DailyTaskSpec,
        currentDiamonds: Int,
        svipLevel: Int
    ): Result<DailyTaskClaimResult> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val todayKey = currentCalendarDateKey()
        val base = if (currentTasks.dateKey == todayKey) currentTasks else DailyTasksState(dateKey = todayKey, isLoaded = true)

        if (!base.isTaskComplete(spec)) {
            return Result.failure(IllegalStateException("Complete this task first to claim its reward."))
        }
        if (base.isTaskClaimed(spec.id)) {
            return Result.failure(IllegalStateException("Task reward already claimed today."))
        }

        val multiplier = if (svipLevel in 1..10) 2L else 1L
        val credited = spec.baseDiamonds * multiplier
        val newBalance = (currentDiamonds.toLong() + credited).coerceAtMost(1_000_000_000L).toInt()
        val nextClaimed = (base.claimedTaskIds + spec.id).distinct()
        val nextTasks = base.copy(claimedTaskIds = nextClaimed)

        val taskRef = firestore.collection("users").document(uid)
            .collection("dailyTasks").document(todayKey)
        val userRef = firestore.collection("users").document(uid)

        return try {
            val batch = firestore.batch()
            batch.set(
                taskRef,
                mapOf(
                    "userId" to uid,
                    "dateKey" to todayKey,
                    "roomMinutes" to nextTasks.roomMinutes,
                    "giftCount" to nextTasks.giftCount,
                    "deliciousRounds" to nextTasks.deliciousRounds,
                    "socialActions" to nextTasks.socialActions,
                    "claimedTaskIds" to nextClaimed,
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
            Result.success(
                DailyTaskClaimResult(
                    newDiamonds = newBalance,
                    taskId = spec.id,
                    creditedDiamonds = credited,
                    updatedTasks = nextTasks
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, "users/$uid/dailyTasks/$todayKey")
            Result.failure(e)
        }
    }
}
