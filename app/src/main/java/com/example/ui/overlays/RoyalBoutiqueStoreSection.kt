package com.example.ui.overlays

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AvatarVisual
import com.example.data.OFFICIAL_ROOM_BACKGROUND_THEMES
import com.example.data.OFFICIAL_VIP_AVATAR_FRAMES
import com.example.data.RoomBackgroundThemeSpec
import com.example.data.SECONDARY_RESELLER_AVATAR_FRAME
import com.example.data.SECONDARY_RESELLER_FRAME_ID
import com.example.data.UserFrameInventory
import com.example.data.UserThemeInventory
import com.example.data.VipAvatarFrameSpec
import com.example.data.formatBoutiqueDiamonds
import com.example.data.vipAvatarFrameById
import com.example.ui.components.VipEquippedAvatarFrame
import com.example.ui.components.drawRoomLuxuryBackdrop
import com.example.ui.theme.OutfitFontFamily

private val BoutiqueObsidian = Color(0xFF0D0D12)
private val BoutiqueCard = Color(0xFF15151F)
private val BoutiqueGold = Color(0xFFF5C451)
private val BoutiqueGoldBright = Color(0xFFFFE58F)

/**
 * Reusable Royal Boutique / Style Store panel with Avatar Frames (6 animated metallic frames)
 * and Room Background Themes (5 luxury dark-mode backdrops) in DREAM WORLD dark-obsidian & gold.
 */
