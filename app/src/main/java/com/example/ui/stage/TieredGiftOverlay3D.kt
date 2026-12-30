package com.example.ui.stage

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.GiftOverlayTier
import com.example.data.QueuedTieredGiftEffect
import com.example.data.StageLightingTheme
import com.example.ui.components.NobilityCrestBadge
import com.example.ui.theme.ClubAmberGold
import com.example.ui.theme.ClubCyanGlow
import com.example.ui.theme.ClubGoldBright
import com.example.ui.theme.OutfitFontFamily
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

private data class ShowerSeed(
    val xNorm: Float,
    val phase: Float,
    val speed: Float,
    val size: Float,
    val sway: Float
)

/**
 * Lightweight, strictly non-blocking (pass-through) 4-tier 3D gift animation overlay.
 * Uses bounded particle pools and Compose Canvas 60fps frame ticks with zero touch interception.
 */
@Composable
fun TieredGiftOverlay3D(
    activeGift: QueuedTieredGiftEffect?,
    queuedCount: Int,
    theme: StageLightingTheme,
    stageYaw: Float,
    stagePitch: Float,
    modifier: Modifier = Modifier
) {
    if (activeGift == null || activeGift.tier == GiftOverlayTier.TIER_5_MEGA_TAKEOVER) return

    var progress by remember(activeGift.id) { mutableFloatStateOf(0f) }
    var elapsedSec by remember(activeGift.id) { mutableFloatStateOf(0f) }

    val showerSeeds = remember {
        List(32) { i ->
            ShowerSeed(
                xNorm = ((i * 37) % 100) / 100f,
                phase = (i * 0.19f) % 1f,
                speed = 0.42f + (i % 6) * 0.13f,
                size = 5f + (i % 4) * 3.2f,
                sway = (i % 5) * 0.8f
            )
        }
    }

    LaunchedEffect(activeGift.id) {
        val durationNs = (activeGift.durationMs * 1_000_000L).coerceAtLeast(500_000_000L)
        var startNs = 0L
        while (true) {
            withFrameNanos { nanos ->
                if (startNs == 0L) startNs = nanos
                val elapsedNs = (nanos - startNs).coerceAtLeast(0L)
                elapsedSec = elapsedNs / 1_000_000_000f
                progress = (elapsedNs.toFloat() / durationNs.toFloat()).coerceIn(0f, 1f)
            }
            if (progress >= 1f) break
        }
    }

    val fadeEnvelope = when {
        progress < 0.08f -> (progress / 0.08f).coerceIn(0f, 1f)
        progress > 0.88f -> ((1f - progress) / 0.12f).coerceIn(0f, 1f)
        else -> 1f
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .testTag("tiered_gift_overlay_${activeGift.tier.name.lowercase()}")
    ) {
        val density = LocalDensity.current
        val widthPx = with(density) { maxWidth.toPx() }
        val heightPx = with(density) { maxHeight.toPx() }

        // 1. Lightweight Canvas 3D particles, rings, arcs, centerpieces & meteor showers
        Canvas(modifier = Modifier.fillMaxSize()) {
            when (activeGift.tier) {
                GiftOverlayTier.TIER_1_ARC -> drawTier1Arc(
                    effect = activeGift,
                    progress = progress,
                    elapsedSec = elapsedSec,
                    stageYaw = stageYaw,
                    stagePitch = stagePitch,
                    width = widthPx,
                    height = heightPx
                )
                GiftOverlayTier.TIER_2_SHOWCASE -> drawTier2Showcase(
                    effect = activeGift,
                    progress = progress,
                    elapsedSec = elapsedSec,
                    fade = fadeEnvelope,
                    theme = theme
                )
                GiftOverlayTier.TIER_3_SVIP -> drawTier3SvipShowcase(
                    effect = activeGift,
                    progress = progress,
                    elapsedSec = elapsedSec,
                    fade = fadeEnvelope,
                    showerSeeds = showerSeeds
                )
                GiftOverlayTier.TIER_4_NOBLE -> drawTier4NobleTakeover(
                    effect = activeGift,
                    progress = progress,
                    elapsedSec = elapsedSec,
                    fade = fadeEnvelope,
                    showerSeeds = showerSeeds
                )
            }
        }

        // 2. Centerpiece 3D Emblem (rotates & scales cleanly in perspective)
        val emblemOffsetY = when (activeGift.tier) {
            GiftOverlayTier.TIER_1_ARC -> null
            GiftOverlayTier.TIER_2_SHOWCASE -> 0.36f
            GiftOverlayTier.TIER_3_SVIP -> 0.39f
            GiftOverlayTier.TIER_4_NOBLE -> {
                val descend = (1f - (progress / 0.32f).coerceIn(0f, 1f)).pow(2)
                0.38f - descend * 0.24f
            }
        }

        if (emblemOffsetY != null) {
            val spinDeg = elapsedSec * if (activeGift.tier == GiftOverlayTier.TIER_4_NOBLE) 42f else 68f
            val floatDp = sin(elapsedSec * 2.8f) * 8f
            val pulseScale = when (activeGift.tier) {
                GiftOverlayTier.TIER_2_SHOWCASE -> 1.0f + sin(elapsedSec * 3.5f) * 0.06f
                GiftOverlayTier.TIER_3_SVIP -> 1.15f + sin(elapsedSec * 3.2f) * 0.08f
                GiftOverlayTier.TIER_4_NOBLE -> 1.28f + sin(elapsedSec * 2.6f) * 0.09f
                else -> 1f
            } * fadeEnvelope.coerceAtLeast(0.05f)

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = (maxHeight * emblemOffsetY) - 44.dp)
                    .graphicsLayer {
                        translationY = floatDp * density.density
                        scaleX = pulseScale * (0.78f + 0.22f * abs(cos(spinDeg * (PI / 180.0))).toFloat())
                        scaleY = pulseScale
                        rotationY = sin(elapsedSec * 1.9f) * 24f
                        cameraDistance = 12f * density.density
                    }
            ) {
                Centerpiece3DBadge(effect = activeGift)
            }
        } else {
            // Tier 1 spinning flying emblem projected along the parabolic 3D arc
            val arcT = (progress / 0.62f).coerceIn(0f, 1f)
            val startPt = Offset(widthPx * 0.5f, heightPx * 0.72f)
            val endPt = projectStageSeatOffset(
                targetSeatIndex = activeGift.targetSeatIndex,
                yaw = stageYaw,
                pitch = stagePitch,
                width = widthPx,
                height = heightPx
            )
            val easeT = 1f - (1f - arcT).pow(2)
            val arcLift = sin(easeT * PI.toFloat()) * (heightPx * 0.17f)
            val curX = startPt.x + (endPt.x - startPt.x) * easeT
            val curY = startPt.y + (endPt.y - startPt.y) * easeT - arcLift
            val arrivalPop = if (progress > 0.62f) {
                1f + sin(((progress - 0.62f) / 0.38f).coerceIn(0f, 1f) * PI.toFloat()) * 0.35f
            } else {
                0.75f + 0.45f * easeT
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(56.dp)
                    .graphicsLayer {
                        translationX = curX - 28.dp.toPx()
                        translationY = curY - 28.dp.toPx()
                        scaleX = arrivalPop * fadeEnvelope
                        scaleY = arrivalPop * fadeEnvelope
                        rotationZ = elapsedSec * 290f
                        rotationY = elapsedSec * 180f
                    }
            ) {
                Text(text = activeGift.gift.emoji, fontSize = 34.sp)
            }
        }

        // 3. Tiered Top Banners, Sender/Recipient Nameplates & Combo xN Badge
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(top = 6.dp, start = 10.dp, end = 10.dp)
                .alpha(fadeEnvelope)
        ) {
            when (activeGift.tier) {
                GiftOverlayTier.TIER_1_ARC -> {
                    Tier1CompactLabel(effect = activeGift)
                }
                GiftOverlayTier.TIER_2_SHOWCASE,
                GiftOverlayTier.TIER_3_SVIP -> {
                    ShowcaseTopBanner(effect = activeGift)
                }
                GiftOverlayTier.TIER_4_NOBLE -> {
                    NobleFinaleNameplate(effect = activeGift)
                }
            }

            // Back-to-back >= 10,000 diamond Combo xN badge
            if (activeGift.comboCount >= 2) {
                Spacer(modifier = Modifier.height(8.dp))
                ComboMultiplierBadge(comboCount = activeGift.comboCount)
            }

            if (queuedCount > 0) {
                Spacer(modifier = Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0x990F172A))
                        .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "Queue: +$queuedCount pending",
                        color = Color(0xFFE2E8F0),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun Centerpiece3DBadge(effect: QueuedTieredGiftEffect) {
    val ringColor = when (effect.tier) {
        GiftOverlayTier.TIER_4_NOBLE -> ClubGoldBright
        GiftOverlayTier.TIER_3_SVIP -> ClubCyanGlow
        else -> effect.gift.accentColor
    }
    val boxSize = when (effect.tier) {
        GiftOverlayTier.TIER_4_NOBLE -> 108.dp
        GiftOverlayTier.TIER_3_SVIP -> 94.dp
        else -> 80.dp
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(boxSize)
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    listOf(
                        ringColor.copy(alpha = 0.48f),
                        Color(0xCC0B1024),
                        Color.Transparent
                    )
                )
            )
            .border(2.5.dp, ringColor.copy(alpha = 0.9f), CircleShape)
    ) {
        Text(
            text = effect.gift.emoji,
            fontSize = when (effect.tier) {
                GiftOverlayTier.TIER_4_NOBLE -> 54.sp
                GiftOverlayTier.TIER_3_SVIP -> 46.sp
                else -> 40.sp
            }
        )
    }
}

