package com.example.ui.overlays

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DailyCheckInRewardSpec
import com.example.data.DailyCheckInState
import com.example.data.DailyTaskSpec
import com.example.data.DailyTasksState
import com.example.data.OFFICIAL_7DAY_CHECKIN_REWARDS
import com.example.data.OFFICIAL_DAILY_VIP_TASKS
import com.example.data.currentCalendarDateKey
import com.example.data.formatRewardDiamonds
import com.example.data.previousCalendarDateKey
import com.example.ui.theme.ClubGoldBright
import com.example.ui.theme.ClubGreenOnline
import com.example.ui.theme.OutfitFontFamily

private val ObsidianBg = Color(0xFF0D0D12)
private val ObsidianCard = Color(0xFF15151E)
private val ObsidianCardClaimed = Color(0xFF101915)
private val GoldPrimary = Color(0xFFF5C451)
private val GoldLight = Color(0xFFFFE58F)
private val GoldDeep = Color(0xFFB47B1A)

@Composable
fun DailyRewardsModal(
    checkInState: DailyCheckInState,
    tasksState: DailyTasksState,
    currentDiamonds: Int,
    svipLevel: Int,
    isBusy: Boolean,
    onClaimCheckIn: () -> Unit,
    onClaimTask: (DailyTaskSpec) -> Unit,
    onOpenSvipStore: () -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler { onDismiss() }

    val todayKey = remember { currentCalendarDateKey() }
    val yesterdayKey = remember { previousCalendarDateKey() }
    val isSvipActive = svipLevel in 1..10
    val multiplier = if (isSvipActive) 2L else 1L

    val hasClaimedToday = checkInState.hasClaimedToday(todayKey)
    val activeStreakDay = checkInState.activeStreakDay(todayKey, yesterdayKey)
    val todaySpec = remember(activeStreakDay) {
        OFFICIAL_7DAY_CHECKIN_REWARDS.firstOrNull { it.day == activeStreakDay }
            ?: OFFICIAL_7DAY_CHECKIN_REWARDS.first()
    }
    val todayRewardDiamonds = todaySpec.baseDiamonds * multiplier

    val infinite = rememberInfiniteTransition(label = "dailyGlow")
    val glowPulse by infinite.animateFloat(
        initialValue = 0.55f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(1400, easing = LinearEasing), RepeatMode.Reverse),
        label = "glowPulse"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xD005060A))
            .statusBarsPadding()
            .navigationBarsPadding()
            .clickable { onDismiss() },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 520.dp)
                .heightIn(max = 760.dp)
                .shadow(
                    elevation = 24.dp,
                    shape = RoundedCornerShape(24.dp),
                    ambientColor = GoldPrimary.copy(alpha = 0.35f),
                    spotColor = GoldPrimary.copy(alpha = 0.4f)
                )
                .clip(RoundedCornerShape(24.dp))
                .background(ObsidianBg)
                .border(
                    width = 1.4.dp,
                    brush = Brush.verticalGradient(
                        listOf(GoldLight.copy(alpha = 0.85f), GoldDeep.copy(alpha = 0.5f), GoldPrimary.copy(alpha = 0.35f))
                    ),
                    shape = RoundedCornerShape(24.dp)
                )
                .clickable(enabled = false) {}
                .testTag("daily_rewards_modal")
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header banner
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xFF281E09), Color(0xFF151214), ObsidianBg)
                            )
                        )
                        .padding(start = 16.dp, end = 6.dp, top = 12.dp, bottom = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    Brush.linearGradient(listOf(GoldLight, GoldPrimary, GoldDeep))
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CardGiftcard,
                                contentDescription = "Daily Rewards",
                                tint = Color(0xFF1A1002),
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Daily Rewards & Tasks",
                                color = Color.White,
                                fontFamily = OutfitFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 18.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Day $activeStreakDay Streak • Resets midnight ($todayKey)",
                                color = GoldLight.copy(alpha = 0.85f),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        // Diamond Balance Chip
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xAA0D0D12))
                                .border(1.dp, GoldPrimary.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text("💎", fontSize = 11.sp)
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = formatRewardDiamonds(currentDiamonds.toLong()),
                                color = GoldLight,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("daily_rewards_close_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Close Daily Rewards",
                                tint = Color(0xFFCBD5E1)
                            )
                        }
                    }
                }

                // Scrollable Body
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // SVIP 2x Bonus Banner
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (isSvipActive) {
                                    Brush.horizontalGradient(listOf(Color(0xFF332305), Color(0xFF4A3107), Color(0xFF281C06)))
                                } else {
                                    Brush.horizontalGradient(listOf(Color(0xFF171722), Color(0xFF1E1C28)))
                                }
                            )
                            .border(
                                1.dp,
                                if (isSvipActive) GoldPrimary else GoldPrimary.copy(alpha = 0.35f),
                                RoundedCornerShape(14.dp)
                            )
                            .clickable(enabled = !isSvipActive) { onOpenSvipStore() }
                            .minimumInteractiveComponentSize()
                            .testTag("daily_svip_bonus_banner")
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.WorkspacePremium,
                                contentDescription = "SVIP Multiplier",
                                tint = GoldPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = if (isSvipActive) "SVIP 2x Bonus Active!" else "Unlock SVIP 2x Diamond Rewards",
                                    color = if (isSvipActive) GoldLight else Color.White,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = if (isSvipActive) {
                                        "SVIP $svipLevel doubles every check-in & daily task claim"
                                    } else {
                                        "SVIP 1–10 members earn double diamonds daily"
                                    },
                                    color = Color(0xFF94A3B8),
                                    fontSize = 10.5.sp
                                )
                            }
                        }
                        if (!isSvipActive) {
                            Text(
                                text = "Upgrade ›",
                                color = GoldPrimary,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(GoldPrimary)
                                    .padding(horizontal = 7.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = "2×",
                                    color = Color(0xFF1A1002),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }

                    // SECTION 1: 7-Day Consecutive Check-in Streak Grid
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "7-Day Check-in Streak",
                                color = Color.White,
                                fontFamily = OutfitFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 15.sp
                            )
                            Text(
                                text = if (hasClaimedToday) "Streak: Day $activeStreakDay/7" else "Ready to Claim!",
                                color = if (hasClaimedToday) ClubGreenOnline else GoldPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        // Days 1–3
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OFFICIAL_7DAY_CHECKIN_REWARDS.take(3).forEach { spec ->
                                CheckInDayCard(
                                    spec = spec,
                                    multiplier = multiplier,
                                    isClaimed = checkInState.isDayClaimedInCycle(spec.day, todayKey, yesterdayKey),
                                    isTodayActive = spec.day == activeStreakDay && !hasClaimedToday,
                                    glowAlpha = glowPulse,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        // Days 4–6
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OFFICIAL_7DAY_CHECKIN_REWARDS.subList(3, 6).forEach { spec ->
                                CheckInDayCard(
                                    spec = spec,
                                    multiplier = multiplier,
                                    isClaimed = checkInState.isDayClaimedInCycle(spec.day, todayKey, yesterdayKey),
                                    isTodayActive = spec.day == activeStreakDay && !hasClaimedToday,
                                    glowAlpha = glowPulse,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        // Day 7 Grand Streak Box
                        val day7 = OFFICIAL_7DAY_CHECKIN_REWARDS.last()
                        Day7GrandStreakCard(
                            spec = day7,
                            multiplier = multiplier,
                            isClaimed = checkInState.isDayClaimedInCycle(7, todayKey, yesterdayKey),
                            isTodayActive = activeStreakDay == 7 && !hasClaimedToday,
                            glowAlpha = glowPulse
                        )

                        Spacer(modifier = Modifier.height(2.dp))

                        // Primary Claim Today's Reward button
                        Button(
                            onClick = onClaimCheckIn,
                            enabled = !hasClaimedToday && !isBusy,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = GoldPrimary,
                                contentColor = Color(0xFF1A1002),
                                disabledContainerColor = Color(0xFF1F2937),
                                disabledContentColor = Color(0xFF94A3B8)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("claim_daily_checkin_btn")
                        ) {
                            if (isBusy) {
                                CircularProgressIndicator(
                                    strokeWidth = 2.dp,
                                    color = Color(0xFF1A1002),
                                    modifier = Modifier.size(18.dp)
                                )
                            } else if (hasClaimedToday) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = "Claimed",
                                    tint = ClubGreenOnline,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Claimed Today • Return Tomorrow",
                                    fontFamily = OutfitFontFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 13.5.sp
                                )
                            } else {
                                Text(
                                    text = "Claim Today's Reward (+${formatRewardDiamonds(todayRewardDiamonds)} 💎)",
                                    fontFamily = OutfitFontFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 14.sp
                                )
                            }
                        }
                    }

                    // SECTION 2: Daily VIP Tasks & Missions
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Daily VIP Tasks",
                                color = Color.White,
                                fontFamily = OutfitFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 15.sp
                            )
                            Text(
                                text = "${OFFICIAL_DAILY_VIP_TASKS.count { tasksState.isTaskClaimed(it.id) }}/4 Completed",
                                color = Color(0xFF94A3B8),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        OFFICIAL_DAILY_VIP_TASKS.forEach { spec ->
                            DailyVipTaskRowCard(
                                spec = spec,
                                progress = tasksState.progressFor(spec.id),
                                isClaimed = tasksState.isTaskClaimed(spec.id),
                                isSvipActive = isSvipActive,
                                isBusy = isBusy,
                                onClaim = { onClaimTask(spec) }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                }
            }
        }
    }
}

