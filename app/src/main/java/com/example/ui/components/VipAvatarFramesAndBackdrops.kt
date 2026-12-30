package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AvatarVisual
import com.example.data.RoomBackgroundThemeSpec
import com.example.data.SECONDARY_RESELLER_FRAME_ID
import com.example.data.vipAvatarFrameById
import androidx.compose.ui.text.font.FontWeight
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Renders the user's equipped animated VIP Avatar Frame cleanly around their DP:
 * - On Voice Room Mic Seats (layered neatly INSIDE the live voice sound-wave ring)
 * - In Room Chat bubbles
 * - On their 3D Tilted Profile Card
 * - In the Top Gifters Leaderboard
 *
 * Falls back cleanly to SvipAvatarFrame (if svipLevel > 0) or UserAvatarCircle.
 */
@Composable
fun VipEquippedAvatarFrame(
    avatar: AvatarVisual,
    equippedFrameId: String?,
    svipLevel: Int,
    size: Dp,
    modifier: Modifier = Modifier
) {
    val frameSpec = vipAvatarFrameById(equippedFrameId)
    if (frameSpec == null) {
        if (svipLevel > 0) {
            SvipAvatarFrame(avatar = avatar, svipLevel = svipLevel, size = size, modifier = modifier)
        } else {
            UserAvatarCircle(avatar = avatar, size = size, modifier = modifier)
        }
        return
    }

    val infinite = rememberInfiniteTransition(label = "vip_frame_${frameSpec.id}")
    val spinDeg by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "vip_spin"
    )
    val pulse by infinite.animateFloat(
        initialValue = 0.72f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1250, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "vip_pulse"
    )

    val isSecondaryResellerFrame = frameSpec.id == SECONDARY_RESELLER_FRAME_ID
    val extraPad = when {
        isSecondaryResellerFrame && size < 30.dp -> 8.dp
        isSecondaryResellerFrame && size >= 68.dp -> 22.dp
        isSecondaryResellerFrame -> 15.dp
        size < 30.dp -> 7.dp
        size >= 68.dp -> 18.dp
        else -> 12.dp
    }
    val showCrownEmoji = size >= 44.dp && frameSpec.id in setOf(
        "emerald_royal", "obsidian_lightning", "imperial_ssking"
    )

    Box(
        modifier = modifier.size(size + extraPad),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            val radius = this.size.minDimension / 2f
            val strokePx = if (size < 30.dp) 1.9.dp.toPx() else 2.8.dp.toPx()
            val ringRadius = radius - strokePx * 1.15f

            // Soft radial aura behind the frame
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        frameSpec.glowColor.copy(alpha = 0.36f * pulse),
                        frameSpec.primaryColor.copy(alpha = 0.16f * pulse),
                        Color.Transparent
                    ),
                    center = center,
                    radius = radius
                ),
                radius = radius,
                center = center
            )

            when (frameSpec.id) {
                SECONDARY_RESELLER_FRAME_ID -> drawSecondaryResellerFrame(center, ringRadius, strokePx, spinDeg, pulse, size >= 30.dp)
                "golden_laurel" -> drawGoldenLaurelFrame(center, ringRadius, strokePx, spinDeg, pulse, size >= 30.dp)
                "crimson_dragon" -> drawCrimsonDragonFrame(center, ringRadius, strokePx, spinDeg, pulse, size >= 30.dp)
                "celestial_phoenix" -> drawCelestialPhoenixFrame(center, ringRadius, strokePx, spinDeg, pulse, size >= 30.dp)
                "emerald_royal" -> drawEmeraldRoyalFrame(center, ringRadius, strokePx, spinDeg, pulse, size >= 30.dp)
                "obsidian_lightning" -> drawObsidianLightningFrame(center, ringRadius, strokePx, spinDeg, pulse, size >= 30.dp)
                "imperial_ssking" -> drawImperialSSKingFrame(center, ringRadius, strokePx, spinDeg, pulse, size >= 30.dp)
                else -> {
                    drawCircle(
                        brush = Brush.sweepGradient(
                            listOf(frameSpec.primaryColor, frameSpec.secondaryColor, frameSpec.primaryColor),
                            center = center
                        ),
                        radius = ringRadius,
                        center = center,
                        style = Stroke(width = strokePx)
                    )
                }
            }
        }

        UserAvatarCircle(
            avatar = avatar.copy(ringColor = frameSpec.primaryColor),
            size = size,
            borderWidth = if (size < 30.dp) 1.2.dp else if (isSecondaryResellerFrame) 2.dp else 1.8.dp
        )

        if (isSecondaryResellerFrame) {
            // Top diamond crest jewel
            if (size >= 34.dp) {
                Text(
                    text = "💎",
                    fontSize = when {
                        size >= 68.dp -> 13.sp
                        size >= 44.dp -> 10.sp
                        else -> 8.sp
                    },
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .offset(y = if (size >= 68.dp) (-5).dp else (-3).dp)
                )
            }
            // Embedded curved metallic-gold ribbon plaque on bottom arc reading "SECONDARY RESELLER"
            val ribbonTextSize = when {
                size >= 68.dp -> 6.6.sp
                size >= 48.dp -> 5.0.sp
                size >= 36.dp -> 4.3.sp
                else -> 3.6.sp
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .offset(y = if (size >= 68.dp) 2.dp else 1.dp)
                    .shadow(
                        elevation = if (size >= 44.dp) 6.dp else 2.dp,
                        shape = RoundedCornerShape(999.dp),
                        ambientColor = Color(0xFFF5C451),
                        spotColor = Color(0xFFF5C451)
                    )
                    .clip(RoundedCornerShape(999.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                Color(0xFF0D0D12),
                                Color(0xFF332408),
                                Color(0xFF0D0D12)
                            )
                        )
                    )
                    .border(
                        width = if (size >= 44.dp) 1.1.dp else 0.75.dp,
                        brush = Brush.horizontalGradient(
                            listOf(
                                Color(0xFFB47B1A),
                                Color(0xFFFFF3C4),
                                Color(0xFFF5C451),
                                Color(0xFF67E8F9),
                                Color(0xFFF5C451)
                            )
                        ),
                        shape = RoundedCornerShape(999.dp)
                    )
                    .padding(
                        horizontal = when {
                            size >= 68.dp -> 7.dp
                            size >= 44.dp -> 4.5.dp
                            else -> 3.dp
                        },
                        vertical = if (size >= 68.dp) 2.dp else 0.8.dp
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "SECONDARY RESELLER",
                    color = Color(0xFFFFF3C4),
                    fontSize = ribbonTextSize,
                    fontWeight = FontWeight.Black,
                    letterSpacing = if (size >= 68.dp) 0.45.sp else 0.15.sp,
                    maxLines = 1,
                    softWrap = false
                )
            }
        } else if (showCrownEmoji) {
            Text(
                text = when (frameSpec.id) {
                    "obsidian_lightning" -> "⚡"
                    "imperial_ssking" -> "✨"
                    else -> "👑"
                },
                fontSize = if (size >= 68.dp) 14.sp else 10.sp,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = if (size >= 68.dp) (-5).dp else (-4).dp)
            )
        }
    }
}

