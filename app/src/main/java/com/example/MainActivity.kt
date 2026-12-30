package com.example

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.AppScreen
import com.example.data.LeaderboardScope
import com.example.data.LeaderboardTimeframe
import com.example.data.VoiceClubFirestoreRepository
import com.example.firebase.NoGoogleAccountAvailableException
import com.example.firebase.VoiceClubAuthScreen
import com.example.firebase.attemptAutoSignIn
import com.example.firebase.performSafeSignOut
import com.example.firebase.signInWithGoogleInteractive
import com.example.ui.overlays.AdminPanelModal
import com.example.ui.overlays.CoinRechargeStoreModal
import com.example.ui.overlays.DailyRewardsModal
import com.example.ui.overlays.DiamondTransferModal
import com.example.ui.overlays.FoodRingBettingGameModal
import com.example.ui.overlays.LeaderboardModal
import com.example.ui.overlays.LuckyPocketCreateModal
import com.example.ui.overlays.LuckyPocketGrabModal
import com.example.ui.overlays.MessagesInboxDrawerModal
import com.example.ui.overlays.PkBattleSetupDialog
import com.example.ui.overlays.PkVictoryDefeatBannerOverlay
import com.example.ui.overlays.PrivateChatModal
import com.example.ui.overlays.ProfilePopupCard3D
import com.example.ui.overlays.RoomDetailsBottomSheet
import com.example.ui.overlays.RoomPinEntryModal
import com.example.ui.overlays.RoyalFamiliesHubModal
import com.example.ui.overlays.SeatActionBottomSheet
import com.example.ui.components.GlobalNobilityTickerBanner
import com.example.ui.components.SvipEntryRideShowcaseOverlay
import com.example.ui.overlays.SvipPrivilegeStoreModal
import com.example.ui.screens.LiveVoiceRoomScreen
import com.example.ui.screens.RoomDiscoveryHomeScreen
import com.example.ui.theme.ClubGoldBright
import com.example.ui.theme.VoiceClubTheme
import com.example.viewmodel.VoiceClubViewModel
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val DREAM_WORLD_SHARE_BASE_URL =
    "https://ais-pre-5ayjxwfme4ponl3ke2p3fp-310810476262.asia-southeast1.run.app"

class MainActivity : ComponentActivity() {
    private var deepLinkRoomId by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        deepLinkRoomId = extractDeepLinkRoomId(intent)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            VoiceClubTheme {
                VoiceClubAuthGateRoot(
                    deepLinkRoomId = deepLinkRoomId,
                    onDeepLinkConsumed = { deepLinkRoomId = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val parsed = extractDeepLinkRoomId(intent)
        if (!parsed.isNullOrBlank()) {
            deepLinkRoomId = parsed
        }
    }

    private fun extractDeepLinkRoomId(intent: Intent?): String? {
        val data = intent?.data ?: return null
        val fromQuery = data.getQueryParameter("room")?.trim()
        if (!fromQuery.isNullOrBlank()) return fromQuery
        if (data.scheme == "dreamworld" && data.host == "join") {
            return data.pathSegments.firstOrNull()?.trim()?.takeIf { it.isNotBlank() }
        }
        return null
    }
}

@Composable
private fun VoiceClubAuthGateRoot(
    deepLinkRoomId: String? = null,
    onDeepLinkConsumed: () -> Unit = {}
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    var authInstance by remember { mutableStateOf<FirebaseAuth?>(null) }
    var currentUser by remember { mutableStateOf<FirebaseUser?>(null) }
    var isAuthLoading by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }
    var showAddAccountAction by remember { mutableStateOf(false) }

    // Let initial SurfaceSyncGroup transactions commit before touching FirebaseAuth or CredentialManager
    LaunchedEffect(Unit) {
        withFrameNanos { }
        withFrameNanos { }
        val loadedAuth = withContext(Dispatchers.IO) {
            FirebaseAuth.getInstance()
        }
        currentUser = loadedAuth.currentUser
        authInstance = loadedAuth
    }

    // Run silent CredentialManager lookup strictly after the auth screen has settled in RESUMED
    // so cross-process GMS binder calls cannot block or race wmsSync-VRI[MainActivity].
    LaunchedEffect(authInstance, lifecycleOwner) {
        val loadedAuth = authInstance ?: return@LaunchedEffect
        if (loadedAuth.currentUser != null) return@LaunchedEffect
        withFrameNanos { }
        delay(1200L)
        if (!lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) return@LaunchedEffect
        if (loadedAuth.currentUser == null && !isAuthLoading) {
            attemptAutoSignIn(context)
            currentUser = loadedAuth.currentUser
        }
    }

    DisposableEffect(authInstance) {
        val auth = authInstance ?: return@DisposableEffect onDispose { }
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            currentUser = firebaseAuth.currentUser
        }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }

