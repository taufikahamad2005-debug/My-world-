package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Contacts
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.RoomSummary
import com.example.data.StageLightingTheme
import com.example.data.UserProfile
import com.example.data.VoiceClubCatalog
import com.example.data.svipTierForLevel
import com.example.ui.components.AvatarImageHelper
import com.example.ui.components.FollowingPresenceList
import com.example.ui.components.NobilityCrestBadge
import com.example.ui.components.OnlineNowDiscoveryStrip
import com.example.ui.components.RoomCoverImage
import com.example.ui.components.SvipAvatarFrame
import com.example.ui.components.SvipBadgePill
import com.example.ui.components.UserAvatarCircle
import kotlinx.coroutines.launch
import com.example.ui.theme.ClubAmberGold
import com.example.ui.theme.ClubBluePrimary
import com.example.ui.theme.ClubCardLight
import com.example.ui.theme.ClubGoldBright
import com.example.ui.theme.ClubGreenOnline
import com.example.ui.theme.ClubInkPrimary
import com.example.ui.theme.ClubInkSecondary
import com.example.ui.theme.ClubOutlineLight
import com.example.ui.theme.ClubSurfaceLight
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.StageBorderGlass
import com.example.viewmodel.VoiceClubUiState

@Composable
fun RoomDiscoveryHomeScreen(
    uiState: VoiceClubUiState,
    onSelectSubTab: (Int) -> Unit,
    onToggleSearch: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSelectFilter: (String) -> Unit,
    onOpenRoom: (RoomSummary) -> Unit,
    onReopenActiveRoom: () -> Unit,
    onOpenProfile: (UserProfile) -> Unit,
    onNotifyClick: () -> Unit,
    onOpenRecharge: () -> Unit = {},
    onOpenAdminPanel: () -> Unit = {},
    onOpenCreateRoom: () -> Unit = {},
    onDismissCreateRoom: () -> Unit = {},
    onCreateRoom: (String, String, String, StageLightingTheme, String) -> Unit = { _, _, _, _, _ -> },
    onCopyIdToast: (String) -> Unit = {},
    onToggleFollowUser: (String) -> Unit = {},
    onGiftSearchedUser: (UserProfile) -> Unit = {},
    onPhotoPickerLaunching: () -> Unit = {},
    onOpenSvipStore: () -> Unit = {},
    onToggleFollowProfile: (UserProfile) -> Unit = { onToggleFollowUser(it.id) },
    onJoinFollowedRoom: (String, String) -> Unit = { _, _ -> },
    onOpenInbox: (Int?) -> Unit = {},
    onMessageUser: (UserProfile) -> Unit = {},
    pendingDmRequestCount: Int = 0,
    onOpenLeaderboard: () -> Unit = {},
    onOpenDailyRewards: () -> Unit = {},
    onOpenFamilies: () -> Unit = {}
) {
    val clipboard = LocalClipboardManager.current
    val myRooms = remember(uiState.rooms) { uiState.rooms.filter { it.isMyRoom } }
    val filteredRooms = remember(uiState.rooms, uiState.selectedFilterTab, uiState.searchQuery, uiState.selectedHomeSubTab) {
        val q = uiState.searchQuery.trim()
        uiState.rooms.filter { room ->
            val matchesQuery = q.isBlank() ||
                room.title.contains(q, ignoreCase = true) ||
                room.headline.contains(q, ignoreCase = true) ||
                room.displayRoomId.contains(q, ignoreCase = true) ||
                room.hostNumericId.contains(q, ignoreCase = true)
            val matchesCategory = when {
                uiState.selectedHomeSubTab == 1 -> true
                uiState.selectedFilterTab == "Trending" -> true
                else -> room.category == uiState.selectedFilterTab || room.isVerified
            }
            matchesQuery && matchesCategory
        }
    }

    val activeSpeaker = remember(uiState.seats) {
        uiState.seats.firstOrNull { it.isSpeaking && it.occupant != null }?.occupant
            ?: uiState.seats.firstOrNull { it.occupant != null }?.occupant
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ClubSurfaceLight)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
        ) {
            // 1. Top Icon Bar (Real user avatar + Admin crown if Admin, live chat badge, Active Blue Voice Club tab, Profile/Contacts)
            HomeTopIconBar(
                currentUser = uiState.currentUser,
                isAdmin = uiState.isAdminUser,
                pendingDmRequestCount = pendingDmRequestCount,
                liveTotalOnline = uiState.rooms.sumOf { it.onlineCount },
                onAvatarClick = { onOpenProfile(uiState.currentUser) },
                onChatClick = { onOpenInbox(if (pendingDmRequestCount > 0) 1 else 0) },
                onVoiceClubClick = { onSelectSubTab(0) },
                onLeaderboardClick = onOpenLeaderboard,
                hasClaimableDailyReward = uiState.hasClaimableDailyReward,
                onDailyRewardsClick = onOpenDailyRewards,
                onFamiliesClick = onOpenFamilies
            )

            // 2. Sub-tabs ("Room", "Explore", "Following") + Search, Bell, Profile icons
            HomeSubTabsRow(
                selectedTab = uiState.selectedHomeSubTab,
                liveFollowedInRoomCount = uiState.followedUsersLive.count { it.activeRoomId().isNotBlank() },
                onSelectTab = onSelectSubTab,
                onSearchClick = onToggleSearch,
                onBellClick = onNotifyClick,
                onProfileClick = { onOpenProfile(uiState.currentUser) }
            )

            AnimatedVisibility(visible = uiState.isSearchActive) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = uiState.searchQuery,
                        onValueChange = onSearchQueryChange,
                        placeholder = {
                            Text(
                                "Search room name, 6-digit Room ID, or 7-digit User ID",
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        singleLine = true,
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = "Search") },
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = Color.White,
                            unfocusedContainerColor = Color.White,
                            focusedBorderColor = ClubBluePrimary,
                            unfocusedBorderColor = ClubOutlineLight
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_search_input")
                    )

                    if (uiState.isSearchingNumericId) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(horizontal = 6.dp)
                        ) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                color = ClubBluePrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Searching permanent ID directory...",
                                color = ClubInkSecondary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    uiState.numericSearchError?.let { err ->
                        Text(
                            text = err,
                            color = Color(0xFFDC2626),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 6.dp)
                        )
                    }

                    uiState.searchedRoomResult?.let { foundRoom ->
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF10172B)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, ClubGoldBright.copy(alpha = 0.65f), RoundedCornerShape(16.dp))
                                .testTag("search_found_room_card")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                RoomCoverImage(
                                    roomAvatar = foundRoom.roomAvatar,
                                    fallbackResId = foundRoom.coverResId,
                                    contentDescription = foundRoom.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Text(
                                            text = foundRoom.title,
                                            color = Color.White,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 13.5.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        if (foundRoom.isPrivate) {
                                            Icon(
                                                imageVector = Icons.Filled.Lock,
                                                contentDescription = "Password protected room",
                                                tint = ClubGoldBright,
                                                modifier = Modifier
                                                    .size(14.dp)
                                                    .testTag("search_room_lock_badge")
                                            )
                                        }
                                    }
                                    Text(
                                        text = "Room ID: ${foundRoom.displayRoomId} • ${foundRoom.onlineCount} online",
                                        color = ClubGoldBright,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Button(
                                    onClick = { onOpenRoom(foundRoom) },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = ClubBluePrimary),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("search_join_room_btn")
                                ) {
                                    Text("Join Room", fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                                }
                            }
                        }
                    }

                    uiState.searchedUserResult?.let { foundUser ->
                        val isFollowing = foundUser.id in uiState.followedUserIds
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF10172B)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, ClubGoldBright.copy(alpha = 0.65f), RoundedCornerShape(16.dp))
                                .testTag("search_found_user_card")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    SvipAvatarFrame(
                                        avatar = foundUser.avatar,
                                        svipLevel = foundUser.svipLevel,
                                        size = 44.dp
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = foundUser.name,
                                                color = Color.White,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 14.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            if (foundUser.svipLevel > 0) {
                                                SvipBadgePill(level = foundUser.svipLevel, compact = true)
                                            }
                                            if (foundUser.nobilityRank > 0) {
                                                NobilityCrestBadge(rankIndex = foundUser.nobilityRank, compact = true)
                                            }
                                        }
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = "ID: ${foundUser.numericId}",
                                                color = ClubGoldBright,
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                            IconButton(
                                                onClick = {
                                                    clipboard.setText(AnnotatedString(foundUser.numericId))
                                                    onCopyIdToast("Copied User ID: ${foundUser.numericId}")
                                                },
                                                modifier = Modifier.testTag("search_copy_user_id_btn")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.ContentCopy,
                                                    contentDescription = "Copy User ID",
                                                    tint = ClubGoldBright,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = { onOpenProfile(foundUser) },
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.height(48.dp)
                                    ) {
                                        Text("Profile", color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = { onToggleFollowProfile(foundUser) },
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (isFollowing) Color(0xFF334155) else ClubBluePrimary
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("search_follow_user_btn")
                                    ) {
                                        Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(if (isFollowing) "Following" else "Follow", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                    }
                                    Button(
                                        onClick = {
                                            uiState.searchedUserActiveRoom?.let { activeRoom ->
                                                onOpenRoom(activeRoom)
                                            }
                                            onGiftSearchedUser(foundUser)
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD97706)),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("search_gift_user_btn")
                                    ) {
                                        Icon(Icons.Filled.CardGiftcard, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Gift", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                    }
                                    if (foundUser.id != uiState.currentUser.id) {
                                        Button(
                                            onClick = { onMessageUser(foundUser) },
                                            shape = RoundedCornerShape(10.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = Color(0xFFF5C451),
                                                contentColor = Color(0xFF0D0D12)
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("search_message_user_btn")
                                        ) {
                                            Icon(Icons.Outlined.ChatBubbleOutline, contentDescription = null, modifier = Modifier.size(15.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Message", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                                        }
                                    }
                                }
                                uiState.searchedUserActiveRoom?.let { activeRoom ->
                                    Button(
                                        onClick = { onOpenRoom(activeRoom) },
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = ClubGreenOnline, contentColor = Color(0xFF052E16)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("search_join_user_room_btn")
                                    ) {
                                        Text(
                                            text = "Join ${activeRoom.title} (ID: ${activeRoom.displayRoomId})",
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 12.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 3. Main Scrollable Discovery Feed
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 176.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 3. Main Scrollable Quick Actions + Discovery or Following Tab
                if (uiState.selectedHomeSubTab == 2) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(
                                        text = "Following",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = ClubInkPrimary
                                    )
                                    Text(
                                        text = "${uiState.followedUsersLive.count { it.activeRoomId().isNotBlank() }} live in rooms • ${uiState.followedUsersLive.size} followed",
                                        fontSize = 12.sp,
                                        color = ClubInkSecondary,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = Color(0xFF1A1306),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .border(1.dp, ClubGoldBright, RoundedCornerShape(14.dp))
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { onOpenSvipStore() }
                                        .testTag("home_following_svip_btn")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.WorkspacePremium,
                                            contentDescription = "Open SVIP Store",
                                            tint = ClubGoldBright,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = if (uiState.mySvipLevel > 0) "SVIP ${uiState.mySvipLevel}" else "SVIP",
                                            color = ClubGoldBright,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }
                            }
                            FollowingPresenceList(
                                entries = uiState.followedUsersLive,
                                onJoinRoom = onJoinFollowedRoom,
                                onOpenProfile = onOpenProfile,
                                onToggleFollow = onToggleFollowProfile
                            )
                        }
                    }
                } else {
                    // "Online Now" Live Users Discovery Strip above room cards
                    item(key = "online_now_strip") {
                        OnlineNowDiscoveryStrip(
                            onlinePresence = uiState.globalOnlinePresence,
                            currentUid = uiState.currentUserRecord.userId,
                            onJoinRoom = onJoinFollowedRoom,
                            onOpenProfile = onOpenProfile,
                            officialResellerUids = uiState.officialResellers.map { it.userId }.toSet()
                        )
                    }

                    // "My Room" horizontal scrollable strip with 3D tilt-on-touch parallax cards
                    item {
                        Column {
                            Text(
                                text = "My Room",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = ClubInkPrimary,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                            )
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Compact Coin Balance + "+" Recharge button
                                item {
                                    val balText = remember(uiState.diamonds) {
                                        java.text.NumberFormat.getIntegerInstance(java.util.Locale.US).format(uiState.diamonds)
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .shadow(4.dp, RoundedCornerShape(14.dp), ambientColor = ClubAmberGold)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(Color(0xFF141827))
                                            .border(1.dp, ClubAmberGold, RoundedCornerShape(14.dp))
                                            .clickable { onOpenRecharge() }
                                            .testTag("home_header_recharge_btn")
                                            .padding(start = 8.dp, end = 4.dp, top = 5.dp, bottom = 5.dp)
                                    ) {
                                        Text(text = "💎", fontSize = 11.sp)
                                        Spacer(modifier = Modifier.width(3.dp))
                                        Text(
                                            text = balText,
                                            color = Color.White,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Box(
                                            modifier = Modifier
                                                .size(18.dp)
                                                .clip(CircleShape)
                                                .background(ClubAmberGold),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Add,
                                                contentDescription = "Recharge Coins",
                                                tint = Color(0xFF1A1002),
                                                modifier = Modifier.size(12.dp)
                                            )
                                        }
                                    }
                                }

                                // Royal Gold SVIP 1-10 Store Button
                                item {
                                    val svipTier = svipTierForLevel(uiState.mySvipLevel)
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .shadow(6.dp, RoundedCornerShape(14.dp), ambientColor = svipTier?.glowColor ?: ClubGoldBright)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(
                                                Brush.horizontalGradient(
                                                    listOf(
                                                        svipTier?.gradientEnd ?: Color(0xFFB45309),
                                                        svipTier?.gradientMid ?: ClubGoldBright,
                                                        svipTier?.gradientStart ?: Color(0xFFF59E0B)
                                                    )
                                                )
                                            )
                                            .border(1.dp, Color.White.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                                            .clickable { onOpenSvipStore() }
                                            .testTag("home_header_svip_btn")
                                            .padding(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.WorkspacePremium,
                                            contentDescription = "SVIP Store",
                                            tint = Color(0xFF1A1002),
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = if (uiState.mySvipLevel > 0) "SVIP ${uiState.mySvipLevel}" else "SVIP",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color(0xFF1A1002)
                                        )
                                    }
                                }

                                // Admin-only quick Admin Panel button
                                if (uiState.isAdminUser) {
                                    item {
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = Color(0xFF1C1606),
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .border(1.dp, ClubAmberGold, RoundedCornerShape(14.dp))
                                                .clip(RoundedCornerShape(14.dp))
                                                .clickable { onOpenAdminPanel() }
                                                .testTag("home_admin_panel_btn")
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.AdminPanelSettings,
                                                    contentDescription = "Admin Panel",
                                                    tint = ClubAmberGold,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                val count = uiState.pendingRechargeOrders.size + uiState.pendingSvipOrders.size
                                                Text(
                                                    text = if (count > 0) "Admin ($count)" else "Admin",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = Color(0xFFFFD54F)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(myRooms, key = { it.id }) { room ->
                                    MyRoomTiltCard(
                                        room = room,
                                        onCopyRoomId = { rid ->
                                            clipboard.setText(AnnotatedString(rid))
                                            onCopyIdToast("Copied Room ID: $rid")
                                        },
                                        onClick = { onOpenRoom(room) }
                                    )
                                }
                            }
                        }
                    }

                // "Recommended Room" header + "+ Create Room" button + horizontal filter pills
                item {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Recommended Room",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = ClubInkPrimary
                            )
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color(0xFF141827),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .border(1.dp, ClubAmberGold, RoundedCornerShape(14.dp))
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onOpenCreateRoom() }
                                    .testTag("home_create_room_btn")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Add,
                                        contentDescription = "Create Room",
                                        tint = ClubGoldBright,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Create Room",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = ClubGoldBright
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(VoiceClubCatalog.filterTabs) { tab ->
                                val isSelected = uiState.selectedFilterTab == tab
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(20.dp))
                                        .background(
                                            if (isSelected) Color(0xFF111827) else Color.White
                                        )
                                        .border(
                                            width = 1.dp,
                                            color = if (isSelected) Color(0xFF111827) else ClubOutlineLight,
                                            shape = RoundedCornerShape(20.dp)
                                        )
                                        .clickable { onSelectFilter(tab) }
                                        .testTag("filter_pill_$tab")
                                        .padding(horizontal = 16.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = tab,
                                        fontSize = 13.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) Color.White else ClubInkSecondary
                                    )
                                }
                            }
                        }
                    }
                }

                // Vertical Room Feed Cards
                items(filteredRooms, key = { it.id }) { room ->
                    RecommendedRoomFeedCard(
                        room = room,
                        onCopyRoomId = { rid ->
                            clipboard.setText(AnnotatedString(rid))
                            onCopyIdToast("Copied Room ID: $rid")
                        },
                        onClick = { onOpenRoom(room) },
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
                }
            }
        }

        // 4. Floating Dark Pill Mini-Player positioned cleanly above bottom nav bar
        FloatingSpeakerMiniPlayer(
            speaker = activeSpeaker,
            fallbackAvatar = uiState.currentUser.avatar,
            roomTitle = uiState.activeRoom.title,
            roomOnlineCount = uiState.activeRoom.onlineCount,
            onClick = onReopenActiveRoom,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 16.dp, bottom = 84.dp)
        )

        // 4b. Dedicated Dark-Obsidian & Gold Main Lobby Bottom Navigation Bar
        LobbyBottomNavigationBar(
            pendingMessagesCount = pendingDmRequestCount,
            onRoomsClick = { onSelectSubTab(0) },
            onFamiliesClick = onOpenFamilies,
            onMessagesClick = { onOpenInbox(if (pendingDmRequestCount > 0) 1 else 0) },
            onProfileClick = { onOpenProfile(uiState.currentUser) },
            modifier = Modifier.align(Alignment.BottomCenter)
        )

        // 5. Create Permanent 6-Digit Room Dialog
        if (uiState.isCreateRoomDialogOpen) {
            CreateRoomModalDialog(
                isCreating = uiState.isCreatingRoom,
                hostNumericId = uiState.currentUser.numericId,
                onDismiss = onDismissCreateRoom,
                onPhotoPickerLaunching = onPhotoPickerLaunching,
                onCreate = onCreateRoom
            )
        }
    }
}

