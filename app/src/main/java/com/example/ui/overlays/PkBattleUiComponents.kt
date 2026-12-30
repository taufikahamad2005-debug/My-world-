package com.example.ui.overlays

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.AvatarVisual
import com.example.data.FAMILY_GLORY_WIN_REWARD
import com.example.data.PkBattleMode
import com.example.data.PkBattleRecord
import com.example.data.PkTeam
import com.example.data.RoomSummary
import com.example.data.RoyalFamilyRecord
import com.example.data.formatFamilyNumber
import com.example.data.formatPkCountdown
import com.example.ui.components.UserAvatarCircle
import com.example.ui.theme.OutfitFontFamily
import kotlinx.coroutines.delay

private val PkObsidian = Color(0xFF0D0D12)
private val PkCrimson = Color(0xFFEF4444)
private val PkCrimsonDeep = Color(0xFF7F1D1D)
private val PkGold = Color(0xFFF5C451)
private val PkGoldBright = Color(0xFFFFE58F)

/**
 * Sleek dark-obsidian & gold modal for Room Host & Super Admin to launch a Live Room PK Battle.
 */
@Composable
fun PkBattleSetupDialog(
    activeRoom: RoomSummary,
    allRooms: List<RoomSummary>,
    myFamily: RoyalFamilyRecord?,
    allFamilies: List<RoyalFamilyRecord>,
    onStartPk: (
        mode: PkBattleMode,
        durationMinutes: Int,
        punishmentText: String,
        opponentFamily: RoyalFamilyRecord?,
        opponentRoomId: String
    ) -> Unit,
    onDismiss: () -> Unit
) {
    var mode by remember { mutableStateOf(PkBattleMode.INTRA_ROOM) }
    var durationMinutes by remember { mutableIntStateOf(5) }
    var punishmentText by remember { mutableStateOf("Sing a song on mic") }
    val opponentFamilies = remember(allFamilies, myFamily?.familyId) {
        allFamilies.filter { it.familyId != myFamily?.familyId }
    }
    var selectedOppFamily by remember(opponentFamilies) { mutableStateOf(opponentFamilies.firstOrNull()) }
    val opponentRooms = remember(allRooms, activeRoom.id) {
        allRooms.filter { it.id != activeRoom.id }
    }
    var selectedOppRoom by remember(opponentRooms) { mutableStateOf(opponentRooms.firstOrNull()) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = true)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = PkObsidian,
            border = BorderStroke(1.3.dp, PkGold.copy(alpha = 0.7f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("pk_setup_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(listOf(Color(0xFF28130D), PkObsidian))
                    )
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("⚔️", fontSize = 20.sp)
                        Column {
                            Text(
                                text = "Start PK Battle",
                                color = PkGoldBright,
                                fontFamily = OutfitFontFamily,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "Crimson vs. Imperial Gold Gifting Clash",
                                color = Color(0xFFB4B4C7),
                                fontSize = 11.sp
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Close", tint = Color.White)
                    }
                }

                Text("PK Mode", color = PkGoldBright, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                PkBattleMode.entries.forEach { m ->
                    val sel = mode == m
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (sel) Color(0xFF2D1B0B) else Color(0xFF151520))
                            .border(1.2.dp, if (sel) PkGold else Color(0xFF2B2B3B), RoundedCornerShape(14.dp))
                            .clickable { mode = m }
                            .padding(12.dp)
                            .testTag("pk_mode_${m.id.lowercase()}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(if (m == PkBattleMode.INTRA_ROOM) "🔥" else "👑", fontSize = 18.sp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = m.label,
                                color = if (sel) PkGoldBright else Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 13.sp
                            )
                            Text(
                                text = m.subtitle,
                                color = Color(0xFF9CA3AF),
                                fontSize = 10.5.sp
                            )
                        }
                    }
                }

                if (mode == PkBattleMode.FAMILY_VS_FAMILY) {
                    Text(
                        text = "Select Opposing Family / Room",
                        color = PkGoldBright,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    if (opponentFamilies.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            opponentFamilies.take(4).forEach { fam ->
                                val sel = selectedOppFamily?.familyId == fam.familyId
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (sel) Color(0xFF2B1E0B) else Color(0xFF151520))
                                        .border(1.dp, if (sel) PkGold else Color(0xFF2B2B3B), RoundedCornerShape(10.dp))
                                        .clickable { selectedOppFamily = fam }
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${fam.crestEnum.emoji} ${fam.name} [${fam.tag}]",
                                        color = if (sel) PkGoldBright else Color.White,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${formatFamilyNumber(fam.gloryPoints)} Glory",
                                        color = Color(0xFF9CA3AF),
                                        fontSize = 10.sp
                                    )
                                }
                            }
                        }
                    } else if (opponentRooms.isNotEmpty()) {
                        Text(
                            text = "No rival family found — pitting against room: ${selectedOppRoom?.title ?: opponentRooms.first().title}",
                            color = Color(0xFFCBD5E1),
                            fontSize = 11.sp
                        )
                    }
                }

                Text("Battle Duration", color = PkGoldBright, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(5, 10, 15).forEach { mins ->
                        val sel = durationMinutes == mins
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (sel) Color(0xFF2E1E0A) else Color(0xFF151520))
                                .border(1.2.dp, if (sel) PkGold else Color(0xFF2B2B3B), RoundedCornerShape(12.dp))
                                .clickable { durationMinutes = mins }
                                .testTag("pk_duration_$mins"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "$mins Min",
                                color = if (sel) PkGoldBright else Color(0xFFCBD5E1),
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 13.sp
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = punishmentText,
                    onValueChange = { if (it.length <= 80) punishmentText = it },
                    label = { Text("Losing Team Punishment", color = Color(0xFF9CA3AF)) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = PkGold,
                        unfocusedBorderColor = Color(0xFF2D2D3D)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pk_punishment_input")
                )

                Button(
                    onClick = {
                        onStartPk(
                            mode,
                            durationMinutes,
                            punishmentText.trim().ifBlank { "Sing a song on mic" },
                            if (mode == PkBattleMode.FAMILY_VS_FAMILY) selectedOppFamily else null,
                            if (mode == PkBattleMode.FAMILY_VS_FAMILY) selectedOppRoom?.id.orEmpty() else ""
                        )
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PkGold,
                        contentColor = PkObsidian
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("pk_launch_btn")
                ) {
                    Icon(Icons.Filled.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Launch PK Clash!",
                        fontFamily = OutfitFontFamily,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}

/**
 * Sleek, non-blocking PK Clash Progress Bar pinned near the top of the Voice Room screen.
 * Shows Crimson vs. Imperial Gold scores, live countdown, 2x Double Points surge in the final 60s,
 * and animated lightning sparks at the center clash point whenever gifts arrive.
 */
@Composable
fun LivePkBattleOverlayBar(
    battle: PkBattleRecord,
    canEndEarly: Boolean,
    onEndEarly: () -> Unit,
    modifier: Modifier = Modifier
) {
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(battle.pkId, battle.endsAtMs) {
        while (true) {
            nowMs = System.currentTimeMillis()
            if (nowMs >= battle.endsAtMs) break
            delay(1000L)
        }
    }

    val remainingSec = battle.remainingSeconds(nowMs)
    val isDouble = battle.isDoublePoints(nowMs)
    val crimsonShare = battle.crimsonShare()
    val sparkActive = (nowMs - battle.lastGiftAtMs) in 0L..1800L

    val infinite = rememberInfiniteTransition(label = "pk_clash_fx")
    val pulse by infinite.animateFloat(
        initialValue = 0.6f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (isDouble) 420 else 900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pk_pulse"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .shadow(10.dp, RoundedCornerShape(14.dp), ambientColor = PkGold, spotColor = PkCrimson)
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xE80D0D12))
            .border(
                width = if (isDouble) 1.5.dp else 1.dp,
                brush = Brush.horizontalGradient(
                    listOf(PkCrimson, if (isDouble) Color.White else PkGold, PkGold)
                ),
                shape = RoundedCornerShape(14.dp)
            )
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .testTag("live_pk_overlay_bar")
    ) {
        // Top row: Team labels + Center Timer / 2x Surge pill + Host End button
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(PkCrimson)
                )
                Text(
                    text = "${battle.crimsonLabel} ${formatFamilyNumber(battle.crimsonScore)}",
                    color = Color(0xFFFCA5A5),
                    fontFamily = OutfitFontFamily,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (isDouble) Color(0xFF7F1D1D) else Color(0xFF1F1A0D))
                    .border(
                        width = 0.9.dp,
                        color = if (isDouble) Color(0xFFFDE047) else PkGold,
                        shape = RoundedCornerShape(999.dp)
                    )
                    .padding(horizontal = 7.dp, vertical = 1.5.dp)
            ) {
                if (isDouble) {
                    Text(
                        text = "2×",
                        color = Color(0xFFFDE047),
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Black
                    )
                }
                Text(
                    text = "⚔️ ${formatPkCountdown(remainingSec)}",
                    color = Color.White,
                    fontFamily = OutfitFontFamily,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.End,
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = "${formatFamilyNumber(battle.goldScore)} ${battle.goldLabel}",
                    color = PkGoldBright,
                    fontFamily = OutfitFontFamily,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.width(4.dp))
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(PkGold)
                )
                if (canEndEarly) {
                    IconButton(
                        onClick = onEndEarly,
                        modifier = Modifier.testTag("pk_end_early_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Stop,
                            contentDescription = "End PK Early",
                            tint = Color(0xFF94A3B8),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        // Crimson vs Gold Progress Clash Bar with animated center lightning sparks
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(14.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(Color(0xFF1F1F2E))
        ) {
            Row(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .weight(crimsonShare.coerceAtLeast(0.08f))
                        .fillMaxHeight()
                        .background(
                            Brush.horizontalGradient(listOf(PkCrimsonDeep, PkCrimson, Color(0xFFF87171)))
                        )
                )
                Box(
                    modifier = Modifier
                        .weight((1f - crimsonShare).coerceAtLeast(0.08f))
                        .fillMaxHeight()
                        .background(
                            Brush.horizontalGradient(listOf(Color(0xFFFDE047), PkGold, Color(0xFFB45309)))
                        )
                )
            }

            // Lightning spark overlay at clash divider
            Canvas(modifier = Modifier.fillMaxSize()) {
                val clashX = size.width * crimsonShare
                val glowR = if (sparkActive || isDouble) 20f * pulse else 12f * pulse
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White.copy(alpha = 0.92f), PkGold.copy(alpha = 0.6f), Color.Transparent),
                        center = Offset(clashX, size.height * 0.5f),
                        radius = glowR
                    ),
                    radius = glowR,
                    center = Offset(clashX, size.height * 0.5f)
                )
                val bolt = Path().apply {
                    moveTo(clashX + 2f, 0f)
                    lineTo(clashX - 4f, size.height * 0.52f)
                    lineTo(clashX + 1f, size.height * 0.52f)
                    lineTo(clashX - 2f, size.height)
                    lineTo(clashX + 5f, size.height * 0.44f)
                    lineTo(clashX, size.height * 0.44f)
                    close()
                }
                drawPath(bolt, color = Color.White.copy(alpha = if (sparkActive) 1f else 0.85f))
                if (sparkActive || isDouble) {
                    drawLine(
                        color = Color(0xFFFEF08A).copy(alpha = pulse),
                        start = Offset(clashX - 14f, size.height * 0.15f),
                        end = Offset(clashX - 5f, size.height * 0.5f),
                        strokeWidth = 2f
                    )
                    drawLine(
                        color = Color(0xFFFCA5A5).copy(alpha = pulse),
                        start = Offset(clashX + 14f, size.height * 0.85f),
                        end = Offset(clashX + 5f, size.height * 0.5f),
                        strokeWidth = 2f
                    )
                }
            }
        }

        // Subtle punishment / double-points footer line
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Punishment: ${battle.punishmentText}",
                color = Color(0xFFD1D5DB),
                fontSize = 9.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (isDouble) {
                Text(
                    text = "FINAL 60s • 2× POINTS!",
                    color = Color(0xFFFDE047),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Black
                )
            }
        }
    }
}