private fun DrawScope.drawSecondaryResellerFrame(
    center: Offset,
    ringRadius: Float,
    strokePx: Float,
    spinDeg: Float,
    pulse: Float,
    detailed: Boolean
) {
    val obsidian = Color(0xFF0D0D12)
    val deepGold = Color(0xFF9E6B12)
    val gold = Color(0xFFF5C451)
    val starlightGold = Color(0xFFFFF7D6)
    val diamondCyan = Color(0xFF67E8F9)

    // Obsidian base backing ring for rich metallic contrast
    drawCircle(
        color = obsidian,
        radius = ringRadius + strokePx * 0.42f,
        center = center,
        style = Stroke(width = strokePx * 1.65f)
    )
    // Main rotating liquid-gold & diamond-ice filigree bezel
    rotate(degrees = spinDeg * 0.55f, pivot = center) {
        drawCircle(
            brush = Brush.sweepGradient(
                listOf(deepGold, gold, starlightGold, diamondCyan, gold, deepGold, starlightGold, deepGold),
                center = center
            ),
            radius = ringRadius,
            center = center,
            style = Stroke(width = strokePx * 1.25f)
        )
    }
    // Inner glowing rim
    drawCircle(
        color = starlightGold.copy(alpha = 0.55f * pulse),
        radius = ringRadius - strokePx * 0.65f,
        center = center,
        style = Stroke(width = strokePx * 0.35f)
    )

    if (detailed) {
        // Ornate filigree gold leaf notches flanking both sides of the ring
        for (side in listOf(-1f, 1f)) {
            for (i in 0 until 6) {
                val deg = if (side < 0) 130f + i * 20f else 50f - i * 20f
                val rad = deg * PI / 180.0
                val lx = center.x + cos(rad).toFloat() * (ringRadius + strokePx * 0.62f)
                val ly = center.y + sin(rad).toFloat() * (ringRadius + strokePx * 0.62f)
                rotate(degrees = deg + 90f * side, pivot = Offset(lx, ly)) {
                    drawOval(
                        color = if (i % 2 == 0) gold else starlightGold.copy(alpha = 0.92f),
                        topLeft = Offset(lx - strokePx * 0.45f, ly - strokePx * 0.85f),
                        size = Size(strokePx * 0.9f, strokePx * 1.7f)
                    )
                }
            }
        }
        // Counter-rotating sparkling diamond accents around the outer halo
        for (i in 0 until 6) {
            val a = (-spinDeg * 0.9f + i * 60f) * PI / 180.0
            val sx = center.x + cos(a).toFloat() * (ringRadius + strokePx * 0.92f)
            val sy = center.y + sin(a).toFloat() * (ringRadius + strokePx * 0.92f)
            val sparkleR = strokePx * (0.46f + 0.24f * pulse)
            val dPath = Path().apply {
                moveTo(sx, sy - sparkleR * 1.35f)
                lineTo(sx + sparkleR * 0.9f, sy)
                lineTo(sx, sy + sparkleR * 1.35f)
                lineTo(sx - sparkleR * 0.9f, sy)
                close()
            }
            drawPath(
                path = dPath,
                color = (if (i % 2 == 0) diamondCyan else starlightGold).copy(alpha = 0.88f * pulse)
            )
        }
    }
}

