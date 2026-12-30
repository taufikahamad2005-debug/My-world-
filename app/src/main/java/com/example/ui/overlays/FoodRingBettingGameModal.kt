package com.example.ui.overlays

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.mutableLongStateOf
import com.example.data.RoundWinnerSummary
import com.example.data.VoiceClubFirestoreRepository
import com.example.ui.components.UserAvatarCircle
import com.example.ui.theme.ClubGoldBright
import com.example.ui.theme.OutfitFontFamily
import java.util.Locale
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

private enum class FoodGroup { PIZZA, SALAD }

private val HIGH_ROLLER_CHIPS = listOf(
    100,
    1_000,
    10_000,
    100_000,
    500_000,
    1_000_000,
    3_000_000
)

private const val MAX_TOTAL_BET_PER_ROUND = 3_000_000

private enum class RoundPhase {
    BETTING,
    SPINNING,
    RESULT
}

private data class FoodSlotSpec(
    val index: Int,
    val name: String,
    val emoji: String,
    val multiplier: Int,
    val group: FoodGroup,
    val isHot: Boolean = false
)

private val FOOD_RING_SLOTS = listOf(
    FoodSlotSpec(0, "Hot Dog", "🌭", 10, FoodGroup.PIZZA, isHot = true), // 12:00
    FoodSlotSpec(1, "Skewer", "🍢", 15, FoodGroup.PIZZA),                // 1:30
    FoodSlotSpec(2, "Ham", "🍖", 25, FoodGroup.PIZZA),                   // 3:00
    FoodSlotSpec(3, "Steak", "🥩", 45, FoodGroup.PIZZA),                 // 4:30
    FoodSlotSpec(4, "Carrot", "🥕", 5, FoodGroup.SALAD),                 // 6:00
    FoodSlotSpec(5, "Corn", "🌽", 5, FoodGroup.SALAD),                   // 7:30
    FoodSlotSpec(6, "Cabbage", "🥬", 5, FoodGroup.SALAD),                // 9:00
    FoodSlotSpec(7, "Tomato", "🍅", 5, FoodGroup.SALAD)                  // 10:30
)

private const val MAX_BET_SLOTS_PER_ROUND = 6
private const val GLOBAL_ROUND_DURATION_MS = VoiceClubFirestoreRepository.GLOBAL_ROUND_DURATION_MS // 25_000L
private const val GLOBAL_BETTING_WINDOW_MS = VoiceClubFirestoreRepository.GLOBAL_BETTING_WINDOW_MS // 20_000L
private const val GLOBAL_SPIN_WINDOW_MS = 2_800L

