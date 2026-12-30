package com.example.ui.overlays

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CoinRechargeRepository
import com.example.data.NobilityStateRecord
import com.example.data.OFFICIAL_SVIP_TIERS
import com.example.data.PaymentConfigRecord
import com.example.data.SvipOrderRecord
import com.example.data.SvipTierSpec
import com.example.data.UserProfile
import com.example.data.svipTierForLevel
import com.example.ui.components.NobilityCenterPanel
import com.example.ui.components.SvipAvatarFrame
import com.example.ui.components.SvipBadgePill
import com.example.ui.components.svipEntryShowcaseMeta
import com.example.ui.theme.ClubGoldBright
import com.example.ui.theme.OutfitFontFamily
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val SvipBgDark = Color(0xFF0A0D16)
private val SvipCardDark = Color(0xFF141826)
private val SvipCardBorder = Color(0xFF2D354C)
private val SvipTextMuted = Color(0xFF94A3B8)

/**
 * Dark-gold SVIP Privilege Center modal displaying all 10 unlockable tiers (SVIP 1..10)
 * with exact INR pricing, Paytm Merchant UPI Dynamic QR checkout, and 12-digit UTR proof submission.
 */
@Composable
fun SvipPrivilegeStoreModal(
    currentUser: UserProfile,
    currentSvipLevel: Int,
    paymentConfig: PaymentConfigRecord,
    myOrders: List<SvipOrderRecord>,
    isBusy: Boolean,
    onSubmitOrder: (tier: SvipTierSpec, utr: String, onSuccess: () -> Unit) -> Unit,
    onExternalPaymentLaunching: () -> Unit,
    onCopyToast: (String) -> Unit,
    onPreviewEntry: (Int) -> Unit = {},
    myNobility: NobilityStateRecord = NobilityStateRecord(),
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val inrFmt = remember { NumberFormat.getIntegerInstance(Locale("en", "IN")) }
    var activeTab by remember { mutableIntStateOf(0) } // 0 = Tiers, 1 = Nobel, 2 = My Orders
    var focusedLevel by remember { mutableIntStateOf(currentSvipLevel.coerceIn(1, 10)) }
    var selectedTier by remember { mutableStateOf<SvipTierSpec?>(null) }

    BackHandler {
        if (selectedTier != null) {
            selectedTier = null
        } else {
            onDismiss()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xD004060D))
            .clickable(onClick = onDismiss)
            .padding(horizontal = 12.dp, vertical = 20.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .heightIn(max = 760.dp)
                .clip(RoundedCornerShape(26.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF1A1610), SvipBgDark, Color(0xFF0E1220))
                    )
                )
                .border(1.5.dp, ClubGoldBright.copy(alpha = 0.65f), RoundedCornerShape(26.dp))
                .clickable(enabled = false) {}
                .padding(bottom = 14.dp)
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color(0xFF2B200D), Color(0xFF191522), Color(0xFF2B200D))
                        )
                    )
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (selectedTier != null) {
                    IconButton(
                        onClick = { selectedTier = null },
                        modifier = Modifier.testTag("svip_checkout_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back to SVIP tiers",
                            tint = ClubGoldBright
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(ClubGoldBright.copy(alpha = 0.18f))
                            .border(1.dp, ClubGoldBright, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WorkspacePremium,
                            contentDescription = "SVIP Privilege Center",
                            tint = ClubGoldBright,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (selectedTier != null) "Buy ${selectedTier!!.label}" else "SVIP Privilege Center",
                        color = ClubGoldBright,
                        fontFamily = OutfitFontFamily,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = if (selectedTier != null) {
                            "Paytm UPI • Exact Amount ₹${inrFmt.format(selectedTier!!.priceInr)}"
                        } else {
                            "Royal badges, glowing frames, entry banners & seat shields"
                        },
                        color = SvipTextMuted,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("svip_store_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close SVIP store",
                        tint = Color.White
                    )
                }
            }

            // Body content
            AnimatedContent(
                targetState = selectedTier,
                label = "svip_modal_content"
            ) { checkoutTier ->
                if (checkoutTier != null) {
                    SvipUpiCheckoutView(
                        tier = checkoutTier,
                        currentUser = currentUser,
                        paymentConfig = paymentConfig,
                        isBusy = isBusy,
                        inrFmt = inrFmt,
                        context = context,
                        onExternalPaymentLaunching = onExternalPaymentLaunching,
                        onCopyToast = onCopyToast,
                        onSubmit = { utr ->
                            onSubmitOrder(checkoutTier, utr) {
                                selectedTier = null
                                activeTab = 1
                            }
                        }
                    )
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                    ) {
                        // Current User SVIP status banner
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color(0xFF191D2D))
                                .border(1.dp, ClubGoldBright.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SvipAvatarFrame(
                                avatar = currentUser.avatar,
                                svipLevel = currentSvipLevel,
                                size = 42.dp
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = currentUser.name,
                                        color = Color.White,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (currentSvipLevel > 0) {
                                        SvipBadgePill(level = currentSvipLevel, compact = true)
                                    }
                                }
                                Text(
                                    text = if (currentSvipLevel > 0) {
                                        "Active: ${svipTierForLevel(currentSvipLevel)?.title ?: "SVIP $currentSvipLevel"}"
                                    } else {
                                        "Standard Member • Unlock SVIP 1–10"
                                    },
                                    color = if (currentSvipLevel > 0) ClubGoldBright else SvipTextMuted,
                                    fontSize = 11.sp
                                )
                            }
                            if (currentUser.numericId.isNotBlank()) {
                                OutlinedButton(
                                    onClick = {
                                        copyToClipboard(context, "User ID", currentUser.numericId)
                                        onCopyToast("Copied User ID: ${currentUser.numericId}")
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                    modifier = Modifier.testTag("svip_copy_my_uid_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ContentCopy,
                                        contentDescription = "Copy User ID",
                                        tint = ClubGoldBright,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = currentUser.numericId,
                                        color = ClubGoldBright,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        // Sub-tabs: SVIP Tiers | Nobel | My Orders
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SvipTabChip(
                                label = "SVIP 1–10",
                                selected = activeTab == 0,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("svip_tab_tiers"),
                                onClick = { activeTab = 0 }
                            )
                            SvipTabChip(
                                label = "👑 Nobel",
                                selected = activeTab == 1,
                                modifier = Modifier
                                    .weight(0.95f)
                                    .testTag("svip_tab_nobel"),
                                onClick = { activeTab = 1 }
                            )
                            SvipTabChip(
                                label = "Orders (${myOrders.size})",
                                selected = activeTab == 2,
                                modifier = Modifier
                                    .weight(0.95f)
                                    .testTag("svip_tab_orders"),
                                onClick = { activeTab = 2 }
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        if (activeTab == 0) {
                            val focusedTier = remember(focusedLevel) {
                                OFFICIAL_SVIP_TIERS.firstOrNull { it.level == focusedLevel } ?: OFFICIAL_SVIP_TIERS.first()
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .verticalScroll(rememberScrollState())
                                    .padding(horizontal = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                // IMO-Style SVIP 1 to SVIP 10 Horizontal Tier Tabs
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    OFFICIAL_SVIP_TIERS.forEach { tier ->
                                        val isSel = tier.level == focusedTier.level
                                        val tabMeta = remember(tier.level) { svipEntryShowcaseMeta(tier.level) }
                                        Box(
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(
                                                    if (isSel) {
                                                        Brush.horizontalGradient(listOf(tabMeta.bannerDark, tabMeta.bannerMid))
                                                    } else {
                                                        Brush.horizontalGradient(listOf(SvipCardDark, SvipCardDark))
                                                    }
                                                )
                                                .border(
                                                    width = if (isSel) 1.6.dp else 1.dp,
                                                    color = if (isSel) tabMeta.bannerRim else SvipCardBorder,
                                                    shape = RoundedCornerShape(12.dp)
                                                )
                                                .clickable { focusedLevel = tier.level }
                                                .padding(horizontal = 12.dp, vertical = 10.dp)
                                                .testTag("svip_level_tab_${tier.level}"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "SVIP ${tier.level}",
                                                color = if (isSel) tabMeta.bannerRim else Color(0xFFCBD5E1),
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }

                                // Featured Selected SVIP Creature Card with Entry Effect Preview
                                SvipTierCard(
                                    tier = focusedTier,
                                    isCurrentOrOwned = currentSvipLevel >= focusedTier.level,
                                    isExactCurrent = currentSvipLevel == focusedTier.level,
                                    inrFmt = inrFmt,
                                    featured = true,
                                    onPreviewEntryClick = { onPreviewEntry(focusedTier.level) },
                                    onBuyClick = { selectedTier = focusedTier }
                                )

                                Text(
                                    text = "ALL SVIP 1–10 TIERS",
                                    color = SvipTextMuted,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp,
                                    modifier = Modifier.padding(top = 4.dp)
                                )

                                OFFICIAL_SVIP_TIERS.forEach { tier ->
                                    if (tier.level != focusedTier.level) {
                                        SvipTierCard(
                                            tier = tier,
                                            isCurrentOrOwned = currentSvipLevel >= tier.level,
                                            isExactCurrent = currentSvipLevel == tier.level,
                                            inrFmt = inrFmt,
                                            featured = false,
                                            onPreviewEntryClick = {
                                                focusedLevel = tier.level
                                                onPreviewEntry(tier.level)
                                            },
                                            onBuyClick = { selectedTier = tier }
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                            }
                        } else if (activeTab == 1) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .verticalScroll(rememberScrollState())
                                    .padding(horizontal = 16.dp)
                            ) {
                                NobilityCenterPanel(
                                    nobility = myNobility,
                                    currentUser = currentUser
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                            }
                        } else {
                            SvipMyOrdersView(
                                orders = myOrders,
                                inrFmt = inrFmt,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .verticalScroll(rememberScrollState())
                                    .padding(horizontal = 16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SvipTabChip(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) ClubGoldBright.copy(alpha = 0.2f) else SvipCardDark)
            .border(
                1.dp,
                if (selected) ClubGoldBright else SvipCardBorder,
                RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (selected) ClubGoldBright else Color.White,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun SvipTierCard(
    tier: SvipTierSpec,
    isCurrentOrOwned: Boolean,
    isExactCurrent: Boolean,
    inrFmt: NumberFormat,
    featured: Boolean = false,
    onPreviewEntryClick: () -> Unit,
    onBuyClick: () -> Unit
) {
    val entryMeta = remember(tier.level) { svipEntryShowcaseMeta(tier.level) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(
                Brush.verticalGradient(
                    listOf(
                        entryMeta.bannerDark.copy(alpha = 0.96f),
                        Color(0xFF101320),
                        entryMeta.bannerMid.copy(alpha = 0.34f)
                    )
                )
            )
            .border(
                width = if (featured || isExactCurrent) 2.dp else 1.2.dp,
                color = if (featured || isExactCurrent) entryMeta.bannerRim else tier.glowColor.copy(alpha = 0.55f),
                shape = RoundedCornerShape(20.dp)
            )
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        if (featured) {
            // Hero creature showcase preview art for the active SVIP tab
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF040508))
                    .border(1.dp, entryMeta.bannerRim.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                    .clickable(onClick = onPreviewEntryClick),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = entryMeta.creatureResId),
                    contentDescription = "${tier.title} mythical creature artwork",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                ) {
                    SvipBadgePill(level = tier.level)
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 8.dp)
                        .clip(RoundedCornerShape(99.dp))
                        .background(entryMeta.bannerDark.copy(alpha = 0.9f))
                        .border(1.dp, entryMeta.bannerRim, RoundedCornerShape(99.dp))
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "${tier.title} • Tap to replay",
                        color = entryMeta.bannerRim,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (!featured) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF050608))
                        .border(1.dp, entryMeta.bannerRim.copy(alpha = 0.65f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = entryMeta.creatureResId),
                        contentDescription = tier.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (!featured) {
                        SvipBadgePill(level = tier.level, compact = true)
                    }
                    Text(
                        text = tier.title,
                        color = Color.White,
                        fontFamily = OutfitFontFamily,
                        fontSize = if (featured) 16.sp else 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = if (tier.level == 1) {
                        "SVIP 1 • ${entryMeta.subtitle}"
                    } else {
                        "SVIP ${tier.level} • ${entryMeta.subtitle}"
                    },
                    color = entryMeta.secondary.copy(alpha = 0.88f),
                    fontSize = 10.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "₹${inrFmt.format(tier.priceInr)}",
                    color = ClubGoldBright,
                    fontFamily = OutfitFontFamily,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                if (isExactCurrent) {
                    Text(
                        text = "ACTIVE",
                        color = Color(0xFF4ADE80),
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            tier.perks.forEach { perk ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (perk.contains("shield", ignoreCase = true)) {
                            Icons.Rounded.Shield
                        } else {
                            Icons.Rounded.Verified
                        },
                        contentDescription = null,
                        tint = entryMeta.bannerRim,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = perk,
                        color = Color(0xFFE2E8F0),
                        fontSize = 11.5.sp
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onPreviewEntryClick,
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("preview_svip_${tier.level}_entry_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = "Entry Effect Preview for ${tier.label}",
                    tint = entryMeta.bannerRim,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(3.dp))
                Text(
                    text = if (featured) "Entry Effect Preview" else "Preview",
                    color = entryMeta.secondary,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }

            Button(
                onClick = onBuyClick,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isCurrentOrOwned) Color(0xFF283450) else ClubGoldBright,
                    contentColor = if (isCurrentOrOwned) Color.White else Color(0xFF1A1204)
                ),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("buy_svip_${tier.level}_button")
            ) {
                Icon(
                    imageVector = if (isExactCurrent) Icons.Rounded.CheckCircle else Icons.Rounded.WorkspacePremium,
                    contentDescription = null,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = when {
                        isExactCurrent -> "Renew — ₹${inrFmt.format(tier.priceInr)}"
                        isCurrentOrOwned -> "Unlock — ₹${inrFmt.format(tier.priceInr)}"
                        else -> "Buy — ₹${inrFmt.format(tier.priceInr)}"
                    },
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun SvipUpiCheckoutView(
    tier: SvipTierSpec,
    currentUser: UserProfile,
    paymentConfig: PaymentConfigRecord,
    isBusy: Boolean,
    inrFmt: NumberFormat,
    context: Context,
    onExternalPaymentLaunching: () -> Unit,
    onCopyToast: (String) -> Unit,
    onSubmit: (utr: String) -> Unit
) {
    val upiId = paymentConfig.upiId.trim().ifBlank { CoinRechargeRepository.DEFAULT_UPI_ID }
    val merchantName = paymentConfig.merchantName.trim().ifBlank { CoinRechargeRepository.DEFAULT_MERCHANT_NAME }
    val upiUri = remember(upiId, merchantName, tier.level, tier.priceInr) {
        CoinRechargeRepository.buildUpiPaymentUri(
            upiId = upiId,
            merchantName = merchantName,
            amountInr = tier.priceInr,
            note = "SVIP${tier.level}"
        )
    }
    var utrInput by remember(tier.level) { mutableStateOf("") }
    val utrValid = CoinRechargeRepository.isValidUtr(utrInput)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Tier summary card
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(SvipCardDark)
                .border(1.dp, tier.glowColor.copy(alpha = 0.65f), RoundedCornerShape(16.dp))
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SvipBadgePill(level = tier.level)
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tier.title,
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Account ID: ${currentUser.numericId.ifBlank { currentUser.id.take(8) }}",
                    color = SvipTextMuted,
                    fontSize = 11.sp
                )
            }
            Text(
                text = "₹${inrFmt.format(tier.priceInr)}",
                color = ClubGoldBright,
                fontFamily = OutfitFontFamily,
                fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }

        // Dynamic UPI QR Code Card (reused from CoinRechargeStoreModal)
        UpiQrCodeCard(
            upiUri = upiUri,
            merchantName = merchantName,
            upiId = upiId,
            amountInr = tier.priceInr,
            inrFmt = inrFmt
        )

        // Direct UPI launch + Copy UPI ID
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = {
                    onExternalPaymentLaunching()
                    runCatching {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(upiUri)).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        context.startActivity(intent)
                    }.onFailure {
                        onCopyToast("No UPI app detected — scan the QR or copy UPI ID.")
                    }
                },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF00BAF2),
                    contentColor = Color(0xFF04131D)
                ),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("svip_open_upi_app_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.OpenInNew,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Pay via UPI App",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            OutlinedButton(
                onClick = {
                    copyToClipboard(context, "Merchant UPI ID", upiId)
                    onCopyToast("Copied UPI ID: $upiId")
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("svip_copy_upi_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.ContentCopy,
                    contentDescription = "Copy UPI ID",
                    tint = ClubGoldBright,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = "Copy UPI",
                    color = ClubGoldBright,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Text(
            text = "UPI ID: $upiId • Note: SVIP${tier.level}",
            color = SvipTextMuted,
            fontSize = 11.sp
        )

        // 12-Digit UTR submission
        OutlinedTextField(
            value = utrInput,
            onValueChange = { raw -> utrInput = raw.filter { it.isDigit() }.take(12) },
            label = { Text("12-Digit UTR / Transaction Ref No.") },
            placeholder = { Text("e.g. 412345678901") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = ClubGoldBright,
                unfocusedBorderColor = SvipCardBorder,
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                focusedLabelColor = ClubGoldBright,
                unfocusedLabelColor = SvipTextMuted
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("svip_utr_input")
        )

        Button(
            onClick = { onSubmit(utrInput) },
            enabled = utrValid && !isBusy,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = ClubGoldBright,
                contentColor = Color(0xFF1A1204)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 50.dp)
                .testTag("svip_submit_utr_button")
        ) {
            if (isBusy) {
                CircularProgressIndicator(
                    color = Color(0xFF1A1204),
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(18.dp)
                )
            } else {
                Text(
                    text = "Submit ${tier.label} Payment Proof",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
        Text(
            text = "Super Admin verifies your 12-digit UTR and activates ${tier.label} right away.",
            color = SvipTextMuted,
            fontSize = 11.sp
        )
        Spacer(modifier = Modifier.height(6.dp))
    }
}

@Composable
private fun SvipMyOrdersView(
    orders: List<SvipOrderRecord>,
    inrFmt: NumberFormat,
    modifier: Modifier = Modifier
) {
    val timeFmt = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.US) }
    if (orders.isEmpty()) {
        Box(
            modifier = modifier
                .clip(RoundedCornerShape(16.dp))
                .background(SvipCardDark)
                .border(1.dp, SvipCardBorder, RoundedCornerShape(16.dp))
                .padding(26.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Rounded.ReceiptLong,
                    contentDescription = null,
                    tint = SvipTextMuted,
                    modifier = Modifier.size(32.dp)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "No SVIP orders yet",
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Choose any SVIP 1–10 tier to unlock royal privileges.",
                    color = SvipTextMuted,
                    fontSize = 11.5.sp
                )
            }
        }
        return
    }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        orders.forEach { order ->
            val (badgeColor, badgeBg) = when (order.status) {
                "approved" -> Color(0xFF4ADE80) to Color(0xFF16A34A).copy(alpha = 0.2f)
                "rejected" -> Color(0xFFF87171) to Color(0xFFDC2626).copy(alpha = 0.2f)
                else -> Color(0xFFFACC15) to Color(0xFFCA8A04).copy(alpha = 0.2f)
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(SvipCardDark)
                    .border(1.dp, SvipCardBorder, RoundedCornerShape(14.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SvipBadgePill(level = order.svipLevel, compact = true)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "₹${inrFmt.format(order.amountINR)}",
                        color = ClubGoldBright,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = order.status.uppercase(Locale.US),
                        color = badgeColor,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(99.dp))
                            .background(badgeBg)
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Text(
                    text = "UTR: ${order.paymentRef}",
                    color = Color(0xFFE2E8F0),
                    fontSize = 11.5.sp
                )
                if (order.createdAtMs > 0L) {
                    Text(
                        text = timeFmt.format(Date(order.createdAtMs)),
                        color = SvipTextMuted,
                        fontSize = 10.sp
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
    }
}

private fun copyToClipboard(context: Context, label: String, value: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    cm.setPrimaryClip(ClipData.newPlainText(label, value))
}