private fun DrawScope.drawGoldenLaurelFrame(
    center: Offset,
    ringRadius: Float,
    strokePx: Float,
    spinDeg: Float,
    pulse: Float,
    detailed: Boolean
) {
    val gold = Color(0xFFF5C451)
    val paleGold = Color(0xFFFFF3C4)
    val bronzeGold = Color(0xFFB47B1A)

    drawCircle(
        brush = Brush.sweepGradient(listOf(gold, paleGold, bronzeGold, paleGold, gold), center = center),
        radius = ringRadius,
        center = center,
        style = Stroke(width = strokePx)
    )
    if (detailed) {
        // Left & right laurel leaf arcs
        val leafCount = 7
        for (side in listOf(-1f, 1f)) {
            for (i in 0 until leafCount) {
                val deg = if (side < 0) 115f + i * 19f else 65f - i * 19f
                val rad = deg * PI / 180.0
                val lx = center.x + cos(rad).toFloat() * (ringRadius + strokePx * 0.45f)
                val ly = center.y + sin(rad).toFloat() * (ringRadius + strokePx * 0.45f)
                rotate(degrees = deg + 90f * side, pivot = Offset(lx, ly)) {
                    drawOval(
                        color = if (i % 2 == 0) gold else paleGold.copy(alpha = 0.92f),
                        topLeft = Offset(lx - strokePx * 0.48f, ly - strokePx * 0.95f),
                        size = Size(strokePx * 0.96f, strokePx * 1.9f)
                    )
                }
            }
        }
        // Subtle rotating dew spark
        val a = spinDeg * PI / 180.0
        drawCircle(
            color = Color.White.copy(alpha = 0.9f * pulse),
            radius = strokePx * 0.72f,
            center = Offset(center.x + cos(a).toFloat() * ringRadius, center.y + sin(a).toFloat() * ringRadius)
        )
    }
}