@Composable
private fun Tier1CompactLabel(effect: QueuedTieredGiftEffect) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xCC111827))
            .border(1.dp, effect.gift.accentColor.copy(alpha = 0.75f), RoundedCornerShape(18.dp))
            .padding(horizontal = 12.dp, vertical = 5.dp)
    ) {
        Text(text = effect.gift.emoji, fontSize = 15.sp)
        Spacer(modifier = Modifier.width(6.dp))
        val senderNobility = effect.senderProfile?.nobilityRank ?: 0
        if (senderNobility > 0) {
            NobilityCrestBadge(rankIndex = senderNobility, compact = true)
            Spacer(modifier = Modifier.width(5.dp))
        }
        Text(
            text = "${effect.senderName} sent ${effect.gift.name}${if (effect.quantity > 1) " ×${effect.quantity}" else ""} to ${effect.recipientName}",
            color = Color.White,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ShowcaseTopBanner(effect: QueuedTieredGiftEffect) {
    val isSvip = effect.tier == GiftOverlayTier.TIER_3_SVIP
    val borderBrush = Brush.horizontalGradient(
        if (isSvip) listOf(ClubCyanGlow, ClubGoldBright, ClubCyanGlow)
        else listOf(effect.gift.accentColor, ClubGoldBright, effect.gift.accentColor)
    )
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = Modifier
            .fillMaxWidth(0.96f)
            .height(32.dp)
            .clip(RoundedCornerShape(99.dp))
            .background(
                Brush.horizontalGradient(
                    listOf(Color(0xE60D0D12), Color(0xE61B1520), Color(0xE60D0D12))
                )
            )
            .border(1.dp, borderBrush, RoundedCornerShape(99.dp))
            .padding(horizontal = 10.dp)
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(99.dp))
                .background(if (isSvip) ClubCyanGlow else effect.gift.accentColor)
                .padding(horizontal = 5.dp, vertical = 1.dp)
        ) {
            Text(
                text = if (isSvip) "SVIP" else "LUX",
                color = Color(0xFF090D16),
                fontSize = 8.5.sp,
                fontWeight = FontWeight.Black
            )
        }
        Spacer(modifier = Modifier.width(6.dp))
        val bannerNobility = effect.senderProfile?.nobilityRank ?: 0
        if (bannerNobility > 0) {
            NobilityCrestBadge(rankIndex = bannerNobility, compact = true)
            Spacer(modifier = Modifier.width(5.dp))
        }
        Text(
            text = "${effect.senderName} sent ${effect.gift.name}${if (effect.quantity > 1) " ×${effect.quantity}" else ""} to ${effect.recipientName}",
            color = Color.White,
            fontFamily = OutfitFontFamily,
            fontSize = 11.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(text = effect.gift.emoji, fontSize = 13.sp)
    }
}

