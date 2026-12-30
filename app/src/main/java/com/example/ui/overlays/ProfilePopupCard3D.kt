package com.example.ui.overlays

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PersonRemove
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WorkspacePremium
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AvatarVisual
import com.example.data.FollowedUserLiveEntry
import com.example.data.NobilityStateRecord
import com.example.data.RoomBackgroundThemeSpec
import com.example.data.UserFrameInventory
import com.example.data.UserProfile
import com.example.data.UserThemeInventory
import com.example.data.VipAvatarFrameSpec
import com.example.data.VoiceClubFirestoreRepository
import com.example.data.resolveEffectiveFrameId
import com.example.ui.components.AvatarImageHelper
import com.example.ui.components.DECORATIVE_NAME_SYMBOLS
import com.example.ui.components.FANCY_NAME_TEMPLATES
import com.example.ui.components.FamilyTagBadge
import com.example.ui.components.FollowingPresenceList
import com.example.ui.components.MAX_DISPLAY_NAME_CODEPOINTS
import com.example.ui.components.NobilityCenterPanel
import com.example.ui.components.NobilityCrestBadge
import com.example.ui.components.SecondaryResellerNamePlate
import com.example.ui.components.clampUnicodeCodePoints
import com.example.ui.components.extractCoreNameForTemplate
import com.example.ui.components.unicodeCodePointLength
import com.example.ui.components.SvipAvatarFrame
import com.example.ui.components.SvipBadgePill
import com.example.ui.components.UserAvatarCircle
import com.example.ui.components.VipEquippedAvatarFrame
import kotlinx.coroutines.launch
import com.example.ui.theme.ClubAmberGold
import com.example.ui.theme.ClubBluePrimary
import com.example.ui.theme.ClubGoldBright
import com.example.ui.theme.ClubGreenOnline
import com.example.ui.theme.ClubOrangePromo
import com.example.ui.theme.ClubRosePink
import com.example.ui.theme.ClubVioletGlow
import com.example.ui.theme.OutfitFontFamily

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfilePopupCard3D(
    user: UserProfile,
    isOwnProfile: Boolean,
    canHostMuteSeat: Boolean,
    seatNumber: Int?,
    isSeatHostMuted: Boolean,
    isFollowing: Boolean,
    onDismiss: () -> Unit,
    onToggleFollow: () -> Unit,
    onSendGiftToUser: () -> Unit,
    onToggleHostMuteSeat: ((Int) -> Unit)? = null,
    onSaveOwnProfile: ((nickname: String, bio: String, country: String, genderAge: String, paletteIndex: Int) -> Unit)? = null,
    onSignOut: (() -> Unit)? = null,
    isAdmin: Boolean = false,
    onShowToast: (String) -> Unit = {},
    onSavePhotoUrl: ((String) -> Unit)? = null,
    isUpdatingPhoto: Boolean = false,
    onPhotoPickerLaunching: () -> Unit = {},
    followersCount: Int = 0,
    followingCount: Int = 0,
    followedUsersLive: List<FollowedUserLiveEntry> = emptyList(),
    onOpenSvipStore: (() -> Unit)? = null,
    onJoinFollowedRoom: (roomId: String, roomTitle: String) -> Unit = { _, _ -> },
    onOpenFollowedProfile: ((UserProfile) -> Unit)? = null,
    onToggleFollowProfile: ((UserProfile) -> Unit)? = null,
    isStealthModeEnabled: Boolean = false,
    onToggleStealthMode: (() -> Unit)? = null,
    onKickUserFromSeat: ((Int) -> Unit)? = null,
    myNobility: NobilityStateRecord = NobilityStateRecord(),
    onMessageUser: (() -> Unit)? = null,
    currentDiamonds: Int = 0,
    activeRoomThemeId: String = "obsidian_gold_palace",
    frameInventory: UserFrameInventory = UserFrameInventory(),
    themeInventory: UserThemeInventory = UserThemeInventory(),
    canManageRoomTheme: Boolean = false,
    isBoutiqueBusy: Boolean = false,
    onPurchaseFrame: (VipAvatarFrameSpec, Boolean) -> Unit = { _, _ -> },
    onEquipFrame: (String) -> Unit = {},
    onPurchaseRoomTheme: (RoomBackgroundThemeSpec, Boolean) -> Unit = { _, _ -> },
    onApplyRoomTheme: (String) -> Unit = {},
    canModerateRoom: Boolean = false,
    isTargetSuperAdmin: Boolean = false,
    onKickFromRoom: (() -> Unit)? = null,
    onBanFromRoom: (() -> Unit)? = null,
    onOpenFamiliesHub: (() -> Unit)? = null,
    isTopGifter: Boolean = false,
    onLeaveMySeat: (() -> Unit)? = null
) {
    BackHandler { onDismiss() }
    val clipboardManager = LocalClipboardManager.current

    var isEditing by remember(user.id) { mutableStateOf(false) }
    var activeProfileTab by remember(user.id) { mutableIntStateOf(0) } // 0 = Profile, 1 = Nobel
    var showChangeDpSheet by remember(user.id) { mutableStateOf(false) }
    var showFollowingDrawer by remember(user.id) { mutableStateOf(false) }
    var draftName by remember(user.id, user.name) { mutableStateOf(user.name) }
    var draftBio by remember(user.id, user.bio) { mutableStateOf(user.bio) }
    var draftCountry by remember(user.id, user.country) { mutableStateOf(user.country) }
    var draftGenderAge by remember(user.id, user.genderAge) { mutableStateOf(user.genderAge) }
    var selectedPaletteIndex by remember(user.id) { mutableIntStateOf(0) }

    var rawTiltX by remember { mutableFloatStateOf(0f) }
    var rawTiltY by remember { mutableFloatStateOf(0f) }
    val tiltX by animateFloatAsState(targetValue = rawTiltX, animationSpec = spring(dampingRatio = 0.65f, stiffness = 240f), label = "cardTiltX")
    val tiltY by animateFloatAsState(targetValue = rawTiltY, animationSpec = spring(dampingRatio = 0.65f, stiffness = 240f), label = "cardTiltY")

    val infinite = rememberInfiniteTransition(label = "ringSpin")
    val ringRotation by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Restart),
        label = "ringDeg"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xB8050814))
            .clickable { onDismiss() },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .graphicsLayer {
                    rotationX = if (isEditing) 0f else tiltX
                    rotationY = if (isEditing) 0f else tiltY
                    cameraDistance = 14f * density
                }
                .shadow(26.dp, RoundedCornerShape(28.dp), ambientColor = ClubAmberGold)
                .clip(RoundedCornerShape(28.dp))
                .background(Color(0xFF14182A))
                .border(
                    width = 1.5.dp,
                    brush = Brush.linearGradient(
                        listOf(
                            ClubGoldBright.copy(alpha = 0.75f),
                            ClubVioletGlow.copy(alpha = 0.45f),
                            ClubBluePrimary.copy(alpha = 0.65f)
                        )
                    ),
                    shape = RoundedCornerShape(28.dp)
                )
                .pointerInput(isEditing) {
                    if (!isEditing) {
                        detectDragGestures(
                            onDrag = { change, dragAmount ->
                                change.consume()
                                rawTiltY = (rawTiltY + dragAmount.x * 0.08f).coerceIn(-16f, 16f)
                                rawTiltX = (rawTiltX - dragAmount.y * 0.08f).coerceIn(-14f, 14f)
                            },
                            onDragEnd = {
                                rawTiltX = 0f
                                rawTiltY = 0f
                            },
                            onDragCancel = {
                                rawTiltX = 0f
                                rawTiltY = 0f
                            }
                        )
                    }
                }
                .clickable(enabled = false) {}
                .testTag("profile_3d_card")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                // Top Cover Banner + Back Arrow + Overlapping Circular Avatar with Metallic 3D Ring
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(142.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_profile_cover_1797094978564),
                        contentDescription = "Profile cover",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color(0x55000000), Color.Transparent, Color(0xFF14182A))
                                )
                            )
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(Color(0x88000000))
                            .testTag("profile_card_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Close Profile",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    if (isOwnProfile) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(10.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0xAA0F172A))
                                .border(1.dp, ClubGoldBright.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                                .clickable { isEditing = !isEditing }
                                .testTag("profile_edit_toggle_btn")
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Icon(
                                imageVector = if (isEditing) Icons.Filled.Check else Icons.Filled.Edit,
                                contentDescription = "Edit Profile",
                                tint = ClubGoldBright,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (isEditing) "Preview" else "Edit Profile",
                                color = ClubGoldBright,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(12.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0x88000000))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = "3D Tilt • Drag",
                                color = ClubGoldBright,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    // Circular Framed Avatar with Rotating Metallic 3D Ring
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .offset(y = 26.dp)
                            .size(90.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer { rotationZ = ringRotation }
                                .clip(CircleShape)
                                .border(
                                    width = 3.5.dp,
                                    brush = Brush.sweepGradient(
                                        listOf(
                                            ClubGoldBright,
                                            Color.White,
                                            ClubAmberGold,
                                            ClubVioletGlow,
                                            ClubGoldBright
                                        )
                                    ),
                                    shape = CircleShape
                                )
                        )
                        val effectiveHeroFrame = resolveEffectiveFrameId(
                            user.equippedFrame,
                            user.isOfficialReseller || isAdmin
                        )
                        if (effectiveHeroFrame.isNotBlank() || user.svipLevel > 0) {
                            VipEquippedAvatarFrame(
                                avatar = user.avatar,
                                equippedFrameId = effectiveHeroFrame,
                                svipLevel = user.svipLevel,
                                size = 76.dp
                            )
                        } else {
                            UserAvatarCircle(
                                avatar = user.avatar,
                                size = 76.dp,
                                borderWidth = 2.dp
                            )
                        }
                        if (isOwnProfile && onSavePhotoUrl != null) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .offset(x = 4.dp, y = 4.dp)
                                    .minimumInteractiveComponentSize()
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.linearGradient(listOf(ClubGoldBright, ClubAmberGold))
                                    )
                                    .border(2.dp, Color(0xFF14182A), CircleShape)
                                    .clickable { showChangeDpSheet = true }
                                    .testTag("profile_avatar_camera_btn"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.PhotoCamera,
                                    contentDescription = "Change Profile DP",
                                    tint = Color(0xFF1A1002),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(32.dp))

                if (isOwnProfile && !isEditing) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .padding(bottom = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val tabs = listOf(0 to "Profile", 1 to "👑 Nobel", 2 to "✨ Style")
                        tabs.forEach { (idx, label) ->
                            val selected = activeProfileTab == idx
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .height(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (selected) ClubGoldBright.copy(alpha = 0.2f) else Color(0xFF1A2036))
                                    .border(
                                        1.dp,
                                        if (selected) ClubGoldBright else Color(0xFF2D395A),
                                        RoundedCornerShape(12.dp)
                                    )
                                    .clickable { activeProfileTab = idx }
                                    .testTag(
                                        when (idx) {
                                            0 -> "profile_tab_main"
                                            1 -> "profile_tab_nobel"
                                            else -> "profile_tab_style"
                                        }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    color = if (selected) ClubGoldBright else Color(0xFFCBD5E1),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }

                if (isOwnProfile && !isEditing && activeProfileTab == 1) {
                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                        NobilityCenterPanel(
                            nobility = myNobility,
                            currentUser = user
                        )
                    }
                } else if (isOwnProfile && !isEditing && activeProfileTab == 2) {
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 16.dp)
                            .padding(bottom = 16.dp)
                    ) {
                        RoyalBoutiqueStorePanel(
                            userAvatar = user.avatar,
                            userSvipLevel = user.svipLevel,
                            currentDiamonds = currentDiamonds,
                            equippedFrameId = user.equippedFrame,
                            activeRoomThemeId = activeRoomThemeId,
                            frameInventory = frameInventory,
                            themeInventory = themeInventory,
                            canManageRoomTheme = canManageRoomTheme,
                            isBusy = isBoutiqueBusy,
                            onPurchaseFrame = onPurchaseFrame,
                            onEquipFrame = onEquipFrame,
                            onPurchaseRoomTheme = onPurchaseRoomTheme,
                            onApplyRoomTheme = onApplyRoomTheme,
                            isOfficialReseller = user.isOfficialReseller || isAdmin
                        )
                    }
                } else if (isOwnProfile && isEditing) {
                    // Inline Real Profile Editor (syncs to Firestore + Live Presence)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Edit Your Live Profile",
                            color = ClubGoldBright,
                            fontFamily = OutfitFontFamily,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedTextField(
                                value = draftName,
                                onValueChange = { draftName = clampUnicodeCodePoints(it, MAX_DISPLAY_NAME_CODEPOINTS) },
                                label = { Text("Display Name (${unicodeCodePointLength(draftName)}/$MAX_DISPLAY_NAME_CODEPOINTS)", color = Color(0xFF94A3B8), fontSize = 10.5.sp) },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White,
                                    focusedBorderColor = ClubGoldBright,
                                    unfocusedBorderColor = Color(0x55FFFFFF)
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("profile_edit_name_input")
                            )
                            Button(
                                onClick = {
                                    val pasted = clipboardManager.getText()?.text.orEmpty().trim()
                                    if (pasted.isNotEmpty()) {
                                        draftName = clampUnicodeCodePoints(pasted, MAX_DISPLAY_NAME_CODEPOINTS)
                                        onShowToast("Pasted stylized name!")
                                    } else {
                                        onShowToast("Clipboard is empty — copy a name first")
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ClubGoldBright,
                                    contentColor = Color(0xFF1A1202)
                                ),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("profile_paste_name_btn")
                            ) {
                                Text("Paste Name", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                            }
                        }

                        // Stylish Name Designer: Fancy Templates
                        Text(
                            text = "Fancy Name Templates",
                            color = ClubGoldBright,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(FANCY_NAME_TEMPLATES.size) { idx ->
                                val tpl = FANCY_NAME_TEMPLATES[idx]
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color(0xFF1A1622))
                                        .border(1.dp, ClubGoldBright.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                                        .clickable {
                                            val core = extractCoreNameForTemplate(draftName)
                                            draftName = clampUnicodeCodePoints("${tpl.prefix}$core${tpl.suffix}", MAX_DISPLAY_NAME_CODEPOINTS)
                                        }
                                        .testTag("name_template_${tpl.id}")
                                        .padding(horizontal = 9.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = tpl.sample,
                                        color = Color.White,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        // Stylish Name Designer: One-tap Decorative Symbol Chips
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            DECORATIVE_NAME_SYMBOLS.forEach { sym ->
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(0xFF0D0D12))
                                        .border(0.9.dp, ClubGoldBright.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
                                        .clickable {
                                            draftName = clampUnicodeCodePoints(draftName + sym, MAX_DISPLAY_NAME_CODEPOINTS)
                                        }
                                        .testTag("name_symbol_$sym")
                                        .padding(horizontal = 9.dp, vertical = 5.dp)
                                ) {
                                    Text(
                                        text = sym,
                                        color = ClubGoldBright,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                        OutlinedTextField(
                            value = draftBio,
                            onValueChange = { if (it.length <= 120) draftBio = it },
                            label = { Text("Bio", color = Color(0xFF94A3B8), fontSize = 11.sp) },
                            maxLines = 2,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedBorderColor = ClubGoldBright,
                                unfocusedBorderColor = Color(0x55FFFFFF)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("profile_edit_bio_input")
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = draftCountry,
                                onValueChange = { if (it.length <= 24) draftCountry = it },
                                label = { Text("Country", color = Color(0xFF94A3B8), fontSize = 11.sp) },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White,
                                    focusedBorderColor = ClubGoldBright,
                                    unfocusedBorderColor = Color(0x55FFFFFF)
                                ),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = draftGenderAge,
                                onValueChange = { if (it.length <= 16) draftGenderAge = it },
                                label = { Text("Tag", color = Color(0xFF94A3B8), fontSize = 11.sp) },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White,
                                    focusedBorderColor = ClubGoldBright,
                                    unfocusedBorderColor = Color(0x55FFFFFF)
                                ),
                                modifier = Modifier.weight(0.8f)
                            )
                        }

                        Text(
                            text = "Avatar Badge Theme",
                            color = Color(0xFFCBD5E1),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            VoiceClubFirestoreRepository.AVATAR_PALETTES.forEachIndexed { idx, (startHex, endHex) ->
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(Brush.linearGradient(listOf(Color(startHex), Color(endHex))))
                                        .border(
                                            width = if (selectedPaletteIndex == idx) 2.5.dp else 1.dp,
                                            color = if (selectedPaletteIndex == idx) Color.White else Color.Transparent,
                                            shape = CircleShape
                                        )
                                        .clickable { selectedPaletteIndex = idx }
                                )
                            }
                        }

                        Button(
                            onClick = {
                                onSaveOwnProfile?.invoke(
                                    draftName,
                                    draftBio,
                                    draftCountry,
                                    draftGenderAge,
                                    selectedPaletteIndex
                                )
                                isEditing = false
                            },
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = ClubBluePrimary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .testTag("profile_save_btn")
                        ) {
                            Text("Save & Sync Live Profile", fontWeight = FontWeight.ExtraBold)
                        }
                    }
                } else {
                    // Name + Pill Badges
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    ) {
                        Text(
                            text = user.name,
                            color = Color.White,
                            fontFamily = OutfitFontFamily,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold
                        )

                        if (user.numericId.isNotBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFF1F2740))
                                    .border(1.dp, ClubGoldBright.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                                    .clickable {
                                        clipboardManager.setText(AnnotatedString(user.numericId))
                                        onShowToast("Copied User ID: ${user.numericId}")
                                    }
                                    .testTag("profile_copy_numeric_id_btn")
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = "ID: ${user.numericId}",
                                    color = ClubGoldBright,
                                    fontFamily = OutfitFontFamily,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.6.sp
                                )
                                Icon(
                                    imageVector = Icons.Filled.ContentCopy,
                                    contentDescription = "Copy User ID",
                                    tint = ClubGoldBright,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }

                        // Dedicated Royal Family / Club Card inside the Royal Profile Hub
                        if (user.familyTag.isNotBlank() || onOpenFamiliesHub != null) {
                            Spacer(modifier = Modifier.height(6.dp))
                            val crest = com.example.data.FamilyCrest.fromId(user.familyCrest)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(Color(0xFF1B1508), Color(0xFF12101A))
                                        )
                                    )
                                    .border(1.dp, ClubGoldBright.copy(alpha = 0.52f), RoundedCornerShape(14.dp))
                                    .clickable(enabled = onOpenFamiliesHub != null) {
                                        onDismiss()
                                        onOpenFamiliesHub?.invoke()
                                    }
                                    .testTag("profile_royal_family_card")
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                if (user.familyTag.isNotBlank()) {
                                    com.example.ui.components.FamilyCrestEmblem(
                                        crest = crest,
                                        size = 34.dp
                                    )
                                } else {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFF261C08))
                                            .border(1.dp, ClubGoldBright.copy(alpha = 0.6f), CircleShape)
                                    ) {
                                        Text("🛡️", fontSize = 16.sp)
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "ROYAL FAMILY / CLUB",
                                        color = ClubGoldBright.copy(alpha = 0.85f),
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 0.8.sp
                                    )
                                    if (user.familyTag.isNotBlank()) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            FamilyTagBadge(
                                                tag = user.familyTag,
                                                crestId = user.familyCrest
                                            )
                                            Text(
                                                text = "${crest.label} Crest",
                                                color = Color.White,
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    } else {
                                        Text(
                                            text = "No Family Joined Yet",
                                            color = Color(0xFFCBD5E1),
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                                if (onOpenFamiliesHub != null) {
                                    Text(
                                        text = if (user.familyTag.isNotBlank()) "View ›" else "Explore ›",
                                        color = ClubGoldBright,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // Dedicated Badges & Name Plates ("Batch") Showcase
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0xFF14131D))
                                .border(1.dp, ClubGoldBright.copy(alpha = 0.32f), RoundedCornerShape(14.dp))
                                .testTag("profile_badges_batch_card")
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "BADGES & NAME PLATES",
                                color = ClubGoldBright.copy(alpha = 0.85f),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.8.sp
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (isAdmin) {
                                    Box(
                                        modifier = Modifier
                                            .shadow(10.dp, RoundedCornerShape(12.dp), ambientColor = ClubGoldBright, spotColor = ClubGoldBright)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(
                                                Brush.horizontalGradient(listOf(Color(0xFFF59E0B), ClubGoldBright))
                                            )
                                            .border(1.dp, Color.White.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                                            .testTag("profile_admin_crown_badge")
                                            .padding(horizontal = 9.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = "👑 ADMIN",
                                            color = Color(0xFF1A1002),
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            letterSpacing = 0.5.sp
                                        )
                                    }
                                }
                                if (isTopGifter) {
                                    Box(
                                        modifier = Modifier
                                            .shadow(8.dp, RoundedCornerShape(12.dp), ambientColor = ClubAmberGold, spotColor = ClubAmberGold)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(
                                                Brush.horizontalGradient(listOf(Color(0xFFB45309), Color(0xFFF5C451), Color(0xFFFFE58F)))
                                            )
                                            .border(1.dp, Color.White.copy(alpha = 0.65f), RoundedCornerShape(12.dp))
                                            .testTag("profile_top_gifter_badge")
                                            .padding(horizontal = 9.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = "🏆 TOP GIFTER",
                                            color = Color(0xFF1A1002),
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            letterSpacing = 0.4.sp
                                        )
                                    }
                                }
                                if (user.isOfficialReseller || isAdmin) {
                                    SecondaryResellerNamePlate(compact = false)
                                }
                                if (user.svipLevel > 0) {
                                    SvipBadgePill(level = user.svipLevel)
                                }
                                if (user.nobilityRank > 0) {
                                    NobilityCrestBadge(rankIndex = user.nobilityRank)
                                }
                                if (user.familyTag.isNotBlank()) {
                                    FamilyTagBadge(
                                        tag = user.familyTag,
                                        crestId = user.familyCrest
                                    )
                                }
                                ProfileBadgePill(user.roleBadge, ClubBluePrimary)
                                ProfileBadgePill(user.vipTag, ClubAmberGold, Color(0xFF281600))
                                if (user.isStar) {
                                    ProfileBadgePill("★ HOST", ClubVioletGlow)
                                }
                                if (user.genderAge.isNotBlank()) {
                                    ProfileBadgePill(user.genderAge, ClubRosePink)
                                }
                                ProfileBadgePill(
                                    if (user.country.equals("India", ignoreCase = true)) "🇮🇳 India" else user.country,
                                    Color(0xFF0F766E)
                                )
                                if (user.isMember) {
                                    ProfileBadgePill("Live", ClubGreenOnline, Color(0xFF052E16))
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = user.bio,
                            color = Color(0xFFCBD5E1),
                            fontSize = 12.sp,
                            lineHeight = 16.sp
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        // Live Followers / Following counts
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0xFF1A2036))
                                .border(1.dp, Color(0xFF2A3655), RoundedCornerShape(14.dp))
                                .padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = followersCount.toString(),
                                    color = Color.White,
                                    fontFamily = OutfitFontFamily,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = "Followers",
                                    color = Color(0xFF94A3B8),
                                    fontSize = 11.sp
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .height(26.dp)
                                    .background(Color(0xFF2F3B5C))
                            )
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable(enabled = isOwnProfile) { showFollowingDrawer = !showFollowingDrawer }
                                    .testTag("profile_following_count_btn")
                                    .padding(vertical = 2.dp)
                            ) {
                                Text(
                                    text = followingCount.toString(),
                                    color = if (showFollowingDrawer) ClubGoldBright else Color.White,
                                    fontFamily = OutfitFontFamily,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = if (isOwnProfile) "Following ▾" else "Following",
                                    color = if (showFollowingDrawer) ClubGoldBright else Color(0xFF94A3B8),
                                    fontSize = 11.sp
                                )
                            }
                        }

                        if (isOwnProfile && showFollowingDrawer) {
                            Spacer(modifier = Modifier.height(10.dp))
                            FollowingPresenceList(
                                entries = followedUsersLive,
                                compact = true,
                                onJoinRoom = { rId, rTitle ->
                                    onDismiss()
                                    onJoinFollowedRoom(rId, rTitle)
                                },
                                onOpenProfile = { p ->
                                    onOpenFollowedProfile?.invoke(p)
                                },
                                onToggleFollow = { p ->
                                    onToggleFollowProfile?.invoke(p)
                                }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // "Status" Horizontal Cards
                    Text(
                        text = "Live Stats",
                        color = Color.White,
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.5.sp,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item {
                            PrivilegeCard(
                                title = "Status",
                                value = user.achievement,
                                icon = Icons.Filled.EmojiEvents,
                                accent = ClubGoldBright
                            )
                        }
                        item {
                            PrivilegeCard(
                                title = "Knight XP",
                                value = user.honor.toString(),
                                icon = Icons.Filled.MilitaryTech,
                                accent = Color(0xFF60A5FA)
                            )
                        }
                        if (isOwnProfile) {
                            item {
                                PrivilegeCard(
                                    title = "Diamonds",
                                    value = user.giftWealth.toString(),
                                    icon = Icons.Filled.WorkspacePremium,
                                    accent = ClubRosePink
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Interactive Action Footer
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (isOwnProfile) {
                        if (seatNumber != null && onLeaveMySeat != null) {
                            OutlinedButton(
                                onClick = {
                                    onDismiss()
                                    onLeaveMySeat()
                                },
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.2.dp, Color(0xFFEF4444).copy(alpha = 0.78f)),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = Color(0xFF2B0E12),
                                    contentColor = Color(0xFFFCA5A5)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("profile_leave_mic_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.MicOff,
                                    contentDescription = "Leave Mic",
                                    tint = Color(0xFFFCA5A5),
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Leave Mic (Seat #$seatNumber)",
                                    fontFamily = OutfitFontFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 13.5.sp
                                )
                            }
                        }
                        if (onOpenSvipStore != null) {
                            Button(
                                onClick = {
                                    onDismiss()
                                    onOpenSvipStore()
                                },
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ClubGoldBright,
                                    contentColor = Color(0xFF1A1002)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("profile_open_svip_store_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.WorkspacePremium,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (user.svipLevel > 0) "SVIP ${user.svipLevel} Privilege Center" else "Unlock SVIP 1–10",
                                    fontFamily = OutfitFontFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 13.5.sp
                                )
                            }
                        }
                        if (onOpenFamiliesHub != null) {
                            OutlinedButton(
                                onClick = {
                                    onDismiss()
                                    onOpenFamiliesHub()
                                },
                                shape = RoundedCornerShape(16.dp),
                                border = androidx.compose.foundation.BorderStroke(1.2.dp, ClubGoldBright.copy(alpha = 0.7f)),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = Color(0xFF141118),
                                    contentColor = ClubGoldBright
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("profile_open_families_btn")
                            ) {
                                Text(
                                    text = if (user.familyTag.isNotBlank()) "🛡️ Royal Family [${user.familyTag}]" else "🛡️ Royal Families / Clubs",
                                    fontFamily = OutfitFontFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 13.sp
                                )
                            }
                        }
                        if (user.svipLevel >= 8 && onToggleStealthMode != null) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color(0xFF191224))
                                    .border(1.dp, ClubGoldBright.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                                    .testTag("profile_stealth_mode_row"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.VisibilityOff,
                                        contentDescription = "Stealth Mode",
                                        tint = ClubGoldBright,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Column {
                                        Text(
                                            text = "Stealth / Ghost Entry",
                                            color = Color.White,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                        Text(
                                            text = "Hide entry ride & listener list presence",
                                            color = Color(0xFFCBD5E1),
                                            fontSize = 10.sp
                                        )
                                    }
                                }
                                androidx.compose.material3.Switch(
                                    checked = isStealthModeEnabled,
                                    onCheckedChange = { onToggleStealthMode() },
                                    colors = androidx.compose.material3.SwitchDefaults.colors(
                                        checkedThumbColor = Color(0xFF1A1002),
                                        checkedTrackColor = ClubGoldBright
                                    ),
                                    modifier = Modifier.testTag("profile_stealth_mode_switch")
                                )
                            }
                        }
                        if (onSignOut != null) {
                            OutlinedButton(
                                onClick = onSignOut,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(44.dp)
                                    .testTag("profile_sign_out_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Logout,
                                    contentDescription = null,
                                    tint = Color(0xFFFCA5A5),
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Sign Out",
                                    color = Color(0xFFFCA5A5),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = onToggleFollow,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .testTag("profile_follow_btn")
                            ) {
                                Icon(
                                    imageVector = if (isFollowing) Icons.Filled.Favorite else Icons.Filled.PersonAdd,
                                    contentDescription = null,
                                    tint = if (isFollowing) ClubRosePink else Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (isFollowing) "Following" else "Follow",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            }
                            Button(
                                onClick = onSendGiftToUser,
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = ClubOrangePromo),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .testTag("profile_send_gift_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CardGiftcard,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Send Gift",
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 13.sp
                                )
                            }
                        }

                        if (onMessageUser != null) {
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = onMessageUser,
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.2.dp, Color(0xFFF5C451)),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = Color(0xFF15120A),
                                    contentColor = Color(0xFFF5C451)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("profile_message_user_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ChatBubbleOutline,
                                    contentDescription = null,
                                    tint = Color(0xFFF5C451),
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Message",
                                    color = Color(0xFFF5C451),
                                    fontFamily = OutfitFontFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 13.5.sp
                                )
                            }
                        }

                        if (canHostMuteSeat && seatNumber != null && onToggleHostMuteSeat != null) {
                            if (user.svipLevel >= 7) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color(0xFF2B1B06))
                                        .border(1.dp, ClubGoldBright.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
                                        .padding(horizontal = 10.dp, vertical = 5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Shield,
                                        contentDescription = "SVIP Shield",
                                        tint = ClubGoldBright,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "SVIP ${user.svipLevel} Anti-Mute & Anti-Kick Shield Active",
                                        color = ClubGoldBright,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { onToggleHostMuteSeat(seatNumber) },
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isSeatHostMuted) Color(0xFF166534) else Color(0xFF7F1D1D)
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("profile_host_mute_seat_btn")
                                ) {
                                    Icon(
                                        imageVector = if (isSeatHostMuted) Icons.Filled.Mic else Icons.Filled.MicOff,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = if (isSeatHostMuted) "Unmute #$seatNumber" else "Mute #$seatNumber",
                                        color = Color.White,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 12.sp
                                    )
                                }
                                if (onKickUserFromSeat != null) {
                                    Button(
                                        onClick = {
                                            onKickUserFromSeat(seatNumber)
                                            onDismiss()
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF450A0A)),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("profile_host_kick_seat_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.PersonRemove,
                                            contentDescription = null,
                                            tint = Color(0xFFFCA5A5),
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(
                                            text = "Kick #$seatNumber",
                                            color = Color(0xFFFCA5A5),
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 12.sp
                                        )
                                    }
                                }
                            }
                        }

                        if (canModerateRoom && (onKickFromRoom != null || onBanFromRoom != null)) {
                            Spacer(modifier = Modifier.height(6.dp))
                            if (isTargetSuperAdmin) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color(0xFF281F0A))
                                        .border(1.dp, ClubGoldBright.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
                                        .padding(horizontal = 10.dp, vertical = 7.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Shield,
                                        contentDescription = "Super Admin protected",
                                        tint = ClubGoldBright,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "Super Admin cannot be kicked or banned",
                                        color = ClubGoldBright,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (onKickFromRoom != null) {
                                        Button(
                                            onClick = {
                                                onKickFromRoom()
                                                onDismiss()
                                            },
                                            shape = RoundedCornerShape(14.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = Color(0xFF431407)
                                            ),
                                            border = BorderStroke(1.dp, Color(0xFFEA580C).copy(alpha = 0.75f)),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("profile_kick_room_btn")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.PersonRemove,
                                                contentDescription = null,
                                                tint = Color(0xFFFDBA74),
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Spacer(modifier = Modifier.width(5.dp))
                                            Text(
                                                text = "Kick Room",
                                                color = Color(0xFFFDBA74),
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 12.sp
                                            )
                                        }
                                    }
                                    if (onBanFromRoom != null) {
                                        Button(
                                            onClick = {
                                                onBanFromRoom()
                                                onDismiss()
                                            },
                                            shape = RoundedCornerShape(14.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = Color(0xFF450A0A)
                                            ),
                                            border = BorderStroke(1.dp, Color(0xFFEF4444).copy(alpha = 0.85f)),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("profile_ban_room_btn")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Shield,
                                                contentDescription = null,
                                                tint = Color(0xFFFCA5A5),
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Spacer(modifier = Modifier.width(5.dp))
                                            Text(
                                                text = "Ban Room",
                                                color = Color(0xFFFCA5A5),
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 12.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Dynamic specular light gloss reacting to 3D tilt angle
            if (!isEditing) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.08f),
                                    Color.Transparent
                                ),
                                center = Offset(300f + tiltY * 22f, 220f - tiltX * 22f),
                                radius = 480f
                            )
                        )
                )
            }
        }

        if (showChangeDpSheet && onSavePhotoUrl != null) {
            ChangeProfileDpSheet(
                currentAvatar = user.avatar,
                isSaving = isUpdatingPhoto,
                onDismiss = { showChangeDpSheet = false },
                onPhotoPickerLaunching = onPhotoPickerLaunching,
                onSavePhotoUrl = onSavePhotoUrl
            )
        }
    }
}