@Composable
fun RoyalBoutiqueStorePanel(
    userAvatar: AvatarVisual,
    userSvipLevel: Int,
    currentDiamonds: Int,
    equippedFrameId: String,
    activeRoomThemeId: String,
    frameInventory: UserFrameInventory,
    themeInventory: UserThemeInventory,
    canManageRoomTheme: Boolean,
    isBusy: Boolean,
    initialSection: Int = 0, // 0 = Avatar Frames, 1 = Room Themes
    onPurchaseFrame: (VipAvatarFrameSpec, Boolean) -> Unit,
    onEquipFrame: (String) -> Unit,
    onPurchaseRoomTheme: (RoomBackgroundThemeSpec, Boolean) -> Unit,
    onApplyRoomTheme: (String) -> Unit,
    isOfficialReseller: Boolean = false,
    modifier: Modifier = Modifier
) {
    var activeSection by remember(initialSection) { mutableIntStateOf(initialSection.coerceIn(0, 1)) }
    var isPermanentSelected by remember { mutableStateOf(false) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Boutique Header Banner
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(
                    Brush.horizontalGradient(listOf(Color(0xFF281D09), BoutiqueObsidian))
                )
                .border(1.dp, BoutiqueGold.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "👑 Royal Boutique • Style Store",
                    color = BoutiqueGoldBright,
                    fontFamily = OutfitFontFamily,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "Animated mic frames & luxury room backdrops",
                    color = Color(0xFFB4B4C7),
                    fontSize = 11.sp
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(99.dp))
                    .background(Color(0xAA0D0D12))
                    .border(0.8.dp, BoutiqueGold.copy(alpha = 0.6f), RoundedCornerShape(99.dp))
                    .padding(horizontal = 9.dp, vertical = 4.dp)
            ) {
                Text(text = "💎", fontSize = 11.sp)
                Spacer(modifier = Modifier.width(3.dp))
                Text(
                    text = formatBoutiqueDiamonds(currentDiamonds.toLong()),
                    color = BoutiqueGoldBright,
                    fontFamily = OutfitFontFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }

        // Sub-tabs: Avatar Frames / Room Themes
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFF14141D))
                .border(1.dp, Color(0xFF272736), RoundedCornerShape(14.dp))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            BoutiqueTabPill(
                label = "Avatar Frames",
                icon = Icons.Filled.AutoAwesome,
                selected = activeSection == 0,
                onClick = { activeSection = 0 },
                tag = "boutique_tab_frames",
                modifier = Modifier.weight(1f)
            )
            BoutiqueTabPill(
                label = "Room Themes",
                icon = Icons.Filled.Wallpaper,
                selected = activeSection == 1,
                onClick = { activeSection = 1 },
                tag = "boutique_tab_themes",
                modifier = Modifier.weight(1f)
            )
        }

        // Duration Selector: 30-Day vs Permanent
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Duration:",
                color = Color(0xFF9CA3AF),
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold
            )
            DurationChip(
                label = "30 Days",
                selected = !isPermanentSelected,
                onClick = { isPermanentSelected = false },
                tag = "boutique_duration_30d"
            )
            DurationChip(
                label = "Permanent (2×)",
                selected = isPermanentSelected,
                onClick = { isPermanentSelected = true },
                tag = "boutique_duration_perm"
            )
        }

        if (activeSection == 0) {
            // Option to unequip custom frame cleanly
            if (equippedFrameId.isNotBlank()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF181822))
                        .border(0.8.dp, BoutiqueGold.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Equipped: ${vipAvatarFrameById(equippedFrameId)?.name ?: equippedFrameId}",
                        color = BoutiqueGoldBright,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    OutlinedButton(
                        onClick = { onEquipFrame("") },
                        enabled = !isBusy,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("boutique_unequip_frame_btn")
                    ) {
                        Text("Remove", color = Color(0xFFE5E7EB), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (isOfficialReseller || frameInventory.isOwnedAndActive(SECONDARY_RESELLER_FRAME_ID)) {
                VipAvatarFrameShopCard(
                    frame = SECONDARY_RESELLER_AVATAR_FRAME,
                    userAvatar = userAvatar,
                    userSvipLevel = userSvipLevel,
                    priceDiamonds = 0L,
                    durationLabel = "Exclusive",
                    isOwned = true,
                    isEquipped = equippedFrameId == SECONDARY_RESELLER_FRAME_ID,
                    expiryLabel = "Exclusive • Official Seller",
                    canAfford = true,
                    isBusy = isBusy,
                    onBuy = {},
                    onEquip = { onEquipFrame(SECONDARY_RESELLER_FRAME_ID) }
                )
            }

            OFFICIAL_VIP_AVATAR_FRAMES.forEach { frame ->
                val isOwned = frameInventory.isOwnedAndActive(frame.id)
                val isEquipped = equippedFrameId == frame.id
                val expiryText = frameInventory.expiryLabel(frame.id)
                val price = if (isPermanentSelected) frame.pricePermanentDiamonds else frame.price30DayDiamonds
                VipAvatarFrameShopCard(
                    frame = frame,
                    userAvatar = userAvatar,
                    userSvipLevel = userSvipLevel,
                    priceDiamonds = price,
                    durationLabel = if (isPermanentSelected) "Permanent" else "30 Days",
                    isOwned = isOwned,
                    isEquipped = isEquipped,
                    expiryLabel = expiryText,
                    canAfford = currentDiamonds.toLong() >= price,
                    isBusy = isBusy,
                    onBuy = { onPurchaseFrame(frame, isPermanentSelected) },
                    onEquip = { onEquipFrame(frame.id) }
                )
            }
        } else {
            if (!canManageRoomTheme) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF1F160A))
                        .border(0.8.dp, BoutiqueGold.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                        .padding(10.dp)
                ) {
                    Text(
                        text = "Tip: Purchase themes to own them permanently or for 30 days. Room Host or Super Admin can apply an owned backdrop to the active room.",
                        color = BoutiqueGoldBright,
                        fontSize = 11.sp
                    )
                }
            }

            OFFICIAL_ROOM_BACKGROUND_THEMES.forEach { themeSpec ->
                val isOwned = themeInventory.isOwnedAndActive(themeSpec.id)
                val isApplied = activeRoomThemeId == themeSpec.id
                val expiryText = themeInventory.expiryLabel(themeSpec.id)
                val price = if (isPermanentSelected) themeSpec.pricePermanentDiamonds else themeSpec.price30DayDiamonds
                RoomThemeShopCard(
                    themeSpec = themeSpec,
                    priceDiamonds = price,
                    durationLabel = if (isPermanentSelected) "Permanent" else "30 Days",
                    isOwned = isOwned,
                    isApplied = isApplied,
                    canManageRoomTheme = canManageRoomTheme,
                    expiryLabel = expiryText,
                    canAfford = currentDiamonds.toLong() >= price,
                    isBusy = isBusy,
                    onBuy = { onPurchaseRoomTheme(themeSpec, isPermanentSelected) },
                    onApply = { onApplyRoomTheme(themeSpec.id) }
                )
            }
        }
    }
}

