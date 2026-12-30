package com.example.ui.overlays

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AvatarVisual
import com.example.data.LuckyPocketClaimRecord
import com.example.data.LuckyPocketRecord
import com.example.ui.components.UserAvatarCircle
import com.example.ui.theme.ClubAmberGold
import com.example.ui.theme.ClubGoldBright
import com.example.ui.theme.OutfitFontFamily
import java.text.NumberFormat
import java.util.Locale

private val POCKET_AMOUNT_PRESETS = listOf(100, 500, 1000, 5000)
private val POCKET_RECIPIENT_PRESETS = listOf(5, 10, 20)

private val CrimsonDeep = Color(0xFF450A0A)
private val CrimsonRich = Color(0xFF991B1B)
private val CrimsonBright = Color(0xFFDC2626)

@Composable
fun LuckyPocketCreateModal(
    diamondBalance: Int,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onOpenRecharge: () -> Unit,
    onSubmitDrop: (totalDiamonds: Int, recipientCount: Int, message: String) -> Unit
) {
    BackHandler { onDismiss() }

    val numFmt = remember { NumberFormat.getIntegerInstance(Locale.US) }
    var customAmountText by remember { mutableStateOf("500") }
    var selectedRecipients by remember { mutableIntStateOf(10) }
    var messageText by remember { mutableStateOf("Best wishes! Grab fast!") }

    val parsedAmount = customAmountText.toIntOrNull() ?: 0
    val isValid = parsedAmount >= selectedRecipients && parsedAmount in 1..diamondBalance

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x99000000))
            .imePadding()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 380.dp)
                .shadow(24.dp, RoundedCornerShape(24.dp), ambientColor = CrimsonBright)
                .clip(RoundedCornerShape(24.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF5A0F18), Color(0xFF2B070D))
                    )
                )
                .border(
                    1.5.dp,
                    Brush.horizontalGradient(listOf(ClubAmberGold, ClubGoldBright, ClubAmberGold)),
                    RoundedCornerShape(24.dp)
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .testTag("lucky_pocket_create_modal")
                .padding(18.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(text = "🧧", fontSize = 24.sp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Drop Lucky Pocket",
                            color = ClubGoldBright,
                            fontFamily = OutfitFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 17.sp
                        )
                        Text(
                            text = "Balance: ${numFmt.format(diamondBalance)} 💎",
                            color = Color(0xFFFDE68A),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("lucky_pocket_create_close_btn")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Close Lucky Pocket",
                        tint = Color(0xFFFECACA)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 1. Total Diamonds presets + custom input
            Text(
                text = "Total Diamonds",
                color = Color(0xFFFDE68A),
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                POCKET_AMOUNT_PRESETS.forEach { amt ->
                    val selected = parsedAmount == amt
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (selected) {
                                    Brush.horizontalGradient(listOf(ClubAmberGold, ClubGoldBright))
                                } else {
                                    Brush.horizontalGradient(listOf(Color(0x557F1D1D), Color(0x55450A0A)))
                                }
                            )
                            .border(
                                1.dp,
                                if (selected) Color.White else ClubGoldBright.copy(alpha = 0.35f),
                                RoundedCornerShape(12.dp)
                            )
                            .clickable { customAmountText = amt.toString() }
                            .testTag("lucky_pocket_amount_$amt"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = numFmt.format(amt),
                            color = if (selected) Color(0xFF3B0A0A) else Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = customAmountText,
                onValueChange = { raw ->
                    customAmountText = raw.filter { it.isDigit() }.take(7)
                },
                label = { Text("Custom amount", color = Color(0xFFFDE68A), fontSize = 11.sp) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedBorderColor = ClubGoldBright,
                    unfocusedBorderColor = ClubGoldBright.copy(alpha = 0.4f),
                    cursorColor = ClubGoldBright
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("lucky_pocket_custom_amount_input")
            )

            Spacer(modifier = Modifier.height(12.dp))

            // 2. Number of Recipients
            Text(
                text = "Number of Recipients",
                color = Color(0xFFFDE68A),
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                POCKET_RECIPIENT_PRESETS.forEach { count ->
                    val selected = selectedRecipients == count
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (selected) {
                                    Brush.horizontalGradient(listOf(ClubAmberGold, ClubGoldBright))
                                } else {
                                    Brush.horizontalGradient(listOf(Color(0x557F1D1D), Color(0x55450A0A)))
                                }
                            )
                            .border(
                                1.dp,
                                if (selected) Color.White else ClubGoldBright.copy(alpha = 0.35f),
                                RoundedCornerShape(12.dp)
                            )
                            .clickable { selectedRecipients = count }
                            .testTag("lucky_pocket_recipients_$count"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "$count people",
                            color = if (selected) Color(0xFF3B0A0A) else Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 3. Short message
            OutlinedTextField(
                value = messageText,
                onValueChange = { messageText = it.take(80) },
                label = { Text("Blessing / Message", color = Color(0xFFFDE68A), fontSize = 11.sp) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedBorderColor = ClubGoldBright,
                    unfocusedBorderColor = ClubGoldBright.copy(alpha = 0.4f),
                    cursorColor = ClubGoldBright
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("lucky_pocket_message_input")
            )

            if (parsedAmount > diamondBalance) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Need more coins? Tap here to open Recharge Store.",
                    color = Color(0xFFFCA5A5),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clickable {
                        onDismiss()
                        onOpenRecharge()
                    }
                )
            } else if (parsedAmount in 1 until selectedRecipients) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Enter at least $selectedRecipients diamonds (1 min per person).",
                    color = Color(0xFFFCA5A5),
                    fontSize = 11.sp
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Button(
                onClick = { onSubmitDrop(parsedAmount, selectedRecipients, messageText) },
                enabled = isValid && !isSubmitting,
                colors = ButtonDefaults.buttonColors(
                    containerColor = ClubGoldBright,
                    contentColor = Color(0xFF3B0A0A),
                    disabledContainerColor = Color(0xFF7F1D1D),
                    disabledContentColor = Color(0xFFCBD5E1)
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("lucky_pocket_submit_btn")
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(
                        color = Color(0xFF3B0A0A),
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(20.dp)
                    )
                } else {
                    Text(
                        text = "Drop ${if (parsedAmount > 0) numFmt.format(parsedAmount) else "0"} 💎 Lucky Pocket",
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.Black,
                        fontSize = 14.sp
                    )
                }
            }
        }
    }
}

/**
 * Festive "Tap to Open" golden Lucky Pocket grab modal & live claim summary list with Lucky Star highlight.
 */
@Composable
fun LuckyPocketGrabModal(
    pocket: LuckyPocketRecord,
    claims: List<LuckyPocketClaimRecord>,
    currentUid: String,
    isGrabbing: Boolean,
    grabbedAmount: Int?,
    onGrabClick: () -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler { onDismiss() }
    val numFmt = remember { NumberFormat.getIntegerInstance(Locale.US) }
    val alreadyClaimed = grabbedAmount != null || claims.any { it.userId == currentUid }
    val myAmount = grabbedAmount ?: claims.firstOrNull { it.userId == currentUid }?.amount
    val isFinished = !pocket.isActive
    val showTapToOpen = !alreadyClaimed && !isFinished

    val pulseTransition = rememberInfiniteTransition(label = "luckySealPulse")
    val sealScale by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.09f,
        animationSpec = infiniteRepeatable(
            animation = tween(720, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "sealScale"
    )
    val burstScale by animateFloatAsState(
        targetValue = if (isGrabbing) 1.18f else 1f,
        animationSpec = tween(260),
        label = "burstScale"
    )

    val senderAvatar = remember(pocket.pocketId) {
        AvatarVisual(
            initials = pocket.senderInitials.ifBlank { "VM" },
            gradientStart = Color(pocket.senderAvatarStartHex),
            gradientEnd = Color(pocket.senderAvatarEndHex),
            ringColor = ClubGoldBright
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xA6000000))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 360.dp)
                .scale(burstScale)
                .shadow(26.dp, RoundedCornerShape(26.dp), ambientColor = ClubGoldBright)
                .clip(RoundedCornerShape(26.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(CrimsonBright, CrimsonRich, CrimsonDeep)
                    )
                )
                .border(
                    2.dp,
                    Brush.linearGradient(listOf(ClubGoldBright, ClubAmberGold, ClubGoldBright)),
                    RoundedCornerShape(26.dp)
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .testTag("lucky_pocket_grab_modal")
                .padding(18.dp)
        ) {
            // Top close + status row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isFinished) Color(0x880F172A) else Color(0x99F59E0B))
                        .padding(horizontal = 9.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = if (isFinished) "Finished" else "${pocket.remainingCount}/${pocket.totalCount} left",
                        color = if (isFinished) Color(0xFFE2E8F0) else Color(0xFF2B0A00),
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Black
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("lucky_pocket_grab_close_btn")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Close Lucky Pocket",
                        tint = Color(0xFFFDE68A)
                    )
                }
            }

            UserAvatarCircle(avatar = senderAvatar, size = 56.dp, borderWidth = 2.5.dp)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "${pocket.senderName}'s Lucky Pocket",
                color = ClubGoldBright,
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 16.sp,
                textAlign = TextAlign.Center
            )
            Text(
                text = pocket.message,
                color = Color.White.copy(alpha = 0.92f),
                fontSize = 12.5.sp,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 3.dp, start = 12.dp, end = 12.dp)
            )

            Spacer(modifier = Modifier.height(14.dp))

            if (showTapToOpen) {
                // Big Golden Wax Seal "Tap to Open" animation button
                Box(
                    modifier = Modifier
                        .size(106.dp)
                        .scale(sealScale)
                        .shadow(16.dp, CircleShape, ambientColor = ClubGoldBright)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                listOf(Color(0xFFFFF7B2), ClubGoldBright, ClubAmberGold)
                            )
                        )
                        .border(3.dp, Color.White.copy(alpha = 0.9f), CircleShape)
                        .clickable(enabled = !isGrabbing) { onGrabClick() }
                        .testTag("lucky_pocket_tap_to_open_btn"),
                    contentAlignment = Alignment.Center
                ) {
                    if (isGrabbing) {
                        CircularProgressIndicator(
                            color = Color(0xFF450A0A),
                            strokeWidth = 3.dp,
                            modifier = Modifier.size(30.dp)
                        )
                    } else {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = Color(0xFF5A0F18),
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = "OPEN",
                                color = Color(0xFF450A0A),
                                fontFamily = OutfitFontFamily,
                                fontWeight = FontWeight.Black,
                                fontSize = 18.sp
                            )
                            Text(
                                text = "Tap to Open",
                                color = Color(0xFF7F1D1D),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Pool: ${numFmt.format(pocket.remainingDiamonds)} / ${numFmt.format(pocket.totalDiamonds)} 💎 left",
                    color = Color(0xFFFDE68A),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
            } else {
                // Result Banner
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0x661C0408))
                        .border(1.dp, ClubGoldBright.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                        .padding(vertical = 10.dp, horizontal = 12.dp)
                ) {
                    if (myAmount != null) {
                        Text(
                            text = "You grabbed",
                            color = Color(0xFFFDE68A),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "+${numFmt.format(myAmount)} 💎",
                            color = ClubGoldBright,
                            fontFamily = OutfitFontFamily,
                            fontWeight = FontWeight.Black,
                            fontSize = 26.sp,
                            modifier = Modifier.testTag("lucky_pocket_claimed_amount")
                        )
                    } else {
                        Text(
                            text = "All Lucky Pockets Claimed!",
                            color = Color(0xFFFDE68A),
                            fontFamily = OutfitFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }
                    Text(
                        text = "${pocket.totalCount - pocket.remainingCount}/${pocket.totalCount} claimed • ${numFmt.format(pocket.totalDiamonds)} 💎 total",
                        color = Color(0xFFFECACA),
                        fontSize = 11.sp
                    )
                }
            }

            // Live Claims Summary List + "Lucky Star" Highlight
            if (claims.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Who Grabbed (${claims.size})",
                        color = Color(0xFFFDE68A),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    if (isFinished && pocket.topClaimerName.isNotBlank()) {
                        Text(
                            text = "⭐ Lucky Star: ${pocket.topClaimerName.substringBefore(" ")}",
                            color = ClubGoldBright,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 185.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0x55190306)),
                    contentPadding = PaddingValues(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(claims, key = { it.userId }) { claim ->
                        val isLuckyStar = (isFinished || claims.size > 1) &&
                            claim.userId == pocket.topClaimerUid && pocket.topClaimAmount > 0
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (isLuckyStar) Color(0x44F59E0B) else Color(0x33FFFFFF)
                                )
                                .border(
                                    width = if (isLuckyStar) 1.dp else 0.dp,
                                    color = if (isLuckyStar) ClubGoldBright else Color.Transparent,
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            UserAvatarCircle(
                                avatar = AvatarVisual(
                                    initials = claim.initials.ifBlank { "VM" },
                                    gradientStart = Color(claim.avatarStartHex),
                                    gradientEnd = Color(claim.avatarEndHex),
                                    ringColor = if (isLuckyStar) ClubGoldBright else Color(0xFF60A5FA)
                                ),
                                size = 30.dp,
                                borderWidth = 1.5.dp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (claim.userId == currentUid) "${claim.nickname} (You)" else claim.nickname,
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (isLuckyStar) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Filled.EmojiEvents,
                                            contentDescription = "Lucky Star",
                                            tint = ClubGoldBright,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Spacer(modifier = Modifier.width(3.dp))
                                        Text(
                                            text = "Lucky Star",
                                            color = ClubGoldBright,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }
                            }
                            Text(
                                text = "+${numFmt.format(claim.amount)} 💎",
                                color = if (isLuckyStar) ClubGoldBright else Color(0xFFFDE68A),
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }
        }
    }
}