@Composable
private fun NobleFinaleNameplate(effect: QueuedTieredGiftEffect) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = Modifier
            .fillMaxWidth(0.96f)
            .height(34.dp)
            .clip(RoundedCornerShape(99.dp))
            .background(
                Brush.horizontalGradient(
                    listOf(Color(0xE60D0D12), Color(0xE622142D), Color(0xE60D0D12))
                )
            )
            .border(
                1.2.dp,
                Brush.horizontalGradient(listOf(ClubAmberGold, ClubGoldBright, Color(0xFFF472B6), ClubGoldBright)),
                RoundedCornerShape(99.dp)
            )
            .padding(horizontal = 10.dp)
    ) {
        Text(
            text = "✦ NOBLE",
            color = ClubGoldBright,
            fontSize = 9.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 0.8.sp
        )
        Spacer(modifier = Modifier.width(6.dp))
        val finaleNobility = effect.senderProfile?.nobilityRank ?: 0
        if (finaleNobility > 0) {
            NobilityCrestBadge(rankIndex = finaleNobility, compact = true)
            Spacer(modifier = Modifier.width(5.dp))
        }
        Text(
            text = "${effect.senderName} ➔ ${effect.recipientName}",
            color = Color.White,
            fontFamily = OutfitFontFamily,
            fontSize = 11.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = "${effect.gift.emoji} ${effect.gift.name}${if (effect.quantity > 1) " ×${effect.quantity}" else ""}",
            color = Color(0xFFFDE68A),
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ComboMultiplierBadge(comboCount: Int) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(
                Brush.horizontalGradient(
                    listOf(Color(0xFFFF512F), Color(0xFFF09819), Color(0xFFFFD54F))
                )
            )
            .border(1.5.dp, Color.White, RoundedCornerShape(20.dp))
            .testTag("tiered_gift_combo_badge")
            .padding(horizontal = 14.dp, vertical = 4.dp)
    ) {
        Text(
            text = "🔥 Combo x$comboCount",
            color = Color(0xFF1F1104),
            fontFamily = OutfitFontFamily,
            fontSize = 13.sp,
            fontWeight = FontWeight.Black
        )
    }
}

