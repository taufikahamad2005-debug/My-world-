package com.example.ui.stage

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Chair
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.data.Active3DGiftEffect
import com.example.data.DEFAULT_ROOM_BACKGROUND_THEME_ID
import com.example.data.GiftAnimationType
import com.example.data.RoomBackgroundThemeSpec
import com.example.data.StageLightingTheme
import com.example.data.VoiceSeat
import com.example.data.PkBattleMode
import com.example.data.PkBattleRecord
import com.example.data.PkTeam
import com.example.data.pkTeamForSeatNumber
import com.example.data.nobilityRankForIndex
import com.example.data.resolveEffectiveFrameId
import com.example.data.roomBackgroundThemeById
import com.example.data.svipTierForLevel
import com.example.ui.components.FamilyTagBadge
import com.example.ui.components.NobilityCrestBadge
import com.example.ui.components.SecondaryResellerNamePlate
import com.example.ui.components.SvipAvatarFrame
import com.example.ui.components.SvipProtectionShield
import com.example.ui.components.SvipVoiceWaveRing
import com.example.ui.components.UserAvatarCircle
import com.example.ui.components.VipEquippedAvatarFrame
import com.example.ui.components.drawRoomLuxuryBackdrop
import com.example.ui.theme.ClubAmberGold
import com.example.ui.theme.ClubCyanGlow
import com.example.ui.theme.ClubGoldBright
import com.example.ui.theme.ClubGreenOnline
import com.example.ui.theme.ClubRosePink
import com.example.ui.theme.ClubVioletGlow
import com.example.ui.theme.OutfitFontFamily
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

private const val GRID_COLUMNS = 4
private const val GRID_ROWS = 3
private const val TOTAL_SEATS = GRID_COLUMNS * GRID_ROWS // 12 fixed seats

private data class AmbientParticle(
    val xNorm: Float,
    val yNorm: Float,
    val speed: Float,
    val phase: Float,
    val radius: Float
)

/**
 * Deterministic fixed 2D screen coordinates for the centered 4-column x 3-row (12-seat) mic grid.
 * Ignores camera yaw/pitch completely so gifts always target the exact locked seat position.
 */
internal fun projectStageSeatOffset(
    targetSeatIndex: Int,
    @Suppress("UNUSED_PARAMETER") yaw: Float,
    @Suppress("UNUSED_PARAMETER") pitch: Float,
    width: Float,
    height: Float
): Offset {
    val gridWidth = min(width - 32f, width * 0.94f).coerceAtLeast(180f)
    val startX = (width - gridWidth) * 0.5f
    val gridCenterY = height * 0.455f
    val rowSpacing = (height * 0.132f).coerceIn(72f, 118f)

    if (targetSeatIndex !in 0 until TOTAL_SEATS) {
        return Offset(width * 0.5f, gridCenterY)
    }

    val row = targetSeatIndex / GRID_COLUMNS
    val col = targetSeatIndex % GRID_COLUMNS
    val cellWidth = gridWidth / GRID_COLUMNS
    val x = startX + cellWidth * (col + 0.5f)
    val y = gridCenterY + (row - 1f) * rowSpacing
    return Offset(x, y)
}

/**
 * Locked, completely stationary 12-seat (4x3) Voice Room Stage.
 *
 * Layer architecture:
 * - zIndex(0f): Non-interactive ambient dark-gold glow, light beams, and floating particles.
 * - zIndex(10f): Fixed, centered 2D HUD container with 4 columns x 3 rows (12 seats).
 *   No camera orbit, no perspective rotation, no parallax tilt, no gyroscope, no drag panning.
 * - zIndex(20f): Non-interactive flying gift FX Canvas targeting exact fixed seat positions.
 */
