package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.GlobalAnnouncementRecord
import com.example.data.NobilityRankSpec
import com.example.data.NobilityStateRecord
import com.example.data.OFFICIAL_NOBILITY_RANKS
import com.example.data.UserProfile
import com.example.data.formatCompactNobilityExp
import com.example.data.nextNobilityRankFor
import com.example.data.nobilityRankForIndex

/**
 * Glowing metallic Nobility ("Nobel") Crest badge displayed next to usernames & SVIP badges
 * in room chat, 3D profile cards, mic seats, lobby member lists, search results, and gift banners.
 */
@Composable
fun NobilityCrestBadge(
    rankIndex: Int,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val spec = nobilityRankForIndex(rankIndex) ?: return
    val isHighRoyal = spec.isRoyalHighlight

    val transition = rememberInfiniteTransition(label = "nobility_crest_glow")
    val shimmerAlpha by transition.animateFloat(
        initialValue = if (isHighRoyal) 0.55f else 0.35f,
        targetValue = if (isHighRoyal) 1.0f else 0.7f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "nobility_shimmer"
    )

    val bgBrush = Brush.horizontalGradient(
        colors = listOf(
            spec.primaryColor.copy(alpha = 0.92f),
            spec.secondaryColor.copy(alpha = if (isHighRoyal) 0.9f else 0.65f),
            spec.primaryColor.copy(alpha = 0.92f)
        )
    )
    val borderColor = spec.glowColor.copy(alpha = shimmerAlpha)
    val textColor = if (spec.index == 10 || spec.index == 8) Color(0xFF1F1300) else Color.White

    Box(
        modifier = modifier
            .semantics { contentDescription = "Nobility rank ${spec.name}" }
            .shadow(
                elevation = if (isHighRoyal) 6.dp else 3.dp,
                shape = RoundedCornerShape(999.dp),
                ambientColor = spec.glowColor.copy(alpha = 0.6f),
                spotColor = spec.glowColor.copy(alpha = 0.75f)
            )
            .clip(RoundedCornerShape(999.dp))
            .background(bgBrush)
            .border(width = if (isHighRoyal) 1.1.dp else 0.8.dp, color = borderColor, shape = RoundedCornerShape(999.dp))
            .padding(
                horizontal = if (compact) 5.dp else 7.dp,
                vertical = if (compact) 1.5.dp else 2.5.dp
            ),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (compact) 2.dp else 3.dp)
        ) {
            Text(
                text = spec.crestEmoji,
                fontSize = if (compact) 8.5.sp else 10.sp,
                lineHeight = if (compact) 10.sp else 12.sp
            )
            Text(
                text = if (compact) spec.name.take(7) else spec.name,
                color = textColor,
                fontSize = if (compact) 8.sp else 9.5.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.2.sp,
                maxLines = 1,
                overflow = TextOverflow.Clip
            )
        }
    }
}

/**
 * Full 10-Tier Nobility ("Nobel") Center panel used inside both Profile Card ("Nobel" tab)
 * and SVIP Center ("Nobel" tab). Displays current rank, 30-day Monthly Safe progress bar,
 * "Nobel Protected!" badge, days left in cycle, and all 10 crest tier cards.
 */
