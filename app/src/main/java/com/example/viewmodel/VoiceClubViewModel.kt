package com.example.viewmodel

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import androidx.compose.ui.graphics.Color
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.AudioContextState
import com.example.audio.DesiredRemotePeer
import com.example.audio.LocalMusicPlayerState
import com.example.audio.LocalPhoneMusicPlayer
import com.example.audio.SavedSongItem
import com.example.audio.MicLiveStatus
import com.example.audio.PeerIceDiagnostic
import com.example.audio.PeerIceDiagnosticState
import com.example.audio.PeerMeshStatus
import com.example.audio.VoiceAudioEngine
import com.example.data.Active3DGiftEffect
import com.example.data.AppScreen
import com.example.data.AvatarVisual
import com.example.data.ChatMessage
import com.example.data.CoinRechargeRepository
import com.example.data.DEFAULT_RESELLER_TITLE
import com.example.data.DiamondResellerRepository
import com.example.data.DiamondTransferRecord
import com.example.data.GameCardItem
import com.example.data.OfficialResellerRecord
import com.example.data.ResellerLedgerRecord
import com.example.data.ResellerLookupPreview
import com.example.data.ResellerStockStats
import com.example.data.GiftCategory
import com.example.data.GiftItem
import com.example.data.GiftOverlayTier
import com.example.data.LeaderboardEntry
import com.example.data.LeaderboardRepository
import com.example.data.LeaderboardScope
import com.example.data.LeaderboardTimeframe
import com.example.data.LivePresenceRecord
import com.example.data.LiveRoomRecord
import com.example.data.RoomBanRecord
import com.example.data.LiveUserProfileRecord
import com.example.data.LuckyPocketClaimRecord
import com.example.data.LuckyPocketRecord
import com.example.data.LuckyPocketRepository
import com.example.data.PaymentConfigRecord
import com.example.data.PersistedLocalPrefs
import com.example.data.QueuedTieredGiftEffect
import com.example.data.RechargeOrderRecord
import com.example.data.RechargePackage
import com.example.data.overlayTier
import com.example.data.FollowTargetRecord
import com.example.data.FollowedUserLiveEntry
import com.example.data.GlobalAnnouncementRecord
import com.example.data.GlobalPresenceRecord
import com.example.data.BlockedUserRecord
import com.example.data.DM_MSG_TYPE_ROOM_INVITE
import com.example.data.DM_STATUS_ACCEPTED
import com.example.data.DM_STATUS_BLOCKED
import com.example.data.DM_STATUS_DECLINED
import com.example.data.DM_STATUS_PENDING
import com.example.data.NobilityCycleOutcome
import com.example.data.NobilityRepository
import com.example.data.NobilityStateRecord
import com.example.data.PrivateChatMessage
import com.example.data.PrivateChatRepository
import com.example.data.PrivateChatThread
import com.example.data.RoomSummary
import com.example.data.RoundWinnerSummary
import com.example.data.SocialPresenceRepository
import com.example.data.StageLightingTheme
import com.example.data.SvipEntryBannerEvent
import com.example.data.SvipOrderRecord
import com.example.data.SvipRepository
import com.example.data.SvipTierSpec
import com.example.data.UserProfile
import com.example.data.VoiceClubCatalog
import com.example.data.VoiceClubFirestoreRepository
import com.example.data.VoiceClubPersistence
import com.example.data.VoiceSeat
import com.example.data.DEFAULT_ROOM_BACKGROUND_THEME_ID
import com.example.data.DailyCheckInState
import com.example.data.DailyRewardsRepository
import com.example.data.DailyTaskSpec
import com.example.data.DailyTasksState
import com.example.data.RoomBackgroundThemeSpec
import com.example.data.RoyalBoutiqueRepository
import com.example.data.TASK_ID_FOLLOW_OR_DM
import com.example.data.TASK_ID_PLAY_DELICIOUS
import com.example.data.TASK_ID_SEND_GIFT
import com.example.data.TASK_ID_STAY_ROOM_10M
import com.example.data.UserFrameInventory
import com.example.data.UserThemeInventory
import com.example.data.VipAvatarFrameSpec
import com.example.data.computePrivateChatId
import com.example.data.currentCalendarDateKey
import com.example.data.evaluateNobilityMonthlyCycle
import com.example.data.formatRewardDiamonds
import com.example.data.nobilityRankNameForIndex
import com.example.data.SECONDARY_RESELLER_FRAME_ID
import com.example.data.resolveEffectiveFrameId
import com.example.data.roomBackgroundThemeById
import com.example.data.FAMILY_GLORY_WIN_REWARD
import com.example.data.FamilyChatMessageRecord
import com.example.data.FamilyCrest
import com.example.data.FamilyJoinMode
import com.example.data.FamilyJoinRequestRecord
import com.example.data.FamilyMemberRecord
import com.example.data.FamilyRepository
import com.example.data.FamilyRole
import com.example.data.PkBattleMode
import com.example.data.PkBattleRecord
import com.example.data.PkBattleRepository
import com.example.data.PkTeam
import com.example.data.RoyalFamilyRecord
import com.example.data.pkTeamForSeatNumber
import com.example.data.svipTierForLevel
import com.example.data.toUserProfile
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

data class VoiceClubUiState(
    val currentScreen: AppScreen = AppScreen.HOME,
    val selectedHomeSubTab: Int = 0, // 0 = Room, 1 = Explore, 2 = Following
    val selectedFilterTab: String = "Trending",
    val searchQuery: String = "",
    val isSearchActive: Boolean = false,
    val currentUser: UserProfile = LiveUserProfileRecord().toUserProfile(),
    val currentUserRecord: LiveUserProfileRecord = LiveUserProfileRecord(),
    val activeRoom: RoomSummary = VoiceClubCatalog.rooms.first(),
    val rooms: List<RoomSummary> = VoiceClubCatalog.rooms,
    val liveRoomMembers: List<UserProfile> = emptyList(),
    val stageTheme: StageLightingTheme = StageLightingTheme.DESERT_SUNSET,
    val seats: List<VoiceSeat> = VoiceClubCatalog.buildEmptySeats(),
    val chatMessages: List<ChatMessage> = emptyList(),
    val diamonds: Int = 1200,
    val knightXp: Int = 0,
    val isJoined: Boolean = false,
    val userSeatNumber: Int = -1,
    val isUserMuted: Boolean = false,
    // Live audio, spatial 3D voice & WebRTC PeerJS signaling state
    val micStatus: MicLiveStatus = MicLiveStatus.OFF_SEAT,
    val peerMeshStatus: PeerMeshStatus = PeerMeshStatus.DISCONNECTED,
    val peerErrorMessage: String? = null,
    val audioContextState: AudioContextState = AudioContextState.SUSPENDED,
    val peerIceDiagnostics: Map<String, PeerIceDiagnostic> = emptyMap(),
    val showManualReconnect: Boolean = false,
    val isAutoRetrying: Boolean = false,
    val connectedPeerSeats: Set<Int> = emptySet(),
    val seatRmsLevels: Map<Int, Float> = emptyMap(),
    val remoteSpeakingSeats: Set<Int> = emptySet(),
    val hostMutedSeats: Set<Int> = emptySet(),
    val selectedActionSeatNumber: Int? = null,
    val isSpeakerMuted: Boolean = false,
    val localMonitorEnabled: Boolean = false,
    val isMusicPlayerOpen: Boolean = false,
    val localMusicState: LocalMusicPlayerState = LocalMusicPlayerState(),
    val pendingMicPermissionSeat: Int? = null,
    val activePeerIdLabel: String = "",
    val isGiftTrayOpen: Boolean = false,
    val selectedGiftCategory: GiftCategory = GiftCategory.HOT,
    val selectedGift: GiftItem = VoiceClubCatalog.gifts.first { it.id == "diamond_pock" },
    val selectedRecipientId: String = "ALL",
    val selectedQuantity: Int = 1,
    val recentGiftIds: List<String> = listOf("kiss", "diamond_pock", "golden_tree"),
    val active3DGiftEffects: List<Active3DGiftEffect> = emptyList(),
    val activeTieredGift: QueuedTieredGiftEffect? = null,
    val queuedTieredGiftCount: Int = 0,
    val selectedProfileUser: UserProfile? = null,
    val selectedProfileSeatNumber: Int? = null,
    val followedUserIds: Set<String> = emptySet(),
    val isRoomDetailsOpen: Boolean = false,
    val isRechargeModalOpen: Boolean = false,
    // Production INR Coin Recharge & Admin Panel state
    val isAdminUser: Boolean = false,
    val isAdminPanelOpen: Boolean = false,
    val paymentConfig: PaymentConfigRecord = PaymentConfigRecord(),
    val myRechargeOrders: List<RechargeOrderRecord> = emptyList(),
    val pendingRechargeOrders: List<RechargeOrderRecord> = emptyList(),
    val isRechargeActionBusy: Boolean = false,
    val activeWheelGame: GameCardItem? = null,
    val todaysPrize: Int = 0,
    // Real-time wall-clock synchronized food-ring game state
    val serverTimeOffsetMs: Long = 0L,
    val isClockSynced: Boolean = false,
    val foodRingResultHistory: List<Int> = emptyList(),
    val liveRoundSlotTotals: Map<Int, Int> = emptyMap(),
    val liveRoundTopWinner: RoundWinnerSummary? = null,
    // Real-time Lucky Pocket (Diamond Drop) state
    val luckyPockets: List<LuckyPocketRecord> = emptyList(),
    val isLuckyPocketCreateOpen: Boolean = false,
    val isLuckyPocketSubmitting: Boolean = false,
    val selectedLuckyPocketId: String? = null,
    val selectedLuckyPocketClaims: List<LuckyPocketClaimRecord> = emptyList(),
    val isLuckyPocketGrabbing: Boolean = false,
    val lastGrabbedPocketAmount: Int? = null,
    val cameraResetTick: Int = 0,
    val toastMessage: String? = null,
    // Permanent 6-digit Room creation & numeric ID lookup state
    val isCreateRoomDialogOpen: Boolean = false,
    val isCreatingRoom: Boolean = false,
    val searchedUserResult: UserProfile? = null,
    val searchedRoomResult: RoomSummary? = null,
    val searchedUserActiveRoom: RoomSummary? = null,
    val isSearchingNumericId: Boolean = false,
    val numericSearchError: String? = null,
    // Real-time Profile DP & Room Cover DP upload state
    val isUpdatingProfileDp: Boolean = false,
    val isUpdatingRoomDp: Boolean = false,
    // Real-time Follow & Global Live Presence state
    val followingTargets: List<FollowTargetRecord> = emptyList(),
    val globalOnlinePresence: Map<String, GlobalPresenceRecord> = emptyMap(),
    val followedUsersLive: List<FollowedUserLiveEntry> = emptyList(),
    val myFollowersCount: Int = 0,
    val myFollowingCount: Int = 0,
    val selectedProfileFollowersCount: Int = 0,
    val selectedProfileFollowingCount: Int = 0,
    // SVIP 1-10 Membership Store & Orders state
    val mySvipLevel: Int = 0,
    val isStealthModeEnabled: Boolean = false,
    val isSvipStoreOpen: Boolean = false,
    val mySvipOrders: List<SvipOrderRecord> = emptyList(),
    val pendingSvipOrders: List<SvipOrderRecord> = emptyList(),
    val isSvipActionBusy: Boolean = false,
    val activeSvipEntryBanner: SvipEntryBannerEvent? = null,
    val queuedSvipEntryCount: Int = 0,
    // 10-Tier Nobility ("Nobel") & Monthly Rank Protection state
    val myNobility: NobilityStateRecord = NobilityStateRecord(),
    val isNobilityActionBusy: Boolean = false,
    val activeGlobalAnnouncement: GlobalAnnouncementRecord? = null,
    // 1-on-1 Private Messaging (DM) with strict Message Request -> Accept / Decline / Block flow
    val isInboxOpen: Boolean = false,
    val inboxTab: Int = 0, // 0 = Chats, 1 = Requests
    val privateChats: List<PrivateChatThread> = emptyList(),
    val blockedUsers: List<BlockedUserRecord> = emptyList(),
    val activeDmPeer: UserProfile? = null,
    val activeDmChatId: String? = null,
    val activeDmThread: PrivateChatThread? = null,
    val activeDmMessages: List<PrivateChatMessage> = emptyList(),
    val isDmBusy: Boolean = false,
    // Real-time Room & Global "Top Gifters" Leaderboard (Daily & Weekly)
    val isLeaderboardOpen: Boolean = false,
    val leaderboardScope: LeaderboardScope = LeaderboardScope.ROOM,
    val leaderboardTimeframe: LeaderboardTimeframe = LeaderboardTimeframe.DAILY,
    val roomDailyLeaders: List<LeaderboardEntry> = emptyList(),
    val roomWeeklyLeaders: List<LeaderboardEntry> = emptyList(),
    val globalDailyLeaders: List<LeaderboardEntry> = emptyList(),
    val globalWeeklyLeaders: List<LeaderboardEntry> = emptyList(),
    // Royal Boutique / Style Store (VIP Avatar Frames & Room Background Themes)
    val myFrameInventory: UserFrameInventory = UserFrameInventory(),
    val myThemeInventory: UserThemeInventory = UserThemeInventory(),
    val isBoutiqueBusy: Boolean = false,
    // 7-Day Daily Check-in Streak & Daily VIP Tasks
    val dailyCheckIn: DailyCheckInState = DailyCheckInState(),
    val dailyTasks: DailyTasksState = DailyTasksState(),
    val isDailyRewardsOpen: Boolean = false,
    val isDailyRewardsBusy: Boolean = false,
    // Official Diamond Reseller System (2-Tier Stock Wallet + Customer Recharge Terminal)
    val isOfficialReseller: Boolean = false,
    val myResellerTitle: String = "",
    val resellerStock: Int = 0,
    val totalCustomerRecharges: Int = 0,
    val officialResellers: List<OfficialResellerRecord> = emptyList(),
    val adminResellerStatsMap: Map<String, ResellerStockStats> = emptyMap(),
    val isTransferModalOpen: Boolean = false,
    val transferLookupPreview: ResellerLookupPreview? = null,
    val transferLookupError: String? = null,
    val isTransferLookingUp: Boolean = false,
    val isTransferringDiamonds: Boolean = false,
    val lastTransferReceipt: DiamondTransferRecord? = null,
    val lastLedgerReceipt: ResellerLedgerRecord? = null,
    val transferHistory: List<DiamondTransferRecord> = emptyList(),
    val resellerLedger: List<ResellerLedgerRecord> = emptyList(),
    val adminResellerLookupPreview: ResellerLookupPreview? = null,
    val adminResellerLookupError: String? = null,
    val isResellerAdminBusy: Boolean = false,
    val activeDmInitialDraft: String = "",
    // Room 4-Digit Password Lock & Host Kick/Ban Moderation
    val pendingLockedRoom: RoomSummary? = null,
    val roomPinError: String? = null,
    val roomBannedUsers: List<RoomBanRecord> = emptyList(),
    // Royal Family / Club (Guild) System
    val isFamiliesHubOpen: Boolean = false,
    val isFamilyBusy: Boolean = false,
    val topFamilies: List<RoyalFamilyRecord> = emptyList(),
    val myFamily: RoyalFamilyRecord? = null,
    val myFamilyMembers: List<FamilyMemberRecord> = emptyList(),
    val myFamilyRequests: List<FamilyJoinRequestRecord> = emptyList(),
    val myFamilyMessages: List<FamilyChatMessageRecord> = emptyList(),
    // Live Room PK Battles
    val activePkBattle: PkBattleRecord? = null,
    val isPkSetupOpen: Boolean = false,
    val pkVictoryBannerBattle: PkBattleRecord? = null
) {
    val hasClaimableDailyReward: Boolean
        get() {
            val today = currentCalendarDateKey()
            val checkInReady = dailyCheckIn.isLoaded && !dailyCheckIn.hasClaimedToday(today)
            val tasksReady = dailyTasks.dateKey == today && dailyTasks.readyToClaimCount() > 0
            return checkInReady || tasksReady
        }
    fun incomingRequestsFor(myUid: String): List<PrivateChatThread> =
        privateChats.filter { it.isIncomingPendingFor(myUid) }

    fun acceptedAndOutgoingChatsFor(myUid: String): List<PrivateChatThread> =
        privateChats.filter {
            it.status == DM_STATUS_ACCEPTED || it.isOutgoingPendingFor(myUid)
        }

    fun pendingRequestCountFor(myUid: String): Int =
        privateChats.count { it.isIncomingPendingFor(myUid) }
}