private fun DrawScope.drawCrimsonDragonFrame(
    center: Offset,
    ringRadius: Float,
    strokePx: Float,
    spinDeg: Float,
    pulse: Float,
    detailed: Boolean
) {
    val crimson = Color(0xFFEF4444)
    val ember = Color(0xFFF97316)
    val gold = Color(0xFFF5C451)

    drawCircle(
        brush = Brush.sweepGradient(listOf(crimson, ember, gold, crimson, ember, crimson), center = center),
        radius = ringRadius,
        center = center,
        style = Stroke(width = strokePx * 1.1f)
    )
    rotate(degrees = spinDeg, pivot = center) {
        drawArc(
            color = ember.copy(alpha = 0.92f),
            startAngle = 0f,
            sweepAngle = 115f,
            useCenter = false,
            topLeft = Offset(center.x - (ringRadius + strokePx), center.y - (ringRadius + strokePx)),
            size = Size((ringRadius + strokePx) * 2f, (ringRadius + strokePx) * 2f),
            style = Stroke(width = strokePx * 0.85f, cap = StrokeCap.Round)
        )
        drawArc(
            color = gold.copy(alpha = 0.88f * pulse),
            startAngle = 180f,
            sweepAngle = 100f,
            useCenter = false,
            topLeft = Offset(center.x - (ringRadius + strokePx), center.y - (ringRadius + strokePx)),
            size = Size((ringRadius + strokePx) * 2f, (ringRadius + strokePx) * 2f),
            style = Stroke(width = strokePx * 0.72f, cap = StrokeCap.Round)
        )
    }
    if (detailed) {
        for (i in 0 until 4) {
            val a = (-spinDeg * 1.4f + i * 90f) * PI / 180.0
            drawCircle(
                color = if (i % 2 == 0) Color(0xFFFFD54F) else crimson,
                radius = strokePx * 0.72f,
                center = Offset(
                    center.x + cos(a).toFloat() * (ringRadius + strokePx * 0.85f),
                    center.y + sin(a).toFloat() * (ringRadius + strokePx * 0.85f)
                )
            )
        }
    }
}

private fun DrawScope.drawCelestialPhoenixFrame(
    center: Offset,
    ringRadius: Float,
    strokePx: Float,
    spinDeg: Float,
    pulse: Float,
    detailed: Boolean
) {
    val amber = Color(0xFFF59E0B)
    val rose = Color(0xFFF43F5E)
    val cream = Color(0xFFFFF3C4)

    drawCircle(
        brush = Brush.sweepGradient(listOf(amber, cream, rose, amber, rose, amber), center = center),
        radius = ringRadius,
        center = center,
        style = Stroke(width = strokePx * 1.1f)
    )
    if (detailed) {
        // Stylized left & right sweeping phoenix wing feathers
        val wingLift = sin(spinDeg * PI / 90.0).toFloat() * strokePx * 0.6f
        for (side in listOf(-1f, 1f)) {
            for (feather in 0..2) {
                val baseAngle = if (side < 0) 155f + feather * 17f else 25f - feather * 17f
                val rad = baseAngle * PI / 180.0
                val startR = ringRadius * 0.96f
                val endR = ringRadius + strokePx * (1.8f - feather * 0.3f)
                val sx = center.x + cos(rad).toFloat() * startR
                val sy = center.y + sin(rad).toFloat() * startR
                val ex = center.x + cos(rad).toFloat() * endR
                val ey = center.y + sin(rad).toFloat() * endR - wingLift
                drawLine(
                    brush = Brush.linearGradient(listOf(cream, amber, rose), Offset(sx, sy), Offset(ex, ey)),
                    start = Offset(sx, sy),
                    end = Offset(ex, ey),
                    strokeWidth = strokePx * 0.8f,
                    cap = StrokeCap.Round
                )
            }
        }
        // Rising ember sparks
        for (i in 0 until 5) {
            val a = (spinDeg + i * 72f) * PI / 180.0
            drawCircle(
                color = (if (i % 2 == 0) cream else amber).copy(alpha = 0.82f * pulse),
                radius = strokePx * 0.48f,
                center = Offset(
                    center.x + cos(a).toFloat() * (ringRadius + strokePx * 0.6f),
                    center.y + sin(a).toFloat() * (ringRadius + strokePx * 0.6f)
                )
            )
        }
    }
}

