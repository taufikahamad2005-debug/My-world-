package com.example.ui.stage

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AvatarVisual
import com.example.data.QueuedTieredGiftEffect
import com.example.ui.components.UserAvatarCircle
import com.example.ui.theme.ClubAmberGold
import com.example.ui.theme.ClubCyanGlow
import com.example.ui.theme.ClubGoldBright
import com.example.ui.theme.OutfitFontFamily
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

private data class DustMoteSeed(
    val xNorm: Float,
    val yNorm: Float,
    val speed: Float,
    val drift: Float,
    val size: Float,
    val depth: Float, // 0.4 background .. 1.4 foreground
    val phase: Float
)

private data class TakeoverVisualSpec(
    @param:DrawableRes val primaryDrawableRes: Int,
    @param:DrawableRes val secondaryDrawableRes: Int?,
    val primaryGlow: Color,
    val secondaryGlow: Color,
    val crownLabel: String,
    val modelTag: String
)

private fun resolveTakeoverSpec(effect: QueuedTieredGiftEffect): TakeoverVisualSpec {
    return when {
        effect.gift.id.contains("lion") || effect.gift.id.contains("throne") -> TakeoverVisualSpec(
            primaryDrawableRes = R.drawable.img_gift_lion_throne_1797699692955,
            secondaryDrawableRes = null,
            primaryGlow = Color(0xFFFFB300),
            secondaryGlow = Color(0xFFDC2626),
            crownLabel = "👑 SOVEREIGN KING • 500K TAKEOVER",
            modelTag = "LION & THRONE"
        )
        effect.gift.id.contains("universe") || effect.gift.price >= 1_000_000 -> TakeoverVisualSpec(
            primaryDrawableRes = R.drawable.img_gift_royal_prince_1797699692693,
            secondaryDrawableRes = R.drawable.img_gift_imperial_dragon_1797699694399,
            primaryGlow = Color(0xFF38BDF8),
            secondaryGlow = Color(0xFFFFD54F),
            crownLabel = "👑 IMPERIAL PRINCE • 1M TAKEOVER",
            modelTag = "ROYAL UNIVERSE"
        )
        effect.gift.id.contains("dragon") -> TakeoverVisualSpec(
            primaryDrawableRes = R.drawable.img_gift_imperial_dragon_1797699694399,
            secondaryDrawableRes = null,
            primaryGlow = Color(0xFFF59E0B),
            secondaryGlow = Color(0xFF10B981),
            crownLabel = "👑 IMPERIAL DRAGON • TAKEOVER",
            modelTag = "CELESTIAL DRAGON"
        )
        else -> TakeoverVisualSpec(
            primaryDrawableRes = R.drawable.img_gift_royal_prince_1797699692693,
            secondaryDrawableRes = R.drawable.img_gift_lion_throne_1797699692955,
            primaryGlow = ClubGoldBright,
            secondaryGlow = effect.gift.accentColor,
            crownLabel = "👑 ROYAL TAKEOVER • SVIP",
            modelTag = effect.gift.name.uppercase()
        )
    }
}