@Composable
fun Interactive3DVoiceStage(
    seats: List<VoiceSeat>,
    theme: StageLightingTheme,
    activeGiftEffects: List<Active3DGiftEffect>,
    seatRmsLevels: Map<Int, Float>,
    hostMutedSeats: Set<Int>,
    @Suppress("UNUSED_PARAMETER") cameraResetTick: Int,
    onCameraOrbitChanged: (yaw: Float, pitch: Float) -> Unit,
    onSeatTap: (VoiceSeat) -> Unit,
    modifier: Modifier = Modifier,
    backgroundThemeId: String = DEFAULT_ROOM_BACKGROUND_THEME_ID,
    activePkBattle: PkBattleRecord? = null
) {
    val luxuryBackdrop = remember(backgroundThemeId) { roomBackgroundThemeById(backgroundThemeId) }
    var animTimeSec by remember { mutableFloatStateOf(0f) }
    var frameClockMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    val particles = remember {
        List(38) { idx ->
            AmbientParticle(
                xNorm = ((idx * 37) % 100) / 100f,
                yNorm = ((idx * 53) % 100) / 100f,
                speed = 0.018f + (idx % 5) * 0.009f,
                phase = idx * 0.81f,
                radius = 1.6f + (idx % 4) * 0.9f
            )
        }
    }

    // Lock spatial audio listener orientation permanently straight-ahead (zero orbit/tilt).
    LaunchedEffect(Unit) {
        onCameraOrbitChanged(0f, 0f)
    }

    // Ambient background glow & gift animation loop ONLY (never moves or rotates any seat).
    LaunchedEffect(Unit) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { nanos ->
                val dt = if (lastNanos == 0L) 0.016f else ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                lastNanos = nanos
                animTimeSec += dt
                frameClockMs = System.currentTimeMillis()
            }
        }
    }

    // Ensure exactly 12 seat slots (1..12) always occupy their fixed 4x3 coordinates.
    val fixedSeats = remember(seats) {
        val byNumber = seats.associateBy { it.seatNumber }
        (1..TOTAL_SEATS).map { num ->
            byNumber[num] ?: VoiceSeat(
                seatNumber = num,
                occupant = null,
                isHost = num == 1,
                isLocked = false,
                isSpeaking = false,
                isMuted = false,
                isTop2 = num == 2,
                haloGold = num % 2 == 1 || num == 2
            )
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val availableHeightDp = maxHeight
        val availableWidthDp = maxWidth

        // Adaptive fixed cell sizing so 4x3 fits cleanly on every phone/tablet without shifting.
        val isCompactHeight = availableHeightDp < 700.dp
        val avatarSizeDp: Dp = when {
            availableWidthDp < 360.dp || isCompactHeight -> 46.dp
            availableWidthDp >= 520.dp -> 58.dp
            else -> 52.dp
        }
        val rowSpacingDp: Dp = if (isCompactHeight) 10.dp else 16.dp
        val topClearanceDp: Dp = if (isCompactHeight) 140.dp else 156.dp
        val bottomClearanceDp: Dp = if (isCompactHeight) 198.dp else 218.dp

        // LAYER 0 (z-index: 0): Non-interactive luxury dark-mode room backdrop & particle Canvas
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .zIndex(0f)
        ) {
            drawRoomLuxuryBackdrop(themeSpec = luxuryBackdrop, timeSec = animTimeSec)
            drawAmbientFloatingParticles(
                particles = particles,
                theme = theme,
                timeSec = animTimeSec,
                particleTint = luxuryBackdrop.particleColor
            )
        }

        // LAYER 1 (z-index: 10): Fixed, centered 2D HUD 4-column x 3-row (12-seat) microphone grid
        Box(
            modifier = Modifier
                .fillMaxSize()
                .zIndex(10f)
                .padding(top = topClearanceDp, bottom = bottomClearanceDp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
                    .padding(horizontal = 12.dp),
                verticalArrangement = Arrangement.spacedBy(rowSpacingDp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                for (rowIndex in 0 until GRID_ROWS) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        for (colIndex in 0 until GRID_COLUMNS) {
                            val seatIndex = rowIndex * GRID_COLUMNS + colIndex
                            val seat = fixedSeats[seatIndex]
                            val rms = if (seat.seatNumber in hostMutedSeats || seat.isMuted) {
                                0f
                            } else {
                                (seatRmsLevels[seat.seatNumber] ?: 0f)
                            }
                            val isEffectivelyMuted = seat.isMuted || (seat.seatNumber in hostMutedSeats)
                            val seatPkTeam = if (
                                activePkBattle != null &&
                                activePkBattle.isActive(frameClockMs) &&
                                activePkBattle.modeEnum == PkBattleMode.INTRA_ROOM
                            ) {
                                pkTeamForSeatNumber(seat.seatNumber)
                            } else null

                            FixedMicSeatCell(
                                seat = seat,
                                theme = theme,
                                rmsLevel = rms,
                                isEffectivelyMuted = isEffectivelyMuted,
                                avatarSize = avatarSizeDp,
                                animTimeSec = animTimeSec,
                                pkTeam = seatPkTeam,
                                onClick = { onSeatTap(seat) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // LAYER 2 (z-index: 20): Non-interactive flying gift FX Canvas over fixed seat coordinates
        if (activeGiftEffects.isNotEmpty()) {
            val widthPx = with(density) { maxWidth.toPx() }
            val heightPx = with(density) { maxHeight.toPx() }
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(20f)
            ) {
                activeGiftEffects.forEach { effect ->
                    drawFixedGridGiftEffect(
                        effect = effect,
                        nowMs = frameClockMs,
                        widthPx = widthPx,
                        heightPx = heightPx,
                        theme = theme
                    )
                }
            }
        }
    }
}

@Composable
private fun FixedMicSeatCell(
    seat: VoiceSeat,
    theme: StageLightingTheme,
    rmsLevel: Float,
    isEffectivelyMuted: Boolean,
    avatarSize: Dp,
    animTimeSec: Float,
    pkTeam: PkTeam? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val seatSvipLevel = seat.occupant?.svipLevel ?: 0
    val seatNobilityRank = seat.occupant?.nobilityRank ?: 0
    val seatSvipTier = svipTierForLevel(seatSvipLevel)
    val seatNobilityTier = nobilityRankForIndex(seatNobilityRank)
    val isSpeakingActive = seat.occupant != null && !isEffectivelyMuted && (rmsLevel > 0.03f || seat.isSpeaking)
    val waveEnergy = if (rmsLevel > 0.03f) rmsLevel.coerceIn(0.28f, 1.0f) else if (isSpeakingActive) 0.54f else 0f
    val ringColor = when {
        seatSvipTier != null -> seatSvipTier.glowColor
        pkTeam == PkTeam.CRIMSON -> Color(0xFFEF4444)
        pkTeam == PkTeam.GOLD -> Color(0xFFF5C451)
        seatNobilityTier != null -> seatNobilityTier.glowColor
        seat.isHost -> ClubGreenOnline
        seat.occupant != null && seat.haloGold -> Color(0xFFF5C451)
        seat.occupant != null -> ClubVioletGlow
        seat.isLocked -> Color(0xFFF5C451)
        else -> Color(0x55F5C451)
    }
    val secondaryNeonColor = when {
        seatSvipTier != null -> seatSvipTier.gradientMid
        seatNobilityTier != null -> seatNobilityTier.secondaryColor
        seat.isHost -> Color(0xFF4ADE80)
        else -> ClubCyanGlow
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("stage_seat_${seat.seatNumber}")
            .padding(vertical = 2.dp, horizontal = 2.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(avatarSize + 14.dp)
        ) {
            // Stationary soft pedestal glow & RMS voice wave rings (strictly in-place, no drift)
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width * 0.5f, size.height * 0.5f)
                val baseRadius = size.minDimension * 0.42f

                // Subtle stationary dark-gold pedestal base glow
                val glowAlpha = if (seat.occupant != null) {
                    (0.24f + waveEnergy * 0.48f).coerceAtMost(0.82f)
                } else {
                    0.12f
                }
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(ringColor.copy(alpha = glowAlpha), Color.Transparent),
                        center = center,
                        radius = baseRadius * 1.28f
                    ),
                    radius = baseRadius * 1.28f,
                    center = center
                )

                // Stationary circular seat aura outline for empty seats
                if (seat.occupant == null) {
                    drawCircle(
                        color = ringColor.copy(alpha = if (seat.isLocked) 0.42f else 0.25f),
                        radius = baseRadius * 0.96f,
                        center = center,
                        style = Stroke(width = 1.4f)
                    )
                }

                // Concentric glowing Golden & Neon sound-wave rings pulsing outward (fixed in place)
                if (isSpeakingActive && seatSvipLevel == 0) {
                    val goldWave = Color(0xFFF5C451)
                    for (wave in 0..2) {
                        val prog = (animTimeSec * (1.08f + waveEnergy * 0.65f) + wave / 3f) % 1f
                        val r = baseRadius * (0.94f + prog * (0.44f + waveEnergy * 0.22f))
                        val alpha = ((1f - prog) * (0.50f + waveEnergy * 0.45f)).coerceIn(0f, 0.96f)
                        val waveColor = when (wave) {
                            0 -> goldWave
                            1 -> ringColor
                            else -> secondaryNeonColor
                        }
                        drawCircle(
                            color = waveColor.copy(alpha = alpha),
                            radius = r,
                            center = center,
                            style = Stroke(width = ((2.6f - prog * 1.1f) + waveEnergy * 2.2f).coerceAtLeast(1.1f))
                        )
                    }
                }
            }

            when {
                seat.occupant != null -> {
                    if (isSpeakingActive && seatSvipLevel > 0) {
                        SvipVoiceWaveRing(
                            svipLevel = seatSvipLevel,
                            rmsLevel = waveEnergy,
                            size = avatarSize
                        )
                    }

                    val equippedFrameId = resolveEffectiveFrameId(
                        seat.occupant.equippedFrame,
                        seat.occupant.isOfficialReseller
                    )
                    if (equippedFrameId.isNotBlank()) {
                        VipEquippedAvatarFrame(
                            avatar = seat.occupant.avatar,
                            equippedFrameId = equippedFrameId,
                            svipLevel = seatSvipLevel,
                            size = avatarSize
                        )
                    } else if (seatSvipLevel > 0) {
                        SvipAvatarFrame(
                            avatar = seat.occupant.avatar,
                            svipLevel = seatSvipLevel,
                            size = avatarSize
                        )
                    } else {
                        UserAvatarCircle(
                            avatar = seat.occupant.avatar.copy(ringColor = ringColor),
                            size = avatarSize,
                            borderWidth = when {
                                isSpeakingActive -> 2.6.dp
                                else -> 1.8.dp
                            }
                        )
                    }
                }

                seat.isLocked -> {
                    Box(
                        modifier = Modifier
                            .size(avatarSize * 0.88f)
                            .shadow(8.dp, CircleShape, ambientColor = Color(0xFFF5C451))
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    listOf(Color(0xFF2B210B), Color(0xFF0D0D12))
                                )
                            )
                            .border(
                                width = 1.8.dp,
                                brush = Brush.linearGradient(
                                    listOf(Color(0xFFFFE082), Color(0xFFF5C451), Color(0xFFB45309))
                                ),
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = "Locked Seat ${seat.seatNumber}",
                            tint = Color(0xFFF5C451),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                else -> {
                    Box(
                        modifier = Modifier
                            .size(avatarSize * 0.88f)
                            .clip(CircleShape)
                            .background(Color(0xB80E1220))
                            .border(1.2.dp, Color(0x55F5C451), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Chair,
                            contentDescription = "Open Seat ${seat.seatNumber}",
                            tint = Color(0xFFE5E7EB).copy(alpha = 0.86f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(3.dp))

        // Crisp stationary nickname / seat label pill
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xC20A0D16))
                .border(
                    width = 0.6.dp,
                    color = if (seat.isHost) ClubGreenOnline.copy(alpha = 0.55f) else Color(0x2EF5C451),
                    shape = RoundedCornerShape(8.dp)
                )
                .padding(horizontal = 6.dp, vertical = 2.dp)
        ) {
            Text(
                text = seat.occupant?.name
                    ?: if (seat.isLocked) "Locked ${seat.seatNumber}" else "Seat ${seat.seatNumber}",
                color = if (seat.occupant != null) Color.White else Color(0xFFD1D5DB),
                fontSize = 10.sp,
                fontWeight = if (seat.occupant != null) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (seat.occupant?.isOfficialReseller == true) {
            Spacer(modifier = Modifier.height(1.5.dp))
            SecondaryResellerNamePlate(tiny = true)
        }
    }
}

/**
 * Layer 0 ambient dark-gold backdrop. Strictly non-interactive and independent of the 12-seat grid.
 */
private fun DrawScope.drawAmbientDarkGoldBackdrop(
    theme: StageLightingTheme,
    timeSec: Float
) {
    // Rich dark-obsidian & theme vertical backdrop
    drawRect(
        brush = Brush.verticalGradient(
            colorStops = arrayOf(
                0.0f to theme.skyTop,
                0.32f to theme.skyMid,
                0.56f to theme.skyHorizon,
                0.78f to Color(0xFF0D0D14),
                1.0f to Color(0xFF07070C)
            )
        )
    )

    // Centered stationary ambient dark-gold glow orb behind the 4x3 seat grid
    val centerX = size.width * 0.5f
    val centerY = size.height * 0.44f
    val breathe = 0.94f + 0.06f * sin(timeSec * 0.9f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                theme.rimAccent.copy(alpha = 0.28f),
                Color(0xFFF5C451).copy(alpha = 0.10f),
                theme.secondaryRim.copy(alpha = 0.08f),
                Color.Transparent
            ),
            center = Offset(centerX, centerY),
            radius = size.width * 0.62f * breathe
        ),
        radius = size.width * 0.62f * breathe,
        center = Offset(centerX, centerY)
    )

    // Gentle non-interactive ambient volumetric spotlight cones
    for (i in -1..1) {
        val beamSweep = sin(timeSec * 0.55f + i * 1.4f) * 28f
        val topX = size.width * (0.5f + i * 0.30f)
        val path = Path().apply {
            moveTo(topX - 16f, 0f)
            lineTo(topX + 16f, 0f)
            lineTo(topX + 100f + beamSweep, size.height * 0.62f)
            lineTo(topX - 100f + beamSweep, size.height * 0.62f)
            close()
        }
        drawPath(
            path = path,
            brush = Brush.verticalGradient(
                colors = listOf(
                    theme.rimAccent.copy(alpha = 0.13f),
                    theme.secondaryRim.copy(alpha = 0.04f),
                    Color.Transparent
                ),
                startY = 0f,
                endY = size.height * 0.62f
            )
        )
    }

    // Subtle stationary framing ellipses behind the locked 4x3 seat panel
    val ovalW = size.width * 0.96f
    val ovalH = size.height * 0.40f
    drawOval(
        color = Color(0xFFF5C451).copy(alpha = 0.08f),
        topLeft = Offset(centerX - ovalW * 0.5f, centerY - ovalH * 0.5f),
        size = Size(ovalW, ovalH),
        style = Stroke(width = 1.4f)
    )
    drawOval(
        color = theme.floorGlow.copy(alpha = 0.06f),
        topLeft = Offset(centerX - ovalW * 0.36f, centerY - ovalH * 0.36f),
        size = Size(ovalW * 0.72f, ovalH * 0.72f),
        style = Stroke(width = 1.1f)
    )
}

private fun DrawScope.drawAmbientFloatingParticles(
    particles: List<AmbientParticle>,
    theme: StageLightingTheme,
    timeSec: Float,
    particleTint: Color = theme.particleColor
) {
    particles.forEach { p ->
        val yProgress = ((p.yNorm - timeSec * p.speed) % 1f + 1f) % 1f
        val xPos = size.width * p.xNorm + sin(timeSec * 0.7f + p.phase) * 14f
        val yPos = size.height * (0.08f + yProgress * 0.76f)
        val twinkle = (0.28f + 0.72f * abs(sin(timeSec * 1.7f + p.phase))).coerceIn(0.12f, 0.92f)
        drawCircle(
            color = particleTint.copy(alpha = twinkle * 0.52f),
            radius = p.radius,
            center = Offset(xPos, yPos)
        )
    }
}

private fun DrawScope.drawFixedGridGiftEffect(
    effect: Active3DGiftEffect,
    nowMs: Long,
    widthPx: Float,
    heightPx: Float,
    theme: StageLightingTheme
) {
    val elapsed = (nowMs - effect.startTimeMs).coerceAtLeast(0L)
    val progress = (elapsed.toFloat() / effect.durationMs.toFloat()).coerceIn(0f, 1f)
    if (progress >= 1f) return

    val targetPos = projectStageSeatOffset(effect.targetSeatIndex, 0f, 0f, widthPx, heightPx)
    val startPos = Offset(widthPx * 0.5f, heightPx * 0.88f)

    val flightT = (progress / 0.56f).coerceIn(0f, 1f)
    val easeOut = 1f - (1f - flightT).pow(3)
    val arcLift = sin(flightT * PI.toFloat()) * 110f

    val cx = startPos.x + (targetPos.x - startPos.x) * easeOut
    val cy = startPos.y + (targetPos.y - startPos.y) * easeOut - arcLift
    val burstT = ((progress - 0.50f) / 0.50f).coerceIn(0f, 1f)
    val fadeOut = if (progress > 0.80f) (1f - (progress - 0.80f) / 0.20f) else 1f

    // Glowing parabolic trail
    if (flightT < 0.95f) {
        for (i in 1..6) {
            val trailT = (flightT - i * 0.055f).coerceAtLeast(0f)
            val te = 1f - (1f - trailT).pow(3)
            val tl = sin(trailT * PI.toFloat()) * 110f
            val tx = startPos.x + (targetPos.x - startPos.x) * te
            val ty = startPos.y + (targetPos.y - startPos.y) * te - tl
            drawCircle(
                color = effect.gift.accentColor.copy(alpha = (0.52f - i * 0.08f).coerceAtLeast(0f)),
                radius = (10f - i * 1.2f).coerceAtLeast(2f),
                center = Offset(tx, ty)
            )
        }
    }

    val spin = progress * 14f
    val objSize = 34f * (1f + sin(burstT * PI.toFloat()) * 0.35f)

    when (effect.gift.animationType) {
        GiftAnimationType.HEART_SPIN -> {
            val widthSquash = abs(cos(spin)).coerceAtLeast(0.28f)
            val heartPath = Path().apply {
                moveTo(cx, cy + objSize * 0.72f)
                cubicTo(
                    cx - objSize * 1.15f * widthSquash, cy + objSize * 0.12f,
                    cx - objSize * 0.85f * widthSquash, cy - objSize * 0.82f,
                    cx, cy - objSize * 0.28f
                )
                cubicTo(
                    cx + objSize * 0.85f * widthSquash, cy - objSize * 0.82f,
                    cx + objSize * 1.15f * widthSquash, cy + objSize * 0.12f,
                    cx, cy + objSize * 0.72f
                )
                close()
            }
            drawPath(
                path = heartPath,
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFFB3D9), ClubRosePink, Color(0xFF9D174D)),
                    center = Offset(cx - objSize * 0.2f * widthSquash, cy - objSize * 0.2f),
                    radius = objSize * 1.1f
                ),
                alpha = fadeOut
            )
            drawPath(
                path = heartPath,
                color = Color.White.copy(alpha = 0.7f * fadeOut),
                style = Stroke(width = 2f)
            )
        }

        GiftAnimationType.SOCCER_BOUNCE -> {
            val bounceY = abs(sin(progress * 10f)) * 22f * (1f - burstT)
            val by = cy - bounceY
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White, Color(0xFFE5E7EB), Color(0xFF6B7280)),
                    center = Offset(cx - objSize * 0.25f, by - objSize * 0.25f),
                    radius = objSize * 0.9f
                ),
                radius = objSize * 0.62f,
                center = Offset(cx, by),
                alpha = fadeOut
            )
            for (k in 0..4) {
                val a = spin + k * (2f * PI.toFloat() / 5f)
                drawCircle(
                    color = Color(0xFF111827).copy(alpha = 0.9f * fadeOut),
                    radius = objSize * 0.15f,
                    center = Offset(cx + cos(a) * objSize * 0.32f, by + sin(a) * objSize * 0.32f)
                )
            }
        }

        GiftAnimationType.GOLDEN_TREE -> {
            val baseX = targetPos.x
            val baseY = targetPos.y + 12f
            val trunkH = 66f * easeOut
            drawLine(
                brush = Brush.verticalGradient(listOf(ClubGoldBright, Color(0xFFB45309))),
                start = Offset(baseX, baseY),
                end = Offset(baseX, baseY - trunkH),
                strokeWidth = 8f * easeOut,
                alpha = fadeOut
            )
            val crownOffsets = listOf(
                Offset(0f, -trunkH - 10f),
                Offset(-22f * easeOut, -trunkH + 4f),
                Offset(22f * easeOut, -trunkH + 4f),
                Offset(-12f * easeOut, -trunkH - 20f),
                Offset(12f * easeOut, -trunkH - 20f)
            )
            crownOffsets.forEachIndexed { idx, off ->
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFFFF7CC), ClubGoldBright, ClubAmberGold),
                        center = Offset(baseX + off.x, baseY + off.y),
                        radius = (24f - idx * 2f) * easeOut
                    ),
                    radius = (22f - idx * 2f) * easeOut,
                    center = Offset(baseX + off.x, baseY + off.y),
                    alpha = fadeOut
                )
            }
        }

        GiftAnimationType.DIAMOND_SHOWER -> {
            val w = objSize * 0.7f * (0.45f + 0.55f * abs(cos(spin)))
            val h = objSize * 0.85f
            val diamondPath = Path().apply {
                moveTo(cx, cy - h)
                lineTo(cx + w, cy - h * 0.15f)
                lineTo(cx, cy + h)
                lineTo(cx - w, cy - h * 0.15f)
                close()
            }
            drawPath(
                path = diamondPath,
                brush = Brush.linearGradient(
                    colors = listOf(Color.White, ClubCyanGlow, Color(0xFF2563EB)),
                    start = Offset(cx - w, cy - h),
                    end = Offset(cx + w, cy + h)
                ),
                alpha = fadeOut
            )
            drawLine(
                color = Color.White.copy(alpha = 0.85f * fadeOut),
                start = Offset(cx - w, cy - h * 0.15f),
                end = Offset(cx + w, cy - h * 0.15f),
                strokeWidth = 2f
            )
        }
    }

    if (burstT > 0f) {
        val count = if (effect.quantity >= 10) 24 else 16
        for (i in 0 until count) {
            val angle = (i.toFloat() / count) * (2f * PI.toFloat()) + spin * 0.15f
            val spread = burstT * (78f + (i % 4) * 20f)
            val px = targetPos.x + cos(angle) * spread
            val py = targetPos.y + sin(angle) * spread * 0.75f - burstT * 20f
            val pColor = when {
                i % 3 == 0 -> ClubGoldBright
                i % 3 == 1 -> effect.gift.accentColor
                else -> theme.particleColor
            }
            drawCircle(
                color = pColor.copy(alpha = ((1f - burstT) * 0.92f).coerceIn(0f, 1f)),
                radius = (5f * (1f - burstT * 0.55f)).coerceAtLeast(1.5f),
                center = Offset(px, py)
            )
        }
    }
}