@Composable
fun NobilityCenterPanel(
    nobility: NobilityStateRecord,
    currentUser: UserProfile,
    modifier: Modifier = Modifier
) {
    val currentSpec = nobility.currentSpec
    val nextSpec = nextNobilityRankFor(nobility.rankIndex)
    val daysLeft = nobility.daysLeftInCycle()
    val rawProgress = nobility.safeProgressFraction()
    val animProgress by animateFloatAsState(
        targetValue = rawProgress,
        animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        label = "nobility_safe_progress"
    )

    val heroAccent = currentSpec?.glowColor ?: Color(0xFFFFD54F)
    val heroPrimary = currentSpec?.primaryColor ?: Color(0xFF475569)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("nobility_center_panel"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // HERO CURRENT RANK & MONTHLY SAFE TRACKER
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = Color(0xFF140F28).copy(alpha = 0.96f),
            border = BorderStroke(1.2.dp, heroAccent.copy(alpha = 0.55f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                heroPrimary.copy(alpha = 0.28f),
                                Color(0xFF100B20)
                            )
                        )
                    )
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.radialGradient(
                                        colors = listOf(
                                            heroAccent.copy(alpha = 0.45f),
                                            heroPrimary.copy(alpha = 0.3f),
                                            Color(0xFF0A0716)
                                        )
                                    )
                                )
                                .border(1.4.dp, heroAccent.copy(alpha = 0.85f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = currentSpec?.crestEmoji ?: "🛡️",
                                fontSize = 22.sp
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = currentSpec?.name ?: "No Nobility",
                                    color = Color.White,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                if (nobility.rankIndex > 0) {
                                    NobilityCrestBadge(rankIndex = nobility.rankIndex, compact = true)
                                }
                            }
                            Text(
                                text = currentUser.name + (if (currentUser.numericId.isNotBlank()) " • ID ${currentUser.numericId}" else ""),
                                color = Color(0xFFC4B5FD),
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Safe window badge
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (nobility.isSafeThisMonth) Color(0xFF064E3B) else Color(0xFF2D1E08),
                        border = BorderStroke(
                            1.dp,
                            if (nobility.isSafeThisMonth) Color(0xFF34D399) else Color(0xFFFBBF24)
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (nobility.isSafeThisMonth) Icons.Rounded.Shield else Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = if (nobility.isSafeThisMonth) Color(0xFF6EE7B7) else Color(0xFFFDE047),
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = if (nobility.isSafeThisMonth) {
                                    "Nobel Protected!"
                                } else {
                                    "$daysLeft Days Left"
                                },
                                color = if (nobility.isSafeThisMonth) Color(0xFFA7F3D0) else Color(0xFFFEF08A),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // 30-day cycle summary line
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (nobility.rankIndex > 0) {
                            "Safe Window: $daysLeft Days Left"
                        } else {
                            "1 Diamond Sent = 1 Nobility EXP"
                        },
                        color = Color(0xFFFDE68A),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Total: ${formatCompactNobilityExp(nobility.totalExp)} EXP",
                        color = Color(0xFFE2E8F0),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                // Animated Progress Bar
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(Color.White.copy(alpha = 0.12f))
                            .border(0.6.dp, heroAccent.copy(alpha = 0.35f), RoundedCornerShape(999.dp))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(animProgress.coerceIn(0f, 1f))
                                .clip(RoundedCornerShape(999.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        colors = if (nobility.isSafeThisMonth) {
                                            listOf(Color(0xFF10B981), Color(0xFF34D399), Color(0xFFA7F3D0))
                                        } else {
                                            listOf(heroPrimary, heroAccent, Color(0xFFFFF8DC))
                                        }
                                    )
                                )
                        )
                    }

                    val progressCopy = when {
                        nobility.rankIndex > 0 && nobility.isSafeThisMonth ->
                            "Monthly Safe Progress: ${formatCompactNobilityExp(nobility.monthlyExp)} / ${formatCompactNobilityExp(nobility.requiredSafeExp)} EXP — Your ${nobility.rankName} is SAFE!"
                        nobility.rankIndex > 0 ->
                            "Monthly Safe Progress: ${formatCompactNobilityExp(nobility.monthlyExp)} / ${formatCompactNobilityExp(nobility.requiredSafeExp)} EXP — Send ${formatCompactNobilityExp(nobility.remainingSafeExp)} more Diamonds to SAFE your ${nobility.rankName}!"
                        else -> {
                            val target = OFFICIAL_NOBILITY_RANKS.first()
                            val need = (target.unlockExp - nobility.totalExp).coerceAtLeast(0L)
                            "Unlock Knight: ${formatCompactNobilityExp(nobility.totalExp)} / ${formatCompactNobilityExp(target.unlockExp)} EXP — Send ${formatCompactNobilityExp(need)} more Diamonds to ascend!"
                        }
                    }

                    Text(
                        text = progressCopy,
                        color = Color(0xFFF1F5F9),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        lineHeight = 15.sp
                    )

                    if (nextSpec != null && nobility.rankIndex > 0) {
                        val toNext = (nextSpec.unlockExp - nobility.totalExp).coerceAtLeast(0L)
                        Text(
                            text = "Next Rank: ${nextSpec.crestEmoji} ${nextSpec.name} (${formatCompactNobilityExp(toNext)} more total EXP)",
                            color = nextSpec.glowColor,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                // Rule hint pill
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.White.copy(alpha = 0.06f))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Diamond,
                        contentDescription = null,
                        tint = Color(0xFF38BDF8),
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "Send gifts (1💎 = 1 EXP) to unlock & protect your Nobel every 30 days. Missing the target drops 1 rank.",
                        color = Color(0xFFCBD5E1),
                        fontSize = 10.sp,
                        lineHeight = 13.5.sp
                    )
                }
            }
        }

        // Section Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "10 Royal Nobility Ranks",
                color = Color(0xFFFDE68A),
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = "Unlock / Monthly Safe",
                color = Color(0xFF94A3B8),
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Medium
            )
        }

        // All 10 Crest Cards
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OFFICIAL_NOBILITY_RANKS.forEach { spec ->
                NobilityRankTierRow(
                    spec = spec,
                    currentRankIndex = nobility.rankIndex
                )
            }
        }
    }
}