@Composable
fun FoodRingBettingGameModal(
    diamonds: Int,
    todaysPrize: Int,
    serverTimeOffsetMs: Long,
    isClockSynced: Boolean,
    resultHistory: List<Int>,
    liveRoundSlotTotals: Map<Int, Int>,
    liveTopWinner: RoundWinnerSummary?,
    onObserveRoundBets: (Long) -> Unit,
    onResolveGlobalRoundWinner: suspend (Long) -> Int,
    onDismiss: () -> Unit,
    onOpenRecharge: () -> Unit,
    onWheelTick: () -> Unit,
    onLimitLockClick: () -> Unit,
    onChipTapSound: () -> Unit,
    onTryDeductBet: (bet: Int, roundNumber: Long, updatedSlotBets: Map<Int, Int>) -> Boolean,
    onRefundBets: (refundAmount: Int, roundNumber: Long) -> Unit = { _, _ -> },
    onGlobalRoundSettled: (roundNumber: Long, winningSlotIndex: Int, slotLabel: String, mySlotBets: Map<Int, Int>, payout: Int) -> Unit,
    onShowToast: (String) -> Unit
) {
    BackHandler { onDismiss() }

    val initialSyncedNow = remember(serverTimeOffsetMs) { System.currentTimeMillis() + serverTimeOffsetMs }
    var globalRoundNumber by remember { mutableLongStateOf(initialSyncedNow / GLOBAL_ROUND_DURATION_MS) }
    var phase by remember { mutableStateOf(RoundPhase.BETTING) }
    var countdownSec by remember { mutableIntStateOf(20) }
    var selectedChip by remember { mutableIntStateOf(100) }
    var slotBets by remember { mutableStateOf<Map<Int, Int>>(emptyMap()) }
    var lastRoundBets by remember { mutableStateOf<Map<Int, Int>>(emptyMap()) }
    var activeHighlightSlot by remember { mutableIntStateOf(-1) }
    var winningSlotIndex by remember { mutableIntStateOf(-1) }
    var lastWinPayout by remember { mutableIntStateOf(0) }
    var showRulesOverlay by remember { mutableStateOf(false) }
    var highlightedGroup by remember { mutableStateOf<FoodGroup?>(null) }

    // Strict tracking of distinct slots bet in the current round (max 6 of 8) and 3M total cap
    val selectedSlotsThisRound: Set<Int> = remember(slotBets) {
        slotBets.filterValues { it > 0 }.keys
    }
    val currentTotalBet: Long = remember(slotBets) {
        slotBets.values.sumOf { it.coerceAtLeast(0).toLong() }
    }
    val isSixSlotLimitReached = selectedSlotsThisRound.size >= MAX_BET_SLOTS_PER_ROUND

    LaunchedEffect(globalRoundNumber) {
        onObserveRoundBets(globalRoundNumber)
    }

    // Real-time wall-clock synchronized 25s global cycle (20s betting + 5s spin/result) — zero local drift
    LaunchedEffect(serverTimeOffsetMs) {
        var resolvedRoundId = -1L
        var resolvedWinnerSlot = -1
        var settledRoundId = -1L
        var lastSpinStep = -1

        while (true) {
            val syncedNow = System.currentTimeMillis() + serverTimeOffsetMs
            val currentRound = syncedNow / GLOBAL_ROUND_DURATION_MS
            val elapsedMs = syncedNow % GLOBAL_ROUND_DURATION_MS

            if (currentRound != globalRoundNumber) {
                if (slotBets.values.any { it > 0 }) {
                    lastRoundBets = slotBets.filterValues { it > 0 }
                }
                globalRoundNumber = currentRound
                slotBets = emptyMap()
                activeHighlightSlot = -1
                winningSlotIndex = -1
                lastWinPayout = 0
                resolvedRoundId = -1L
                resolvedWinnerSlot = -1
                lastSpinStep = -1
            }

            if (elapsedMs < GLOBAL_BETTING_WINDOW_MS) {
                phase = RoundPhase.BETTING
                countdownSec = ((GLOBAL_BETTING_WINDOW_MS - elapsedMs + 999L) / 1000L).toInt().coerceIn(1, 20)
                activeHighlightSlot = -1
                winningSlotIndex = -1
            } else {
                countdownSec = 0
                // Resolve shared round winner once via Firestore transaction (with deterministic hash fallback)
                if (resolvedRoundId != currentRound) {
                    resolvedRoundId = currentRound
                    resolvedWinnerSlot = onResolveGlobalRoundWinner(currentRound)
                }
                val postBetMs = elapsedMs - GLOBAL_BETTING_WINDOW_MS
                if (postBetMs < GLOBAL_SPIN_WINDOW_MS) {
                    phase = RoundPhase.SPINNING
                    val progress = (postBetMs.toFloat() / GLOBAL_SPIN_WINDOW_MS.toFloat()).coerceIn(0f, 1f)
                    // Decelerating cubic ease-out clockwise spin landing cleanly on resolvedWinnerSlot
                    val eased = 1f - (1f - progress).pow(3)
                    val totalSteps = 2 * 8 + resolvedWinnerSlot
                    val stepIdx = (eased * totalSteps).roundToInt().coerceIn(0, totalSteps)
                    if (stepIdx != lastSpinStep) {
                        lastSpinStep = stepIdx
                        activeHighlightSlot = stepIdx % 8
                        onWheelTick()
                    }
                } else {
                    phase = RoundPhase.RESULT
                    winningSlotIndex = resolvedWinnerSlot
                    activeHighlightSlot = resolvedWinnerSlot
                    if (settledRoundId != currentRound && resolvedWinnerSlot in FOOD_RING_SLOTS.indices) {
                        settledRoundId = currentRound
                        val winningSpec = FOOD_RING_SLOTS[resolvedWinnerSlot]
                        val betOnWinner = slotBets[resolvedWinnerSlot] ?: 0
                        val payout = betOnWinner * winningSpec.multiplier
                        lastWinPayout = payout
                        onGlobalRoundSettled(
                            currentRound,
                            resolvedWinnerSlot,
                            winningSpec.name,
                            slotBets,
                            payout
                        )
                    }
                }
            }
            delay(85L)
        }
    }

    fun placeBetOnSlot(slotIndex: Int) {
        if (phase != RoundPhase.BETTING) {
            onShowToast("Betting locked during spin — next 25s round starts soon!")
            return
        }
        val alreadyBet = slotIndex in selectedSlotsThisRound
        if (!alreadyBet && selectedSlotsThisRound.size >= MAX_BET_SLOTS_PER_ROUND) {
            onLimitLockClick()
            onShowToast("Max 6 slots per round — 2 slots stay closed")
            return
        }
        if (currentTotalBet + selectedChip.toLong() > MAX_TOTAL_BET_PER_ROUND.toLong()) {
            onLimitLockClick()
            onShowToast("Max round bet is 3M Diamonds (${formatCompactNumber(currentTotalBet.toInt())}/3M)")
            return
        }
        val nextBets = slotBets.toMutableMap().apply {
            this[slotIndex] = (this[slotIndex] ?: 0) + selectedChip
        }
        if (!onTryDeductBet(selectedChip, globalRoundNumber, nextBets)) return
        slotBets = nextBets
    }

    fun repeatPreviousRoundBets() {
        if (phase != RoundPhase.BETTING) {
            onShowToast("Betting locked during spin — wait for next round!")
            return
        }
        if (lastRoundBets.isEmpty()) {
            onShowToast("No previous round bet to repeat")
            return
        }
        val addTotal = lastRoundBets.values.sumOf { it.coerceAtLeast(0).toLong() }
        if (addTotal <= 0L) return
        if (currentTotalBet + addTotal > MAX_TOTAL_BET_PER_ROUND.toLong()) {
            onLimitLockClick()
            onShowToast("Repeat exceeds 3M Diamonds round limit")
            return
        }
        val merged = slotBets.toMutableMap()
        lastRoundBets.forEach { (slot, amt) ->
            if (amt > 0) merged[slot] = (merged[slot] ?: 0) + amt
        }
        if (merged.count { it.value > 0 } > MAX_BET_SLOTS_PER_ROUND) {
            onLimitLockClick()
            onShowToast("Max 6 slots per round — clear first to repeat")
            return
        }
        if (!onTryDeductBet(addTotal.toInt(), globalRoundNumber, merged)) return
        slotBets = merged
        onShowToast("Repeated bet (x1): ${formatCompactNumber(addTotal.toInt())} 💎")
    }

    fun clearUnconfirmedBets() {
        if (phase != RoundPhase.BETTING) {
            onShowToast("Betting locked — bets cannot be cleared now")
            return
        }
        if (currentTotalBet <= 0L) {
            onShowToast("No bets placed yet")
            return
        }
        val refund = currentTotalBet.toInt()
        onRefundBets(refund, globalRoundNumber)
        slotBets = emptyMap()
        highlightedGroup = null
    }

    fun quickBetGroup(group: FoodGroup) {
        highlightedGroup = group
        if (phase != RoundPhase.BETTING) {
            onShowToast("Betting locked during spin — next 25s round starts soon!")
            return
        }
        val groupSlots = FOOD_RING_SLOTS.filter { it.group == group }.map { it.index }
        var betsPlaced = 0
        var hitSlotLimit = false
        var hitCapLimit = false
        val updated = slotBets.toMutableMap()
        for (idx in groupSlots) {
            val currentDistinct = updated.filterValues { it > 0 }.keys
            val alreadyIn = idx in currentDistinct
            if (!alreadyIn && currentDistinct.size >= MAX_BET_SLOTS_PER_ROUND) {
                hitSlotLimit = true
                continue
            }
            val runningTotal = updated.values.sumOf { it.coerceAtLeast(0).toLong() }
            if (runningTotal + selectedChip.toLong() > MAX_TOTAL_BET_PER_ROUND.toLong()) {
                hitCapLimit = true
                break
            }
            val nextAmount = (updated[idx] ?: 0) + selectedChip
            val candidate = updated.toMutableMap().apply {
                this[idx] = nextAmount
            }
            if (!onTryDeductBet(selectedChip, globalRoundNumber, candidate)) break
            updated[idx] = nextAmount
            betsPlaced++
        }
        slotBets = updated
        if (hitCapLimit) {
            onLimitLockClick()
            onShowToast("Max round bet is 3M Diamonds")
        } else if (hitSlotLimit) {
            onLimitLockClick()
            onShowToast("Max 6 slots per round — 2 slots stay closed")
        } else if (betsPlaced > 0) {
            onShowToast(
                if (group == FoodGroup.SALAD) "🥗 Bet placed on Salad group (5x)"
                else "🍕 Bet placed on Pizza group (10x–45x)"
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF1C0206))
            .testTag("food_ring_game_modal")
    ) {
        // 1. Deep Dark-Red Radial Spotlight Background + 3D Perspective Rays
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Deep crimson radial spotlight centered behind the 8-slot food ring
            val wheelCenter = Offset(size.width * 0.5f, size.height * 0.37f)
            drawRect(
                brush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.0f to Color(0xFF9E1420),
                        0.32f to Color(0xFF6B0B14),
                        0.68f to Color(0xFF36040A),
                        1.0f to Color(0xFF190205)
                    ),
                    center = wheelCenter,
                    radius = size.height * 0.68f
                )
            )

            // Subtle 3D perspective rays radiating from the center wheel toward the bottom tray
            val rayCount = 16
            val rayLen = size.height * 0.95f
            for (i in 0 until rayCount) {
                val a1 = (i * (360f / rayCount)) * (PI.toFloat() / 180f)
                val a2 = a1 + (11f * PI.toFloat() / 180f)
                val rayPath = Path().apply {
                    moveTo(wheelCenter.x, wheelCenter.y)
                    lineTo(wheelCenter.x + cos(a1) * rayLen, wheelCenter.y + sin(a1) * rayLen)
                    lineTo(wheelCenter.x + cos(a2) * rayLen, wheelCenter.y + sin(a2) * rayLen)
                    close()
                }
                val isDownward = sin((a1 + a2) * 0.5f) > 0f
                drawPath(
                    path = rayPath,
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFFFB74D).copy(alpha = if (isDownward) 0.16f else 0.08f),
                            Color(0xFFDC2626).copy(alpha = if (isDownward) 0.09f else 0.03f),
                            Color.Transparent
                        ),
                        center = wheelCenter,
                        radius = rayLen * 0.72f
                    )
                )
            }

            // Warm spotlight glow on the stage floor above the chip tray
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x4DFF9800), Color.Transparent),
                    center = Offset(size.width * 0.5f, size.height * 0.67f),
                    radius = size.width * 0.55f
                ),
                topLeft = Offset(0f, size.height * 0.56f),
                size = Size(size.width, size.height * 0.22f)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 2. Top Bar: circular `<`, circular `v`, and right diamond balance pill with `>`
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    // Circular dark-red Back button (<)
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .shadow(6.dp, CircleShape)
                            .clip(CircleShape)
                            .background(
                                Brush.verticalGradient(listOf(Color(0xFF7D111C), Color(0xFF47060D)))
                            )
                            .border(1.4.dp, Color(0xAAFFB74D), CircleShape)
                            .clickable { onDismiss() }
                            .testTag("food_ring_back_btn"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = "Back",
                            tint = Color(0xFFFFE0B2),
                            modifier = Modifier.size(26.dp)
                        )
                    }

                    // Circular dark-red Dropdown / Info button (v)
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .shadow(6.dp, CircleShape)
                            .clip(CircleShape)
                            .background(
                                Brush.verticalGradient(listOf(Color(0xFF7D111C), Color(0xFF47060D)))
                            )
                            .border(1.4.dp, Color(0xAAFFB74D), CircleShape)
                            .clickable {
                                onChipTapSound()
                                showRulesOverlay = !showRulesOverlay
                            }
                            .testTag("food_ring_info_btn"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.KeyboardArrowDown,
                            contentDescription = "Game Rules & Info",
                            tint = Color(0xFFFFE0B2),
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                // Right Diamond Balance Pill + `>` top-up button
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .shadow(8.dp, RoundedCornerShape(22.dp))
                        .clip(RoundedCornerShape(22.dp))
                        .background(
                            Brush.horizontalGradient(listOf(Color(0xFF5A0A12), Color(0xFF7F121D)))
                        )
                        .border(1.5.dp, Color(0xCCFFB74D), RoundedCornerShape(22.dp))
                        .clickable { onOpenRecharge() }
                        .testTag("food_ring_balance_pill")
                        .padding(start = 11.dp, end = 6.dp, top = 6.dp, bottom = 6.dp)
                ) {
                    Text(text = "💎", fontSize = 15.sp)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = formatCompactNumber(diamonds),
                        color = Color.White,
                        fontFamily = OutfitFontFamily,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(Color(0x44FFB74D)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Recharge Diamonds",
                            tint = ClubGoldBright,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // 3. 8-Slot Circular Food Ring Around Center Round Hub
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                val density = LocalDensity.current
                val ringCanvasSizeDp = minOf(maxWidth, maxHeight).coerceIn(270.dp, 376.dp)
                val tileSizeDp = (ringCanvasSizeDp * 0.245f).coerceIn(66.dp, 86.dp)
                val hubSizeDp = (ringCanvasSizeDp * 0.355f).coerceIn(96.dp, 128.dp)
                val ringRadiusDp = (ringCanvasSizeDp - tileSizeDp) * 0.455f

                Box(
                    modifier = Modifier.size(ringCanvasSizeDp),
                    contentAlignment = Alignment.Center
                ) {
                    // Spoke lines & crimson-gold circular rail behind the 8 tiles
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val rPx = with(density) { ringRadiusDp.toPx() }

                        // Outer decorative dark-red + gold circular track
                        drawCircle(
                            color = Color(0x664A060D),
                            radius = rPx,
                            center = center,
                            style = Stroke(width = 22f)
                        )
                        drawCircle(
                            color = Color(0x77FFB74D),
                            radius = rPx + 11f,
                            center = center,
                            style = Stroke(width = 2.2f)
                        )
                        drawCircle(
                            color = Color(0x55FFB74D),
                            radius = rPx - 11f,
                            center = center,
                            style = Stroke(width = 1.6f)
                        )

                        // 8 Dark-red spoke lines connecting center hub to each food slot
                        FOOD_RING_SLOTS.forEach { slot ->
                            val angleRad = (-90f + slot.index * 45f) * (PI.toFloat() / 180f)
                            val end = Offset(
                                center.x + cos(angleRad) * rPx,
                                center.y + sin(angleRad) * rPx
                            )
                            val isLitSpoke = activeHighlightSlot == slot.index
                            drawLine(
                                color = if (isLitSpoke) ClubGoldBright else Color(0xFF5B0811),
                                start = center,
                                end = end,
                                strokeWidth = if (isLitSpoke) 12f else 9f
                            )
                            drawLine(
                                color = if (isLitSpoke) Color.White else Color(0x99D97706),
                                start = center,
                                end = end,
                                strokeWidth = if (isLitSpoke) 3f else 1.5f
                            )
                        }
                    }

                    // 8 Golden-Orange 3D Beveled Food Tiles
                    FOOD_RING_SLOTS.forEach { slot ->
                        val angleRad = (-90f + slot.index * 45f) * (PI.toFloat() / 180f)
                        val rPx = with(density) { ringRadiusDp.toPx() }
                        val dx = (cos(angleRad) * rPx).roundToInt()
                        val dy = (sin(angleRad) * rPx).roundToInt()

                        val myBetAmount = slotBets[slot.index] ?: 0
                        val livePoolTotal = liveRoundSlotTotals[slot.index] ?: 0
                        val displayBetAmount = maxOf(myBetAmount, livePoolTotal)
                        val isClosedByLimit = isSixSlotLimitReached && myBetAmount == 0
                        val isSpinHighlighted = activeHighlightSlot == slot.index
                        val isGroupHighlighted = highlightedGroup == slot.group && !isClosedByLimit

                        FoodRingSlotTile(
                            slot = slot,
                            tileSize = tileSizeDp,
                            betAmount = displayBetAmount,
                            isClosedByLimit = isClosedByLimit,
                            isHighlighted = isSpinHighlighted,
                            isWinner = phase == RoundPhase.RESULT && winningSlotIndex == slot.index,
                            isGroupGlowing = isGroupHighlighted,
                            onTap = { placeBetOnSlot(slot.index) },
                            modifier = Modifier.offset { IntOffset(dx, dy) }
                        )
                    }

                    // Central Circular Crimson-and-Gold 3D Hub (Synchronized Global Round + Live Countdown)
                    CenterRoundHub3D(
                        hubSize = hubSizeDp,
                        roundNumber = (globalRoundNumber % 100_000L).toInt(),
                        countdownSec = countdownSec,
                        phase = phase,
                        isClockSynced = isClockSynced,
                        winningSlot = winningSlotIndex.takeIf { it in FOOD_RING_SLOTS.indices }?.let { FOOD_RING_SLOTS[it] },
                        lastWinPayout = lastWinPayout
                    )
                }
            }

            // 4. Salad & Pizza 3D Side Pedestals + Center "Today's prize" Pill
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                SideGroupPedestal3D(
                    label = "Salad",
                    emoji = "🥗",
                    oddsHint = "5x",
                    isSelected = highlightedGroup == FoodGroup.SALAD,
                    testTag = "food_pedestal_salad",
                    onClick = { quickBetGroup(FoodGroup.SALAD) }
                )

                // Center "Today's prize" pill
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(bottom = 6.dp)
                ) {
                    // Subtle slot counter chip showing X / 6 slots used
                    Text(
                        text = "Slots: ${selectedSlotsThisRound.size}/$MAX_BET_SLOTS_PER_ROUND",
                        color = if (isSixSlotLimitReached) ClubGoldBright else Color(0xFFFFCDD2),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .shadow(8.dp, RoundedCornerShape(20.dp))
                            .clip(RoundedCornerShape(20.dp))
                            .background(
                                Brush.horizontalGradient(listOf(Color(0xFF5E0913), Color(0xFF88111E)))
                            )
                            .border(1.3.dp, Color(0xCCFFB74D), RoundedCornerShape(20.dp))
                            .clickable {
                                onShowToast("Today's total prize won: 💎 ${formatCompactNumber(todaysPrize)}")
                            }
                            .testTag("todays_prize_pill")
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "Today's prize",
                                color = Color(0xFFFFD8A8),
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(text = "💎", fontSize = 11.sp)
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = formatCompactNumber(todaysPrize),
                                    color = ClubGoldBright,
                                    fontFamily = OutfitFontFamily,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Today's Prize Details",
                            tint = ClubGoldBright,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                SideGroupPedestal3D(
                    label = "Pizza",
                    emoji = "🍕",
                    oddsHint = "10x-45x",
                    isSelected = highlightedGroup == FoodGroup.PIZZA,
                    testTag = "food_pedestal_pizza",
                    onClick = { quickBetGroup(FoodGroup.PIZZA) }
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // 5. Dark-Gold High-Roller Chip Bar (100 to 3M) + Repeat (x1) & Clear Controls
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
                    .shadow(14.dp, RoundedCornerShape(22.dp))
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.verticalGradient(listOf(Color(0xFF1A140A), Color(0xFF0D0D12)))
                    )
                    .border(1.4.dp, Color(0xCCF5C451), RoundedCornerShape(22.dp))
                    .padding(horizontal = 10.dp, vertical = 9.dp)
            ) {
                // Header status strip: Total bet vs 3M max cap + active chip indicator
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(text = "💎", fontSize = 11.sp)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Bet: ${formatCompactNumber(currentTotalBet.toInt())} / 3M",
                            color = if (currentTotalBet >= MAX_TOTAL_BET_PER_ROUND) Color(0xFFFCA5A5) else Color(0xFFF5C451),
                            fontFamily = OutfitFontFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    Text(
                        text = "Chip: ${formatCompactNumber(selectedChip)}  •  Max 6 Slots",
                        color = Color(0xFFE5D5B5),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Horizontally scrollable dark-gold chips (100 .. 3M) + pinned Repeat (x1) & Clear buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        HIGH_ROLLER_CHIPS.forEach { chipVal ->
                            val isSelected = selectedChip == chipVal
                            Chunky3DChipButton(
                                value = chipVal,
                                isSelected = isSelected,
                                onClick = {
                                    onChipTapSound()
                                    selectedChip = chipVal
                                }
                            )
                        }
                    }

                    // Quick Action: Repeat Bet (x1)
                    val canRepeat = phase == RoundPhase.BETTING && lastRoundBets.isNotEmpty()
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(48.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(
                                if (canRepeat) Brush.verticalGradient(listOf(Color(0xFF422C08), Color(0xFF211604)))
                                else Brush.verticalGradient(listOf(Color(0xFF1F1F26), Color(0xFF15151A)))
                            )
                            .border(
                                width = 1.2.dp,
                                color = if (canRepeat) Color(0xFFF5C451) else Color(0x44F5C451),
                                shape = RoundedCornerShape(13.dp)
                            )
                            .alpha(if (canRepeat) 1f else 0.52f)
                            .clickable(enabled = phase == RoundPhase.BETTING) { repeatPreviousRoundBets() }
                            .padding(horizontal = 8.dp)
                            .testTag("food_repeat_bet_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = "Repeat Previous Bet",
                            tint = Color(0xFFF5C451),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "x1",
                            color = Color(0xFFFDE68A),
                            fontFamily = OutfitFontFamily,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }

                    // Quick Action: Clear (refund unconfirmed bets during betting phase)
                    val canClear = phase == RoundPhase.BETTING && currentTotalBet > 0L
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(48.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(
                                if (canClear) Brush.verticalGradient(listOf(Color(0xFF4C1118), Color(0xFF24070B)))
                                else Brush.verticalGradient(listOf(Color(0xFF1F1F26), Color(0xFF15151A)))
                            )
                            .border(
                                width = 1.2.dp,
                                color = if (canClear) Color(0xFFEF4444) else Color(0x33EF4444),
                                shape = RoundedCornerShape(13.dp)
                            )
                            .alpha(if (canClear) 1f else 0.52f)
                            .clickable(enabled = phase == RoundPhase.BETTING) { clearUnconfirmedBets() }
                            .padding(horizontal = 8.dp)
                            .testTag("food_clear_bet_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Clear Bets and Refund",
                            tint = if (canClear) Color(0xFFFCA5A5) else Color(0xFF9CA3AF),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Clear",
                            color = if (canClear) Color(0xFFFECACA) else Color(0xFF9CA3AF),
                            fontFamily = OutfitFontFamily,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // 6. Bottom Bar: Split into Left "Result" pill (with NEW badge) & Right Top Winner pill
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left Pill: "Result" + latest winning food icons + "NEW" under newest
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1.22f)
                        .height(50.dp)
                        .clip(RoundedCornerShape(25.dp))
                        .background(Color(0xE046060D))
                        .border(1.dp, Color(0x80FFB74D), RoundedCornerShape(25.dp))
                        .padding(horizontal = 10.dp)
                        .testTag("food_result_history_pill")
                ) {
                    Text(
                        text = "Result",
                        color = Color(0xFFFFD8A8),
                        fontFamily = OutfitFontFamily,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    if (resultHistory.isEmpty()) {
                        Text(
                            text = "Live 25s Sync",
                            color = Color(0xFFFFAB91),
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    } else {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            resultHistory.take(5).forEachIndexed { idx, slotIdx ->
                                val spec = FOOD_RING_SLOTS.getOrElse(slotIdx) { FOOD_RING_SLOTS.first() }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFF6B0F1A))
                                            .border(
                                                width = if (idx == 0) 1.3.dp else 0.7.dp,
                                                color = if (idx == 0) ClubGoldBright else Color(0x55FFB74D),
                                                shape = CircleShape
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(text = spec.emoji, fontSize = 13.sp)
                                    }
                                    if (idx == 0) {
                                        Box(
                                            modifier = Modifier
                                                .offset(y = (-2).dp)
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(Color(0xFFFF2D20))
                                                .padding(horizontal = 3.dp)
                                        ) {
                                            Text(
                                                text = "NEW",
                                                color = Color.White,
                                                fontSize = 6.5.sp,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Right Pill: Real Live Top Winner from Firestore payouts (honest "Waiting for winner" if none)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(0.95f)
                        .height(50.dp)
                        .clip(RoundedCornerShape(25.dp))
                        .background(Color(0xE046060D))
                        .border(1.dp, Color(0x80FFB74D), RoundedCornerShape(25.dp))
                        .clickable {
                            if (liveTopWinner != null) {
                                onShowToast("🏆 Live Top Winner: ${liveTopWinner.nickname} (💎 ${formatCompactNumber(liveTopWinner.payout)})")
                            } else {
                                onShowToast("Waiting for the first real round winner!")
                            }
                        }
                        .testTag("food_top_winner_pill")
                        .padding(start = 6.dp, end = 8.dp)
                ) {
                    if (liveTopWinner != null) {
                        UserAvatarCircle(
                            avatar = liveTopWinner.avatar,
                            size = 34.dp,
                            borderWidth = 1.8.dp
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = liveTopWinner.nickname.substringBefore(" "),
                                color = Color.White,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(text = "💎", fontSize = 9.5.sp)
                                Spacer(modifier = Modifier.width(2.dp))
                                Text(
                                    text = formatCompactNumber(liveTopWinner.payout),
                                    color = ClubGoldBright,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF6B0F1A))
                                .border(1.dp, Color(0x88FFB74D), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = "🏆", fontSize = 14.sp)
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Waiting for winner",
                                color = Color(0xFFFFE0B2),
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Live round payouts",
                                color = Color(0xFFFFAB91),
                                fontSize = 9.sp,
                                maxLines = 1
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Winner Leaderboard",
                        tint = Color(0xFFFFD8A8),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        // Optional Compact Rules & Payout Info Popover (toggled by top `v` button)
        AnimatedVisibility(
            visible = showRulesOverlay,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopStart)
                .statusBarsPadding()
                .padding(top = 60.dp, start = 14.dp, end = 14.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(16.dp, RoundedCornerShape(20.dp))
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0xF53A050C))
                    .border(1.5.dp, ClubGoldBright, RoundedCornerShape(20.dp))
                    .clickable { showRulesOverlay = false }
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "Delicious Food Ring Rules",
                    color = ClubGoldBright,
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 14.sp
                )
                Text(
                    text = "• Bet 100 to 3M Diamonds max per round (up to 6 distinct slots).",
                    color = Color.White,
                    fontSize = 11.5.sp
                )
                Text(
                    text = "• Use Repeat (x1) to re-bet last round or Clear to refund before spin.",
                    color = Color(0xFFFDE68A),
                    fontSize = 11.5.sp
                )
                Text(
                    text = "• Salad (Tomato, Cabbage, Corn, Carrot): Win 5 Time.",
                    color = Color(0xFFFFE0B2),
                    fontSize = 11.5.sp
                )
                Text(
                    text = "• Pizza (Hot Dog 10x, Skewer 15x, Ham 25x, Steak 45x).",
                    color = Color(0xFFFFE0B2),
                    fontSize = 11.5.sp
                )
                Text(
                    text = "Tap anywhere to close",
                    color = Color(0xFFFFAB91),
                    fontSize = 10.sp,
                    modifier = Modifier.align(Alignment.End)
                )
            }
        }
    }
}

@Composable
private fun FoodRingSlotTile(
    slot: FoodSlotSpec,
    tileSize: Dp,
    betAmount: Int,
    isClosedByLimit: Boolean,
    isHighlighted: Boolean,
    isWinner: Boolean,
    isGroupGlowing: Boolean,
    onTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scale by animateFloatAsState(
        targetValue = when {
            isWinner -> 1.15f
            isHighlighted -> 1.10f
            else -> 1.0f
        },
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 380f),
        label = "slotScale"
    )

    Box(
        modifier = modifier
            .size(width = tileSize + 8.dp, height = tileSize + 18.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                rotationX = 8f
                cameraDistance = 12f * density
            },
        contentAlignment = Alignment.Center
    ) {
        // Golden-Orange 3D Beveled Rounded Square Tile
        Box(
            modifier = Modifier
                .size(tileSize)
                .alpha(if (isClosedByLimit) 0.45f else 1f)
                .shadow(
                    elevation = if (isHighlighted || isWinner) 16.dp else 8.dp,
                    shape = RoundedCornerShape(16.dp),
                    ambientColor = if (isHighlighted || isWinner) ClubGoldBright else Color(0xFF450A0A)
                )
                .clip(RoundedCornerShape(16.dp))
                // Bottom 3D extruded bevel base
                .background(Color(0xFFB45309))
                .padding(bottom = 3.5.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(
                    if (isHighlighted || isWinner) {
                        Brush.verticalGradient(listOf(Color(0xFFFFF59D), Color(0xFFFFB300), Color(0xFFFF6F00)))
                    } else {
                        Brush.verticalGradient(listOf(Color(0xFFFFD54F), Color(0xFFFF9800), Color(0xFFE65100)))
                    }
                )
                .border(
                    width = when {
                        isWinner -> 3.dp
                        isHighlighted -> 2.6.dp
                        isGroupGlowing -> 2.dp
                        betAmount > 0 -> 1.8.dp
                        else -> 1.2.dp
                    },
                    color = when {
                        isWinner || isHighlighted -> Color.White
                        isGroupGlowing -> Color(0xFF7DD3FC)
                        betAmount > 0 -> Color(0xFFFFF8E1)
                        else -> Color(0xCCFFE082)
                    },
                    shape = RoundedCornerShape(14.dp)
                )
                .clickable { onTap() }
                .testTag("food_slot_${slot.index}")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 3.dp, vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = slot.emoji,
                    fontSize = (tileSize.value * 0.37f).sp
                )
                Spacer(modifier = Modifier.height(1.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0x994A0808))
                        .padding(horizontal = 4.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = "Win ${slot.multiplier} Time",
                        color = Color(0xFFFFF8E1),
                        fontSize = 7.6.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        textAlign = TextAlign.Center
                    )
                }
            }

            // Dimmed lock / limit overlay when 6 distinct slots are already bet
            if (isClosedByLimit) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0x661C0206)),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = "Closed by 6-slot limit",
                            tint = Color(0xFFFFE0B2),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "MAX 6",
                            color = Color(0xFFFFE0B2),
                            fontSize = 7.5.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }

        // Floating "Hot" badge above Top (12 o'clock) Hot Dog tile
        if (slot.isHot) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = (-2).dp)
                    .shadow(4.dp, RoundedCornerShape(8.dp))
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                        Brush.horizontalGradient(listOf(Color(0xFFFF1744), Color(0xFFFF6D00)))
                    )
                    .border(1.dp, ClubGoldBright, RoundedCornerShape(8.dp))
                    .padding(horizontal = 7.dp, vertical = 1.dp)
            ) {
                Text(
                    text = "Hot",
                    color = Color.White,
                    fontFamily = OutfitFontFamily,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }

        // Stacked Silver / Diamond Chip Badges along bottom edge when user has bet on this slot
        if (betAmount > 0) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .offset(y = 2.dp)
                    .shadow(6.dp, RoundedCornerShape(10.dp))
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        Brush.horizontalGradient(listOf(Color(0xFFE2E8F0), Color(0xFF94A3B8)))
                    )
                    .border(1.dp, Color.White, RoundedCornerShape(10.dp))
                    .padding(horizontal = 5.dp, vertical = 1.5.dp)
                    .testTag("food_slot_bet_badge_${slot.index}")
            ) {
                // Mini stacked silver disc indicator
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF0284C7))
                        .border(1.dp, Color.White, CircleShape)
                )
                Spacer(modifier = Modifier.width(3.dp))
                Text(
                    text = formatCompactNumber(betAmount),
                    color = Color(0xFF0F172A),
                    fontFamily = OutfitFontFamily,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}

