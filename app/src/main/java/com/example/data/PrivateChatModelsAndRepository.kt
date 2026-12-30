package com.example.data

import android.content.Context
import androidx.annotation.Keep
import androidx.compose.ui.graphics.Color
import com.example.R
import com.example.firebase.FirestoreErrorHandler
import com.example.firebase.OperationType
import com.google.firebase.Timestamp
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
import java.util.UUID

const val DM_STATUS_NEW = "new"
const val DM_STATUS_PENDING = "pending"
const val DM_STATUS_ACCEPTED = "accepted"
const val DM_STATUS_DECLINED = "declined"
const val DM_STATUS_BLOCKED = "blocked"

const val DM_MSG_TYPE_TEXT = "text"
const val DM_MSG_TYPE_ROOM_INVITE = "roomInvite"
const val DM_MSG_TYPE_SYSTEM = "system"

const val DM_INTRO_MESSAGE_DOC_ID = "intro_request_msg"

/** Deterministic 1-on-1 chat ID so two users always share one unique thread. */
fun computePrivateChatId(uid1: String, uid2: String): String {
    return if (uid1 < uid2) "${uid1}__${uid2}" else "${uid2}__${uid1}"
}

@Keep
@IgnoreExtraProperties
data class PrivateChatThread(
    val chatId: String = "",
    val participants: List<String> = emptyList(),
    val status: String = DM_STATUS_PENDING,
    val requestedBy: String = "",
    val recipientUid: String = "",
    val firstMessageSent: Boolean = false,
    val lastMessageText: String = "",
    val lastMessageType: String = DM_MSG_TYPE_TEXT,
    val lastSenderUid: String = "",
    val lastMessageAtMs: Long = 0L,
    val createdAtMs: Long = 0L,
    // Participant A snapshot (alphabetically smaller UID)
    val aUid: String = "",
    val aName: String = "",
    val aNumericId: String = "",
    val aInitials: String = "VM",
    val aAvatarStartHex: Long = 0xFF3B82F6L,
    val aAvatarEndHex: Long = 0xFF8B5CF6L,
    val aPhotoURL: String = "",
    val aSvipLevel: Int = 0,
    val aNobilityRank: Int = 0,
    // Participant B snapshot (alphabetically larger UID)
    val bUid: String = "",
    val bName: String = "",
    val bNumericId: String = "",
    val bInitials: String = "VM",
    val bAvatarStartHex: Long = 0xFF3B82F6L,
    val bAvatarEndHex: Long = 0xFF8B5CF6L,
    val bPhotoURL: String = "",
    val bSvipLevel: Int = 0,
    val bNobilityRank: Int = 0
) {
    fun peerProfileFor(myUid: String): UserProfile {
        val isAPeer = aUid != myUid
        val uid = if (isAPeer) aUid else bUid
        val name = if (isAPeer) aName else bName
        val numId = if (isAPeer) aNumericId else bNumericId
        val initials = (if (isAPeer) aInitials else bInitials).ifBlank { "VM" }
        val startHex = if (isAPeer) aAvatarStartHex else bAvatarStartHex
        val endHex = if (isAPeer) aAvatarEndHex else bAvatarEndHex
        val photo = if (isAPeer) aPhotoURL else bPhotoURL
        val svip = (if (isAPeer) aSvipLevel else bSvipLevel).coerceIn(0, 10)
        val nob = (if (isAPeer) aNobilityRank else bNobilityRank).coerceIn(0, 10)
        val ring = svipTierForLevel(svip)?.glowColor ?: Color(0xFFF5C451)
        return UserProfile(
            id = uid,
            numericId = numId,
            name = name.ifBlank { "Player" },
            avatar = AvatarVisual(
                initials = initials,
                gradientStart = Color(startHex),
                gradientEnd = Color(endHex),
                ringColor = ring,
                photoURL = photo
            ),
            roleBadge = if (svip > 0) "SVIP $svip" else "Member",
            vipTag = if (svip > 0) "SVIP $svip" else "DM",
            isStar = svip >= 5,
            followersLabel = "",
            genderAge = "",
            country = "India",
            bio = "",
            achievement = if (svip > 0) "SVIP $svip" else "Member",
            honor = 0,
            giftWealth = 0,
            svipLevel = svip,
            nobilityRank = nob
        )
    }

    fun isIncomingPendingFor(myUid: String): Boolean =
        status == DM_STATUS_PENDING && recipientUid == myUid

    fun isOutgoingPendingFor(myUid: String): Boolean =
        status == DM_STATUS_PENDING && requestedBy == myUid
}

