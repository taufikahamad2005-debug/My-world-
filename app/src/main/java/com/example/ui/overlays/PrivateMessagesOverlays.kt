package com.example.ui.overlays

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MeetingRoom
import androidx.compose.material.icons.filled.SentimentSatisfiedAlt
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.MarkEmailUnread
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DM_MSG_TYPE_ROOM_INVITE
import com.example.data.DM_MSG_TYPE_SYSTEM
import com.example.data.DM_STATUS_ACCEPTED
import com.example.data.DM_STATUS_BLOCKED
import com.example.data.DM_STATUS_DECLINED
import com.example.data.DM_STATUS_PENDING
import com.example.data.PrivateChatMessage
import com.example.data.PrivateChatThread
import com.example.data.UserProfile
import com.example.ui.components.NobilityCrestBadge
import com.example.ui.components.SvipAvatarFrame
import com.example.ui.components.SvipBadgePill
import com.example.ui.theme.OutfitFontFamily
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val DmObsidian = Color(0xFF0D0D12)
private val DmSurface = Color(0xFF15151E)
private val DmSurfaceElevated = Color(0xFF1C1C27)
private val DmGold = Color(0xFFF5C451)
private val DmGoldDim = Color(0xFF8C6B1F)
private val DmBorderSubtle = Color(0xFF282838)
private val DmTextMuted = Color(0xFF9CA3AF)
private val DmDangerRed = Color(0xFFDC2626)

private val DmQuickEmojis = listOf("😊", "👋", "🔥", "👑", "💎", "❤️", "🎉", "🎙️", "🙌", "✨")

/**
 * Messages / Inbox drawer featuring separate "Chats" and "Requests" tabs
 * with a live gold badge counter for incoming pending Message Requests.
 */