    if (authInstance == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF0A0F1E))
        )
        return
    }

    val signedInUser = currentUser
    if (signedInUser == null) {
        VoiceClubAuthScreen(
            isLoading = isAuthLoading,
            errorMessage = authError,
            showAddAccountAction = showAddAccountAction,
            onAddGoogleAccountClick = {
                val addAccountIntent = Intent(Settings.ACTION_ADD_ACCOUNT).apply {
                    putExtra(Settings.EXTRA_ACCOUNT_TYPES, arrayOf("com.google"))
                }
                val launched = runCatching { context.startActivity(addAccountIntent) }.isSuccess
                if (!launched) {
                    runCatching { context.startActivity(Intent(Settings.ACTION_SETTINGS)) }
                }
            },
            onGoogleSignInClick = {
                scope.launch {
                    isAuthLoading = true
                    authError = null
                    showAddAccountAction = false
                    val result = signInWithGoogleInteractive(context)
                    result.onSuccess { user ->
                        currentUser = user
                    }.onFailure { err ->
                        authError = err.message ?: "Google Sign-In failed"
                        showAddAccountAction = err is NoGoogleAccountAvailableException
                    }
                    isAuthLoading = false
                }
            }
        )
    } else {
        // Strict key(uid) + viewModel(key = uid) isolates Firestore streams per signed-in account
        key(signedInUser.uid) {
            val appContext = context.applicationContext
            val repository = remember(signedInUser.uid) { VoiceClubFirestoreRepository(appContext) }
            val vm: VoiceClubViewModel = viewModel(
                key = signedInUser.uid,
                factory = viewModelFactory {
                    initializer {
                        VoiceClubViewModel(
                            repository = repository,
                            firebaseUser = signedInUser,
                            appContext = appContext
                        )
                    }
                }
            )
            VoiceClubAppRoot(
                viewModel = vm,
                currentUid = signedInUser.uid,
                deepLinkRoomId = deepLinkRoomId,
                onDeepLinkConsumed = onDeepLinkConsumed,
                onSignOutRequest = {
                    scope.launch {
                        performSafeSignOut(context) {
                            vm.cleanupPresenceAndSeatForExit()
                        }
                        currentUser = null
                    }
                }
            )
        }
    }
}