/**
 * Full-screen cinematic 3D takeover viewport for gifts >= 500,000 diamonds.
 * Drives high-res 3D hero renders with dynamic camera pans, sweeps, zooms, metallic reflections,
 * particle dust, ambient lighting, and floating clickable sender/recipient nameplate badges.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CinematicMegaTakeoverOverlay(
    effect: QueuedTieredGiftEffect,
    queuedCount: Int,
    onSenderProfileClick: () -> Unit,
    onRecipientProfileClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val spec = remember(effect.id) { resolveTakeoverSpec(effect) }
    var progress by remember(effect.id) { mutableFloatStateOf(0f) }
    var elapsedSec by remember(effect.id) { mutableFloatStateOf(0f) }

    val dustSeeds = remember {
        List(44) { i ->
            DustMoteSeed(
                xNorm = ((i * 29 + 11) % 100) / 100f,
                yNorm = ((i * 47 + 7) % 100) / 100f,
                speed = 0.08f + (i % 7) * 0.032f,
                drift = (i % 9) * 0.65f,
                size = 2.0f + (i % 5) * 1.45f,
                depth = 0.45f + (i % 4) * 0.30f,
                phase = (i * 0.17f) % 1f
            )
        }
    }

    LaunchedEffect(effect.id) {
        val durationNs = (effect.durationMs * 1_000_000L).coerceAtLeast(1_000_000_000L)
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

    // Smooth entry/exit envelope synced to 8-second takeover timer
    val fadeEnvelope = when {
        progress < 0.08f -> (progress / 0.08f).coerceIn(0f, 1f)
        progress > 0.87f -> ((1f - progress) / 0.13f).coerceIn(0f, 1f)
        else -> 1f
    }

    // Dynamic cinematic camera choreography: sweep-in -> orbital pan -> dramatic climax zoom -> pullback
    val camZoom = when {
        progress < 0.22f -> {
            val t = (progress / 0.22f).coerceIn(0f, 1f)
            val eased = 1f - (1f - t).pow(3)
            1.38f - 0.32f * eased
        }
        progress < 0.60f -> {
            val t = ((progress - 0.22f) / 0.38f).coerceIn(0f, 1f)
            1.06f + sin(t * PI.toFloat()) * 0.07f
        }
        progress < 0.86f -> {
            val t = ((progress - 0.60f) / 0.26f).coerceIn(0f, 1f)
            val eased = t * t * (3f - 2f * t)
            1.06f + 0.18f * eased
        }
        else -> {
            val t = ((progress - 0.86f) / 0.14f).coerceIn(0f, 1f)
            1.24f - 0.14f * t
        }
    }

    val camPanXNorm = when {
        progress < 0.22f -> {
            val t = (progress / 0.22f).coerceIn(0f, 1f)
            -0.08f * (1f - t).pow(2)
        }
        progress < 0.62f -> {
            val t = ((progress - 0.22f) / 0.40f).coerceIn(0f, 1f)
            sin(t * PI.toFloat() * 2f) * 0.055f
        }
        else -> sin(elapsedSec * 1.1f) * 0.025f
    }

    val camPanYNorm = sin(elapsedSec * 0.95f) * 0.018f - (progress * 0.02f)
    val camRotYDeg = sin(elapsedSec * 0.92f) * 8.5f + if (progress < 0.22f) (1f - progress / 0.22f) * -14f else 0f
    val camRotXDeg = cos(elapsedSec * 0.85f) * 3.8f + if (progress < 0.22f) (1f - progress / 0.22f) * 9f else 0f

    // Cross-dissolve between primary & secondary high-res 3D models on Imperial Universe (1M)
    val secondaryAlpha = if (spec.secondaryDrawableRes != null) {
        ((progress - 0.45f) / 0.16f).coerceIn(0f, 1f)
    } else {
        0f
    }

    val crownTransition = rememberInfiniteTransition(label = "crownShimmer")
    val shimmerShift by crownTransition.animateFloat(
        initialValue = -0.3f,
        targetValue = 1.3f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2100, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmerShift"
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF030109).copy(alpha = 0.88f * fadeEnvelope))
            // Consume background stage taps so the room HUD underneath stays temporarily disabled
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
            .testTag("mega_takeover_viewport")
    ) {
        val density = LocalDensity.current
        val widthPx = with(density) { maxWidth.toPx() }
        val heightPx = with(density) { maxHeight.toPx() }

        // 1. Background Dynamic Ambient Lighting, God-Rays & Perspective Nebula Rings
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawTakeoverBackdropAtmosphere(
                spec = spec,
                progress = progress,
                elapsedSec = elapsedSec,
                fade = fadeEnvelope,
                panOffset = Offset(camPanXNorm * widthPx * 0.5f, camPanYNorm * heightPx * 0.5f)
            )
        }

        // 2. High-Res 3D Hero Model Viewport with Dynamic Camera Pans, Sweeps, Zooms & Metallic Sheen
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = camZoom
                    scaleY = camZoom
                    translationX = camPanXNorm * widthPx
                    translationY = camPanYNorm * heightPx
                    rotationY = camRotYDeg
                    rotationX = camRotXDeg
                    cameraDistance = 14f * density.density
                    alpha = fadeEnvelope
                }
        ) {
            Image(
                painter = painterResource(id = spec.primaryDrawableRes),
                contentDescription = effect.gift.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(1f - secondaryAlpha)
            )

            if (spec.secondaryDrawableRes != null && secondaryAlpha > 0.01f) {
                Image(
                    painter = painterResource(id = spec.secondaryDrawableRes),
                    contentDescription = "Imperial Dragon Showcase",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .alpha(secondaryAlpha)
                )
            }

            // Soft vignette edge blend + sweeping metallic reflection gleam
            Canvas(modifier = Modifier.fillMaxSize()) {
                // Dark radial vignette to keep center hero glowing and top/bottom readable
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color(0x5504020C),
                            Color(0xCC030109)
                        ),
                        center = Offset(size.width * 0.5f, size.height * 0.46f),
                        radius = size.maxDimension * 0.62f
                    )
                )
                drawRect(
                    brush = Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to Color(0x66030109),
                            0.12f to Color.Transparent,
                            0.80f to Color.Transparent,
                            1.0f to Color(0xAA030109)
                        )
                    )
                )

                // Sweeping metallic specular reflection beam across 3D model armor/gold
                val sheenCenter = shimmerShift * size.width
                drawLine(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            spec.primaryGlow.copy(alpha = 0.24f * fadeEnvelope),
                            Color.White.copy(alpha = 0.30f * fadeEnvelope),
                            Color.Transparent
                        ),
                        start = Offset(sheenCenter - 150f, 0f),
                        end = Offset(sheenCenter + 150f, size.height)
                    ),
                    start = Offset(sheenCenter - 180f, 0f),
                    end = Offset(sheenCenter + 180f, size.height),
                    strokeWidth = 180f
                )
            }
        }

        // 3. Foreground Particle Dust, Meteor Streaks & Climax Shockwave Rings
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawTakeoverForegroundParticles(
                spec = spec,
                progress = progress,
                elapsedSec = elapsedSec,
                fade = fadeEnvelope,
                dustSeeds = dustSeeds,
                parallaxX = camPanXNorm * widthPx
            )
        }

        // 4. Ultra-Slim Single-Line Mega-Gift Ribbon (34dp max height, pinned cleanly at top edge)
        val frameBorder = Brush.horizontalGradient(
            listOf(spec.primaryGlow, Color.White, ClubGoldBright, spec.secondaryGlow, spec.primaryGlow)
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(top = 6.dp, start = 10.dp, end = 10.dp)
                .height(34.dp)
                .shadow(10.dp, RoundedCornerShape(99.dp), ambientColor = spec.primaryGlow, spotColor = spec.primaryGlow)
                .clip(RoundedCornerShape(99.dp))
                .background(
                    Brush.horizontalGradient(
                        listOf(Color(0xE60D0D12), Color(0xE61F150B), Color(0xE60D0D12))
                    )
                )
                .border(1.dp, frameBorder, RoundedCornerShape(99.dp))
                .padding(horizontal = 10.dp)
                .alpha(fadeEnvelope)
                .testTag("takeover_nameplate_banner")
        ) {
            if (effect.senderProfile?.avatar != null) {
                UserAvatarCircle(avatar = effect.senderProfile.avatar, size = 18.dp, borderWidth = 0.8.dp)
            } else {
                Text(text = "👑", fontSize = 11.sp)
            }
            Text(
                text = effect.senderName,
                color = ClubGoldBright,
                fontFamily = OutfitFontFamily,
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f, fill = false)
                    .clickable(onClick = onSenderProfileClick)
                    .testTag("takeover_sender_profile_btn")
            )
            Text(
                text = "sent",
                color = Color(0xFFCBD5E1),
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1
            )
            Text(
                text = "${effect.gift.emoji} ${effect.gift.name}${if (effect.quantity > 1) " ×${effect.quantity}" else ""}",
                color = Color.White,
                fontFamily = OutfitFontFamily,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1.2f, fill = false)
            )
            Text(
                text = "to",
                color = Color(0xFFCBD5E1),
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1
            )
            Text(
                text = effect.recipientName,
                color = ClubCyanGlow,
                fontFamily = OutfitFontFamily,
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f, fill = false)
                    .clickable(onClick = onRecipientProfileClick)
                    .testTag("takeover_recipient_profile_btn")
            )
            if (effect.comboCount >= 2) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(99.dp))
                        .background(Brush.horizontalGradient(listOf(Color(0xFFFF512F), ClubGoldBright)))
                        .padding(horizontal = 5.dp, vertical = 1.dp)
                        .testTag("tiered_gift_combo_badge")
                ) {
                    Text(
                        text = "x${effect.comboCount}",
                        color = Color(0xFF1A1002),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }
            if (queuedCount > 0) {
                Text(
                    text = "+$queuedCount",
                    color = ClubGoldBright,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }

        // 5. Bottom Model Showcase Label & 8-Second Takeover Progress Bar
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(bottom = 26.dp, start = 28.dp, end = 28.dp)
                .alpha(fadeEnvelope)
        ) {
            Text(
                text = if (secondaryAlpha > 0.5f) "IMPERIAL DRAGON • CELESTIAL SHOWCASE" else "${spec.modelTag} • LIVE ROOM TAKEOVER",
                color = ClubGoldBright,
                fontFamily = OutfitFontFamily,
                fontSize = 11.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.8.sp
            )
            Spacer(modifier = Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.76f)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.2f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth((1f - progress).coerceIn(0f, 1f))
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.horizontalGradient(listOf(spec.primaryGlow, Color.White, ClubGoldBright))
                        )
                )
            }
        }
    }
}

@Composable
private fun ClickableTakeoverNameBadge(
    name: String,
    badgeAccent: Color,
    prefixEmoji: String,
    avatar: AvatarVisual? = null,
    tag: String,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(16.dp))
            .background(badgeAccent.copy(alpha = 0.18f))
            .border(1.25.dp, badgeAccent.copy(alpha = 0.85f), RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag(tag)
            .padding(horizontal = 9.dp, vertical = 4.dp)
    ) {
        if (avatar != null) {
            UserAvatarCircle(avatar = avatar, size = 20.dp, borderWidth = 1.dp)
            Spacer(modifier = Modifier.width(5.dp))
        } else {
            Text(text = prefixEmoji, fontSize = 12.sp)
            Spacer(modifier = Modifier.width(4.dp))
        }
        Text(
            text = name,
            color = Color.White,
            fontFamily = OutfitFontFamily,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun DrawScope.drawTakeoverBackdropAtmosphere(
    spec: TakeoverVisualSpec,
    progress: Float,
    elapsedSec: Float,
    fade: Float,
    panOffset: Offset
) {
    val center = Offset(size.width * 0.5f + panOffset.x, size.height * 0.45f + panOffset.y)
    val pulse = 0.85f + 0.15f * sin(elapsedSec * 3.1f)

    // Dynamic ambient radial halo lighting
    drawCircle(
        brush = Brush.radialGradient(
            listOf(
                spec.primaryGlow.copy(alpha = 0.34f * fade * pulse),
                spec.secondaryGlow.copy(alpha = 0.18f * fade),
                Color.Transparent
            ),
            center = center,
            radius = size.maxDimension * 0.65f
        ),
        radius = size.maxDimension * 0.65f,
        center = center
    )

    // Rotating volumetric golden god-rays behind hero model
    for (r in 0 until 6) {
        val deg = elapsedSec * (9f + r * 2f) + r * 60f
        rotate(degrees = deg, pivot = center) {
            drawRect(
                brush = Brush.verticalGradient(
                    listOf(Color.Transparent, spec.primaryGlow.copy(alpha = 0.08f * fade), Color.Transparent),
                    startY = center.y - size.height * 0.55f,
                    endY = center.y + size.height * 0.55f
                ),
                topLeft = Offset(center.x - 42f, center.y - size.height * 0.55f),
                size = Size(84f, size.height * 1.1f)
            )
        }
    }

    // Orbiting tilted metallic galaxy rings
    val expand = 0.55f + (progress / 0.25f).coerceIn(0f, 1f) * 0.45f
    for (ring in 0 until 3) {
        val rx = (size.minDimension * (0.34f + ring * 0.13f)) * expand
        val ry = rx * 0.28f
        val tilt = -18f + ring * 22f + elapsedSec * (11f - ring * 3.5f)
        rotate(degrees = tilt, pivot = center) {
            drawOval(
                brush = Brush.sweepGradient(
                    listOf(spec.primaryGlow, Color.White, spec.secondaryGlow, ClubAmberGold, spec.primaryGlow),
                    center = center
                ),
                topLeft = Offset(center.x - rx, center.y - ry),
                size = Size(rx * 2f, ry * 2f),
                alpha = (0.68f - ring * 0.16f) * fade,
                style = Stroke(width = 3.6f - ring * 0.6f)
            )
        }
    }
}

private fun DrawScope.drawTakeoverForegroundParticles(
    spec: TakeoverVisualSpec,
    progress: Float,
    elapsedSec: Float,
    fade: Float,
    dustSeeds: List<DustMoteSeed>,
    parallaxX: Float
) {
    val center = Offset(size.width * 0.5f, size.height * 0.46f)

    // Shockwave burst synced with reveal (t=0..0.18) and climax (t=0.58..0.82)
    listOf(0.0f to 0.20f, 0.56f to 0.78f).forEach { (start, end) ->
        if (progress in start..end) {
            val local = ((progress - start) / (end - start)).coerceIn(0f, 1f)
            val radius = size.minDimension * (0.12f + local * 0.78f)
            val alpha = (1f - local) * 0.72f * fade
            drawCircle(
                color = spec.primaryGlow.copy(alpha = alpha),
                radius = radius,
                center = center,
                style = Stroke(width = (8f * (1f - local * 0.7f)).coerceAtLeast(1.5f))
            )
        }
    }

    // Floating metallic golden dust motes with depth parallax
    dustSeeds.forEachIndexed { idx, seed ->
        val y = (1f - ((seed.yNorm + elapsedSec * seed.speed) % 1f)) * size.height
        val x = (seed.xNorm * size.width) +
            sin(elapsedSec * 1.8f + seed.drift) * 20f * seed.depth -
            parallaxX * (0.3f * seed.depth)
        val twinkle = 0.45f + 0.55f * sin(elapsedSec * 4.2f + seed.phase * 12f)
        val color = when {
            idx % 5 == 0 -> Color.White
            idx % 3 == 0 -> spec.secondaryGlow
            else -> spec.primaryGlow
        }
        drawCircle(
            color = color.copy(alpha = twinkle * 0.85f * fade),
            radius = seed.size * seed.depth,
            center = Offset(x, y)
        )
    }

    // Dramatic diagonal golden meteor streaks
    dustSeeds.take(12).forEachIndexed { idx, seed ->
        val t = (seed.phase + elapsedSec * (0.58f + (idx % 3) * 0.14f)) % 1f
        val startX = (seed.xNorm * 1.3f) * size.width
        val curX = startX - t * (size.width * 0.42f)
        val curY = t * (size.height * 1.08f) - 40f
        drawLine(
            brush = Brush.linearGradient(
                listOf(Color.Transparent, spec.primaryGlow.copy(alpha = 0.90f * fade)),
                start = Offset(curX + 52f, curY - 68f),
                end = Offset(curX, curY)
            ),
            start = Offset(curX + 52f, curY - 68f),
            end = Offset(curX, curY),
            strokeWidth = if (idx % 3 == 0) 4.2f else 2.5f,
            cap = StrokeCap.Round
        )
        drawCircle(
            color = Color(0xFFFFFBEB).copy(alpha = 0.92f * fade),
            radius = if (idx % 3 == 0) 3.8f else 2.3f,
            center = Offset(curX, curY)
        )
    }
}