@Composable
fun MessagesInboxDrawerModal(
    myUid: String,
    activeTab: Int,
    mainChats: List<PrivateChatThread>,
    incomingRequests: List<PrivateChatThread>,
    onSelectTab: (Int) -> Unit,
    onOpenThread: (PrivateChatThread) -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler { onDismiss() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xB8050508))
            .clickable { onDismiss() }
    ) {
        Surface(
            shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
            color = DmObsidian,
            border = BorderStroke(1.dp, DmGold.copy(alpha = 0.28f)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .fillMaxHeight(0.84f)
                .clickable(enabled = false) {}
                .testTag("messages_inbox_drawer")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding()
            ) {
                // Drag indicator
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(top = 10.dp, bottom = 6.dp)
                        .width(42.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(DmGold.copy(alpha = 0.35f))
                )

                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(DmGold.copy(alpha = 0.16f))
                                .border(1.dp, DmGold.copy(alpha = 0.5f), RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ChatBubbleOutline,
                                contentDescription = null,
                                tint = DmGold,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "Messages",
                                color = Color.White,
                                fontFamily = OutfitFontFamily,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "Direct Chats & Filtered Requests",
                                color = DmTextMuted,
                                fontSize = 11.sp
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("inbox_close_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Close Messages",
                            tint = Color.White
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Separate Tabs: "Chats" vs "Requests" with live badge counter
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    InboxTabPill(
                        label = "Chats",
                        count = mainChats.size,
                        selected = activeTab == 0,
                        isHighlightBadge = false,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("inbox_tab_chats"),
                        onClick = { onSelectTab(0) }
                    )
                    InboxTabPill(
                        label = "Requests",
                        count = incomingRequests.size,
                        selected = activeTab == 1,
                        isHighlightBadge = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("inbox_tab_requests"),
                        onClick = { onSelectTab(1) }
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                val shownList = if (activeTab == 0) mainChats else incomingRequests
                if (shownList.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(horizontal = 32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (activeTab == 0) {
                                    Icons.Outlined.ChatBubbleOutline
                                } else {
                                    Icons.Outlined.MarkEmailUnread
                                },
                                contentDescription = null,
                                tint = DmGold.copy(alpha = 0.55f),
                                modifier = Modifier.size(44.dp)
                            )
                            Text(
                                text = if (activeTab == 0) {
                                    "No connected chats yet"
                                } else {
                                    "No pending Message Requests"
                                },
                                color = Color.White,
                                fontFamily = OutfitFontFamily,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (activeTab == 0) {
                                    "Open any player's Profile Card and tap Message to send a 1-message request."
                                } else {
                                    "New messages from players you haven't accepted appear here first to keep your main inbox clean."
                                },
                                color = DmTextMuted,
                                fontSize = 12.sp,
                                textAlign = TextAlign.Center,
                                lineHeight = 16.sp
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(shownList, key = { it.chatId }) { thread ->
                            InboxThreadRow(
                                thread = thread,
                                myUid = myUid,
                                isRequestTab = activeTab == 1,
                                onClick = { onOpenThread(thread) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InboxTabPill(
    label: String,
    count: Int,
    selected: Boolean,
    isHighlightBadge: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) DmGold.copy(alpha = 0.18f) else DmSurface)
            .border(
                width = if (selected) 1.4.dp else 1.dp,
                color = if (selected) DmGold else DmBorderSubtle,
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Text(
                text = label,
                color = if (selected) DmGold else Color.White,
                fontFamily = OutfitFontFamily,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.ExtraBold
            )
            if (count > 0 || isHighlightBadge) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            when {
                                isHighlightBadge && count > 0 -> DmGold
                                selected -> DmGold.copy(alpha = 0.25f)
                                else -> Color(0xFF2B2B3B)
                            }
                        )
                        .padding(horizontal = 7.dp, vertical = 2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = count.toString(),
                        color = if (isHighlightBadge && count > 0) DmObsidian else Color.White,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }
        }
    }
}

@Composable
private fun InboxThreadRow(
    thread: PrivateChatThread,
    myUid: String,
    isRequestTab: Boolean,
    onClick: () -> Unit
) {
    val peer = remember(thread, myUid) { thread.peerProfileFor(myUid) }
    val timeLabel = remember(thread.lastMessageAtMs) { formatDmTime(thread.lastMessageAtMs) }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (isRequestTab) Color(0xFF1A1610) else DmSurface,
        border = BorderStroke(
            width = if (isRequestTab) 1.dp else 0.8.dp,
            color = if (isRequestTab) DmGold.copy(alpha = 0.48f) else DmBorderSubtle
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("inbox_thread_${thread.chatId}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            SvipAvatarFrame(
                avatar = peer.avatar,
                svipLevel = peer.svipLevel,
                size = 46.dp
            )

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = peer.name,
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (peer.svipLevel > 0) {
                        SvipBadgePill(level = peer.svipLevel, compact = true)
                    }
                    if (peer.nobilityRank > 0) {
                        NobilityCrestBadge(rankIndex = peer.nobilityRank, compact = true)
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (thread.isOutgoingPendingFor(myUid)) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(DmGold.copy(alpha = 0.16f))
                                .padding(horizontal = 5.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = "Pending",
                                color = DmGold,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    } else if (isRequestTab) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(DmGold)
                                .padding(horizontal = 5.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = "Request",
                                color = DmObsidian,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }
                    Text(
                        text = thread.lastMessageText.ifBlank { "Tap to open conversation" },
                        color = DmTextMuted,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = timeLabel,
                    color = DmTextMuted,
                    fontSize = 10.sp
                )
                if (peer.numericId.isNotBlank()) {
                    Text(
                        text = "ID ${peer.numericId}",
                        color = DmGold.copy(alpha = 0.85f),
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

/**
 * Full 1-on-1 Private Chat modal implementing the strict:
 * "Message Request (1 intro msg) -> Accept / Decline / Block" flow.
 */
@Composable
fun PrivateChatModal(
    myUid: String,
    peer: UserProfile,
    thread: PrivateChatThread?,
    messages: List<PrivateChatMessage>,
    activeRoomTitle: String,
    isBlockedByMe: Boolean,
    isBusy: Boolean,
    onSendMessage: (String) -> Unit,
    onSendRoomInvite: () -> Unit,
    onAcceptRequest: (String) -> Unit,
    onDeclineRequest: (String) -> Unit,
    onBlockUser: (String?, UserProfile) -> Unit,
    onJoinInvitedRoom: (roomId: String, roomTitle: String) -> Unit,
    onCopyToast: (String) -> Unit,
    onDismiss: () -> Unit,
    initialDraft: String = ""
) {
    BackHandler { onDismiss() }
    val clipboard = LocalClipboardManager.current
    val listState = rememberLazyListState()
    var draft by remember(peer.id, initialDraft) { mutableStateOf(initialDraft) }
    var showEmojiBar by remember { mutableStateOf(false) }

    val status = thread?.status
    val isBrandNew = thread == null
    val isIncomingPending = thread?.isIncomingPendingFor(myUid) == true
    val isOutgoingPending = thread?.isOutgoingPendingFor(myUid) == true
    val isAccepted = status == DM_STATUS_ACCEPTED
    val isDeclined = status == DM_STATUS_DECLINED
    val isBlocked = isBlockedByMe || status == DM_STATUS_BLOCKED

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DmObsidian)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .testTag("private_chat_modal")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Obsidian + Gold Header
            Surface(
                color = DmSurface,
                border = BorderStroke(0.8.dp, DmBorderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("dm_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.White
                        )
                    }

                    SvipAvatarFrame(
                        avatar = peer.avatar,
                        svipLevel = peer.svipLevel,
                        size = 40.dp
                    )

                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = peer.name,
                                color = Color.White,
                                fontFamily = OutfitFontFamily,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (peer.svipLevel > 0) {
                                SvipBadgePill(level = peer.svipLevel, compact = true)
                            }
                            if (peer.nobilityRank > 0) {
                                NobilityCrestBadge(rankIndex = peer.nobilityRank, compact = true)
                            }
                        }
                        if (peer.numericId.isNotBlank()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.clickable {
                                    clipboard.setText(AnnotatedString(peer.numericId))
                                    onCopyToast("Copied User ID: ${peer.numericId}")
                                }
                            ) {
                                Text(
                                    text = "ID: ${peer.numericId}",
                                    color = DmGold,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Icon(
                                    imageVector = Icons.Filled.ContentCopy,
                                    contentDescription = "Copy User ID",
                                    tint = DmGold,
                                    modifier = Modifier.size(11.dp)
                                )
                            }
                        }
                    }

                    if (isAccepted && !isBlocked) {
                        IconButton(
                            onClick = { onBlockUser(thread?.chatId, peer) },
                            modifier = Modifier.testTag("dm_header_block_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Block,
                                contentDescription = "Block User",
                                tint = Color(0xFFF87171),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            // Messages List (or Recipient Incoming Request Identity Showcase)
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (isIncomingPending && thread != null) {
                    item(key = "incoming_sender_card") {
                        IncomingRequestSenderCard(
                            sender = peer,
                            introMessage = messages.firstOrNull()?.text ?: thread.lastMessageText
                        )
                    }
                } else {
                    if (isBrandNew) {
                        item(key = "brand_new_hint") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 18.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    SvipAvatarFrame(
                                        avatar = peer.avatar,
                                        svipLevel = peer.svipLevel,
                                        size = 64.dp
                                    )
                                    Text(
                                        text = peer.name,
                                        color = Color.White,
                                        fontFamily = OutfitFontFamily,
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        if (peer.svipLevel > 0) SvipBadgePill(level = peer.svipLevel)
                                        if (peer.nobilityRank > 0) NobilityCrestBadge(rankIndex = peer.nobilityRank)
                                    }
                                    if (peer.numericId.isNotBlank()) {
                                        Text(
                                            text = "ID: ${peer.numericId}",
                                            color = DmGold,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }

                    items(messages, key = { it.id }) { msg ->
                        DmMessageBubble(
                            message = msg,
                            isMine = msg.senderUid == myUid,
                            onJoinRoom = onJoinInvitedRoom
                        )
                    }
                }
            }

            // Bottom Section: Strictly Gated by Connection Status!
            when {
                isIncomingPending && thread != null -> {
                    // Recipient controls: Accept (Gold) / Decline (Dark) / Block (Red)
                    Surface(
                        color = DmSurface,
                        border = BorderStroke(1.dp, DmGold.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "${peer.name} wants to send you a message. Accept to unlock unlimited chat & Room Invites.",
                                color = Color(0xFFE5E7EB),
                                fontSize = 12.sp,
                                textAlign = TextAlign.Center,
                                lineHeight = 16.sp,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                // ACCEPT (Gold)
                                Button(
                                    onClick = { onAcceptRequest(thread.chatId) },
                                    enabled = !isBusy,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = DmGold,
                                        contentColor = DmObsidian
                                    ),
                                    modifier = Modifier
                                        .weight(1.25f)
                                        .height(48.dp)
                                        .testTag("dm_accept_btn")
                                ) {
                                    if (isBusy) {
                                        CircularProgressIndicator(
                                            strokeWidth = 2.dp,
                                            color = DmObsidian,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    } else {
                                        Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Accept", fontWeight = FontWeight.Black, fontSize = 13.sp)
                                    }
                                }

                                // DECLINE (Dark)
                                OutlinedButton(
                                    onClick = { onDeclineRequest(thread.chatId) },
                                    enabled = !isBusy,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, Color(0xFF3E3E52)),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = Color(0xFF1A1A25),
                                        contentColor = Color.White
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("dm_decline_btn")
                                ) {
                                    Text("Decline", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                                }

                                // BLOCK (Red)
                                Button(
                                    onClick = { onBlockUser(thread.chatId, peer) },
                                    enabled = !isBusy,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = DmDangerRed,
                                        contentColor = Color.White
                                    ),
                                    modifier = Modifier
                                        .weight(0.95f)
                                        .height(48.dp)
                                        .testTag("dm_block_btn")
                                ) {
                                    Icon(Icons.Filled.Block, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(3.dp))
                                    Text("Block", fontWeight = FontWeight.ExtraBold, fontSize = 12.5.sp)
                                }
                            }
                        }
                    }
                }

                isOutgoingPending -> {
                    // Sender locked after sending their 1 introductory message!
                    Surface(
                        color = Color(0xFF18140B),
                        border = BorderStroke(1.dp, DmGold.copy(alpha = 0.48f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dm_waiting_lock_banner")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = null,
                                tint = DmGold,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Message Request sent. Waiting for ${peer.name} to accept...",
                                color = DmGold,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                isDeclined -> {
                    Surface(
                        color = Color(0xFF171720),
                        border = BorderStroke(1.dp, DmBorderSubtle),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "This Message Request was declined. Chat remains locked.",
                            color = DmTextMuted,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp)
                        )
                    }
                }

                isBlocked -> {
                    Surface(
                        color = Color(0xFF231012),
                        border = BorderStroke(1.dp, DmDangerRed.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Messages are permanently blocked for this user.",
                            color = Color(0xFFFCA5A5),
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp)
                        )
                    }
                }

                else -> {
                    // Either Brand New (1 intro request msg allowed; Room Invites disabled) OR Accepted (full unlimited chat)
                    Column(modifier = Modifier.fillMaxWidth()) {
                        if (isBrandNew) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color(0xFF1B150A))
                                    .border(0.8.dp, DmGold.copy(alpha = 0.45f))
                                    .padding(horizontal = 14.dp, vertical = 9.dp)
                                    .testTag("dm_first_request_notice"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Lock,
                                    contentDescription = null,
                                    tint = DmGold,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "Not connected yet — you can send 1 Message Request. Chat unlocks once accepted.",
                                    color = DmGold,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    lineHeight = 15.sp
                                )
                            }
                        }

                        AnimatedVisibility(visible = isAccepted && showEmojiBar) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(DmSurfaceElevated)
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                DmQuickEmojis.forEach { emoji ->
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .clickable { draft = (draft + emoji).take(500) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(text = emoji, fontSize = 22.sp)
                                    }
                                }
                            }
                        }

                        Surface(
                            color = DmSurface,
                            border = BorderStroke(0.8.dp, DmBorderSubtle),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (isAccepted) {
                                    IconButton(
                                        onClick = { showEmojiBar = !showEmojiBar },
                                        modifier = Modifier.testTag("dm_emoji_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.SentimentSatisfiedAlt,
                                            contentDescription = "Emojis",
                                            tint = if (showEmojiBar) DmGold else DmTextMuted
                                        )
                                    }
                                    IconButton(
                                        onClick = onSendRoomInvite,
                                        enabled = !isBusy,
                                        modifier = Modifier.testTag("dm_send_room_invite_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.MeetingRoom,
                                            contentDescription = "Send Room Invite ($activeRoomTitle)",
                                            tint = DmGold
                                        )
                                    }
                                }

                                OutlinedTextField(
                                    value = draft,
                                    onValueChange = { if (it.length <= 500) draft = it },
                                    singleLine = false,
                                    maxLines = 3,
                                    placeholder = {
                                        Text(
                                            text = if (isBrandNew) {
                                                "Write 1 introductory request..."
                                            } else {
                                                "Type a message..."
                                            },
                                            color = DmTextMuted,
                                            fontSize = 13.sp
                                        )
                                    },
                                    shape = RoundedCornerShape(22.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedTextColor = Color.White,
                                        unfocusedTextColor = Color.White,
                                        focusedContainerColor = DmSurfaceElevated,
                                        unfocusedContainerColor = DmSurfaceElevated,
                                        focusedBorderColor = DmGold,
                                        unfocusedBorderColor = DmBorderSubtle
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("dm_message_input")
                                )

                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (draft.isNotBlank() && !isBusy) {
                                                Brush.linearGradient(listOf(DmGold, Color(0xFFD99A1E)))
                                            } else {
                                                Brush.linearGradient(listOf(Color(0xFF282838), Color(0xFF282838)))
                                            }
                                        )
                                        .clickable(enabled = draft.isNotBlank() && !isBusy) {
                                            val textToSend = draft
                                            draft = ""
                                            showEmojiBar = false
                                            onSendMessage(textToSend)
                                        }
                                        .testTag("dm_send_btn"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isBusy) {
                                        CircularProgressIndicator(
                                            strokeWidth = 2.dp,
                                            color = DmObsidian,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.Send,
                                            contentDescription = "Send",
                                            tint = if (draft.isNotBlank()) DmObsidian else DmTextMuted,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun IncomingRequestSenderCard(
    sender: UserProfile,
    introMessage: String
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = DmSurface,
        border = BorderStroke(1.3.dp, DmGold.copy(alpha = 0.65f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dm_incoming_request_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(DmGold.copy(alpha = 0.14f), DmSurface)
                    )
                )
                .padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(DmGold.copy(alpha = 0.2f))
                    .border(1.dp, DmGold, RoundedCornerShape(999.dp))
                    .padding(horizontal = 10.dp, vertical = 3.dp)
            ) {
                Text(
                    text = "NEW MESSAGE REQUEST",
                    color = DmGold,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.8.sp
                )
            }

            SvipAvatarFrame(
                avatar = sender.avatar,
                svipLevel = sender.svipLevel,
                size = 74.dp
            )

            Text(
                text = sender.name,
                color = Color.White,
                fontFamily = OutfitFontFamily,
                fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (sender.svipLevel > 0) {
                    SvipBadgePill(level = sender.svipLevel)
                }
                if (sender.nobilityRank > 0) {
                    NobilityCrestBadge(rankIndex = sender.nobilityRank)
                }
            }

            if (sender.numericId.isNotBlank()) {
                Text(
                    text = "ID: ${sender.numericId}",
                    color = DmGold,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(2.dp))

            // Sender's 1 introductory message
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = DmSurfaceElevated,
                border = BorderStroke(1.dp, DmGoldDim.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "“$introMessage”",
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    lineHeight = 20.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                )
            }
        }
    }
}

@Composable
private fun DmMessageBubble(
    message: PrivateChatMessage,
    isMine: Boolean,
    onJoinRoom: (roomId: String, roomTitle: String) -> Unit
) {
    if (message.messageType == DM_MSG_TYPE_SYSTEM) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(DmGold.copy(alpha = 0.14f))
                    .border(0.8.dp, DmGold.copy(alpha = 0.45f), RoundedCornerShape(999.dp))
                    .padding(horizontal = 12.dp, vertical = 5.dp)
            ) {
                Text(
                    text = message.text,
                    color = DmGold,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
            }
        }
        return
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start
    ) {
        if (message.messageType == DM_MSG_TYPE_ROOM_INVITE && message.inviteRoomId.isNotBlank()) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color(0xFF1E190E),
                border = BorderStroke(1.2.dp, DmGold),
                modifier = Modifier.widthIn(max = 260.dp)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MeetingRoom,
                            contentDescription = null,
                            tint = DmGold,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "LIVE ROOM INVITE",
                            color = DmGold,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.6.sp
                        )
                    }
                    Text(
                        text = message.inviteRoomTitle.ifBlank { "Voice Club Room" },
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "Room ID: ${message.inviteRoomId}",
                        color = DmTextMuted,
                        fontSize = 11.5.sp
                    )
                    Button(
                        onClick = { onJoinRoom(message.inviteRoomId, message.inviteRoomTitle) },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DmGold,
                            contentColor = DmObsidian
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("dm_join_invited_room_${message.inviteRoomId}")
                    ) {
                        Text("Join Room", fontWeight = FontWeight.Black, fontSize = 13.sp)
                    }
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .widthIn(max = 270.dp)
                    .clip(
                        RoundedCornerShape(
                            topStart = 18.dp,
                            topEnd = 18.dp,
                            bottomStart = if (isMine) 18.dp else 4.dp,
                            bottomEnd = if (isMine) 4.dp else 18.dp
                        )
                    )
                    .background(
                        if (isMine) {
                            Brush.horizontalGradient(listOf(DmGold, Color(0xFFE0A932)))
                        } else {
                            Brush.horizontalGradient(listOf(DmSurfaceElevated, DmSurface))
                        }
                    )
                    .border(
                        width = if (isMine) 0.dp else 0.9.dp,
                        color = if (isMine) Color.Transparent else DmBorderSubtle,
                        shape = RoundedCornerShape(
                            topStart = 18.dp,
                            topEnd = 18.dp,
                            bottomStart = if (isMine) 18.dp else 4.dp,
                            bottomEnd = if (isMine) 4.dp else 18.dp
                        )
                    )
                    .padding(horizontal = 13.dp, vertical = 9.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = message.text,
                        color = if (isMine) DmObsidian else Color.White,
                        fontSize = 13.5.sp,
                        fontWeight = if (isMine) FontWeight.SemiBold else FontWeight.Normal,
                        lineHeight = 18.sp
                    )
                    Text(
                        text = formatDmTime(message.createdAtMs),
                        color = if (isMine) Color(0xFF4A3604) else DmTextMuted,
                        fontSize = 9.5.sp,
                        modifier = Modifier.align(Alignment.End)
                    )
                }
            }
        }
    }
}

private fun formatDmTime(ms: Long): String {
    if (ms <= 0L) return ""
    return SimpleDateFormat("hh:mm a", Locale.US).format(Date(ms))
}
