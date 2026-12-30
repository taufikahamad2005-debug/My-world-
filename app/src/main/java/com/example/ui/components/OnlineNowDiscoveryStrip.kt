package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MeetingRoom
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.GlobalPresenceRecord
import com.example.data.UserProfile
import com.example.data.resolveEffectiveFrameId
import com.example.ui.theme.ClubGoldBright
import com.example.ui.theme.ClubGreenOnline

private val ObsidianSurface = Color(0xFF0D0D12)
private val ObsidianCard = Color(0xFF15151E)
private val GoldPrimary = Color(0xFFF5C451)
private val GoldBorder = Color(0xFF4A3A14)

/**
 * Horizontal scrollable "Online Now" discovery strip for the Lobby header.
 * Synced in real time from `/presence/{uid}` where `isOnline == true`.
 * Shows each active user's circular DP with their equipped VIP Avatar Frame,
 * pulsing green online dot, username, and live status pill ("In Room" / "Online").
 */
@Composable
fun OnlineNowDiscoveryStrip(
    onlinePresence: Map<String, GlobalPresenceRecord>,
    currentUid: String,
    onJoinRoom: (roomId: String, roomTitle: String) -> Unit,
    onOpenProfile: (UserProfile) -> Unit,
    officialResellerUids: Set<String> = emptySet(),
    modifier: Modifier = Modifier
) {
    val nowMs = System.currentTimeMillis()
    val activeUsers = remember(onlinePresence, nowMs / 30_000L) {
        onlinePresence.values
            .filter { it.isEffectivelyOnline(nowMs) }
            .sortedWith(
                compareByDescending<GlobalPresenceRecord> { it.currentRoomId.isNotBlank() }
                    .thenByDescending { it.userId != currentUid }
                    .thenByDescending { it.svipLevel }
                    .thenBy { it.nickname.lowercase() }
            )
    }

    if (activeUsers.isEmpty()) return

    var selectedInRoomUser by remember { mutableStateOf<GlobalPresenceRecord?>(null) }

    val pulseTransition = rememberInfiniteTransition(label = "online_now_pulse")
    val dotPulse by pulseTransition.animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "online_dot_alpha"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 2.dp)
            .testTag("online_now_discovery_strip")
    ) {
        // Section header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .alpha(dotPulse)
                        .clip(CircleShape)
                        .background(ClubGreenOnline)
                )
                Text(
                    text = "Online Now",
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            Surface(
                shape = RoundedCornerShape(999.dp),
                color = ObsidianCard,
                modifier = Modifier.border(1.dp, GoldBorder, RoundedCornerShape(999.dp))
            ) {
                Text(
                    text = "${activeUsers.size} Live",
                    color = GoldPrimary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                )
            }
        }

        // Scrollable strip of online users
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(activeUsers, key = { it.userId }) { user ->
                val isInRoom = user.currentRoomId.isNotBlank()
                val isReseller = user.userId in officialResellerUids
                val effectiveFrame = resolveEffectiveFrameId(user.equippedFrame, isReseller)
                val profile = user.toUserProfile().copy(
                    isOfficialReseller = isReseller,
                    equippedFrame = effectiveFrame
                )

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .width(72.dp)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (isInRoom) {
                                Brush.verticalGradient(
                                    listOf(Color(0xFF1D180B), ObsidianSurface)
                                )
                            } else {
                                Brush.verticalGradient(
                                    listOf(ObsidianCard, ObsidianSurface)
                                )
                            }
                        )
                        .border(
                            width = 1.dp,
                            color = if (isInRoom) GoldPrimary.copy(alpha = 0.45f) else Color(0xFF232635),
                            shape = RoundedCornerShape(14.dp)
                        )
                        .clickable {
                            if (isInRoom) {
                                selectedInRoomUser = user
                            } else {
                                onOpenProfile(profile)
                            }
                        }
                        .padding(horizontal = 4.dp, vertical = 7.dp)
                        .testTag("online_user_chip_${user.userId}")
                ) {
                    // Avatar with VIP frame + green online indicator dot
                    Box(
                        modifier = Modifier.size(56.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        VipEquippedAvatarFrame(
                            avatar = profile.avatar,
                            equippedFrameId = effectiveFrame,
                            svipLevel = user.svipLevel,
                            size = 42.dp
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .offset(x = (-3).dp, y = (-3).dp)
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(ClubGreenOnline)
                                .border(1.8.dp, ObsidianSurface, CircleShape)
                        )
                    }

                    Spacer(modifier = Modifier.height(3.dp))

                    Text(
                        text = user.nickname.ifBlank { "Player" },
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(3.dp))

                    // Live status pill: glowing gold "In Room" vs subtle "Online"
                    Box(
                        modifier = Modifier
                            .then(
                                if (isInRoom) {
                                    Modifier.shadow(
                                        elevation = 5.dp,
                                        shape = RoundedCornerShape(999.dp),
                                        ambientColor = GoldPrimary,
                                        spotColor = GoldPrimary
                                    )
                                } else {
                                    Modifier
                                }
                            )
                            .clip(RoundedCornerShape(999.dp))
                            .background(
                                if (isInRoom) GoldPrimary.copy(alpha = 0.2f)
                                else ClubGreenOnline.copy(alpha = 0.16f)
                            )
                            .border(
                                width = 0.8.dp,
                                color = if (isInRoom) GoldPrimary else ClubGreenOnline.copy(alpha = 0.6f),
                                shape = RoundedCornerShape(999.dp)
                            )
                            .padding(horizontal = 6.dp, vertical = 1.5.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (isInRoom) "In Room" else "Online",
                            color = if (isInRoom) ClubGoldBright else Color(0xFF4ADE80),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }

    // Quick Action Menu when tapping a user currently inside a Voice Room
    val target = selectedInRoomUser
    if (target != null) {
        val targetIsReseller = target.userId in officialResellerUids
        val targetEffectiveFrame = resolveEffectiveFrameId(target.equippedFrame, targetIsReseller)
        OnlineInRoomActionDialog(
            user = target,
            isOfficialReseller = targetIsReseller,
            effectiveFrameId = targetEffectiveFrame,
            onDismiss = { selectedInRoomUser = null },
            onJoinRoom = {
                val roomId = target.currentRoomId
                val roomTitle = target.currentRoomTitle.ifBlank { "Voice Room" }
                selectedInRoomUser = null
                onJoinRoom(roomId, roomTitle)
            },
            onViewProfile = {
                val profile = target.toUserProfile().copy(
                    isOfficialReseller = targetIsReseller,
                    equippedFrame = targetEffectiveFrame
                )
                selectedInRoomUser = null
                onOpenProfile(profile)
            }
        )
    }
}

@Composable
private fun OnlineInRoomActionDialog(
    user: GlobalPresenceRecord,
    isOfficialReseller: Boolean,
    effectiveFrameId: String,
    onDismiss: () -> Unit,
    onJoinRoom: () -> Unit,
    onViewProfile: () -> Unit
) {
    val profile = user.toUserProfile()
    val roomLabel = user.currentRoomTitle.ifBlank { "Room ${user.currentRoomId}" }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = true)
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = ObsidianSurface,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.2.dp, GoldPrimary.copy(alpha = 0.65f), RoundedCornerShape(22.dp))
                .testTag("online_user_action_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF1D1709), ObsidianSurface)
                        )
                    )
                    .padding(horizontal = 20.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(contentAlignment = Alignment.BottomEnd) {
                    VipEquippedAvatarFrame(
                        avatar = profile.avatar,
                        equippedFrameId = effectiveFrameId,
                        svipLevel = user.svipLevel,
                        size = 64.dp
                    )
                    Box(
                        modifier = Modifier
                            .offset(x = (-4).dp, y = (-4).dp)
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(ClubGreenOnline)
                            .border(2.dp, ObsidianSurface, CircleShape)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = user.nickname.ifBlank { "Player" },
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (isOfficialReseller) {
                    Spacer(modifier = Modifier.height(4.dp))
                    SecondaryResellerNamePlate(compact = true)
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "Currently live in $roomLabel",
                    color = GoldPrimary,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(18.dp))

                Button(
                    onClick = onJoinRoom,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = GoldPrimary,
                        contentColor = ObsidianSurface
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("online_action_join_room_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MeetingRoom,
                        contentDescription = null,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Join Their Room",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedButton(
                    onClick = onViewProfile,
                    shape = RoundedCornerShape(14.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("online_action_view_profile_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Person,
                        contentDescription = null,
                        tint = GoldPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "View 3D Profile",
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