private fun DrawScope.drawEmeraldRoyalFrame(
    center: Offset,
    ringRadius: Float,
    strokePx: Float,
    spinDeg: Float,
    pulse: Float,
    detailed: Boolean
) {
    val emerald = Color(0xFF10B981)
    val mint = Color(0xFF6EE7B7)
    val gold = Color(0xFFF5C451)

    drawCircle(
        brush = Brush.sweepGradient(listOf(emerald, gold, mint, gold, emerald), center = center),
        radius = ringRadius,
        center = center,
        style = Stroke(width = strokePx * 1.15f)
    )
    rotate(degrees = spinDeg * 0.65f, pivot = center) {
        val hexPath = Path()
        val vertices = 8
        val outerR = ringRadius + strokePx * 0.65f
        for (i in 0 until vertices) {
            val a = (i * 2.0 * PI) / vertices
            val px = center.x + cos(a).toFloat() * outerR
            val py = center.y + sin(a).toFloat() * outerR
            if (i == 0) hexPath.moveTo(px, py) else hexPath.lineTo(px, py)
        }
        hexPath.close()
        drawPath(
            path = hexPath,
            color = gold.copy(alpha = 0.65f * pulse),
            style = Stroke(width = strokePx * 0.55f)
        )
    }
    if (detailed) {
        for (i in 0 until 4) {
            val a = (spinDeg * 0.65f + i * 90f) * PI / 180.0
            drawCircle(
                color = if (i % 2 == 0) mint else gold,
                radius = strokePx * 0.72f,
                center = Offset(
                    center.x + cos(a).toFloat() * ringRadius,
                    center.y + sin(a).toFloat() * ringRadius
                )
            )
        }
    }
}

private fun DrawScope.drawObsidianLightningFrame(
    center: Offset,
    ringRadius: Float,
    strokePx: Float,
    spinDeg: Float,
    pulse: Float,
    detailed: Boolean
) {
    val electric = Color(0xFF38BDF8)
    val whiteGold = Color(0xFFFFF3C4)
    val gold = Color(0xFFF5C451)
    val obsidian = Color(0xFF0D0D12)

    drawCircle(color = obsidian, radius = ringRadius + strokePx * 0.35f, center = center, style = Stroke(width = strokePx * 1.4f))
    drawCircle(
        brush = Brush.sweepGradient(listOf(electric, whiteGold, gold, electric, obsidian, electric), center = center),
        radius = ringRadius,
        center = center,
        style = Stroke(width = strokePx * 1.15f)
    )
    if (detailed) {
        rotate(degrees = spinDeg * 1.8f, pivot = center) {
            for (bolt in 0 until 4) {
                val base = bolt * 90f
                val rad1 = (base * PI / 180.0)
                val rad2 = ((base + 14f) * PI / 180.0)
                val rad3 = ((base + 24f) * PI / 180.0)
                val p1 = Offset(center.x + cos(rad1).toFloat() * (ringRadius - strokePx * 0.3f), center.y + sin(rad1).toFloat() * (ringRadius - strokePx * 0.3f))
                val p2 = Offset(center.x + cos(rad2).toFloat() * (ringRadius + strokePx * 1.55f), center.y + sin(rad2).toFloat() * (ringRadius + strokePx * 1.55f))
                val p3 = Offset(center.x + cos(rad3).toFloat() * (ringRadius + strokePx * 0.45f), center.y + sin(rad3).toFloat() * (ringRadius + strokePx * 0.45f))
                drawLine(whiteGold.copy(alpha = 0.92f * pulse), p1, p2, strokeWidth = strokePx * 0.65f, cap = StrokeCap.Round)
                drawLine(electric.copy(alpha = 0.85f), p2, p3, strokeWidth = strokePx * 0.55f, cap = StrokeCap.Round)
            }
        }
    }
}

