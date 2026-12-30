package com.example.ui.overlays

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PersonRemove
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import com.example.data.AvatarVisual
import com.example.data.RoomBanRecord
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.RoomBackgroundThemeSpec
import com.example.data.StageLightingTheme
import com.example.data.UserProfile
import com.example.data.VipAvatarFrameSpec
import com.example.ui.components.ChangeRoomDpSheet
import com.example.ui.components.NobilityCrestBadge
import com.example.ui.components.RoomCoverImage
import com.example.ui.components.SvipAvatarFrame
import com.example.ui.components.SvipBadgePill
import com.example.ui.components.UserAvatarCircle
import com.example.ui.components.VipEquippedAvatarFrame
import com.example.ui.theme.ClubAmberGold
import com.example.ui.theme.ClubBluePrimary
import com.example.ui.theme.ClubGoldBright
import com.example.ui.theme.ClubGreenOnline
import com.example.ui.theme.ClubOrangePromo
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.StageBorderGlass
import com.example.viewmodel.VoiceClubUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RoomDetailsBottomSheet(
    uiState: VoiceClubUiState,
    onDismiss: () -> Unit,
    onCopyIdToast: (String) -> Unit,
    onSelectStageTheme: (StageLightingTheme) -> Unit,
    onUpdateRoomTitle: (String) -> Unit,
    onToggleSeatLock: (Int) -> Unit,
    onToggleHostMuteSeat: (Int) -> Unit,
    onClearChat: () -> Unit,
    onToggleJoined: () -> Unit,
    onSavePaymentConfig: (
        universalUrl: String,
        pack100Url: String,
        pack250Url: String,
        pack500Url: String,
        pack1000Url: String,
        pack5000Url: String,
        pack10000Url: String
    ) -> Unit = { _, _, _, _, _, _, _ -> },
    onApproveRechargeOrder: (String) -> Unit = {},
    onRejectRechargeOrder: (String) -> Unit = {},
    onDirectSellerTopUp: (String, Int, () -> Unit) -> Unit = { _, _, _ -> },
    onSaveUpiConfig: (upiId: String, merchantName: String) -> Unit = { _, _ -> },
    canEditRoomAvatar: Boolean = false,
    isUpdatingRoomDp: Boolean = false,
    onUpdateRoomAvatar: (String) -> Unit = {},
    onPhotoPickerLaunching: () -> Unit = {},
    onToggleFollowMember: (UserProfile) -> Unit = {},
    onMessageMember: (UserProfile) -> Unit = {},
    onPurchaseFrame: (VipAvatarFrameSpec, Boolean) -> Unit = { _, _ -> },
    onEquipFrame: (String) -> Unit = {},
    onPurchaseRoomTheme: (RoomBackgroundThemeSpec, Boolean) -> Unit = { _, _ -> },
    onApplyRoomTheme: (String) -> Unit = {},
    canModerateRoom: Boolean = false,
    superAdminUid: String = "",
    onUpdateRoomLockPin: (enable: Boolean, pin: String) -> Unit = { _, _ -> },
    onUnbanUser: (String) -> Unit = {},
    onKickMemberFromRoom: (UserProfile) -> Unit = {},
    onBanMemberFromRoom: (UserProfile) -> Unit = {},
    onOpenPkSetup: () -> Unit = {},
    onOpenFamiliesHub: () -> Unit = {},
    onOpenMemberProfile: (UserProfile) -> Unit = {}
) {
    BackHandler { onDismiss() }

    val clipboardManager = LocalClipboardManager.current
    var selectedTab by remember { mutableIntStateOf(0) } // 0=Room Details, 1=Event, 2=Member
    var showStoreThemes by remember { mutableStateOf(false) }
    var showManagementCenter by remember { mutableStateOf(false) }
    var showChangeRoomDpSheet by remember { mutableStateOf(false) }
    var titleDraft by remember(uiState.activeRoom.title) { mutableStateOf(uiState.activeRoom.title) }
    var pinDraft by remember(uiState.activeRoom.id, uiState.activeRoom.roomPin) {
        mutableStateOf(uiState.activeRoom.roomPin)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xAA050712))
            .imePadding()
            .clickable { onDismiss() },
        contentAlignment = Alignment.BottomCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.84f)
                .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                .background(Color(0xF5111526))
                .border(1.dp, StageBorderGlass, RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                .clickable(enabled = false) {}
                .navigationBarsPadding()
                .testTag("room_details_sheet")
        ) {
            // Warm Gradient Header
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF5C2C18), Color(0xFF281926), Color(0xFF111526))
                        )
                    )
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                // Top controls row: down chevron, settings gear, menu dots
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("room_details_close_btn")
                    ) {
                        Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Close", tint = Color.White)
                    }
                    Row {
                        IconButton(
                            onClick = { showManagementCenter = !showManagementCenter }
                        ) {
                            Icon(Icons.Filled.Settings, contentDescription = "Room Settings", tint = Color.White, modifier = Modifier.size(20.dp))
                        }
                        IconButton(
                            onClick = { showStoreThemes = !showStoreThemes }
                        ) {
                            Icon(Icons.Filled.MoreHoriz, contentDescription = "More", tint = Color.White, modifier = Modifier.size(22.dp))
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Room Square Thumbnail + Title + Copyable VoiceClub ID + Store pill
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .border(1.5.dp, ClubGoldBright.copy(alpha = 0.65f), RoundedCornerShape(16.dp))
                            .clickable(enabled = canEditRoomAvatar) { showChangeRoomDpSheet = true }
                            .testTag("room_details_avatar_btn")
                    ) {
                        RoomCoverImage(
                            roomAvatar = uiState.activeRoom.roomAvatar,
                            fallbackResId = uiState.activeRoom.coverResId,
                            contentDescription = if (canEditRoomAvatar) "Change Room Cover DP" else uiState.activeRoom.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        if (canEditRoomAvatar) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(3.dp)
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(ClubGoldBright)
                                    .border(1.dp, Color(0xFF111526), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.PhotoCamera,
                                    contentDescription = "Edit Room DP",
                                    tint = Color(0xFF1A1002),
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = uiState.activeRoom.title,
                            color = Color.White,
                            fontFamily = OutfitFontFamily,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0x55000000))
                                .clickable {
                                    val rid = uiState.activeRoom.displayRoomId
                                    clipboardManager.setText(AnnotatedString(rid))
                                    onCopyIdToast("Copied Room ID: $rid")
                                }
                                .testTag("copy_voiceclub_id_btn")
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "ID: ${uiState.activeRoom.displayRoomId}",
                                color = Color(0xFFE2E8F0),
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Icon(
                                imageVector = Icons.Filled.ContentCopy,
                                contentDescription = "Copy Room ID",
                                tint = ClubGoldBright,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }

                    // Store Pill Button -> Switches 3D Stage Lighting Theme
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(18.dp))
                            .background(
                                Brush.horizontalGradient(listOf(ClubOrangePromo, ClubAmberGold))
                            )
                            .clickable { showStoreThemes = !showStoreThemes }
                            .testTag("room_details_store_btn")
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Storefront,
                            contentDescription = "Stage Store",
                            tint = Color.White,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Store",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                // Expandable Royal Boutique Room Themes & Style Store Selector (Host & Super Admin)
                AnimatedVisibility(visible = showStoreThemes) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 360.dp)
                            .padding(top = 12.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xEE0D0D12))
                            .border(1.dp, ClubGoldBright.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                            .padding(12.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        RoyalBoutiqueStorePanel(
                            userAvatar = uiState.currentUser.avatar,
                            userSvipLevel = uiState.mySvipLevel,
                            currentDiamonds = uiState.diamonds,
                            equippedFrameId = uiState.currentUser.equippedFrame,
                            activeRoomThemeId = uiState.activeRoom.backgroundThemeId,
                            frameInventory = uiState.myFrameInventory,
                            themeInventory = uiState.myThemeInventory,
                            canManageRoomTheme = canEditRoomAvatar || uiState.isAdminUser,
                            isBusy = uiState.isBoutiqueBusy,
                            initialSection = 1,
                            onPurchaseFrame = onPurchaseFrame,
                            onEquipFrame = onEquipFrame,
                            onPurchaseRoomTheme = onPurchaseRoomTheme,
                            onApplyRoomTheme = onApplyRoomTheme
                        )
                    }
                }
            }

            // Tabs: Room Details, Event, Member
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                listOf("Room Details", "Event", "Member").forEachIndexed { idx, label ->
                    val active = selectedTab == idx
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clickable { selectedTab = idx }
                            .testTag("room_details_tab_$idx")
                    ) {
                        Text(
                            text = label,
                            color = if (active) Color.White else Color(0xFF94A3B8),
                            fontFamily = OutfitFontFamily,
                            fontWeight = if (active) FontWeight.ExtraBold else FontWeight.Medium,
                            fontSize = 14.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .width(28.dp)
                                .height(3.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(if (active) ClubGoldBright else Color.Transparent)
                        )
                    }
                }
            }

            // Scrollable Tab Body
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when (selectedTab) {
                    0 -> {
                        // Member's Group / Royal Family Card
                        val famLabel = uiState.myFamily?.let { "[${it.tag}] ${it.name}" } ?: "Explore Royal Families"
                        DetailsInfoRowCard(
                            icon = Icons.Filled.Groups,
                            iconTint = ClubGoldBright,
                            title = "Royal Family / Club",
                            trailingText = famLabel,
                            onClick = {
                                onDismiss()
                                onOpenFamiliesHub()
                            }
                        )

                        // Start PK Battle trigger for Room Host & Super Admin
                        if (canModerateRoom || uiState.isAdminUser) {
                            Button(
                                onClick = {
                                    onDismiss()
                                    onOpenPkSetup()
                                },
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFF991B1B),
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .border(
                                        1.2.dp,
                                        Brush.horizontalGradient(listOf(Color(0xFFEF4444), Color(0xFFF5C451))),
                                        RoundedCornerShape(16.dp)
                                    )
                                    .testTag("room_start_pk_btn")
                            ) {
                                Text(
                                    text = if (uiState.activePkBattle?.isActive(System.currentTimeMillis()) == true) {
                                        "⚔️ PK Battle Live — Launch New"
                                    } else {
                                        "⚔️ Start PK Battle (Crimson vs Gold)"
                                    },
                                    fontFamily = OutfitFontFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 13.5.sp
                                )
                            }
                        }

                        // Room Management Center (Expandable: Edit Room Title, Lock/Unlock Seats, Clear Chat)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color(0xFF1A2036))
                                .border(1.dp, StageBorderGlass, RoundedCornerShape(16.dp))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { showManagementCenter = !showManagementCenter }
                                    .testTag("room_management_center_row")
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, tint = Color(0xFF60A5FA), modifier = Modifier.size(22.dp))
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Room Management Center", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    Text("Edit title, lock/unlock pedestals, clear chat", color = Color(0xFF94A3B8), fontSize = 11.sp)
                                }
                                Icon(
                                    imageVector = if (showManagementCenter) Icons.Filled.KeyboardArrowDown else Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = Color(0xFF94A3B8)
                                )
                            }

                            AnimatedVisibility(visible = showManagementCenter) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedTextField(
                                            value = titleDraft,
                                            onValueChange = { titleDraft = it },
                                            singleLine = true,
                                            label = { Text("Room Title", color = Color(0xFF94A3B8), fontSize = 11.sp) },
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedTextColor = Color.White,
                                                unfocusedTextColor = Color.White,
                                                focusedBorderColor = ClubGoldBright,
                                                unfocusedBorderColor = StageBorderGlass
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("room_title_edit_input")
                                        )
                                        Button(
                                            onClick = { onUpdateRoomTitle(titleDraft) },
                                            shape = RoundedCornerShape(12.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = ClubBluePrimary),
                                            modifier = Modifier.testTag("room_title_save_btn")
                                        ) {
                                            Text("Save", fontWeight = FontWeight.Bold)
                                        }
                                    }

                                    if (canEditRoomAvatar) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(Color(0xFF12182B))
                                                .border(1.dp, ClubGoldBright.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                                                .clickable { showChangeRoomDpSheet = true }
                                                .testTag("mgmt_change_room_dp_row")
                                                .padding(10.dp)
                                        ) {
                                            RoomCoverImage(
                                                roomAvatar = uiState.activeRoom.roomAvatar,
                                                fallbackResId = uiState.activeRoom.coverResId,
                                                contentDescription = "Room Cover DP",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .size(44.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "Room Cover DP",
                                                    color = ClubGoldBright,
                                                    fontSize = 12.5.sp,
                                                    fontWeight = FontWeight.ExtraBold
                                                )
                                                Text(
                                                    text = if (uiState.activeRoom.roomAvatar.isNotBlank()) "Custom cover active • Tap to change" else "Upload a 400×400 cover photo",
                                                    color = Color(0xFF94A3B8),
                                                    fontSize = 10.5.sp
                                                )
                                            }
                                            Icon(
                                                imageVector = Icons.Filled.PhotoCamera,
                                                contentDescription = "Change Room DP",
                                                tint = ClubGoldBright,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }

                                    Text("Host Mute Occupied Seats (3D Gain + PeerJS)", color = Color(0xFFCBD5E1), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                    val occupiedSeats = uiState.seats.filter { it.occupant != null }
                                    if (occupiedSeats.isEmpty()) {
                                        Text(
                                            text = "No speakers on mic yet",
                                            color = Color(0xFF94A3B8),
                                            fontSize = 11.5.sp
                                        )
                                    } else {
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            occupiedSeats.forEach { seat ->
                                                val isMuted = seat.seatNumber in uiState.hostMutedSeats
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .background(if (isMuted) Color(0xFF7F1D1D) else Color(0xFF143326))
                                                        .border(
                                                            1.dp,
                                                            if (isMuted) Color(0xFFF87171) else ClubGreenOnline.copy(alpha = 0.6f),
                                                            RoundedCornerShape(10.dp)
                                                        )
                                                        .clickable { onToggleHostMuteSeat(seat.seatNumber) }
                                                        .testTag("mgmt_host_mute_seat_${seat.seatNumber}")
                                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = if (isMuted) Icons.Filled.MicOff else Icons.Filled.Mic,
                                                        contentDescription = null,
                                                        tint = if (isMuted) Color(0xFFFCA5A5) else ClubGreenOnline,
                                                        modifier = Modifier.size(13.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text(
                                                        text = "#${seat.seatNumber} ${seat.occupant?.name?.substringBefore(" ")}",
                                                        color = Color.White,
                                                        fontSize = 11.5.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    Text("Lock / Unlock Open Seats", color = Color(0xFFCBD5E1), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        uiState.seats.filter { it.occupant == null }.forEach { seat ->
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(if (seat.isLocked) Color(0xFF422006) else Color(0xFF1E293B))
                                                    .border(
                                                        1.dp,
                                                        if (seat.isLocked) ClubAmberGold else StageBorderGlass,
                                                        RoundedCornerShape(10.dp)
                                                    )
                                                    .clickable { onToggleSeatLock(seat.seatNumber) }
                                                    .testTag("mgmt_seat_lock_${seat.seatNumber}")
                                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                                            ) {
                                                Icon(
                                                    imageVector = if (seat.isLocked) Icons.Filled.Lock else Icons.Filled.LockOpen,
                                                    contentDescription = null,
                                                    tint = if (seat.isLocked) ClubGoldBright else ClubGreenOnline,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(
                                                    text = "Seat ${seat.seatNumber}",
                                                    color = Color.White,
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }

                                    // Room 4-Digit Password Lock Settings (Host / Room Owner / Super Admin)
                                    if (canModerateRoom) {
                                        val isRoomLocked = uiState.activeRoom.isPrivate
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(Color(0xFF0D0D12))
                                                .border(
                                                    1.dp,
                                                    if (isRoomLocked) Color(0xFFF5C451) else Color(0xFF2D2D3D),
                                                    RoundedCornerShape(14.dp)
                                                )
                                                .padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = if (isRoomLocked) Icons.Filled.Lock else Icons.Filled.LockOpen,
                                                        contentDescription = null,
                                                        tint = if (isRoomLocked) Color(0xFFF5C451) else ClubGreenOnline,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    Text(
                                                        text = "Room Lock / Password",
                                                        color = Color(0xFFF5C451),
                                                        fontSize = 12.5.sp,
                                                        fontWeight = FontWeight.ExtraBold
                                                    )
                                                }
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .background(if (isRoomLocked) Color(0xFF3A2A08) else Color(0xFF0F2F21))
                                                        .padding(horizontal = 8.dp, vertical = 2.dp)
                                                ) {
                                                    Text(
                                                        text = if (isRoomLocked) "LOCKED" else "OPEN",
                                                        color = if (isRoomLocked) ClubGoldBright else ClubGreenOnline,
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.ExtraBold
                                                    )
                                                }
                                            }
                                            Text(
                                                text = if (isRoomLocked)
                                                    "Active PIN: ${uiState.activeRoom.roomPin.ifBlank { "••••" }} • Non-hosts must enter this PIN to enter."
                                                else
                                                    "Set a 4-digit numeric PIN so only invited guests can enter.",
                                                color = Color(0xFFCBD5E1),
                                                fontSize = 11.sp
                                            )
                                            OutlinedTextField(
                                                value = pinDraft,
                                                onValueChange = { raw ->
                                                    pinDraft = raw.filter { it.isDigit() }.take(4)
                                                },
                                                label = { Text("4-Digit PIN", color = Color(0xFF94A3B8)) },
                                                placeholder = { Text("e.g. 1234", color = Color(0xFF64748B)) },
                                                singleLine = true,
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                                visualTransformation = PasswordVisualTransformation(),
                                                colors = OutlinedTextFieldDefaults.colors(
                                                    focusedTextColor = Color.White,
                                                    unfocusedTextColor = Color.White,
                                                    focusedBorderColor = Color(0xFFF5C451),
                                                    unfocusedBorderColor = Color(0xFF3B3B4D)
                                                ),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("mgmt_room_pin_input")
                                            )
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Button(
                                                    onClick = { onUpdateRoomLockPin(true, pinDraft) },
                                                    enabled = pinDraft.length == 4,
                                                    shape = RoundedCornerShape(12.dp),
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = Color(0xFFF5C451),
                                                        contentColor = Color(0xFF1A1000)
                                                    ),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(48.dp)
                                                        .testTag("mgmt_room_pin_save_btn")
                                                ) {
                                                    Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(modifier = Modifier.width(5.dp))
                                                    Text(
                                                        text = if (isRoomLocked) "Update PIN" else "Lock Room",
                                                        fontWeight = FontWeight.ExtraBold,
                                                        fontSize = 12.sp
                                                    )
                                                }
                                                if (isRoomLocked) {
                                                    Button(
                                                        onClick = {
                                                            pinDraft = ""
                                                            onUpdateRoomLockPin(false, "")
                                                        },
                                                        shape = RoundedCornerShape(12.dp),
                                                        colors = ButtonDefaults.buttonColors(
                                                            containerColor = Color(0xFF1F2937),
                                                            contentColor = Color.White
                                                        ),
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .height(48.dp)
                                                            .testTag("mgmt_room_pin_remove_btn")
                                                    ) {
                                                        Icon(Icons.Filled.LockOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                                                        Spacer(modifier = Modifier.width(5.dp))
                                                        Text("Remove Lock", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                                    }
                                                }
                                            }
                                        }

                                        // Banned Users List (Host / Room Owner / Super Admin)
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(Color(0xFF0D0D12))
                                                .border(1.dp, Color(0xFF3F1D24), RoundedCornerShape(14.dp))
                                                .padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Filled.Shield,
                                                        contentDescription = null,
                                                        tint = Color(0xFFFCA5A5),
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    Text(
                                                        text = "Banned Users List",
                                                        color = Color(0xFFFCA5A5),
                                                        fontSize = 12.5.sp,
                                                        fontWeight = FontWeight.ExtraBold
                                                    )
                                                }
                                                Text(
                                                    text = "${uiState.roomBannedUsers.size} banned",
                                                    color = Color(0xFF94A3B8),
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                            if (uiState.roomBannedUsers.isEmpty()) {
                                                Text(
                                                    text = "No banned users in this room.",
                                                    color = Color(0xFF94A3B8),
                                                    fontSize = 11.5.sp
                                                )
                                            } else {
                                                uiState.roomBannedUsers.forEach { ban ->
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .clip(RoundedCornerShape(12.dp))
                                                            .background(Color(0xFF17131A))
                                                            .border(1.dp, Color(0xFF3A2025), RoundedCornerShape(12.dp))
                                                            .padding(horizontal = 10.dp, vertical = 8.dp)
                                                            .testTag("banned_user_row_${ban.targetUid}")
                                                    ) {
                                                        UserAvatarCircle(
                                                            avatar = AvatarVisual(
                                                                initials = ban.initials.ifBlank { "VM" },
                                                                gradientStart = Color(ban.avatarStartHex),
                                                                gradientEnd = Color(ban.avatarEndHex),
                                                                ringColor = Color(0xFFEF4444),
                                                                photoURL = ban.photoURL
                                                            ),
                                                            size = 36.dp,
                                                            borderWidth = 1.5.dp
                                                        )
                                                        Spacer(modifier = Modifier.width(8.dp))
                                                        Column(modifier = Modifier.weight(1f)) {
                                                            Text(
                                                                text = ban.nickname,
                                                                color = Color.White,
                                                                fontSize = 12.5.sp,
                                                                fontWeight = FontWeight.Bold
                                                            )
                                                            Text(
                                                                text = buildString {
                                                                    if (ban.numericId.isNotBlank()) append("ID: ${ban.numericId} • ")
                                                                    append(ban.reason)
                                                                },
                                                                color = Color(0xFF94A3B8),
                                                                fontSize = 10.5.sp
                                                            )
                                                        }
                                                        Button(
                                                            onClick = { onUnbanUser(ban.targetUid) },
                                                            shape = RoundedCornerShape(10.dp),
                                                            colors = ButtonDefaults.buttonColors(
                                                                containerColor = Color(0xFF065F46),
                                                                contentColor = Color.White
                                                            ),
                                                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                                            modifier = Modifier
                                                                .height(48.dp)
                                                                .testTag("unban_user_btn_${ban.targetUid}")
                                                        ) {
                                                            Text("Unban", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    Button(
                                        onClick = onClearChat,
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7F1D1D)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("mgmt_clear_chat_btn")
                                    ) {
                                        Icon(Icons.Filled.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Clear Live Room Chat", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }

                        // Admin-Only Merchant UPI Settings, Recharge Orders Queue & Direct Seller Top-Up
                        if (uiState.isAdminUser) {
                            AdminRechargeManagementSections(
                                paymentConfig = uiState.paymentConfig,
                                pendingOrders = uiState.pendingRechargeOrders,
                                isBusy = uiState.isRechargeActionBusy,
                                onSavePaymentConfig = onSavePaymentConfig,
                                onApproveOrder = onApproveRechargeOrder,
                                onRejectOrder = onRejectRechargeOrder,
                                onDirectSellerTopUp = onDirectSellerTopUp,
                                onSaveUpiConfig = onSaveUpiConfig
                            )
                        }

                        // Room Level ("Lv.10")
                        DetailsInfoRowCard(
                            icon = Icons.Filled.WorkspacePremium,
                            iconTint = ClubAmberGold,
                            title = "Room Level",
                            trailingText = uiState.activeRoom.roomLevel,
                            onClick = {}
                        )

                        // Live online members count
                        DetailsInfoRowCard(
                            icon = Icons.Filled.Group,
                            iconTint = Color(0xFF38BDF8),
                            title = "Members",
                            trailingText = uiState.activeRoom.memberCountExact,
                            onClick = { selectedTab = 2 }
                        )

                        // Followers
                        DetailsInfoRowCard(
                            icon = Icons.Filled.Favorite,
                            iconTint = Color(0xFFEC4899),
                            title = "Followers",
                            trailingText = uiState.activeRoom.followersLabel,
                            onClick = {}
                        )
                    }

                    1 -> {
                        DetailsInfoRowCard(
                            icon = Icons.Filled.WorkspacePremium,
                            iconTint = ClubGoldBright,
                            title = "Hourly Rank Golden Rush",
                            trailingText = "Live Now",
                            onClick = {}
                        )
                        DetailsInfoRowCard(
                            icon = Icons.Filled.Storefront,
                            iconTint = ClubOrangePromo,
                            title = "330X Diamond Pocket Carnival",
                            trailingText = "Active",
                            onClick = {}
                        )
                    }

                    2 -> {
                        if (uiState.liveRoomMembers.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color(0xFF1A2036))
                                    .padding(16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "No live members currently online in this room.",
                                    color = Color(0xFF94A3B8),
                                    fontSize = 12.5.sp
                                )
                            }
                        } else {
                            uiState.liveRoomMembers.forEach { member ->
                                val isMe = member.id == uiState.currentUser.id
                                val isFollowing = member.id in uiState.followedUserIds
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(Color(0xFF1A2036))
                                        .clickable { onOpenMemberProfile(member) }
                                        .testTag("member_row_${member.id}")
                                        .padding(10.dp)
                                ) {
                                    VipEquippedAvatarFrame(
                                        avatar = member.avatar,
                                        equippedFrameId = member.equippedFrame,
                                        svipLevel = member.svipLevel,
                                        size = 38.dp
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Text(member.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                                            if (member.svipLevel > 0) {
                                                SvipBadgePill(level = member.svipLevel, compact = true)
                                            }
                                            if (member.nobilityRank > 0) {
                                                NobilityCrestBadge(rankIndex = member.nobilityRank, compact = true)
                                            }
                                        }
                                        Text("${member.roleBadge} • ${member.country}", color = ClubGoldBright, fontSize = 11.sp)
                                        if (member.numericId.isNotBlank()) {
                                            Text(
                                                text = "ID: ${member.numericId}",
                                                color = Color(0xFF94A3B8),
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                    if (!isMe) {
                                        Button(
                                            onClick = { onToggleFollowMember(member) },
                                            shape = RoundedCornerShape(10.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = if (isFollowing) Color(0xFF283450) else ClubBluePrimary,
                                                contentColor = Color.White
                                            ),
                                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                            modifier = Modifier
                                                .padding(end = 4.dp)
                                                .testTag("member_follow_${member.id}")
                                        ) {
                                            Text(
                                                text = if (isFollowing) "Following" else "Follow",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        IconButton(
                                            onClick = { onMessageMember(member) },
                                            modifier = Modifier.testTag("member_message_${member.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.ChatBubbleOutline,
                                                contentDescription = "Message ${member.name}",
                                                tint = Color(0xFFF5C451),
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                    if (member.numericId.isNotBlank()) {
                                        IconButton(
                                            onClick = {
                                                clipboardManager.setText(AnnotatedString(member.numericId))
                                                onCopyIdToast("Copied ${member.name}'s ID: ${member.numericId}")
                                            },
                                            modifier = Modifier.testTag("member_copy_id_${member.numericId}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.ContentCopy,
                                                contentDescription = "Copy Member User ID",
                                                tint = ClubGoldBright,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                    val isSuperAdminMember = superAdminUid.isNotBlank() && member.id == superAdminUid
                                    if (!isMe && canModerateRoom && !isSuperAdminMember) {
                                        IconButton(
                                            onClick = { onKickMemberFromRoom(member) },
                                            modifier = Modifier.testTag("member_kick_room_${member.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.PersonRemove,
                                                contentDescription = "Kick ${member.name} from room",
                                                tint = Color(0xFFFDBA74),
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = { onBanMemberFromRoom(member) },
                                            modifier = Modifier.testTag("member_ban_room_${member.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Shield,
                                                contentDescription = "Ban ${member.name} from room",
                                                tint = Color(0xFFFCA5A5),
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Pinned Full-Width "Joined" Toggle Button at the bottom
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF0E1220))
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Button(
                    onClick = onToggleJoined,
                    shape = RoundedCornerShape(24.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (uiState.isJoined) Color(0xFF24304E) else ClubBluePrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("room_details_joined_toggle_btn")
                ) {
                    if (uiState.isJoined) {
                        Icon(Icons.Filled.Check, contentDescription = null, tint = ClubGreenOnline, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Text(
                        text = if (uiState.isJoined) "Joined" else "Join Room",
                        color = Color.White,
                        fontFamily = OutfitFontFamily,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }

        if (showChangeRoomDpSheet && canEditRoomAvatar) {
            ChangeRoomDpSheet(
                currentRoomAvatar = uiState.activeRoom.roomAvatar,
                fallbackResId = uiState.activeRoom.coverResId,
                roomTitle = uiState.activeRoom.title,
                isSaving = isUpdatingRoomDp,
                onDismiss = { showChangeRoomDpSheet = false },
                onPhotoPickerLaunching = onPhotoPickerLaunching,
                onSaveRoomAvatar = onUpdateRoomAvatar
            )
        }
    }
}

@Composable
private fun DetailsInfoRowCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconTint: Color,
    title: String,
    trailingText: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF1A2036))
            .border(1.dp, StageBorderGlass, RoundedCornerShape(16.dp))
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(21.dp))
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = title,
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = trailingText,
            color = ClubGoldBright,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp
        )
        Spacer(modifier = Modifier.width(4.dp))
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = Color(0xFF64748B),
            modifier = Modifier.size(18.dp)
        )
    }
}
