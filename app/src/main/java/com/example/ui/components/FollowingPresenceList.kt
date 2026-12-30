package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.MeetingRoom
import androidx.compose.material.icons.rounded.PersonRemove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.FollowedUserLiveEntry
import com.example.data.UserProfile

/**
 * Reusable live Following list showing each followed user's real-time room presence
 * with a glowing green "Online • In [Room Title] (ID: [RoomId])" badge and one-tap "Join Room".
 */
@Composable
fun FollowingPresenceList(
    entries: List<FollowedUserLiveEntry>,
    onJoinRoom: (roomId: String, roomTitle: String) -> Unit,
    onOpenProfile: (UserProfile) -> Unit,
    onToggleFollow: (UserProfile) -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    if (entries.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF141B2D))
                .border(1.dp, Color(0xFF283450), RoundedCornerShape(16.dp))
                .padding(horizontal = 20.dp, vertical = if (compact) 22.dp else 32.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Rounded.Group,
                    contentDescription = null,
                    tint = Color(0xFF64748B),
                    modifier = Modifier.size(34.dp)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Not following anyone yet",
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = "Follow friends from any Room, Profile Card, or User ID search to see where they are live.",
                    color = Color(0xFF94A3B8),
                    fontSize = 11.5.sp
                )
            }
        }
        return
    }

    val nowMs = System.currentTimeMillis()
    val sorted = entries.sortedWith(
        compareByDescending<FollowedUserLiveEntry> { it.activeRoomId(nowMs).isNotBlank() }
            .thenByDescending { it.isOnlineNow(nowMs) }
            .thenBy { it.effectiveName.lowercase() }
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp)
    ) {
        sorted.forEach { entry ->
            val online = entry.isOnlineNow(nowMs)
            val activeRoomId = entry.activeRoomId(nowMs)
            val activeRoomTitle = entry.activeRoomTitle(nowMs).ifBlank { "Voice Room" }
            val inRoom = online && activeRoomId.isNotBlank()
            val profile = entry.toUserProfile()

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(15.dp))
                    .background(Color(0xFF151C2F))
                    .border(
                        1.dp,
                        if (inRoom) Color(0xFF22C55E).copy(alpha = 0.55f) else Color(0xFF26334D),
                        RoundedCornerShape(15.dp)
                    )
                    .clickable { onOpenProfile(profile) }
                    .padding(horizontal = 11.dp, vertical = 10.dp)
                    .testTag("following_row_${entry.target.targetUid}"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(contentAlignment = Alignment.BottomEnd) {
                    SvipAvatarFrame(
                        avatar = entry.avatarVisual,
                        svipLevel = entry.effectiveSvipLevel,
                        size = if (compact) 38.dp else 44.dp
                    )
                    Box(
                        modifier = Modifier
                            .size(11.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    inRoom -> Color(0xFF22C55E)
                                    online -> Color(0xFFFACC15)
                                    else -> Color(0xFF64748B)
                                }
                            )
                            .border(1.5.dp, Color(0xFF151C2F), CircleShape)
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = entry.effectiveName,
                            color = Color.White,
                            fontSize = if (compact) 13.sp else 14.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (entry.effectiveSvipLevel > 0) {
                            SvipBadgePill(level = entry.effectiveSvipLevel, compact = true)
                        }
                    }
                    if (entry.effectiveNumericId.isNotBlank()) {
                        Text(
                            text = "ID: ${entry.effectiveNumericId}",
                            color = Color(0xFF94A3B8),
                            fontSize = 10.5.sp
                        )
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    when {
                        inRoom -> {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(99.dp))
                                    .background(Color(0xFF22C55E).copy(alpha = 0.16f))
                                    .border(1.dp, Color(0xFF22C55E).copy(alpha = 0.65f), RoundedCornerShape(99.dp))
                                    .padding(horizontal = 7.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF4ADE80))
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = "Online • In $activeRoomTitle (ID: $activeRoomId)",
                                    color = Color(0xFF86EFAC),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        online -> {
                            Text(
                                text = "Online in Lobby",
                                color = Color(0xFFFDE68A),
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        else -> {
                            Text(
                                text = "Offline",
                                color = Color(0xFF64748B),
                                fontSize = 10.5.sp
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(6.dp))

                if (inRoom) {
                    Button(
                        onClick = { onJoinRoom(activeRoomId, activeRoomTitle) },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF16A34A),
                            contentColor = Color.White
                        ),
                        modifier = Modifier.testTag("following_join_room_$activeRoomId")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MeetingRoom,
                            contentDescription = "Join Room",
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Join",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                } else {
                    IconButton(
                        onClick = { onToggleFollow(profile) },
                        modifier = Modifier.testTag("following_unfollow_${entry.target.targetUid}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PersonRemove,
                            contentDescription = "Unfollow ${entry.effectiveName}",
                            tint = Color(0xFF94A3B8),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}