private fun DrawScope.drawImperialSSKingFrame(
    center: Offset,
    ringRadius: Float,
    strokePx: Float,
    spinDeg: Float,
    pulse: Float,
    detailed: Boolean
) {
    val starlight = Color(0xFFFFF3C4)
    val gold = Color(0xFFF5C451)
    val violet = Color(0xFFA855F7)
    val cyan = Color(0xFF67E8F9)

    // Twin counter-rotating celestial rings
    rotate(degrees = spinDeg, pivot = center) {
        drawCircle(
            brush = Brush.sweepGradient(listOf(starlight, gold, violet, cyan, gold, starlight), center = center),
            radius = ringRadius,
            center = center,
            style = Stroke(width = strokePx * 1.25f)
        )
    }
    rotate(degrees = -spinDeg * 1.3f, pivot = center) {
        drawArc(
            color = starlight.copy(alpha = 0.92f * pulse),
            startAngle = 0f,
            sweepAngle = 70f,
            useCenter = false,
            topLeft = Offset(center.x - (ringRadius + strokePx * 0.9f), center.y - (ringRadius + strokePx * 0.9f)),
            size = Size((ringRadius + strokePx * 0.9f) * 2f, (ringRadius + strokePx * 0.9f) * 2f),
            style = Stroke(width = strokePx * 0.65f, cap = StrokeCap.Round)
        )
        drawArc(
            color = gold.copy(alpha = 0.92f),
            startAngle = 180f,
            sweepAngle = 70f,
            useCenter = false,
            topLeft = Offset(center.x - (ringRadius + strokePx * 0.9f), center.y - (ringRadius + strokePx * 0.9f)),
            size = Size((ringRadius + strokePx * 0.9f) * 2f, (ringRadius + strokePx * 0.9f) * 2f),
            style = Stroke(width = strokePx * 0.65f, cap = StrokeCap.Round)
        )
    }
    if (detailed) {
        for (i in 0 until 8) {
            val a = (spinDeg * 0.9f + i * 45f) * PI / 180.0
            val sparkleR = ringRadius + if (i % 2 == 0) strokePx * 1.0f else strokePx * 0.2f
            drawCircle(
                color = if (i % 2 == 0) starlight else cyan.copy(alpha = 0.85f),
                radius = strokePx * (if (i % 2 == 0) 0.68f else 0.45f) * pulse,
                center = Offset(
                    center.x + cos(a).toFloat() * sparkleR,
                    center.y + sin(a).toFloat() * sparkleR
                )
            )
        }
    }
}

/**
 * Layer 0 luxury dark-mode room backdrop drawn behind the fixed 4x3 (12-seat) mic grid.
 * Non-intrusive, rich dark palette with subtle animated architecture & floating particles.
 */