@Composable
private fun ProfileBadgePill(
    text: String,
    bgColor: Color,
    textColor: Color = Color.White
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(bgColor)
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(
            text = text,
            color = textColor,
            fontSize = 10.sp,
            fontWeight = FontWeight.ExtraBold
        )
    }
}

@Composable
private fun PrivilegeCard(
    title: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF1D243C))
            .border(1.dp, accent.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
            .padding(horizontal = 11.dp, vertical = 9.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(7.dp))
        Column {
            Text(text = title, color = Color(0xFF94A3B8), fontSize = 10.sp)
            Text(text = value, color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold)
        }
    }
}

@Composable
private fun ChangeProfileDpSheet(
    currentAvatar: AvatarVisual,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onPhotoPickerLaunching: () -> Unit,
    onSavePhotoUrl: (String) -> Unit
) {
    BackHandler { if (!isSaving) onDismiss() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var pendingDataUrl by remember { mutableStateOf<String?>(null) }
    var isCompressing by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val pickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            isCompressing = true
            errorMsg = null
            scope.launch {
                val res = AvatarImageHelper.compressUriToSquareDataUrl(
                    context = context,
                    uri = uri,
                    targetSizePx = AvatarImageHelper.USER_DP_SIZE_PX,
                    maxDataUrlChars = AvatarImageHelper.MAX_USER_DP_DATA_URL_LEN
                )
                isCompressing = false
                res.onSuccess { dataUrl ->
                    pendingDataUrl = dataUrl
                }.onFailure { err ->
                    errorMsg = err.message ?: "Could not process selected photo"
                }
            }
        }
    }

    val previewAvatar = remember(currentAvatar, pendingDataUrl) {
        if (pendingDataUrl != null) currentAvatar.copy(photoURL = pendingDataUrl!!) else currentAvatar
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xCC040611))
            .clickable { if (!isSaving && !isCompressing) onDismiss() },
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth(0.88f)
                .clip(RoundedCornerShape(24.dp))
                .background(Color(0xFF10162A))
                .border(1.5.dp, ClubGoldBright.copy(alpha = 0.7f), RoundedCornerShape(24.dp))
                .clickable(enabled = false) {}
                .padding(20.dp)
                .testTag("change_profile_dp_sheet")
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Change Profile DP",
                        color = ClubGoldBright,
                        fontFamily = OutfitFontFamily,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "Auto-cropped 300×300 square • Syncs live",
                        color = Color(0xFF94A3B8),
                        fontSize = 11.sp
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    enabled = !isSaving && !isCompressing,
                    modifier = Modifier.testTag("change_dp_close_btn")
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "Close", tint = Color.White)
                }
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.padding(vertical = 4.dp)
            ) {
                UserAvatarCircle(
                    avatar = previewAvatar,
                    size = 118.dp,
                    borderWidth = 3.5.dp
                )
                if (isCompressing || isSaving) {
                    Box(
                        modifier = Modifier
                            .size(118.dp)
                            .clip(CircleShape)
                            .background(Color(0x88000000)),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            color = ClubGoldBright,
                            strokeWidth = 3.dp,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }
            }

            if (errorMsg != null) {
                Text(
                    text = errorMsg!!,
                    color = Color(0xFFFCA5A5),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Button(
                onClick = {
                    onPhotoPickerLaunching()
                    pickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                enabled = !isCompressing && !isSaving,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF1F2A4A),
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .border(1.dp, ClubGoldBright.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                    .testTag("pick_profile_dp_gallery_btn")
            ) {
                Icon(Icons.Filled.PhotoLibrary, contentDescription = null, tint = ClubGoldBright, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (pendingDataUrl != null) "Choose Another Photo" else "Pick from Phone Gallery",
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.5.sp
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (currentAvatar.photoURL.isNotBlank() || pendingDataUrl != null) {
                    OutlinedButton(
                        onClick = {
                            onSavePhotoUrl("")
                            onDismiss()
                        },
                        enabled = !isCompressing && !isSaving,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("reset_profile_dp_btn")
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = null, tint = Color(0xFFCBD5E1), modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Reset", color = Color(0xFFE2E8F0), fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                    }
                }
                Button(
                    onClick = {
                        pendingDataUrl?.let { url ->
                            onSavePhotoUrl(url)
                            onDismiss()
                        }
                    },
                    enabled = pendingDataUrl != null && !isCompressing && !isSaving,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ClubGoldBright,
                        contentColor = Color(0xFF1A1002),
                        disabledContainerColor = Color(0xFF334155),
                        disabledContentColor = Color(0xFF94A3B8)
                    ),
                    modifier = Modifier
                        .weight(1.3f)
                        .height(48.dp)
                        .testTag("save_profile_dp_btn")
                ) {
                    Text(
                        text = if (isSaving) "Saving..." else "Save Profile DP",
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.5.sp
                    )
                }
            }
        }
    }
}