private fun DrawScope.drawTier1Arc(
    effect: QueuedTieredGiftEffect,
    progress: Float,
    elapsedSec: Float,
    stageYaw: Float,
    stagePitch: Float,
    width: Float,
    height: Float
) {
    val startPt = Offset(width * 0.5f, height * 0.72f)
    val endPt = projectStageSeatOffset(effect.targetSeatIndex, stageYaw, stagePitch, width, height)
    val arcT = (progress / 0.62f).coerceIn(0f, 1f)
    val easeT = 1f - (1f - arcT).pow(2)
    val lift = height * 0.17f

    val path = Path()
    val steps = 16
    for (i in 0..steps) {
        val st = (i.toFloat() / steps) * easeT
        val px = startPt.x + (endPt.x - startPt.x) * st
        val py = startPt.y + (endPt.y - startPt.y) * st - sin(st * PI.toFloat()) * lift
        if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
    }
    drawPath(
        path = path,
        brush = Brush.linearGradient(
            listOf(Color.Transparent, effect.gift.accentColor.copy(alpha = 0.85f), ClubGoldBright),
            start = startPt,
            end = endPt
        ),
        style = Stroke(width = 5f, cap = StrokeCap.Round)
    )

    val curX = startPt.x + (endPt.x - startPt.x) * easeT
    val curY = startPt.y + (endPt.y - startPt.y) * easeT - sin(easeT * PI.toFloat()) * lift
    drawCircle(
        color = effect.gift.accentColor.copy(alpha = 0.35f),
        radius = 44f,
        center = Offset(curX, curY)
    )

    // Arrival sparkle burst on recipient pedestal
    if (progress >= 0.56f) {
        val burstP = ((progress - 0.56f) / 0.44f).coerceIn(0f, 1f)
        val alpha = (1f - burstP).coerceIn(0f, 1f)
        drawCircle(
            color = ClubGoldBright.copy(alpha = alpha * 0.85f),
            radius = 18f + burstP * 78f,
            center = endPt,
            style = Stroke(width = 4f * (1f - burstP * 0.6f))
        )
        for (i in 0 until 14) {
            val ang = i * (2f * PI.toFloat() / 14f) + elapsedSec * 1.4f
            val dist = 12f + burstP * 76f
            val sp = Offset(endPt.x + cos(ang) * dist, endPt.y + sin(ang) * dist)
            drawCircle(
                color = (if (i % 2 == 0) ClubGoldBright else effect.gift.accentColor).copy(alpha = alpha),
                radius = 4.5f * (1f - burstP * 0.5f),
                center = sp
            )
        }
    }
}