@Composable
private fun LobbyBottomNavigationBar(
    pendingMessagesCount: Int,
    onRoomsClick: () -> Unit,
    onFamiliesClick: () -> Unit,
    onMessagesClick: () -> Unit,
    onProfileClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val goldAccent = Color(0xFFF5C451)
    Surface(
        color = Color(0xFF0D0D12),
        shadowElevation = 14.dp,
        modifier = modifier
            .fillMaxWidth()
            .border(
                width = 0.8.dp,
                color = goldAccent.copy(alpha = 0.32f),
                shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
            )
            .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
            .testTag("lobby_bottom_nav_bar")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            LobbyNavBarItem(
                label = "Rooms",
                icon = Icons.Filled.Mic,
                isSelected = true,
                badgeCount = 0,
                testTag = "lobby_nav_rooms",
                onClick = onRoomsClick,
                modifier = Modifier.weight(1f)
            )
            LobbyNavBarItem(
                label = "Families",
                icon = Icons.Filled.Shield,
                isSelected = false,
                badgeCount = 0,
                testTag = "lobby_nav_families",
                onClick = onFamiliesClick,
                modifier = Modifier.weight(1f)
            )
            LobbyNavBarItem(
                label = "Messages",
                icon = Icons.Filled.ChatBubble,
                isSelected = false,
                badgeCount = pendingMessagesCount,
                testTag = "lobby_nav_messages",
                onClick = onMessagesClick,
                modifier = Modifier.weight(1f)
            )
            LobbyNavBarItem(
                label = "Profile",
                icon = Icons.Filled.Person,
                isSelected = false,
                badgeCount = 0,
                testTag = "lobby_nav_profile",
                onClick = onProfileClick,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun LobbyNavBarItem(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    isSelected: Boolean,
    badgeCount: Int,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val goldAccent = Color(0xFFF5C451)
    val contentColor = if (isSelected) goldAccent else Color(0xFFCBD5E1)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(52.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(
                if (isSelected) goldAccent.copy(alpha = 0.14f) else Color.Transparent
            )
            .clickable(onClick = onClick)
            .testTag(testTag)
            .padding(horizontal = 4.dp, vertical = 4.dp)
    ) {
        Box(contentAlignment = Alignment.TopEnd) {
            Icon(
                imageVector = icon,
                contentDescription = if (badgeCount > 0) "$label ($badgeCount unread)" else label,
                tint = if (badgeCount > 0) goldAccent else contentColor,
                modifier = Modifier.size(22.dp)
            )
            if (badgeCount > 0) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .offset(x = 10.dp, y = (-5).dp)
                        .shadow(6.dp, CircleShape, ambientColor = Color(0xFFEF4444), spotColor = goldAccent)
                        .clip(RoundedCornerShape(9.dp))
                        .background(
                            Brush.horizontalGradient(listOf(Color(0xFFEF4444), Color(0xFFD97706)))
                        )
                        .border(0.8.dp, goldAccent, RoundedCornerShape(9.dp))
                        .testTag("lobby_nav_messages_badge")
                        .padding(horizontal = 4.5.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = if (badgeCount > 99) "99+" else badgeCount.toString(),
                        color = Color.White,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            color = if (badgeCount > 0) goldAccent else contentColor,
            fontSize = 10.5.sp,
            fontWeight = if (isSelected || badgeCount > 0) FontWeight.ExtraBold else FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun HomeTopIconBar(
    currentUser: UserProfile,
    isAdmin: Boolean,
    pendingDmRequestCount: Int,
    liveTotalOnline: Int,
    onAvatarClick: () -> Unit,
    onChatClick: () -> Unit,
    onVoiceClubClick: () -> Unit,
    onLeaderboardClick: () -> Unit,
    hasClaimableDailyReward: Boolean,
    onDailyRewardsClick: () -> Unit,
    onFamiliesClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // User Avatar (+ glowing ADMIN crown badge for Super Admin)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .clip(RoundedCornerShape(20.dp))
                .clickable { onAvatarClick() }
                .testTag("home_top_avatar")
        ) {
            Box {
                SvipAvatarFrame(
                    avatar = currentUser.avatar,
                    svipLevel = currentUser.svipLevel,
                    size = 38.dp
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(11.dp)
                        .clip(CircleShape)
                        .background(ClubGreenOnline)
                        .border(1.5.dp, Color.White, CircleShape)
                )
            }
            if (isAdmin) {
                Box(
                    modifier = Modifier
                        .shadow(6.dp, RoundedCornerShape(10.dp), ambientColor = ClubAmberGold, spotColor = ClubAmberGold)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            Brush.horizontalGradient(listOf(Color(0xFFF59E0B), Color(0xFFFFD54F)))
                        )
                        .testTag("home_admin_crown_badge")
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "👑 ADMIN",
                        color = Color(0xFF1A1002),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }

        // Chat / Live Online count indicator
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .clickable { onChatClick() }
                .testTag("home_chat_badge_button"),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.ChatBubbleOutline,
                contentDescription = if (pendingDmRequestCount > 0) "Messages ($pendingDmRequestCount pending requests)" else "Messages",
                tint = if (pendingDmRequestCount > 0) Color(0xFFF5C451) else ClubInkSecondary,
                modifier = Modifier.size(25.dp)
            )
            val badgeCount = if (pendingDmRequestCount > 0) pendingDmRequestCount else liveTotalOnline
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = (-2).dp, y = 4.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (pendingDmRequestCount > 0) Color(0xFFF5C451) else ClubGreenOnline)
                    .padding(horizontal = 5.dp, vertical = 1.dp)
            ) {
                Text(
                    text = if (pendingDmRequestCount > 0) "${badgeCount}R" else badgeCount.toString(),
                    color = if (pendingDmRequestCount > 0) Color(0xFF0D0D12) else Color.White,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }

        // Active Blue Voice Club Tab with bottom indicator
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .clickable { onVoiceClubClick() }
                .testTag("home_voice_club_tab")
                .padding(horizontal = 12.dp, vertical = 4.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.GraphicEq,
                    contentDescription = "Voice Club Active",
                    tint = ClubBluePrimary,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = "Voice Club",
                    color = ClubBluePrimary,
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.sp
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Box(
                modifier = Modifier
                    .width(34.dp)
                    .height(3.5.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(ClubBluePrimary)
            )
        }

        // Glowing Trophy Crown button (Global Top Gifters Leaderboard)
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .clickable { onLeaderboardClick() }
                .testTag("home_leaderboard_btn"),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .shadow(8.dp, CircleShape, ambientColor = Color(0xFFF5C451), spotColor = Color(0xFFF5C451))
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            listOf(Color(0xFF2B2008), Color(0xFF0D0D12))
                        )
                    )
                    .border(1.2.dp, Color(0xFFF5C451), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.EmojiEvents,
                    contentDescription = "Open Global Top Gifters Leaderboard",
                    tint = Color(0xFFF5C451),
                    modifier = Modifier.size(19.dp)
                )
            }
        }

        // Royal Families / Clubs Hub button
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .clickable { onFamiliesClick() }
                .testTag("home_families_btn"),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .shadow(7.dp, CircleShape, ambientColor = Color(0xFFF5C451), spotColor = Color(0xFFF5C451))
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            listOf(Color(0xFF2B2008), Color(0xFF0D0D12))
                        )
                    )
                    .border(1.2.dp, Color(0xFFF5C451), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Shield,
                    contentDescription = "Open Royal Families Hub",
                    tint = Color(0xFFF5C451),
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        // Glowing Daily Rewards / Tasks Calendar-Gift Button with live red notification dot
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .clickable { onDailyRewardsClick() }
                .testTag("home_daily_rewards_btn"),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .shadow(
                        elevation = if (hasClaimableDailyReward) 10.dp else 5.dp,
                        shape = CircleShape,
                        ambientColor = Color(0xFFF5C451),
                        spotColor = Color(0xFFF5C451)
                    )
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            listOf(
                                if (hasClaimableDailyReward) Color(0xFF422C08) else Color(0xFF261D0A),
                                Color(0xFF0D0D12)
                            )
                        )
                    )
                    .border(
                        width = if (hasClaimableDailyReward) 1.5.dp else 1.1.dp,
                        color = Color(0xFFF5C451),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.CardGiftcard,
                    contentDescription = if (hasClaimableDailyReward) "Daily Rewards & Tasks (reward ready)" else "Daily Rewards & Tasks",
                    tint = Color(0xFFF5C451),
                    modifier = Modifier.size(18.dp)
                )
            }
            if (hasClaimableDailyReward) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = (-4).dp, y = 4.dp)
                        .size(11.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFEF4444))
                        .border(1.5.dp, Color.White, CircleShape)
                        .testTag("home_daily_rewards_dot")
                )
            }
        }
    }
}

