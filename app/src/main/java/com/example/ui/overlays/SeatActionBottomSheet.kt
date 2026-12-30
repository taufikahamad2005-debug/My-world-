package com.example.ui.overlays

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Chair
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PersonRemove
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.UserProfile
import com.example.data.VoiceSeat
import com.example.data.nobilityRankForIndex
import com.example.data.svipTierForLevel
import com.example.ui.components.NobilityCrestBadge
import com.example.ui.components.SvipAvatarFrame
import com.example.ui.components.SvipBadgePill
import com.example.ui.components.UserAvatarCircle
import com.example.ui.theme.ClubGreenOnline
import com.example.ui.theme.OutfitFontFamily

private val ObsidianBg = Color(0xFF0D0D12)
private val ObsidianCard = Color(0xFF15151E)
private val GoldPrimary = Color(0xFFF5C451)
private val GoldBright = Color(0xFFFFE082)
private val GoldDark = Color(0xFF8C6214)

/**
 * Sleek dark-obsidian & gold (`#0D0D12` & `#F5C451`) mic seat action sheet
 * tailored to Regular Users vs Room Host / Room Owner / Super Admin.
 */
@Composable
fun SeatActionBottomSheet(
    seat: VoiceSeat,
    currentUid: String,
    canModerate: Boolean,
    isHostMuted: Boolean,
    isMySeatMuted: Boolean,
    isFollowingOccupant: Boolean,
    onDismiss: () -> Unit,
    onTakeSeat: (Int) -> Unit,
    onToggleSeatLock: (Int) -> Unit,
    onToggleMyMute: () -> Unit,
    onLeaveMySeat: () -> Unit,
    onViewProfile: (UserProfile, Int) -> Unit,
    onSendGift: (UserProfile) -> Unit,
    onToggleFollow: (UserProfile) -> Unit,
    onMessageRequest: (UserProfile) -> Unit,
    onToggleHostMuteSeat: (Int) -> Unit,
    onRemoveFromSeat: (Int) -> Unit,
    onRemoveAndLockSeat: (Int) -> Unit,
    isTargetSuperAdmin: Boolean = false,
    onKickFromRoom: (UserProfile, Int?) -> Unit = { _, _ -> },
    onBanFromRoom: (UserProfile, Int?) -> Unit = { _, _ -> }
) {
    BackHandler { onDismiss() }

    val occupant = seat.occupant
    val isSelfSeat = occupant != null && occupant.id == currentUid
    val isEffectivelyMuted = if (isSelfSeat) (isMySeatMuted || isHostMuted) else (seat.isMuted || isHostMuted)
    val occupantSvip = occupant?.svipLevel ?: 0
    val occupantNobility = occupant?.nobilityRank ?: 0

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x9904040A))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            ),
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
            color = ObsidianBg,
            tonalElevation = 0.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .border(
                    width = 1.2.dp,
                    brush = Brush.verticalGradient(
                        listOf(GoldPrimary.copy(alpha = 0.85f), GoldDark.copy(alpha = 0.25f), Color.Transparent)
                    ),
                    shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .navigationBarsPadding()
                .testTag("seat_action_sheet")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF1A160B), ObsidianBg, Color(0xFF0A0A0F))
                        )
                    )
                    .padding(horizontal = 18.dp, vertical = 14.dp)
            ) {
                // Drag indicator bar
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .width(42.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(99.dp))
                        .background(GoldPrimary.copy(alpha = 0.45f))
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Header Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (occupant != null) {
                        Box(contentAlignment = Alignment.Center) {
                            if (occupantSvip > 0) {
                                SvipAvatarFrame(
                                    avatar = occupant.avatar,
                                    svipLevel = occupantSvip,
                                    size = 50.dp
                                )
                            } else {
                                UserAvatarCircle(
                                    avatar = occupant.avatar.copy(
                                        ringColor = nobilityRankForIndex(occupantNobility)?.glowColor ?: GoldPrimary
                                    ),
                                    size = 50.dp,
                                    borderWidth = 2.dp
                                )
                            }
                            if (isEffectivelyMuted) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .size(18.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFFEF4444))
                                        .border(1.2.dp, Color.White, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.MicOff,
                                        contentDescription = "Muted",
                                        tint = Color.White,
                                        modifier = Modifier.size(11.dp)
                                    )
                                }
                            }
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.radialGradient(
                                        listOf(Color(0xFF2B220C), ObsidianCard)
                                    )
                                )
                                .border(
                                    width = 1.6.dp,
                                    brush = Brush.linearGradient(listOf(GoldBright, GoldPrimary, GoldDark)),
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (seat.isLocked) Icons.Filled.Lock else Icons.Filled.Chair,
                                contentDescription = if (seat.isLocked) "Locked Seat" else "Open Seat",
                                tint = GoldPrimary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(GoldPrimary.copy(alpha = 0.16f))
                                    .border(0.8.dp, GoldPrimary.copy(alpha = 0.55f), RoundedCornerShape(6.dp))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = if (seat.seatNumber == 1) "HOST • #1" else "SEAT #${seat.seatNumber}",
                                    color = GoldPrimary,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = OutfitFontFamily
                                )
                            }
                            if (seat.isLocked && occupant == null) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(Color(0xFF422006))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = "LOCKED",
                                        color = GoldBright,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            } else if (occupant != null && isEffectivelyMuted) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(Color(0xFF7F1D1D))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = if (isHostMuted) "HOST MUTED" else "MUTED",
                                        color = Color(0xFFFCA5A5),
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            } else if (occupant != null && seat.isSpeaking) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(Color(0xFF064E3B))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = "SPEAKING",
                                        color = Color(0xFF6EE7B7),
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(3.dp))

                        Text(
                            text = when {
                                occupant != null && isSelfSeat -> "${occupant.name} (You)"
                                occupant != null -> occupant.name
                                seat.isLocked -> "Locked Mic Seat"
                                else -> "Open Mic Seat"
                            },
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = OutfitFontFamily,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        if (occupant != null) {
                            Spacer(modifier = Modifier.height(3.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                if (occupantSvip > 0) {
                                    SvipBadgePill(level = occupantSvip, compact = true)
                                }
                                if (occupantNobility > 0) {
                                    NobilityCrestBadge(rankIndex = occupantNobility, compact = true)
                                }
                                if (occupant.numericId.isNotBlank()) {
                                    Text(
                                        text = "ID: ${occupant.numericId}",
                                        color = Color(0xFF9CA3AF),
                                        fontSize = 10.5.sp
                                    )
                                }
                            }
                        } else {
                            Text(
                                text = if (seat.isLocked) "Unlock required before listeners can join" else "Tap below to join the live stage",
                                color = Color(0xFF9CA3AF),
                                fontSize = 11.5.sp
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("seat_action_close")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Close seat actions",
                            tint = Color(0xFFCBD5E1),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Role-tailored action buttons
                when {
                    // Case 1: Empty seat
                    occupant == null -> {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            if (!seat.isLocked) {
                                GoldPrimaryActionButton(
                                    icon = Icons.Filled.Mic,
                                    label = "Take Mic Seat",
                                    subtitle = "Join Seat #${seat.seatNumber} & enable mic",
                                    testTag = "seat_action_take",
                                    onClick = {
                                        onDismiss()
                                        onTakeSeat(seat.seatNumber)
                                    }
                                )
                            }

                            if (canModerate) {
                                ObsidianActionButton(
                                    icon = if (seat.isLocked) Icons.Filled.LockOpen else Icons.Filled.Lock,
                                    label = if (seat.isLocked) "Unlock Seat" else "Lock Seat",
                                    tint = if (seat.isLocked) ClubGreenOnline else GoldPrimary,
                                    borderColor = if (seat.isLocked) ClubGreenOnline.copy(alpha = 0.65f) else GoldPrimary.copy(alpha = 0.65f),
                                    testTag = if (seat.isLocked) "seat_action_unlock" else "seat_action_lock",
                                    onClick = {
                                        onDismiss()
                                        onToggleSeatLock(seat.seatNumber)
                                    }
                                )
                            }
                        }
                    }

                    // Case 2: Occupied by current user
                    isSelfSeat -> {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            GoldPrimaryActionButton(
                                icon = if (isEffectivelyMuted) Icons.Filled.Mic else Icons.Filled.MicOff,
                                label = if (isEffectivelyMuted) "Unmute My Mic" else "Mute My Mic",
                                subtitle = if (isHostMuted) "Muted by Host/Admin" else if (isEffectivelyMuted) "Tap to go live on Seat #${seat.seatNumber}" else "Tap to mute your mic",
                                accentColors = if (isEffectivelyMuted) {
                                    listOf(Color(0xFF10B981), Color(0xFF047857))
                                } else {
                                    listOf(Color(0xFFEF4444), Color(0xFF991B1B))
                                },
                                textColor = Color.White,
                                testTag = "seat_action_self_mute",
                                onClick = {
                                    onDismiss()
                                    onToggleMyMute()
                                }
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                ObsidianActionButton(
                                    icon = Icons.Filled.Person,
                                    label = "View Profile",
                                    tint = GoldBright,
                                    borderColor = GoldPrimary.copy(alpha = 0.45f),
                                    testTag = "seat_action_profile",
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        onDismiss()
                                        onViewProfile(occupant, seat.seatNumber)
                                    }
                                )
                                ObsidianActionButton(
                                    icon = Icons.Rounded.KeyboardArrowDown,
                                    label = "Leave Seat",
                                    tint = Color(0xFFFCA5A5),
                                    borderColor = Color(0xFFEF4444).copy(alpha = 0.55f),
                                    testTag = "seat_action_leave",
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        onDismiss()
                                        onLeaveMySeat()
                                    }
                                )
                            }
                        }
                    }

                    // Case 3: Occupied by another user
                    else -> {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            // Top row: View 3D Profile & Send Gift
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                ObsidianActionButton(
                                    icon = Icons.Filled.Person,
                                    label = "View 3D Profile",
                                    tint = Color.White,
                                    borderColor = GoldPrimary.copy(alpha = 0.45f),
                                    testTag = "seat_action_profile",
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        onDismiss()
                                        onViewProfile(occupant, seat.seatNumber)
                                    }
                                )
                                GoldCompactActionButton(
                                    icon = Icons.Filled.CardGiftcard,
                                    label = "Send Gift",
                                    testTag = "seat_action_gift",
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        onDismiss()
                                        onSendGift(occupant)
                                    }
                                )
                            }

                            // Second row: Follow & Message Request
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                ObsidianActionButton(
                                    icon = if (isFollowingOccupant) Icons.Rounded.Check else Icons.Filled.PersonAdd,
                                    label = if (isFollowingOccupant) "Following" else "Follow",
                                    tint = if (isFollowingOccupant) ClubGreenOnline else GoldBright,
                                    borderColor = if (isFollowingOccupant) ClubGreenOnline.copy(alpha = 0.55f) else GoldPrimary.copy(alpha = 0.4f),
                                    testTag = "seat_action_follow",
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        onToggleFollow(occupant)
                                    }
                                )
                                ObsidianActionButton(
                                    icon = Icons.Outlined.ChatBubbleOutline,
                                    label = "Message",
                                    tint = Color(0xFF93C5FD),
                                    borderColor = Color(0xFF3B82F6).copy(alpha = 0.45f),
                                    testTag = "seat_action_message",
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        onDismiss()
                                        onMessageRequest(occupant)
                                    }
                                )
                            }

                            // Host / Room Owner / Super Admin moderation controls
                            if (canModerate) {
                                Spacer(modifier = Modifier.height(2.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Shield,
                                        contentDescription = null,
                                        tint = GoldPrimary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "HOST / ADMIN CONTROLS",
                                        color = GoldPrimary,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 0.8.sp
                                    )
                                    val svipTier = svipTierForLevel(occupantSvip)
                                    if (svipTier != null && occupantSvip >= 7) {
                                        Text(
                                            text = "• ${svipTier.label} Shield",
                                            color = svipTier.glowColor,
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }

                                ObsidianActionButton(
                                    icon = if (isHostMuted) Icons.Filled.Mic else Icons.Filled.MicOff,
                                    label = if (isHostMuted) "Unmute User's Mic" else "Mute User's Mic",
                                    tint = if (isHostMuted) ClubGreenOnline else Color(0xFFFCA5A5),
                                    borderColor = if (isHostMuted) ClubGreenOnline.copy(alpha = 0.6f) else Color(0xFFEF4444).copy(alpha = 0.6f),
                                    testTag = "seat_action_mute",
                                    onClick = {
                                        onDismiss()
                                        onToggleHostMuteSeat(seat.seatNumber)
                                    }
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    ObsidianActionButton(
                                        icon = Icons.Filled.PersonRemove,
                                        label = "Remove",
                                        tint = Color(0xFFF87171),
                                        borderColor = Color(0xFFDC2626).copy(alpha = 0.65f),
                                        testTag = "seat_action_remove",
                                        modifier = Modifier.weight(1f),
                                        onClick = {
                                            onDismiss()
                                            onRemoveFromSeat(seat.seatNumber)
                                        }
                                    )
                                    ObsidianActionButton(
                                        icon = Icons.Filled.Lock,
                                        label = "Lock Seat",
                                        tint = GoldBright,
                                        borderColor = GoldPrimary.copy(alpha = 0.7f),
                                        testTag = "seat_action_remove_lock",
                                        modifier = Modifier.weight(1f),
                                        onClick = {
                                            onDismiss()
                                            onRemoveAndLockSeat(seat.seatNumber)
                                        }
                                    )
                                }

                                if (isTargetSuperAdmin) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(Color(0xFF281F0A))
                                            .border(1.dp, GoldPrimary.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
                                            .padding(horizontal = 10.dp, vertical = 7.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Shield,
                                            contentDescription = "Super Admin protected",
                                            tint = GoldBright,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = "Super Admin is immune to Kick & Ban",
                                            color = GoldBright,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                } else {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        ObsidianActionButton(
                                            icon = Icons.Filled.PersonRemove,
                                            label = "Kick Room",
                                            tint = Color(0xFFFDBA74),
                                            borderColor = Color(0xFFEA580C).copy(alpha = 0.7f),
                                            testTag = "seat_action_kick_room",
                                            modifier = Modifier.weight(1f),
                                            onClick = {
                                                onDismiss()
                                                onKickFromRoom(occupant, seat.seatNumber)
                                            }
                                        )
                                        ObsidianActionButton(
                                            icon = Icons.Filled.Lock,
                                            label = "Ban Room",
                                            tint = Color(0xFFFCA5A5),
                                            borderColor = Color(0xFFEF4444).copy(alpha = 0.85f),
                                            testTag = "seat_action_ban_room",
                                            modifier = Modifier.weight(1f),
                                            onClick = {
                                                onDismiss()
                                                onBanFromRoom(occupant, seat.seatNumber)
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
            }
        }
    }
}

@Composable
private fun GoldPrimaryActionButton(
    icon: ImageVector,
    label: String,
    subtitle: String,
    testTag: String,
    onClick: () -> Unit,
    accentColors: List<Color> = listOf(GoldBright, GoldPrimary, Color(0xFFD99B1E)),
    textColor: Color = Color(0xFF1A1204)
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Brush.horizontalGradient(accentColors))
            .semantics {
                role = Role.Button
                contentDescription = label
            }
            .clickable(onClick = onClick)
            .testTag(testTag)
            .padding(horizontal = 16.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = textColor,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Column(horizontalAlignment = Alignment.Start) {
            Text(
                text = label,
                color = textColor,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.ExtraBold,
                fontFamily = OutfitFontFamily
            )
            Text(
                text = subtitle,
                color = textColor.copy(alpha = 0.8f),
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun GoldCompactActionButton(
    icon: ImageVector,
    label: String,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Brush.horizontalGradient(listOf(GoldBright, GoldPrimary, Color(0xFFD99B1E))))
            .semantics {
                role = Role.Button
                contentDescription = label
            }
            .clickable(onClick = onClick)
            .testTag(testTag)
            .padding(horizontal = 10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color(0xFF1A1204),
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            color = Color(0xFF1A1204),
            fontSize = 12.5.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ObsidianActionButton(
    icon: ImageVector,
    label: String,
    tint: Color,
    borderColor: Color,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(ObsidianCard)
            .border(1.dp, borderColor, RoundedCornerShape(14.dp))
            .semantics {
                role = Role.Button
                contentDescription = label
            }
            .clickable(onClick = onClick)
            .testTag(testTag)
            .padding(horizontal = 10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            color = Color.White,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
