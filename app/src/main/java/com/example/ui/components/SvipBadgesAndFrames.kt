package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AvatarVisual
import com.example.data.SvipEntryBannerEvent
import com.example.data.svipTierForLevel
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Animated metallic SVIP 1-10 badge pill.
 */
@Composable
fun SvipBadgePill(
    level: Int,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val tier = svipTierForLevel(level) ?: return
    val infinite = rememberInfiniteTransition(label = "svip_badge_$level")
    val shimmerX by infinite.animateFloat(
        initialValue = -60f,
        targetValue = 180f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "svip_shimmer_x"
    )
    val brush = Brush.linearGradient(
        colors = listOf(tier.gradientStart, tier.gradientMid, tier.gradientEnd, tier.gradientMid),
        start = Offset(shimmerX - 60f, 0f),
        end = Offset(shimmerX + 60f, 40f)
    )
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(99.dp))
            .background(brush)
            .border(1.dp, Color.White.copy(alpha = 0.55f), RoundedCornerShape(99.dp))
            .padding(
                horizontal = if (compact) 6.dp else 9.dp,
                vertical = if (compact) 2.dp else 3.5.dp
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.WorkspacePremium,
            contentDescription = "SVIP $level badge",
            tint = Color(0xFF1A1204),
            modifier = Modifier.size(if (compact) 11.dp else 13.dp)
        )
        Text(
            text = tier.label,
            color = Color(0xFF1A1204),
            fontSize = if (compact) 9.sp else 10.5.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 0.4.sp
        )
    }
}

/**
 * Small shield indicator marking SVIP seat priority protection.
 */
@Composable
fun SvipProtectionShield(
    level: Int,
    modifier: Modifier = Modifier
) {
    val tier = svipTierForLevel(level) ?: return
    Box(
        modifier = modifier
            .size(18.dp)
            .clip(CircleShape)
            .background(Color(0xFF0E1322))
            .border(1.dp, tier.glowColor, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.Shield,
            contentDescription = "SVIP $level seat protection",
            tint = tier.glowColor,
            modifier = Modifier.size(11.dp)
        )
    }
}

/**
 * Tier-specific animated avatar borders across mic seats, profiles, and chat:
 * - SVIP 1-3: Shimmering Silver-Gold dual metallic ring
 * - SVIP 4-7: Blazing Phoenix Fire orbiting ember border
 * - SVIP 8-10: Rotating 3D Imperial Crown perched atop + radiant Royal Aura rings
 */
