package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.minimumInteractiveComponentSize
import java.text.NumberFormat
import java.util.Locale
import com.example.audio.AudioContextState
import com.example.audio.MicLiveStatus
import com.example.audio.PeerIceDiagnostic
import com.example.audio.PeerIceDiagnosticState
import com.example.audio.PeerMeshStatus
import com.example.audio.SavedSongItem
import com.example.data.ChatMessage
import com.example.data.GiftCategory
import com.example.data.GiftItem
import com.example.data.GiftOverlayTier
import com.example.data.UserProfile
import com.example.data.VoiceClubCatalog
import com.example.data.VoiceSeat
import com.example.data.resolveEffectiveFrameId
import com.example.data.svipTierForLevel
import com.example.ui.components.ChangeRoomDpSheet
import com.example.ui.components.FamilyTagBadge
import com.example.ui.components.NobilityCrestBadge
import com.example.ui.components.SecondaryResellerNamePlate
import com.example.ui.components.RoomCoverImage
import com.example.ui.components.SvipAvatarFrame
import com.example.ui.components.SvipBadgePill
import com.example.ui.components.SvipEntryRideShowcaseOverlay
import com.example.ui.overlays.LivePkBattleOverlayBar
import com.example.ui.components.UserAvatarCircle
import com.example.ui.components.VipEquippedAvatarFrame
import com.example.ui.overlays.LocalMusicMiniPlayerSheet
import com.example.ui.overlays.RoomTop3GiftersPill
import com.example.ui.stage.CinematicMegaTakeoverOverlay
import com.example.ui.stage.Interactive3DVoiceStage
import com.example.ui.stage.TieredGiftOverlay3D
import com.example.ui.theme.ClubAmberGold
import com.example.ui.theme.ClubBluePrimary
import com.example.ui.theme.ClubCyanGlow
import com.example.ui.theme.ClubGoldBright
import com.example.ui.theme.ClubGreenOnline
import com.example.ui.theme.ClubOrangePromo
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.StageBorderGlass
import com.example.ui.theme.StageGlassDark
import com.example.viewmodel.VoiceClubUiState