@Composable
private fun HomeSubTabsRow(
    selectedTab: Int,
    liveFollowedInRoomCount: Int,
    onSelectTab: (Int) -> Unit,
    onSearchClick: () -> Unit,
    onBellClick: () -> Unit,
    onProfileClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White)
            .padding(start = 16.dp, end = 8.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf("Room", "Explore", "Following").forEachIndexed { idx, label ->
                val active = selectedTab == idx
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onSelectTab(idx) }
                        .testTag("home_subtab_$label")
                        .padding(vertical = 4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = label,
                            fontFamily = OutfitFontFamily,
                            fontSize = if (active) 16.sp else 14.5.sp,
                            fontWeight = if (active) FontWeight.ExtraBold else FontWeight.SemiBold,
                            color = if (active) ClubInkPrimary else ClubInkSecondary
                        )
                        if (idx == 2 && liveFollowedInRoomCount > 0) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(ClubGreenOnline)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Box(
                        modifier = Modifier
                            .width(24.dp)
                            .height(3.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(if (active) ClubBluePrimary else Color.Transparent)
                    )
                }
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onSearchClick, modifier = Modifier.testTag("home_search_btn")) {
                Icon(Icons.Filled.Search, contentDescription = "Search", tint = ClubInkPrimary, modifier = Modifier.size(21.dp))
            }
            IconButton(onClick = onBellClick, modifier = Modifier.testTag("home_bell_btn")) {
                Icon(Icons.Outlined.Notifications, contentDescription = "Notifications", tint = ClubInkPrimary, modifier = Modifier.size(21.dp))
            }
            IconButton(onClick = onProfileClick, modifier = Modifier.testTag("home_profile_btn")) {
                Icon(Icons.Outlined.PersonOutline, contentDescription = "Profile", tint = ClubInkPrimary, modifier = Modifier.size(22.dp))
            }
        }
    }
}