@Composable
fun SvipAvatarFrame(
    avatar: AvatarVisual,
    svipLevel: Int,
    size: Dp,
    modifier: Modifier = Modifier
) {
    val tier = svipTierForLevel(svipLevel)
    if (tier == null) {
        UserAvatarCircle(avatar = avatar, size = size, modifier = modifier)
        return
    }
    val infinite = rememberInfiniteTransition(label = "svip_frame_$svipLevel")
    val spinDeg by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when {
                    svipLevel >= 8 -> 2600
                    svipLevel >= 4 -> 2100
                    else -> 3200
                },
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "svip_frame_spin"
    )
    val pulse by infinite.animateFloat(
        initialValue = 0.72f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "svip_frame_pulse"
    )
    val extraPad = when {
        size < 30.dp -> 6.dp
        svipLevel >= 8 -> 12.dp
        svipLevel >= 4 -> 10.dp
        else -> 8.dp
    }
    Box(
        modifier = modifier.size(size + extraPad),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radius = this.size.minDimension / 2f
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            val strokePx = if (size < 30.dp) 2.dp.toPx() else 3.dp.toPx()
            val angleRad = (spinDeg * PI / 180.0)

            when {
                svipLevel >= 9 -> {
                    // SVIP 9 Rainbow Imperial Dragon & SVIP 10 Supreme Celestial Warrior crown aura
                    val ringColors = if (svipLevel == 10) {
                        listOf(
                            Color(0xFFFFFFFF), Color(0xFFFFD700),
                            Color(0xFFFDE68A), Color(0xFFB45309),
                            Color(0xFFFFFFFF)
                        )
                    } else {
                        listOf(
                            Color(0xFF22D3EE), Color(0xFFFDE047),
                            Color(0xFFF43F5E), Color(0xFFA855F7),
                            Color(0xFF22D3EE)
                        )
                    }
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                tier.glowColor.copy(alpha = 0.42f * pulse),
                                tier.gradientMid.copy(alpha = 0.24f * pulse),
                                Color.Transparent
                            ),
                            center = center,
                            radius = radius
                        ),
                        radius = radius
                    )
                    drawCircle(
                        brush = Brush.sweepGradient(ringColors, center = center),
                        radius = radius - strokePx * 0.8f,
                        style = Stroke(width = strokePx * 1.15f)
                    )
                    if (size >= 30.dp) {
                        for (i in 0 until 6) {
                            val a = angleRad + i * (PI / 3.0)
                            val ox = center.x + cos(a).toFloat() * (radius - strokePx * 0.9f)
                            val oy = center.y + sin(a).toFloat() * (radius - strokePx * 0.9f)
                            drawCircle(
                                color = ringColors[i % ringColors.size],
                                radius = (if (svipLevel == 10) 2.8f else 2.4f).dp.toPx(),
                                center = Offset(ox, oy)
                            )
                        }
                    }
                }
                svipLevel >= 5 -> {
                    // SVIP 5-8: Phoenix, Golden Tiger, Sun Lion, Infernal Gold-Black Dragon
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                tier.glowColor.copy(alpha = 0.36f * pulse),
                                tier.gradientEnd.copy(alpha = 0.22f * pulse),
                                Color.Transparent
                            ),
                            center = center,
                            radius = radius
                        ),
                        radius = radius
                    )
                    drawCircle(
                        brush = Brush.sweepGradient(
                            listOf(
                                tier.gradientMid, tier.glowColor,
                                tier.gradientStart, tier.gradientEnd,
                                tier.gradientMid
                            ),
                            center = center
                        ),
                        radius = radius - strokePx * 0.7f,
                        style = Stroke(width = strokePx)
                    )
                    if (size >= 30.dp) {
                        for (i in 0 until 5) {
                            val a = angleRad * 1.15 + i * (2.0 * PI / 5.0)
                            val rOff = radius - strokePx * 0.75f
                            val ex = center.x + cos(a).toFloat() * rOff
                            val ey = center.y + sin(a).toFloat() * rOff
                            drawCircle(
                                color = if (i % 2 == 0) tier.gradientMid else tier.glowColor,
                                radius = (1.9f + (i % 2) * 0.9f).dp.toPx(),
                                center = Offset(ex, ey)
                            )
                        }
                    }
                }
                else -> {
                    // SVIP 1-4: Emerald Fox, Frost-Flame Wolf, Violet Serpent, Crimson Pegasus
                    drawCircle(
                        color = tier.glowColor.copy(alpha = 0.26f * pulse),
                        radius = radius
                    )
                    drawCircle(
                        brush = Brush.sweepGradient(
                            listOf(
                                tier.gradientMid, tier.glowColor,
                                tier.gradientStart, tier.gradientEnd,
                                tier.gradientMid
                            ),
                            center = center
                        ),
                        radius = radius - strokePx * 0.65f,
                        style = Stroke(width = strokePx)
                    )
                    if (size >= 34.dp && svipLevel >= 2) {
                        for (i in 0 until 3) {
                            val a = angleRad + i * (2.0 * PI / 3.0)
                            val ex = center.x + cos(a).toFloat() * (radius - strokePx * 0.7f)
                            val ey = center.y + sin(a).toFloat() * (radius - strokePx * 0.7f)
                            drawCircle(
                                color = tier.gradientMid,
                                radius = 1.8.dp.toPx(),
                                center = Offset(ex, ey)
                            )
                        }
                    }
                }
            }
        }
        UserAvatarCircle(
            avatar = avatar.copy(ringColor = tier.glowColor),
            size = size
        )
        // Floating Royal Crown perched atop SVIP 7-10 avatars
        if (svipLevel >= 7 && size >= 34.dp) {
            Text(
                text = "👑",
                fontSize = if (size >= 60.dp) 18.sp else 12.sp,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 0.dp)
            )
        }
    }
}

/**
 * Custom colored expanding voice-activity wave rings for seated SVIP speakers
 * synced to each SVIP 1–10 mythical creature's exact palette.
 */