@Keep
@IgnoreExtraProperties
data class PrivateChatMessage(
    val id: String = "",
    val chatId: String = "",
    val senderUid: String = "",
    val senderName: String = "",
    val text: String = "",
    val messageType: String = DM_MSG_TYPE_TEXT,
    val inviteRoomId: String = "",
    val inviteRoomTitle: String = "",
    val createdAtMs: Long = 0L
)

@Keep
@IgnoreExtraProperties
data class BlockedUserRecord(
    val blockerUid: String = "",
    val blockedUid: String = "",
    val blockedName: String = "",
    val blockedNumericId: String = "",
    val createdAtMs: Long = 0L
)

/**
 * Firestore repository for 1-on-1 Private Messaging (DM) with strict
 * "Message Request (1 intro message) -> Accept / Decline / Block" approval flow.
 */
class PrivateChatRepository(private val context: Context) {
    private val databaseId: String by lazy { context.getString(R.string.firestore_database_id) }
    private val firestore: FirebaseFirestore by lazy {
        FirebaseFirestore.getInstance(databaseId)
    }
    private val auth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }

    private fun requireUserId(): String =
        auth.currentUser?.uid ?: error("Please sign in to send private messages.")

    fun observeMyChats(uid: String): Flow<List<PrivateChatThread>> {
        if (uid.isBlank()) return kotlinx.coroutines.flow.flowOf(emptyList())
        return firestore.collection("privateChats")
            .whereArrayContains("participants", uid)
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull { parseThread(it) }
                    .sortedByDescending { it.lastMessageAtMs.takeIf { ms -> ms > 0L } ?: it.createdAtMs }
            }
            .catch { error ->
                if (error is CancellationException) throw error
                FirestoreErrorHandler.handleFirestoreError(error, OperationType.LIST, "privateChats")
                emit(emptyList())
            }
    }

    fun observeThread(chatId: String): Flow<PrivateChatThread?> {
        if (chatId.isBlank()) return kotlinx.coroutines.flow.flowOf(null)
        return firestore.collection("privateChats").document(chatId)
            .snapshots()
            .map { snap -> if (snap.exists()) parseThread(snap) else null }
            .catch { error ->
                if (error is CancellationException) throw error
                FirestoreErrorHandler.handleFirestoreError(error, OperationType.GET, "privateChats/$chatId")
                emit(null)
            }
    }

    fun observeMessages(chatId: String): Flow<List<PrivateChatMessage>> {
        if (chatId.isBlank()) return kotlinx.coroutines.flow.flowOf(emptyList())
        return firestore.collection("privateChats").document(chatId)
            .collection("messages")
            .whereEqualTo("chatId", chatId)
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull { doc ->
                    val data = doc.data ?: return@mapNotNull null
                    val ts = doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    PrivateChatMessage(
                        id = doc.id,
                        chatId = (data["chatId"] as? String) ?: chatId,
                        senderUid = (data["senderUid"] as? String).orEmpty(),
                        senderName = (data["senderName"] as? String).orEmpty(),
                        text = (data["text"] as? String).orEmpty(),
                        messageType = (data["messageType"] as? String) ?: DM_MSG_TYPE_TEXT,
                        inviteRoomId = (data["inviteRoomId"] as? String).orEmpty(),
                        inviteRoomTitle = (data["inviteRoomTitle"] as? String).orEmpty(),
                        createdAtMs = ts?.toDate()?.time ?: System.currentTimeMillis()
                    )
                }.sortedBy { it.createdAtMs }
            }
            .catch { error ->
                if (error is CancellationException) throw error
                FirestoreErrorHandler.handleFirestoreError(error, OperationType.LIST, "privateChats/$chatId/messages")
                emit(emptyList())
            }
    }

    fun observeBlockedUsers(uid: String): Flow<List<BlockedUserRecord>> {
        if (uid.isBlank()) return kotlinx.coroutines.flow.flowOf(emptyList())
        return firestore.collection("users").document(uid)
            .collection("blockedUsers")
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull { doc ->
                    val data = doc.data ?: return@mapNotNull null
                    val ts = doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    BlockedUserRecord(
                        blockerUid = (data["blockerUid"] as? String) ?: uid,
                        blockedUid = (data["blockedUid"] as? String) ?: doc.id,
                        blockedName = (data["blockedName"] as? String).orEmpty(),
                        blockedNumericId = (data["blockedNumericId"] as? String).orEmpty(),
                        createdAtMs = ts?.toDate()?.time ?: 0L
                    )
                }
            }
            .catch { error ->
                if (error is CancellationException) throw error
                FirestoreErrorHandler.handleFirestoreError(error, OperationType.LIST, "users/$uid/blockedUsers")
                emit(emptyList())
            }
    }

    /**
     * Atomically creates a pending DM thread with status = "pending" and the sender's
     * ONLY allowed introductory message (fixed doc ID: intro_request_msg).
     */
    suspend fun sendFirstMessageRequest(
        sender: LiveUserProfileRecord,
        recipient: UserProfile,
        messageText: String
    ): Result<String> = runCatching {
        val myUid = requireUserId()
        require(recipient.id.isNotBlank() && recipient.id != myUid) { "Invalid recipient." }
        val cleanText = messageText.trim().take(500)
        require(cleanText.isNotEmpty()) { "Message cannot be empty." }

        val chatId = computePrivateChatId(myUid, recipient.id)
        val sortedPair = listOf(myUid, recipient.id).sorted()
        val isMeA = sortedPair[0] == myUid

        val aName = if (isMeA) sender.nickname else recipient.name
        val aNum = if (isMeA) sender.numericId else recipient.numericId
        val aInit = if (isMeA) sender.initials else recipient.avatar.initials
        val aStart = if (isMeA) sender.avatarStartHex else recipient.avatar.gradientStart.toArgbLong()
        val aEnd = if (isMeA) sender.avatarEndHex else recipient.avatar.gradientEnd.toArgbLong()
        val aPhoto = if (isMeA) sender.photoURL else recipient.avatar.photoURL
        val aSvip = (if (isMeA) sender.svipLevel else recipient.svipLevel).coerceIn(0, 10)
        val aNob = (if (isMeA) sender.nobilityRank else recipient.nobilityRank).coerceIn(0, 10)

        val bName = if (!isMeA) sender.nickname else recipient.name
        val bNum = if (!isMeA) sender.numericId else recipient.numericId
        val bInit = if (!isMeA) sender.initials else recipient.avatar.initials
        val bStart = if (!isMeA) sender.avatarStartHex else recipient.avatar.gradientStart.toArgbLong()
        val bEnd = if (!isMeA) sender.avatarEndHex else recipient.avatar.gradientEnd.toArgbLong()
        val bPhoto = if (!isMeA) sender.photoURL else recipient.avatar.photoURL
        val bSvip = (if (!isMeA) sender.svipLevel else recipient.svipLevel).coerceIn(0, 10)
        val bNob = (if (!isMeA) sender.nobilityRank else recipient.nobilityRank).coerceIn(0, 10)

        val chatRef = firestore.collection("privateChats").document(chatId)
        val msgRef = chatRef.collection("messages").document(DM_INTRO_MESSAGE_DOC_ID)

        val chatData = hashMapOf<String, Any>(
            "chatId" to chatId,
            "participants" to sortedPair,
            "status" to DM_STATUS_PENDING,
            "requestedBy" to myUid,
            "recipientUid" to recipient.id,
            "firstMessageSent" to true,
            "lastMessageText" to cleanText.take(280),
            "lastMessageType" to DM_MSG_TYPE_TEXT,
            "lastSenderUid" to myUid,
            "lastMessageAt" to FieldValue.serverTimestamp(),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
            "aUid" to sortedPair[0],
            "aName" to aName.ifBlank { "Player" }.take(32),
            "aNumericId" to aNum.take(16),
            "aInitials" to aInit.ifBlank { "VM" }.take(3),
            "aAvatarStartHex" to aStart,
            "aAvatarEndHex" to aEnd,
            "aPhotoURL" to aPhoto,
            "aSvipLevel" to aSvip,
            "aNobilityRank" to aNob,
            "bUid" to sortedPair[1],
            "bName" to bName.ifBlank { "Player" }.take(32),
            "bNumericId" to bNum.take(16),
            "bInitials" to bInit.ifBlank { "VM" }.take(3),
            "bAvatarStartHex" to bStart,
            "bAvatarEndHex" to bEnd,
            "bPhotoURL" to bPhoto,
            "bSvipLevel" to bSvip,
            "bNobilityRank" to bNob
        )
        val msgData = hashMapOf<String, Any>(
            "messageId" to DM_INTRO_MESSAGE_DOC_ID,
            "chatId" to chatId,
            "senderUid" to myUid,
            "senderName" to sender.nickname.ifBlank { "Player" }.take(32),
            "text" to cleanText,
            "messageType" to DM_MSG_TYPE_TEXT,
            "inviteRoomId" to "",
            "inviteRoomTitle" to "",
            "createdAt" to FieldValue.serverTimestamp()
        )

        val batch = firestore.batch()
        batch.set(chatRef, chatData)
        batch.set(msgRef, msgData)
        batch.commit().await()
        chatId
    }.onFailure { err ->
        if (err is CancellationException) throw err
        FirestoreErrorHandler.handleFirestoreError(err, OperationType.CREATE, "privateChats")
    }

    /** Sends a regular message or Room Invite inside an ACCEPTED 1-on-1 DM thread. */
    suspend fun sendAcceptedMessage(
        chatId: String,
        sender: LiveUserProfileRecord,
        text: String,
        messageType: String = DM_MSG_TYPE_TEXT,
        inviteRoomId: String = "",
        inviteRoomTitle: String = ""
    ): Result<Unit> = runCatching {
        val myUid = requireUserId()
        val cleanText = text.trim().take(500)
        require(cleanText.isNotEmpty()) { "Message cannot be empty." }
        val msgId = "msg_${System.currentTimeMillis()}_${UUID.randomUUID().toString().replace("-", "").take(6)}"
        val chatRef = firestore.collection("privateChats").document(chatId)
        val msgRef = chatRef.collection("messages").document(msgId)

        val msgData = hashMapOf<String, Any>(
            "messageId" to msgId,
            "chatId" to chatId,
            "senderUid" to myUid,
            "senderName" to sender.nickname.ifBlank { "Player" }.take(32),
            "text" to cleanText,
            "messageType" to messageType,
            "inviteRoomId" to inviteRoomId.take(32),
            "inviteRoomTitle" to inviteRoomTitle.take(64),
            "createdAt" to FieldValue.serverTimestamp()
        )
        val preview = if (messageType == DM_MSG_TYPE_ROOM_INVITE) {
            "🎙️ Room Invite: $inviteRoomTitle (ID: $inviteRoomId)".take(280)
        } else {
            cleanText.take(280)
        }

        val batch = firestore.batch()
        batch.set(msgRef, msgData)
        batch.update(
            chatRef,
            mapOf(
                "lastMessageText" to preview,
                "lastMessageType" to messageType,
                "lastSenderUid" to myUid,
                "lastMessageAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.commit().await()
        Unit
    }.onFailure { err ->
        if (err is CancellationException) throw err
        FirestoreErrorHandler.handleFirestoreError(err, OperationType.WRITE, "privateChats/$chatId/messages")
    }

    /** Recipient accepts a pending Message Request -> unlocks unlimited chat + adds system notice. */
    suspend fun acceptRequest(chatId: String): Result<Unit> = runCatching {
        val myUid = requireUserId()
        val chatRef = firestore.collection("privateChats").document(chatId)
        val noticeId = "sys_accepted"
        val noticeRef = chatRef.collection("messages").document(noticeId)
        val noticeText = "Request accepted — you can now chat freely."

        val batch = firestore.batch()
        batch.update(
            chatRef,
            mapOf(
                "status" to DM_STATUS_ACCEPTED,
                "lastMessageText" to noticeText,
                "lastMessageType" to DM_MSG_TYPE_SYSTEM,
                "lastSenderUid" to myUid,
                "lastMessageAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.set(
            noticeRef,
            hashMapOf<String, Any>(
                "messageId" to noticeId,
                "chatId" to chatId,
                "senderUid" to myUid,
                "senderName" to "System",
                "text" to noticeText,
                "messageType" to DM_MSG_TYPE_SYSTEM,
                "inviteRoomId" to "",
                "inviteRoomTitle" to "",
                "createdAt" to FieldValue.serverTimestamp()
            )
        )
        batch.commit().await()
        Unit
    }.onFailure { err ->
        if (err is CancellationException) throw err
        FirestoreErrorHandler.handleFirestoreError(err, OperationType.UPDATE, "privateChats/$chatId")
    }

    /** Recipient declines a pending Message Request -> hides thread without unlocking chat. */
    suspend fun declineRequest(chatId: String): Result<Unit> = runCatching {
        val myUid = requireUserId()
        firestore.collection("privateChats").document(chatId)
            .update(
                mapOf(
                    "status" to DM_STATUS_DECLINED,
                    "lastSenderUid" to myUid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        Unit
    }.onFailure { err ->
        if (err is CancellationException) throw err
        FirestoreErrorHandler.handleFirestoreError(err, OperationType.UPDATE, "privateChats/$chatId")
    }

    /** Permanently blocks sender from sending further message requests or DMs. */
    suspend fun blockUser(
        chatId: String?,
        targetUser: UserProfile
    ): Result<Unit> = runCatching {
        val myUid = requireUserId()
        require(targetUser.id.isNotBlank() && targetUser.id != myUid) { "Cannot block self." }
        val blockRef = firestore.collection("users").document(myUid)
            .collection("blockedUsers").document(targetUser.id)
        val blockData = hashMapOf<String, Any>(
            "blockerUid" to myUid,
            "blockedUid" to targetUser.id,
            "blockedName" to targetUser.name.take(32),
            "blockedNumericId" to targetUser.numericId.take(16),
            "createdAt" to FieldValue.serverTimestamp()
        )
        val batch = firestore.batch()
        batch.set(blockRef, blockData, SetOptions.merge())
        if (!chatId.isNullOrBlank()) {
            val chatRef = firestore.collection("privateChats").document(chatId)
            batch.update(
                chatRef,
                mapOf(
                    "status" to DM_STATUS_BLOCKED,
                    "lastSenderUid" to myUid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }
        batch.commit().await()
        Unit
    }.onFailure { err ->
        if (err is CancellationException) throw err
        FirestoreErrorHandler.handleFirestoreError(
            err,
            OperationType.WRITE,
            "users/${auth.currentUser?.uid.orEmpty()}/blockedUsers"
        )
    }

    private fun parseThread(snap: DocumentSnapshot): PrivateChatThread? {
        val d = snap.data ?: return null
        val participants = (d["participants"] as? List<*>)?.mapNotNull { it as? String } ?: return null
        val lastTs = (d["lastMessageAt"] as? Timestamp)?.toDate()?.time ?: 0L
        val createdTs = (d["createdAt"] as? Timestamp)?.toDate()?.time ?: 0L
        return PrivateChatThread(
            chatId = (d["chatId"] as? String) ?: snap.id,
            participants = participants,
            status = (d["status"] as? String) ?: DM_STATUS_PENDING,
            requestedBy = (d["requestedBy"] as? String).orEmpty(),
            recipientUid = (d["recipientUid"] as? String).orEmpty(),
            firstMessageSent = (d["firstMessageSent"] as? Boolean) ?: false,
            lastMessageText = (d["lastMessageText"] as? String).orEmpty(),
            lastMessageType = (d["lastMessageType"] as? String) ?: DM_MSG_TYPE_TEXT,
            lastSenderUid = (d["lastSenderUid"] as? String).orEmpty(),
            lastMessageAtMs = lastTs,
            createdAtMs = createdTs,
            aUid = (d["aUid"] as? String).orEmpty(),
            aName = (d["aName"] as? String).orEmpty(),
            aNumericId = (d["aNumericId"] as? String).orEmpty(),
            aInitials = (d["aInitials"] as? String) ?: "VM",
            aAvatarStartHex = (d["aAvatarStartHex"] as? Number)?.toLong() ?: 0xFF3B82F6L,
            aAvatarEndHex = (d["aAvatarEndHex"] as? Number)?.toLong() ?: 0xFF8B5CF6L,
            aPhotoURL = (d["aPhotoURL"] as? String).orEmpty(),
            aSvipLevel = ((d["aSvipLevel"] as? Number)?.toInt() ?: 0).coerceIn(0, 10),
            aNobilityRank = ((d["aNobilityRank"] as? Number)?.toInt() ?: 0).coerceIn(0, 10),
            bUid = (d["bUid"] as? String).orEmpty(),
            bName = (d["bName"] as? String).orEmpty(),
            bNumericId = (d["bNumericId"] as? String).orEmpty(),
            bInitials = (d["bInitials"] as? String) ?: "VM",
            bAvatarStartHex = (d["bAvatarStartHex"] as? Number)?.toLong() ?: 0xFF3B82F6L,
            bAvatarEndHex = (d["bAvatarEndHex"] as? Number)?.toLong() ?: 0xFF8B5CF6L,
            bPhotoURL = (d["bPhotoURL"] as? String).orEmpty(),
            bSvipLevel = ((d["bSvipLevel"] as? Number)?.toInt() ?: 0).coerceIn(0, 10),
            bNobilityRank = ((d["bNobilityRank"] as? Number)?.toInt() ?: 0).coerceIn(0, 10)
        )
    }

    private fun Color.toArgbLong(): Long {
        val a = (alpha * 255f + 0.5f).toInt().coerceIn(0, 255)
        val r = (red * 255f + 0.5f).toInt().coerceIn(0, 255)
        val g = (green * 255f + 0.5f).toInt().coerceIn(0, 255)
        val b = (blue * 255f + 0.5f).toInt().coerceIn(0, 255)
        return ((a.toLong() shl 24) or (r.toLong() shl 16) or (g.toLong() shl 8) or b.toLong())
    }
}