@Composable
private fun CenterRoundHub3D(
    hubSize: Dp,
    roundNumber: Int,
    countdownSec: Int,
    phase: RoundPhase,
    isClockSynced: Boolean,
    winningSlot: FoodSlotSpec?,
    lastWinPayout: Int
) {
    Box(
        modifier = Modifier
            .size(hubSize)
            .shadow(18.dp, CircleShape, ambientColor = ClubGoldBright)
            .clip(CircleShape)
            .background(
                Brush.sweepGradient(
                    listOf(
                        ClubGoldBright,
                        Color(0xFFB45309),
                        Color(0xFFFFF59D),
                        Color(0xFF92400E),
                        ClubGoldBright
                    )
                )
            )
            .padding(5.dp)
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xFF9E1420), Color(0xFF54070E), Color(0xFF2B0307))
                )
            )
            .border(1.5.dp, Color(0xCCFFE082), CircleShape)
            .testTag("food_center_hub"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = if (phase == RoundPhase.RESULT && winningSlot != null) winningSlot.emoji else "🍕",
                fontSize = (hubSize.value * 0.24f).sp
            )
            Text(
                text = "Round $roundNumber",
                color = Color(0xFFFFE082),
                fontFamily = OutfitFontFamily,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.ExtraBold
            )
            val statusText = when (phase) {
                RoundPhase.BETTING -> "${countdownSec}s"
                RoundPhase.SPINNING -> "SPIN"
                RoundPhase.RESULT -> if (lastWinPayout > 0) "+${formatCompactNumber(lastWinPayout)}" else "DONE"
            }
            Box(
                modifier = Modifier
                    .padding(top = 2.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        if (phase == RoundPhase.BETTING && countdownSec <= 4) Color(0xFFDC2626) else Color(0xAA1F0205)
                    )
                    .border(1.dp, ClubGoldBright.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 1.dp)
            ) {
                Text(
                    text = statusText,
                    color = if (phase == RoundPhase.RESULT && lastWinPayout > 0) ClubGoldBright else Color.White,
                    fontFamily = OutfitFontFamily,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            if (isClockSynced) {
                Text(
                    text = "GLOBAL SYNC",
                    color = Color(0xFF86EFAC),
                    fontSize = 7.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}

@Composable
private fun SideGroupPedestal3D(
    label: String,
    emoji: String,
    oddsHint: String,
    isSelected: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(80.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable { onClick() }
            .testTag(testTag)
    ) {
        // Floating emblem above 3D pedestal
        Text(text = emoji, fontSize = 26.sp)
        // 3D Crimson Extruded Pedestal Base
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(8.dp, RoundedCornerShape(14.dp))
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFF3E040A))
                .padding(bottom = 3.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(
                    Brush.verticalGradient(listOf(Color(0xFF8C1420), Color(0xFF52070F)))
                )
                .border(
                    width = if (isSelected) 1.8.dp else 1.2.dp,
                    color = if (isSelected) Color(0xFF7DD3FC) else Color(0xCCFFB74D),
                    shape = RoundedCornerShape(12.dp)
                )
                .padding(vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = label,
                    color = Color.White,
                    fontFamily = OutfitFontFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = oddsHint,
                    color = ClubGoldBright,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun Chunky3DChipButton(
    value: Int,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(48.dp)
            .shadow(
                elevation = if (isSelected) 12.dp else 4.dp,
                shape = RoundedCornerShape(14.dp),
                ambientColor = if (isSelected) Color(0xFFF5C451) else Color(0xFF000000)
            )
            .clip(RoundedCornerShape(14.dp))
            // 3D extruded bottom bevel
            .background(if (isSelected) Color(0xFF92400E) else Color(0xFF09090D))
            .padding(bottom = 3.5.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (isSelected) {
                    Brush.verticalGradient(listOf(Color(0xFFFFF3C4), Color(0xFFF5C451), Color(0xFFD97706)))
                } else {
                    Brush.verticalGradient(listOf(Color(0xFF262018), Color(0xFF15120D)))
                }
            )
            .border(
                width = if (isSelected) 1.8.dp else 1.1.dp,
                color = if (isSelected) Color.White else Color(0x99F5C451),
                shape = RoundedCornerShape(12.dp)
            )
            .clickable { onClick() }
            .padding(horizontal = 12.dp)
            .testTag("food_chip_$value"),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(text = "💎", fontSize = 10.sp)
            Spacer(modifier = Modifier.width(3.dp))
            Text(
                text = formatCompactNumber(value),
                color = if (isSelected) Color(0xFF1C1002) else Color(0xFFFDE68A),
                fontFamily = OutfitFontFamily,
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1
            )
        }
    }
}

private fun formatCompactNumber(value: Int): String {
    return when {
        value >= 1_000_000 -> {
            if (value % 1_000_000 == 0) {
                "${value / 1_000_000}M"
            } else {
                String.format(Locale.US, "%.1fM", value / 1_000_000f)
            }
        }
        value >= 1_000 -> {
            if (value % 1_000 == 0) {
                "${value / 1_000}K"
            } else {
                String.format(Locale.US, "%.1fK", value / 1_000f)
            }
        }
        else -> value.toString()
    }
}