@Composable
private fun CheckInDayCard(
    spec: DailyCheckInRewardSpec,
    multiplier: Long,
    isClaimed: Boolean,
    isTodayActive: Boolean,
    glowAlpha: Float,
    modifier: Modifier = Modifier
) {
    val rewardAmount = spec.baseDiamonds * multiplier
    val borderBrush = when {
        isTodayActive -> Brush.verticalGradient(listOf(GoldLight.copy(alpha = glowAlpha), GoldPrimary))
        isClaimed -> Brush.verticalGradient(listOf(ClubGreenOnline.copy(alpha = 0.65f), ClubGreenOnline.copy(alpha = 0.35f)))
        else -> Brush.verticalGradient(listOf(Color(0xFF2B2C38), Color(0xFF1F202A)))
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (isClaimed) ObsidianCardClaimed else if (isTodayActive) Color(0xFF241B08) else ObsidianCard)
            .border(if (isTodayActive) 1.6.dp else 1.dp, borderBrush, RoundedCornerShape(14.dp))
            .padding(vertical = 10.dp, horizontal = 6.dp)
            .testTag("daily_checkin_day_${spec.day}"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = "Day ${spec.day}",
                color = if (isTodayActive) GoldLight else if (isClaimed) ClubGreenOnline else Color(0xFF94A3B8),
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = if (isClaimed) "✅" else "💎",
                fontSize = 18.sp
            )
            Text(
                text = formatRewardDiamonds(rewardAmount),
                color = if (isClaimed) Color(0xFF86EFAC) else Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1
            )
            if (isClaimed) {
                Text(
                    text = "Claimed",
                    color = ClubGreenOnline,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold
                )
            } else if (isTodayActive) {
                Text(
                    text = if (multiplier > 1L) "TODAY • 2×" else "TODAY",
                    color = GoldPrimary,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            } else {
                Text(
                    text = if (multiplier > 1L) "2× SVIP" else "Diamonds",
                    color = Color(0xFF64748B),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
private fun Day7GrandStreakCard(
    spec: DailyCheckInRewardSpec,
    multiplier: Long,
    isClaimed: Boolean,
    isTodayActive: Boolean,
    glowAlpha: Float
) {
    val rewardAmount = spec.baseDiamonds * multiplier
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.horizontalGradient(
                    if (isClaimed) {
                        listOf(Color(0xFF0E1F18), Color(0xFF142A20))
                    } else {
                        listOf(Color(0xFF2B1E05), Color(0xFF432B07), Color(0xFF1C1406))
                    }
                )
            )
            .border(
                width = if (isTodayActive) 2.dp else 1.2.dp,
                color = if (isClaimed) ClubGreenOnline.copy(alpha = 0.7f) else GoldPrimary.copy(alpha = if (isTodayActive) glowAlpha else 0.75f),
                shape = RoundedCornerShape(16.dp)
            )
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .testTag("daily_checkin_day_7"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(GoldPrimary.copy(alpha = 0.18f))
                    .border(1.dp, GoldPrimary.copy(alpha = 0.65f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(text = if (isClaimed) "✅" else "👑", fontSize = 22.sp)
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = "Day 7 • Grand Streak Box",
                    color = GoldLight,
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 13.sp
                )
                Text(
                    text = "${formatRewardDiamonds(rewardAmount)} 💎 + 3-Day \"Golden Laurel Ring\" Frame",
                    color = Color.White,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2
                )
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(
                    if (isClaimed) ClubGreenOnline.copy(alpha = 0.2f)
                    else GoldPrimary.copy(alpha = 0.2f)
                )
                .border(
                    1.dp,
                    if (isClaimed) ClubGreenOnline else GoldPrimary,
                    RoundedCornerShape(10.dp)
                )
                .padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            Text(
                text = if (isClaimed) "Claimed" else if (isTodayActive) "CLAIM" else "GRAND",
                color = if (isClaimed) ClubGreenOnline else GoldLight,
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun DailyVipTaskRowCard(
    spec: DailyTaskSpec,
    progress: Int,
    isClaimed: Boolean,
    isSvipActive: Boolean,
    isBusy: Boolean,
    onClaim: () -> Unit
) {
    val clampedProgress = progress.coerceIn(0, spec.targetCount)
    val fraction = clampedProgress.toFloat() / spec.targetCount.toFloat()
    val isComplete = clampedProgress >= spec.targetCount
    val rewardAmount = spec.baseDiamonds * (if (isSvipActive) 2L else 1L)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (isClaimed) ObsidianCardClaimed else ObsidianCard)
            .border(
                1.dp,
                when {
                    isClaimed -> ClubGreenOnline.copy(alpha = 0.45f)
                    isComplete -> GoldPrimary.copy(alpha = 0.9f)
                    else -> Color(0xFF272834)
                },
                RoundedCornerShape(14.dp)
            )
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("daily_task_card_${spec.id}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(Color(0xFF1F1E2B))
                .border(1.dp, GoldPrimary.copy(alpha = 0.35f), RoundedCornerShape(11.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text(text = spec.emoji, fontSize = 18.sp)
        }

        Spacer(modifier = Modifier.width(10.dp))

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = spec.title,
                    color = Color.White,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
            }
            Text(
                text = spec.subtitle,
                color = Color(0xFF94A3B8),
                fontSize = 10.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LinearProgressIndicator(
                    progress = { fraction },
                    modifier = Modifier
                        .weight(1f)
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = if (isClaimed) ClubGreenOnline else if (isComplete) GoldPrimary else ClubGoldBright.copy(alpha = 0.7f),
                    trackColor = Color(0xFF282936),
                    strokeCap = StrokeCap.Round
                )
                Text(
                    text = "$clampedProgress/${spec.targetCount}",
                    color = if (isComplete) GoldLight else Color(0xFF94A3B8),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = "+${formatRewardDiamonds(rewardAmount)} 💎${if (isSvipActive) " (2× SVIP)" else ""}",
                color = if (isClaimed) Color(0xFF86EFAC) else GoldLight,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        when {
            isClaimed -> {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ClubGreenOnline.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = "Claimed",
                        color = ClubGreenOnline,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                }
            }
            isComplete -> {
                Button(
                    onClick = onClaim,
                    enabled = !isBusy,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = GoldPrimary,
                        contentColor = Color(0xFF1A1002)
                    ),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("claim_daily_task_${spec.id}")
                ) {
                    Text(
                        text = "Claim",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
            else -> {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFF1F2230)
                ) {
                    Text(
                        text = "Go",
                        color = Color(0xFF94A3B8),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }
        }
    }
}