/**
 * Dramatic VICTORY / DEFEAT / DRAW celebration banner when the PK countdown reaches 00:00.
 */
@Composable
fun PkVictoryDefeatBannerOverlay(
    battle: PkBattleRecord,
    onDismiss: () -> Unit
) {
    val winner = PkTeam.fromId(battle.winnerTeam.ifBlank { battle.computedWinnerTeam().id })
    val accentColor = when (winner) {
        PkTeam.CRIMSON -> PkCrimson
        PkTeam.GOLD -> PkGold
        PkTeam.DRAW -> Color(0xFF60A5FA)
    }
    val headline = when (winner) {
        PkTeam.CRIMSON -> "🏆 ${battle.crimsonLabel.uppercase()} VICTORY!"
        PkTeam.GOLD -> "👑 ${battle.goldLabel.uppercase()} VICTORY!"
        PkTeam.DRAW -> "⚔️ EPIC DRAW!"
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = true)
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = PkObsidian,
            border = BorderStroke(2.dp, accentColor),
            modifier = Modifier
                .fillMaxWidth()
                .shadow(22.dp, RoundedCornerShape(26.dp), ambientColor = accentColor, spotColor = accentColor)
                .testTag("pk_victory_banner")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(listOf(accentColor.copy(alpha = 0.28f), PkObsidian))
                    )
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.EmojiEvents,
                    contentDescription = "PK Victory Trophy",
                    tint = accentColor,
                    modifier = Modifier.size(44.dp)
                )
                Text(
                    text = headline,
                    color = Color.White,
                    fontFamily = OutfitFontFamily,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Black,
                    textAlign = TextAlign.Center
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(battle.crimsonLabel, color = Color(0xFFFCA5A5), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Text(
                            formatFamilyNumber(battle.crimsonScore),
                            color = Color.White,
                            fontFamily = OutfitFontFamily,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                    Text("VS", color = PkGold, fontSize = 13.sp, fontWeight = FontWeight.Black, modifier = Modifier.align(Alignment.CenterVertically))
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(battle.goldLabel, color = PkGoldBright, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Text(
                            formatFamilyNumber(battle.goldScore),
                            color = Color.White,
                            fontFamily = OutfitFontFamily,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }

                if (battle.mvpName.isNotBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF1E190C))
                            .border(1.dp, PkGold.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
                            .padding(10.dp)
                    ) {
                        UserAvatarCircle(
                            avatar = AvatarVisual(
                                initials = battle.mvpInitials.ifBlank { battle.mvpName.take(2).uppercase() },
                                gradientStart = Color(battle.mvpAvatarStartHex),
                                gradientEnd = Color(battle.mvpAvatarEndHex),
                                ringColor = PkGold,
                                photoURL = battle.mvpPhotoURL
                            ),
                            size = 40.dp,
                            borderWidth = 1.8.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text("👑 PK MVP (Top Gifter)", color = PkGoldBright, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                            Text(battle.mvpName, color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold)
                        }
                        Text(
                            "💎 ${formatFamilyNumber(battle.mvpDiamonds)}",
                            color = PkGoldBright,
                            fontFamily = OutfitFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }

                if (winner != PkTeam.DRAW) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF162712),
                        border = BorderStroke(1.dp, Color(0xFF4ADE80))
                    ) {
                        Text(
                            text = "✨ +${formatFamilyNumber(FAMILY_GLORY_WIN_REWARD.toLong())} Family Glory Awarded",
                            color = Color(0xFF4ADE80),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }

                Text(
                    text = "Punishment for losing team: \"${battle.punishmentText}\"",
                    color = Color(0xFFCBD5E1),
                    fontSize = 11.5.sp,
                    textAlign = TextAlign.Center
                )

                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = PkGold, contentColor = PkObsidian),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("pk_victory_dismiss_btn")
                ) {
                    Text("Close", fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}