private fun DrawScope.drawTier2Showcase(
    effect: QueuedTieredGiftEffect,
    progress: Float,
    elapsedSec: Float,
    fade: Float,
    theme: StageLightingTheme
) {
    val accent = effect.gift.accentColor
    // Subtle luminous particle columns on left and right stage flanks
    val leftColX = size.width * 0.14f
    val rightColX = size.width * 0.86f
    val colTop = size.height * 0.16f
    val colBottom = size.height * 0.68f

    listOf(leftColX, rightColX).forEachIndexed { colIdx, cx ->
        drawLine(
            brush = Brush.verticalGradient(
                listOf(Color.Transparent, accent.copy(alpha = 0.55f * fade), ClubGoldBright.copy(alpha = 0.35f * fade), Color.Transparent),
                startY = colTop,
                endY = colBottom
            ),
            start = Offset(cx, colTop),
            end = Offset(cx, colBottom),
            strokeWidth = 22f
        )
        for (p in 0 until 10) {
            val frac = ((p * 0.11f + elapsedSec * 0.45f) % 1f)
            val py = colBottom - frac * (colBottom - colTop)
            val px = cx + sin(elapsedSec * 4f + p + colIdx * 2f) * 14f
            drawCircle(
                color = (if (p % 2 == 0) ClubGoldBright else accent).copy(alpha = (1f - frac) * 0.9f * fade),
                radius = 4.5f,
                center = Offset(px, py)
            )
        }
    }

    // Center orbiting 3D aura & sparkles
    val center = Offset(size.width * 0.5f, size.height * 0.36f)
    drawCircle(
        brush = Brush.radialGradient(
            listOf(accent.copy(alpha = 0.38f * fade), theme.rimAccent.copy(alpha = 0.12f * fade), Color.Transparent),
            center = center,
            radius = 190f
        ),
        radius = 190f,
        center = center
    )
    for (k in 0 until 6) {
        val a = elapsedSec * 2.2f + k * (PI.toFloat() / 3f)
        val ox = center.x + cos(a) * 110f
        val oy = center.y + sin(a) * 34f
        val depthScale = 0.7f + 0.5f * sin(a)
        drawCircle(
            color = (if (k % 2 == 0) ClubGoldBright else accent).copy(alpha = 0.85f * fade),
            radius = 6f * depthScale,
            center = Offset(ox, oy)
        )
    }
}

private fun DrawScope.drawTier3SvipShowcase(
    effect: QueuedTieredGiftEffect,
    progress: Float,
    elapsedSec: Float,
    fade: Float,
    showerSeeds: List<ShowerSeed>
) {
    // Dimmed full-screen SVIP backdrop
    drawRect(color = Color(0xFF030712).copy(alpha = 0.62f * fade))

    val center = Offset(size.width * 0.5f, size.height * 0.39f)
    drawCircle(
        brush = Brush.radialGradient(
            listOf(ClubCyanGlow.copy(alpha = 0.36f * fade), effect.gift.accentColor.copy(alpha = 0.18f * fade), Color.Transparent),
            center = center,
            radius = size.minDimension * 0.45f
        ),
        radius = size.minDimension * 0.45f,
        center = center
    )

    // Rotating 3D spotlight rings
    rotate(degrees = elapsedSec * 28f, pivot = center) {
        drawOval(
            color = ClubCyanGlow.copy(alpha = 0.55f * fade),
            topLeft = Offset(center.x - 145f, center.y - 52f),
            size = Size(290f, 104f),
            style = Stroke(width = 3.5f)
        )
    }
    rotate(degrees = -elapsedSec * 22f, pivot = center) {
        drawOval(
            color = ClubGoldBright.copy(alpha = 0.50f * fade),
            topLeft = Offset(center.x - 125f, center.y - 44f),
            size = Size(250f, 88f),
            style = Stroke(width = 2.5f)
        )
    }

    // Faceted Diamond Shower
    showerSeeds.forEach { seed ->
        val fallY = ((seed.phase + elapsedSec * seed.speed) % 1f) * size.height
        val x = seed.xNorm * size.width + sin(elapsedSec * 2.5f + seed.sway) * 16f
        val d = seed.size * 1.4f
        val diamondPath = Path().apply {
            moveTo(x, fallY - d)
            lineTo(x + d * 0.72f, fallY)
            lineTo(x, fallY + d)
            lineTo(x - d * 0.72f, fallY)
            close()
        }
        drawPath(
            path = diamondPath,
            color = (if (seed.xNorm > 0.5f) ClubCyanGlow else Color(0xFFE0F2FE)).copy(alpha = 0.85f * fade)
        )
    }
}