@Composable
fun SvipVoiceWaveRing(
    svipLevel: Int,
    rmsLevel: Float,
    size: Dp,
    modifier: Modifier = Modifier
) {
    val tier = svipTierForLevel(svipLevel) ?: return
    val infinite = rememberInfiniteTransition(label = "svip_wave_$svipLevel")
    val wavePhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (svipLevel >= 8) 950 else 1250, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_phase"
    )
    val primaryColor = tier.glowColor
    val secondaryColor = tier.gradientMid
    val goldAccent = Color(0xFFF5C451)
    Canvas(modifier = modifier.size(size + 30.dp)) {
        val center = Offset(this.size.width / 2f, this.size.height / 2f)
        val baseR = size.toPx() / 2f
        val energy = rmsLevel.coerceIn(0.32f, 1.0f)
        val maxExpand = (13f + energy * 16f).dp.toPx()
        for (ring in 0..2) {
            val t = (wavePhase + ring / 3f) % 1f
            val r = baseR + t * maxExpand
            val alpha = ((1f - t) * (0.48f + energy * 0.48f)).coerceIn(0f, 0.94f)
            val color = when (ring) {
                0 -> primaryColor
                1 -> secondaryColor
                else -> goldAccent
            }
            drawCircle(
                color = color.copy(alpha = alpha),
                radius = r,
                center = center,
                style = Stroke(width = ((2.6f - t * 1.15f) + energy * 1.5f).dp.toPx())
            )
        }
    }
}

/**
 * Royal room entry banner broadcast ("SVIP [Level] [Username] has arrived in the room!")
 * with animated sparkle particles tailored to the SVIP tier.
 */
@Composable
fun SvipEntryBannerOverlay(
    event: SvipEntryBannerEvent?,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = event != null,
        enter = slideInHorizontally(
            initialOffsetX = { -it },
            animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing)
        ) + fadeIn(animationSpec = tween(300)),
        exit = slideOutHorizontally(
            targetOffsetX = { it },
            animationSpec = tween(durationMillis = 400)
        ) + fadeOut(animationSpec = tween(250)),
        modifier = modifier
    ) {
        val current = event ?: return@AnimatedVisibility
        val tier = svipTierForLevel(current.svipLevel) ?: return@AnimatedVisibility
        val infinite = rememberInfiniteTransition(label = "entry_particles")
        val phase by infinite.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1900, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "particle_phase"
        )
        val sparkles = remember(current.id) {
            List(14) { idx ->
                Triple(
                    ((idx * 37) % 100) / 100f,
                    ((idx * 53) % 100) / 100f,
                    2f + (idx % 3) * 1.4f
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 4.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Color(0xF0151008),
                            tier.gradientEnd.copy(alpha = 0.92f),
                            tier.gradientStart.copy(alpha = 0.92f),
                            Color(0xF0151008)
                        )
                    )
                )
                .border(1.5.dp, tier.gradientMid, RoundedCornerShape(18.dp))
        ) {
            Canvas(modifier = Modifier.matchParentSize()) {
                sparkles.forEachIndexed { idx, (fx, fy, r) ->
                    val driftX = (sin(phase + idx * 0.9f) * 8f)
                    val driftY = (cos(phase + idx * 0.7f) * 5f)
                    val alpha = (0.35f + 0.55f * ((sin(phase * 1.5f + idx) + 1f) / 2f)).coerceIn(0f, 1f)
                    drawCircle(
                        color = if (idx % 2 == 0) tier.gradientMid.copy(alpha = alpha)
                        else Color.White.copy(alpha = alpha * 0.85f),
                        radius = r.dp.toPx(),
                        center = Offset(
                            x = (fx * size.width + driftX).coerceIn(0f, size.width),
                            y = (fy * size.height + driftY).coerceIn(0f, size.height)
                        )
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SvipAvatarFrame(
                    avatar = current.avatar,
                    svipLevel = current.svipLevel,
                    size = 38.dp
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SvipBadgePill(level = current.svipLevel, compact = true)
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = tier.gradientMid,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = tier.title.uppercase(),
                            color = tier.gradientMid,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.6.sp
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${tier.label} ${current.username} has arrived in the room!",
                        color = Color.White,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
