package com.example.ui.overlays

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.MeetingRoom
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AvatarVisual
import com.example.data.LeaderboardEntry
import com.example.data.LeaderboardScope
import com.example.data.LeaderboardTimeframe
import com.example.data.UserProfile
import com.example.data.formatLeaderboardDiamonds
import com.example.data.nobilityRankForIndex
import com.example.data.resolveEffectiveFrameId
import com.example.ui.components.NobilityCrestBadge
import com.example.ui.components.SecondaryResellerNamePlate
import com.example.ui.components.SvipAvatarFrame
import com.example.ui.components.SvipBadgePill
import com.example.ui.components.UserAvatarCircle
import com.example.ui.components.VipEquippedAvatarFrame
import com.example.ui.theme.OutfitFontFamily

private val LbObsidian = Color(0xFF0D0D12)
private val LbCardBg = Color(0xFF15151F)
private val LbGold = Color(0xFFF5C451)
private val LbGoldBright = Color(0xFFFFE58F)
private val LbGoldDeep = Color(0xFF9E6B12)
private val LbSilver = Color(0xFFCBD5E1)
private val LbBronze = Color(0xFFCD7F32)

/**
 * Compact dark-obsidian & gold "Top 3" pill for the top-left of the Voice Room header,
 * displaying overlapping circular avatars with #1 Gold, #2 Silver, and #3 Bronze crown rings.
 */
