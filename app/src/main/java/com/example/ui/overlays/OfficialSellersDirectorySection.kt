package com.example.ui.overlays

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.GlobalPresenceRecord
import com.example.data.OfficialResellerRecord
import com.example.data.UserProfile
import com.example.data.resolveEffectiveFrameId
import com.example.ui.components.SecondaryResellerNamePlate
import com.example.ui.components.VipEquippedAvatarFrame
import com.example.ui.theme.ClubGoldBright
import com.example.ui.theme.ClubGreenOnline

/**
 * Verified "Official Sellers (Fast Recharge)" directory shown inside the Coin Store modal.
 * Super Admin is always pinned #1. One-tap "Message Seller" opens a 1-on-1 Message Request chat
 * pre-filled with the buyer's 7-digit ID.
 */
@Composable
fun OfficialSellersDirectorySection(
    sellers: List<OfficialResellerRecord>,
    onlinePresence: Map<String, GlobalPresenceRecord>,
    currentUid: String,
    myNumericId: String,
    onMessageSeller: (seller: UserProfile, prefillText: String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (sellers.isEmpty()) return

    val nowMs = System.currentTimeMillis()
    val prefillMessage = rememberPrefillMessage(myNumericId)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("official_sellers_directory_section"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Verified,
                    contentDescription = null,
                    tint = ClubGoldBright,
                    modifier = Modifier.size(17.dp)
                )
                Text(
                    text = "Official Sellers (Fast Recharge)",
                    color = ClubGoldBright,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = Color(0xFF1F1708),
                border = BorderStroke(0.8.dp, ClubGoldBright.copy(alpha = 0.5f))
            ) {
                Text(
                    text = "${sellers.size} Verified",
                    color = ClubGoldBright,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
        }

        sellers.forEachIndexed { index, seller ->
            val isOnline = onlinePresence[seller.userId]?.isEffectivelyOnline(nowMs) == true
            val isSelf = seller.userId == currentUid
            val profile = seller.toUserProfile()

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (seller.isSuperAdmin) Color(0xFF1D1609) else Color(0xFF14151F),
                border = BorderStroke(
                    width = if (seller.isSuperAdmin) 1.3.dp else 1.dp,
                    brush = Brush.horizontalGradient(
                        if (seller.isSuperAdmin) {
                            listOf(ClubGoldBright, Color(0xFFD97706), ClubGoldBright.copy(alpha = 0.6f))
                        } else {
                            listOf(ClubGoldBright.copy(alpha = 0.45f), Color(0xFF2B2C3E))
                        }
                    )
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("official_seller_card_${seller.userId}")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 11.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(contentAlignment = Alignment.BottomEnd) {
                        VipEquippedAvatarFrame(
                            avatar = profile.avatar,
                            equippedFrameId = resolveEffectiveFrameId(seller.equippedFrame, true),
                            svipLevel = seller.svipLevel,
                            size = 42.dp
                        )
                        Box(
                            modifier = Modifier
                                .offset(x = (-2).dp, y = (-2).dp)
                                .size(11.dp)
                                .clip(CircleShape)
                                .background(if (isOnline) ClubGreenOnline else Color(0xFF64748B))
                                .border(1.5.dp, Color(0xFF0D0D12), CircleShape)
                        )
                    }

                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = if (index == 0 && seller.isSuperAdmin) "#1 ${seller.nickname}" else seller.nickname,
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            SecondaryResellerNamePlate(compact = true)
                            if (seller.numericId.isNotBlank()) {
                                Text(
                                    text = "ID: ${seller.numericId}",
                                    color = ClubGoldBright,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Text(
                            text = if (isOnline) "Online now • Instant delivery" else seller.resellerTitle,
                            color = if (isOnline) Color(0xFF4ADE80) else Color(0xFF94A3B8),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (!isSelf) {
                        Button(
                            onClick = { onMessageSeller(profile, prefillMessage) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ClubGoldBright,
                                contentColor = Color(0xFF0D0D12)
                            ),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("message_seller_btn_${seller.userId}")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ChatBubbleOutline,
                                contentDescription = "Message Seller",
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Message",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFF2B220F),
                            border = BorderStroke(0.8.dp, ClubGoldBright.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = "You",
                                color = ClubGoldBright,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun rememberPrefillMessage(myNumericId: String): String {
    val idLabel = myNumericId.ifBlank { "[My 7-Digit ID]" }
    return "Hi! I want to buy Diamonds for my ID: $idLabel"
}