fun DrawScope.drawRoomLuxuryBackdrop(
    themeSpec: RoomBackgroundThemeSpec,
    timeSec: Float
) {
    // Rich dark-mode vertical base
    drawRect(
        brush = Brush.verticalGradient(
            colorStops = arrayOf(
                0.0f to themeSpec.skyTop,
                0.42f to themeSpec.skyMid,
                0.78f to themeSpec.skyTop,
                1.0f to themeSpec.skyBottom
            )
        )
    )

    val cx = size.width * 0.5f
    val cy = size.height * 0.44f
    val breathe = 0.94f + 0.06f * sin(timeSec * 0.85f)

    // Soft center glow halo framing the locked 4x3 mic seats
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                themeSpec.accentPrimary.copy(alpha = 0.20f),
                themeSpec.accentSecondary.copy(alpha = 0.08f),
                Color.Transparent
            ),
            center = Offset(cx, cy),
            radius = size.width * 0.68f * breathe
        ),
        radius = size.width * 0.68f * breathe,
        center = Offset(cx, cy)
    )

    when (themeSpec.id) {
        "midnight_royal_starfield" -> {
            // Twinkling starfield + subtle constellation arcs
            for (i in 0 until 32) {
                val sx = ((i * 61 + 13) % 100) / 100f * size.width
                val sy = ((i * 43 + 7) % 72) / 100f * size.height
                val tw = (0.2f + 0.8f * abs(sin(timeSec * (1.2f + (i % 4) * 0.4f) + i))).coerceIn(0.1f, 1f)
                drawCircle(
                    color = themeSpec.particleColor.copy(alpha = tw * 0.72f),
                    radius = if (i % 5 == 0) 2.6f else 1.4f,
                    center = Offset(sx, sy)
                )
            }
            drawOval(
                color = themeSpec.accentPrimary.copy(alpha = 0.10f),
                topLeft = Offset(cx - size.width * 0.46f, cy - size.height * 0.20f),
                size = Size(size.width * 0.92f, size.height * 0.40f),
                style = Stroke(width = 1.2f)
            )
        }
        "crimson_velvet_vip" -> {
            // Draped crimson velvet spotlight cones from chandelier top
            for (i in -1..1) {
                val topX = cx + i * size.width * 0.28f
                val path = Path().apply {
                    moveTo(topX - 18f, 0f)
                    lineTo(topX + 18f, 0f)
                    lineTo(topX + size.width * 0.20f, size.height * 0.70f)
                    lineTo(topX - size.width * 0.20f, size.height * 0.70f)
                    close()
                }
                drawPath(
                    path = path,
                    brush = Brush.verticalGradient(
                        listOf(
                            themeSpec.accentSecondary.copy(alpha = 0.12f),
                            themeSpec.accentPrimary.copy(alpha = 0.06f),
                            Color.Transparent
                        ),
                        startY = 0f,
                        endY = size.height * 0.70f
                    )
                )
            }
            // Gold chandelier halo at top center
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color(0xFFF5C451).copy(alpha = 0.22f * breathe), Color.Transparent),
                    center = Offset(cx, size.height * 0.08f),
                    radius = size.width * 0.34f
                ),
                radius = size.width * 0.34f,
                center = Offset(cx, size.height * 0.08f)
            )
        }
        "emerald_sultanate" -> {
            // Subtle architectural Islamic pointed arch silhouette behind the grid
            val archW = size.width * 0.86f
            val archTop = size.height * 0.16f
            val archBottom = size.height * 0.72f
            val archPath = Path().apply {
                moveTo(cx - archW * 0.5f, archBottom)
                lineTo(cx - archW * 0.5f, size.height * 0.36f)
                quadraticTo(cx - archW * 0.42f, archTop, cx, archTop - 16f)
                quadraticTo(cx + archW * 0.42f, archTop, cx + archW * 0.5f, size.height * 0.36f)
                lineTo(cx + archW * 0.5f, archBottom)
            }
            drawPath(
                path = archPath,
                color = themeSpec.accentSecondary.copy(alpha = 0.16f),
                style = Stroke(width = 2.0f)
            )
            drawPath(
                path = archPath,
                brush = Brush.verticalGradient(
                    listOf(themeSpec.accentPrimary.copy(alpha = 0.10f), Color.Transparent),
                    startY = archTop,
                    endY = archBottom
                )
            )
        }
        "celestial_imperial_aurora" -> {
            // Flowing liquid aurora ribbons sweeping gently above the fixed seat grid
            val shift = sin(timeSec * 0.45f) * 32f
            val ribbon = Path().apply {
                moveTo(0f, size.height * 0.24f + shift * 0.4f)
                cubicTo(
                    size.width * 0.30f, size.height * 0.12f - shift,
                    size.width * 0.70f, size.height * 0.34f + shift,
                    size.width, size.height * 0.18f - shift * 0.3f
                )
                lineTo(size.width, size.height * 0.48f)
                cubicTo(
                    size.width * 0.65f, size.height * 0.56f - shift * 0.5f,
                    size.width * 0.35f, size.height * 0.38f + shift * 0.4f,
                    0f, size.height * 0.52f
                )
                close()
            }
            drawPath(
                path = ribbon,
                brush = Brush.horizontalGradient(
                    listOf(
                        themeSpec.accentPrimary.copy(alpha = 0.15f),
                        Color(0xFF38BDF8).copy(alpha = 0.10f),
                        themeSpec.accentSecondary.copy(alpha = 0.14f)
                    )
                )
            )
        }
        else -> {
            // Obsidian Gold Palace: arched framing rings & warm gold spotlight
            val ovalW = size.width * 0.94f
            val ovalH = size.height * 0.42f
            drawOval(
                color = themeSpec.accentPrimary.copy(alpha = 0.12f),
                topLeft = Offset(cx - ovalW * 0.5f, cy - ovalH * 0.5f),
                size = Size(ovalW, ovalH),
                style = Stroke(width = 1.5f)
            )
            drawOval(
                color = themeSpec.accentSecondary.copy(alpha = 0.09f),
                topLeft = Offset(cx - ovalW * 0.36f, cy - ovalH * 0.36f),
                size = Size(ovalW * 0.72f, ovalH * 0.72f),
                style = Stroke(width = 1.2f)
            )
        }
    }
}