@Composable
fun VoiceClubAppRoot(
    viewModel: VoiceClubViewModel,
    currentUid: String,
    deepLinkRoomId: String? = null,
    onDeepLinkConsumed: () -> Unit = {},
    onSignOutRequest: () -> Unit
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current

    // Auto-join room from shared invite URL / deep link immediately after sign-in
    LaunchedEffect(deepLinkRoomId, currentUid) {
        val roomId = deepLinkRoomId?.trim()
        if (!roomId.isNullOrBlank()) {
            viewModel.handleDeepLinkRoom(roomId)
            onDeepLinkConsumed()
        }
    }

    // Automatically remove live presence & vacate mic seat if app goes to background
    DisposableEffect(lifecycleOwner, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> viewModel.onAppBackgrounded()
                Lifecycle.Event.ON_START -> viewModel.onAppResumed()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Runtime RECORD_AUDIO permission flow triggered cleanly on mic seat tap / retry
    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.onMicPermissionResult(granted)
    }

    LaunchedEffect(uiState.pendingMicPermissionSeat) {
        if (uiState.pendingMicPermissionSeat != null) {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Primary interconnected screens
        Crossfade(
            targetState = uiState.currentScreen,
            label = "screenTransition"
        ) { screen ->
            when (screen) {
                AppScreen.HOME -> {
                    RoomDiscoveryHomeScreen(
                        uiState = uiState,
                        onSelectSubTab = viewModel::setHomeSubTab,
                        onToggleSearch = viewModel::toggleSearch,
                        onSearchQueryChange = viewModel::updateSearchQuery,
                        onSelectFilter = viewModel::selectFilterTab,
                        onOpenRoom = { room -> viewModel.openRoom(room) },
                        onReopenActiveRoom = { viewModel.openRoom(null) },
                        onOpenProfile = { user -> viewModel.openProfileCard(user) },
                        onNotifyClick = {
                            val totalLive = uiState.rooms.sumOf { it.onlineCount }
                            viewModel.showToast("$totalLive real member(s) currently live across Voice Club")
                        },
                        onOpenRecharge = { viewModel.setRechargeModalOpen(true) },
                        onOpenAdminPanel = { viewModel.setAdminPanelOpen(true) },
                        onOpenCreateRoom = { viewModel.setCreateRoomDialogOpen(true) },
                        onDismissCreateRoom = { viewModel.setCreateRoomDialogOpen(false) },
                        onCreateRoom = viewModel::createPermanentRoom,
                        onCopyIdToast = viewModel::showToast,
                        onToggleFollowUser = viewModel::toggleFollowUser,
                        onGiftSearchedUser = { user -> viewModel.openGiftForUser(user) },
                        onPhotoPickerLaunching = viewModel::suppressNextBackgroundExit,
                        onOpenSvipStore = { viewModel.setSvipStoreOpen(true) },
                        onToggleFollowProfile = viewModel::toggleFollowProfile,
                        onJoinFollowedRoom = viewModel::joinFollowedUserRoom,
                        onOpenInbox = { tab -> viewModel.setInboxOpen(true, initialTab = tab) },
                        onMessageUser = { user -> viewModel.openPrivateChat(user) },
                        pendingDmRequestCount = uiState.pendingRequestCountFor(currentUid),
                        onOpenLeaderboard = { viewModel.openLeaderboard(LeaderboardScope.GLOBAL) },
                        onOpenDailyRewards = viewModel::openDailyRewards,
                        onOpenFamilies = viewModel::openFamiliesHub
                    )
                }

                AppScreen.VOICE_ROOM -> {
                    LiveVoiceRoomScreen(
                        uiState = uiState,
                        giftsInSelectedCategory = viewModel.giftsForCategory(
                            uiState.selectedGiftCategory,
                            uiState.recentGiftIds
                        ),
                        onSeatTap = viewModel::onSeatTapped,
                        onCameraOrbitChanged = viewModel::onStageCameraOrbitChanged,
                        onOpenRoomDetails = { viewModel.setRoomDetailsOpen(true) },
                        onShareClick = {
                            val room = uiState.activeRoom
                            val inviteUrl = "$DREAM_WORLD_SHARE_BASE_URL/?room=${room.id}"
                            val inviteMsg =
                                "Join my live voice room '${room.title}' (Room ID: ${room.displayRoomId}) on DREAM WORLD! Tap to enter: $inviteUrl"
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            clipboard?.setPrimaryClip(ClipData.newPlainText("Room Invite", inviteMsg))
                            viewModel.showToast("Room Invite Link Copied! Share it on WhatsApp or IMO.")
                            viewModel.suppressNextBackgroundExit()
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, inviteMsg)
                            }
                            runCatching {
                                context.startActivity(
                                    Intent.createChooser(shareIntent, "Share Room Invite")
                                )
                            }
                        },
                        onToggleSpeakerMute = viewModel::toggleSpeakerMute,
                        onResetCamera = viewModel::requestCameraReset,
                        onCloseRoom = viewModel::closeRoomToHome,
                        onOpenDeliciousGame = viewModel::openDeliciousGame,
                        onAuthorTap = { user -> viewModel.openProfileCard(user) },
                        onSendChat = viewModel::sendChatMessage,
                        onToggleMute = viewModel::toggleUserMute,
                        onLeaveSeat = { viewModel.leaveUserSeat(silent = false) },
                        onRetryMicPermission = viewModel::retryMicPermission,
                        onToggleLocalMonitor = viewModel::toggleLocalMicMonitor,
                        onEnableSound = viewModel::enableSoundFromBanner,
                        onFirstTapUnlockAudio = viewModel::unlockAudioOnFirstRoomTap,
                        onReconnectAudio = viewModel::reconnectVoiceAudio,
                        onToggleGiftTray = viewModel::toggleGiftTray,
                        onSelectGiftCategory = viewModel::selectGiftCategory,
                        onSelectGift = viewModel::selectGift,
                        onSelectRecipient = viewModel::selectRecipient,
                        onSelectQuantity = viewModel::selectQuantity,
                        onSendGift = viewModel::sendSelectedGift,
                        onOpenRecharge = { viewModel.setRechargeModalOpen(true) },
                        onToggleMusicPlayer = viewModel::toggleMusicPlayerSheet,
                        onSelectMusicUri = viewModel::onLocalMusicFileSelected,
                        onToggleMusicPlayPause = viewModel::toggleLocalMusicPlayPause,
                        onSeekMusic = viewModel::seekLocalMusic,
                        onToggleMusicLoop = viewModel::toggleLocalMusicLoop,
                        onMusicVolumeChange = viewModel::setLocalMusicVolume,
                        onOpenLuckyPocketCreate = { viewModel.setLuckyPocketCreateOpen(true) },
                        onOpenLuckyPocket = viewModel::openLuckyPocketModal,
                        onOpenLatestLuckyPocket = viewModel::openLatestActiveLuckyPocket,
                        onOpenAdminPanel = { viewModel.setAdminPanelOpen(true) },
                        onMusicPickerLaunching = viewModel::suppressNextBackgroundExit,
                        onShowToast = viewModel::showToast,
                        canEditRoomAvatar = viewModel.canEditActiveRoomCover(),
                        isUpdatingRoomDp = uiState.isUpdatingRoomDp,
                        onUpdateRoomAvatar = viewModel::updateActiveRoomAvatar,
                        onPhotoPickerLaunching = viewModel::suppressNextBackgroundExit,
                        onOpenSvipStore = { viewModel.setSvipStoreOpen(true) },
                        onOpenInbox = {
                            val pending = uiState.pendingRequestCountFor(currentUid)
                            viewModel.setInboxOpen(true, initialTab = if (pending > 0) 1 else 0)
                        },
                        pendingDmRequestCount = uiState.pendingRequestCountFor(currentUid),
                        onOpenRoomLeaderboard = { viewModel.openLeaderboard(LeaderboardScope.ROOM) },
                        onEndPkEarly = viewModel::endPkBattleEarly,
                        onAddMusicUris = viewModel::onLocalMusicFilesAdded,
                        onAddMusicUrl = viewModel::onLocalMusicUrlAdded,
                        onPlaySavedSong = viewModel::onPlaySavedSong,
                        onDeleteSavedSong = viewModel::onDeleteSavedSong
                    )
                }
            }
        }

        // Overlay 0b: Dark-Gold Fixed Mic Seat Action Sheet (Role-Tailored: Regular User vs Host/Admin)
        AnimatedVisibility(
            visible = uiState.selectedActionSeatNumber != null && uiState.currentScreen == AppScreen.VOICE_ROOM,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            val actionSeat = uiState.selectedActionSeatNumber?.let { num ->
                uiState.seats.firstOrNull { it.seatNumber == num }
            }
            if (actionSeat != null) {
                val occ = actionSeat.occupant
                SeatActionBottomSheet(
                    seat = actionSeat,
                    currentUid = currentUid,
                    canModerate = viewModel.canModerateMicSeats(),
                    isHostMuted = actionSeat.seatNumber in uiState.hostMutedSeats,
                    isMySeatMuted = uiState.isUserMuted,
                    isFollowingOccupant = occ != null && occ.id in uiState.followedUserIds,
                    onDismiss = viewModel::closeSeatActionSheet,
                    onTakeSeat = viewModel::requestHopOntoSeat,
                    onToggleSeatLock = viewModel::toggleSeatLock,
                    onToggleMyMute = viewModel::toggleUserMute,
                    onLeaveMySeat = { viewModel.leaveUserSeat(silent = false) },
                    onViewProfile = { user, seatNum -> viewModel.openProfileCard(user, seatNum) },
                    onSendGift = { user -> viewModel.openGiftForUser(user) },
                    onToggleFollow = viewModel::toggleFollowProfile,
                    onMessageRequest = { user -> viewModel.openPrivateChat(user) },
                    onToggleHostMuteSeat = viewModel::toggleHostMuteSeat,
                    onRemoveFromSeat = viewModel::kickUserFromSeat,
                    onRemoveAndLockSeat = viewModel::removeAndLockSeat,
                    isTargetSuperAdmin = occ != null && viewModel.isTargetSuperAdmin(occ.id),
                    onKickFromRoom = { target, seatNum -> viewModel.kickUserFromRoom(target, seatNum) },
                    onBanFromRoom = { target, seatNum -> viewModel.banUserFromRoom(target, seatNum) }
                )
            }
        }

        // Overlay 1: 3D Tilt User Profile Popup Card (Editable for self + Host Mute for Seat 1)
        AnimatedVisibility(
            visible = uiState.selectedProfileUser != null,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            uiState.selectedProfileUser?.let { profileUser ->
                val seatNum = uiState.selectedProfileSeatNumber
                val isOwn = profileUser.id == currentUid
                val isTopGifter = (uiState.roomDailyLeaders.take(3) +
                    uiState.roomWeeklyLeaders.take(3) +
                    uiState.globalDailyLeaders.take(3) +
                    uiState.globalWeeklyLeaders.take(3)).any { it.uid == profileUser.id }
                ProfilePopupCard3D(
                    user = profileUser,
                    isOwnProfile = isOwn,
                    canHostMuteSeat = !isOwn && (viewModel.isCurrentUserHost() || viewModel.isCurrentUserRoomOwner()),
                    seatNumber = seatNum,
                    isSeatHostMuted = seatNum != null && seatNum in uiState.hostMutedSeats,
                    isFollowing = profileUser.id in uiState.followedUserIds,
                    onDismiss = viewModel::closeProfileCard,
                    onToggleFollow = { viewModel.toggleFollowUser(profileUser.id) },
                    onSendGiftToUser = { viewModel.openGiftForUser(profileUser) },
                    onToggleHostMuteSeat = { seat -> viewModel.toggleHostMuteSeat(seat) },
                    onSaveOwnProfile = { name, bio, country, genderAge, paletteIdx ->
                        viewModel.updateOwnProfile(name, bio, country, genderAge, paletteIdx)
                    },
                    onSignOut = if (isOwn) {
                        {
                            viewModel.closeProfileCard()
                            onSignOutRequest()
                        }
                    } else null,
                    isAdmin = isOwn && uiState.isAdminUser,
                    onShowToast = viewModel::showToast,
                    onSavePhotoUrl = if (isOwn) viewModel::updateOwnPhotoUrl else null,
                    isUpdatingPhoto = isOwn && uiState.isUpdatingProfileDp,
                    onPhotoPickerLaunching = viewModel::suppressNextBackgroundExit,
                    followersCount = if (isOwn) uiState.myFollowersCount else uiState.selectedProfileFollowersCount,
                    followingCount = if (isOwn) uiState.myFollowingCount else uiState.selectedProfileFollowingCount,
                    followedUsersLive = if (isOwn) uiState.followedUsersLive else emptyList(),
                    onOpenSvipStore = {
                        viewModel.closeProfileCard()
                        viewModel.setSvipStoreOpen(true)
                    },
                    onJoinFollowedRoom = { roomId, roomTitle ->
                        viewModel.closeProfileCard()
                        viewModel.joinFollowedUserRoom(roomId, roomTitle)
                    },
                    onOpenFollowedProfile = { target ->
                        viewModel.openProfileCard(target)
                    },
                    onToggleFollowProfile = viewModel::toggleFollowProfile,
                    isStealthModeEnabled = isOwn && uiState.isStealthModeEnabled,
                    onToggleStealthMode = if (isOwn) viewModel::toggleStealthMode else null,
                    onKickUserFromSeat = { seat -> viewModel.kickUserFromSeat(seat) },
                    myNobility = uiState.myNobility,
                    onMessageUser = if (!isOwn) {
                        { viewModel.openPrivateChat(profileUser) }
                    } else null,
                    currentDiamonds = uiState.diamonds,
                    activeRoomThemeId = uiState.activeRoom.backgroundThemeId,
                    frameInventory = uiState.myFrameInventory,
                    themeInventory = uiState.myThemeInventory,
                    canManageRoomTheme = viewModel.canEditActiveRoomCover(),
                    isBoutiqueBusy = uiState.isBoutiqueBusy,
                    onPurchaseFrame = viewModel::purchaseVipFrame,
                    onEquipFrame = viewModel::equipVipFrame,
                    onPurchaseRoomTheme = viewModel::purchaseRoomTheme,
                    onApplyRoomTheme = viewModel::applyRoomBackgroundTheme,
                    canModerateRoom = !isOwn && uiState.currentScreen == AppScreen.VOICE_ROOM && viewModel.canModerateMicSeats(),
                    isTargetSuperAdmin = viewModel.isTargetSuperAdmin(profileUser.id),
                    onKickFromRoom = if (!isOwn && uiState.currentScreen == AppScreen.VOICE_ROOM && viewModel.canModerateMicSeats()) {
                        { viewModel.kickUserFromRoom(profileUser, seatNum) }
                    } else null,
                    onBanFromRoom = if (!isOwn && uiState.currentScreen == AppScreen.VOICE_ROOM && viewModel.canModerateMicSeats()) {
                        { viewModel.banUserFromRoom(profileUser, seatNum) }
                    } else null,
                    onOpenFamiliesHub = viewModel::openFamiliesHub,
                    isTopGifter = isTopGifter,
                    onLeaveMySeat = if (isOwn && seatNum != null) {
                        { viewModel.leaveUserSeat(silent = false) }
                    } else null
                )
            }
        }

        // Overlay 2: Room Details Bottom Sheet (Live Members + Host Controls)
        AnimatedVisibility(
            visible = uiState.isRoomDetailsOpen,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            RoomDetailsBottomSheet(
                uiState = uiState,
                onDismiss = { viewModel.setRoomDetailsOpen(false) },
                onCopyIdToast = viewModel::showToast,
                onSelectStageTheme = viewModel::setStageTheme,
                onUpdateRoomTitle = viewModel::updateRoomTitle,
                onToggleSeatLock = viewModel::toggleSeatLock,
                onToggleHostMuteSeat = viewModel::toggleHostMuteSeat,
                onClearChat = viewModel::clearLocalChatView,
                onToggleJoined = viewModel::toggleJoinedRoom,
                onSavePaymentConfig = viewModel::savePaymentConfig,
                onApproveRechargeOrder = viewModel::approveRechargeOrder,
                onRejectRechargeOrder = viewModel::rejectRechargeOrder,
                onDirectSellerTopUp = viewModel::directSellerTopUp,
                onSaveUpiConfig = viewModel::saveUpiConfig,
                canEditRoomAvatar = viewModel.canEditActiveRoomCover(),
                isUpdatingRoomDp = uiState.isUpdatingRoomDp,
                onUpdateRoomAvatar = viewModel::updateActiveRoomAvatar,
                onPhotoPickerLaunching = viewModel::suppressNextBackgroundExit,
                onToggleFollowMember = viewModel::toggleFollowProfile,
                onMessageMember = { member -> viewModel.openPrivateChat(member) },
                onPurchaseFrame = viewModel::purchaseVipFrame,
                onEquipFrame = viewModel::equipVipFrame,
                onPurchaseRoomTheme = viewModel::purchaseRoomTheme,
                onApplyRoomTheme = viewModel::applyRoomBackgroundTheme,
                canModerateRoom = viewModel.canModerateMicSeats(),
                superAdminUid = viewModel.superAdminUidOrEmpty(),
                onUpdateRoomLockPin = viewModel::updateRoomLockPin,
                onUnbanUser = viewModel::unbanUserFromRoom,
                onKickMemberFromRoom = { member -> viewModel.kickUserFromRoom(member) },
                onBanMemberFromRoom = { member -> viewModel.banUserFromRoom(member) },
                onOpenPkSetup = {
                    viewModel.setRoomDetailsOpen(false)
                    viewModel.setPkSetupOpen(true)
                },
                onOpenFamiliesHub = viewModel::openFamiliesHub,
                onOpenMemberProfile = { member ->
                    viewModel.setRoomDetailsOpen(false)
                    viewModel.openProfileCard(member)
                }
            )
        }

        // Overlay 3: Global 25s Synchronized 3D Circular 8-Slot Food-Ring Betting Game Modal
        AnimatedVisibility(
            visible = uiState.activeWheelGame != null,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            if (uiState.activeWheelGame != null) {
                FoodRingBettingGameModal(
                    diamonds = uiState.diamonds,
                    todaysPrize = uiState.todaysPrize,
                    serverTimeOffsetMs = uiState.serverTimeOffsetMs,
                    isClockSynced = uiState.isClockSynced,
                    resultHistory = uiState.foodRingResultHistory,
                    liveRoundSlotTotals = uiState.liveRoundSlotTotals,
                    liveTopWinner = uiState.liveRoundTopWinner,
                    onObserveRoundBets = viewModel::observeFoodRingRoundBets,
                    onResolveGlobalRoundWinner = viewModel::resolveGlobalRoundWinner,
                    onDismiss = viewModel::closeWheelGame,
                    onOpenRecharge = { viewModel.setRechargeModalOpen(true) },
                    onWheelTick = viewModel::onWheelTick,
                    onLimitLockClick = viewModel::playLimitLockSound,
                    onChipTapSound = viewModel::playChipTapSound,
                    onTryDeductBet = viewModel::tryDeductWheelBet,
                    onRefundBets = viewModel::refundWheelBets,
                    onGlobalRoundSettled = viewModel::onGlobalFoodRingRoundSettled,
                    onShowToast = viewModel::showToast
                )
            }
        }

        // Overlay 4: Production Real Payment Link Coin Recharge Store Modal
        AnimatedVisibility(
            visible = uiState.isRechargeModalOpen,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            CoinRechargeStoreModal(
                currentBalance = uiState.diamonds,
                paymentConfig = uiState.paymentConfig,
                myOrders = uiState.myRechargeOrders,
                isSubmitting = uiState.isRechargeActionBusy,
                onDismiss = { viewModel.setRechargeModalOpen(false) },
                onSubmitOrder = viewModel::submitRechargeOrder,
                onShowToast = viewModel::showToast,
                onExternalPaymentLaunching = viewModel::suppressNextBackgroundExit,
                userNumericId = uiState.currentUser.numericId,
                userAvatar = uiState.currentUser.avatar,
                userSvipLevel = uiState.mySvipLevel,
                equippedFrameId = uiState.currentUser.equippedFrame,
                activeRoomThemeId = uiState.activeRoom.backgroundThemeId,
                frameInventory = uiState.myFrameInventory,
                themeInventory = uiState.myThemeInventory,
                canManageRoomTheme = viewModel.canEditActiveRoomCover(),
                isBoutiqueBusy = uiState.isBoutiqueBusy,
                onPurchaseFrame = viewModel::purchaseVipFrame,
                onEquipFrame = viewModel::equipVipFrame,
                onPurchaseRoomTheme = viewModel::purchaseRoomTheme,
                onApplyRoomTheme = viewModel::applyRoomBackgroundTheme,
                currentUid = currentUid,
                isOfficialReseller = uiState.isOfficialReseller,
                resellerStock = uiState.resellerStock,
                canTransferDiamonds = uiState.isOfficialReseller || uiState.isAdminUser,
                officialResellers = uiState.officialResellers,
                onlinePresence = uiState.globalOnlinePresence,
                onOpenTransferModal = { viewModel.setTransferModalOpen(true) },
                onMessageSeller = { peer, draft ->
                    viewModel.setRechargeModalOpen(false)
                    viewModel.openPrivateChat(peer, draft)
                }
            )
        }

        // Overlay 5: Create Lucky Pocket (Diamond Drop) Modal
        AnimatedVisibility(
            visible = uiState.isLuckyPocketCreateOpen,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            LuckyPocketCreateModal(
                diamondBalance = uiState.diamonds,
                isSubmitting = uiState.isLuckyPocketSubmitting,
                onDismiss = { viewModel.setLuckyPocketCreateOpen(false) },
                onOpenRecharge = { viewModel.setRechargeModalOpen(true) },
                onSubmitDrop = viewModel::submitLuckyPocket
            )
        }

        // Overlay 6: Tap-to-Open Lucky Pocket Grab & Lucky Star Summary Modal
        AnimatedVisibility(
            visible = uiState.selectedLuckyPocketId != null,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            val activePocket = uiState.luckyPockets.firstOrNull { it.pocketId == uiState.selectedLuckyPocketId }
            if (activePocket != null) {
                LuckyPocketGrabModal(
                    pocket = activePocket,
                    claims = uiState.selectedLuckyPocketClaims,
                    currentUid = currentUid,
                    isGrabbing = uiState.isLuckyPocketGrabbing,
                    grabbedAmount = uiState.lastGrabbedPocketAmount,
                    onGrabClick = viewModel::grabSelectedLuckyPocket,
                    onDismiss = viewModel::closeLuckyPocketModal
                )
            }
        }

        // Overlay 7: Standalone Super Admin Panel Modal (strictly hidden from non-admin users)
        AnimatedVisibility(
            visible = uiState.isAdminUser && uiState.isAdminPanelOpen,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            if (uiState.isAdminUser) {
                AdminPanelModal(
                    paymentConfig = uiState.paymentConfig,
                    pendingOrders = uiState.pendingRechargeOrders,
                    isBusy = uiState.isRechargeActionBusy,
                    onDismiss = { viewModel.setAdminPanelOpen(false) },
                    onSavePaymentConfig = viewModel::savePaymentConfig,
                    onApproveOrder = viewModel::approveRechargeOrder,
                    onRejectOrder = viewModel::rejectRechargeOrder,
                    onDirectSellerTopUp = viewModel::directSellerTopUp,
                    onSaveUpiConfig = viewModel::saveUpiConfig,
                    onShowToast = viewModel::showToast,
                    pendingSvipOrders = uiState.pendingSvipOrders,
                    isSvipBusy = uiState.isSvipActionBusy,
                    onApproveSvipOrder = viewModel::approveSvipOrder,
                    onRejectSvipOrder = viewModel::rejectSvipOrder,
                    onDirectGrantSvip = viewModel::directAdminGrantSvip,
                    isNobilityBusy = uiState.isNobilityActionBusy,
                    onDirectAssignNobility = viewModel::directAdminAssignNobility,
                    officialResellers = uiState.officialResellers,
                    adminResellerStatsMap = uiState.adminResellerStatsMap,
                    resellerLookupResult = uiState.adminResellerLookupPreview,
                    resellerLookupError = uiState.adminResellerLookupError,
                    isResellerBusy = uiState.isResellerAdminBusy,
                    onLookupResellerCandidate = viewModel::adminLookupResellerCandidate,
                    onToggleOfficialReseller = viewModel::adminToggleOfficialReseller,
                    onAdjustResellerStock = viewModel::adminAdjustResellerStock,
                    onRevokeOfficialReseller = viewModel::adminRevokeOfficialReseller
                )
            }
        }

        // Overlay 8: Royal 10-Tier SVIP Membership Store Modal (Paytm UPI + Admin Verification)
        AnimatedVisibility(
            visible = uiState.isSvipStoreOpen,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            SvipPrivilegeStoreModal(
                currentUser = uiState.currentUser,
                currentSvipLevel = uiState.mySvipLevel,
                paymentConfig = uiState.paymentConfig,
                myOrders = uiState.mySvipOrders,
                isBusy = uiState.isSvipActionBusy,
                onSubmitOrder = viewModel::submitSvipOrder,
                onExternalPaymentLaunching = viewModel::suppressNextBackgroundExit,
                onCopyToast = viewModel::showToast,
                onPreviewEntry = viewModel::previewSvipEntryEffect,
                myNobility = uiState.myNobility,
                onDismiss = { viewModel.setSvipStoreOpen(false) }
            )
        }

        // Overlay 9 (Global Top-Most Pass-Through): Full-Screen 10-Tier SVIP 3D Entry Animations
        SvipEntryRideShowcaseOverlay(
            event = uiState.activeSvipEntryBanner,
            queuedCount = uiState.queuedSvipEntryCount,
            modifier = Modifier.fillMaxSize()
        )

        // Overlay 10 (Global Across All Active Rooms & Lobby): Royal Nobility Ascension Ticker
        GlobalNobilityTickerBanner(
            announcement = uiState.activeGlobalAnnouncement,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 8.dp)
        )

        // Overlay 11: Dark-Obsidian & Gold Messages / Inbox Drawer (Chats + Requests Tabs)
        AnimatedVisibility(
            visible = uiState.isInboxOpen && uiState.activeDmPeer == null,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            MessagesInboxDrawerModal(
                myUid = currentUid,
                activeTab = uiState.inboxTab,
                mainChats = uiState.acceptedAndOutgoingChatsFor(currentUid),
                incomingRequests = uiState.incomingRequestsFor(currentUid),
                onSelectTab = viewModel::setInboxTab,
                onOpenThread = { thread ->
                    val peer = thread.peerProfileFor(currentUid)
                    viewModel.openPrivateChat(peer)
                },
                onDismiss = { viewModel.setInboxOpen(false) }
            )
        }

        // Overlay 12: 1-on-1 Private Chat Modal with Strict Message Request -> Accept / Decline / Block Flow
        AnimatedVisibility(
            visible = uiState.activeDmPeer != null,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            val peer = uiState.activeDmPeer
            if (peer != null) {
                PrivateChatModal(
                    myUid = currentUid,
                    peer = peer,
                    thread = uiState.activeDmThread,
                    messages = uiState.activeDmMessages,
                    activeRoomTitle = uiState.activeRoom.title.ifBlank { "Voice Club Room" },
                    isBlockedByMe = uiState.blockedUsers.any { it.blockedUid == peer.id },
                    isBusy = uiState.isDmBusy,
                    onSendMessage = viewModel::sendPrivateChatMessage,
                    onSendRoomInvite = viewModel::sendRoomInviteInDm,
                    onAcceptRequest = viewModel::acceptDmRequest,
                    onDeclineRequest = viewModel::declineDmRequest,
                    onBlockUser = viewModel::blockDmUser,
                    onJoinInvitedRoom = { roomId, roomTitle ->
                        viewModel.closePrivateChat()
                        viewModel.setInboxOpen(false)
                        viewModel.joinFollowedUserRoom(roomId, roomTitle)
                    },
                    onCopyToast = viewModel::showToast,
                    onDismiss = viewModel::closePrivateChat,
                    initialDraft = uiState.activeDmInitialDraft
                )
            }
        }

        // Overlay 15: Official Reseller & Admin 7-Digit ID Diamond Transfer Modal
        AnimatedVisibility(
            visible = uiState.isTransferModalOpen,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            DiamondTransferModal(
                currentUid = currentUid,
                resellerStockBalance = uiState.resellerStock,
                personalBalance = uiState.diamonds,
                totalRechargesCompleted = uiState.totalCustomerRecharges,
                isAdmin = uiState.isAdminUser,
                verifiedRecipient = uiState.transferLookupPreview,
                isLookingUp = uiState.isTransferLookingUp,
                isTransferring = uiState.isTransferringDiamonds,
                lookupError = uiState.transferLookupError,
                lastReceipt = uiState.lastLedgerReceipt,
                ledgerHistory = uiState.resellerLedger,
                onLookupUser = viewModel::lookupTransferRecipient,
                onClearRecipient = viewModel::clearTransferRecipient,
                onExecuteRecharge = viewModel::executeCustomerRecharge,
                onClearReceipt = viewModel::clearTransferReceipt,
                onDismiss = { viewModel.setTransferModalOpen(false) }
            )
        }

        // Overlay 13: Real-Time Room & Global "Top Gifters" Royal Podium Leaderboard Modal
        AnimatedVisibility(
            visible = uiState.isLeaderboardOpen,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            val activeEntries = when (uiState.leaderboardScope) {
                LeaderboardScope.ROOM -> when (uiState.leaderboardTimeframe) {
                    LeaderboardTimeframe.DAILY -> uiState.roomDailyLeaders
                    LeaderboardTimeframe.WEEKLY -> uiState.roomWeeklyLeaders
                }
                LeaderboardScope.GLOBAL -> when (uiState.leaderboardTimeframe) {
                    LeaderboardTimeframe.DAILY -> uiState.globalDailyLeaders
                    LeaderboardTimeframe.WEEKLY -> uiState.globalWeeklyLeaders
                }
            }
            LeaderboardModal(
                roomTitle = uiState.activeRoom.title.ifBlank { "Voice Club Room" },
                scope = uiState.leaderboardScope,
                timeframe = uiState.leaderboardTimeframe,
                entries = activeEntries,
                currentUid = currentUid,
                onSelectScope = viewModel::setLeaderboardScope,
                onSelectTimeframe = viewModel::setLeaderboardTimeframe,
                onOpenProfile = { user ->
                    viewModel.closeLeaderboard()
                    viewModel.openProfileCard(user)
                },
                onDismiss = viewModel::closeLeaderboard,
                officialResellerUids = uiState.officialResellers.map { it.userId }.toSet()
            )
        }

        // Overlay 14: 7-Day Daily Check-in Streak & Daily VIP Tasks Modal
        AnimatedVisibility(
            visible = uiState.isDailyRewardsOpen,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            DailyRewardsModal(
                checkInState = uiState.dailyCheckIn,
                tasksState = uiState.dailyTasks,
                currentDiamonds = uiState.diamonds,
                svipLevel = uiState.mySvipLevel,
                isBusy = uiState.isDailyRewardsBusy,
                onClaimCheckIn = viewModel::claimDailyCheckIn,
                onClaimTask = viewModel::claimDailyTask,
                onOpenSvipStore = {
                    viewModel.closeDailyRewards()
                    viewModel.setSvipStoreOpen(true)
                },
                onDismiss = viewModel::closeDailyRewards
            )
        }

        // Overlay 15: 4-Digit Room PIN Entry Modal for Locked Private Rooms
        AnimatedVisibility(
            visible = uiState.pendingLockedRoom != null,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            uiState.pendingLockedRoom?.let { lockedRoom ->
                RoomPinEntryModal(
                    room = lockedRoom,
                    errorMessage = uiState.roomPinError,
                    onSubmitPin = viewModel::submitRoomPin,
                    onDismiss = viewModel::dismissRoomPinModal
                )
            }
        }

        // Overlay 16: Royal Families / Clubs Hub Modal
        AnimatedVisibility(
            visible = uiState.isFamiliesHubOpen,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            RoyalFamiliesHubModal(
                currentUid = currentUid,
                isAdmin = uiState.isAdminUser,
                mySvipLevel = uiState.mySvipLevel,
                myDiamonds = uiState.diamonds,
                topFamilies = uiState.topFamilies,
                myFamily = uiState.myFamily,
                myFamilyMembers = uiState.myFamilyMembers,
                myFamilyRequests = uiState.myFamilyRequests,
                myFamilyMessages = uiState.myFamilyMessages,
                isBusy = uiState.isFamilyBusy,
                onCreateFamily = viewModel::createRoyalFamily,
                onJoinOrRequestFamily = viewModel::joinOrRequestFamily,
                onApproveRequest = viewModel::approveFamilyRequest,
                onRejectRequest = viewModel::rejectFamilyRequest,
                onUpdateMemberRole = viewModel::updateFamilyMemberRole,
                onKickMember = viewModel::kickFamilyMember,
                onLeaveFamily = viewModel::leaveMyFamily,
                onSendFamilyMessage = viewModel::sendFamilyChatMessage,
                onDismiss = viewModel::closeFamiliesHub
            )
        }

        // Overlay 17: Live Room PK Battle Setup Dialog (Host & Super Admin)
        if (uiState.isPkSetupOpen) {
            PkBattleSetupDialog(
                activeRoom = uiState.activeRoom,
                allRooms = uiState.rooms,
                myFamily = uiState.myFamily,
                allFamilies = uiState.topFamilies,
                onStartPk = viewModel::startPkBattle,
                onDismiss = { viewModel.setPkSetupOpen(false) }
            )
        }

        // Overlay 18: PK Battle Victory / Defeat / Draw MVP Celebration Banner
        uiState.pkVictoryBannerBattle?.let { endedPk ->
            PkVictoryDefeatBannerOverlay(
                battle = endedPk,
                onDismiss = viewModel::dismissPkVictoryBanner
            )
        }

        // Floating Toast Feedback Banner
        AnimatedVisibility(
            visible = uiState.toastMessage != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 62.dp)
        ) {
            uiState.toastMessage?.let { msg ->
                Box(
                    modifier = Modifier
                        .shadow(12.dp, RoundedCornerShape(20.dp))
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color(0xEB101629))
                        .border(1.dp, ClubGoldBright.copy(alpha = 0.65f), RoundedCornerShape(20.dp))
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = msg,
                        color = Color.White,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