@Composable
private fun NobilityRankTierRow(
    spec: NobilityRankSpec,
    currentRankIndex: Int
) {
    val isCurrent = currentRankIndex == spec.index
    val isUnlocked = currentRankIndex >= spec.index

    val borderCol = when {
        isCurrent -> spec.glowColor
        isUnlocked -> spec.glowColor.copy(alpha = 0.48f)
        spec.isRoyalHighlight -> Color(0xFFFACC15).copy(alpha = 0.35f)
        else -> Color.White.copy(alpha = 0.10f)
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (isCurrent) {
            spec.primaryColor.copy(alpha = 0.24f)
        } else {
            Color(0xFF16112B).copy(alpha = 0.9f)
        },
        border = BorderStroke(if (isCurrent) 1.4.dp else 0.8.dp, borderCol),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("nobility_tier_card_${spec.index}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 11.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                spec.primaryColor.copy(alpha = if (isUnlocked) 0.9f else 0.45f),
                                spec.secondaryColor.copy(alpha = if (isUnlocked) 0.6f else 0.2f)
                            )
                        )
                    )
                    .border(1.dp, spec.glowColor.copy(alpha = if (isUnlocked) 0.9f else 0.35f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(text = spec.crestEmoji, fontSize = 19.sp)
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "${spec.index}. ${spec.name}",
                        color = if (spec.isRoyalHighlight) Color(0xFFFEF08A) else Color.White,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(spec.primaryColor.copy(alpha = 0.35f))
                            .padding(horizontal = 6.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = spec.shortLabel,
                            color = spec.secondaryColor,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Text(
                    text = "Unlock: ${formatCompactNobilityExp(spec.unlockExp)} • Safe: ${formatCompactNobilityExp(spec.monthlySafeExp)}/mo",
                    color = Color(0xFFCBD5E1),
                    fontSize = 10.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            when {
                isCurrent -> {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = spec.glowColor.copy(alpha = 0.22f),
                        border = BorderStroke(1.dp, spec.glowColor)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = spec.glowColor,
                                modifier = Modifier.size(11.dp)
                            )
                            Text(
                                text = "CURRENT",
                                color = Color.White,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
                isUnlocked -> {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = "Unlocked",
                        tint = Color(0xFF34D399),
                        modifier = Modifier.size(18.dp)
                    )
                }
                else -> {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = "Locked",
                        tint = Color(0xFF64748B),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

/**
 * Floating Royal Gold Global Ticker banner broadcast across all active rooms & lobby
 * whenever a user ascends to a new Nobility rank or receives an Admin royal appointment.
 */
@Composable
fun GlobalNobilityTickerBanner(
    announcement: GlobalAnnouncementRecord?,
    modifier: Modifier = Modifier
) {
    val visible = announcement != null
    val spec = announcement?.let { nobilityRankForIndex(it.rankIndex) }
    val transition = rememberInfiniteTransition(label = "global_nobility_ticker")
    val shimmerX by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ticker_shimmer"
    )

    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(tween(320)),
        exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(tween(280)),
        modifier = modifier
    ) {
        if (announcement != null) {
            val isMegaWin = announcement.type == "megaWin"
            val primary = if (isMegaWin) Color(0xFF991B1B) else (spec?.primaryColor ?: Color(0xFFB45309))
            val glow = if (isMegaWin) Color(0xFFF5C451) else (spec?.glowColor ?: Color(0xFFFACC15))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 6.dp)
                    .testTag("global_nobility_ticker_banner")
                    .shadow(
                        elevation = 14.dp,
                        shape = RoundedCornerShape(999.dp),
                        ambientColor = glow,
                        spotColor = glow
                    )
                    .clip(RoundedCornerShape(999.dp))
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color(0xFF1F1200).copy(alpha = 0.96f),
                                primary.copy(alpha = 0.92f),
                                Color(0xFFFFD700).copy(alpha = 0.85f + shimmerX * 0.12f),
                                primary.copy(alpha = 0.92f),
                                Color(0xFF1F1200).copy(alpha = 0.96f)
                            )
                        )
                    )
                    .border(
                        width = 1.4.dp,
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                Color(0xFFFFF8DC),
                                glow,
                                Color(0xFFFFFFFF),
                                glow,
                                Color(0xFFFFF8DC)
                            )
                        ),
                        shape = RoundedCornerShape(999.dp)
                    )
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = if (isMegaWin) "🎰" else (spec?.crestEmoji ?: "👑"),
                        fontSize = 16.sp
                    )
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = announcement.message.ifBlank {
                            "${announcement.username} has ascended to the Royal Nobility of ${announcement.rankName}!"
                        },
                        color = Color(0xFF1A0F00),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = "✨",
                        fontSize = 14.sp
                    )
                }
            }
        }
    }
}