@Composable
fun LiveVoiceRoomScreen(
    uiState: VoiceClubUiState,
    giftsInSelectedCategory: List<GiftItem>,
    onSeatTap: (VoiceSeat) -> Unit,
    onCameraOrbitChanged: (Float, Float) -> Unit,
    onOpenRoomDetails: () -> Unit,
    onShareClick: () -> Unit,
    onToggleSpeakerMute: () -> Unit,
    onResetCamera: () -> Unit,
    onCloseRoom: () -> Unit,
    onOpenDeliciousGame: () -> Unit,
    onAuthorTap: (UserProfile) -> Unit,
    onSendChat: (String) -> Unit,
    onToggleMute: () -> Unit,
    onLeaveSeat: () -> Unit,
    onRetryMicPermission: () -> Unit,
    onToggleLocalMonitor: () -> Unit,
    onEnableSound: () -> Unit,
    onFirstTapUnlockAudio: () -> Unit,
    onReconnectAudio: () -> Unit,
    onToggleGiftTray: (Boolean?) -> Unit,
    onSelectGiftCategory: (GiftCategory) -> Unit,
    onSelectGift: (GiftItem) -> Unit,
    onSelectRecipient: (String) -> Unit,
    onSelectQuantity: (Int) -> Unit,
    onSendGift: () -> Unit,
    onOpenRecharge: () -> Unit,
    onToggleMusicPlayer: (Boolean?) -> Unit,
    onSelectMusicUri: (Uri) -> Unit,
    onToggleMusicPlayPause: () -> Unit,
    onSeekMusic: (Long) -> Unit,
    onToggleMusicLoop: () -> Unit,
    onMusicVolumeChange: (Float) -> Unit,
    onOpenLuckyPocketCreate: () -> Unit,
    onOpenLuckyPocket: (String) -> Unit,
    onOpenLatestLuckyPocket: () -> Unit,
    onOpenAdminPanel: () -> Unit = {},
    onMusicPickerLaunching: () -> Unit = {},
    onShowToast: (String) -> Unit = {},
    canEditRoomAvatar: Boolean = false,
    isUpdatingRoomDp: Boolean = false,
    onUpdateRoomAvatar: (String) -> Unit = {},
    onPhotoPickerLaunching: () -> Unit = {},
    onOpenSvipStore: () -> Unit = {},
    onOpenInbox: () -> Unit = {},
    pendingDmRequestCount: Int = 0,
    onOpenRoomLeaderboard: () -> Unit = {},
    onEndPkEarly: () -> Unit = {},
    onAddMusicUris: (List<Uri>) -> Unit = {},
    onAddMusicUrl: (String, String) -> Unit = { _, _ -> },
    onPlaySavedSong: (SavedSongItem) -> Unit = {},
    onDeleteSavedSong: (String) -> Unit = {}
) {
    val isHost = uiState.userSeatNumber == 1
    val activeLuckyPockets = remember(uiState.luckyPockets) {
        uiState.luckyPockets.filter { it.isActive }
    }
    val activeTakeover = uiState.activeTieredGift?.takeIf {
        it.tier == GiftOverlayTier.TIER_5_MEGA_TAKEOVER
    }
    val hudAlpha by animateFloatAsState(
        targetValue = if (activeTakeover != null) 0.12f else 1f,
        animationSpec = tween(durationMillis = 360),
        label = "hudTakeoverDimAlpha"
    )

    BackHandler {
        when {
            uiState.isMusicPlayerOpen -> onToggleMusicPlayer(false)
            uiState.isGiftTrayOpen -> onToggleGiftTray(false)
            else -> onCloseRoom()
        }
    }

    var chatInput by remember { mutableStateOf("") }
    val stageYaw = 0f
    val stagePitch = 0f
    var showChangeRoomDpSheet by remember { mutableStateOf(false) }
    val chatListState = rememberLazyListState()

    LaunchedEffect(uiState.chatMessages.size) {
        if (uiState.chatMessages.isNotEmpty()) {
            chatListState.animateScrollToItem(uiState.chatMessages.lastIndex)
        }
    }

    var unlockedThisSuspension by remember(uiState.audioContextState) {
        mutableStateOf(uiState.audioContextState == AudioContextState.RUNNING)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(uiState.audioContextState) {
                if (uiState.audioContextState == AudioContextState.RUNNING) return@pointerInput
                awaitPointerEventScope {
                    while (!unlockedThisSuspension) {
                        awaitPointerEvent(PointerEventPass.Initial)
                        unlockedThisSuspension = true
                        onFirstTapUnlockAudio()
                    }
                }
            }
    ) {
        // 1. Locked 12-seat (4x3) stationary Voice Room grid with separate ambient dark-gold backdrop
        Interactive3DVoiceStage(
            seats = uiState.seats,
            theme = uiState.stageTheme,
            activeGiftEffects = uiState.active3DGiftEffects,
            seatRmsLevels = uiState.seatRmsLevels,
            hostMutedSeats = uiState.hostMutedSeats,
            cameraResetTick = uiState.cameraResetTick,
            onCameraOrbitChanged = { _, _ ->
                onCameraOrbitChanged(0f, 0f)
            },
            onSeatTap = onSeatTap,
            modifier = Modifier.fillMaxSize(),
            backgroundThemeId = uiState.activeRoom.backgroundThemeId,
            activePkBattle = uiState.activePkBattle
        )

        // 1b. Lightweight non-blocking 4-tier 3D Gift Showcase Overlay (price > 10)
        TieredGiftOverlay3D(
            activeGift = uiState.activeTieredGift,
            queuedCount = uiState.queuedTieredGiftCount,
            theme = uiState.stageTheme,
            stageYaw = stageYaw,
            stagePitch = stagePitch,
            modifier = Modifier.fillMaxSize()
        )

        // 2. Top HUD & Sub-Header Pills + Live Mic / PeerJS Permission Pill
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .alpha(hudAlpha)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            RoomTopHudBar(
                roomTitle = uiState.activeRoom.title,
                roomNumericId = uiState.activeRoom.displayRoomId,
                memberCount = uiState.activeRoom.memberCountLabel,
                roomAvatar = uiState.activeRoom.roomAvatar,
                coverResId = uiState.activeRoom.coverResId,
                canEditRoomAvatar = canEditRoomAvatar,
                isHost = isHost,
                isMusicPlaying = uiState.localMusicState.isPlaying,
                isMusicPlayerOpen = uiState.isMusicPlayerOpen,
                isSpeakerMuted = uiState.isSpeakerMuted,
                onRoomTitleTap = onOpenRoomDetails,
                onRoomAvatarTap = {
                    if (canEditRoomAvatar) {
                        showChangeRoomDpSheet = true
                    } else {
                        onOpenRoomDetails()
                    }
                },
                onCopyRoomId = { rid -> onShowToast("Copied Room ID: $rid") },
                onMusicTap = { onToggleMusicPlayer(null) },
                onToggleSpeakerMute = onToggleSpeakerMute,
                onShareTap = onShareClick,
                onCameraResetTap = onResetCamera,
                onCloseTap = onCloseRoom
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Sub-header pills: Live Host on left, Coin Balance + Recharge (+) & Grab the Top on right
            val liveHost = uiState.seats.firstOrNull { it.isHost }?.occupant
            val headerBalanceText = remember(uiState.diamonds) {
                NumberFormat.getIntegerInstance(Locale.US).format(uiState.diamonds)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                RoomTop3GiftersPill(
                    topGifters = uiState.roomDailyLeaders.take(3),
                    onClick = onOpenRoomLeaderboard
                )

                Spacer(modifier = Modifier.width(6.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Compact obsidian/gold Messages Inbox shortcut with live Request badge
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Color(0xDD0D0D12))
                            .border(
                                1.dp,
                                if (pendingDmRequestCount > 0) Color(0xFFF5C451) else Color(0x66F5C451),
                                CircleShape
                            )
                            .clickable { onOpenInbox() }
                            .testTag("room_header_inbox_btn"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ChatBubbleOutline,
                            contentDescription = "Messages Inbox",
                            tint = Color(0xFFF5C451),
                            modifier = Modifier.size(16.dp)
                        )
                        if (pendingDmRequestCount > 0) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .clip(CircleShape)
                                    .background(Color(0xFFF5C451))
                                    .padding(horizontal = 4.dp, vertical = 1.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = pendingDmRequestCount.coerceAtMost(9).toString(),
                                    color = Color(0xFF0D0D12),
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }
                        }
                    }

                    // Glowing Coin Balance + "+" Recharge button
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .shadow(8.dp, RoundedCornerShape(20.dp), ambientColor = ClubGoldBright, spotColor = ClubGoldBright)
                            .clip(RoundedCornerShape(20.dp))
                            .background(Color(0xDD171A2F))
                            .border(
                                1.2.dp,
                                Brush.horizontalGradient(listOf(ClubGoldBright, ClubAmberGold)),
                                RoundedCornerShape(20.dp)
                            )
                            .clickable { onOpenRecharge() }
                            .testTag("room_header_recharge_btn")
                            .padding(start = 8.dp, end = 4.dp, top = 3.dp, bottom = 3.dp)
                    ) {
                        Text(text = "💎", fontSize = 11.sp)
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = headerBalanceText,
                            color = Color.White,
                            fontFamily = OutfitFontFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(listOf(ClubGoldBright, ClubAmberGold))
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = "Recharge Coins",
                                tint = Color(0xFF1A1002),
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(20.dp))
                            .background(
                                Brush.horizontalGradient(listOf(ClubOrangePromo, ClubAmberGold))
                            )
                            .clickable { onOpenRoomLeaderboard() }
                            .testTag("room_grab_top_pill")
                            .padding(horizontal = 9.dp, vertical = 5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.EmojiEvents,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "Top",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val mySvipTier = svipTierForLevel(uiState.mySvipLevel)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .shadow(
                                8.dp,
                                RoundedCornerShape(16.dp),
                                ambientColor = mySvipTier?.glowColor ?: ClubGoldBright,
                                spotColor = mySvipTier?.glowColor ?: ClubGoldBright
                            )
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        mySvipTier?.gradientEnd ?: Color(0xFFB45309),
                                        mySvipTier?.gradientMid ?: ClubGoldBright,
                                        mySvipTier?.gradientStart ?: Color(0xFFF59E0B)
                                    )
                                )
                            )
                            .border(1.dp, Color.White.copy(alpha = 0.65f), RoundedCornerShape(16.dp))
                            .clickable { onOpenSvipStore() }
                            .padding(horizontal = 9.dp, vertical = 4.dp)
                            .testTag("room_header_svip_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.WorkspacePremium,
                            contentDescription = "Open SVIP Store",
                            tint = Color(0xFF1A1002),
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = if (uiState.mySvipLevel > 0) "SVIP ${uiState.mySvipLevel}" else "SVIP",
                            color = Color(0xFF1A1002),
                            fontFamily = OutfitFontFamily,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xBB0D0D12))
                            .border(1.dp, ClubGoldBright.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                            .clickable {
                                if (liveHost != null) {
                                    onAuthorTap(liveHost)
                                } else {
                                    uiState.seats.firstOrNull { it.isHost }?.let(onSeatTap)
                                }
                            }
                            .testTag("room_hourly_rank_pill")
                            .padding(start = 3.dp, end = 8.dp, top = 2.dp, bottom = 2.dp)
                    ) {
                        UserAvatarCircle(
                            avatar = liveHost?.avatar ?: uiState.currentUser.avatar,
                            size = 20.dp,
                            borderWidth = 1.2.dp
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (liveHost != null) "Host: ${liveHost.name.substringBefore(" ")}" else "Claim Host",
                            color = ClubGoldBright,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (uiState.isAdminUser) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .shadow(6.dp, RoundedCornerShape(14.dp), ambientColor = ClubGoldBright, spotColor = ClubGoldBright)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Brush.horizontalGradient(listOf(Color(0xFF422006), Color(0xFF713F12))))
                                .border(1.dp, ClubGoldBright.copy(alpha = 0.85f), RoundedCornerShape(14.dp))
                                .padding(horizontal = 9.dp, vertical = 4.dp)
                                .testTag("room_admin_crown_badge")
                        ) {
                            Text(
                                text = "👑 ADMIN",
                                color = ClubGoldBright,
                                fontFamily = OutfitFontFamily,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.6.sp
                            )
                        }
                    }
                }

                if (uiState.isAdminUser) {
                    val pendingCount = uiState.pendingRechargeOrders.size + uiState.pendingSvipOrders.size
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .shadow(8.dp, RoundedCornerShape(18.dp), ambientColor = ClubGoldBright, spotColor = ClubGoldBright)
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color(0xEE181A2E))
                            .border(1.2.dp, ClubGoldBright, RoundedCornerShape(18.dp))
                            .clickable { onOpenAdminPanel() }
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                            .testTag("room_admin_panel_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AdminPanelSettings,
                            contentDescription = "Open Admin Panel",
                            tint = ClubGoldBright,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (pendingCount > 0) "Admin Panel ($pendingCount)" else "Admin Panel",
                            color = Color.White,
                            fontFamily = OutfitFontFamily,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1
                        )
                    }
                }
            }

            // Visible "Tap to Enable Sound" banner if system AudioFocus / playback is suspended
            AnimatedVisibility(
                visible = uiState.audioContextState == AudioContextState.SUSPENDED && !uiState.isSpeakerMuted
            ) {
                TapToEnableSoundBanner(
                    onEnableSound = onEnableSound,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }

            // Compact collapsible Live Voice Diagnostic Strip (Mic, PeerJS, AudioCtx, Peers + ICE states)
            CollapsibleVoiceDiagnosticStrip(
                micStatus = uiState.micStatus,
                peerMeshStatus = uiState.peerMeshStatus,
                peerErrorMessage = uiState.peerErrorMessage,
                audioContextState = uiState.audioContextState,
                peerIceDiagnostics = uiState.peerIceDiagnostics,
                showManualReconnect = uiState.showManualReconnect,
                isAutoRetrying = uiState.isAutoRetrying,
                localRms = uiState.seatRmsLevels[uiState.userSeatNumber] ?: 0f,
                onRetryMicPermission = onRetryMicPermission,
                onReconnectAudio = onReconnectAudio,
                modifier = Modifier.padding(top = 6.dp)
            )

            // Non-blocking Live Room PK Battle Clash Overlay Bar (Crimson vs. Imperial Gold)
            val activePk = uiState.activePkBattle
            if (activePk != null && activePk.isActive(System.currentTimeMillis())) {
                LivePkBattleOverlayBar(
                    battle = activePk,
                    canEndEarly = isHost || uiState.isAdminUser,
                    onEndEarly = onEndPkEarly,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
        }

        // 3. Floating Right Rail: Active Golden Lucky Pocket Badge
        if (activeLuckyPockets.isNotEmpty()) {
            val topPocket = activeLuckyPockets.first()
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .alpha(hudAlpha)
                    .padding(end = 12.dp, top = 46.dp)
            ) {
                FloatingGoldenPocketBadge(
                    remainingCount = topPocket.remainingCount,
                    totalCount = topPocket.totalCount,
                    activePocketCount = activeLuckyPockets.size,
                    onClick = onOpenLatestLuckyPocket
                )
            }
        }

        // 4. Bottom Live Chat Feed + Input Bar + Collapsible Gift Panel
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .alpha(hudAlpha)
                .navigationBarsPadding()
        ) {
            // Subtle 3D orbit hint when gift tray is collapsed
            AnimatedVisibility(visible = !uiState.isGiftTrayOpen) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Live scrolling chat feed (honest empty prompt when no real messages yet)
                    if (uiState.chatMessages.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 12.dp, vertical = 4.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0x880D1223))
                                .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(14.dp))
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = "Live room ready • Tap any empty mic seat to speak or send a message below!",
                                color = Color(0xFFCBD5E1),
                                fontSize = 11.5.sp
                            )
                        }
                    } else {
                        LazyColumn(
                            state = chatListState,
                            modifier = Modifier
                                .fillMaxWidth(0.84f)
                                .heightIn(max = 158.dp)
                                .padding(horizontal = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            contentPadding = PaddingValues(vertical = 4.dp)
                        ) {
                            items(uiState.chatMessages, key = { it.id }) { msg ->
                                if (msg.luckyPocketId != null) {
                                    val linkedPocket = uiState.luckyPockets.firstOrNull { it.pocketId == msg.luckyPocketId }
                                    LuckyPocketChatCard(
                                        senderName = msg.author.name,
                                        messageText = msg.text,
                                        isActive = linkedPocket?.isActive ?: true,
                                        remainingLabel = linkedPocket?.let {
                                            if (it.isActive) "${it.remainingCount}/${it.totalCount} left" else "Finished"
                                        } ?: "Tap to Open",
                                        onClick = { onOpenLuckyPocket(msg.luckyPocketId) }
                                    )
                                } else {
                                    LiveChatBubble(
                                        message = msg,
                                        onAuthorTap = { onAuthorTap(msg.author) }
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Bottom Chat Input & Action Bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // Message input field
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .clip(RoundedCornerShape(24.dp))
                                .background(Color(0xBB111628))
                                .border(1.dp, StageBorderGlass, RoundedCornerShape(24.dp))
                                .padding(horizontal = 14.dp)
                        ) {
                            Box(modifier = Modifier.weight(1f)) {
                                if (chatInput.isEmpty()) {
                                    Text(
                                        text = "Say hi or tap any mic seat to speak...",
                                        color = Color(0xFF9CA3AF),
                                        fontSize = 12.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                BasicTextField(
                                    value = chatInput,
                                    onValueChange = { chatInput = it },
                                    singleLine = true,
                                    textStyle = TextStyle(color = Color.White, fontSize = 13.sp),
                                    cursorBrush = SolidColor(ClubGoldBright),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("room_chat_input")
                                )
                            }
                            if (chatInput.isNotBlank()) {
                                IconButton(
                                    onClick = {
                                        onSendChat(chatInput)
                                        chatInput = ""
                                    },
                                    modifier = Modifier
                                        .size(34.dp)
                                        .testTag("room_chat_send_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Send,
                                        contentDescription = "Send Chat",
                                        tint = ClubGoldBright,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        // Mic Mute / Unmute & Step-Down controls when seated (48.dp touch targets)
                        if (uiState.userSeatNumber > 0) {
                            val isSeatedHostMuted = uiState.userSeatNumber in uiState.hostMutedSeats
                            val isMicEffectivelyMuted = uiState.isUserMuted || isSeatedHostMuted
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .semantics {
                                        contentDescription = if (isMicEffectivelyMuted) "Unmute My Mic" else "Mute My Mic"
                                        role = Role.Button
                                    }
                                    .clickable { onToggleMute() }
                                    .testTag("room_mic_mute_btn"),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .shadow(
                                            elevation = 8.dp,
                                            shape = CircleShape,
                                            ambientColor = if (isMicEffectivelyMuted) Color(0xFFEF4444) else Color(0xFF10B981)
                                        )
                                        .clip(CircleShape)
                                        .background(
                                            if (isMicEffectivelyMuted) {
                                                Brush.radialGradient(listOf(Color(0xFFDC2626), Color(0xFF7F1D1D)))
                                            } else {
                                                Brush.radialGradient(listOf(Color(0xFF16A34A), Color(0xFF065F46)))
                                            }
                                        )
                                        .border(
                                            width = 1.5.dp,
                                            color = if (isMicEffectivelyMuted) Color(0xFFFCA5A5) else Color(0xFFF5C451),
                                            shape = CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (isMicEffectivelyMuted) Icons.Filled.MicOff else Icons.Filled.Mic,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(21.dp).padding(bottom = 2.dp)
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(Color(0xFF0D0D12))
                                        .border(
                                            0.7.dp,
                                            if (isMicEffectivelyMuted) Color(0xFFF87171) else Color(0xFFF5C451),
                                            RoundedCornerShape(6.dp)
                                        )
                                        .padding(horizontal = 4.dp, vertical = 0.5.dp)
                                ) {
                                    Text(
                                        text = if (isMicEffectivelyMuted) "Muted" else "Mic",
                                        color = if (isMicEffectivelyMuted) Color(0xFFFCA5A5) else Color(0xFFF5C451),
                                        fontSize = 6.5.sp,
                                        lineHeight = 7.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .semantics {
                                        contentDescription = "Leave Mic Seat"
                                        role = Role.Button
                                    }
                                    .clickable { onLeaveSeat() }
                                    .testTag("room_leave_seat_btn"),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xDD0D0D12))
                                        .border(1.2.dp, Color(0x88F5C451), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.KeyboardArrowDown,
                                        contentDescription = null,
                                        tint = Color(0xFFF5C451),
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        }

                        // Single "Delicious" (Greedy Food Wheel) Trigger Button — Dark Obsidian & Gold
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .semantics {
                                    contentDescription = "Open Delicious Game"
                                    role = Role.Button
                                }
                                .clickable { onOpenDeliciousGame() }
                                .testTag("room_delicious_game_btn"),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .shadow(8.dp, CircleShape, ambientColor = Color(0xFFF5C451))
                                    .clip(CircleShape)
                                    .background(
                                        Brush.radialGradient(
                                            listOf(
                                                Color(0xFF2A210D),
                                                Color(0xFF0D0D12)
                                            )
                                        )
                                    )
                                    .border(1.5.dp, Color(0xFFF5C451), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "🍕",
                                    fontSize = 20.sp,
                                    modifier = Modifier.padding(bottom = 6.dp)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color(0xFF0D0D12))
                                    .border(0.8.dp, Color(0xFFF5C451), RoundedCornerShape(6.dp))
                                    .padding(horizontal = 4.dp, vertical = 0.5.dp)
                            ) {
                                Text(
                                    text = "Delicious",
                                    color = Color(0xFFF5C451),
                                    fontSize = 7.sp,
                                    lineHeight = 8.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        // Glowing Red-and-Gold Lucky Pocket Trigger Button
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .shadow(10.dp, CircleShape, ambientColor = Color(0xFFDC2626))
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(listOf(Color(0xFFEF4444), Color(0xFF991B1B)))
                                )
                                .border(1.5.dp, ClubGoldBright, CircleShape)
                                .clickable { onOpenLuckyPocketCreate() }
                                .testTag("room_open_lucky_pocket_btn"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "🧧",
                                fontSize = 21.sp
                            )
                        }

                        // Gift Box Trigger Button
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .shadow(10.dp, CircleShape, ambientColor = ClubOrangePromo)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(listOf(Color(0xFFFF4D8D), ClubOrangePromo))
                                )
                                .border(1.5.dp, ClubGoldBright, CircleShape)
                                .clickable { onToggleGiftTray(true) }
                                .testTag("room_open_gift_tray_btn"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CardGiftcard,
                                contentDescription = "Open Gift Tray",
                                tint = Color.White,
                                modifier = Modifier.size(23.dp)
                            )
                        }
                    }
                }
            }

            // 5. Collapsible Gift Panel at bottom
            AnimatedVisibility(
                visible = uiState.isGiftTrayOpen,
                enter = expandVertically(expandFrom = Alignment.Bottom) + fadeIn(),
                exit = shrinkVertically(shrinkTowards = Alignment.Bottom) + fadeOut()
            ) {
                CollapsibleGiftTrayPanel(
                    uiState = uiState,
                    gifts = giftsInSelectedCategory,
                    onCollapse = { onToggleGiftTray(false) },
                    onSelectCategory = onSelectGiftCategory,
                    onSelectGift = onSelectGift,
                    onSelectRecipient = onSelectRecipient,
                    onSelectQuantity = onSelectQuantity,
                    onSendGift = onSendGift,
                    onOpenRecharge = onOpenRecharge,
                    onOpenSvipStore = onOpenSvipStore,
                    onShowToast = onShowToast
                )
            }
        }

        // 6. Floating Host-Only Phone-Local Music Mini-Player Sheet
        AnimatedVisibility(
            visible = uiState.isMusicPlayerOpen && isHost,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            LocalMusicMiniPlayerSheet(
                state = uiState.localMusicState,
                onSelectSongUri = onSelectMusicUri,
                onTogglePlayPause = onToggleMusicPlayPause,
                onSeekTo = onSeekMusic,
                onToggleLoop = onToggleMusicLoop,
                onVolumeChange = onMusicVolumeChange,
                onDismiss = { onToggleMusicPlayer(false) },
                onPickerLaunching = onMusicPickerLaunching,
                onAddSongUris = onAddMusicUris,
                onAddSongUrl = onAddMusicUrl,
                onPlaySavedSong = onPlaySavedSong,
                onDeleteSavedSong = onDeleteSavedSong
            )
        }

        // 7. Dedicated Full-Screen 3D Takeover Viewport for gifts >= 500,000 diamonds
        // Renders above the dimmed HUD; ProfilePopupCard3D in MainActivity stays above this so
        // tapping either name opens the 3D Tilted Profile Card without exiting the takeover.
        if (activeTakeover != null) {
            CinematicMegaTakeoverOverlay(
                effect = activeTakeover,
                queuedCount = uiState.queuedTieredGiftCount,
                onSenderProfileClick = {
                    activeTakeover.senderProfile?.let(onAuthorTap)
                },
                onRecipientProfileClick = {
                    val target = activeTakeover.recipientProfile
                        ?: uiState.seats.firstOrNull { it.isHost }?.occupant
                        ?: uiState.seats.firstOrNull { it.occupant != null }?.occupant
                    target?.let(onAuthorTap)
                },
                modifier = Modifier.fillMaxSize()
            )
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TapToEnableSoundBanner(
    onEnableSound: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xDD422006))
            .border(1.dp, ClubAmberGold.copy(alpha = 0.85f), RoundedCornerShape(14.dp))
            .clickable { onEnableSound() }
            .testTag("enable_sound_banner")
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                contentDescription = null,
                tint = ClubGoldBright,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = "Room audio paused — tap to enable sound",
                color = Color.White,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(ClubAmberGold)
                .padding(horizontal = 10.dp, vertical = 5.dp)
        ) {
            Text(
                text = "Tap to Enable Sound",
                color = Color(0xFF1E1B18),
                fontSize = 10.5.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CollapsibleVoiceDiagnosticStrip(
    micStatus: MicLiveStatus,
    peerMeshStatus: PeerMeshStatus,
    peerErrorMessage: String?,
    audioContextState: AudioContextState,
    peerIceDiagnostics: Map<String, PeerIceDiagnostic>,
    showManualReconnect: Boolean,
    isAutoRetrying: Boolean,
    localRms: Float,
    onRetryMicPermission: () -> Unit,
    onReconnectAudio: () -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }

    val hasFailedPeer = peerIceDiagnostics.values.any {
        it.iceState == PeerIceDiagnosticState.FAILED && it.retriesExhausted
    }
    val needsReconnect = showManualReconnect
    val connectedCount = peerIceDiagnostics.values.count { it.iceState == PeerIceDiagnosticState.CONNECTED }
    val totalCount = peerIceDiagnostics.size

    val micLabel = when (micStatus) {
        MicLiveStatus.LIVE_MIC_ON -> "Live"
        MicLiveStatus.MUTED -> "Muted"
        MicLiveStatus.MIC_BLOCKED -> "Blocked"
        MicLiveStatus.CONNECTING -> "Connecting"
        MicLiveStatus.OFF_SEAT -> "Off Seat"
    }

    val peerJsLabel = when {
        isAutoRetrying -> "Retrying..."
        peerMeshStatus == PeerMeshStatus.OPEN -> "Open"
        peerMeshStatus == PeerMeshStatus.CONNECTING -> "Connecting"
        peerMeshStatus == PeerMeshStatus.ERROR && showManualReconnect -> {
            val short = peerErrorMessage?.take(18)?.ifBlank { "Socket" } ?: "Socket"
            "Error ($short)"
        }
        peerMeshStatus == PeerMeshStatus.ERROR -> "Retrying..."
        else -> "Idle"
    }

    val audioLabel = if (audioContextState == AudioContextState.RUNNING) "Running" else "Suspended"

    val pillDotColor = when {
        micStatus == MicLiveStatus.MIC_BLOCKED || needsReconnect -> Color(0xFFF87171)
        peerMeshStatus == PeerMeshStatus.OPEN && (micStatus == MicLiveStatus.LIVE_MIC_ON || connectedCount > 0) -> ClubGreenOnline
        else -> ClubAmberGold
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xB80D1326))
                .border(1.dp, pillDotColor.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                .clickable { expanded = !expanded }
                .testTag("room_live_mic_status_pill")
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(pillDotColor)
            )
            Icon(
                imageVector = if (needsReconnect || micStatus == MicLiveStatus.MIC_BLOCKED) {
                    Icons.Filled.WarningAmber
                } else {
                    Icons.Filled.GraphicEq
                },
                contentDescription = "Voice Diagnostics",
                tint = pillDotColor,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = "Mic: $micLabel • PeerJS: $peerJsLabel • Peers: $connectedCount/$totalCount",
                color = Color.White,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )

            if (micStatus == MicLiveStatus.LIVE_MIC_ON) {
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.Bottom) {
                    listOf(0.15f, 0.35f, 0.58f, 0.80f).forEach { threshold ->
                        val lit = localRms >= threshold
                        Box(
                            modifier = Modifier
                                .width(2.5.dp)
                                .height((5 + threshold * 7).dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(if (lit) ClubGreenOnline else Color(0x44FFFFFF))
                        )
                    }
                }
            }

            if (micStatus == MicLiveStatus.MIC_BLOCKED) {
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFFEF4444))
                        .clickable { onRetryMicPermission() }
                        .testTag("mic_permission_retry_btn")
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "Retry Mic",
                        color = Color.White,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            } else if (needsReconnect) {
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFFDC2626))
                        .clickable { onReconnectAudio() }
                        .testTag("reconnect_audio_btn")
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "Reconnect Audio",
                        color = Color.White,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            Icon(
                imageVector = Icons.Filled.KeyboardArrowDown,
                contentDescription = if (expanded) "Collapse Voice Diagnostics" else "Expand Voice Diagnostics",
                tint = Color(0xFFCBD5E1),
                modifier = Modifier.size(15.dp)
            )
        }

        AnimatedVisibility(visible = expanded) {
            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .padding(top = 5.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xD80A0F1F))
                    .border(1.dp, StageBorderGlass, RoundedCornerShape(14.dp))
                    .padding(10.dp)
                    .testTag("voice_diagnostic_expanded_panel")
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DiagnosticMetricChip(
                        label = "Mic",
                        value = micLabel,
                        accent = if (micStatus == MicLiveStatus.LIVE_MIC_ON) ClubGreenOnline else if (micStatus == MicLiveStatus.MIC_BLOCKED) Color(0xFFF87171) else ClubAmberGold
                    )
                    DiagnosticMetricChip(
                        label = "PeerJS",
                        value = peerJsLabel,
                        accent = when (peerMeshStatus) {
                            PeerMeshStatus.OPEN -> ClubGreenOnline
                            PeerMeshStatus.ERROR -> Color(0xFFF87171)
                            else -> ClubAmberGold
                        }
                    )
                    DiagnosticMetricChip(
                        label = "Audio",
                        value = audioLabel,
                        accent = if (audioContextState == AudioContextState.RUNNING) ClubGreenOnline else ClubAmberGold
                    )
                    DiagnosticMetricChip(
                        label = "Peers",
                        value = "$connectedCount/$totalCount active",
                        accent = if (hasFailedPeer) Color(0xFFF87171) else ClubCyanGlow
                    )
                }

                if (peerIceDiagnostics.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        peerIceDiagnostics.values.forEach { diag ->
                            val stateText = when (diag.iceState) {
                                PeerIceDiagnosticState.CHECKING -> "checking"
                                PeerIceDiagnosticState.CONNECTED -> "connected"
                                PeerIceDiagnosticState.FAILED -> "failed"
                            }
                            val stateColor = when (diag.iceState) {
                                PeerIceDiagnosticState.CHECKING -> ClubAmberGold
                                PeerIceDiagnosticState.CONNECTED -> ClubGreenOnline
                                PeerIceDiagnosticState.FAILED -> Color(0xFFF87171)
                            }
                            val roleLabel = if (diag.seatNumber in 1..12) "Mic #${diag.seatNumber}" else diag.displayName.take(10)
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0x661E293B))
                                    .border(1.dp, stateColor.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
                                    .padding(horizontal = 7.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = "$roleLabel: $stateText",
                                    color = stateColor,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                } else {
                    Text(
                        text = "No remote peers in room yet — listener & speaker streams connect automatically.",
                        color = Color(0xFF94A3B8),
                        fontSize = 10.sp
                    )
                }

                if (needsReconnect) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFFDC2626))
                            .clickable { onReconnectAudio() }
                            .testTag("reconnect_audio_expanded_btn")
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = "Reconnect Audio",
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Reconnect Audio",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DiagnosticMetricChip(
    label: String,
    value: String,
    accent: Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF162038))
            .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
            .padding(horizontal = 7.dp, vertical = 3.dp)
    ) {
        Text(
            text = "$label: ",
            color = Color(0xFF94A3B8),
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium
        )
        Text(
            text = value,
            color = accent,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun RoomTopHudBar(
    roomTitle: String,
    roomNumericId: String,
    memberCount: String,
    roomAvatar: String,
    coverResId: Int,
    canEditRoomAvatar: Boolean,
    isHost: Boolean,
    isMusicPlaying: Boolean,
    isMusicPlayerOpen: Boolean,
    isSpeakerMuted: Boolean,
    onRoomTitleTap: () -> Unit,
    onRoomAvatarTap: () -> Unit,
    onCopyRoomId: (String) -> Unit,
    onMusicTap: () -> Unit,
    onToggleSpeakerMute: () -> Unit,
    onShareTap: () -> Unit,
    onCameraResetTap: () -> Unit,
    onCloseTap: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    val discTransition = rememberInfiniteTransition(label = "roomTitleDiscSpin")
    val discRotation by discTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "discRotation"
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Room thumbnail + title (+ spinning disc while local music plays) + copyable 6-digit Room ID + member count
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .weight(1f, fill = false)
                .clip(RoundedCornerShape(24.dp))
                .background(Color(0xAA0E1324))
                .border(1.dp, StageBorderGlass, RoundedCornerShape(24.dp))
                .clickable { onRoomTitleTap() }
                .testTag("room_header_title_pill")
                .padding(start = 5.dp, end = 10.dp, top = 4.dp, bottom = 4.dp)
        ) {
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(36.dp)
                    .clickable(enabled = canEditRoomAvatar) { onRoomAvatarTap() }
                    .testTag("room_header_avatar_btn"),
                contentAlignment = Alignment.Center
            ) {
                RoomCoverImage(
                    roomAvatar = roomAvatar,
                    fallbackResId = coverResId,
                    contentDescription = if (canEditRoomAvatar) "Change Room DP" else roomTitle,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .border(
                            width = if (canEditRoomAvatar) 1.dp else 0.dp,
                            color = if (canEditRoomAvatar) ClubGoldBright.copy(alpha = 0.7f) else Color.Transparent,
                            shape = RoundedCornerShape(12.dp)
                        )
                )
                if (canEditRoomAvatar) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(ClubGoldBright)
                            .border(1.dp, Color(0xFF0E1324), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PhotoCamera,
                            contentDescription = "Edit Room DP",
                            tint = Color(0xFF1A1002),
                            modifier = Modifier.size(8.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.width(6.dp))
            Column {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = roomTitle,
                        color = Color.White,
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (isMusicPlaying) {
                        Icon(
                            imageVector = Icons.Filled.Album,
                            contentDescription = "Music Playing",
                            tint = ClubGoldBright,
                            modifier = Modifier
                                .size(14.dp)
                                .rotate(discRotation)
                                .testTag("room_title_spinning_disc")
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(6.dp))
                            .clickable {
                                clipboard.setText(AnnotatedString(roomNumericId))
                                onCopyRoomId(roomNumericId)
                            }
                            .testTag("room_header_copy_id_btn")
                    ) {
                        Text(
                            text = "ID: $roomNumericId",
                            color = ClubGoldBright,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1
                        )
                        Icon(
                            imageVector = Icons.Filled.ContentCopy,
                            contentDescription = "Copy Room ID",
                            tint = ClubGoldBright,
                            modifier = Modifier.size(10.dp)
                        )
                    }
                    Text(
                        text = "• $memberCount",
                        color = Color(0xFFCBD5E1),
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(6.dp))

        // Right controls: (Host Only) Music Note, Speaker Mute Toggle, Share, Close X
        Row(
            horizontalArrangement = Arrangement.spacedBy(0.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isHost) {
                HudRoundButton(
                    icon = Icons.Filled.MusicNote,
                    contentDescription = "Local Room Music",
                    tag = "room_music_player_btn",
                    tint = if (isMusicPlaying || isMusicPlayerOpen) ClubGoldBright else Color.White,
                    onClick = onMusicTap
                )
            }
            HudRoundButton(
                icon = if (isSpeakerMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                contentDescription = if (isSpeakerMuted) "Unmute Room Audio" else "Mute Room Audio",
                tag = "room_speaker_mute_btn",
                tint = if (isSpeakerMuted) Color(0xFFF87171) else ClubGoldBright,
                onClick = onToggleSpeakerMute
            )
            HudRoundButton(
                icon = Icons.Filled.Share,
                contentDescription = "Invite / Share Room",
                tag = "room_invite_share_btn",
                tint = ClubGoldBright,
                borderColor = ClubGoldBright.copy(alpha = 0.65f),
                containerColor = Color(0xCC1B1508),
                onClick = onShareTap
            )
            HudRoundButton(
                icon = Icons.Filled.Close,
                contentDescription = "Minimize Room",
                tag = "room_close_btn",
                onClick = onCloseTap
            )
        }
    }
}

@Composable
private fun HudRoundButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    tag: String,
    tint: Color = Color.White,
    borderColor: Color = StageBorderGlass,
    containerColor: Color = Color(0xAA0E1324),
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clickable { onClick() }
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(containerColor)
                .border(1.dp, borderColor, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun FloatingGoldenPocketBadge(
    remainingCount: Int,
    totalCount: Int,
    activePocketCount: Int,
    onClick: () -> Unit
) {
    val pulse = rememberInfiniteTransition(label = "floatingPocketPulse")
    val glowAlpha by pulse.animateFloat(
        initialValue = 0.65f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(820),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glowAlpha"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .shadow(12.dp, RoundedCornerShape(16.dp), ambientColor = ClubGoldBright)
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.verticalGradient(listOf(Color(0xFFDC2626), Color(0xFF7F1D1D)))
            )
            .border(1.5.dp, ClubGoldBright.copy(alpha = glowAlpha), RoundedCornerShape(16.dp))
            .clickable { onClick() }
            .testTag("floating_lucky_pocket_badge")
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        Text(text = "🧧", fontSize = 20.sp)
        Text(
            text = if (activePocketCount > 1) "$activePocketCount Drops" else "$remainingCount/$totalCount",
            color = ClubGoldBright,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Black
        )
    }
}

@Composable
private fun LuckyPocketChatCard(
    senderName: String,
    messageText: String,
    isActive: Boolean,
    remainingLabel: String,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(
                if (isActive) {
                    Brush.horizontalGradient(listOf(Color(0xEE991B1B), Color(0xEED97706)))
                } else {
                    Brush.horizontalGradient(listOf(Color(0xCC450A0A), Color(0xCC3B1D0A)))
                }
            )
            .border(
                width = 1.2.dp,
                color = if (isActive) ClubGoldBright else ClubGoldBright.copy(alpha = 0.4f),
                shape = RoundedCornerShape(14.dp)
            )
            .clickable { onClick() }
            .testTag("lucky_pocket_chat_card")
            .padding(horizontal = 10.dp, vertical = 7.dp)
    ) {
        Text(text = "🧧", fontSize = 24.sp)
        Spacer(modifier = Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "$senderName dropped a Lucky Pocket!",
                color = ClubGoldBright,
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = messageText,
                color = Color.White,
                fontSize = 11.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(6.dp))
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(if (isActive) ClubGoldBright else Color(0x881E293B))
                .padding(horizontal = 7.dp, vertical = 3.dp)
        ) {
            Text(
                text = remainingLabel,
                color = if (isActive) Color(0xFF450A0A) else Color(0xFFCBD5E1),
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Black
            )
        }
    }
}

@Composable
private fun LiveChatBubble(
    message: ChatMessage,
    onAuthorTap: () -> Unit
) {
    val effectiveSvip = maxOf(message.svipLevel, message.author.svipLevel)
    val svipTier = svipTierForLevel(effectiveSvip)

    if (message.isEntryBanner && svipTier != null) {
        val isSupreme = effectiveSvip == 10
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .clip(RoundedCornerShape(14.dp))
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Color(0xF2100C08),
                            svipTier.gradientEnd.copy(alpha = 0.80f),
                            svipTier.gradientStart.copy(alpha = 0.72f)
                        )
                    )
                )
                .border(
                    width = if (isSupreme) 1.6.dp else 1.2.dp,
                    brush = Brush.horizontalGradient(listOf(svipTier.gradientMid, Color.White, svipTier.glowColor)),
                    shape = RoundedCornerShape(14.dp)
                )
                .clickable { onAuthorTap() }
                .padding(horizontal = 9.dp, vertical = 6.dp)
        ) {
            SvipBadgePill(level = effectiveSvip, compact = true)
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = message.text,
                color = svipTier.chatTextColor,
                fontSize = if (isSupreme) 12.sp else 11.5.sp,
                fontWeight = FontWeight.ExtraBold,
                lineHeight = 14.sp
            )
        }
        return
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(
                when {
                    message.isGiftLog -> Brush.horizontalGradient(listOf(Color(0xCC3D1F0A), Color(0xAA241205)))
                    effectiveSvip >= 8 -> Brush.horizontalGradient(listOf(Color(0xE83B0A12), Color(0xE0260A06), Color(0xE83B0A12)))
                    effectiveSvip >= 4 -> Brush.horizontalGradient(listOf(Color(0xE02B1108), Color(0xD81B0B14)))
                    effectiveSvip >= 1 -> Brush.horizontalGradient(listOf(Color(0xDC221B0A), Color(0xCC131624)))
                    else -> Brush.horizontalGradient(listOf(Color(0x990D1223), Color(0x990D1223)))
                }
            )
            .border(
                width = if (effectiveSvip >= 4) 1.5.dp else 1.dp,
                brush = when {
                    message.isGiftLog -> Brush.horizontalGradient(listOf(ClubAmberGold.copy(alpha = 0.7f), ClubAmberGold.copy(alpha = 0.4f)))
                    effectiveSvip >= 8 -> Brush.horizontalGradient(listOf(Color(0xFFFFD54F), Color(0xFFDC2626), Color(0xFFFFD54F)))
                    effectiveSvip >= 4 -> Brush.horizontalGradient(listOf(Color(0xFFFF9800), Color(0xFFDC2626)))
                    effectiveSvip >= 1 -> Brush.horizontalGradient(listOf(Color(0xFFE5E7EB), Color(0xFFFFD54F)))
                    else -> Brush.horizontalGradient(listOf(Color.White.copy(alpha = 0.1f), Color.White.copy(alpha = 0.1f)))
                },
                shape = RoundedCornerShape(14.dp)
            )
            .clickable { onAuthorTap() }
            .padding(horizontal = 8.dp, vertical = 5.dp)
    ) {
        VipEquippedAvatarFrame(
            avatar = message.author.avatar,
            equippedFrameId = resolveEffectiveFrameId(
                message.author.equippedFrame,
                message.author.isOfficialReseller
            ),
            svipLevel = effectiveSvip,
            size = 24.dp
        )
        Spacer(modifier = Modifier.width(6.dp))
        Column {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (svipTier != null) {
                    SvipBadgePill(level = effectiveSvip, compact = true)
                }
                val effectiveNobility = maxOf(message.nobilityRank, message.author.nobilityRank)
                if (effectiveNobility > 0) {
                    NobilityCrestBadge(rankIndex = effectiveNobility, compact = true)
                }
                if (message.author.familyTag.isNotBlank()) {
                    FamilyTagBadge(
                        tag = message.author.familyTag,
                        crestId = message.author.familyCrest,
                        compact = true
                    )
                }
                if (message.author.isOfficialReseller) {
                    SecondaryResellerNamePlate(compact = true)
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(5.dp))
                        .background(
                            if (message.author.roleBadge == "Host") ClubGreenOnline else ClubBluePrimary
                        )
                        .padding(horizontal = 4.dp, vertical = 0.5.dp)
                ) {
                    Text(
                        text = message.author.roleBadge,
                        color = Color.White,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Text(
                    text = message.author.name,
                    color = when {
                        effectiveSvip >= 8 -> Color(0xFFFFF3C4)
                        effectiveSvip >= 4 -> Color(0xFFFFB74D)
                        svipTier != null -> svipTier.gradientMid
                        else -> ClubGoldBright
                    },
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            Text(
                text = if (message.giftEmoji != null) "${message.giftEmoji} ${message.text}" else message.text,
                color = when {
                    effectiveSvip >= 8 -> Color(0xFFFFE59A)
                    effectiveSvip >= 4 -> Color(0xFFFFD8B0)
                    svipTier != null -> svipTier.chatTextColor
                    else -> Color.White
                },
                fontSize = 12.sp,
                fontWeight = if (svipTier != null) FontWeight.Bold else FontWeight.Normal,
                lineHeight = 15.sp
            )
        }
    }
}

@Composable
private fun CollapsibleGiftTrayPanel(
    uiState: VoiceClubUiState,
    gifts: List<GiftItem>,
    onCollapse: () -> Unit,
    onSelectCategory: (GiftCategory) -> Unit,
    onSelectGift: (GiftItem) -> Unit,
    onSelectRecipient: (String) -> Unit,
    onSelectQuantity: (Int) -> Unit,
    onSendGift: () -> Unit,
    onOpenRecharge: () -> Unit,
    onOpenSvipStore: () -> Unit = {},
    onShowToast: (String) -> Unit = {}
) {
    var recipientMenuExpanded by remember { mutableStateOf(false) }
    val seatedUsers = remember(uiState.seats) {
        uiState.seats.mapNotNull { it.occupant }.distinctBy { it.id }
    }
    val selectedRecipientName = if (uiState.selectedRecipientId == "ALL") {
        "All Seated"
    } else {
        seatedUsers.find { it.id == uiState.selectedRecipientId }?.name?.substringBefore(" ")
            ?: "All Seated"
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
            .background(StageGlassDark)
            .border(1.dp, StageBorderGlass, RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
    ) {
        // 1. Orange promo banner: "Send the top gift could get top exposure!"
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(listOf(Color(0xFFFF6B00), Color(0xFFFF9E1B)))
                )
                .clickable {
                    val topGift = VoiceClubCatalog.gifts.firstOrNull { it.id == "imperial_universe" }
                        ?: VoiceClubCatalog.gifts.first()
                    onSelectCategory(topGift.category)
                    onSelectGift(topGift)
                }
                .padding(horizontal = 14.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "🔥 Send the top gift could get top exposure!",
                color = Color.White,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "Top Gift",
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.Filled.KeyboardArrowDown,
                    contentDescription = "Collapse Gift Tray",
                    tint = Color.White,
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(Color(0x33000000))
                        .clickable { onCollapse() }
                        .testTag("gift_tray_collapse_btn")
                )
            }
        }

        // 2. Dark status bar: user avatar, "Knight +100" progress bar, diamond balance, cart/recharge button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF0E1323))
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                UserAvatarCircle(
                    avatar = uiState.currentUser.avatar,
                    size = 30.dp,
                    borderWidth = 1.5.dp
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.width(126.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Knight +100",
                            color = ClubGoldBright,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "${uiState.knightXp}%",
                            color = Color(0xFF94A3B8),
                            fontSize = 10.sp
                        )
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    LinearProgressIndicator(
                        progress = { uiState.knightXp / 100f },
                        color = ClubAmberGold,
                        trackColor = Color(0xFF283048),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(4.dp))
                    )
                }
            }

            // Diamond balance + Cart/Recharge button
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF1A223A))
                    .border(1.dp, ClubCyanGlow.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                    .clickable { onOpenRecharge() }
                    .testTag("gift_recharge_btn")
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Text(text = "💎", fontSize = 13.sp)
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = remember(uiState.diamonds) {
                        NumberFormat.getIntegerInstance(Locale.US).format(uiState.diamonds)
                    },
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = OutfitFontFamily
                )
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.Filled.ShoppingCart,
                    contentDescription = "Recharge Diamonds",
                    tint = ClubGoldBright,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        // 3. Gift category tabs: Recent, Hot, Activity, SVIP, Local, Noble
        LazyRow(
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            items(GiftCategory.entries) { cat ->
                val selected = cat == uiState.selectedGiftCategory
                val isSvipOnlyTab = cat == GiftCategory.SVIP_GIFTS
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clickable { onSelectCategory(cat) }
                        .testTag("gift_cat_${cat.name}")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        if (isSvipOnlyTab) {
                            Icon(
                                imageVector = Icons.Filled.WorkspacePremium,
                                contentDescription = null,
                                tint = ClubGoldBright,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                        Text(
                            text = cat.label,
                            color = when {
                                selected && isSvipOnlyTab -> ClubGoldBright
                                selected -> Color.White
                                isSvipOnlyTab -> Color(0xFFFFD54F).copy(alpha = 0.8f)
                                else -> Color(0xFF94A3B8)
                            },
                            fontSize = 12.5.sp,
                            fontWeight = if (selected || isSvipOnlyTab) FontWeight.ExtraBold else FontWeight.Medium
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Box(
                        modifier = Modifier
                            .width(24.dp)
                            .height(2.5.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(if (selected) ClubGoldBright else Color.Transparent)
                    )
                }
            }
        }

        // 4. Scrollable 4-Column Tiered Gift Grid
        val rows = remember(gifts) { gifts.chunked(4) }
        val gridScrollState = rememberScrollState()
        val numberFormatter = remember { NumberFormat.getIntegerInstance(Locale.US) }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 148.dp, max = 186.dp)
                .verticalScroll(gridScrollState)
                .padding(horizontal = 10.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            rows.forEach { rowGifts ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowGifts.forEach { gift ->
                        val isSelected = uiState.selectedGift.id == gift.id
                        val isSvipLocked = gift.requiredSvipLevel > 0 && uiState.mySvipLevel < gift.requiredSvipLevel
                        val badgeColor = when {
                            gift.requiredSvipLevel >= 10 -> Color(0xFFDC2626)
                            gift.requiredSvipLevel >= 7 -> Color(0xFFEA580C)
                            gift.requiredSvipLevel >= 1 -> Color(0xFFB45309)
                            gift.badge in listOf("NOBLE", "MYTH", "KING", "MAX") -> Color(0xFF9333EA)
                            gift.badge in listOf("SVIP", "888") -> Color(0xFF0284C7)
                            gift.badge in listOf("LUX", "RARE") -> Color(0xFFD97706)
                            else -> Color(0xFFEF4444)
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    when {
                                        isSvipLocked -> Color(0xFF15121A)
                                        isSelected -> Color(0xFF232C4B)
                                        else -> Color(0xFF161C31)
                                    }
                                )
                                .border(
                                    width = if (isSelected) 1.8.dp else 1.dp,
                                    color = when {
                                        isSvipLocked -> ClubGoldBright.copy(alpha = 0.28f)
                                        isSelected -> ClubGoldBright
                                        else -> Color.White.copy(alpha = 0.08f)
                                    },
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable {
                                    if (isSvipLocked) {
                                        onShowToast("Unlock SVIP ${gift.requiredSvipLevel} to send ${gift.name}!")
                                        onOpenSvipStore()
                                    } else {
                                        onSelectGift(gift)
                                    }
                                }
                                .testTag("gift_item_${gift.id}")
                                .padding(vertical = 8.dp, horizontal = 4.dp)
                        ) {
                            if (gift.badge != null) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(badgeColor)
                                        .padding(horizontal = 4.dp, vertical = 1.dp)
                                ) {
                                    Text(
                                        text = gift.badge,
                                        color = Color.White,
                                        fontSize = 7.5.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                            if (isSvipLocked) {
                                Icon(
                                    imageVector = Icons.Filled.Lock,
                                    contentDescription = "Requires SVIP ${gift.requiredSvipLevel}",
                                    tint = ClubGoldBright,
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .size(13.dp)
                                )
                            }
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .alpha(if (isSvipLocked) 0.55f else 1f)
                            ) {
                                Text(text = gift.emoji, fontSize = 23.sp)
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = gift.name,
                                    color = if (isSvipLocked) Color(0xFFCBD5E1) else Color.White,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(text = "💎", fontSize = 8.5.sp)
                                    Spacer(modifier = Modifier.width(2.dp))
                                    Text(
                                        text = numberFormatter.format(gift.price),
                                        color = if (isSvipLocked) ClubGoldBright else ClubCyanGlow,
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                    // Pad remaining columns if fewer than 4 items
                    repeat(4 - rowGifts.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        // 5. Footer: Recipient dropdown, Quantity selector (1, 10, 99), and Blue "Send" button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Recipient dropdown
            Box {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color(0xFF1D253E))
                        .border(1.dp, StageBorderGlass, RoundedCornerShape(18.dp))
                        .clickable { recipientMenuExpanded = true }
                        .testTag("gift_recipient_dropdown")
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = "To: $selectedRecipientName",
                        color = Color.White,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Icon(
                        imageVector = Icons.Filled.KeyboardArrowDown,
                        contentDescription = "Choose recipient",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }

                DropdownMenu(
                    expanded = recipientMenuExpanded,
                    onDismissRequest = { recipientMenuExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("All Seated Speakers") },
                        onClick = {
                            onSelectRecipient("ALL")
                            recipientMenuExpanded = false
                        }
                    )
                    seatedUsers.forEach { user ->
                        val idSuffix = if (user.numericId.isNotBlank()) " • ID: ${user.numericId}" else ""
                        DropdownMenuItem(
                            text = { Text("${user.name} (${user.roleBadge})$idSuffix") },
                            onClick = {
                                onSelectRecipient(user.id)
                                recipientMenuExpanded = false
                            }
                        )
                    }
                }
            }

            // Quantity selector (1, 10, 99) + Blue Send button
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp))
                        .background(Color(0xFF1D253E))
                        .border(1.dp, ClubBluePrimary.copy(alpha = 0.6f), RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp))
                ) {
                    listOf(1, 10, 99).forEach { qty ->
                        val active = uiState.selectedQuantity == qty
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (active) ClubBluePrimary.copy(alpha = 0.4f) else Color.Transparent)
                                .clickable { onSelectQuantity(qty) }
                                .testTag("gift_qty_$qty")
                                .padding(horizontal = 9.dp, vertical = 9.dp)
                        ) {
                            Text(
                                text = "×$qty",
                                color = if (active) ClubGoldBright else Color.White,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }

                // Blue Send button
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(topEnd = 20.dp, bottomEnd = 20.dp))
                        .background(
                            Brush.horizontalGradient(listOf(ClubBluePrimary, Color(0xFF3B82F6)))
                        )
                        .clickable { onSendGift() }
                        .testTag("gift_send_button")
                        .padding(horizontal = 18.dp, vertical = 9.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Send",
                        color = Color.White,
                        fontFamily = OutfitFontFamily,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}