@Composable
private fun MyRoomTiltCard(
    room: RoomSummary,
    onCopyRoomId: (String) -> Unit,
    onClick: () -> Unit
) {
    var tiltX by remember { mutableFloatStateOf(0f) }
    var tiltY by remember { mutableFloatStateOf(0f) }
    val animTiltX by animateFloatAsState(targetValue = tiltX, animationSpec = spring(stiffness = 280f), label = "tiltX")
    val animTiltY by animateFloatAsState(targetValue = tiltY, animationSpec = spring(stiffness = 280f), label = "tiltY")

    Column(
        modifier = Modifier
            .width(142.dp)
            .graphicsLayer {
                if (animTiltX != 0f || animTiltY != 0f) {
                    rotationX = animTiltX
                    rotationY = animTiltY
                    cameraDistance = 12f * density
                }
            }
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = { offset ->
                        val normX = (offset.x / size.width - 0.5f) * 2f
                        val normY = (offset.y / size.height - 0.5f) * 2f
                        tiltY = normX * 9f
                        tiltX = -normY * 9f
                        tryAwaitRelease()
                        tiltX = 0f
                        tiltY = 0f
                    },
                    onTap = { onClick() }
                )
            }
            .testTag("my_room_card_${room.id}")
    ) {
        Box(
            modifier = Modifier
                .size(142.dp)
                .shadow(10.dp, RoundedCornerShape(20.dp), ambientColor = Color(0x331E3A8A))
                .clip(RoundedCornerShape(20.dp))
        ) {
            RoomCoverImage(
                roomAvatar = room.roomAvatar,
                fallbackResId = room.coverResId,
                contentDescription = room.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            // Subtle glossy top-to-bottom overlay
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color(0x22000000), Color.Transparent, Color(0xBB0A0E1C))
                        )
                    )
            )
            // Top-left metallic-gold Padlock badge for password-protected rooms
            if (room.isPrivate) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xE60D0D12))
                        .border(1.dp, ClubGoldBright.copy(alpha = 0.85f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 6.dp, vertical = 3.dp)
                        .testTag("my_room_lock_badge_${room.id}")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = "Password protected room",
                            tint = ClubGoldBright,
                            modifier = Modifier.size(11.dp)
                        )
                        Text(
                            text = "PIN",
                            color = ClubGoldBright,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
            // Top right VIP badge
            if (room.isVip) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            Brush.horizontalGradient(listOf(Color(0xFFFF8A00), Color(0xFFFFD54F)))
                        )
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "VIP",
                        color = Color(0xFF281600),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
            // Bottom-left icon + Bottom-right member count pill
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(ClubBluePrimary.copy(alpha = 0.92f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Mic,
                        contentDescription = "Live Audio",
                        tint = Color.White,
                        modifier = Modifier.size(14.dp)
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xAA0B1021))
                        .padding(horizontal = 7.dp, vertical = 3.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Group,
                        contentDescription = null,
                        tint = Color(0xFF93C5FD),
                        modifier = Modifier.size(11.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = room.memberCountLabel,
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = room.title,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = ClubInkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
            if (room.isVerified) {
                Spacer(modifier = Modifier.width(3.dp))
                Icon(
                    imageVector = Icons.Filled.Verified,
                    contentDescription = "Verified",
                    tint = ClubBluePrimary,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .clickable { onCopyRoomId(room.displayRoomId) }
                .padding(vertical = 2.dp)
        ) {
            Text(
                text = "ID: ${room.displayRoomId}",
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                color = ClubInkSecondary
            )
            Icon(
                imageVector = Icons.Filled.ContentCopy,
                contentDescription = "Copy Room ID",
                tint = ClubBluePrimary,
                modifier = Modifier.size(11.dp)
            )
        }
    }
}

@Composable
private fun RecommendedRoomFeedCard(
    room: RoomSummary,
    onCopyRoomId: (String) -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = ClubCardLight),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        modifier = modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .testTag("recommended_room_card_${room.id}")
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                // Square Room Thumbnail
                Box(
                    modifier = Modifier
                        .size(76.dp)
                        .clip(RoundedCornerShape(16.dp))
                ) {
                    RoomCoverImage(
                        roomAvatar = room.roomAvatar,
                        fallbackResId = room.coverResId,
                        contentDescription = room.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(5.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xCC111827))
                            .padding(horizontal = 5.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = room.roomLevel,
                            color = Color(0xFFFFD54F),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    if (room.isPrivate) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(5.dp)
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(Color(0xE60D0D12))
                                .border(1.dp, ClubGoldBright.copy(alpha = 0.9f), CircleShape)
                                .testTag("recommended_room_lock_badge_${room.id}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = "Password protected room",
                                tint = ClubGoldBright,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    // Room title + Blue member-count pill
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = room.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = ClubInkPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (room.isVerified) {
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.Filled.Verified,
                                    contentDescription = "Verified",
                                    tint = ClubBluePrimary,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            if (room.isPrivate) {
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.Filled.Lock,
                                    contentDescription = "Locked with PIN",
                                    tint = Color(0xFFB45309),
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        // Blue member count pill
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(ClubBluePrimary)
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.GraphicEq,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = room.memberCountLabel,
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    // Styled room headline
                    Text(
                        text = room.headline,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = ClubInkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // Overlapping row of real online user avatars (honest empty state when 0 live)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (room.seatedAvatars.isNotEmpty()) {
                            Box(modifier = Modifier.height(26.dp)) {
                                room.seatedAvatars.take(4).forEachIndexed { idx, avatar ->
                                    UserAvatarCircle(
                                        avatar = avatar,
                                        size = 26.dp,
                                        borderWidth = 1.5.dp,
                                        modifier = Modifier.offset(x = (idx * 19).dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width((room.seatedAvatars.take(4).size * 19 + 14).dp))
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (room.onlineCount > 0) Color(0xFFE0F2FE) else Color(0xFFF1F5F9))
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = if (room.onlineCount > 0) "3D Stage Live (${room.onlineCount})" else "Stage Open • 0 Online",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (room.onlineCount > 0) ClubBluePrimary else ClubInkSecondary
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF141827))
                                .clickable { onCopyRoomId(room.displayRoomId) }
                                .testTag("room_card_copy_id_${room.displayRoomId}")
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "ID: ${room.displayRoomId}",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = ClubGoldBright
                            )
                            Icon(
                                imageVector = Icons.Filled.ContentCopy,
                                contentDescription = "Copy Room ID",
                                tint = ClubGoldBright,
                                modifier = Modifier.size(10.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Subtle status line below
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFFF8FAFC))
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(ClubGreenOnline)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = room.statusLine,
                    fontSize = 11.sp,
                    color = ClubInkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun FloatingSpeakerMiniPlayer(
    speaker: UserProfile?,
    fallbackAvatar: com.example.data.AvatarVisual,
    roomTitle: String,
    roomOnlineCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "miniPulse")
    val pulse by infinite.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(tween(800), RepeatMode.Reverse),
        label = "pulseScale"
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .shadow(14.dp, RoundedCornerShape(30.dp), ambientColor = Color(0x66000000))
            .clip(RoundedCornerShape(30.dp))
            .background(
                Brush.horizontalGradient(listOf(Color(0xF0111827), Color(0xF01E293B)))
            )
            .border(1.dp, ClubAmberGold.copy(alpha = 0.45f), RoundedCornerShape(30.dp))
            .clickable { onClick() }
            .testTag("floating_mini_player")
            .padding(start = 6.dp, end = 14.dp, top = 6.dp, bottom = 6.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            UserAvatarCircle(
                avatar = speaker?.avatar ?: fallbackAvatar,
                size = 38.dp,
                borderWidth = 2.dp
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(14.dp)
                    .graphicsLayer { scaleX = pulse; scaleY = pulse }
                    .clip(CircleShape)
                    .background(if (speaker != null) ClubGreenOnline else ClubBluePrimary)
                    .border(1.5.dp, Color(0xFF111827), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Mic,
                    contentDescription = "Voice Stage",
                    tint = Color.White,
                    modifier = Modifier.size(8.dp)
                )
            }
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column {
            Text(
                text = if (speaker != null) {
                    "${speaker.name.substringBefore(" ")} is on Mic"
                } else {
                    "Enter 3D Stage ($roomOnlineCount live)"
                },
                color = Color.White,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
            Text(
                text = "$roomTitle • Tap to join",
                color = Color(0xFF93C5FD),
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun CreateRoomModalDialog(
    isCreating: Boolean,
    hostNumericId: String,
    onDismiss: () -> Unit,
    onPhotoPickerLaunching: () -> Unit,
    onCreate: (title: String, headline: String, category: String, theme: StageLightingTheme, roomAvatar: String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var title by remember { mutableStateOf("") }
    var headline by remember { mutableStateOf("✨ Live Open Mic • 3D Amphitheater") }
    var selectedCategory by remember { mutableStateOf("Trending") }
    var selectedTheme by remember { mutableStateOf(StageLightingTheme.DESERT_SUNSET) }
    var selectedRoomAvatar by remember { mutableStateOf("") }
    var isCompressingCover by remember { mutableStateOf(false) }
    var coverError by remember { mutableStateOf<String?>(null) }
    val categories = listOf("Trending", "Nearby", "लूडो", "टैलेंट शो")

    val coverPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            isCompressingCover = true
            coverError = null
            scope.launch {
                val res = AvatarImageHelper.compressUriToSquareDataUrl(
                    context = context,
                    uri = uri,
                    targetSizePx = AvatarImageHelper.ROOM_DP_SIZE_PX,
                    maxDataUrlChars = AvatarImageHelper.MAX_ROOM_DP_DATA_URL_LEN
                )
                isCompressingCover = false
                res.onSuccess { dataUrl ->
                    selectedRoomAvatar = dataUrl
                }.onFailure { err ->
                    coverError = err.message ?: "Could not load selected cover image"
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xC8050712))
            .imePadding()
            .clickable { if (!isCreating && !isCompressingCover) onDismiss() }
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color(0xFF0E1222),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.5.dp, ClubGoldBright.copy(alpha = 0.7f), RoundedCornerShape(24.dp))
                .clickable(enabled = false) {}
                .testTag("create_room_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Create Your Voice Room",
                            color = ClubGoldBright,
                            fontFamily = OutfitFontFamily,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        val idHint = if (hostNumericId.isNotBlank()) "Host ID: $hostNumericId • " else ""
                        Text(
                            text = "${idHint}Auto-assigns unique 6-digit Room ID",
                            color = Color(0xFFCBD5E1),
                            fontSize = 11.sp
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        enabled = !isCreating && !isCompressingCover,
                        modifier = Modifier.testTag("create_room_close_btn")
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Close", tint = Color.White)
                    }
                }

                // Room DP / Cover Photo Picker alongside Room Title
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .border(1.5.dp, ClubGoldBright.copy(alpha = 0.75f), RoundedCornerShape(18.dp))
                            .clickable(enabled = !isCreating && !isCompressingCover) {
                                onPhotoPickerLaunching()
                                coverPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                            .testTag("create_room_dp_picker_btn"),
                        contentAlignment = Alignment.Center
                    ) {
                        RoomCoverImage(
                            roomAvatar = selectedRoomAvatar,
                            fallbackResId = R.drawable.img_room_sunset_1797094980339,
                            contentDescription = "Room Cover DP preview",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        if (isCompressingCover) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color(0x99000000)),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(
                                    color = ClubGoldBright,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(4.dp)
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(ClubGoldBright),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.PhotoCamera,
                                    contentDescription = "Pick Room DP",
                                    tint = Color(0xFF1A1002),
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        OutlinedTextField(
                            value = title,
                            onValueChange = { if (it.length <= 60) title = it },
                            singleLine = true,
                            label = { Text("Room Title", color = Color(0xFF94A3B8), fontSize = 11.5.sp) },
                            placeholder = { Text("e.g. Royal Midnight Adda", color = Color(0xFF64748B)) },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedBorderColor = ClubGoldBright,
                                unfocusedBorderColor = StageBorderGlass
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("create_room_title_input")
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = if (selectedRoomAvatar.isNotBlank()) "Custom Room DP ready" else "Tap square for Room DP",
                                color = if (selectedRoomAvatar.isNotBlank()) ClubGreenOnline else Color(0xFF94A3B8),
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f)
                            )
                            if (selectedRoomAvatar.isNotBlank()) {
                                IconButton(
                                    onClick = { selectedRoomAvatar = "" },
                                    modifier = Modifier.testTag("create_room_dp_reset_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Refresh,
                                        contentDescription = "Reset Room DP",
                                        tint = Color(0xFFCBD5E1),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                if (coverError != null) {
                    Text(
                        text = coverError!!,
                        color = Color(0xFFFCA5A5),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                OutlinedTextField(
                    value = headline,
                    onValueChange = { if (it.length <= 120) headline = it },
                    singleLine = true,
                    label = { Text("Room Tagline", color = Color(0xFF94A3B8), fontSize = 11.5.sp) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = ClubGoldBright,
                        unfocusedBorderColor = StageBorderGlass
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("create_room_headline_input")
                )

                Text("Category", color = Color(0xFFCBD5E1), fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(categories) { cat ->
                        val active = selectedCategory == cat
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) ClubGoldBright else Color(0xFF1A2036))
                                .clickable { selectedCategory = cat }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = cat,
                                color = if (active) Color(0xFF1A1002) else Color.White,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Text("3D Stage Lighting", color = Color(0xFFCBD5E1), fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    StageLightingTheme.entries.forEach { theme ->
                        val active = selectedTheme == theme
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) Color(0xFF232C4B) else Color(0xFF1A2036))
                                .border(
                                    1.dp,
                                    if (active) theme.rimAccent else StageBorderGlass,
                                    RoundedCornerShape(10.dp)
                                )
                                .clickable { selectedTheme = theme }
                                .padding(horizontal = 6.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = theme.displayName.substringBefore(" "),
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }

                Button(
                    onClick = { onCreate(title, headline, selectedCategory, selectedTheme, selectedRoomAvatar) },
                    enabled = title.trim().isNotEmpty() && !isCreating && !isCompressingCover,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ClubGoldBright,
                        contentColor = Color(0xFF1A1002),
                        disabledContainerColor = Color(0xFF334155),
                        disabledContentColor = Color(0xFF94A3B8)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("create_room_submit_btn")
                ) {
                    if (isCreating) {
                        CircularProgressIndicator(
                            strokeWidth = 2.dp,
                            color = Color(0xFF1A1002),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(
                        text = if (isCreating) "Creating Room..." else "Create Permanent 6-Digit Room",
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.sp
                    )
                }
            }
        }
    }
}