private fun DrawScope.drawTier4NobleTakeover(
    effect: QueuedTieredGiftEffect,
    progress: Float,
    elapsedSec: Float,
    fade: Float,
    showerSeeds: List<ShowerSeed>
) {
    // Deep Noble cosmic takeover backdrop
    drawRect(color = Color(0xFF050214).copy(alpha = 0.78f * fade))

    val center = Offset(size.width * 0.5f, size.height * 0.39f)
    val expandScale = (0.4f + (progress / 0.25f).coerceIn(0f, 1f) * 0.6f)

    drawCircle(
        brush = Brush.radialGradient(
            listOf(ClubGoldBright.copy(alpha = 0.34f * fade), Color(0xFF7C3AED).copy(alpha = 0.25f * fade), Color.Transparent),
            center = center,
            radius = size.minDimension * 0.55f * expandScale
        ),
        radius = size.minDimension * 0.55f * expandScale,
        center = center
    )

    // 3 Expanding tilted 3D Galaxy Rings
    for (ring in 0 until 3) {
        val rx = (120f + ring * 58f) * expandScale
        val ry = rx * 0.34f
        val tilt = -18f + ring * 24f + elapsedSec * (14f - ring * 5f)
        rotate(degrees = tilt, pivot = center) {
            drawOval(
                brush = Brush.sweepGradient(
                    listOf(ClubGoldBright, Color(0xFFF472B6), ClubCyanGlow, ClubGoldBright),
                    center = center
                ),
                topLeft = Offset(center.x - rx, center.y - ry),
                size = Size(rx * 2f, ry * 2f),
                alpha = (0.85f - ring * 0.18f) * fade,
                style = Stroke(width = 4f - ring * 0.8f)
            )
        }
    }

    // Gold Meteor Shower streaks
    showerSeeds.take(22).forEachIndexed { idx, seed ->
        val t = ((seed.phase + elapsedSec * (seed.speed * 1.35f)) % 1f)
        val startX = (seed.xNorm * 1.25f) * size.width
        val curX = startX - t * (size.width * 0.35f)
        val curY = t * (size.height * 1.05f) - 40f
        val tailX = curX + 44f
        val tailY = curY - 58f
        drawLine(
            brush = Brush.linearGradient(
                listOf(Color.Transparent, ClubGoldBright.copy(alpha = 0.92f * fade)),
                start = Offset(tailX, tailY),
                end = Offset(curX, curY)
            ),
            start = Offset(tailX, tailY),
            end = Offset(curX, curY),
            strokeWidth = if (idx % 3 == 0) 4.5f else 2.8f,
            cap = StrokeCap.Round
        )
        drawCircle(
            color = Color(0xFFFFFBEB).copy(alpha = 0.95f * fade),
            radius = if (idx % 3 == 0) 4.2f else 2.6f,
            center = Offset(curX, curY)
        )
    }

    // Sovereign Crown Pillar glow
    drawRoundRect(
        brush = Brush.verticalGradient(
            listOf(Color.Transparent, ClubGoldBright.copy(alpha = 0.22f * fade), Color.Transparent)
        ),
        topLeft = Offset(center.x - 58f, 0f),
        size = Size(116f, size.height * 0.65f),
        cornerRadius = CornerRadius(40f, 40f)
    )
}