@Composable
fun RoomTop3GiftersPill(
    topGifters: List<LeaderboardEntry>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val slotColors = listOf(LbGold, LbSilver, LbBronze)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .shadow(8.dp, RoundedCornerShape(22.dp), ambientColor = LbGold, spotColor = LbGold)
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.horizontalGradient(
                    listOf(Color(0xEE181409), Color(0xEE0D0D12))
                )
            )
            .border(1.1.dp, LbGold.copy(alpha = 0.72f), RoundedCornerShape(22.dp))
            .semantics {
                role = Role.Button
                contentDescription = "Open Top 3 Room Gifters Leaderboard"
            }
            .clickable(onClick = onClick)
            .testTag("room_top3_gifters_pill")
            .padding(start = 5.dp, end = 9.dp, top = 3.dp, bottom = 3.dp)
    ) {
        // Overlapping 3 circular avatar slots (#1 Gold, #2 Silver, #3 Bronze)
        Box(
            modifier = Modifier
                .width(56.dp)
                .height(26.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            for (rankIdx in 2 downTo 0) {
                val entry = topGifters.getOrNull(rankIdx)
                val ringColor = slotColors[rankIdx]
                val xOffset = (rankIdx * 15).dp
                Box(
                    modifier = Modifier
                        .offset(x = xOffset)
                        .size(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (entry != null) {
                        UserAvatarCircle(
                            avatar = AvatarVisual(
                                initials = entry.initials.ifBlank { entry.name.take(2).uppercase() },
                                gradientStart = Color(entry.avatarStartHex),
                                gradientEnd = Color(entry.avatarEndHex),
                                ringColor = ringColor,
                                photoURL = entry.photoURL
                            ),
                            size = 22.dp,
                            borderWidth = 1.6.dp
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF1A1922))
                                .border(1.4.dp, ringColor.copy(alpha = 0.65f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${rankIdx + 1}",
                                color = ringColor,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }
                    if (rankIdx == 0) {
                        Text(
                            text = "👑",
                            fontSize = 8.sp,
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .offset(y = (-5).dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.width(4.dp))

        Text(
            text = "Top 3",
            color = LbGold,
            fontFamily = OutfitFontFamily,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            softWrap = false
        )
    }
}

/**
 * Full-screen dark-obsidian & gold (`#0D0D12` & `#F5C451`) Royal Podium & Ranking Modal.
 */
@Composable
fun LeaderboardModal(
    roomTitle: String,
    scope: LeaderboardScope,
    timeframe: LeaderboardTimeframe,
    entries: List<LeaderboardEntry>,
    currentUid: String,
    onSelectScope: (LeaderboardScope) -> Unit,
    onSelectTimeframe: (LeaderboardTimeframe) -> Unit,
    onOpenProfile: (UserProfile) -> Unit,
    onDismiss: () -> Unit,
    officialResellerUids: Set<String> = emptySet()
) {
    BackHandler { onDismiss() }

    val top1 = entries.getOrNull(0)
    val top2 = entries.getOrNull(1)
    val top3 = entries.getOrNull(2)
    val restEntries = if (entries.size > 3) entries.drop(3) else emptyList()
    val myRankIndex = entries.indexOfFirst { it.uid == currentUid }
    val myEntry = if (myRankIndex >= 0) entries[myRankIndex] else null

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(LbObsidian)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
            .testTag("leaderboard_modal")
    ) {
        // Ambient dark-gold radial glow backdrop
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        LbGold.copy(alpha = 0.22f),
                        Color(0xFF4A3107).copy(alpha = 0.14f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.5f, size.height * 0.18f),
                    radius = size.width * 0.72f
                ),
                radius = size.width * 0.72f,
                center = Offset(size.width * 0.5f, size.height * 0.18f)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.statusBars)
                .navigationBarsPadding()
        ) {
            // Top Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(listOf(Color(0xFF3E2D0C), LbCardBg))
                            )
                            .border(1.4.dp, LbGold, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.EmojiEvents,
                            contentDescription = null,
                            tint = LbGold,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Top Gifters",
                            color = LbGoldBright,
                            fontFamily = OutfitFontFamily,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = if (scope == LeaderboardScope.ROOM) roomTitle else "All Voice Club Rooms",
                            color = Color(0xFF9CA3AF),
                            fontSize = 11.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("leaderboard_close_btn")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Close Leaderboard",
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            // Scope Segmented Toggle: This Room vs Global
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF14141D))
                    .border(1.dp, LbGold.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                LeaderboardScope.entries.forEach { tabScope ->
                    val selected = scope == tabScope
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (selected) {
                                    Brush.horizontalGradient(listOf(LbGoldBright, LbGold, Color(0xFFD99B1E)))
                                } else {
                                    Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
                                }
                            )
                            .clickable { onSelectScope(tabScope) }
                            .testTag("lb_scope_${tabScope.name.lowercase()}")
                    ) {
                        Icon(
                            imageVector = if (tabScope == LeaderboardScope.ROOM) {
                                Icons.Filled.MeetingRoom
                            } else {
                                Icons.Filled.Public
                            },
                            contentDescription = null,
                            tint = if (selected) Color(0xFF1A1204) else Color(0xFFCBD5E1),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = tabScope.label,
                            color = if (selected) Color(0xFF1A1204) else Color(0xFFCBD5E1),
                            fontFamily = OutfitFontFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Timeframe Tabs: Today (Daily) vs This Week (Weekly)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LeaderboardTimeframe.entries.forEach { tf ->
                    val selected = timeframe == tf
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(99.dp))
                            .background(if (selected) Color(0xFF2B210B) else Color(0xFF13131B))
                            .border(
                                width = if (selected) 1.3.dp else 0.8.dp,
                                color = if (selected) LbGold else Color(0xFF2D2D3D),
                                shape = RoundedCornerShape(99.dp)
                            )
                            .clickable { onSelectTimeframe(tf) }
                            .testTag("lb_timeframe_${tf.name.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (tf == LeaderboardTimeframe.DAILY) "Today (Daily)" else "This Week (Weekly)",
                            color = if (selected) LbGoldBright else Color(0xFF9CA3AF),
                            fontSize = 12.sp,
                            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Scrollable Podium + Ranked List
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Royal Top 3 Podium
                item(key = "royal_podium") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp, bottom = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        PodiumCard(
                            rank = 2,
                            entry = top2,
                            accentColor = LbSilver,
                            topGradient = listOf(Color(0xFF273041), Color(0xFF14151E)),
                            avatarSize = 52.dp,
                            extraTopPad = 14.dp,
                            isOfficialReseller = top2?.uid in officialResellerUids,
                            onTap = { entry ->
                                val isRes = entry.uid in officialResellerUids
                                onOpenProfile(
                                    entry.toUserProfile("#2 Top Gifter").copy(
                                        isOfficialReseller = isRes,
                                        equippedFrame = resolveEffectiveFrameId(entry.equippedFrame, isRes)
                                    )
                                )
                            },
                            modifier = Modifier.weight(1f)
                        )
                        PodiumCard(
                            rank = 1,
                            entry = top1,
                            accentColor = LbGold,
                            topGradient = listOf(Color(0xFF3E2C0A), Color(0xFF1A140B)),
                            avatarSize = 64.dp,
                            extraTopPad = 0.dp,
                            isOfficialReseller = top1?.uid in officialResellerUids,
                            onTap = { entry ->
                                val isRes = entry.uid in officialResellerUids
                                onOpenProfile(
                                    entry.toUserProfile("#1 Top Gifter").copy(
                                        isOfficialReseller = isRes,
                                        equippedFrame = resolveEffectiveFrameId(entry.equippedFrame, isRes)
                                    )
                                )
                            },
                            modifier = Modifier.weight(1.12f)
                        )
                        PodiumCard(
                            rank = 3,
                            entry = top3,
                            accentColor = LbBronze,
                            topGradient = listOf(Color(0xFF332010), Color(0xFF14131B)),
                            avatarSize = 52.dp,
                            extraTopPad = 20.dp,
                            isOfficialReseller = top3?.uid in officialResellerUids,
                            onTap = { entry ->
                                val isRes = entry.uid in officialResellerUids
                                onOpenProfile(
                                    entry.toUserProfile("#3 Top Gifter").copy(
                                        isOfficialReseller = isRes,
                                        equippedFrame = resolveEffectiveFrameId(entry.equippedFrame, isRes)
                                    )
                                )
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                if (entries.isEmpty()) {
                    item(key = "empty_lb") {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(LbCardBg)
                                .border(1.dp, LbGold.copy(alpha = 0.28f), RoundedCornerShape(18.dp))
                                .padding(horizontal = 24.dp, vertical = 28.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.EmojiEvents,
                                contentDescription = null,
                                tint = LbGold.copy(alpha = 0.8f),
                                modifier = Modifier.size(40.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "No gifts sent yet",
                                color = Color.White,
                                fontFamily = OutfitFontFamily,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Send a diamond gift inside any voice room to claim the #1 Golden Crown!",
                                color = Color(0xFF9CA3AF),
                                fontSize = 12.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else if (restEntries.isNotEmpty()) {
                    itemsIndexed(restEntries, key = { idx, item -> "${item.uid}_${idx + 4}" }) { idx, entry ->
                        val rank = idx + 4
                        val isRes = entry.uid in officialResellerUids
                        LeaderboardRowCard(
                            rank = rank,
                            entry = entry,
                            isCurrentUser = entry.uid == currentUid,
                            isOfficialReseller = isRes,
                            onClick = {
                                onOpenProfile(
                                    entry.toUserProfile("#$rank Gifter").copy(
                                        isOfficialReseller = isRes,
                                        equippedFrame = resolveEffectiveFrameId(entry.equippedFrame, isRes)
                                    )
                                )
                            }
                        )
                    }
                }
            }

            // Sticky "Your Rank" footer bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(listOf(Color(0xFF1A160B), LbObsidian))
                    )
                    .border(
                        width = 1.dp,
                        color = LbGold.copy(alpha = 0.35f),
                        shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)
                    )
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(LbGold.copy(alpha = 0.16f))
                            .border(0.8.dp, LbGold.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 9.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = if (myRankIndex >= 0) "#${myRankIndex + 1}" else "—",
                            color = LbGoldBright,
                            fontFamily = OutfitFontFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    Column {
                        Text(
                            text = "Your Rank (${timeframe.label})",
                            color = Color.White,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (myEntry != null) {
                                "Keep gifting to climb the Royal Podium"
                            } else {
                                "Send a gift to enter this leaderboard"
                            },
                            color = Color(0xFF9CA3AF),
                            fontSize = 10.5.sp
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(text = "💎", fontSize = 12.sp)
                    Text(
                        text = formatLeaderboardDiamonds(myEntry?.totalDiamonds ?: 0L),
                        color = LbGoldBright,
                        fontFamily = OutfitFontFamily,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}

@Composable
private fun PodiumCard(
    rank: Int,
    entry: LeaderboardEntry?,
    accentColor: Color,
    topGradient: List<Color>,
    avatarSize: androidx.compose.ui.unit.Dp,
    extraTopPad: androidx.compose.ui.unit.Dp,
    isOfficialReseller: Boolean,
    onTap: (LeaderboardEntry) -> Unit,
    modifier: Modifier = Modifier
) {
    val crownEmoji = when (rank) {
        1 -> "👑"
        2 -> "🥈"
        else -> "🥉"
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .padding(top = extraTopPad)
            .shadow(
                elevation = if (rank == 1) 14.dp else 6.dp,
                shape = RoundedCornerShape(18.dp),
                ambientColor = accentColor,
                spotColor = accentColor
            )
            .clip(RoundedCornerShape(18.dp))
            .background(Brush.verticalGradient(topGradient))
            .border(
                width = if (rank == 1) 1.6.dp else 1.1.dp,
                color = accentColor.copy(alpha = if (rank == 1) 0.92f else 0.65f),
                shape = RoundedCornerShape(18.dp)
            )
            .clickable(enabled = entry != null) { entry?.let(onTap) }
            .testTag("podium_rank_$rank")
            .padding(horizontal = 6.dp, vertical = 10.dp)
    ) {
        Text(text = crownEmoji, fontSize = if (rank == 1) 18.sp else 14.sp)
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(accentColor.copy(alpha = 0.22f))
                .padding(horizontal = 6.dp, vertical = 1.dp)
        ) {
            Text(
                text = "#$rank",
                color = accentColor,
                fontFamily = OutfitFontFamily,
                fontSize = 10.sp,
                fontWeight = FontWeight.Black
            )
        }
        Spacer(modifier = Modifier.height(6.dp))

        if (entry != null) {
            val av = AvatarVisual(
                initials = entry.initials.ifBlank { entry.name.take(2).uppercase() },
                gradientStart = Color(entry.avatarStartHex),
                gradientEnd = Color(entry.avatarEndHex),
                ringColor = accentColor,
                photoURL = entry.photoURL
            )
            val effectiveFrame = resolveEffectiveFrameId(entry.equippedFrame, isOfficialReseller)
            if (effectiveFrame.isNotBlank() || entry.svipLevel > 0) {
                VipEquippedAvatarFrame(
                    avatar = av,
                    equippedFrameId = effectiveFrame,
                    svipLevel = entry.svipLevel,
                    size = avatarSize
                )
            } else {
                UserAvatarCircle(
                    avatar = av.copy(
                        ringColor = nobilityRankForIndex(entry.nobilityRankIndex)?.glowColor ?: accentColor
                    ),
                    size = avatarSize,
                    borderWidth = if (rank == 1) 2.4.dp else 1.8.dp
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = entry.name,
                color = Color.White,
                fontFamily = OutfitFontFamily,
                fontSize = if (rank == 1) 12.5.sp else 11.5.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
            if (entry.numericId.isNotBlank()) {
                Text(
                    text = "ID: ${entry.numericId}",
                    color = Color(0xFF9CA3AF),
                    fontSize = 9.sp,
                    maxLines = 1
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            if (entry.svipLevel > 0) {
                SvipBadgePill(level = entry.svipLevel, compact = true)
            }
            if (entry.nobilityRankIndex > 0) {
                Spacer(modifier = Modifier.height(2.dp))
                NobilityCrestBadge(rankIndex = entry.nobilityRankIndex, compact = true)
            }
            if (isOfficialReseller) {
                Spacer(modifier = Modifier.height(2.dp))
                SecondaryResellerNamePlate(tiny = true)
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier
                    .clip(RoundedCornerShape(99.dp))
                    .background(Color(0x990D0D12))
                    .border(0.8.dp, accentColor.copy(alpha = 0.55f), RoundedCornerShape(99.dp))
                    .padding(horizontal = 7.dp, vertical = 2.dp)
            ) {
                Text(text = "💎", fontSize = 9.sp)
                Spacer(modifier = Modifier.width(3.dp))
                Text(
                    text = formatLeaderboardDiamonds(entry.totalDiamonds),
                    color = accentColor,
                    fontFamily = OutfitFontFamily,
                    fontSize = if (rank == 1) 11.5.sp else 10.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .size(avatarSize)
                    .clip(CircleShape)
                    .background(Color(0xFF191923))
                    .border(1.5.dp, accentColor.copy(alpha = 0.4f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "?",
                    color = accentColor.copy(alpha = 0.7f),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Open Spot",
                color = Color(0xFF9CA3AF),
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "💎 0",
                color = accentColor.copy(alpha = 0.7f),
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun LeaderboardRowCard(
    rank: Int,
    entry: LeaderboardEntry,
    isCurrentUser: Boolean,
    isOfficialReseller: Boolean,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(if (isCurrentUser) Color(0xFF221C0D) else LbCardBg)
            .border(
                width = if (isCurrentUser) 1.2.dp else 0.8.dp,
                color = if (isCurrentUser) LbGold else Color(0xFF272736),
                shape = RoundedCornerShape(16.dp)
            )
            .clickable(onClick = onClick)
            .testTag("leaderboard_row_$rank")
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Text(
            text = "#$rank",
            color = if (isCurrentUser) LbGoldBright else Color(0xFF9CA3AF),
            fontFamily = OutfitFontFamily,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.width(34.dp)
        )

        val av = AvatarVisual(
            initials = entry.initials.ifBlank { entry.name.take(2).uppercase() },
            gradientStart = Color(entry.avatarStartHex),
            gradientEnd = Color(entry.avatarEndHex),
            ringColor = LbGold,
            photoURL = entry.photoURL
        )
        val effectiveFrame = resolveEffectiveFrameId(entry.equippedFrame, isOfficialReseller)
        if (effectiveFrame.isNotBlank() || entry.svipLevel > 0) {
            VipEquippedAvatarFrame(
                avatar = av,
                equippedFrameId = effectiveFrame,
                svipLevel = entry.svipLevel,
                size = 40.dp
            )
        } else {
            UserAvatarCircle(avatar = av, size = 40.dp, borderWidth = 1.6.dp)
        }

        Spacer(modifier = Modifier.width(10.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = entry.name,
                    color = Color.White,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (entry.svipLevel > 0) {
                    SvipBadgePill(level = entry.svipLevel, compact = true)
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (entry.numericId.isNotBlank()) {
                    Text(
                        text = "ID: ${entry.numericId}",
                        color = Color(0xFF9CA3AF),
                        fontSize = 10.5.sp
                    )
                }
                if (entry.nobilityRankIndex > 0) {
                    NobilityCrestBadge(rankIndex = entry.nobilityRankIndex, compact = true)
                }
                if (isOfficialReseller) {
                    SecondaryResellerNamePlate(tiny = true)
                }
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            modifier = Modifier
                .clip(RoundedCornerShape(99.dp))
                .background(Color(0xFF0D0D12))
                .border(0.8.dp, LbGold.copy(alpha = 0.45f), RoundedCornerShape(99.dp))
                .padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            Text(text = "💎", fontSize = 10.sp)
            Text(
                text = formatLeaderboardDiamonds(entry.totalDiamonds),
                color = LbGoldBright,
                fontFamily = OutfitFontFamily,
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}