@Composable
private fun BoutiqueTabPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    tag: String,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(40.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(
                if (selected) Brush.horizontalGradient(listOf(BoutiqueGold, Color(0xFFD9981F)))
                else Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
            )
            .clickable(onClick = onClick)
            .testTag(tag)
            .padding(horizontal = 8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) BoutiqueObsidian else Color(0xFF9CA3AF),
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            color = if (selected) BoutiqueObsidian else Color(0xFFD1D5DB),
            fontFamily = OutfitFontFamily,
            fontSize = 12.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1
        )
    }
}

@Composable
private fun DurationChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    tag: String
) {
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(99.dp))
            .background(if (selected) BoutiqueGold.copy(alpha = 0.2f) else Color(0xFF181822))
            .border(
                width = 1.dp,
                color = if (selected) BoutiqueGold else Color(0xFF2D2D3D),
                shape = RoundedCornerShape(99.dp)
            )
            .clickable(onClick = onClick)
            .testTag(tag)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (selected) BoutiqueGoldBright else Color(0xFF9CA3AF),
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun VipAvatarFrameShopCard(
    frame: VipAvatarFrameSpec,
    userAvatar: AvatarVisual,
    userSvipLevel: Int,
    priceDiamonds: Long,
    durationLabel: String,
    isOwned: Boolean,
    isEquipped: Boolean,
    expiryLabel: String,
    canAfford: Boolean,
    isBusy: Boolean,
    onBuy: () -> Unit,
    onEquip: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (isEquipped) 10.dp else 2.dp,
                shape = RoundedCornerShape(16.dp),
                ambientColor = frame.glowColor,
                spotColor = frame.glowColor
            )
            .clip(RoundedCornerShape(16.dp))
            .background(if (isEquipped) Color(0xFF211B0D) else BoutiqueCard)
            .border(
                width = if (isEquipped) 1.4.dp else 1.dp,
                color = if (isEquipped) BoutiqueGold else frame.primaryColor.copy(alpha = 0.42f),
                shape = RoundedCornerShape(16.dp)
            )
            .testTag("boutique_frame_card_${frame.id}")
            .padding(horizontal = 10.dp, vertical = 10.dp)
    ) {
        VipEquippedAvatarFrame(
            avatar = userAvatar,
            equippedFrameId = frame.id,
            svipLevel = userSvipLevel,
            size = 44.dp
        )

        Spacer(modifier = Modifier.width(10.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(text = frame.badgeIcon, fontSize = 12.sp)
                Text(
                    text = frame.name,
                    color = Color.White,
                    fontFamily = OutfitFontFamily,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = frame.subtitle,
                color = Color(0xFF9CA3AF),
                fontSize = 10.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(3.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (isOwned && expiryLabel.isNotBlank()) {
                    Text(
                        text = "Owned • $expiryLabel",
                        color = Color(0xFF34D399),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                } else {
                    Text(
                        text = "💎 ${formatBoutiqueDiamonds(priceDiamonds)} • $durationLabel",
                        color = BoutiqueGoldBright,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        when {
            isEquipped -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(BoutiqueGold.copy(alpha = 0.2f))
                        .border(1.dp, BoutiqueGold, RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 7.dp)
                ) {
                    Icon(Icons.Filled.Check, contentDescription = "Equipped", tint = BoutiqueGoldBright, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(3.dp))
                    Text("Active", color = BoutiqueGoldBright, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
            isOwned -> {
                Button(
                    onClick = onEquip,
                    enabled = !isBusy,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BoutiqueGold,
                        contentColor = BoutiqueObsidian
                    ),
                    modifier = Modifier.testTag("boutique_equip_frame_${frame.id}")
                ) {
                    Text("Equip", fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
            else -> {
                Button(
                    onClick = onBuy,
                    enabled = !isBusy && canAfford,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (canAfford) BoutiqueGold else Color(0xFF2B2B38),
                        contentColor = if (canAfford) BoutiqueObsidian else Color(0xFF6B7280)
                    ),
                    modifier = Modifier.testTag("boutique_buy_frame_${frame.id}")
                ) {
                    Text(if (canAfford) "Buy" else "Low", fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}

@Composable
private fun RoomThemeShopCard(
    themeSpec: RoomBackgroundThemeSpec,
    priceDiamonds: Long,
    durationLabel: String,
    isOwned: Boolean,
    isApplied: Boolean,
    canManageRoomTheme: Boolean,
    expiryLabel: String,
    canAfford: Boolean,
    isBusy: Boolean,
    onBuy: () -> Unit,
    onApply: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(if (isApplied) Color(0xFF211B0D) else BoutiqueCard)
            .border(
                width = if (isApplied) 1.4.dp else 1.dp,
                color = if (isApplied) BoutiqueGold else themeSpec.accentPrimary.copy(alpha = 0.42f),
                shape = RoundedCornerShape(16.dp)
            )
            .testTag("boutique_theme_card_${themeSpec.id}")
            .padding(10.dp)
    ) {
        // Live miniature backdrop preview swatch
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(12.dp))
                .border(1.dp, themeSpec.accentPrimary.copy(alpha = 0.65f), RoundedCornerShape(12.dp))
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawRoomLuxuryBackdrop(themeSpec = themeSpec, timeSec = 0.8f)
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(3.dp)
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(themeSpec.accentPrimary)
            )
        }

        Spacer(modifier = Modifier.width(10.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = themeSpec.name,
                color = Color.White,
                fontFamily = OutfitFontFamily,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = themeSpec.subtitle,
                color = Color(0xFF9CA3AF),
                fontSize = 10.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = when {
                    themeSpec.isDefaultFree -> "Default Free • Permanent"
                    isOwned && expiryLabel.isNotBlank() -> "Owned • $expiryLabel"
                    else -> "💎 ${formatBoutiqueDiamonds(priceDiamonds)} • $durationLabel"
                },
                color = if (isOwned || themeSpec.isDefaultFree) Color(0xFF34D399) else BoutiqueGoldBright,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        when {
            isApplied -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(BoutiqueGold.copy(alpha = 0.2f))
                        .border(1.dp, BoutiqueGold, RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 7.dp)
                ) {
                    Icon(Icons.Filled.Check, contentDescription = "Applied", tint = BoutiqueGoldBright, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(3.dp))
                    Text("Live", color = BoutiqueGoldBright, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
            isOwned -> {
                Button(
                    onClick = onApply,
                    enabled = !isBusy && canManageRoomTheme,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (canManageRoomTheme) BoutiqueGold else Color(0xFF2B2B38),
                        contentColor = if (canManageRoomTheme) BoutiqueObsidian else Color(0xFF9CA3AF)
                    ),
                    modifier = Modifier.testTag("boutique_apply_theme_${themeSpec.id}")
                ) {
                    Text(if (canManageRoomTheme) "Apply" else "Owned", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
            else -> {
                Button(
                    onClick = onBuy,
                    enabled = !isBusy && canAfford,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (canAfford) BoutiqueGold else Color(0xFF2B2B38),
                        contentColor = if (canAfford) BoutiqueObsidian else Color(0xFF6B7280)
                    ),
                    modifier = Modifier.testTag("boutique_buy_theme_${themeSpec.id}")
                ) {
                    Text(if (canAfford) "Buy" else "Low", fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}