class VoiceClubViewModel(
    private val repository: VoiceClubFirestoreRepository,
    private val firebaseUser: FirebaseUser,
    private val appContext: Context
) : ViewModel() {

    private val persistence = VoiceClubPersistence(appContext)
    private val luckyPocketRepo = LuckyPocketRepository(appContext)
    private val rechargeRepo = CoinRechargeRepository(appContext)
    private val svipRepo = SvipRepository(appContext)
    private val nobilityRepo = NobilityRepository(appContext)
    private val privateChatRepo = PrivateChatRepository(appContext)
    private val socialPresenceRepo = SocialPresenceRepository(appContext)
    private val leaderboardRepo = LeaderboardRepository(appContext)
    private val boutiqueRepo = RoyalBoutiqueRepository(appContext)
    private val dailyRewardsRepo = DailyRewardsRepository(appContext)
    private val resellerRepo = DiamondResellerRepository(appContext)
    private val familyRepo = FamilyRepository(appContext)
    private val pkBattleRepo = PkBattleRepository(appContext)
    private val myFamilyJobs = mutableListOf<Job>()
    private var activeMyFamilyIdObserved: String = ""
    private var pkTickerJob: Job? = null
    private val dismissedPkIds = mutableSetOf<String>()
    private var pkFinalizingId: String = ""
    private var adminResellerSynced: Boolean = false
    private var frameInventoryLoaded: Boolean = false
    private var resellerFrameSyncInFlight: Boolean = false
    private var lastDailyPopupDateLoaded: String = ""
    private var dailyAutoPopupEvaluated: Boolean = false
    private var lastDailyTaskDateKey: String = currentCalendarDateKey()
    private var dailyTasksObserverJob: Job? = null
    private val dmJobs = mutableListOf<Job>()
    private var lastSyncedSpeakingSeat: Int = -1
    private var lastSyncedSpeakingState: Boolean = false
    private var lastSpeakingWriteMs: Long = 0L
    private val currentUid: String = firebaseUser.uid
    private val isAdminAccount: Boolean =
        firebaseUser.email?.trim()?.equals(CoinRechargeRepository.ADMIN_EMAIL, ignoreCase = true) == true &&
            firebaseUser.isEmailVerified

    private val _uiState = MutableStateFlow(VoiceClubUiState(isAdminUser = isAdminAccount))
    val uiState: StateFlow<VoiceClubUiState> = _uiState.asStateFlow()

    private val roomPresencesMap = ConcurrentHashMap<String, List<LivePresenceRecord>>()
    private val liveRoomMetadataMap = ConcurrentHashMap<String, LiveRoomRecord>()
    private val seenGiftIds = mutableSetOf<String>()
    private val seenEntryBannerIds = mutableSetOf<String>()
    private val seenAnnouncementIds = mutableSetOf<String>()
    private var initialAnnouncementsPrimed: Boolean = false
    private val pendingSelfGiftTokens = mutableListOf<String>()
    private val tieredGiftQueue = ArrayDeque<QueuedTieredGiftEffect>()
    private val svipEntryQueue = ArrayDeque<SvipEntryBannerEvent>()
    private val globalAnnouncementQueue = ArrayDeque<GlobalAnnouncementRecord>()
    private var giftQueuePlayerJob: Job? = null
    private var entryBannerJob: Job? = null
    private var globalAnnouncementJob: Job? = null
    private var consecutiveHighGiftCount: Int = 0
    private var lastHighGiftAtMs: Long = 0L

    private var activeRoomPresenceRoomId: String? = null
    private var activeRoomJobs: MutableList<Job> = mutableListOf()
    private var presenceHeartbeatJob: Job? = null
    private var globalPresenceHeartbeatJob: Job? = null
    private var selectedProfileCountJobs: MutableList<Job> = mutableListOf()
    private var pendingSeatJoinJob: Job? = null
    private var activeRoundBetsJob: Job? = null
    private var activePocketClaimsJob: Job? = null
    private var numericSearchJob: Job? = null
    private var observedBetRoundNumber: Long = -1L
    @Volatile private var suppressNextBackgroundCleanup: Boolean = false
    @Volatile private var backgroundSuppressedAtMs: Long = 0L

    private val audioEngine = VoiceAudioEngine(
        appContext = appContext,
        onPeerOpenInRoom = { openedPeerId ->
            publishMySessionPeerId(openedPeerId)
        },
        onPeerJoinedToast = { msg -> showToast(msg) }
    )

    private val localMusicPlayer = LocalPhoneMusicPlayer(appContext)

    init {
        // 1. Collect live hardware audio, AudioFocus, WebRTC PeerJS diagnostics & phone-only music player
        viewModelScope.launch {
            localMusicPlayer.state.collect { musicState ->
                _uiState.update { it.copy(localMusicState = musicState) }
            }
        }
        viewModelScope.launch {
            audioEngine.micStatus.collect { status ->
                _uiState.update { it.copy(micStatus = status) }
            }
        }
        viewModelScope.launch {
            audioEngine.audioContextState.collect { ctxState ->
                _uiState.update { it.copy(audioContextState = ctxState) }
            }
        }
        viewModelScope.launch {
            audioEngine.seatRmsLevels.collect { levels ->
                val snapshotState = _uiState.value
                val mySeat = snapshotState.userSeatNumber
                val myLocalRms = if (mySeat > 0) (levels[mySeat] ?: 0f) else 0f
                val mySpeakingNow = mySeat > 0 &&
                    !snapshotState.isUserMuted &&
                    mySeat !in snapshotState.hostMutedSeats &&
                    myLocalRms > 0.055f

                // Sync real-time speaking flag to /rooms/{roomId}/seats/seat_{seatNumber}
                if (mySeat > 0) {
                    val nowMs = System.currentTimeMillis()
                    val changed = mySpeakingNow != lastSyncedSpeakingState || mySeat != lastSyncedSpeakingSeat
                    val allowWrite = !mySpeakingNow || (nowMs - lastSpeakingWriteMs) >= 450L
                    if (changed && allowWrite) {
                        lastSyncedSpeakingSeat = mySeat
                        lastSyncedSpeakingState = mySpeakingNow
                        lastSpeakingWriteMs = nowMs
                        val activeRoomId = snapshotState.activeRoom.id
                        viewModelScope.launch {
                            repository.updateSeatSpeaking(activeRoomId, mySeat, mySpeakingNow)
                        }
                    }
                } else if (lastSyncedSpeakingState) {
                    lastSyncedSpeakingSeat = -1
                    lastSyncedSpeakingState = false
                }

                _uiState.update { state ->
                    val updatedSeats = state.seats.map { seat ->
                        val rms = levels[seat.seatNumber] ?: 0f
                        val isHostMuted = seat.seatNumber in state.hostMutedSeats
                        val isRemoteSpeaking = seat.seatNumber in state.remoteSpeakingSeats
                        seat.copy(
                            isSpeaking = seat.occupant != null &&
                                !isHostMuted &&
                                !seat.isMuted &&
                                (rms > 0.055f || isRemoteSpeaking)
                        )
                    }
                    state.copy(seatRmsLevels = levels, seats = updatedSeats)
                }
            }
        }
        viewModelScope.launch {
            audioEngine.peerClient.status.collect { meshStatus ->
                _uiState.update { it.copy(peerMeshStatus = meshStatus) }
                if (meshStatus == PeerMeshStatus.OPEN) {
                    syncDesiredPeersWithEngine()
                }
            }
        }
        viewModelScope.launch {
            audioEngine.peerClient.errorMessage.collect { err ->
                _uiState.update { it.copy(peerErrorMessage = err) }
            }
        }
        viewModelScope.launch {
            audioEngine.peerIceDiagnostics.collect { diags ->
                _uiState.update { it.copy(peerIceDiagnostics = diags) }
            }
        }
        viewModelScope.launch {
            audioEngine.showManualReconnect.collect { show ->
                _uiState.update { it.copy(showManualReconnect = show) }
            }
        }
        viewModelScope.launch {
            audioEngine.isAutoRetrying.collect { retrying ->
                _uiState.update { it.copy(isAutoRetrying = retrying) }
            }
        }
        viewModelScope.launch {
            audioEngine.connectedPeerSeats.collect { peers ->
                _uiState.update { it.copy(connectedPeerSeats = peers) }
            }
        }
        viewModelScope.launch {
            audioEngine.localMonitorEnabled.collect { enabled ->
                _uiState.update { it.copy(localMonitorEnabled = enabled) }
            }
        }

        // 2. Load client-only DataStore prefs off the main thread after first frame settles
        viewModelScope.launch(Dispatchers.IO) {
            delay(220L)
            val prefs = persistence.persistedPrefs.first()
            audioEngine.setSpeakerMuted(prefs.isSpeakerMuted)
            lastDailyPopupDateLoaded = prefs.lastDailyPopupDate
            _uiState.update {
                it.copy(
                    isSpeakerMuted = prefs.isSpeakerMuted,
                    recentGiftIds = prefs.recentGiftIds,
                    followedUserIds = prefs.followedUserIds
                )
            }
        }

        // 3. Bootstrap real Firebase profile, global server clock offset, and shared rooms off the main thread
        viewModelScope.launch(Dispatchers.IO) {
            delay(320L)
            val ensured = repository.ensureUserProfile(firebaseUser).getOrNull()
            if (ensured != null) {
                applyProfileToState(ensured)
            }
            val offset = repository.syncServerTimeOffset()
            _uiState.update { it.copy(serverTimeOffsetMs = offset, isClockSynced = true) }
            repository.ensureDefaultRoomsExist()
            if (isAdminAccount) {
                rechargeRepo.ensureDefaultPaymentConfigExists()
            }
        }

        // 4. Observe my live Firestore profile & wallet off the main thread
        viewModelScope.launch(Dispatchers.IO) {
            delay(380L)
            repository.observeMyProfile(currentUid).collect { record ->
                if (record != null) {
                    applyProfileToState(record)
                }
            }
        }

        // 4b. Observe live payment link config and my recharge orders (plus pending queue strictly for admin)
        viewModelScope.launch(Dispatchers.IO) {
            delay(440L)
            rechargeRepo.observePaymentConfig().collect { config ->
                _uiState.update { it.copy(paymentConfig = config) }
            }
        }
        viewModelScope.launch(Dispatchers.IO) {
            delay(480L)
            rechargeRepo.observeMyOrders(currentUid).collect { orders ->
                _uiState.update { it.copy(myRechargeOrders = orders) }
            }
        }
        if (isAdminAccount) {
            viewModelScope.launch(Dispatchers.IO) {
                delay(520L)
                rechargeRepo.observeAllPendingOrders().collect { orders ->
                    _uiState.update { it.copy(pendingRechargeOrders = orders) }
                }
            }
            viewModelScope.launch(Dispatchers.IO) {
                delay(560L)
                svipRepo.observeAllPendingSvipOrders().collect { orders ->
                    _uiState.update { it.copy(pendingSvipOrders = orders) }
                }
            }
        }

        // 4b-reseller. Observe public Official Resellers directory & personal/admin transfer history
        viewModelScope.launch(Dispatchers.IO) {
            delay(500L)
            resellerRepo.observeOfficialResellers().collect { sellers ->
                val sellerMap = sellers.associateBy { it.userId }
                _uiState.update { state ->
                    val updatedChat = state.chatMessages.map { msg ->
                        val s = sellerMap[msg.author.id]
                        val isRes = s != null
                        val nextTitle = s?.resellerTitle.orEmpty()
                        val nextFrame = resolveEffectiveFrameId(msg.author.equippedFrame, isRes)
                        if (msg.author.isOfficialReseller != isRes ||
                            msg.author.resellerTitle != nextTitle ||
                            msg.author.equippedFrame != nextFrame
                        ) {
                            msg.copy(
                                author = msg.author.copy(
                                    isOfficialReseller = isRes,
                                    resellerTitle = nextTitle,
                                    equippedFrame = nextFrame
                                )
                            )
                        } else msg
                    }
                    val updatedSeats = state.seats.map { seat ->
                        val occ = seat.occupant ?: return@map seat
                        val s = sellerMap[occ.id]
                        val isRes = s != null
                        val nextTitle = s?.resellerTitle.orEmpty()
                        val nextFrame = resolveEffectiveFrameId(occ.equippedFrame, isRes)
                        if (occ.isOfficialReseller != isRes ||
                            occ.resellerTitle != nextTitle ||
                            occ.equippedFrame != nextFrame
                        ) {
                            seat.copy(
                                occupant = occ.copy(
                                    isOfficialReseller = isRes,
                                    resellerTitle = nextTitle,
                                    equippedFrame = nextFrame
                                )
                            )
                        } else seat
                    }
                    val updatedMembers = state.liveRoomMembers.map { m ->
                        val s = sellerMap[m.id]
                        val isRes = s != null
                        val nextTitle = s?.resellerTitle.orEmpty()
                        val nextFrame = resolveEffectiveFrameId(m.equippedFrame, isRes)
                        if (m.isOfficialReseller != isRes ||
                            m.resellerTitle != nextTitle ||
                            m.equippedFrame != nextFrame
                        ) {
                            m.copy(
                                isOfficialReseller = isRes,
                                resellerTitle = nextTitle,
                                equippedFrame = nextFrame
                            )
                        } else m
                    }
                    val sel = state.selectedProfileUser
                    val updatedSelected = if (sel != null && sel.id != currentUid) {
                        val s = sellerMap[sel.id]
                        val isRes = s != null
                        sel.copy(
                            isOfficialReseller = isRes,
                            resellerTitle = s?.resellerTitle.orEmpty(),
                            equippedFrame = resolveEffectiveFrameId(sel.equippedFrame, isRes)
                        )
                    } else sel
                    state.copy(
                        officialResellers = sellers,
                        chatMessages = updatedChat,
                        seats = updatedSeats,
                        liveRoomMembers = updatedMembers,
                        selectedProfileUser = updatedSelected
                    )
                }
            }
        }
        viewModelScope.launch(Dispatchers.IO) {
            delay(540L)
            resellerRepo.observeTransferHistory(currentUid, isAdminAccount).collect { history ->
                _uiState.update { it.copy(transferHistory = history) }
            }
        }
        viewModelScope.launch(Dispatchers.IO) {
            delay(560L)
            resellerRepo.observeResellerLedger(currentUid, isAdminAccount).collect { ledger ->
                _uiState.update { it.copy(resellerLedger = ledger) }
            }
        }
        if (isAdminAccount) {
            viewModelScope.launch(Dispatchers.IO) {
                delay(580L)
                resellerRepo.observeAllResellerBalancesForAdmin().collect { statsMap ->
                    _uiState.update { it.copy(adminResellerStatsMap = statsMap) }
                }
            }
        }

        // 4c. Observe my SVIP orders, live Following/Followers counts, and global presence
        viewModelScope.launch(Dispatchers.IO) {
            delay(540L)
            svipRepo.observeMySvipOrders(currentUid).collect { orders ->
                _uiState.update { it.copy(mySvipOrders = orders) }
            }
        }
        viewModelScope.launch(Dispatchers.IO) {
            delay(580L)
            socialPresenceRepo.observeFollowing(currentUid).collect { targets ->
                val targetIds = targets.map { it.targetUid }.toSet()
                _uiState.update { state ->
                    val merged = targets.map { t ->
                        FollowedUserLiveEntry(target = t, presence = state.globalOnlinePresence[t.targetUid])
                    }
                    state.copy(
                        followingTargets = targets,
                        followedUserIds = targetIds,
                        followedUsersLive = merged,
                        myFollowingCount = targets.size
                    )
                }
            }
        }
        viewModelScope.launch(Dispatchers.IO) {
            delay(620L)
            socialPresenceRepo.observeFollowersCount(currentUid).collect { count ->
                _uiState.update { it.copy(myFollowersCount = count) }
            }
        }
        viewModelScope.launch(Dispatchers.IO) {
            delay(660L)
            socialPresenceRepo.observeOnlineGlobalPresence().collect { presenceMap ->
                _uiState.update { state ->
                    val merged = state.followingTargets.map { t ->
                        FollowedUserLiveEntry(target = t, presence = presenceMap[t.targetUid])
                    }
                    state.copy(
                        globalOnlinePresence = presenceMap,
                        followedUsersLive = merged
                    )
                }
            }
        }

        // 4d. Observe my 10-Tier Nobility ("Nobel") state + run 30-day cycle protection rollover check
        viewModelScope.launch(Dispatchers.IO) {
            delay(700L)
            val initNobility = runCatching { nobilityRepo.getOrInitMyNobility(currentUid) }.getOrNull()
            if (initNobility != null) {
                val check = evaluateNobilityMonthlyCycle(initNobility)
                when (check.outcome) {
                    NobilityCycleOutcome.PROTECTED ->
                        showToast("🛡️ Nobel Protected! Your ${initNobility.rankName} rank is safe for another 30 days.")
                    NobilityCycleOutcome.DEMOTED ->
                        showToast("Nobility cycle ended: ${check.previousRankName} adjusted to ${check.updatedState.rankName}.")
                    NobilityCycleOutcome.UNCHANGED -> Unit
                }
                _uiState.update { it.copy(myNobility = check.updatedState) }
            }
            nobilityRepo.observeMyNobility(currentUid).collect { nob ->
                _uiState.update { state ->
                    val updatedUser = state.currentUser.copy(nobilityRank = nob.rankIndex)
                    val updatedRec = state.currentUserRecord.copy(nobilityRank = nob.rankIndex)
                    val updatedSelected = if (state.selectedProfileUser?.id == currentUid) {
                        state.selectedProfileUser.copy(nobilityRank = nob.rankIndex)
                    } else state.selectedProfileUser
                    state.copy(
                        myNobility = nob,
                        currentUser = updatedUser,
                        currentUserRecord = updatedRec,
                        selectedProfileUser = updatedSelected
                    )
                }
            }
        }

        // 4e. Observe global Royal Nobility ascension ticker announcements
        viewModelScope.launch(Dispatchers.IO) {
            delay(760L)
            nobilityRepo.observeGlobalAnnouncements().collect { list ->
                if (!initialAnnouncementsPrimed) {
                    list.forEach { seenAnnouncementIds.add(it.id) }
                    initialAnnouncementsPrimed = true
                    return@collect
                }
                val fresh = list.filter { it.id.isNotBlank() && seenAnnouncementIds.add(it.id) }
                    .sortedBy { it.createdAtMs }
                if (fresh.isNotEmpty()) {
                    fresh.forEach { enqueueGlobalAnnouncement(it) }
                }
            }
        }

        // 4f. Observe 1-on-1 Private Chats (Inbox + Message Requests) and blocked senders list
        viewModelScope.launch(Dispatchers.IO) {
            delay(800L)
            privateChatRepo.observeMyChats(currentUid).collect { chats ->
                _uiState.update { state ->
                    val refreshedActive = state.activeDmChatId?.let { cid ->
                        chats.firstOrNull { it.chatId == cid }
                    } ?: state.activeDmThread
                    state.copy(
                        privateChats = chats,
                        activeDmThread = refreshedActive
                    )
                }
            }
        }
        viewModelScope.launch(Dispatchers.IO) {
            delay(840L)
            privateChatRepo.observeBlockedUsers(currentUid).collect { blocked ->
                _uiState.update { it.copy(blockedUsers = blocked) }
            }
        }
        // 4g. Observe Global Top Gifters Leaderboard (Daily & Weekly) in real time
        viewModelScope.launch(Dispatchers.IO) {
            delay(880L)
            leaderboardRepo.observeGlobalDailyTop().collect { leaders ->
                _uiState.update { it.copy(globalDailyLeaders = leaders) }
            }
        }
        viewModelScope.launch(Dispatchers.IO) {
            delay(920L)
            leaderboardRepo.observeGlobalWeeklyTop().collect { leaders ->
                _uiState.update { it.copy(globalWeeklyLeaders = leaders) }
            }
        }
        // 4h. Observe Royal Boutique owned Avatar Frames & Room Background Themes
        viewModelScope.launch(Dispatchers.IO) {
            delay(960L)
            boutiqueRepo.observeMyFrameInventory(currentUid).collect { inv ->
                frameInventoryLoaded = true
                _uiState.update { it.copy(myFrameInventory = inv) }
                maybeSyncExclusiveResellerFrame()
            }
        }
        viewModelScope.launch(Dispatchers.IO) {
            delay(1000L)
            boutiqueRepo.observeMyThemeInventory(currentUid).collect { inv ->
                _uiState.update { it.copy(myThemeInventory = inv) }
            }
        }
        // 4i. Observe 7-Day Daily Check-in Streak & Daily VIP Tasks (plus auto-popup once per day)
        viewModelScope.launch(Dispatchers.IO) {
            delay(1040L)
            dailyRewardsRepo.observeDailyCheckIn(currentUid).collect { checkIn ->
                _uiState.update { it.copy(dailyCheckIn = checkIn) }
                if (checkIn.isLoaded && !dailyAutoPopupEvaluated) {
                    dailyAutoPopupEvaluated = true
                    val todayKey = currentCalendarDateKey()
                    if (!checkIn.hasClaimedToday(todayKey) && lastDailyPopupDateLoaded != todayKey) {
                        lastDailyPopupDateLoaded = todayKey
                        persistence.saveLastDailyPopupDate(todayKey)
                        _uiState.update { it.copy(isDailyRewardsOpen = true) }
                    }
                }
            }
        }
        attachDailyTasksObserver(currentCalendarDateKey())
        // 4j. Observe Top Royal Families leaderboard in real time
        viewModelScope.launch(Dispatchers.IO) {
            delay(1080L)
            familyRepo.observeTopFamilies().collect { families ->
                _uiState.update { state ->
                    val refreshedMine = state.myFamily?.let { mine ->
                        families.firstOrNull { it.familyId == mine.familyId }
                    } ?: state.myFamily
                    state.copy(
                        topFamilies = families,
                        myFamily = refreshedMine
                    )
                }
            }
        }
        // Lightweight active-room minute tracker for the "Stay 10 Minutes" Daily VIP Task + midnight rollover
        viewModelScope.launch(Dispatchers.IO) {
            var activeRoomSeconds = 0
            while (true) {
                delay(5000L)
                val todayNow = currentCalendarDateKey()
                if (todayNow != lastDailyTaskDateKey) {
                    lastDailyTaskDateKey = todayNow
                    dailyAutoPopupEvaluated = false
                    attachDailyTasksObserver(todayNow)
                }
                val s = _uiState.value
                if (s.currentScreen == AppScreen.VOICE_ROOM && s.dailyTasks.roomMinutes < 10) {
                    activeRoomSeconds += 5
                    if (activeRoomSeconds >= 60) {
                        activeRoomSeconds -= 60
                        recordDailyTaskProgressInternal(TASK_ID_STAY_ROOM_10M, 1)
                    }
                } else if (s.currentScreen != AppScreen.VOICE_ROOM) {
                    activeRoomSeconds = 0
                }
            }
        }
        startGlobalPresenceHeartbeat()

        // 5. Observe active shared rooms and live presence across ALL discovery rooms off the main thread
        viewModelScope.launch(Dispatchers.IO) {
            delay(460L)
            repository.observeActiveRooms().collect { liveRooms ->
                liveRooms.forEach { liveRoomMetadataMap[it.roomId] = it }
                rebuildDiscoveryRooms()
            }
        }

        VoiceClubCatalog.rooms.forEachIndexed { idx, template ->
            viewModelScope.launch(Dispatchers.IO) {
                delay(520L + idx * 60L)
                repository.observeRoomPresence(template.id).collect { rawPresences ->
                    val presences = rawPresences.filter { rec ->
                        !(rec.stealthMode && rec.svipLevel >= 8 && rec.userId != currentUid)
                    }
                    roomPresencesMap[template.id] = presences
                    rebuildDiscoveryRooms()
                    if (_uiState.value.activeRoom.id == template.id) {
                        val seatRoles = _uiState.value.seats.associate { seat ->
                            (seat.occupant?.id ?: "") to if (seat.isHost) "Host" else "Mic #${seat.seatNumber}"
                        }
                        val liveUsers = presences.map { rec ->
                            val role = seatRoles[rec.userId]?.takeIf { rec.userId.isNotEmpty() } ?: "Member"
                            rec.toUserProfile(roleBadge = role)
                        }
                        _uiState.update { it.copy(liveRoomMembers = liveUsers) }
                        if (_uiState.value.currentScreen == AppScreen.VOICE_ROOM) {
                            syncDesiredPeersWithEngine()
                        }
                    }
                }
            }
        }

        // 6. Periodically prune expired 3D gift burst overlays & re-sync server clock every 2 minutes
        viewModelScope.launch {
            var tick = 0
            while (true) {
                delay(1200L)
                tick++
                val now = System.currentTimeMillis()
                _uiState.update { state ->
                    val pruned = state.active3DGiftEffects.filter { now - it.startTimeMs < it.durationMs + 400L }
                    if (pruned.size != state.active3DGiftEffects.size) {
                        state.copy(active3DGiftEffects = pruned)
                    } else {
                        state
                    }
                }
                if (tick % 100 == 0) {
                    val offset = repository.syncServerTimeOffset()
                    _uiState.update { it.copy(serverTimeOffsetMs = offset, isClockSynced = true) }
                }
            }
        }
    }

    private fun applyProfileToState(record: LiveUserProfileRecord) {
        val mySeatNum = _uiState.value.userSeatNumber
        val role = when {
            mySeatNum == 1 -> "Host"
            mySeatNum > 1 -> "Mic #$mySeatNum"
            else -> "Member"
        }
        val profile = record.toUserProfile(roleBadge = role)
        _uiState.update { state ->
            val withCounts = profile.copy(
                followersCount = state.myFollowersCount,
                followingCount = state.myFollowingCount
            )
            val updatedSelected = if (state.selectedProfileUser?.id == currentUid) {
                withCounts
            } else {
                state.selectedProfileUser
            }
            state.copy(
                currentUser = withCounts.copy(
                    isOfficialReseller = record.isOfficialReseller || isAdminAccount,
                    resellerTitle = if (record.resellerTitle.isNotBlank()) record.resellerTitle
                    else if (isAdminAccount) DEFAULT_RESELLER_TITLE else ""
                ),
                currentUserRecord = record,
                diamonds = record.diamonds,
                knightXp = record.knightXp,
                todaysPrize = record.todaysPrize,
                mySvipLevel = record.svipLevel,
                isStealthModeEnabled = record.stealthMode && record.svipLevel >= 8,
                isOfficialReseller = record.isOfficialReseller || isAdminAccount,
                myResellerTitle = if (record.resellerTitle.isNotBlank()) record.resellerTitle
                else if (isAdminAccount) DEFAULT_RESELLER_TITLE else "",
                resellerStock = record.resellerStock,
                totalCustomerRecharges = record.totalCustomerRecharges,
                selectedProfileUser = updatedSelected?.copy(
                    isOfficialReseller = if (updatedSelected.id == currentUid) (record.isOfficialReseller || isAdminAccount) else updatedSelected.isOfficialReseller,
                    resellerTitle = if (updatedSelected.id == currentUid) record.resellerTitle.ifBlank { if (isAdminAccount) DEFAULT_RESELLER_TITLE else "" } else updatedSelected.resellerTitle
                )
            )
        }
        if (isAdminAccount && !adminResellerSynced && record.numericId.isNotBlank()) {
            adminResellerSynced = true
            viewModelScope.launch(Dispatchers.IO) {
                resellerRepo.syncAdminAsOfficialReseller(record)
            }
        }
        maybeSyncExclusiveResellerFrame()
        if (record.familyId != activeMyFamilyIdObserved) {
            attachMyFamilyObservers(record.familyId)
        }
    }

    /**
     * Automatically unlocks & equips "secondary_reseller_frame" for the current user when granted
     * Official Reseller status, and cleanly removes it if revoked (owner-scoped write so
     * firestore.rules stays completely untouched).
     */
    private fun maybeSyncExclusiveResellerFrame() {
        if (!frameInventoryLoaded || resellerFrameSyncInFlight) return
        val state = _uiState.value
        val record = state.currentUserRecord
        if (record.userId.isBlank()) return
        val isReseller = record.isOfficialReseller || isAdminAccount
        val inv = state.myFrameInventory
        val equipped = record.equippedFrame
        val needsGrant = isReseller && SECONDARY_RESELLER_FRAME_ID !in inv.ownedFrameIds
        val needsRevoke = !isReseller && (
            SECONDARY_RESELLER_FRAME_ID in inv.ownedFrameIds ||
                equipped == SECONDARY_RESELLER_FRAME_ID
            )
        if (!needsGrant && !needsRevoke) return

        resellerFrameSyncInFlight = true
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val res = boutiqueRepo.syncExclusiveResellerFrame(
                    isOfficialReseller = isReseller,
                    currentInventory = inv,
                    currentEquippedFrame = equipped
                )
                res.getOrNull()?.let { (newInv, newEquipped) ->
                    val updatedRecord = _uiState.value.currentUserRecord.copy(equippedFrame = newEquipped)
                    _uiState.update { s ->
                        s.copy(
                            myFrameInventory = newInv,
                            currentUserRecord = updatedRecord,
                            currentUser = s.currentUser.copy(equippedFrame = newEquipped)
                        )
                    }
                    syncEquippedFrameToActiveRoom(updatedRecord)
                    if (needsGrant) {
                        showToast("💎 Exclusive SECONDARY RESELLER Frame unlocked & equipped!")
                    }
                }
            } finally {
                resellerFrameSyncInFlight = false
            }
        }
    }

    private fun buildRoomSummaryFromLive(liveMeta: LiveRoomRecord): RoomSummary {
        val presences = roomPresencesMap[liveMeta.roomId].orEmpty()
        val onlineCount = presences.size
        val avatars = presences.take(5).map { rec ->
            AvatarVisual(
                initials = rec.initials.ifBlank { "VM" },
                gradientStart = Color(rec.avatarStartHex),
                gradientEnd = Color(rec.avatarEndHex),
                ringColor = Color(0xFF60A5FA),
                photoURL = rec.photoURL
            )
        }
        val statusLine = when {
            onlineCount == 0 -> "0 live members — tap to join and take Host Mic"
            onlineCount == 1 -> "${presences.first().nickname} is live in this 3D lounge"
            else -> "${presences.first().nickname} + ${onlineCount - 1} more live now"
        }
        val coverChoices = listOf(
            com.example.R.drawable.img_room_sunset_1797094980339,
            com.example.R.drawable.img_room_party_1797094979432,
            com.example.R.drawable.img_profile_cover_1797094978564,
            com.example.R.drawable.img_game_delicious_1797094981103
        )
        val coverIdx = kotlin.math.abs(liveMeta.roomId.hashCode()) % coverChoices.size
        val theme = VoiceClubFirestoreRepository.stageThemeFromWire(liveMeta.stageTheme)
        return RoomSummary(
            id = liveMeta.roomId,
            voiceClubId = liveMeta.voiceClubId.ifBlank { liveMeta.roomId },
            title = liveMeta.title.ifBlank { "Voice Club #${liveMeta.roomId}" },
            headline = liveMeta.headline.ifBlank { "✨ Live 3D Voice Stage • Open Mic" },
            statusLine = statusLine,
            onlineCount = onlineCount,
            memberCountLabel = onlineCount.toString(),
            memberCountExact = onlineCount.toString(),
            followersLabel = if (onlineCount == 0) "Open" else "$onlineCount Live",
            roomLevel = "Lv.${liveMeta.roomLevel}",
            coverResId = coverChoices[coverIdx],
            category = liveMeta.category.ifBlank { "Trending" },
            isVerified = true,
            isVip = false,
            isMyRoom = liveMeta.ownerId == currentUid || liveMeta.hostAuthUid == currentUid,
            seatedAvatars = avatars,
            defaultTheme = theme,
            hostAuthUid = liveMeta.hostAuthUid.ifBlank { liveMeta.ownerId },
            hostNumericId = liveMeta.hostNumericId,
            roomAvatar = liveMeta.roomAvatar,
            backgroundThemeId = liveMeta.backgroundThemeId.ifBlank { DEFAULT_ROOM_BACKGROUND_THEME_ID },
            isPrivate = liveMeta.isPrivate,
            roomPin = liveMeta.roomPin
        )
    }

    private fun rebuildDiscoveryRooms() {
        val templateIds = VoiceClubCatalog.rooms.map { it.id }.toSet()
        val updatedTemplates = VoiceClubCatalog.rooms.map { template ->
            val liveMeta = liveRoomMetadataMap[template.id]
            val presences = roomPresencesMap[template.id].orEmpty()
            val onlineCount = presences.size
            val avatars = presences.take(5).map { rec ->
                AvatarVisual(
                    initials = rec.initials.ifBlank { "VM" },
                    gradientStart = Color(rec.avatarStartHex),
                    gradientEnd = Color(rec.avatarEndHex),
                    ringColor = Color(0xFF60A5FA),
                    photoURL = rec.photoURL
                )
            }
            val statusLine = when {
                onlineCount == 0 -> "0 live members — tap to join and take Host Mic"
                onlineCount == 1 -> "${presences.first().nickname} is live in this 3D lounge"
                else -> "${presences.first().nickname} + ${onlineCount - 1} more live now"
            }
            template.copy(
                title = liveMeta?.title?.ifBlank { template.title } ?: template.title,
                headline = liveMeta?.headline?.ifBlank { template.headline } ?: template.headline,
                defaultTheme = liveMeta?.let { VoiceClubFirestoreRepository.stageThemeFromWire(it.stageTheme) }
                    ?: template.defaultTheme,
                roomLevel = "Lv.${liveMeta?.roomLevel ?: 1}",
                onlineCount = onlineCount,
                memberCountLabel = onlineCount.toString(),
                memberCountExact = onlineCount.toString(),
                followersLabel = if (onlineCount == 0) "Open" else "$onlineCount Live",
                statusLine = statusLine,
                seatedAvatars = avatars,
                hostAuthUid = liveMeta?.hostAuthUid.orEmpty().ifBlank { liveMeta?.ownerId.orEmpty() },
                hostNumericId = liveMeta?.hostNumericId.orEmpty(),
                roomAvatar = liveMeta?.roomAvatar.orEmpty(),
                backgroundThemeId = liveMeta?.backgroundThemeId?.ifBlank { DEFAULT_ROOM_BACKGROUND_THEME_ID }
                    ?: template.backgroundThemeId,
                isPrivate = liveMeta?.isPrivate ?: false,
                roomPin = liveMeta?.roomPin.orEmpty()
            )
        }
        val customRooms = liveRoomMetadataMap.values
            .filter { it.roomId !in templateIds }
            .sortedByDescending { it.roomId }
            .map(::buildRoomSummaryFromLive)
        val updatedRooms = customRooms + updatedTemplates
        _uiState.update { state ->
            val activeUpdated = updatedRooms.firstOrNull { it.id == state.activeRoom.id } ?: state.activeRoom
            val syncedTheme = liveRoomMetadataMap[activeUpdated.id]?.let {
                VoiceClubFirestoreRepository.stageThemeFromWire(it.stageTheme)
            } ?: state.stageTheme
            state.copy(
                rooms = updatedRooms,
                activeRoom = activeUpdated,
                stageTheme = syncedTheme
            )
        }
    }

    private fun attachActiveRoomListeners(roomId: String) {
        detachActiveRoomListeners()
        seenGiftIds.clear()

        // 1. Live 12 mic seats (fixed 4x3 grid)
        activeRoomJobs += viewModelScope.launch {
            repository.observeRoomSeats(roomId).collect { liveSeats ->
                val byNum = liveSeats.associateBy { it.seatNumber }
                val hostMutedSet = liveSeats.filter { it.hostMuted && it.occupantUid.isNotEmpty() }
                    .map { it.seatNumber }.toSet()
                val remoteSpeakingSet = liveSeats.filter {
                    it.isSpeaking && it.occupantUid.isNotEmpty() && !it.muted && !it.hostMuted
                }.map { it.seatNumber }.toSet()

                var mySeatFound = -1
                var myMutedFound = _uiState.value.isUserMuted
                val builtSeats = (1..12).map { num ->
                    val rec = byNum[num]
                    val hasOccupant = rec != null && rec.occupantUid.isNotEmpty()
                    if (rec != null && rec.occupantUid == currentUid) {
                        mySeatFound = num
                        myMutedFound = rec.muted || rec.hostMuted
                    }
                    val occupantProfile = if (rec != null && rec.occupantUid.isNotEmpty()) {
                        val seatSvip = rec.svipLevel.coerceIn(0, 10)
                        val seatRing = svipTierForLevel(seatSvip)?.glowColor
                            ?: if (num == 1) Color(0xFFFFD54F) else Color(0xFF60A5FA)
                        UserProfile(
                            id = rec.occupantUid,
                            numericId = rec.numericId,
                            name = rec.occupantName.ifBlank { "Voice Member" },
                            avatar = AvatarVisual(
                                initials = rec.initials.ifBlank { "VM" },
                                gradientStart = Color(rec.avatarStartHex),
                                gradientEnd = Color(rec.avatarEndHex),
                                ringColor = seatRing,
                                photoURL = rec.photoURL
                            ),
                            roleBadge = if (num == 1) "Host" else "Mic #$num",
                            vipTag = if (seatSvip > 0) "SVIP $seatSvip" else "Live",
                            isStar = num == 1 || seatSvip >= 5,
                            followersLabel = "Live",
                            genderAge = rec.genderAge.ifBlank { "✦ Live" },
                            country = rec.country.ifBlank { "India" },
                            isMember = true,
                            bio = rec.bio.ifBlank { "Live on 3D Stage" },
                            achievement = if (seatSvip > 0) "SVIP $seatSvip" else if (num == 1) "Host" else "Speaker",
                            honor = 0,
                            giftWealth = 0,
                            svipLevel = seatSvip,
                            nobilityRank = rec.nobilityRank.coerceIn(0, 10),
                            equippedFrame = rec.equippedFrame,
                            familyId = rec.familyId,
                            familyTag = rec.familyTag,
                            familyCrest = rec.familyCrest
                        )
                    } else null

                    val rms = _uiState.value.seatRmsLevels[num] ?: 0f
                    VoiceSeat(
                        seatNumber = num,
                        occupant = occupantProfile,
                        isHost = num == 1,
                        isLocked = rec?.locked ?: false,
                        isSpeaking = rec != null &&
                            rec.occupantUid.isNotEmpty() &&
                            !(rec.muted || rec.hostMuted) &&
                            (rms > 0.055f || rec.isSpeaking),
                        isMuted = rec?.let { it.muted || it.hostMuted } ?: false,
                        isTop2 = num == 2 && hasOccupant,
                        haloGold = num % 2 == 1 || num == 2,
                        peerId = rec?.peerId.orEmpty()
                    )
                }

                // Sync host mute state into WebRTC engine for all 12 seats
                (1..12).forEach { seatNum ->
                    audioEngine.setSeatHostMuted(seatNum, seatNum in hostMutedSet)
                }
                if (mySeatFound > 0 && mySeatFound in hostMutedSet) {
                    audioEngine.setLocalMuted(true)
                }

                val lostHost = _uiState.value.userSeatNumber == 1 && mySeatFound != 1
                if (lostHost) {
                    localMusicPlayer.clearAndRelease()
                }
                _uiState.update { state ->
                    state.copy(
                        seats = builtSeats,
                        remoteSpeakingSeats = remoteSpeakingSet,
                        hostMutedSeats = hostMutedSet,
                        userSeatNumber = mySeatFound,
                        isUserMuted = if (mySeatFound > 0) myMutedFound else state.isUserMuted,
                        isMusicPlayerOpen = if (lostHost) false else state.isMusicPlayerOpen
                    )
                }
                syncDesiredPeersWithEngine()
            }
        }

        // 1b. Live room presence (critical for user-created 6-digit rooms outside the 4 default templates)
        activeRoomJobs += viewModelScope.launch {
            repository.observeRoomPresence(roomId).collect { rawPresences ->
                // Stealth / Ghost Entry (SVIP 8-10): hide stealth listeners from public room listener lists
                val visiblePresences = rawPresences.filter { rec ->
                    !(rec.stealthMode && rec.svipLevel >= 8 && rec.userId != currentUid)
                }
                roomPresencesMap[roomId] = visiblePresences
                rebuildDiscoveryRooms()
                if (_uiState.value.activeRoom.id == roomId) {
                    val seatRoles = _uiState.value.seats.associate { seat ->
                        (seat.occupant?.id ?: "") to if (seat.isHost) "Host" else "Mic #${seat.seatNumber}"
                    }
                    val liveUsers = visiblePresences.map { rec ->
                        val role = seatRoles[rec.userId]?.takeIf { rec.userId.isNotEmpty() } ?: "Member"
                        rec.toUserProfile(roleBadge = role)
                    }
                    _uiState.update { it.copy(liveRoomMembers = liveUsers) }
                    if (_uiState.value.currentScreen == AppScreen.VOICE_ROOM) {
                        syncDesiredPeersWithEngine()
                    }
                }
            }
        }

        // 2. Live chat messages (+ SVIP entry banners)
        activeRoomJobs += viewModelScope.launch {
            val enteredAtMs = System.currentTimeMillis() - 4000L
            repository.observeRoomMessages(roomId).collect { records ->
                val messages = records.map { rec ->
                    val msgSvip = rec.svipLevel.coerceIn(0, 10)
                    val msgRing = svipTierForLevel(msgSvip)?.glowColor ?: Color(0xFFFFD54F)
                    ChatMessage(
                        id = rec.id,
                        author = UserProfile(
                            id = rec.authorUid,
                            name = rec.authorName,
                            avatar = AvatarVisual(
                                initials = rec.initials,
                                gradientStart = Color(rec.avatarStartHex),
                                gradientEnd = Color(rec.avatarEndHex),
                                ringColor = msgRing,
                                photoURL = rec.photoURL
                            ),
                            roleBadge = rec.roleBadge.ifBlank { "Member" },
                            vipTag = if (msgSvip > 0) "SVIP $msgSvip" else "Live",
                            isStar = rec.roleBadge == "Host" || msgSvip >= 5,
                            followersLabel = "Live",
                            genderAge = "✦ Live",
                            country = "India",
                            bio = "Live in Voice Club",
                            achievement = if (msgSvip > 0) "SVIP $msgSvip" else "Live",
                            honor = 0,
                            giftWealth = 0,
                            svipLevel = msgSvip,
                            nobilityRank = rec.nobilityRank.coerceIn(0, 10),
                            equippedFrame = rec.equippedFrame,
                            isOfficialReseller = rec.isOfficialReseller ||
                                _uiState.value.officialResellers.any { it.userId == rec.authorUid },
                            resellerTitle = rec.resellerTitle.ifBlank {
                                _uiState.value.officialResellers.firstOrNull { it.userId == rec.authorUid }?.resellerTitle.orEmpty()
                            },
                            familyId = rec.familyId,
                            familyTag = rec.familyTag,
                            familyCrest = rec.familyCrest
                        ),
                        text = rec.text,
                        isGiftLog = rec.giftLog,
                        giftEmoji = rec.giftEmoji.takeIf { it.isNotBlank() },
                        luckyPocketId = rec.luckyPocketId.takeIf { it.isNotBlank() },
                        svipLevel = msgSvip,
                        nobilityRank = rec.nobilityRank.coerceIn(0, 10),
                        isEntryBanner = rec.entryBanner
                    )
                }
                records.filter { it.entryBanner }.forEach { seenEntryBannerIds.add(it.id) }
                _uiState.update { it.copy(chatMessages = messages) }
            }
        }

        // 2b. Live full-screen SVIP 1-10 room entry takeover broadcasts (/rooms/{roomId}/events)
        activeRoomJobs += viewModelScope.launch {
            val enteredAtMs = System.currentTimeMillis() - 4000L
            repository.observeRoomEntryEvents(roomId).collect { events ->
                events.forEach { ev ->
                    if (ev.id !in seenEntryBannerIds && ev.createdAtMs >= enteredAtMs) {
                        seenEntryBannerIds.add(ev.id)
                        enqueueSvipEntryEffect(
                            SvipEntryBannerEvent(
                                id = ev.id,
                                userId = ev.senderUid,
                                username = ev.senderName,
                                svipLevel = ev.svipLevel.coerceIn(1, 10),
                                avatar = AvatarVisual(
                                    initials = ev.initials,
                                    gradientStart = Color(ev.avatarStartHex),
                                    gradientEnd = Color(ev.avatarEndHex),
                                    ringColor = svipTierForLevel(ev.svipLevel)?.glowColor ?: Color(0xFFFFD54F),
                                    photoURL = ev.photoURL
                                )
                            )
                        )
                    } else if (ev.createdAtMs < enteredAtMs) {
                        seenEntryBannerIds.add(ev.id)
                    }
                }
            }
        }

        // 3. Live 3D gift broadcast animations (<= 10 quick pedestal gifts + > 10 queued 4-tier 3D showcase)
        activeRoomJobs += viewModelScope.launch {
            val enteredAtMs = System.currentTimeMillis() - 4000L
            repository.observeRoomGifts(roomId).collect { giftEvents ->
                val fresh = giftEvents.filter { ev ->
                    ev.id !in seenGiftIds && ev.createdAtMs >= enteredAtMs
                }
                if (fresh.isNotEmpty()) {
                    val now = System.currentTimeMillis()
                    val quickEffects = mutableListOf<Active3DGiftEffect>()
                    fresh.forEach { ev ->
                        seenGiftIds.add(ev.id)
                        val token = "${ev.senderUid}|${ev.giftId}|${ev.targetSeatIndex}|${ev.quantity}"
                        if (ev.senderUid == currentUid && pendingSelfGiftTokens.remove(token)) {
                            // Sender already triggered optimistic local playback on tap
                            return@forEach
                        }
                        val giftItem = VoiceClubCatalog.gifts.find { it.id == ev.giftId } ?: return@forEach
                        val targetSeat = _uiState.value.seats.getOrNull(ev.targetSeatIndex)
                        val resolvedRecipient = targetSeat?.occupant?.name
                            ?: if (ev.targetSeatIndex == 0) "the 3D Stage" else "Mic #${ev.targetSeatIndex + 1}"
                        val resolvedRecipientUid = targetSeat?.occupant?.id.orEmpty()
                        val senderProf = resolveUserProfileByUid(
                            uid = ev.senderUid,
                            fallbackName = ev.senderName.ifBlank { "Guest" }
                        )
                        val recipientProf = targetSeat?.occupant
                        val tier = giftItem.overlayTier()
                        if (tier == null) {
                            if (ev.senderUid != currentUid) {
                                audioEngine.sfx.playGiftSparkleArpeggio()
                            }
                            quickEffects += Active3DGiftEffect(
                                id = ev.id.hashCode().toLong() xor now,
                                gift = giftItem,
                                targetSeatIndex = ev.targetSeatIndex,
                                quantity = ev.quantity,
                                startTimeMs = now
                            )
                        } else {
                            enqueueTieredGiftEffect(
                                id = ev.id,
                                gift = giftItem,
                                senderUid = ev.senderUid,
                                senderName = ev.senderName.ifBlank { "Guest" },
                                recipientUid = resolvedRecipientUid,
                                recipientName = resolvedRecipient,
                                senderProfile = senderProf,
                                recipientProfile = recipientProf,
                                targetSeatIndex = ev.targetSeatIndex,
                                quantity = ev.quantity,
                                tier = tier
                            )
                        }
                    }
                    if (quickEffects.isNotEmpty()) {
                        _uiState.update { s ->
                            s.copy(active3DGiftEffects = (s.active3DGiftEffects + quickEffects).takeLast(6))
                        }
                    }
                } else {
                    giftEvents.forEach { seenGiftIds.add(it.id) }
                }
            }
        }

        // 4. Live settled food-ring round history for this room
        activeRoomJobs += viewModelScope.launch {
            repository.observeRoomGameRounds(roomId).collect { rounds ->
                val historySlots = rounds.map { it.winningSlot }.take(8)
                _uiState.update { it.copy(foodRingResultHistory = historySlots) }
            }
        }

        // 5. Real-time Lucky Pockets (Diamond Drops)
        activeRoomJobs += viewModelScope.launch {
            luckyPocketRepo.observeRoomLuckyPockets(roomId).collect { pockets ->
                _uiState.update { it.copy(luckyPockets = pockets) }
            }
        }

        // 6. Real-time Room Top Gifters Leaderboard (Daily & Weekly) for Room Header Top 3 Pill & Modal
        activeRoomJobs += viewModelScope.launch {
            leaderboardRepo.observeRoomDailyTop(roomId).collect { leaders ->
                _uiState.update { it.copy(roomDailyLeaders = leaders) }
            }
        }
        activeRoomJobs += viewModelScope.launch {
            leaderboardRepo.observeRoomWeeklyTop(roomId).collect { leaders ->
                _uiState.update { it.copy(roomWeeklyLeaders = leaders) }
            }
        }

        // 8. Real-time PK Battle state for this room (Intra-Room or Family vs. Family)
        activeRoomJobs += viewModelScope.launch(Dispatchers.IO) {
            pkBattleRepo.observeActivePkForRoom(roomId).collect { pk ->
                val now = System.currentTimeMillis()
                val prev = _uiState.value.activePkBattle
                _uiState.update { state ->
                    val shouldShowBanner = pk != null &&
                        pk.isEnded &&
                        pk.pkId !in dismissedPkIds &&
                        (prev?.pkId == pk.pkId || (now - pk.endsAtMs) < 30_000L)
                    state.copy(
                        activePkBattle = pk,
                        pkVictoryBannerBattle = if (shouldShowBanner) pk else state.pkVictoryBannerBattle
                    )
                }
                if (pk != null && pk.isActive(now)) {
                    startPkAutoFinalizerTicker(pk)
                } else {
                    pkTickerJob?.cancel()
                    pkTickerJob = null
                }
            }
        }

        // 9. Real-time room kick / ban push signal for current user (Super Admin immune)
        if (!isAdminAccount) {
            activeRoomJobs += viewModelScope.launch {
                repository.observeMyRoomKickSignal(roomId, currentUid).collect { signal ->
                    if (signal != null) {
                        repository.clearRoomKickSignal(roomId, currentUid)
                        closeRoomToHome()
                        showToast(
                            if (signal.isBan) "You have been banned from this room by the Host."
                            else "You were kicked from the room by the Host."
                        )
                    }
                }
            }
        }

        // 9. Live Banned Users List for Host / Room Owner / Super Admin
        activeRoomJobs += viewModelScope.launch {
            repository.observeRoomBannedUsers(roomId).collect { banned ->
                _uiState.update { it.copy(roomBannedUsers = banned) }
            }
        }
    }

    private fun detachActiveRoomListeners() {
        activeRoomJobs.forEach { it.cancel() }
        activeRoomJobs.clear()
        clearTieredGiftQueue()
        activeRoundBetsJob?.cancel()
        activeRoundBetsJob = null
        activePocketClaimsJob?.cancel()
        activePocketClaimsJob = null
        observedBetRoundNumber = -1L
        _uiState.update {
            it.copy(
                luckyPockets = emptyList(),
                isLuckyPocketCreateOpen = false,
                selectedLuckyPocketId = null,
                selectedLuckyPocketClaims = emptyList(),
                lastGrabbedPocketAmount = null,
                roomDailyLeaders = emptyList(),
                roomWeeklyLeaders = emptyList(),
                roomBannedUsers = emptyList(),
                activePkBattle = null,
                isPkSetupOpen = false
            )
        }
        pkTickerJob?.cancel()
        pkTickerJob = null
    }

    // --- REAL-TIME LUCKY POCKET (DIAMOND DROP) ACTIONS ---

    fun setLuckyPocketCreateOpen(open: Boolean) {
        _uiState.update { it.copy(isLuckyPocketCreateOpen = open) }
    }

    fun submitLuckyPocket(totalDiamonds: Int, recipientCount: Int, rawMessage: String) {
        val state = _uiState.value
        val msg = rawMessage.trim().ifBlank { "Best wishes! Grab fast!" }
        if (recipientCount < 1 || recipientCount > 100) {
            showToast("Choose 1 to 100 recipients")
            return
        }
        if (totalDiamonds < recipientCount) {
            showToast("Total diamonds must be at least $recipientCount")
            return
        }
        if (state.diamonds < totalDiamonds) {
            _uiState.update { it.copy(isLuckyPocketCreateOpen = false, isRechargeModalOpen = true) }
            showToast("Insufficient diamonds — Diamond Recharge Store opened")
            return
        }
        _uiState.update { it.copy(isLuckyPocketSubmitting = true) }
        viewModelScope.launch {
            val res = luckyPocketRepo.createLuckyPocket(
                roomId = state.activeRoom.id,
                profile = state.currentUserRecord,
                totalDiamonds = totalDiamonds,
                recipientCount = recipientCount,
                message = msg
            )
            res.onSuccess { (pocketId, newBalance) ->
                audioEngine.sfx.playSvipFanfare()
                _uiState.update {
                    it.copy(
                        diamonds = newBalance,
                        isLuckyPocketCreateOpen = false,
                        isLuckyPocketSubmitting = false
                    )
                }
                val formatted = java.text.NumberFormat.getIntegerInstance(java.util.Locale.US).format(totalDiamonds)
                repository.sendRoomMessage(
                    roomId = state.activeRoom.id,
                    profile = state.currentUserRecord,
                    roleBadge = if (state.userSeatNumber == 1) "Host" else "Member",
                    text = msg,
                    giftLog = true,
                    giftEmoji = "🧧",
                    luckyPocketId = pocketId
                )
                showToast("🧧 Dropped $formatted💎 Lucky Pocket for $recipientCount users!")
            }.onFailure { err ->
                _uiState.update { it.copy(isLuckyPocketSubmitting = false) }
                showToast(err.message ?: "Could not drop Lucky Pocket")
            }
        }
    }

    fun openLuckyPocketModal(pocketId: String) {
        val roomId = _uiState.value.activeRoom.id
        activePocketClaimsJob?.cancel()
        _uiState.update {
            it.copy(
                selectedLuckyPocketId = pocketId,
                selectedLuckyPocketClaims = emptyList(),
                lastGrabbedPocketAmount = null,
                isLuckyPocketGrabbing = false
            )
        }
        activePocketClaimsJob = viewModelScope.launch {
            luckyPocketRepo.observePocketClaims(roomId, pocketId).collect { claims ->
                val myClaim = claims.firstOrNull { it.userId == currentUid }
                _uiState.update {
                    it.copy(
                        selectedLuckyPocketClaims = claims,
                        lastGrabbedPocketAmount = myClaim?.amount ?: it.lastGrabbedPocketAmount
                    )
                }
            }
        }
    }

    fun openLatestActiveLuckyPocket() {
        val active = _uiState.value.luckyPockets.firstOrNull { it.isActive }
            ?: _uiState.value.luckyPockets.firstOrNull()
        if (active != null) {
            openLuckyPocketModal(active.pocketId)
        }
    }

    fun closeLuckyPocketModal() {
        activePocketClaimsJob?.cancel()
        activePocketClaimsJob = null
        _uiState.update {
            it.copy(
                selectedLuckyPocketId = null,
                selectedLuckyPocketClaims = emptyList(),
                lastGrabbedPocketAmount = null,
                isLuckyPocketGrabbing = false
            )
        }
    }

    fun grabSelectedLuckyPocket() {
        val state = _uiState.value
        val pocketId = state.selectedLuckyPocketId ?: return
        if (state.isLuckyPocketGrabbing) return
        _uiState.update { it.copy(isLuckyPocketGrabbing = true) }
        viewModelScope.launch {
            val res = luckyPocketRepo.claimLuckyPocket(
                roomId = state.activeRoom.id,
                pocketId = pocketId,
                profile = state.currentUserRecord
            )
            res.onSuccess { grab ->
                audioEngine.sfx.playWheelWinChime()
                _uiState.update {
                    it.copy(
                        diamonds = grab.newDiamondBalance,
                        lastGrabbedPocketAmount = grab.amountClaimed,
                        isLuckyPocketGrabbing = false
                    )
                }
                val suffix = if (grab.isFinishedNow) " • Pocket Finished!" else ""
                showToast("🎉 Grabbed +${grab.amountClaimed}💎$suffix")
            }.onFailure { err ->
                _uiState.update { it.copy(isLuckyPocketGrabbing = false) }
                showToast(err.message ?: "Could not grab Lucky Pocket")
            }
        }
    }

    private fun enqueueTieredGiftEffect(
        id: String,
        gift: GiftItem,
        senderUid: String,
        senderName: String,
        recipientUid: String = "",
        recipientName: String,
        senderProfile: UserProfile? = null,
        recipientProfile: UserProfile? = null,
        targetSeatIndex: Int,
        quantity: Int,
        tier: GiftOverlayTier
    ) {
        val now = System.currentTimeMillis()
        val combo = if (gift.price >= 10_000) {
            if (now - lastHighGiftAtMs <= 18_000L) {
                consecutiveHighGiftCount += 1
            } else {
                consecutiveHighGiftCount = 1
            }
            lastHighGiftAtMs = now
            consecutiveHighGiftCount
        } else {
            consecutiveHighGiftCount = 0
            0
        }

        tieredGiftQueue.addLast(
            QueuedTieredGiftEffect(
                id = id,
                gift = gift,
                senderUid = senderUid,
                senderName = senderName,
                recipientUid = recipientUid,
                recipientName = recipientName,
                senderProfile = senderProfile ?: resolveUserProfileByUid(senderUid, senderName),
                recipientProfile = recipientProfile ?: if (recipientUid.isNotBlank()) {
                    resolveUserProfileByUid(recipientUid, recipientName)
                } else null,
                targetSeatIndex = targetSeatIndex,
                quantity = quantity,
                tier = tier,
                durationMs = tier.durationMs,
                comboCount = combo
            )
        )
        _uiState.update { it.copy(queuedTieredGiftCount = tieredGiftQueue.size) }

        if (giftQueuePlayerJob?.isActive != true) {
            giftQueuePlayerJob = viewModelScope.launch {
                while (tieredGiftQueue.isNotEmpty()) {
                    val next = tieredGiftQueue.removeFirst()
                    val started = next.copy(startTimeMs = System.currentTimeMillis())
                    _uiState.update {
                        it.copy(
                            activeTieredGift = started,
                            queuedTieredGiftCount = tieredGiftQueue.size
                        )
                    }
                    when (started.tier) {
                        GiftOverlayTier.TIER_1_ARC,
                        GiftOverlayTier.TIER_2_SHOWCASE -> audioEngine.sfx.playGiftSparkleArpeggio()
                        GiftOverlayTier.TIER_3_SVIP -> audioEngine.sfx.playSvipFanfare()
                        GiftOverlayTier.TIER_4_NOBLE -> audioEngine.sfx.playNobleGrandChime()
                        GiftOverlayTier.TIER_5_MEGA_TAKEOVER -> audioEngine.sfx.playMegaTakeoverFanfare()
                    }
                    delay(started.durationMs)
                    if (started.gift.price >= 10_000) {
                        lastHighGiftAtMs = System.currentTimeMillis()
                    }
                }
                _uiState.update { it.copy(activeTieredGift = null, queuedTieredGiftCount = 0) }
                giftQueuePlayerJob = null
            }
        }
    }

    private fun resolveUserProfileByUid(uid: String, fallbackName: String): UserProfile {
        val state = _uiState.value
        if (uid.isNotBlank() && uid == state.currentUser.id) return state.currentUser
        state.seats.firstOrNull { it.occupant?.id == uid }?.occupant?.let { return it }
        state.liveRoomMembers.firstOrNull { it.id == uid }?.let { return it }
        val cleanName = fallbackName.ifBlank { "Voice Member" }
        val initials = cleanName.trim().split(Regex("\\s+"))
            .take(2).joinToString("") { it.firstOrNull()?.uppercase().orEmpty() }
            .ifBlank { "VC" }.take(2)
        return UserProfile(
            id = uid.ifBlank { "stage_${cleanName.hashCode()}" },
            name = cleanName,
            avatar = AvatarVisual(
                initials = initials,
                gradientStart = Color(0xFFF59E0B),
                gradientEnd = Color(0xFF7C3AED),
                ringColor = Color(0xFFFFD54F)
            ),
            roleBadge = "Member",
            vipTag = "Royal",
            isStar = false,
            followersLabel = "Live",
            genderAge = "✦ Live",
            country = "India",
            bio = "Live in Voice Club 3D Stage",
            achievement = "VIP Guest",
            honor = 0,
            giftWealth = 0
        )
    }

    fun openTakeoverProfile(uid: String, name: String, cachedProfile: UserProfile?) {
        val resolved = cachedProfile ?: resolveUserProfileByUid(uid, name)
        openProfileCard(resolved)
    }

    private fun clearTieredGiftQueue() {
        giftQueuePlayerJob?.cancel()
        giftQueuePlayerJob = null
        tieredGiftQueue.clear()
        pendingSelfGiftTokens.clear()
        consecutiveHighGiftCount = 0
        lastHighGiftAtMs = 0L
        _uiState.update { it.copy(activeTieredGift = null, queuedTieredGiftCount = 0) }
    }

    private fun publishMySessionPeerId(openedPeerId: String) {
        _uiState.update { it.copy(activePeerIdLabel = openedPeerId) }
        val state = _uiState.value
        if (state.currentScreen != AppScreen.VOICE_ROOM && activeRoomPresenceRoomId == null) return
        val roomId = activeRoomPresenceRoomId ?: state.activeRoom.id
        viewModelScope.launch {
            repository.upsertRoomPresence(roomId, state.currentUserRecord, peerId = openedPeerId)
            val seatNum = _uiState.value.userSeatNumber
            if (seatNum > 0) {
                repository.updateSeatPeerId(roomId, seatNum, openedPeerId)
            }
        }
    }

    private fun syncDesiredPeersWithEngine() {
        val state = _uiState.value
        if (state.currentScreen != AppScreen.VOICE_ROOM) return
        val roomId = state.activeRoom.id
        val desired = mutableListOf<DesiredRemotePeer>()
        val seenUids = mutableSetOf<String>()

        state.seats.forEach { seat ->
            val occ = seat.occupant
            if (occ != null && occ.id != currentUid && seat.peerId.isNotBlank()) {
                seenUids.add(occ.id)
                desired += DesiredRemotePeer(
                    uid = occ.id,
                    peerId = seat.peerId,
                    seatNumber = seat.seatNumber,
                    displayName = occ.name
                )
            }
        }

        roomPresencesMap[roomId].orEmpty().forEach { pres ->
            if (pres.userId != currentUid && pres.userId !in seenUids && pres.peerId.isNotBlank()) {
                seenUids.add(pres.userId)
                desired += DesiredRemotePeer(
                    uid = pres.userId,
                    peerId = pres.peerId,
                    seatNumber = -1,
                    displayName = pres.nickname.ifBlank { "Listener" }
                )
            }
        }

        audioEngine.syncRemotePeers(desired)
    }

    private fun startRoomPresenceHeartbeat(roomId: String) {
        presenceHeartbeatJob?.cancel()
        activeRoomPresenceRoomId = roomId
        presenceHeartbeatJob = viewModelScope.launch {
            while (true) {
                val peerId = if (audioEngine.peerClient.status.value == PeerMeshStatus.OPEN) {
                    audioEngine.peerClient.localPeerId.value
                } else {
                    ""
                }
                repository.upsertRoomPresence(roomId, _uiState.value.currentUserRecord, peerId = peerId)
                delay(25_000L)
            }
        }
    }

    private fun stopRoomPresenceHeartbeat() {
        presenceHeartbeatJob?.cancel()
        presenceHeartbeatJob = null
    }

    /**
     * Cleanly vacates the user's mic seat, closes WebRTC connections + PeerJS session,
     * and removes live presence from Firestore. Safe to invoke from ON_STOP or room exit.
     */
    suspend fun cleanupPresenceAndSeatForExit() {
        withContext(NonCancellable) {
            pendingSeatJoinJob?.cancel()
            pendingSeatJoinJob = null
            stopRoomPresenceHeartbeat()
            val roomId = activeRoomPresenceRoomId ?: _uiState.value.activeRoom.id
            val seatNum = _uiState.value.userSeatNumber
            audioEngine.stopRoomAudioSession()
            localMusicPlayer.clearAndRelease()
            if (seatNum > 0) {
                repository.vacateSeat(roomId, seatNum)
            }
            if (activeRoomPresenceRoomId != null) {
                repository.removeRoomPresence(roomId)
                activeRoomPresenceRoomId = null
            }
            _uiState.update {
                it.copy(
                    userSeatNumber = -1,
                    activePeerIdLabel = "",
                    isJoined = false,
                    isMusicPlayerOpen = false
                )
            }
        }
    }

    private fun startGlobalPresenceHeartbeat() {
        globalPresenceHeartbeatJob?.cancel()
        globalPresenceHeartbeatJob = viewModelScope.launch(Dispatchers.IO) {
            delay(250L)
            while (true) {
                val state = _uiState.value
                val inRoom = state.currentScreen == AppScreen.VOICE_ROOM
                socialPresenceRepo.upsertGlobalPresence(
                    profile = state.currentUserRecord,
                    isOnline = true,
                    currentRoomId = if (inRoom) state.activeRoom.displayRoomId else "",
                    currentRoomTitle = if (inRoom) state.activeRoom.title else ""
                )
                delay(25_000L)
            }
        }
    }

    private fun stopGlobalPresenceHeartbeat() {
        globalPresenceHeartbeatJob?.cancel()
        globalPresenceHeartbeatJob = null
    }

    private fun publishGlobalPresenceNow(isOnline: Boolean, roomId: String = "", roomTitle: String = "") {
        viewModelScope.launch(Dispatchers.IO) {
            withContext(NonCancellable) {
                socialPresenceRepo.upsertGlobalPresence(
                    profile = _uiState.value.currentUserRecord,
                    isOnline = isOnline,
                    currentRoomId = roomId,
                    currentRoomTitle = roomTitle
                )
            }
        }
    }

    private fun enqueueSvipEntryEffect(event: SvipEntryBannerEvent) {
        svipEntryQueue.addLast(event)
        _uiState.update { it.copy(queuedSvipEntryCount = svipEntryQueue.size) }
        if (entryBannerJob?.isActive != true) {
            playNextSvipEntryFromQueue()
        }
    }

    private fun playNextSvipEntryFromQueue() {
        val next = svipEntryQueue.removeFirstOrNull()
        if (next == null) {
            _uiState.update { it.copy(activeSvipEntryBanner = null, queuedSvipEntryCount = 0) }
            return
        }
        val level = next.svipLevel.coerceIn(1, 10)
        audioEngine.sfx.playSvipEntrySound(level)
        _uiState.update {
            it.copy(
                activeSvipEntryBanner = next,
                queuedSvipEntryCount = svipEntryQueue.size
            )
        }
        entryBannerJob = viewModelScope.launch {
            delay(4_500L)
            playNextSvipEntryFromQueue()
        }
    }

    fun previewSvipEntryEffect(level: Int) {
        val tier = level.coerceIn(1, 10)
        val rec = _uiState.value.currentUserRecord
        val previewEvent = SvipEntryBannerEvent(
            id = "preview_${tier}_${System.currentTimeMillis()}",
            userId = currentUid,
            username = rec.nickname.ifBlank { "Member" },
            svipLevel = tier,
            avatar = AvatarVisual(
                initials = rec.initials.ifBlank { "VC" },
                gradientStart = Color(rec.avatarStartHex),
                gradientEnd = Color(rec.avatarEndHex),
                ringColor = svipTierForLevel(tier)?.glowColor ?: Color(0xFFFFD54F),
                photoURL = rec.photoURL
            )
        )
        entryBannerJob?.cancel()
        svipEntryQueue.clear()
        audioEngine.sfx.playSvipEntrySound(tier)
        _uiState.update {
            it.copy(
                activeSvipEntryBanner = previewEvent,
                queuedSvipEntryCount = 0
            )
        }
        entryBannerJob = viewModelScope.launch {
            delay(4_500L)
            playNextSvipEntryFromQueue()
        }
    }

    fun suppressNextBackgroundExit() {
        suppressNextBackgroundCleanup = true
        backgroundSuppressedAtMs = System.currentTimeMillis()
    }

    fun onAppBackgrounded() {
        if (suppressNextBackgroundCleanup) {
            return
        }
        stopGlobalPresenceHeartbeat()
        publishGlobalPresenceNow(isOnline = false)
        viewModelScope.launch {
            cleanupPresenceAndSeatForExit()
        }
    }

    fun onAppResumed() {
        val wasSuppressed = suppressNextBackgroundCleanup &&
            (System.currentTimeMillis() - backgroundSuppressedAtMs) < 300_000L
        suppressNextBackgroundCleanup = false
        backgroundSuppressedAtMs = 0L
        val state = _uiState.value
        startGlobalPresenceHeartbeat()
        if (wasSuppressed && state.currentScreen == AppScreen.VOICE_ROOM) {
            // Keep Host seat & active music alive when returning from phone file picker or UPI app
            if (activeRoomPresenceRoomId == state.activeRoom.id) {
                return
            }
        }
        if (state.currentScreen == AppScreen.VOICE_ROOM) {
            val peerId = audioEngine.enterRoomSession(state.activeRoom.id, currentUid)
            _uiState.update { it.copy(activePeerIdLabel = peerId, isJoined = true) }
            startRoomPresenceHeartbeat(state.activeRoom.id)
        }
    }

    override fun onCleared() {
        stopGlobalPresenceHeartbeat()
        selectedProfileCountJobs.forEach { it.cancel() }
        selectedProfileCountJobs.clear()
        entryBannerJob?.cancel()
        detachActiveRoomListeners()
        stopRoomPresenceHeartbeat()
        localMusicPlayer.releaseAll()
        audioEngine.releaseAll()
        super.onCleared()
    }

    private fun hasRecordAudioPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun persistLocalPrefs() {
        val s = _uiState.value
        viewModelScope.launch {
            persistence.save(
                PersistedLocalPrefs(
                    isSpeakerMuted = s.isSpeakerMuted,
                    recentGiftIds = s.recentGiftIds,
                    followedUserIds = s.followedUserIds
                )
            )
        }
    }

    fun showToast(message: String) {
        _uiState.update { it.copy(toastMessage = message) }
        viewModelScope.launch {
            delay(2400L)
            _uiState.update { if (it.toastMessage == message) it.copy(toastMessage = null) else it }
        }
    }

    fun setHomeSubTab(tab: Int) {
        _uiState.update { it.copy(selectedHomeSubTab = tab) }
    }

    fun toggleSearch() {
        numericSearchJob?.cancel()
        _uiState.update {
            val opening = !it.isSearchActive
            it.copy(
                isSearchActive = opening,
                searchQuery = if (!opening) "" else it.searchQuery,
                searchedUserResult = if (!opening) null else it.searchedUserResult,
                searchedRoomResult = if (!opening) null else it.searchedRoomResult,
                searchedUserActiveRoom = if (!opening) null else it.searchedUserActiveRoom,
                isSearchingNumericId = false,
                numericSearchError = null
            )
        }
    }

    fun updateSearchQuery(q: String) {
        _uiState.update {
            it.copy(
                searchQuery = q,
                searchedUserResult = null,
                searchedRoomResult = null,
                searchedUserActiveRoom = null,
                numericSearchError = null,
                isSearchingNumericId = false
            )
        }
        val trimmed = q.trim()
        numericSearchJob?.cancel()
        when {
            VoiceClubFirestoreRepository.isValidNumericRoomId(trimmed) -> {
                val localMatch = _uiState.value.rooms.firstOrNull {
                    it.id == trimmed || it.voiceClubId == trimmed || it.displayRoomId == trimmed
                }
                if (localMatch != null) {
                    _uiState.update { it.copy(searchedRoomResult = localMatch, isSearchingNumericId = false) }
                    return
                }
                _uiState.update { it.copy(isSearchingNumericId = true) }
                numericSearchJob = viewModelScope.launch {
                    delay(220L)
                    val remote = repository.getRoomById(trimmed)
                    if (remote != null) {
                        liveRoomMetadataMap[remote.roomId] = remote
                        rebuildDiscoveryRooms()
                        val summary = _uiState.value.rooms.firstOrNull { it.id == remote.roomId }
                            ?: buildRoomSummaryFromLive(remote)
                        _uiState.update {
                            it.copy(
                                searchedRoomResult = summary,
                                isSearchingNumericId = false,
                                numericSearchError = null
                            )
                        }
                    } else {
                        _uiState.update {
                            it.copy(
                                searchedRoomResult = null,
                                isSearchingNumericId = false,
                                numericSearchError = "No room found with ID $trimmed"
                            )
                        }
                    }
                }
            }
            VoiceClubFirestoreRepository.isValidNumericUserId(trimmed) -> {
                _uiState.update { it.copy(isSearchingNumericId = true) }
                numericSearchJob = viewModelScope.launch {
                    delay(220L)
                    val res = repository.lookupUserByNumericId(trimmed)
                    val user = res.getOrNull()
                    if (user != null) {
                        // Locate any active room the player is currently inside or hosting
                        val activePresenceRoomId = roomPresencesMap.entries.firstOrNull { (_, members) ->
                            members.any { it.userId == user.id || it.numericId == trimmed }
                        }?.key
                        val hostedRoom = _uiState.value.rooms.firstOrNull {
                            it.hostNumericId == trimmed || it.hostAuthUid == user.id
                        }
                        val matchedRoom = activePresenceRoomId?.let { rid ->
                            _uiState.value.rooms.firstOrNull { it.id == rid }
                        } ?: hostedRoom
                        _uiState.update {
                            it.copy(
                                searchedUserResult = user,
                                searchedUserActiveRoom = matchedRoom,
                                isSearchingNumericId = false,
                                numericSearchError = null
                            )
                        }
                    } else {
                        _uiState.update {
                            it.copy(
                                searchedUserResult = null,
                                searchedUserActiveRoom = null,
                                isSearchingNumericId = false,
                                numericSearchError = "No player found with User ID $trimmed"
                            )
                        }
                    }
                }
            }
        }
    }

    fun setCreateRoomDialogOpen(open: Boolean) {
        _uiState.update { it.copy(isCreateRoomDialogOpen = open) }
    }

    fun createPermanentRoom(
        title: String,
        headline: String,
        category: String,
        theme: StageLightingTheme,
        roomAvatar: String = ""
    ) {
        if (_uiState.value.isCreatingRoom) return
        _uiState.update { it.copy(isCreatingRoom = true) }
        viewModelScope.launch {
            val hostNumericId = _uiState.value.currentUser.numericId
            val res = repository.createPermanentRoom(
                title = title,
                headline = headline,
                category = category,
                stageTheme = theme,
                hostNumericId = hostNumericId,
                roomAvatar = roomAvatar
            )
            _uiState.update { it.copy(isCreatingRoom = false) }
            res.onSuccess { liveRoom ->
                liveRoomMetadataMap[liveRoom.roomId] = liveRoom
                rebuildDiscoveryRooms()
                val summary = _uiState.value.rooms.firstOrNull { it.id == liveRoom.roomId }
                    ?: buildRoomSummaryFromLive(liveRoom)
                _uiState.update { it.copy(isCreateRoomDialogOpen = false) }
                showToast("Room created! Permanent ID: ${liveRoom.roomId}")
                openRoom(summary)
            }.onFailure { err ->
                showToast(err.message ?: "Could not create room.")
            }
        }
    }

    fun selectFilterTab(filter: String) {
        _uiState.update { it.copy(selectedFilterTab = filter) }
    }

    fun openRoom(room: RoomSummary? = null, pinVerified: Boolean = false) {
        val targetRoom = room ?: _uiState.value.activeRoom
        val liveMeta = liveRoomMetadataMap[targetRoom.id]
        val isRoomLocked = liveMeta?.isPrivate ?: targetRoom.isPrivate
        val activePin = liveMeta?.roomPin?.ifBlank { targetRoom.roomPin } ?: targetRoom.roomPin
        val isOwnerOrHost = targetRoom.isMyRoom ||
            (targetRoom.hostAuthUid.isNotBlank() && targetRoom.hostAuthUid == currentUid) ||
            (liveMeta != null && (liveMeta.ownerId == currentUid || liveMeta.hostAuthUid == currentUid))

        // Gate locked rooms with the 4-Digit PIN Modal unless Host/Owner, Super Admin, or PIN already verified
        if (!pinVerified && isRoomLocked && activePin.isNotBlank() && !isAdminAccount && !isOwnerOrHost) {
            viewModelScope.launch {
                val banned = repository.isUserBannedFromRoom(targetRoom.id, currentUid)
                if (banned) {
                    showToast("You are permanently banned from this room.")
                    return@launch
                }
                _uiState.update {
                    it.copy(
                        pendingLockedRoom = targetRoom.copy(isPrivate = true, roomPin = activePin),
                        roomPinError = null
                    )
                }
            }
            return
        }

        val previousRoomId = activeRoomPresenceRoomId

        viewModelScope.launch {
            if (!isAdminAccount && !isOwnerOrHost) {
                val banned = repository.isUserBannedFromRoom(targetRoom.id, currentUid)
                if (banned) {
                    showToast("You are permanently banned from this room.")
                    return@launch
                }
            }
            // Start/resume WebRTC listener session & loudspeaker AudioFocus after lock/ban gate passes
            val sessionPeerId = audioEngine.enterRoomSession(targetRoom.id, currentUid)

            if (previousRoomId != null && previousRoomId != targetRoom.id) {
                localMusicPlayer.clearAndRelease()
                clearTieredGiftQueue()
                val seatNum = _uiState.value.userSeatNumber
                if (seatNum > 0) {
                    audioEngine.stepDownToListenerMode()
                    repository.vacateSeat(previousRoomId, seatNum)
                }
                repository.removeRoomPresence(previousRoomId)
            }
            val syncedTheme = liveRoomMetadataMap[targetRoom.id]?.let {
                VoiceClubFirestoreRepository.stageThemeFromWire(it.stageTheme)
            } ?: targetRoom.defaultTheme

            val currentMembers = roomPresencesMap[targetRoom.id].orEmpty().map { it.toUserProfile() }
            val switchedRooms = previousRoomId != null && previousRoomId != targetRoom.id

            _uiState.update { state ->
                state.copy(
                    activeRoom = targetRoom,
                    stageTheme = syncedTheme,
                    liveRoomMembers = currentMembers,
                    seats = VoiceClubCatalog.buildEmptySeats(),
                    chatMessages = emptyList(),
                    luckyPockets = if (switchedRooms) emptyList() else state.luckyPockets,
                    selectedLuckyPocketId = if (switchedRooms) null else state.selectedLuckyPocketId,
                    selectedLuckyPocketClaims = if (switchedRooms) emptyList() else state.selectedLuckyPocketClaims,
                    foodRingResultHistory = if (switchedRooms) emptyList() else state.foodRingResultHistory,
                    isMusicPlayerOpen = if (switchedRooms) false else state.isMusicPlayerOpen,
                    isJoined = true,
                    userSeatNumber = if (switchedRooms) -1 else state.userSeatNumber,
                    activePeerIdLabel = sessionPeerId,
                    currentScreen = AppScreen.VOICE_ROOM,
                    isGiftTrayOpen = false,
                    isRoomDetailsOpen = false
                )
            }
            attachActiveRoomListeners(targetRoom.id)
            startRoomPresenceHeartbeat(targetRoom.id)
            val myRecord = _uiState.value.currentUserRecord
            val inStealthMode = myRecord.stealthMode && myRecord.svipLevel >= 8
            publishGlobalPresenceNow(
                isOnline = true,
                roomId = if (inStealthMode) "" else targetRoom.displayRoomId,
                roomTitle = if (inStealthMode) "" else targetRoom.title
            )
            // Broadcast tier-based SVIP entry showcase to /rooms/{roomId}/events (suppressed in Stealth Mode)
            if (inStealthMode) {
                showToast("👻 Entered in Ghost Stealth Mode (hidden from listener list)")
            } else if (myRecord.svipLevel >= 1) {
                val level = myRecord.svipLevel.coerceIn(1, 10)
                val eventId = "entry_${System.currentTimeMillis()}_${java.util.UUID.randomUUID().toString().replace("-", "").take(6)}"
                seenEntryBannerIds.add(eventId)
                enqueueSvipEntryEffect(
                    SvipEntryBannerEvent(
                        id = eventId,
                        userId = currentUid,
                        username = myRecord.nickname,
                        svipLevel = level,
                        avatar = AvatarVisual(
                            initials = myRecord.initials,
                            gradientStart = Color(myRecord.avatarStartHex),
                            gradientEnd = Color(myRecord.avatarEndHex),
                            ringColor = svipTierForLevel(level)?.glowColor ?: Color(0xFFFFD54F),
                            photoURL = myRecord.photoURL
                        )
                    )
                )
                repository.broadcastRoomEntryEvent(
                    roomId = targetRoom.id,
                    eventId = eventId,
                    profile = myRecord,
                    svipLevel = level
                )
                val tierTitle = svipTierForLevel(level)?.title ?: "SVIP $level"
                val entryText = if (level == 10) {
                    "${myRecord.nickname} is coming... • Supreme Celestial Warrior"
                } else {
                    "${myRecord.nickname} is coming... • $tierTitle"
                }
                repository.sendRoomMessage(
                    roomId = targetRoom.id,
                    profile = myRecord,
                    roleBadge = if (level == 10) "SVIP 10" else "SVIP $level",
                    text = entryText,
                    svipLevel = level,
                    entryBanner = true
                )
            }
        }
    }

    fun joinFollowedUserRoom(roomIdRaw: String, roomTitleHint: String = "") {
        val roomId = roomIdRaw.trim()
        if (roomId.isBlank()) return
        val localMatch = _uiState.value.rooms.firstOrNull {
            it.id == roomId || it.displayRoomId == roomId || it.voiceClubId == roomId
        }
        if (localMatch != null) {
            openRoom(localMatch)
            return
        }
        viewModelScope.launch {
            val remote = repository.getRoomById(roomId)
            if (remote != null) {
                liveRoomMetadataMap[remote.roomId] = remote
                rebuildDiscoveryRooms()
                val summary = _uiState.value.rooms.firstOrNull { it.id == remote.roomId }
                    ?: buildRoomSummaryFromLive(remote)
                openRoom(summary)
            } else {
                showToast("Room ${roomTitleHint.ifBlank { roomId }} is no longer active")
            }
        }
    }

    /**
     * Auto-joins a Voice Room opened via a shared invite link (`?room=<id>`) or `dreamworld://join`.
     */
    fun handleDeepLinkRoom(roomIdRaw: String) {
        val roomId = roomIdRaw.trim()
        if (roomId.isBlank()) return
        viewModelScope.launch {
            // Wait briefly for initial room list and profile hydration right after sign-in
            var attempts = 0
            while (_uiState.value.rooms.isEmpty() && attempts < 10) {
                delay(200L)
                attempts++
            }
            val alreadyInRoom = _uiState.value.currentScreen == AppScreen.VOICE_ROOM &&
                (_uiState.value.activeRoom.id == roomId ||
                    _uiState.value.activeRoom.displayRoomId == roomId ||
                    _uiState.value.activeRoom.voiceClubId == roomId)
            if (alreadyInRoom) return@launch
            joinFollowedUserRoom(roomId, roomId)
        }
    }

    fun closeRoomToHome() {
        viewModelScope.launch {
            cleanupPresenceAndSeatForExit()
            detachActiveRoomListeners()
            seenEntryBannerIds.clear()
            svipEntryQueue.clear()
            entryBannerJob?.cancel()
            publishGlobalPresenceNow(isOnline = true, roomId = "", roomTitle = "")
            _uiState.update {
                it.copy(
                    currentScreen = AppScreen.HOME,
                    isGiftTrayOpen = false,
                    isRoomDetailsOpen = false,
                    selectedProfileUser = null,
                    selectedProfileSeatNumber = null,
                    activeSvipEntryBanner = null,
                    queuedSvipEntryCount = 0
                )
            }
        }
    }

    fun requestCameraReset() {
        _uiState.update { it.copy(cameraResetTick = it.cameraResetTick + 1) }
        audioEngine.updateListenerOrbit(0f, 0.24f)
        showToast("3D Stage camera & spatial audio centered")
    }

    fun onStageCameraOrbitChanged(yaw: Float, pitch: Float) {
        audioEngine.updateListenerOrbit(yaw, pitch)
    }

    fun toggleSpeakerMute() {
        val nextMuted = !_uiState.value.isSpeakerMuted
        audioEngine.setSpeakerMuted(nextMuted)
        _uiState.update { it.copy(isSpeakerMuted = nextMuted) }
        persistLocalPrefs()
        if (!nextMuted) {
            audioEngine.sfx.playLockClick(locked = false)
        }
        showToast(if (nextMuted) "Room Audio & SFX Muted" else "3D Spatial Audio & SFX On")
    }

    fun toggleLocalMicMonitor() {
        val next = !_uiState.value.localMonitorEnabled
        audioEngine.setLocalMonitorEnabled(next)
        showToast(if (next) "Local 3D Mic Monitor On" else "Local Mic Monitor Off")
    }

    fun onSeatTapped(seat: VoiceSeat) {
        val occupant = seat.occupant
        if (occupant != null) {
            openProfileCard(occupant, seat.seatNumber)
            return
        }
        if (seat.isLocked && !canModerateMicSeats()) {
            audioEngine.sfx.playLockClick(locked = true)
            showToast("Seat Locked by Host")
            return
        }
        _uiState.update { it.copy(selectedActionSeatNumber = seat.seatNumber) }
    }

    fun closeSeatActionSheet() {
        _uiState.update { it.copy(selectedActionSeatNumber = null) }
    }

    fun canModerateMicSeats(): Boolean =
        isCurrentUserHost() || isCurrentUserRoomOwner() || isAdminAccount

    fun isCurrentUserHost(): Boolean = _uiState.value.userSeatNumber == 1

    fun isCurrentUserRoomOwner(): Boolean {
        val ownerId = _uiState.value.activeRoom.hostAuthUid
        return (ownerId.isNotBlank() && ownerId == currentUid) || isAdminAccount
    }

    fun superAdminUidOrEmpty(): String =
        _uiState.value.officialResellers.firstOrNull { it.isSuperAdmin }?.userId
            ?: if (isAdminAccount) currentUid else ""

    fun isTargetSuperAdmin(targetUid: String): Boolean {
        if (targetUid.isBlank()) return false
        if (isAdminAccount && targetUid == currentUid) return true
        return _uiState.value.officialResellers.any { it.userId == targetUid && it.isSuperAdmin }
    }

    fun dismissRoomPinModal() {
        _uiState.update { it.copy(pendingLockedRoom = null, roomPinError = null) }
    }

    fun submitRoomPin(enteredPin: String) {
        val pending = _uiState.value.pendingLockedRoom ?: return
        val clean = enteredPin.trim()
        if (clean.length != 4) {
            _uiState.update { it.copy(roomPinError = "Enter all 4 digits.") }
            return
        }
        val expected = liveRoomMetadataMap[pending.id]?.roomPin?.ifBlank { pending.roomPin } ?: pending.roomPin
        if (clean == expected || isAdminAccount) {
            _uiState.update { it.copy(pendingLockedRoom = null, roomPinError = null) }
            openRoom(pending, pinVerified = true)
        } else {
            audioEngine.sfx.playLockClick(locked = true)
            _uiState.update { it.copy(roomPinError = "Incorrect PIN. Try again.") }
        }
    }

    fun updateRoomLockPin(enable: Boolean, pin: String) {
        if (!canModerateMicSeats()) {
            showToast("Only Room Host, Owner, or Super Admin can lock this room.")
            return
        }
        val roomId = _uiState.value.activeRoom.id
        val cleanPin = if (enable) pin.trim() else ""
        if (enable && !cleanPin.matches(Regex("^[0-9]{4}$"))) {
            showToast("Enter a valid 4-digit numeric PIN.")
            return
        }
        viewModelScope.launch {
            val res = repository.updateRoomPrivacyPin(roomId, enable, cleanPin)
            res.onSuccess {
                liveRoomMetadataMap[roomId]?.let { existing ->
                    liveRoomMetadataMap[roomId] = existing.copy(isPrivate = enable, roomPin = cleanPin)
                }
                rebuildDiscoveryRooms()
                audioEngine.sfx.playLockClick(locked = enable)
                showToast(
                    if (enable) "Room locked with 4-digit PIN."
                    else "Room lock removed. Anyone can now join."
                )
            }.onFailure { err ->
                showToast(err.message ?: "Could not update room lock.")
            }
        }
    }

    fun kickUserFromRoom(
        target: UserProfile,
        seatNumber: Int? = null,
        reason: String = "Removed by Host"
    ) {
        if (!canModerateMicSeats()) {
            showToast("Only Room Host, Owner, or Super Admin can kick users.")
            return
        }
        if (target.id == currentUid) {
            showToast("You cannot kick yourself.")
            return
        }
        if (isTargetSuperAdmin(target.id)) {
            showToast("Super Admin is immune and cannot be kicked.")
            return
        }
        val roomId = _uiState.value.activeRoom.id
        val effectiveSeat = seatNumber ?: _uiState.value.seats.firstOrNull { it.occupant?.id == target.id }?.seatNumber
        audioEngine.sfx.playLockClick(locked = true)
        viewModelScope.launch {
            val res = repository.kickUserFromRoom(roomId, target, effectiveSeat, reason)
            res.onSuccess {
                showToast("Kicked ${target.name} from the room.")
            }.onFailure { err ->
                showToast(err.message ?: "Could not kick user from room.")
            }
        }
    }

    fun banUserFromRoom(
        target: UserProfile,
        seatNumber: Int? = null,
        reason: String = "Banned by Host"
    ) {
        if (!canModerateMicSeats()) {
            showToast("Only Room Host, Owner, or Super Admin can ban users.")
            return
        }
        if (target.id == currentUid) {
            showToast("You cannot ban yourself.")
            return
        }
        if (isTargetSuperAdmin(target.id)) {
            showToast("Super Admin is immune and cannot be banned.")
            return
        }
        val roomId = _uiState.value.activeRoom.id
        val effectiveSeat = seatNumber ?: _uiState.value.seats.firstOrNull { it.occupant?.id == target.id }?.seatNumber
        audioEngine.sfx.playLockClick(locked = true)
        viewModelScope.launch {
            val res = repository.banUserFromRoom(roomId, target, effectiveSeat, reason)
            res.onSuccess {
                showToast("Banned ${target.name} from this room.")
            }.onFailure { err ->
                showToast(err.message ?: "Could not ban user from room.")
            }
        }
    }

    fun unbanUserFromRoom(targetUid: String) {
        if (!canModerateMicSeats()) {
            showToast("Only Room Host, Owner, or Super Admin can unban users.")
            return
        }
        val roomId = _uiState.value.activeRoom.id
        viewModelScope.launch {
            val res = repository.unbanUserFromRoom(roomId, targetUid)
            res.onSuccess {
                showToast("User unbanned. They can rejoin this room.")
            }.onFailure { err ->
                showToast(err.message ?: "Could not unban user.")
            }
        }
    }

    fun toggleStealthMode() {
        val state = _uiState.value
        if (state.mySvipLevel < 8) {
            showToast("Stealth / Ghost Entry unlocks at SVIP 8!")
            setSvipStoreOpen(true)
            return
        }
        val next = !state.isStealthModeEnabled
        val updatedRec = state.currentUserRecord.copy(stealthMode = next)
        _uiState.update {
            it.copy(
                isStealthModeEnabled = next,
                currentUserRecord = updatedRec,
                currentUser = it.currentUser.copy(stealthMode = next)
            )
        }
        viewModelScope.launch {
            val res = repository.updateStealthMode(next)
            if (res.isSuccess) {
                val roomId = activeRoomPresenceRoomId
                if (roomId != null) {
                    repository.upsertRoomPresence(
                        roomId = roomId,
                        profile = updatedRec,
                        peerId = if (audioEngine.peerClient.status.value == PeerMeshStatus.OPEN) {
                            audioEngine.peerClient.localPeerId.value
                        } else {
                            ""
                        }
                    )
                    publishGlobalPresenceNow(
                        isOnline = true,
                        roomId = if (next) "" else _uiState.value.activeRoom.displayRoomId,
                        roomTitle = if (next) "" else _uiState.value.activeRoom.title
                    )
                }
                showToast(
                    if (next) "👻 Stealth Mode ON: Invisible entry & listener list"
                    else "Stealth Mode OFF: Public presence & entry rides restored"
                )
            } else {
                showToast("Could not update Stealth Mode")
            }
        }
    }

    fun requestHopOntoSeat(seatNumber: Int) {
        if (hasRecordAudioPermission()) {
            completeSeatHopWithLiveMic(seatNumber)
        } else {
            _uiState.update { it.copy(pendingMicPermissionSeat = seatNumber) }
        }
    }

    fun retryMicPermission() {
        val targetSeat = _uiState.value.userSeatNumber.takeIf { it > 0 }
            ?: _uiState.value.seats.firstOrNull { it.occupant == null && !it.isLocked }?.seatNumber
            ?: 1
        requestHopOntoSeat(targetSeat)
    }

    fun onMicPermissionResult(granted: Boolean) {
        val targetSeat = _uiState.value.pendingMicPermissionSeat
        _uiState.update { it.copy(pendingMicPermissionSeat = null) }
        if (granted && targetSeat != null) {
            completeSeatHopWithLiveMic(targetSeat)
        } else if (!granted) {
            audioEngine.setMicBlocked()
            showToast("Mic blocked — tap Retry to enable live voice")
        }
    }

    fun unlockAudioOnFirstRoomTap() {
        audioEngine.unlockAudioOnFirstGesture()
    }

    fun enableSoundFromBanner() {
        val granted = audioEngine.resumePlaybackFromUserGesture()
        if (granted) {
            audioEngine.sfx.playLockClick(locked = false)
            showToast("Loudspeaker audio & room sound enabled")
        } else {
            showToast("Audio output resumed — check media/call volume")
        }
    }

    fun reconnectVoiceAudio() {
        val state = _uiState.value
        if (state.currentScreen != AppScreen.VOICE_ROOM) return
        val newPeerId = audioEngine.reconnectAudio()
        if (newPeerId.isNotBlank()) {
            // Do NOT publish un-opened peerId yet; onPeerOpenInRoom writes it once OPEN fires
            showToast("Reconnecting WebRTC & PeerJS audio...")
        }
    }

    private fun completeSeatHopWithLiveMic(seatNumber: Int) {
        val state = _uiState.value
        val roomId = state.activeRoom.id
        val prevSeat = state.userSeatNumber

        pendingSeatJoinJob?.cancel()
        pendingSeatJoinJob = viewModelScope.launch {
            // Wait until BOTH local mic AudioTrack is acquired AND peer.open == true before signaling
            val readyPeerId = audioEngine.ensureMicAndPeerReadyForSeat(
                roomId = roomId,
                uid = currentUid,
                seatNumber = seatNumber,
                startMuted = state.isUserMuted,
                timeoutMs = 5_000L
            )
            if (_uiState.value.currentScreen != AppScreen.VOICE_ROOM || _uiState.value.activeRoom.id != roomId) {
                return@launch
            }

            // Only write a confirmed OPEN peerId to Firestore (if timed out, empty string lets
            // onPeerOpenInRoom publish the peerId automatically as soon as retry connects).
            val result = repository.claimSeat(
                roomId = roomId,
                seatNumber = seatNumber,
                profile = _uiState.value.currentUserRecord,
                peerId = readyPeerId,
                muted = _uiState.value.isUserMuted
            )
            if (result.isFailure) {
                if (prevSeat <= 0) {
                    audioEngine.stepDownToListenerMode()
                }
                showToast(result.exceptionOrNull()?.message ?: "Could not claim Seat #$seatNumber")
                return@launch
            }

            if (prevSeat > 0 && prevSeat != seatNumber) {
                repository.vacateSeat(roomId, prevSeat)
            }

            if (readyPeerId.isNotBlank()) {
                repository.upsertRoomPresence(roomId, _uiState.value.currentUserRecord, peerId = readyPeerId)
            }
            audioEngine.sfx.playSeatHopChime()

            _uiState.update {
                it.copy(
                    userSeatNumber = seatNumber,
                    activePeerIdLabel = readyPeerId.ifBlank { it.activePeerIdLabel }
                )
            }
            syncDesiredPeersWithEngine()

            repository.sendRoomMessage(
                roomId = roomId,
                profile = _uiState.value.currentUserRecord,
                roleBadge = if (seatNumber == 1) "Host" else "Mic #$seatNumber",
                text = "joined Mic Pedestal #$seatNumber (Live Two-Way Audio) 🎙️"
            )
            showToast("Live Mic on Seat #$seatNumber")
        }
    }

    fun leaveUserSeat(silent: Boolean = false) {
        pendingSeatJoinJob?.cancel()
        pendingSeatJoinJob = null
        val roomId = _uiState.value.activeRoom.id
        val prevSeat = _uiState.value.userSeatNumber
        // Step down into listener mode so incoming room voice continues smoothly
        audioEngine.stepDownToListenerMode()
        if (prevSeat == 1) {
            localMusicPlayer.clearAndRelease()
        }
        if (!silent) {
            audioEngine.sfx.playLockClick(locked = true)
        }
        lastSyncedSpeakingSeat = -1
        lastSyncedSpeakingState = false
        _uiState.update {
            it.copy(
                userSeatNumber = -1,
                selectedActionSeatNumber = null,
                isMusicPlayerOpen = if (prevSeat == 1) false else it.isMusicPlayerOpen
            )
        }
        if (prevSeat > 0) {
            viewModelScope.launch {
                repository.vacateSeat(roomId, prevSeat)
            }
        }
        if (!silent) {
            showToast("Stepped down to Listener mode")
        }
    }

    // --- HOST-ONLY PHONE-LOCAL MUSIC PLAYER (ZERO AUTO-DUCKING, ZERO UPLOAD) ---

    fun toggleMusicPlayerSheet(open: Boolean? = null) {
        val targetOpen = open ?: !_uiState.value.isMusicPlayerOpen
        if (targetOpen && !isCurrentUserHost()) {
            showToast("Claim Seat #1 (Host) to play local room music")
            return
        }
        _uiState.update { it.copy(isMusicPlayerOpen = targetOpen) }
    }

    fun onLocalMusicFileSelected(uri: Uri) {
        suppressNextBackgroundCleanup = false
        if (!isCurrentUserHost()) {
            showToast("Only the Host can load local music")
            return
        }
        localMusicPlayer.loadLocalAudioUri(uri)
    }

    fun onLocalMusicFilesAdded(uris: List<Uri>) {
        suppressNextBackgroundCleanup = false
        if (!isCurrentUserHost()) {
            showToast("Only the Host can add songs")
            return
        }
        localMusicPlayer.addLocalAudioUris(uris) { count ->
            if (count > 0) {
                showToast("Saved $count song(s) permanently to Music Library!")
            } else {
                showToast("Could not import selected audio file(s)")
            }
        }
    }

    fun onLocalMusicUrlAdded(title: String, url: String) {
        if (!isCurrentUserHost()) {
            showToast("Only the Host can add songs")
            return
        }
        localMusicPlayer.addRemoteAudioUrl(title, url)
            .onSuccess { item -> showToast("Saved '${item.title}' to Music Library!") }
            .onFailure { err -> showToast(err.message ?: "Invalid audio URL") }
    }

    fun onPlaySavedSong(song: SavedSongItem) {
        if (!isCurrentUserHost()) {
            showToast("Only the Host can play room music")
            return
        }
        localMusicPlayer.playSavedSong(song)
    }

    fun onDeleteSavedSong(songId: String) {
        localMusicPlayer.deleteSavedSong(songId)
        showToast("Removed song from Music Library")
    }

    fun toggleLocalMusicPlayPause() {
        localMusicPlayer.togglePlayPause()
    }

    fun seekLocalMusic(positionMs: Long) {
        localMusicPlayer.seekTo(positionMs)
    }

    fun toggleLocalMusicLoop() {
        localMusicPlayer.toggleLoop()
    }

    fun setLocalMusicVolume(volume: Float) {
        localMusicPlayer.setVolume(volume)
    }

    fun toggleUserMute() {
        val state = _uiState.value
        val seatNum = state.userSeatNumber
        if (seatNum > 0 && seatNum in state.hostMutedSeats) {
            showToast("Muted by Host on Seat #$seatNum")
            return
        }
        val newMuted = !state.isUserMuted
        audioEngine.setLocalMuted(newMuted)
        audioEngine.sfx.playLockClick(locked = newMuted)
        if (newMuted) {
            lastSyncedSpeakingState = false
        }
        _uiState.update { it.copy(isUserMuted = newMuted) }
        if (seatNum > 0) {
            viewModelScope.launch {
                repository.updateMySeatMute(state.activeRoom.id, seatNum, newMuted)
            }
        }
        showToast(if (newMuted) "Live Mic Muted" else "Live Mic On")
    }

    fun toggleHostMuteSeat(seatNumber: Int) {
        if (!isCurrentUserHost() && !isCurrentUserRoomOwner() && !isAdminAccount) {
            showToast("Claim Seat #1 (Host) to moderate other mics")
            return
        }
        val targetSeat = _uiState.value.seats.find { it.seatNumber == seatNumber }
        val targetSvip = targetSeat?.occupant?.svipLevel ?: 0
        val currentlyMuted = seatNumber in _uiState.value.hostMutedSeats
        val nextMuted = !currentlyMuted
        // Anti-Mute Protection (SVIP 7-10): only Room Owner or Super Admin can override
        if (nextMuted && targetSvip >= 7 && !isCurrentUserRoomOwner() && !isAdminAccount) {
            showToast("🛡️ Protected by SVIP $targetSvip Anti-Mute Shield! Only Host/Admin can override.")
            return
        }
        audioEngine.setSeatHostMuted(seatNumber, nextMuted)
        audioEngine.sfx.playLockClick(locked = nextMuted)
        viewModelScope.launch {
            val res = repository.setSeatHostMuted(_uiState.value.activeRoom.id, seatNumber, nextMuted)
            if (res.isSuccess) {
                showToast(if (nextMuted) "Host muted Seat #$seatNumber" else "Host unmuted Seat #$seatNumber")
            } else {
                showToast("Could not update Seat #$seatNumber mute")
            }
        }
    }

    fun kickUserFromSeat(seatNumber: Int) {
        if (!isCurrentUserHost() && !isCurrentUserRoomOwner() && !isAdminAccount) {
            showToast("Claim Seat #1 (Host) to kick users from seats")
            return
        }
        val targetSeat = _uiState.value.seats.find { it.seatNumber == seatNumber } ?: return
        val occupant = targetSeat.occupant ?: return
        if (occupant.id == currentUid) {
            leaveUserSeat(silent = false)
            return
        }
        // Anti-Kick Protection (SVIP 7-10): only Room Owner or Super Admin can override
        if (occupant.svipLevel >= 7 && !isCurrentUserRoomOwner() && !isAdminAccount) {
            showToast("🛡️ Protected by SVIP ${occupant.svipLevel} Anti-Kick Shield! Only Host/Admin can override.")
            return
        }
        audioEngine.sfx.playLockClick(locked = true)
        viewModelScope.launch {
            val res = repository.kickSeatAsHost(_uiState.value.activeRoom.id, seatNumber)
            if (res.isSuccess) {
                showToast("Removed ${occupant.name} from Seat #$seatNumber")
            } else {
                showToast("Permission denied — SVIP 7+ requires Room Owner/Admin")
            }
        }
    }

    fun removeAndLockSeat(seatNumber: Int) {
        if (!canModerateMicSeats()) {
            showToast("Only Room Host or Admin can lock seats")
            return
        }
        val targetSeat = _uiState.value.seats.find { it.seatNumber == seatNumber } ?: return
        val occupant = targetSeat.occupant
        if (occupant != null && occupant.id == currentUid) {
            leaveUserSeat(silent = true)
            viewModelScope.launch {
                val res = repository.setSeatLockAsHost(_uiState.value.activeRoom.id, seatNumber, true)
                if (res.isSuccess) showToast("Seat #$seatNumber locked")
            }
            return
        }
        if (occupant != null && occupant.svipLevel >= 7 && !isCurrentUserRoomOwner() && !isAdminAccount) {
            showToast("🛡️ Protected by SVIP ${occupant.svipLevel} Anti-Kick Shield! Only Host/Admin can override.")
            return
        }
        audioEngine.sfx.playLockClick(locked = true)
        viewModelScope.launch {
            val res = if (occupant != null) {
                repository.removeAndLockSeatAsHost(_uiState.value.activeRoom.id, seatNumber)
            } else {
                repository.setSeatLockAsHost(_uiState.value.activeRoom.id, seatNumber, true)
            }
            if (res.isSuccess) {
                showToast(
                    if (occupant != null) "Removed ${occupant.name} & locked Seat #$seatNumber"
                    else "Seat #$seatNumber locked"
                )
            } else {
                showToast("Permission denied — SVIP 7+ requires Room Owner/Admin")
            }
        }
    }

    fun toggleSeatLock(seatNumber: Int) {
        if (!canModerateMicSeats()) {
            showToast("Only Room Host or Admin can lock or unlock seats")
            return
        }
        val seat = _uiState.value.seats.find { it.seatNumber == seatNumber } ?: return
        if (seat.occupant != null) {
            removeAndLockSeat(seatNumber)
            return
        }
        val nextLocked = !seat.isLocked
        audioEngine.sfx.playLockClick(nextLocked)
        viewModelScope.launch {
            val res = repository.setSeatLockAsHost(_uiState.value.activeRoom.id, seatNumber, nextLocked)
            if (res.isSuccess) {
                showToast(if (nextLocked) "Seat #$seatNumber locked" else "Seat #$seatNumber unlocked")
            } else {
                showToast("Could not update Seat #$seatNumber lock")
            }
        }
    }

    fun sendChatMessage(rawText: String) {
        val text = rawText.trim()
        if (text.isEmpty()) return
        val state = _uiState.value
        val role = when {
            state.userSeatNumber == 1 -> "Host"
            state.userSeatNumber > 1 -> "Mic #${state.userSeatNumber}"
            else -> "Member"
        }
        viewModelScope.launch {
            repository.sendRoomMessage(
                roomId = state.activeRoom.id,
                profile = state.currentUserRecord,
                roleBadge = role,
                text = text
            )
        }
    }

    fun clearLocalChatView() {
        _uiState.update { it.copy(chatMessages = emptyList()) }
        showToast("Cleared local chat display")
    }

    fun toggleGiftTray(open: Boolean? = null) {
        _uiState.update { it.copy(isGiftTrayOpen = open ?: !it.isGiftTrayOpen) }
    }

    fun selectGiftCategory(category: GiftCategory) {
        _uiState.update { state ->
            val available = giftsForCategory(category, state.recentGiftIds)
            state.copy(
                selectedGiftCategory = category,
                selectedGift = available.firstOrNull() ?: state.selectedGift
            )
        }
    }

    fun giftsForCategory(category: GiftCategory, recentIds: List<String> = _uiState.value.recentGiftIds): List<GiftItem> {
        return if (category == GiftCategory.RECENT) {
            val mapped = recentIds.mapNotNull { id -> VoiceClubCatalog.gifts.find { it.id == id } }
            if (mapped.isEmpty()) VoiceClubCatalog.gifts.take(4) else mapped
        } else {
            VoiceClubCatalog.gifts.filter { it.category == category }
        }
    }

    fun selectGift(gift: GiftItem) {
        _uiState.update { it.copy(selectedGift = gift) }
    }

    fun selectRecipient(userId: String) {
        _uiState.update { it.copy(selectedRecipientId = userId) }
    }

    fun selectQuantity(qty: Int) {
        _uiState.update { it.copy(selectedQuantity = qty) }
    }

    fun sendSelectedGift() {
        val state = _uiState.value
        val gift = state.selectedGift
        val qty = state.selectedQuantity
        if (qty !in 1..999) return
        if (gift.requiredSvipLevel > 0 && state.mySvipLevel < gift.requiredSvipLevel) {
            showToast("Unlock SVIP ${gift.requiredSvipLevel} to send ${gift.name}!")
            setSvipStoreOpen(true)
            return
        }
        val totalCostLong = gift.price.toLong() * qty.toLong()

        if (state.diamonds.toLong() < totalCostLong) {
            _uiState.update { it.copy(isRechargeModalOpen = true) }
            val formattedCost = java.text.NumberFormat.getIntegerInstance(java.util.Locale.US).format(totalCostLong)
            showToast("Need $formattedCost diamonds — Recharge Store opened")
            return
        }

        val totalCost = totalCostLong.toInt()
        val targetSeatIndex = if (state.selectedRecipientId == "ALL") {
            0
        } else {
            state.seats.indexOfFirst { it.occupant?.id == state.selectedRecipientId }
                .takeIf { it >= 0 } ?: 0
        }

        val recipientName = if (state.selectedRecipientId == "ALL") {
            "the 3D Stage"
        } else {
            state.seats.firstOrNull { it.occupant?.id == state.selectedRecipientId }?.occupant?.name
                ?: "the 3D Stage"
        }

        val newDiamonds = (state.diamonds - totalCost).coerceAtLeast(0)
        val newXp = ((state.knightXp + (totalCost / 5).coerceIn(2, 50)) % 100)
        val updatedRecent = (listOf(gift.id) + state.recentGiftIds.filter { it != gift.id }).take(8)
        val now = System.currentTimeMillis()
        val overlaySeatIndex = if (state.selectedRecipientId == "ALL") -1 else targetSeatIndex
        val tier = gift.overlayTier()

        pendingSelfGiftTokens.add("$currentUid|${gift.id}|$targetSeatIndex|$qty")

        if (tier == null) {
            val localEffect = Active3DGiftEffect(
                id = now,
                gift = gift,
                targetSeatIndex = overlaySeatIndex,
                quantity = qty,
                startTimeMs = now
            )
            audioEngine.sfx.playGiftSparkleArpeggio()
            _uiState.update { s ->
                s.copy(
                    diamonds = newDiamonds,
                    knightXp = newXp,
                    recentGiftIds = updatedRecent,
                    active3DGiftEffects = (s.active3DGiftEffects + localEffect).takeLast(6),
                    isGiftTrayOpen = false
                )
            }
        } else {
            _uiState.update { s ->
                s.copy(
                    diamonds = newDiamonds,
                    knightXp = newXp,
                    recentGiftIds = updatedRecent,
                    isGiftTrayOpen = false
                )
            }
            val recipientOccupant = if (state.selectedRecipientId == "ALL") {
                state.seats.firstOrNull { it.occupant != null }?.occupant
            } else {
                state.seats.firstOrNull { it.occupant?.id == state.selectedRecipientId }?.occupant
            }
            enqueueTieredGiftEffect(
                id = "local-$now",
                gift = gift,
                senderUid = currentUid,
                senderName = state.currentUser.name,
                recipientUid = recipientOccupant?.id.orEmpty(),
                recipientName = recipientName,
                senderProfile = state.currentUser,
                recipientProfile = recipientOccupant,
                targetSeatIndex = overlaySeatIndex,
                quantity = qty,
                tier = tier
            )
        }
        persistLocalPrefs()

        viewModelScope.launch {
            val walletRes = repository.updateMyWallet(newDiamonds, newXp, state.todaysPrize)
            if (walletRes.isFailure) {
                pendingSelfGiftTokens.remove("$currentUid|${gift.id}|$targetSeatIndex|$qty")
                showToast("Could not complete gift payment — please retry.")
                return@launch
            }
            repository.broadcastGiftEvent(
                roomId = state.activeRoom.id,
                profile = state.currentUserRecord,
                giftId = gift.id,
                targetSeatIndex = targetSeatIndex,
                quantity = qty
            )
            repository.sendRoomMessage(
                roomId = state.activeRoom.id,
                profile = state.currentUserRecord,
                roleBadge = if (state.userSeatNumber == 1) "Host" else "Member",
                text = "sent ${gift.name} ×$qty to $recipientName!",
                giftLog = true,
                giftEmoji = gift.emoji
            )
            // Award 1 Nobility ("Nobel") EXP per diamond sent and check rank promotion / monthly safe target
            runCatching {
                val (updatedNob, prevRank) = nobilityRepo.recordGiftExp(
                    uid = currentUid,
                    diamondsSent = totalCostLong,
                    userNumericId = state.currentUserRecord.numericId,
                    username = state.currentUserRecord.nickname.ifBlank { state.currentUser.name }
                )
                _uiState.update { s ->
                    val newRec = s.currentUserRecord.copy(nobilityRank = updatedNob.rankIndex)
                    val newUser = s.currentUser.copy(nobilityRank = updatedNob.rankIndex)
                    s.copy(
                        myNobility = updatedNob,
                        currentUserRecord = newRec,
                        currentUser = newUser
                    )
                }
                if (prevRank != null && updatedNob.rankIndex > prevRank) {
                    val rankName = nobilityRankNameForIndex(updatedNob.rankIndex)
                    showToast("👑 Ascended to Royal Nobility: $rankName!")
                    // Refresh room presence & mic seat so new crest displays immediately
                    val activeId = _uiState.value.activeRoom.id
                    if (_uiState.value.currentScreen == AppScreen.VOICE_ROOM && activeId.isNotBlank()) {
                        val updatedRec = _uiState.value.currentUserRecord
                        repository.upsertRoomPresence(
                            roomId = activeId,
                            profile = updatedRec,
                            peerId = audioEngine.peerClient.localPeerId.value
                        )
                    }
                }
            }
            // Atomically increment Room & Global Top Gifters Leaderboard (Daily & Weekly)
            runCatching {
                val freshRec = _uiState.value.currentUserRecord
                leaderboardRepo.recordGiftContribution(
                    roomId = state.activeRoom.id,
                    profile = freshRec,
                    diamondValue = totalCostLong,
                    nobilityRankIndex = freshRec.nobilityRank
                )
            }
            // Credit monthly gift diamonds to sender's Royal Family if joined
            val senderFreshRec = _uiState.value.currentUserRecord
            if (senderFreshRec.familyId.isNotBlank()) {
                runCatching {
                    familyRepo.recordMemberGiftDiamonds(
                        familyId = senderFreshRec.familyId,
                        diamondValue = totalCostLong
                    )
                }
            }
            // Credit active Live Room PK Battle score (2x in final 60s) & track PK MVP
            val activePk = _uiState.value.activePkBattle
            if (activePk != null && activePk.isActive(System.currentTimeMillis())) {
                val pkTeam = when (activePk.modeEnum) {
                    PkBattleMode.INTRA_ROOM -> pkTeamForSeatNumber(targetSeatIndex + 1)
                    PkBattleMode.FAMILY_VS_FAMILY -> {
                        if (senderFreshRec.familyId.isNotBlank() && senderFreshRec.familyId == activePk.goldFamilyId) {
                            PkTeam.GOLD
                        } else if (senderFreshRec.familyId.isNotBlank() && senderFreshRec.familyId == activePk.crimsonFamilyId) {
                            PkTeam.CRIMSON
                        } else {
                            pkTeamForSeatNumber(targetSeatIndex + 1)
                        }
                    }
                }
                runCatching {
                    val credited = pkBattleRepo.recordPkGiftContribution(
                        battle = activePk,
                        senderProfile = senderFreshRec,
                        team = pkTeam,
                        diamondValue = totalCostLong
                    )
                    if (credited != null && credited.second) {
                        showToast("⚡ 2× DOUBLE POINTS! +${credited.first} to ${if (pkTeam == PkTeam.GOLD) activePk.goldLabel else activePk.crimsonLabel}")
                    }
                }
            }
            // Daily VIP Task: Send 1 Diamond Gift
            recordDailyTaskProgressInternal(TASK_ID_SEND_GIFT, 1)
        }
        showToast("${gift.emoji} Sent ${gift.name} ×$qty to $recipientName!")
    }

    fun openProfileCard(user: UserProfile, seatNumber: Int? = null) {
        selectedProfileCountJobs.forEach { it.cancel() }
        selectedProfileCountJobs.clear()
        val resolvedSeat = seatNumber ?: _uiState.value.seats.firstOrNull { it.occupant?.id == user.id }?.seatNumber
        val initFollowers = if (user.id == currentUid) _uiState.value.myFollowersCount else user.followersCount
        val initFollowing = if (user.id == currentUid) _uiState.value.myFollowingCount else user.followingCount
        _uiState.update {
            it.copy(
                selectedProfileUser = user,
                selectedProfileSeatNumber = resolvedSeat,
                selectedProfileFollowersCount = initFollowers,
                selectedProfileFollowingCount = initFollowing
            )
        }
        if (user.id.isNotBlank() && !user.id.startsWith("stage_")) {
            selectedProfileCountJobs += viewModelScope.launch(Dispatchers.IO) {
                socialPresenceRepo.observeFollowersCount(user.id).collect { count ->
                    _uiState.update { state ->
                        if (state.selectedProfileUser?.id == user.id) {
                            state.copy(selectedProfileFollowersCount = count)
                        } else state
                    }
                }
            }
            selectedProfileCountJobs += viewModelScope.launch(Dispatchers.IO) {
                socialPresenceRepo.observeFollowingCount(user.id).collect { count ->
                    _uiState.update { state ->
                        if (state.selectedProfileUser?.id == user.id) {
                            state.copy(selectedProfileFollowingCount = count)
                        } else state
                    }
                }
            }
        }
    }

    fun closeProfileCard() {
        selectedProfileCountJobs.forEach { it.cancel() }
        selectedProfileCountJobs.clear()
        _uiState.update { it.copy(selectedProfileUser = null, selectedProfileSeatNumber = null) }
    }

    fun updateOwnProfile(
        nickname: String,
        bio: String,
        country: String,
        genderAge: String,
        paletteIndex: Int
    ) {
        val palette = VoiceClubFirestoreRepository.AVATAR_PALETTES.getOrElse(paletteIndex) {
            VoiceClubFirestoreRepository.AVATAR_PALETTES.first()
        }
        viewModelScope.launch {
            val res = repository.updateMyProfile(
                nickname = nickname,
                bio = bio,
                country = country,
                genderAge = genderAge,
                avatarStartHex = palette.first,
                avatarEndHex = palette.second,
                numericId = _uiState.value.currentUserRecord.numericId
            )
            if (res.isSuccess) {
                val updatedRecord = _uiState.value.currentUserRecord.copy(
                    nickname = com.example.ui.components.clampUnicodeCodePoints(nickname.trim(), 40).ifBlank { "Voice Member" },
                    initials = VoiceClubFirestoreRepository.deriveInitials(nickname),
                    bio = bio.trim().take(120),
                    country = country.trim().take(24).ifBlank { "India" },
                    genderAge = genderAge.trim().take(16),
                    avatarStartHex = palette.first,
                    avatarEndHex = palette.second
                )
                applyProfileToState(updatedRecord)
                // Propagate updated display profile to active presence & seat
                activeRoomPresenceRoomId?.let { roomId ->
                    val peerId = audioEngine.peerClient.localPeerId.value.ifBlank { _uiState.value.activePeerIdLabel }
                    repository.upsertRoomPresence(roomId, updatedRecord, peerId = peerId)
                    val mySeat = _uiState.value.userSeatNumber
                    if (mySeat > 0) {
                        repository.claimSeat(
                            roomId = roomId,
                            seatNumber = mySeat,
                            profile = updatedRecord,
                            peerId = peerId,
                            muted = _uiState.value.isUserMuted
                        )
                    }
                }
                showToast("Profile saved & synced live!")
            } else {
                showToast("Could not save profile")
            }
        }
    }

    fun toggleFollowUser(userId: String) {
        if (userId == currentUid || userId.isBlank()) return
        val resolved = resolveUserProfileByUid(userId, "Player")
        toggleFollowProfile(resolved)
    }

    fun toggleFollowProfile(target: UserProfile) {
        if (target.id == currentUid || target.id.isBlank()) return
        val currentlyFollowed = target.id in _uiState.value.followedUserIds
        val myRecord = _uiState.value.currentUserRecord
        // Optimistic UI update
        _uiState.update { state ->
            val updatedIds = if (currentlyFollowed) {
                state.followedUserIds - target.id
            } else {
                state.followedUserIds + target.id
            }
            state.copy(followedUserIds = updatedIds)
        }
        persistLocalPrefs()
        viewModelScope.launch(Dispatchers.IO) {
            val res = if (currentlyFollowed) {
                socialPresenceRepo.unfollowUser(target.id)
            } else {
                socialPresenceRepo.followUser(myRecord, target)
            }
            res.onSuccess {
                if (!currentlyFollowed) {
                    recordDailyTaskProgressInternal(TASK_ID_FOLLOW_OR_DM, 1)
                }
                showToast(
                    if (currentlyFollowed) "Unfollowed ${target.name}"
                    else "Following ${target.name}!"
                )
            }.onFailure { err ->
                // Revert on failure
                _uiState.update { state ->
                    val reverted = if (currentlyFollowed) {
                        state.followedUserIds + target.id
                    } else {
                        state.followedUserIds - target.id
                    }
                    state.copy(followedUserIds = reverted)
                }
                showToast(err.message ?: "Could not update follow status")
            }
        }
    }

    fun openGiftForUser(user: UserProfile) {
        _uiState.update {
            it.copy(
                selectedProfileUser = null,
                selectedProfileSeatNumber = null,
                selectedRecipientId = user.id,
                isGiftTrayOpen = true,
                currentScreen = AppScreen.VOICE_ROOM
            )
        }
    }

    fun setRoomDetailsOpen(open: Boolean) {
        _uiState.update { it.copy(isRoomDetailsOpen = open) }
    }

    fun setStageTheme(theme: StageLightingTheme) {
        val roomId = _uiState.value.activeRoom.id
        _uiState.update { it.copy(stageTheme = theme) }
        viewModelScope.launch {
            repository.updateRoomMetadata(roomId = roomId, stageTheme = theme)
        }
        showToast("3D Stage Lighting: ${theme.displayName}")
    }

    fun canEditActiveRoomCover(): Boolean {
        val state = _uiState.value
        val active = state.activeRoom
        val liveOwner = liveRoomMetadataMap[active.id]?.ownerId.orEmpty()
        return state.isAdminUser ||
            state.userSeatNumber == 1 ||
            active.hostAuthUid == currentUid ||
            liveOwner == currentUid
    }

    fun updateOwnPhotoUrl(photoDataUrl: String) {
        if (_uiState.value.isUpdatingProfileDp) return
        val cleanPhoto = photoDataUrl.trim()
        val state = _uiState.value
        val prevRecord = state.currentUserRecord
        val optimisticRecord = prevRecord.copy(photoURL = cleanPhoto)
        _uiState.update { it.copy(isUpdatingProfileDp = true) }
        applyProfileToState(optimisticRecord)

        viewModelScope.launch(Dispatchers.IO) {
            val res = repository.updateMyPhotoUrl(
                photoURL = cleanPhoto,
                numericId = prevRecord.numericId,
                activeRoomId = if (state.isJoined) state.activeRoom.id else "",
                activeSeatNumber = state.userSeatNumber
            )
            _uiState.update { it.copy(isUpdatingProfileDp = false) }
            res.onSuccess {
                showToast(
                    if (cleanPhoto.isBlank()) "Profile DP reset to initials"
                    else "Profile DP updated live everywhere!"
                )
            }.onFailure { err ->
                applyProfileToState(prevRecord)
                showToast(err.message ?: "Could not save Profile DP")
            }
        }
    }

    fun updateActiveRoomAvatar(roomAvatarDataUrl: String) {
        if (!canEditActiveRoomCover()) {
            showToast("Only the Room Host or Admin can change the Room DP")
            return
        }
        if (_uiState.value.isUpdatingRoomDp) return
        val cleanAvatar = roomAvatarDataUrl.trim()
        val roomId = _uiState.value.activeRoom.id
        _uiState.update { state ->
            state.copy(
                isUpdatingRoomDp = true,
                activeRoom = state.activeRoom.copy(roomAvatar = cleanAvatar),
                rooms = state.rooms.map { r ->
                    if (r.id == roomId) r.copy(roomAvatar = cleanAvatar) else r
                }
            )
        }
        liveRoomMetadataMap[roomId]?.let { existing ->
            liveRoomMetadataMap[roomId] = existing.copy(roomAvatar = cleanAvatar)
        }

        viewModelScope.launch(Dispatchers.IO) {
            val res = repository.updateRoomMetadata(roomId = roomId, roomAvatar = cleanAvatar)
            _uiState.update { it.copy(isUpdatingRoomDp = false) }
            res.onSuccess {
                showToast(
                    if (cleanAvatar.isBlank()) "Room Cover DP reset to default"
                    else "Room Cover DP updated live!"
                )
            }.onFailure { err ->
                showToast(err.message ?: "Could not update Room Cover DP")
            }
        }
    }

    // Royal Boutique / Style Store Actions (VIP Avatar Mic Frames & Room Background Themes)
    private suspend fun syncEquippedFrameToActiveRoom(updatedRecord: LiveUserProfileRecord) {
        val state = _uiState.value
        val activeRoomId = state.activeRoom.id
        if (state.currentScreen == AppScreen.VOICE_ROOM && activeRoomId.isNotBlank()) {
            val peerId = audioEngine.peerClient.localPeerId.value
            repository.upsertRoomPresence(
                roomId = activeRoomId,
                profile = updatedRecord,
                peerId = peerId
            )
            if (state.userSeatNumber in 1..12) {
                repository.claimSeat(
                    roomId = activeRoomId,
                    seatNumber = state.userSeatNumber,
                    profile = updatedRecord,
                    peerId = peerId,
                    muted = state.isUserMuted
                )
            }
        }
    }

    fun purchaseVipFrame(frame: VipAvatarFrameSpec, isPermanent: Boolean) {
        val state = _uiState.value
        if (state.isBoutiqueBusy) return
        _uiState.update { it.copy(isBoutiqueBusy = true) }
        viewModelScope.launch(Dispatchers.IO) {
            val res = boutiqueRepo.purchaseFrame(
                frame = frame,
                isPermanent = isPermanent,
                currentInventory = state.myFrameInventory,
                currentDiamonds = state.diamonds
            )
            _uiState.update { it.copy(isBoutiqueBusy = false) }
            res.onSuccess { (newBalance, newInventory) ->
                val updatedRecord = _uiState.value.currentUserRecord.copy(
                    diamonds = newBalance,
                    equippedFrame = frame.id
                )
                applyProfileToState(updatedRecord)
                _uiState.update { s ->
                    s.copy(
                        diamonds = newBalance,
                        myFrameInventory = newInventory
                    )
                }
                syncEquippedFrameToActiveRoom(updatedRecord)
                val durationLabel = if (isPermanent) "Permanent" else "30 Days"
                showToast("✨ Unlocked & equipped ${frame.name} ($durationLabel)!")
            }.onFailure { err ->
                showToast(err.message ?: "Could not purchase frame")
            }
        }
    }

    fun equipVipFrame(frameId: String) {
        val state = _uiState.value
        if (state.isBoutiqueBusy) return
        if (frameId == SECONDARY_RESELLER_FRAME_ID && !state.isOfficialReseller) {
            showToast("Exclusive to verified Official Diamond Sellers.")
            return
        }
        if (frameId.isNotBlank() && !state.myFrameInventory.isOwnedAndActive(frameId)) {
            showToast("Purchase this frame first to equip it.")
            return
        }
        val prevRecord = state.currentUserRecord
        val optimisticRecord = prevRecord.copy(equippedFrame = frameId)
        _uiState.update { it.copy(isBoutiqueBusy = true) }
        applyProfileToState(optimisticRecord)
        viewModelScope.launch(Dispatchers.IO) {
            val res = boutiqueRepo.equipFrame(frameId)
            _uiState.update { it.copy(isBoutiqueBusy = false) }
            res.onSuccess {
                syncEquippedFrameToActiveRoom(optimisticRecord)
                showToast(
                    if (frameId.isBlank()) "Avatar frame removed"
                    else "Equipped new VIP Avatar Frame!"
                )
            }.onFailure { err ->
                applyProfileToState(prevRecord)
                showToast(err.message ?: "Could not equip frame")
            }
        }
    }

    fun purchaseRoomTheme(theme: RoomBackgroundThemeSpec, isPermanent: Boolean) {
        val state = _uiState.value
        if (state.isBoutiqueBusy) return
        _uiState.update { it.copy(isBoutiqueBusy = true) }
        viewModelScope.launch(Dispatchers.IO) {
            val res = boutiqueRepo.purchaseRoomTheme(
                theme = theme,
                isPermanent = isPermanent,
                currentInventory = state.myThemeInventory,
                currentDiamonds = state.diamonds
            )
            _uiState.update { it.copy(isBoutiqueBusy = false) }
            res.onSuccess { (newBalance, newInventory) ->
                val updatedRecord = _uiState.value.currentUserRecord.copy(diamonds = newBalance)
                applyProfileToState(updatedRecord)
                _uiState.update { s ->
                    s.copy(
                        diamonds = newBalance,
                        myThemeInventory = newInventory
                    )
                }
                val durationLabel = if (isPermanent) "Permanent" else "30 Days"
                showToast("🎨 Unlocked ${theme.name} ($durationLabel)!")
            }.onFailure { err ->
                showToast(err.message ?: "Could not purchase room theme")
            }
        }
    }

    fun applyRoomBackgroundTheme(themeId: String) {
        val state = _uiState.value
        if (!canEditActiveRoomCover()) {
            showToast("Only the Room Host or Admin can change the room background theme")
            return
        }
        val resolvedTheme = roomBackgroundThemeById(themeId)
        if (!resolvedTheme.isDefaultFree && !state.myThemeInventory.isOwnedAndActive(resolvedTheme.id)) {
            showToast("Unlock ${resolvedTheme.name} first to apply it")
            return
        }
        val roomId = state.activeRoom.id
        val prevThemeId = state.activeRoom.backgroundThemeId
        _uiState.update { s ->
            s.copy(
                activeRoom = s.activeRoom.copy(backgroundThemeId = resolvedTheme.id),
                rooms = s.rooms.map { r ->
                    if (r.id == roomId) r.copy(backgroundThemeId = resolvedTheme.id) else r
                }
            )
        }
        liveRoomMetadataMap[roomId]?.let { existing ->
            liveRoomMetadataMap[roomId] = existing.copy(backgroundThemeId = resolvedTheme.id)
        }
        viewModelScope.launch(Dispatchers.IO) {
            val res = boutiqueRepo.applyRoomBackgroundTheme(roomId, resolvedTheme.id)
            res.onSuccess {
                showToast("🏛️ Applied room theme: ${resolvedTheme.name}")
            }.onFailure { err ->
                _uiState.update { s ->
                    s.copy(
                        activeRoom = s.activeRoom.copy(backgroundThemeId = prevThemeId),
                        rooms = s.rooms.map { r ->
                            if (r.id == roomId) r.copy(backgroundThemeId = prevThemeId) else r
                        }
                    )
                }
                liveRoomMetadataMap[roomId]?.let { existing ->
                    liveRoomMetadataMap[roomId] = existing.copy(backgroundThemeId = prevThemeId)
                }
                showToast(err.message ?: "Could not apply room theme")
            }
        }
    }

    // 7-Day Daily Check-in Streak & Daily VIP Tasks Actions
    private fun attachDailyTasksObserver(dateKey: String) {
        dailyTasksObserverJob?.cancel()
        dailyTasksObserverJob = viewModelScope.launch(Dispatchers.IO) {
            dailyRewardsRepo.observeDailyTasks(currentUid, dateKey).collect { tasks ->
                _uiState.update { it.copy(dailyTasks = tasks) }
            }
        }
    }

    private fun recordDailyTaskProgressInternal(taskId: String, incrementBy: Int = 1) {
        val current = _uiState.value.dailyTasks
        viewModelScope.launch(Dispatchers.IO) {
            dailyRewardsRepo.recordTaskProgress(current, taskId, incrementBy).onSuccess { updated ->
                _uiState.update { it.copy(dailyTasks = updated) }
            }
        }
    }

    fun openDailyRewards() {
        val today = currentCalendarDateKey()
        if (today != lastDailyTaskDateKey) {
            lastDailyTaskDateKey = today
            attachDailyTasksObserver(today)
        }
        _uiState.update { it.copy(isDailyRewardsOpen = true) }
    }

    fun closeDailyRewards() {
        _uiState.update { it.copy(isDailyRewardsOpen = false) }
    }

    fun claimDailyCheckIn() {
        val state = _uiState.value
        if (state.isDailyRewardsBusy) return
        _uiState.update { it.copy(isDailyRewardsBusy = true) }
        viewModelScope.launch(Dispatchers.IO) {
            val res = dailyRewardsRepo.claimDailyCheckIn(
                currentState = state.dailyCheckIn,
                currentDiamonds = state.diamonds,
                svipLevel = state.mySvipLevel,
                currentFrameInventory = state.myFrameInventory,
                currentEquippedFrame = state.currentUser.equippedFrame
            )
            _uiState.update { it.copy(isDailyRewardsBusy = false) }
            res.onSuccess { result ->
                audioEngine.sfx.playGoldenCoinChime()
                val updatedRec = _uiState.value.currentUserRecord.copy(
                    diamonds = result.newDiamonds,
                    equippedFrame = result.autoEquippedFrameId ?: _uiState.value.currentUserRecord.equippedFrame
                )
                applyProfileToState(updatedRec)
                _uiState.update { s ->
                    s.copy(
                        diamonds = result.newDiamonds,
                        dailyCheckIn = result.updatedState,
                        myFrameInventory = result.updatedFrameInventory ?: s.myFrameInventory
                    )
                }
                if (result.autoEquippedFrameId != null) {
                    syncEquippedFrameToActiveRoom(updatedRec)
                }
                val bonusSuffix = if (state.mySvipLevel in 1..10) " (SVIP 2x Bonus!)" else ""
                val frameSuffix = if (result.claimedDay == 7) " + 3-Day Golden Laurel Ring!" else ""
                showToast("🎁 Day ${result.claimedDay} claimed: +${formatRewardDiamonds(result.creditedDiamonds)} 💎$bonusSuffix$frameSuffix")
            }.onFailure { err ->
                showToast(err.message ?: "Could not claim daily check-in reward")
            }
        }
    }

    fun claimDailyTask(spec: DailyTaskSpec) {
        val state = _uiState.value
        if (state.isDailyRewardsBusy) return
        _uiState.update { it.copy(isDailyRewardsBusy = true) }
        viewModelScope.launch(Dispatchers.IO) {
            val res = dailyRewardsRepo.claimDailyTaskReward(
                currentTasks = state.dailyTasks,
                spec = spec,
                currentDiamonds = state.diamonds,
                svipLevel = state.mySvipLevel
            )
            _uiState.update { it.copy(isDailyRewardsBusy = false) }
            res.onSuccess { result ->
                audioEngine.sfx.playGoldenCoinChime()
                val updatedRec = _uiState.value.currentUserRecord.copy(diamonds = result.newDiamonds)
                applyProfileToState(updatedRec)
                _uiState.update { s ->
                    s.copy(
                        diamonds = result.newDiamonds,
                        dailyTasks = result.updatedTasks
                    )
                }
                val bonusSuffix = if (state.mySvipLevel in 1..10) " (SVIP 2x!)" else ""
                showToast("✨ Task claimed: +${formatRewardDiamonds(result.creditedDiamonds)} 💎$bonusSuffix")
            }.onFailure { err ->
                showToast(err.message ?: "Could not claim task reward")
            }
        }
    }

    fun updateRoomTitle(newTitle: String) {
        val cleaned = newTitle.trim().take(60)
        if (cleaned.isEmpty()) return
        val roomId = _uiState.value.activeRoom.id
        viewModelScope.launch {
            val res = repository.updateRoomMetadata(roomId = roomId, title = cleaned)
            if (res.isSuccess) {
                showToast("Room title synced live")
            } else {
                showToast("Could not update room title")
            }
        }
    }

    fun toggleJoinedRoom() {
        val currentlyJoined = _uiState.value.isJoined
        val roomId = _uiState.value.activeRoom.id
        if (currentlyJoined) {
            viewModelScope.launch {
                cleanupPresenceAndSeatForExit()
                showToast("Left live room presence")
            }
        } else {
            _uiState.update { it.copy(isJoined = true) }
            startRoomPresenceHeartbeat(roomId)
            showToast("Joined live room presence!")
        }
    }

    fun setRechargeModalOpen(open: Boolean) {
        _uiState.update { it.copy(isRechargeModalOpen = open) }
    }

    fun setAdminPanelOpen(open: Boolean) {
        _uiState.update { it.copy(isAdminPanelOpen = open && isAdminAccount) }
    }

    fun submitRechargeOrder(pkg: RechargePackage, paymentRef: String, onSuccess: () -> Unit) {
        val state = _uiState.value
        _uiState.update { it.copy(isRechargeActionBusy = true) }
        viewModelScope.launch {
            val res = rechargeRepo.submitRechargeOrder(
                pkg = pkg,
                username = state.currentUser.name,
                paymentRefRaw = paymentRef,
                userNumericId = state.currentUser.numericId
            )
            _uiState.update { it.copy(isRechargeActionBusy = false) }
            res.onSuccess {
                audioEngine.sfx.playGiftSparkleArpeggio()
                showToast("Payment proof submitted! Pending admin verification.")
                onSuccess()
            }.onFailure { err ->
                showToast(err.message ?: "Could not submit payment proof.")
            }
        }
    }

    fun savePaymentConfig(
        universalUrl: String,
        pack100Url: String,
        pack250Url: String,
        pack500Url: String,
        pack1000Url: String,
        pack5000Url: String,
        pack10000Url: String
    ) {
        _uiState.update { it.copy(isRechargeActionBusy = true) }
        viewModelScope.launch {
            val res = rechargeRepo.savePaymentConfig(
                universalUrl = universalUrl,
                pack100Url = pack100Url,
                pack250Url = pack250Url,
                pack500Url = pack500Url,
                pack1000Url = pack1000Url,
                pack5000Url = pack5000Url,
                pack10000Url = pack10000Url
            )
            _uiState.update { it.copy(isRechargeActionBusy = false) }
            res.onSuccess {
                showToast("Payment links saved successfully!")
            }.onFailure { err ->
                showToast(err.message ?: "Could not save payment links.")
            }
        }
    }

    fun saveUpiConfig(upiId: String, merchantName: String) {
        _uiState.update { it.copy(isRechargeActionBusy = true) }
        viewModelScope.launch {
            val res = rechargeRepo.saveUpiConfig(
                upiId = upiId,
                merchantName = merchantName
            )
            _uiState.update { it.copy(isRechargeActionBusy = false) }
            res.onSuccess {
                showToast("Merchant UPI settings updated live!")
            }.onFailure { err ->
                showToast(err.message ?: "Could not save Merchant UPI settings.")
            }
        }
    }

    fun approveRechargeOrder(orderId: String) {
        _uiState.update { it.copy(isRechargeActionBusy = true) }
        viewModelScope.launch {
            val res = rechargeRepo.approveRechargeOrder(orderId)
            _uiState.update { it.copy(isRechargeActionBusy = false) }
            res.onSuccess { diamonds ->
                val fmt = java.text.NumberFormat.getIntegerInstance(java.util.Locale.US).format(diamonds)
                showToast("Order approved! +$fmt Diamonds credited.")
            }.onFailure { err ->
                showToast(err.message ?: "Could not approve order.")
            }
        }
    }

    fun rejectRechargeOrder(orderId: String) {
        _uiState.update { it.copy(isRechargeActionBusy = true) }
        viewModelScope.launch {
            val res = rechargeRepo.rejectRechargeOrder(orderId)
            _uiState.update { it.copy(isRechargeActionBusy = false) }
            res.onSuccess {
                showToast("Order marked as rejected.")
            }.onFailure { err ->
                showToast(err.message ?: "Could not reject order.")
            }
        }
    }

    fun directSellerTopUp(targetUid: String, coinAmount: Int, onSuccess: () -> Unit) {
        _uiState.update { it.copy(isRechargeActionBusy = true) }
        viewModelScope.launch {
            val res = rechargeRepo.directSellerTopUp(targetUid, coinAmount)
            _uiState.update { it.copy(isRechargeActionBusy = false) }
            res.onSuccess { newBal ->
                val fmt = java.text.NumberFormat.getIntegerInstance(java.util.Locale.US).format(coinAmount)
                val balFmt = java.text.NumberFormat.getIntegerInstance(java.util.Locale.US).format(newBal)
                showToast("Credited +$fmt Diamonds (new balance: $balFmt)")
                onSuccess()
            }.onFailure { err ->
                showToast(err.message ?: "Could not credit diamonds.")
            }
        }
    }

    // --- SVIP 1-10 MEMBERSHIP STORE & ADMIN APPROVAL ---

    fun setSvipStoreOpen(open: Boolean) {
        _uiState.update { it.copy(isSvipStoreOpen = open) }
    }

    fun submitSvipOrder(tier: SvipTierSpec, paymentRef: String, onSuccess: () -> Unit) {
        val state = _uiState.value
        _uiState.update { it.copy(isSvipActionBusy = true) }
        viewModelScope.launch {
            val res = svipRepo.submitSvipOrder(
                tier = tier,
                username = state.currentUser.name,
                paymentRefRaw = paymentRef,
                userNumericId = state.currentUser.numericId
            )
            _uiState.update { it.copy(isSvipActionBusy = false) }
            res.onSuccess {
                audioEngine.sfx.playSvipFanfare()
                showToast("SVIP ${tier.level} payment submitted! Pending admin verification.")
                onSuccess()
            }.onFailure { err ->
                showToast(err.message ?: "Could not submit SVIP payment proof.")
            }
        }
    }

    fun approveSvipOrder(orderId: String) {
        _uiState.update { it.copy(isSvipActionBusy = true) }
        viewModelScope.launch {
            val res = svipRepo.approveSvipOrder(orderId)
            _uiState.update { it.copy(isSvipActionBusy = false) }
            res.onSuccess { level ->
                showToast("SVIP $level order approved & activated!")
            }.onFailure { err ->
                showToast(err.message ?: "Could not approve SVIP order.")
            }
        }
    }

    fun rejectSvipOrder(orderId: String) {
        _uiState.update { it.copy(isSvipActionBusy = true) }
        viewModelScope.launch {
            val res = svipRepo.rejectSvipOrder(orderId)
            _uiState.update { it.copy(isSvipActionBusy = false) }
            res.onSuccess {
                showToast("SVIP order marked as rejected.")
            }.onFailure { err ->
                showToast(err.message ?: "Could not reject SVIP order.")
            }
        }
    }

    fun directAdminGrantSvip(targetIdentifier: String, svipLevel: Int, onSuccess: () -> Unit) {
        _uiState.update { it.copy(isSvipActionBusy = true) }
        viewModelScope.launch {
            val res = svipRepo.directAdminGrantSvip(targetIdentifier, svipLevel)
            _uiState.update { it.copy(isSvipActionBusy = false) }
            res.onSuccess { level ->
                val label = if (level == 0) "revoked (0)" else "SVIP $level"
                showToast("Updated player status to $label!")
                onSuccess()
            }.onFailure { err ->
                showToast(err.message ?: "Could not grant SVIP level.")
            }
        }
    }

    fun directAdminAssignNobility(targetIdentifier: String, rankIndex: Int, onSuccess: () -> Unit) {
        _uiState.update { it.copy(isNobilityActionBusy = true) }
        viewModelScope.launch {
            val res = nobilityRepo.directAdminAssignNobility(targetIdentifier, rankIndex)
            _uiState.update { it.copy(isNobilityActionBusy = false) }
            res.onSuccess { (targetName, assignedRank) ->
                val label = nobilityRankNameForIndex(assignedRank)
                showToast("👑 Updated $targetName's Nobility rank to $label!")
                onSuccess()
            }.onFailure { err ->
                showToast(err.message ?: "Could not update Nobility rank.")
            }
        }
    }

    private fun enqueueGlobalAnnouncement(announcement: GlobalAnnouncementRecord) {
        globalAnnouncementQueue.addLast(announcement)
        if (globalAnnouncementJob?.isActive == true) return
        globalAnnouncementJob = viewModelScope.launch {
            while (globalAnnouncementQueue.isNotEmpty()) {
                val next = globalAnnouncementQueue.removeFirst()
                _uiState.update { it.copy(activeGlobalAnnouncement = next) }
                delay(6500L)
                _uiState.update { it.copy(activeGlobalAnnouncement = null) }
                delay(350L)
            }
        }
    }

    // --- ROOM & GLOBAL TOP GIFTERS LEADERBOARD (DAILY & WEEKLY) ---

    fun openLeaderboard(
        scope: LeaderboardScope,
        timeframe: LeaderboardTimeframe = LeaderboardTimeframe.DAILY
    ) {
        _uiState.update {
            it.copy(
                isLeaderboardOpen = true,
                leaderboardScope = scope,
                leaderboardTimeframe = timeframe
            )
        }
    }

    fun closeLeaderboard() {
        _uiState.update { it.copy(isLeaderboardOpen = false) }
    }

    fun setLeaderboardScope(scope: LeaderboardScope) {
        _uiState.update { it.copy(leaderboardScope = scope) }
    }

    fun setLeaderboardTimeframe(timeframe: LeaderboardTimeframe) {
        _uiState.update { it.copy(leaderboardTimeframe = timeframe) }
    }

    // --- 1-ON-1 PRIVATE MESSAGING (DM) WITH MESSAGE REQUEST -> ACCEPT / DECLINE / BLOCK ---

    fun setInboxOpen(open: Boolean, initialTab: Int? = null) {
        _uiState.update { s ->
            s.copy(
                isInboxOpen = open,
                inboxTab = initialTab ?: s.inboxTab
            )
        }
    }

    fun setInboxTab(tab: Int) {
        _uiState.update { it.copy(inboxTab = tab.coerceIn(0, 1)) }
    }

    fun openPrivateChat(peer: UserProfile, initialDraft: String = "") {
        if (peer.id.isBlank() || peer.id == currentUid) {
            showToast("Cannot open a private chat with yourself.")
            return
        }
        dmJobs.forEach { it.cancel() }
        dmJobs.clear()

        val chatId = computePrivateChatId(currentUid, peer.id)
        val cachedThread = _uiState.value.privateChats.firstOrNull { it.chatId == chatId }
        _uiState.update {
            it.copy(
                selectedProfileUser = null,
                isRoomDetailsOpen = false,
                isRechargeModalOpen = false,
                activeDmPeer = peer,
                activeDmChatId = chatId,
                activeDmThread = cachedThread,
                activeDmMessages = emptyList(),
                activeDmInitialDraft = initialDraft
            )
        }

        dmJobs += viewModelScope.launch(Dispatchers.IO) {
            privateChatRepo.observeThread(chatId).collect { thread ->
                _uiState.update { s ->
                    if (s.activeDmChatId == chatId) {
                        val upgradedPeer = thread?.peerProfileFor(currentUid) ?: s.activeDmPeer
                        s.copy(activeDmThread = thread, activeDmPeer = upgradedPeer)
                    } else s
                }
            }
        }
        dmJobs += viewModelScope.launch(Dispatchers.IO) {
            privateChatRepo.observeMessages(chatId).collect { msgs ->
                _uiState.update { s ->
                    if (s.activeDmChatId == chatId) s.copy(activeDmMessages = msgs) else s
                }
            }
        }
    }

    fun closePrivateChat() {
        dmJobs.forEach { it.cancel() }
        dmJobs.clear()
        _uiState.update {
            it.copy(
                activeDmPeer = null,
                activeDmChatId = null,
                activeDmThread = null,
                activeDmMessages = emptyList(),
                activeDmInitialDraft = ""
            )
        }
    }

    fun sendPrivateChatMessage(text: String) {
        val state = _uiState.value
        val peer = state.activeDmPeer ?: return
        val chatId = state.activeDmChatId ?: return
        val clean = text.trim()
        if (clean.isEmpty()) return

        val thread = state.activeDmThread
        val iBlockedThem = state.blockedUsers.any { it.blockedUid == peer.id }
        if (iBlockedThem || thread?.status == DM_STATUS_BLOCKED) {
            showToast("This conversation is blocked.")
            return
        }
        if (thread?.status == DM_STATUS_DECLINED) {
            showToast("This message request was declined.")
            return
        }
        if (thread?.status == DM_STATUS_PENDING) {
            showToast(
                if (thread.requestedBy == currentUid) {
                    "Message Request sent. Waiting for ${peer.name} to accept..."
                } else {
                    "Tap Accept first to reply and unlock chat."
                }
            )
            return
        }

        _uiState.update { it.copy(isDmBusy = true) }
        viewModelScope.launch {
            if (thread == null) {
                val res = privateChatRepo.sendFirstMessageRequest(
                    sender = state.currentUserRecord,
                    recipient = peer,
                    messageText = clean
                )
                _uiState.update { it.copy(isDmBusy = false) }
                res.onSuccess {
                    recordDailyTaskProgressInternal(TASK_ID_FOLLOW_OR_DM, 1)
                    showToast("Message Request sent to ${peer.name}!")
                }.onFailure { err ->
                    val msg = err.message.orEmpty()
                    if (msg.contains("PERMISSION_DENIED", ignoreCase = true)) {
                        showToast("Cannot send request — recipient may have blocked messages.")
                    } else {
                        showToast("Could not send Message Request.")
                    }
                }
            } else {
                val res = privateChatRepo.sendAcceptedMessage(
                    chatId = chatId,
                    sender = state.currentUserRecord,
                    text = clean
                )
                _uiState.update { it.copy(isDmBusy = false) }
                res.onFailure {
                    showToast("Could not send message.")
                }
            }
        }
    }

    fun sendRoomInviteInDm() {
        val state = _uiState.value
        val chatId = state.activeDmChatId ?: return
        val thread = state.activeDmThread ?: return
        if (thread.status != DM_STATUS_ACCEPTED) {
            showToast("Room Invites unlock after your Message Request is accepted.")
            return
        }
        val room = state.activeRoom
        val roomId = room.displayRoomId
        val roomTitle = room.title.ifBlank { "Voice Club Room" }
        _uiState.update { it.copy(isDmBusy = true) }
        viewModelScope.launch {
            val res = privateChatRepo.sendAcceptedMessage(
                chatId = chatId,
                sender = state.currentUserRecord,
                text = "Join me live in $roomTitle (ID: $roomId)!",
                messageType = DM_MSG_TYPE_ROOM_INVITE,
                inviteRoomId = roomId,
                inviteRoomTitle = roomTitle
            )
            _uiState.update { it.copy(isDmBusy = false) }
            res.onSuccess {
                showToast("Sent Room Invite: $roomTitle!")
            }.onFailure {
                showToast("Could not send Room Invite.")
            }
        }
    }

    fun acceptDmRequest(chatId: String) {
        _uiState.update { it.copy(isDmBusy = true) }
        viewModelScope.launch {
            val res = privateChatRepo.acceptRequest(chatId)
            _uiState.update { it.copy(isDmBusy = false) }
            res.onSuccess {
                showToast("Request accepted — you can now chat freely.")
            }.onFailure {
                showToast("Could not accept request.")
            }
        }
    }

    fun declineDmRequest(chatId: String) {
        _uiState.update { it.copy(isDmBusy = true) }
        viewModelScope.launch {
            val res = privateChatRepo.declineRequest(chatId)
            _uiState.update { it.copy(isDmBusy = false) }
            res.onSuccess {
                showToast("Message Request declined.")
                if (_uiState.value.activeDmChatId == chatId) {
                    closePrivateChat()
                }
            }.onFailure {
                showToast("Could not decline request.")
            }
        }
    }

    fun blockDmUser(chatId: String?, targetUser: UserProfile) {
        _uiState.update { it.copy(isDmBusy = true) }
        viewModelScope.launch {
            val res = privateChatRepo.blockUser(chatId, targetUser)
            _uiState.update { it.copy(isDmBusy = false) }
            res.onSuccess {
                showToast("Blocked ${targetUser.name} permanently.")
                if (_uiState.value.activeDmPeer?.id == targetUser.id) {
                    closePrivateChat()
                }
            }.onFailure {
                showToast("Could not block user.")
            }
        }
    }

    // --- SYNCHRONIZED 25-SECOND GLOBAL FOOD-RING GAME ---

    fun openDeliciousGame() {
        openWheelGame(VoiceClubCatalog.deliciousGame)
    }

    fun openWheelGame(game: GameCardItem) {
        _uiState.update { it.copy(activeWheelGame = game) }
        // Refresh clock offset when opening game so countdown is accurate to the second
        viewModelScope.launch {
            val offset = repository.syncServerTimeOffset()
            _uiState.update { it.copy(serverTimeOffsetMs = offset, isClockSynced = true) }
        }
    }

    fun closeWheelGame() {
        activeRoundBetsJob?.cancel()
        activeRoundBetsJob = null
        observedBetRoundNumber = -1L
        _uiState.update { it.copy(activeWheelGame = null) }
    }

    fun observeFoodRingRoundBets(roundNumber: Long) {
        if (observedBetRoundNumber == roundNumber) return
        observedBetRoundNumber = roundNumber
        activeRoundBetsJob?.cancel()
        val roomId = _uiState.value.activeRoom.id
        activeRoundBetsJob = viewModelScope.launch {
            repository.observeRoundBets(roomId, roundNumber).collect { betDocs ->
                val totals = mutableMapOf<Int, Int>()
                betDocs.forEach { doc ->
                    doc.slotBets.forEach { (slot, amount) ->
                        totals[slot] = (totals[slot] ?: 0) + amount
                    }
                }
                val topDoc = betDocs.filter { it.payout > 0 }.maxByOrNull { it.payout }
                val winnerSummary = topDoc?.let {
                    RoundWinnerSummary(
                        userId = it.userId,
                        nickname = it.nickname,
                        avatar = AvatarVisual(
                            initials = it.initials,
                            gradientStart = Color(it.avatarStartHex),
                            gradientEnd = Color(it.avatarEndHex),
                            ringColor = Color(0xFFFFD54F)
                        ),
                        payout = it.payout
                    )
                }
                _uiState.update {
                    it.copy(
                        liveRoundSlotTotals = totals,
                        liveRoundTopWinner = winnerSummary ?: it.liveRoundTopWinner
                    )
                }
            }
        }
    }

    fun onWheelTick() {
        audioEngine.sfx.playWheelTick()
    }

    fun playLimitLockSound() {
        audioEngine.sfx.playLockClick(locked = true)
    }

    fun playChipTapSound() {
        audioEngine.sfx.playLockClick(locked = false)
    }

    private fun formatCompactDiamonds(value: Int): String {
        return when {
            value >= 1_000_000 -> {
                val m = value / 1_000_000f
                if (value % 1_000_000 == 0) "${value / 1_000_000}M"
                else String.format(java.util.Locale.US, "%.1fM", m).removeSuffix(".0M").let {
                    if (it.endsWith("M")) it else "${it}M"
                }
            }
            value >= 1_000 -> {
                val k = value / 1_000f
                if (value % 1_000 == 0) "${value / 1_000}K"
                else String.format(java.util.Locale.US, "%.1fK", k).removeSuffix(".0K").let {
                    if (it.endsWith("K")) it else "${it}K"
                }
            }
            else -> value.toString()
        }
    }

    fun tryDeductWheelBet(bet: Int, roundNumber: Long, updatedSlotBets: Map<Int, Int>): Boolean {
        if (bet <= 0) return false
        val totalAfter = updatedSlotBets.values.sumOf { it.coerceAtLeast(0).toLong() }
        if (totalAfter > 3_000_000L) {
            playLimitLockSound()
            showToast("Max total bet is 3M Diamonds per round")
            return false
        }
        val state = _uiState.value
        if (state.diamonds < bet) {
            _uiState.update { it.copy(isRechargeModalOpen = true) }
            showToast("Need ${formatCompactDiamonds(bet)} Diamonds — Recharge Store opened")
            return false
        }
        val nextDiamonds = state.diamonds - bet
        audioEngine.sfx.playLockClick(locked = false)
        _uiState.update { it.copy(diamonds = nextDiamonds) }
        viewModelScope.launch {
            repository.updateMyWallet(nextDiamonds, state.knightXp, state.todaysPrize)
            repository.upsertMyRoundBet(
                roomId = state.activeRoom.id,
                roundNumber = roundNumber,
                profile = state.currentUserRecord,
                slotBets = updatedSlotBets,
                payout = 0
            )
        }
        recordDailyTaskProgressInternal(TASK_ID_PLAY_DELICIOUS, 1)
        return true
    }

    fun refundWheelBets(refundAmount: Int, roundNumber: Long) {
        if (refundAmount <= 0) return
        val state = _uiState.value
        val nextDiamonds = (state.diamonds.toLong() + refundAmount.toLong()).coerceAtMost(1_000_000_000L).toInt()
        audioEngine.sfx.playLockClick(locked = false)
        _uiState.update { it.copy(diamonds = nextDiamonds) }
        viewModelScope.launch {
            repository.updateMyWallet(nextDiamonds, state.knightXp, state.todaysPrize)
            repository.upsertMyRoundBet(
                roomId = state.activeRoom.id,
                roundNumber = roundNumber,
                profile = state.currentUserRecord,
                slotBets = emptyMap(),
                payout = 0
            )
        }
        showToast("Cleared bets • Refunded ${formatCompactDiamonds(refundAmount)} Diamonds")
    }

    suspend fun resolveGlobalRoundWinner(roundNumber: Long): Int {
        val roomId = _uiState.value.activeRoom.id
        val settled = repository.settleOrFetchGameRound(roomId, roundNumber).getOrNull()
        return settled?.winningSlot ?: VoiceClubFirestoreRepository.computeDeterministicWinningSlot(roomId, roundNumber)
    }

    fun onGlobalFoodRingRoundSettled(
        roundNumber: Long,
        winningSlotIndex: Int,
        slotLabel: String,
        mySlotBets: Map<Int, Int>,
        payout: Int
    ) {
        if (payout > 0) {
            audioEngine.sfx.playWheelWinChime()
        } else {
            audioEngine.sfx.playSeatHopChime()
        }
        val state = _uiState.value
        val nextDiamonds = (state.diamonds.toLong() + payout.toLong()).coerceAtMost(1_000_000_000L).toInt()
        val nextTodaysPrize = (state.todaysPrize.toLong() + payout.toLong()).coerceAtMost(1_000_000_000L).toInt()
        val formattedPayout = formatCompactDiamonds(payout)
        _uiState.update { s ->
            val updatedTopWinner = if (payout > 0 && (s.liveRoundTopWinner == null || payout >= s.liveRoundTopWinner.payout)) {
                RoundWinnerSummary(
                    userId = currentUid,
                    nickname = s.currentUser.name,
                    avatar = s.currentUser.avatar,
                    payout = payout
                )
            } else {
                s.liveRoundTopWinner
            }
            s.copy(
                diamonds = nextDiamonds,
                todaysPrize = nextTodaysPrize,
                liveRoundTopWinner = updatedTopWinner
            )
        }
        viewModelScope.launch {
            if (payout > 0) {
                repository.updateMyWallet(nextDiamonds, state.knightXp, nextTodaysPrize)
                if (payout >= 1_000_000) {
                    nobilityRepo.broadcastMegaWin(
                        senderUid = currentUid,
                        username = state.currentUser.name,
                        numericId = state.currentUser.numericId,
                        formattedAmount = formattedPayout,
                        rankIndex = state.currentUser.nobilityRank
                    )
                }
            }
            if (mySlotBets.values.any { it > 0 }) {
                repository.upsertMyRoundBet(
                    roomId = state.activeRoom.id,
                    roundNumber = roundNumber,
                    profile = state.currentUserRecord,
                    slotBets = mySlotBets,
                    payout = payout
                )
            }
        }
        if (payout > 0) {
            showToast("🎉 $slotLabel won! +$formattedPayout 💎")
        }
    }

    // ==================== Official Diamond Reseller & 7-Digit ID Transfers ====================

    fun setTransferModalOpen(open: Boolean) {
        if (open && !_uiState.value.isOfficialReseller && !isAdminAccount) {
            showToast("Only Official Sellers and Admin can transfer Diamonds.")
            return
        }
        _uiState.update {
            it.copy(
                isTransferModalOpen = open,
                isRechargeModalOpen = if (open) false else it.isRechargeModalOpen,
                transferLookupError = if (!open) null else it.transferLookupError,
                lastTransferReceipt = if (!open) null else it.lastTransferReceipt,
                lastLedgerReceipt = if (!open) null else it.lastLedgerReceipt
            )
        }
    }

    fun clearTransferRecipient() {
        _uiState.update { it.copy(transferLookupPreview = null, transferLookupError = null) }
    }

    fun clearTransferReceipt() {
        _uiState.update { it.copy(lastTransferReceipt = null, lastLedgerReceipt = null) }
    }

    fun lookupTransferRecipient(rawNumericId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isTransferLookingUp = true, transferLookupError = null, transferLookupPreview = null) }
            val result = resellerRepo.lookupUserByNumericId(rawNumericId)
            result.onSuccess { preview ->
                _uiState.update { it.copy(isTransferLookingUp = false, transferLookupPreview = preview, transferLookupError = null) }
            }.onFailure { err ->
                _uiState.update { it.copy(isTransferLookingUp = false, transferLookupError = err.message ?: "User not found.") }
            }
        }
    }

    fun executeCustomerRecharge(
        recipient: ResellerLookupPreview,
        amount: Int,
        note: String,
        isAdminMint: Boolean
    ) {
        val state = _uiState.value
        if (!state.isOfficialReseller && !isAdminAccount) {
            showToast("Only Official Sellers can recharge customers.")
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isTransferringDiamonds = true) }
            val result = resellerRepo.rechargeCustomerFromStock(
                senderProfile = state.currentUserRecord,
                recipient = recipient,
                amount = amount,
                noteRaw = note,
                isAdminMint = isAdminMint && isAdminAccount
            )
            result.onSuccess { receipt ->
                audioEngine.sfx.playGoldenCoinChime()
                _uiState.update {
                    it.copy(
                        isTransferringDiamonds = false,
                        lastLedgerReceipt = receipt,
                        resellerStock = receipt.senderNewStock,
                        totalCustomerRecharges = if (!receipt.isAdminMint) it.totalCustomerRecharges + 1 else it.totalCustomerRecharges
                    )
                }
                showToast("Recharged ${receipt.amount} Diamonds to ${receipt.toName}!")
            }.onFailure { err ->
                _uiState.update { it.copy(isTransferringDiamonds = false) }
                showToast(err.message ?: "Customer recharge failed.")
            }
        }
    }

    fun adminAdjustResellerStock(
        target: ResellerLookupPreview,
        amount: Int,
        isDeduct: Boolean,
        note: String
    ) {
        if (!isAdminAccount) return
        val state = _uiState.value
        viewModelScope.launch {
            _uiState.update { it.copy(isResellerAdminBusy = true) }
            val result = resellerRepo.adminAdjustResellerStock(
                adminProfile = state.currentUserRecord,
                target = target,
                amount = amount,
                isDeduct = isDeduct,
                noteRaw = note
            )
            result.onSuccess { receipt ->
                audioEngine.sfx.playGoldenCoinChime()
                _uiState.update { s ->
                    val oldStats = s.adminResellerStatsMap[target.uid] ?: ResellerStockStats()
                    val updatedMap = s.adminResellerStatsMap + (target.uid to oldStats.copy(resellerStock = receipt.targetNewStock))
                    s.copy(
                        isResellerAdminBusy = false,
                        adminResellerStatsMap = updatedMap
                    )
                }
                showToast(
                    if (isDeduct) "Deducted ${receipt.amount} stock from ${target.nickname}"
                    else "Loaded ${receipt.amount} stock to ${target.nickname}"
                )
            }.onFailure { err ->
                _uiState.update { it.copy(isResellerAdminBusy = false) }
                showToast(err.message ?: "Failed to adjust reseller stock.")
            }
        }
    }

    fun executeDiamondTransfer(
        recipient: ResellerLookupPreview,
        amount: Int,
        note: String,
        isAdminMint: Boolean
    ) {
        executeCustomerRecharge(recipient, amount, note, isAdminMint)
    }

    fun adminLookupResellerCandidate(rawNumericId: String) {
        if (!isAdminAccount) return
        viewModelScope.launch {
            _uiState.update { it.copy(isResellerAdminBusy = true, adminResellerLookupError = null, adminResellerLookupPreview = null) }
            val result = resellerRepo.lookupUserByNumericId(rawNumericId)
            result.onSuccess { preview ->
                _uiState.update { it.copy(isResellerAdminBusy = false, adminResellerLookupPreview = preview) }
            }.onFailure { err ->
                _uiState.update { it.copy(isResellerAdminBusy = false, adminResellerLookupError = err.message ?: "User not found.") }
            }
        }
    }

    fun adminToggleOfficialReseller(
        target: ResellerLookupPreview,
        grant: Boolean,
        title: String
    ) {
        if (!isAdminAccount) return
        viewModelScope.launch {
            _uiState.update { it.copy(isResellerAdminBusy = true) }
            val result = resellerRepo.setOfficialResellerStatus(target, grant, title)
            result.onSuccess { name ->
                val updated = target.copy(
                    isOfficialReseller = grant,
                    resellerTitle = if (grant) title.trim().ifBlank { DEFAULT_RESELLER_TITLE } else ""
                )
                _uiState.update {
                    it.copy(
                        isResellerAdminBusy = false,
                        adminResellerLookupPreview = updated
                    )
                }
                showToast(if (grant) "Granted Official Seller to $name" else "Revoked Official Seller from $name")
            }.onFailure { err ->
                _uiState.update { it.copy(isResellerAdminBusy = false) }
                showToast(err.message ?: "Failed to update reseller status.")
            }
        }
    }

    fun adminRevokeOfficialReseller(seller: OfficialResellerRecord) {
        if (!isAdminAccount || seller.isSuperAdmin) return
        val preview = ResellerLookupPreview(
            uid = seller.userId,
            numericId = seller.numericId,
            nickname = seller.nickname,
            initials = seller.initials,
            avatarStartHex = seller.avatarStartHex,
            avatarEndHex = seller.avatarEndHex,
            photoURL = seller.photoURL,
            svipLevel = seller.svipLevel,
            nobilityRank = seller.nobilityRank,
            isOfficialReseller = true,
            resellerTitle = seller.resellerTitle
        )
        adminToggleOfficialReseller(preview, grant = false, title = "")
    }

    // --- ROYAL FAMILY / CLUB (GUILD) ACTIONS ---

    private fun attachMyFamilyObservers(familyId: String) {
        myFamilyJobs.forEach { it.cancel() }
        myFamilyJobs.clear()
        activeMyFamilyIdObserved = familyId
        if (familyId.isBlank()) {
            _uiState.update {
                it.copy(
                    myFamily = null,
                    myFamilyMembers = emptyList(),
                    myFamilyRequests = emptyList(),
                    myFamilyMessages = emptyList()
                )
            }
            return
        }
        myFamilyJobs += viewModelScope.launch(Dispatchers.IO) {
            familyRepo.observeFamily(familyId).collect { fam ->
                _uiState.update { it.copy(myFamily = fam) }
            }
        }
        myFamilyJobs += viewModelScope.launch(Dispatchers.IO) {
            familyRepo.observeFamilyMembers(familyId).collect { members ->
                _uiState.update { it.copy(myFamilyMembers = members) }
            }
        }
        myFamilyJobs += viewModelScope.launch(Dispatchers.IO) {
            familyRepo.observeFamilyRequests(familyId).collect { reqs ->
                _uiState.update { it.copy(myFamilyRequests = reqs) }
            }
        }
        myFamilyJobs += viewModelScope.launch(Dispatchers.IO) {
            familyRepo.observeFamilyMessages(familyId).collect { msgs ->
                _uiState.update { it.copy(myFamilyMessages = msgs) }
            }
        }
    }

    private suspend fun applyFamilyIdentityUpdate(familyId: String, familyTag: String, familyCrest: String) {
        val updatedRec = _uiState.value.currentUserRecord.copy(
            familyId = familyId,
            familyTag = familyTag,
            familyCrest = familyCrest
        )
        applyProfileToState(updatedRec)
        syncEquippedFrameToActiveRoom(updatedRec)
    }

    fun openFamiliesHub() {
        _uiState.update { it.copy(isFamiliesHubOpen = true) }
        val myFamId = _uiState.value.currentUserRecord.familyId
        viewModelScope.launch(Dispatchers.IO) {
            if (myFamId.isNotBlank()) {
                val verified = familyRepo.syncMyFamilyMembership(myFamId, currentUid)
                if (verified == null) {
                    familyRepo.clearMyFamilyFields()
                    applyFamilyIdentityUpdate("", "", "")
                }
            } else {
                // Detect if an admin approved our join request for any top family
                for (fam in _uiState.value.topFamilies.take(15)) {
                    val found = familyRepo.syncMyFamilyMembership(fam.familyId, currentUid)
                    if (found != null) {
                        familyRepo.applyApprovedFamilyToMe(found)
                        applyFamilyIdentityUpdate(found.familyId, found.tag, found.crest)
                        showToast("Welcome to ${found.name} [${found.tag}]!")
                        break
                    }
                }
            }
        }
    }

    fun closeFamiliesHub() {
        _uiState.update { it.copy(isFamiliesHubOpen = false) }
    }

    fun createRoyalFamily(
        name: String,
        tag: String,
        crest: FamilyCrest,
        motto: String,
        joinMode: FamilyJoinMode
    ) {
        val state = _uiState.value
        if (state.isFamilyBusy) return
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(isFamilyBusy = true) }
            val result = familyRepo.createFamily(
                profile = state.currentUserRecord,
                nameRaw = name,
                tagRaw = tag,
                crest = crest,
                mottoRaw = motto,
                joinMode = joinMode,
                currentDiamonds = state.diamonds
            )
            _uiState.update { it.copy(isFamilyBusy = false) }
            result.onSuccess { (fam, newBalance) ->
                val updatedRec = _uiState.value.currentUserRecord.copy(
                    diamonds = newBalance,
                    familyId = fam.familyId,
                    familyTag = fam.tag,
                    familyCrest = fam.crest
                )
                applyProfileToState(updatedRec)
                syncEquippedFrameToActiveRoom(updatedRec)
                showToast("Royal Family ${fam.name} [${fam.tag}] founded!")
            }.onFailure { err ->
                showToast(err.message ?: "Could not create Royal Family.")
            }
        }
    }

    fun joinOrRequestFamily(family: RoyalFamilyRecord) {
        val state = _uiState.value
        if (state.isFamilyBusy) return
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(isFamilyBusy = true) }
            if (family.joinModeEnum == FamilyJoinMode.OPEN) {
                val res = familyRepo.joinFamilyOpen(family, state.currentUserRecord)
                _uiState.update { it.copy(isFamilyBusy = false) }
                res.onSuccess {
                    applyFamilyIdentityUpdate(family.familyId, family.tag, family.crest)
                    showToast("Joined ${family.name} [${family.tag}]!")
                }.onFailure { err ->
                    showToast(err.message ?: "Failed to join family.")
                }
            } else {
                val res = familyRepo.requestJoinFamily(family.familyId, state.currentUserRecord)
                _uiState.update { it.copy(isFamilyBusy = false) }
                res.onSuccess {
                    showToast("Join request sent to ${family.name} [${family.tag}]!")
                }.onFailure { err ->
                    showToast(err.message ?: "Failed to send join request.")
                }
            }
        }
    }

    fun approveFamilyRequest(request: FamilyJoinRequestRecord) {
        val fam = _uiState.value.myFamily ?: return
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(isFamilyBusy = true) }
            val res = familyRepo.approveJoinRequest(fam, request)
            _uiState.update { it.copy(isFamilyBusy = false) }
            res.onSuccess {
                showToast("Approved ${request.name} into [${fam.tag}]")
            }.onFailure { err ->
                showToast(err.message ?: "Could not approve request.")
            }
        }
    }

    fun rejectFamilyRequest(targetUid: String) {
        val fam = _uiState.value.myFamily ?: return
        viewModelScope.launch(Dispatchers.IO) {
            familyRepo.rejectJoinRequest(fam.familyId, targetUid)
                .onSuccess { showToast("Join request declined.") }
                .onFailure { showToast(it.message ?: "Could not decline request.") }
        }
    }

    fun updateFamilyMemberRole(targetUid: String, newRole: FamilyRole) {
        val fam = _uiState.value.myFamily ?: return
        viewModelScope.launch(Dispatchers.IO) {
            familyRepo.updateMemberRole(fam.familyId, targetUid, newRole)
                .onSuccess { showToast("Updated role to ${newRole.label}") }
                .onFailure { showToast(it.message ?: "Could not update role.") }
        }
    }

    fun kickFamilyMember(targetUid: String) {
        val fam = _uiState.value.myFamily ?: return
        viewModelScope.launch(Dispatchers.IO) {
            familyRepo.kickMember(fam.familyId, targetUid)
                .onSuccess { showToast("Member removed from [${fam.tag}]") }
                .onFailure { showToast(it.message ?: "Could not remove member.") }
        }
    }

    fun leaveMyFamily() {
        val fam = _uiState.value.myFamily ?: return
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(isFamilyBusy = true) }
            val res = familyRepo.leaveFamily(fam.familyId)
            _uiState.update { it.copy(isFamilyBusy = false) }
            res.onSuccess {
                applyFamilyIdentityUpdate("", "", "")
                showToast("Left ${fam.name} [${fam.tag}]")
            }.onFailure { err ->
                showToast(err.message ?: "Could not leave family.")
            }
        }
    }

    fun sendFamilyChatMessage(text: String) {
        val state = _uiState.value
        val fam = state.myFamily ?: return
        val myRole = state.myFamilyMembers.firstOrNull { it.uid == currentUid }?.roleEnum ?: FamilyRole.MEMBER
        viewModelScope.launch(Dispatchers.IO) {
            familyRepo.sendFamilyMessage(
                familyId = fam.familyId,
                profile = state.currentUserRecord,
                role = myRole,
                textRaw = text
            ).onFailure {
                showToast(it.message ?: "Could not send message.")
            }
        }
    }

    // --- LIVE ROOM PK BATTLE ACTIONS ---

    private fun startPkAutoFinalizerTicker(pk: PkBattleRecord) {
        pkTickerJob?.cancel()
        if (!pk.isActive(System.currentTimeMillis())) return
        pkTickerJob = viewModelScope.launch(Dispatchers.IO) {
            while (true) {
                delay(1500L)
                val current = _uiState.value.activePkBattle ?: break
                if (current.pkId != pk.pkId || current.isEnded) break
                val now = System.currentTimeMillis()
                if (now >= current.endsAtMs && pkFinalizingId != current.pkId) {
                    pkFinalizingId = current.pkId
                    finalizePkAndAwardGlory(current)
                    break
                }
            }
        }
    }

    private suspend fun finalizePkAndAwardGlory(pk: PkBattleRecord) {
        val res = pkBattleRepo.finalizePkBattle(pk)
        res.onSuccess { ended ->
            if (!pk.gloryAwarded) {
                val winner = PkTeam.fromId(ended.winnerTeam.ifBlank { ended.computedWinnerTeam().id })
                val winningFamilyId = when {
                    winner == PkTeam.DRAW -> ""
                    ended.modeEnum == PkBattleMode.FAMILY_VS_FAMILY -> {
                        if (winner == PkTeam.CRIMSON) ended.crimsonFamilyId else ended.goldFamilyId
                    }
                    else -> _uiState.value.myFamily?.familyId.orEmpty()
                }
                if (winningFamilyId.isNotBlank()) {
                    familyRepo.awardFamilyGlory(winningFamilyId, FAMILY_GLORY_WIN_REWARD.toLong())
                }
            }
            if (ended.pkId !in dismissedPkIds) {
                _uiState.update {
                    it.copy(
                        activePkBattle = ended,
                        pkVictoryBannerBattle = ended
                    )
                }
            }
        }.onFailure {
            pkFinalizingId = ""
        }
    }

    fun setPkSetupOpen(open: Boolean) {
        _uiState.update { it.copy(isPkSetupOpen = open) }
    }

    fun startPkBattle(
        mode: PkBattleMode,
        durationMinutes: Int,
        punishmentText: String,
        opponentFamily: RoyalFamilyRecord?,
        opponentRoomId: String
    ) {
        val state = _uiState.value
        val canStart = canModerateMicSeats() || isAdminAccount
        if (!canStart) {
            showToast("Only the Room Host or Super Admin can start a PK Battle.")
            return
        }
        val myFam = state.myFamily
        val crimsonLabel = if (mode == PkBattleMode.FAMILY_VS_FAMILY && myFam != null) {
            "[${myFam.tag}] ${myFam.name.take(10)}"
        } else {
            "Crimson"
        }
        val goldLabel = if (mode == PkBattleMode.FAMILY_VS_FAMILY && opponentFamily != null) {
            "[${opponentFamily.tag}] ${opponentFamily.name.take(10)}"
        } else {
            "Gold"
        }
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(isPkSetupOpen = false) }
            val res = pkBattleRepo.startPkBattle(
                roomId = state.activeRoom.id,
                mode = mode,
                durationMinutes = durationMinutes,
                punishmentRaw = punishmentText,
                crimsonLabel = crimsonLabel,
                goldLabel = goldLabel,
                crimsonFamilyId = if (mode == PkBattleMode.FAMILY_VS_FAMILY) myFam?.familyId.orEmpty() else "",
                goldFamilyId = if (mode == PkBattleMode.FAMILY_VS_FAMILY) opponentFamily?.familyId.orEmpty() else "",
                opponentRoomId = if (mode == PkBattleMode.FAMILY_VS_FAMILY) opponentRoomId else ""
            )
            res.onSuccess { pk ->
                showToast("PK Battle started! ${pk.crimsonLabel} vs ${pk.goldLabel} (${pk.durationMinutes}m)")
                startPkAutoFinalizerTicker(pk)
            }.onFailure { err ->
                showToast(err.message ?: "Could not start PK Battle.")
            }
        }
    }

    fun endPkBattleEarly() {
        val pk = _uiState.value.activePkBattle ?: return
        if (!canModerateMicSeats() && !isAdminAccount) {
            showToast("Only the Room Host or Super Admin can end the PK Battle.")
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            finalizePkAndAwardGlory(pk)
            showToast("PK Battle ended.")
        }
    }

    fun dismissPkVictoryBanner() {
        _uiState.value.pkVictoryBannerBattle?.pkId?.let { dismissedPkIds.add(it) }
        _uiState.update { it.copy(pkVictoryBannerBattle = null) }
    }
}

