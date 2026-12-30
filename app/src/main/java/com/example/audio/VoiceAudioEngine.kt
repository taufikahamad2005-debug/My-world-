package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaRecorder
import android.media.audiofx.AcousticEchoCanceler
import android.media.audiofx.NoiseSuppressor
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import org.webrtc.AudioSource
import org.webrtc.AudioTrack
import org.webrtc.CandidatePairChangeEvent
import org.webrtc.DataChannel
import org.webrtc.IceCandidate
import org.webrtc.MediaConstraints
import org.webrtc.MediaStream
import org.webrtc.MediaStreamTrack
import org.webrtc.PeerConnection
import org.webrtc.PeerConnectionFactory
import org.webrtc.RTCStatsCollectorCallback
import org.webrtc.RtpReceiver
import org.webrtc.RtpTransceiver
import org.webrtc.SdpObserver
import org.webrtc.SessionDescription
import org.webrtc.audio.JavaAudioDeviceModule
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference
import kotlin.math.sqrt

enum class MicLiveStatus {
    OFF_SEAT,
    CONNECTING,
    LIVE_MIC_ON,
    MUTED,
    MIC_BLOCKED
}

enum class PeerIceDiagnosticState {
    CHECKING,
    CONNECTED,
    FAILED
}

data class DesiredRemotePeer(
    val uid: String,
    val peerId: String,
    val seatNumber: Int, // 1..10 if seated speaker, -1 if listener
    val displayName: String
)

data class PeerIceDiagnostic(
    val peerId: String,
    val displayName: String,
    val seatNumber: Int,
    val iceState: PeerIceDiagnosticState,
    val retryAttempt: Int = 0,
    val retriesExhausted: Boolean = false
)

private const val HANDSHAKE_RETRY_DELAY_MS = 1_500L
private const val MAX_HANDSHAKE_RETRIES = 3
private const val OPUS_TARGET_BITRATE_BPS = 28_000
private const val ICE_RESTART_DEBOUNCE_MS = 1_800L
private const val MAX_ICE_RESTART_ATTEMPTS = 3
private const val VOICE_ENGINE_TAG = "VoiceAudioEngine"

/**
 * Forces Opus to be the preferred audio codec in the `m=audio` line and applies
 * `useinbandfec=1`, `usedtx=1`, and `maxaveragebitrate=28000` on its `a=fmtp` line.
 */
internal fun mungeOpusSdp(
    rawSdp: String,
    targetBitrateBps: Int = OPUS_TARGET_BITRATE_BPS
): String {
    if (rawSdp.isBlank()) return rawSdp
    val lineSeparator = if (rawSdp.contains("\r\n")) "\r\n" else "\n"
    val lines = rawSdp.split(Regex("\\r?\\n")).toMutableList()

    val audioMLineIndex = lines.indexOfFirst { it.startsWith("m=audio ") }
    if (audioMLineIndex == -1) return rawSdp

    val audioSectionEnd = (audioMLineIndex + 1 until lines.size)
        .firstOrNull { lines[it].startsWith("m=") }
        ?: lines.size

    // Locate Opus payload type inside the audio section
    val opusRtpmapRegex = Regex("^a=rtpmap:(\\d+)\\s+opus/48000(?:/\\d+)?\\s*$", RegexOption.IGNORE_CASE)
    var opusPt: String? = null
    var opusRtpmapIndex = -1
    for (i in audioMLineIndex + 1 until audioSectionEnd) {
        val match = opusRtpmapRegex.matchEntire(lines[i].trim())
        if (match != null) {
            opusPt = match.groupValues[1]
            opusRtpmapIndex = i
            break
        }
    }
    if (opusPt == null) return rawSdp

    // 1. Move Opus payload type to the front of `m=audio` to force Opus selection
    val mParts = lines[audioMLineIndex].trim().split(Regex("\\s+"))
    if (mParts.size > 3) {
        val header = mParts.take(3)
        val payloads = mParts.drop(3).filter { it != opusPt }
        lines[audioMLineIndex] = (header + opusPt + payloads).joinToString(" ")
    }

    // 2. Update or insert `a=fmtp:<opusPt>` with FEC, DTX, and target bitrate
    val fmtpPrefix = "a=fmtp:$opusPt "
    val fmtpIndex = (audioMLineIndex + 1 until audioSectionEnd)
        .firstOrNull { lines[it].startsWith(fmtpPrefix, ignoreCase = true) }

    val desiredParams = linkedMapOf(
        "useinbandfec" to "1",
        "usedtx" to "1",
        "maxaveragebitrate" to targetBitrateBps.toString()
    )

    if (fmtpIndex != null) {
        val existingParamsRaw = lines[fmtpIndex].substring(fmtpPrefix.length).trim()
        val merged = linkedMapOf<String, String>()
        if (existingParamsRaw.isNotEmpty()) {
            existingParamsRaw.split(";").forEach { token ->
                val pair = token.trim().split("=", limit = 2)
                if (pair.size == 2 && pair[0].isNotBlank()) {
                    merged[pair[0].trim().lowercase()] = pair[1].trim()
                }
            }
        }
        desiredParams.forEach { (k, v) -> merged[k] = v }
        val formatted = merged.entries.joinToString(";") { "${it.key}=${it.value}" }
        lines[fmtpIndex] = "$fmtpPrefix$formatted"
    } else if (opusRtpmapIndex != -1) {
        val formatted = desiredParams.entries.joinToString(";") { "${it.key}=${it.value}" }
        lines.add(opusRtpmapIndex + 1, "$fmtpPrefix$formatted")
    }

    return lines.joinToString(lineSeparator)
}

/**
 * Full native two-way WebRTC voice mesh + PeerJS signaling coordinator + Android AudioManager
 * loudspeaker/focus router + real-time 3D pedestal RMS voice reactivity.
 */
class VoiceAudioEngine(
    private val appContext: Context,
    private val onPeerOpenInRoom: (peerId: String) -> Unit,
    private val onPeerJoinedToast: (String) -> Unit
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val sfx = SoundEffectsSynthesizer()
    val routingController = AudioRoutingController(appContext)
    val spatialMixer = SpatialAudioMixer(sampleRate = 16000)

    private val _micStatus = MutableStateFlow(MicLiveStatus.OFF_SEAT)
    val micStatus: StateFlow<MicLiveStatus> = _micStatus.asStateFlow()

    val audioContextState: StateFlow<AudioContextState> = routingController.audioContextState

    private val _seatRmsLevels = MutableStateFlow<Map<Int, Float>>(emptyMap())
    val seatRmsLevels: StateFlow<Map<Int, Float>> = _seatRmsLevels.asStateFlow()

    private val _peerIceDiagnostics = MutableStateFlow<Map<String, PeerIceDiagnostic>>(emptyMap())
    val peerIceDiagnostics: StateFlow<Map<String, PeerIceDiagnostic>> = _peerIceDiagnostics.asStateFlow()

    private val _connectedPeerSeats = MutableStateFlow<Set<Int>>(emptySet())
    val connectedPeerSeats: StateFlow<Set<Int>> = _connectedPeerSeats.asStateFlow()

    private val _localMonitorEnabled = MutableStateFlow(false)
    val localMonitorEnabled: StateFlow<Boolean> = _localMonitorEnabled.asStateFlow()

    private val _showManualReconnect = MutableStateFlow(false)
    val showManualReconnect: StateFlow<Boolean> = _showManualReconnect.asStateFlow()

    private val _isAutoRetrying = MutableStateFlow(false)
    val isAutoRetrying: StateFlow<Boolean> = _isAutoRetrying.asStateFlow()

    private val localMuted = AtomicBoolean(false)
    private val speakerMuted = AtomicBoolean(false)
    private val smoothedRmsBySeat = ConcurrentHashMap<Int, Float>()
    private val hostMutedSeats = ConcurrentHashMap<Int, Boolean>()

    private val iceServers: List<PeerConnection.IceServer> by lazy {
        listOf(
            PeerConnection.IceServer.builder("stun:stun.l.google.com:19302").createIceServer(),
            PeerConnection.IceServer.builder("stun:stun1.l.google.com:19302").createIceServer(),
            PeerConnection.IceServer.builder("stun:stun2.l.google.com:19302").createIceServer()
        )
    }

    private inner class PeerEntry(
        val remotePeerId: String,
        val connectionId: String,
        val peerConnection: PeerConnection,
        @Volatile var meta: DesiredRemotePeer,
        @Volatile var retryAttempt: Int = 0
    ) {
        val pendingRemoteIceCandidates = CopyOnWriteArrayList<IceCandidate>()
        @Volatile var remoteDescriptionSet: Boolean = false
        @Volatile var remoteAudioTrack: AudioTrack? = null
        @Volatile var hasRemoteAudioTrack: Boolean = false
        @Volatile var iceDiagnosticState: PeerIceDiagnosticState = PeerIceDiagnosticState.CHECKING
        @Volatile var isNegotiating: Boolean = false
        @Volatile var negotiationStartedAtMs: Long = 0L
        @Volatile var lastIceRestartAtMs: Long = 0L
        @Volatile var iceRestartAttempts: Int = 0
        @Volatile var retriesExhausted: Boolean = false
        @Volatile var retryJob: Job? = null
    }

    private val peers = ConcurrentHashMap<String, PeerEntry>()
    private val handshakeRetryCounts = ConcurrentHashMap<String, Int>()
    private val readyPeerIdRef = AtomicReference("")
    private val peerLock = Any()
    @Volatile private var peerWsRetryCount: Int = 0
    @Volatile private var peerWsRetriesExhausted: Boolean = false
    private var peerWsRetryJob: Job? = null

    @Volatile
    private var desiredPeersMap: Map<String, DesiredRemotePeer> = emptyMap()

    @Volatile
    private var activeRoomId: String = ""

    @Volatile
    private var activeUid: String = ""

    @Volatile
    private var activeLocalSeat: Int = -1

    @Volatile
    private var roomSessionActive: Boolean = false

    @Volatile
    private var peerConnectionFactory: PeerConnectionFactory? = null

    @Volatile
    private var audioDeviceModule: JavaAudioDeviceModule? = null

    @Volatile
    private var localAudioSource: AudioSource? = null

    @Volatile
    private var localAudioTrack: AudioTrack? = null

    private var statsPollingJob: Job? = null

    val peerClient: PeerRoomSignalingClient = PeerRoomSignalingClient(
        PeerSignalingCallbacks(
            onOpen = { openedPeerId ->
                peerWsRetryJob?.cancel()
                peerWsRetryJob = null
                peerWsRetryCount = 0
                peerWsRetriesExhausted = false
                readyPeerIdRef.set(openedPeerId)
                onPeerOpenInRoom(openedPeerId)
                reconcileDesiredPeers()
                publishDiagnosticsSnapshot()
            },
            onOffer = { fromPeerId, connectionId, sdp, remoteSeat, remoteUid ->
                handleRemoteOffer(fromPeerId, connectionId, sdp, remoteSeat, remoteUid)
            },
            onAnswer = { fromPeerId, _, sdp, remoteSeat ->
                handleRemoteAnswer(fromPeerId, sdp, remoteSeat)
            },
            onCandidate = { fromPeerId, _, candidate, sdpMid, sdpMLineIndex ->
                handleRemoteIceCandidate(fromPeerId, candidate, sdpMid, sdpMLineIndex)
            },
            onRenegotiateRequested = { fromPeerId, remoteSeat ->
                val entry = peers[fromPeerId]
                if (entry != null) {
                    if (remoteSeat in 1..12) {
                        entry.meta = entry.meta.copy(seatNumber = remoteSeat)
                    }
                    val localId = peerClient.localPeerId.value
                    if (localId.isNotBlank() && localId > fromPeerId) {
                        createAndSendOffer(entry)
                    }
                }
            },
            onPeerLeave = { fromPeerId ->
                handshakeRetryCounts.remove(fromPeerId)
                closeAndRemovePeer(fromPeerId)
            },
            onError = { _ ->
                schedulePeerWsAutoRetry()
                publishDiagnosticsSnapshot()
            }
        )
    )

    private fun ensureWebRtcFactoryInitialized() {
        synchronized(peerLock) {
            if (peerConnectionFactory != null) return

            PeerConnectionFactory.initialize(
                PeerConnectionFactory.InitializationOptions.builder(appContext)
                    .setEnableInternalTracer(false)
                    .createInitializationOptions()
            )

            val aecAvailable = runCatching { AcousticEchoCanceler.isAvailable() }.getOrDefault(false)
            val nsAvailable = runCatching { NoiseSuppressor.isAvailable() }.getOrDefault(false)
            val voiceAttributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build()

            Log.i(VOICE_ENGINE_TAG, "Initializing low-latency JavaAudioDeviceModule (hwAEC=$aecAvailable, hwNS=$nsAvailable)")

            val adm = JavaAudioDeviceModule.builder(appContext)
                .setAudioSource(MediaRecorder.AudioSource.VOICE_COMMUNICATION)
                .setAudioAttributes(voiceAttributes)
                .setUseLowLatency(true)
                .setUseHardwareAcousticEchoCanceler(aecAvailable)
                .setUseHardwareNoiseSuppressor(nsAvailable)
                .setSamplesReadyCallback { samples ->
                    val seat = activeLocalSeat
                    if (seat in 1..12) {
                        if (localMuted.get() || hostMutedSeats[seat] == true) {
                            updateSeatRms(seat, 0f)
                        } else {
                            val rms = computePcmBytesRms(samples.data)
                            updateSeatRms(seat, rms)
                        }
                    }
                }
                .setAudioRecordStateCallback(object : JavaAudioDeviceModule.AudioRecordStateCallback {
                    override fun onWebRtcAudioRecordStart() {
                        if (activeLocalSeat > 0) {
                            _micStatus.value = if (localMuted.get() || hostMutedSeats[activeLocalSeat] == true) {
                                MicLiveStatus.MUTED
                            } else {
                                MicLiveStatus.LIVE_MIC_ON
                            }
                        }
                    }

                    override fun onWebRtcAudioRecordStop() {
                        val seat = activeLocalSeat
                        if (seat > 0) {
                            updateSeatRms(seat, 0f)
                        }
                    }
                })
                .setAudioRecordErrorCallback(object : JavaAudioDeviceModule.AudioRecordErrorCallback {
                    override fun onWebRtcAudioRecordInitError(errorMessage: String?) {
                        if (activeLocalSeat > 0) {
                            _micStatus.value = MicLiveStatus.MIC_BLOCKED
                        }
                    }

                    override fun onWebRtcAudioRecordStartError(
                        errorCode: JavaAudioDeviceModule.AudioRecordStartErrorCode?,
                        errorMessage: String?
                    ) {
                        if (activeLocalSeat > 0) {
                            _micStatus.value = MicLiveStatus.MIC_BLOCKED
                        }
                    }

                    override fun onWebRtcAudioRecordError(errorMessage: String?) {
                        if (activeLocalSeat > 0) {
                            _micStatus.value = MicLiveStatus.MIC_BLOCKED
                        }
                    }
                })
                .setAudioTrackErrorCallback(object : JavaAudioDeviceModule.AudioTrackErrorCallback {
                    override fun onWebRtcAudioTrackInitError(errorMessage: String?) {}
                    override fun onWebRtcAudioTrackStartError(
                        errorCode: JavaAudioDeviceModule.AudioTrackStartErrorCode?,
                        errorMessage: String?
                    ) {}
                    override fun onWebRtcAudioTrackError(errorMessage: String?) {}
                })
                .createAudioDeviceModule()

            audioDeviceModule = adm
            peerConnectionFactory = PeerConnectionFactory.builder()
                .setAudioDeviceModule(adm)
                .createPeerConnectionFactory()
        }
    }

    /**
     * Enters a room in listener or speaker mode: pre-warms WebRTC factory, activates/resumes
     * AudioFocus + Loudspeaker routing, and keeps the PeerJS WebSocket alive in the background so
     * subsequent seat taps connect in under 1 second.
     */
    fun enterRoomSession(roomId: String, uid: String): String {
        val alreadySameRoom = roomSessionActive && activeRoomId == roomId && activeUid == uid &&
            peerClient.status.value in setOf(PeerMeshStatus.CONNECTING, PeerMeshStatus.OPEN)

        activeRoomId = roomId
        activeUid = uid
        roomSessionActive = true

        ensureWebRtcFactoryInitialized()
        routingController.activateForRoom()
        startStatsPolling()

        if (alreadySameRoom) {
            val existingReady = readyPeerIdRef.get()
            if (existingReady.isNotBlank() && peerClient.status.value == PeerMeshStatus.OPEN) {
                return existingReady
            }
            if (peerClient.localPeerId.value.isNotBlank()) {
                return peerClient.localPeerId.value
            }
        }

        peerWsRetryJob?.cancel()
        peerWsRetryJob = null
        peerWsRetryCount = 0
        peerWsRetriesExhausted = false
        readyPeerIdRef.set("")
        handshakeRetryCounts.clear()
        clearAllPeerConnections()
        return peerClient.connectSession(roomId, uid)
    }

    /**
     * Pre-warms/resumes Android audio routing on the very first tap inside the room so playback
     * is never suspended or routed to the earpiece.
     */
    fun unlockAudioOnFirstGesture(): Boolean {
        val needsUnlock = audioContextState.value != AudioContextState.RUNNING ||
            peers.values.any { it.remoteAudioTrack != null }
        return if (needsUnlock) {
            resumePlaybackFromUserGesture()
        } else {
            true
        }
    }

    /**
     * Waits until the pre-warmed PeerJS signaling socket fires OPEN and stores a confirmed ready peerId.
     * Returns immediately (< 1ms) when PeerJS was already pre-warmed on room entry.
     */
    suspend fun awaitPeerReady(timeoutMs: Long = 5_000L): String {
        if (peerClient.status.value == PeerMeshStatus.OPEN && readyPeerIdRef.get().isNotBlank()) {
            return readyPeerIdRef.get()
        }
        if (activeRoomId.isNotBlank() && activeUid.isNotBlank() &&
            peerClient.status.value in setOf(PeerMeshStatus.DISCONNECTED, PeerMeshStatus.ERROR)
        ) {
            enterRoomSession(activeRoomId, activeUid)
        }
        return withTimeoutOrNull(timeoutMs) {
            while (isActive && roomSessionActive) {
                val ready = readyPeerIdRef.get()
                if (peerClient.status.value == PeerMeshStatus.OPEN && ready.isNotBlank()) {
                    return@withTimeoutOrNull ready
                }
                delay(40L)
            }
            ""
        }.orEmpty()
    }

    /**
     * Called when user taps "Tap to Enable Sound" banner or enters/taps a seat.
     * Re-acquires Android AudioFocus, enforces loudspeaker routing, and enables playback on all remote tracks.
     */
    fun resumePlaybackFromUserGesture(): Boolean {
        val granted = routingController.activateForRoom()
        val shouldHear = !speakerMuted.get()
        peers.values.forEach { entry ->
            entry.remoteAudioTrack?.let { track ->
                runCatching {
                    track.setEnabled(shouldHear && !isSeatHostMuted(entry.meta.seatNumber))
                    track.setVolume(if (shouldHear) 1.0 else 0.0)
                }
            }
        }
        return granted
    }

    /**
     * Claims or switches to a mic seat, waiting until BOTH the local mic AudioTrack is acquired
     * AND the pre-warmed PeerJS socket is OPEN before signaling remote seats.
     * Reuses the live mic AudioTrack and PeerJS mesh when switching seats (e.g. Seat 2 -> Seat 5).
     */
    suspend fun ensureMicAndPeerReadyForSeat(
        roomId: String,
        uid: String,
        seatNumber: Int,
        startMuted: Boolean,
        timeoutMs: Long = 5_000L
    ): String {
        val sameRoom = roomSessionActive && activeRoomId == roomId && activeUid == uid
        val hadActiveTrack = localAudioTrack != null

        activeRoomId = roomId
        activeUid = uid
        val prevSeat = activeLocalSeat
        activeLocalSeat = seatNumber
        localMuted.set(startMuted)

        if (!sameRoom || peerClient.status.value == PeerMeshStatus.DISCONNECTED || peerClient.status.value == PeerMeshStatus.ERROR) {
            enterRoomSession(roomId, uid)
        } else {
            routingController.activateForRoom()
        }

        if (prevSeat in 1..12 && prevSeat != seatNumber) {
            updateSeatRms(prevSeat, 0f)
        }

        val effectiveMuted = startMuted || isSeatHostMuted(seatNumber)
        if (hadActiveTrack && localAudioTrack != null) {
            applyTrackMuteState(effectiveMuted)
        } else {
            _micStatus.value = MicLiveStatus.CONNECTING
            ensureLocalAudioTrackCreated(effectiveMuted)
        }

        // Wait until BOTH local mic track is acquired AND peer.open == true
        val confirmedPeerId = awaitPeerReady(timeoutMs)

        // Bail out cleanly if user stepped down or switched rooms while awaiting open
        if (!roomSessionActive || activeLocalSeat != seatNumber) {
            return ""
        }

        if (localAudioTrack != null) {
            attachLocalTrackAndRenegotiate()
            _micStatus.value = if (effectiveMuted) MicLiveStatus.MUTED else MicLiveStatus.LIVE_MIC_ON
        }

        return confirmedPeerId
    }

    /**
     * Drops off mic seat back into listener mode without closing incoming room voice playback.
     */
    fun stepDownToListenerMode() {
        val prevSeat = activeLocalSeat
        activeLocalSeat = -1
        if (prevSeat in 1..12) {
            updateSeatRms(prevSeat, 0f)
        }
        detachLocalAudioTrackToRecvOnly()
        _micStatus.value = MicLiveStatus.OFF_SEAT
    }

    /**
     * Full disconnect on room exit, background, or sign-out.
     */
    fun stopRoomAudioSession() {
        roomSessionActive = false
        statsPollingJob?.cancel()
        statsPollingJob = null
        peerWsRetryJob?.cancel()
        peerWsRetryJob = null
        peerWsRetryCount = 0
        peerWsRetriesExhausted = false
        readyPeerIdRef.set("")
        handshakeRetryCounts.clear()
        val prevSeat = activeLocalSeat
        activeLocalSeat = -1
        if (prevSeat in 1..12) {
            updateSeatRms(prevSeat, 0f)
        }
        desiredPeersMap = emptyMap()
        clearAllPeerConnections()
        disposeLocalAudioTrackOnly()
        peerClient.disconnect()
        routingController.deactivate()
        spatialMixer.stopOutput()
        smoothedRmsBySeat.clear()
        _seatRmsLevels.value = emptyMap()
        _micStatus.value = MicLiveStatus.OFF_SEAT
        _showManualReconnect.value = false
        _isAutoRetrying.value = false
    }

    /**
     * Manual fallback rebuild of the PeerJS signaling session and WebRTC peer connections
     * when all automatic 1.5s silent retries have been exhausted.
     */
    fun reconnectAudio(): String {
        val roomId = activeRoomId
        val uid = activeUid
        if (roomId.isBlank() || uid.isBlank()) return ""

        peerWsRetryJob?.cancel()
        peerWsRetryJob = null
        peerWsRetryCount = 0
        peerWsRetriesExhausted = false
        readyPeerIdRef.set("")
        handshakeRetryCounts.clear()
        _showManualReconnect.value = false
        _isAutoRetrying.value = false

        routingController.activateForRoom()
        clearAllPeerConnections()
        val newPeerId = peerClient.connectSession(roomId, uid)
        if (activeLocalSeat in 1..12) {
            val effectiveMuted = localMuted.get() || isSeatHostMuted(activeLocalSeat)
            ensureLocalAudioTrackCreated(effectiveMuted)
            _micStatus.value = if (effectiveMuted) MicLiveStatus.MUTED else MicLiveStatus.LIVE_MIC_ON
        }
        return newPeerId
    }

    private fun schedulePeerWsAutoRetry() {
        if (!roomSessionActive || activeRoomId.isBlank() || activeUid.isBlank()) return
        if (peerWsRetryCount >= MAX_HANDSHAKE_RETRIES) {
            peerWsRetriesExhausted = true
            publishDiagnosticsSnapshot()
            return
        }
        peerWsRetryCount += 1
        peerWsRetriesExhausted = false
        peerWsRetryJob?.cancel()
        peerWsRetryJob = scope.launch {
            delay(HANDSHAKE_RETRY_DELAY_MS)
            if (!isActive || !roomSessionActive || peerClient.status.value == PeerMeshStatus.OPEN) return@launch
            peerClient.connectSession(activeRoomId, activeUid)
        }
    }

    /**
     * Reconciles active WebRTC PeerConnections against the latest live Firestore seats + presence list.
     * Enforces deterministic calling: only the peer with lexicographically greater peerId calls `createOffer`.
     */
    fun syncRemotePeers(desired: List<DesiredRemotePeer>) {
        val myPeerId = peerClient.localPeerId.value
        val filtered = desired
            .filter { it.uid != activeUid && it.peerId.isNotBlank() && it.peerId != myPeerId }
            .associateBy { it.peerId }
        desiredPeersMap = filtered

        if (peerClient.status.value != PeerMeshStatus.OPEN || myPeerId.isBlank()) {
            // Update metadata on existing peers even while reconnecting
            peers.forEach { (pid, entry) ->
                filtered[pid]?.let { entry.meta = it }
            }
            publishDiagnosticsSnapshot()
            return
        }

        reconcileDesiredPeers()
    }

    private fun reconcileDesiredPeers() {
        val myPeerId = peerClient.localPeerId.value
        if (myPeerId.isBlank() || !roomSessionActive) return
        val desired = desiredPeersMap

        // Remove stale peers that left or refreshed their session peerId
        val toRemove = peers.keys.filter { it !in desired.keys }
        toRemove.forEach { closeAndRemovePeer(it) }

        desired.forEach { (remotePeerId, meta) ->
            val existing = peers[remotePeerId]
            if (existing != null) {
                existing.meta = meta
                applyRemoteTrackMutePolicy(existing)
            } else {
                val entry = createPeerConnectionEntry(remotePeerId, meta, connectionId = "mc_${myPeerId.takeLast(6)}_${remotePeerId.takeLast(6)}")
                if (entry != null) {
                    // Deterministic call initiator: lexicographically greater peerId initiates offer
                    if (myPeerId > remotePeerId) {
                        createAndSendOffer(entry)
                    }
                }
            }
        }
        publishDiagnosticsSnapshot()
    }

    private fun ensureLocalAudioTrackCreated(effectiveMuted: Boolean) {
        synchronized(peerLock) {
            ensureWebRtcFactoryInitialized()
            val factory = peerConnectionFactory ?: return
            if (localAudioSource == null) {
                val constraints = MediaConstraints().apply {
                    mandatory.add(MediaConstraints.KeyValuePair("googEchoCancellation", "true"))
                    mandatory.add(MediaConstraints.KeyValuePair("googNoiseSuppression", "true"))
                    mandatory.add(MediaConstraints.KeyValuePair("googAutoGainControl", "true"))
                    mandatory.add(MediaConstraints.KeyValuePair("googHighpassFilter", "true"))
                }
                localAudioSource = factory.createAudioSource(constraints)
            }
            if (localAudioTrack == null) {
                localAudioTrack = factory.createAudioTrack("ARDAMSa0", localAudioSource)
            }
            applyTrackMuteState(effectiveMuted)
        }
    }

    private fun attachLocalTrackAndRenegotiate() {
        val track = localAudioTrack ?: return
        val myPeerId = peerClient.localPeerId.value
        peers.values.forEach { entry ->
            val transceiver = entry.peerConnection.transceivers.firstOrNull {
                it.mediaType == MediaStreamTrack.MediaType.MEDIA_TYPE_AUDIO
            }
            if (transceiver != null) {
                runCatching {
                    transceiver.sender.setTrack(track, false)
                    transceiver.setDirection(RtpTransceiver.RtpTransceiverDirection.SEND_RECV)
                    applyAudioBitrateCap(transceiver.sender)
                }
            } else {
                runCatching {
                    val sender = entry.peerConnection.addTrack(track, listOf("voiceclub-stream"))
                    applyAudioBitrateCap(sender)
                }
            }
            if (myPeerId.isNotBlank()) {
                if (myPeerId > entry.remotePeerId) {
                    createAndSendOffer(entry)
                } else {
                    peerClient.sendRenegotiationRequest(entry.remotePeerId, activeLocalSeat)
                }
                scheduleHandshakeWatchdog(entry.remotePeerId)
            }
        }
    }

    private fun applyAudioBitrateCap(sender: org.webrtc.RtpSender?) {
        sender ?: return
        runCatching {
            val params = sender.parameters
            val encodings = params.encodings
            if (!encodings.isNullOrEmpty()) {
                encodings.forEach { enc ->
                    enc.maxBitrateBps = OPUS_TARGET_BITRATE_BPS
                }
                sender.parameters = params
            }
        }
    }

    private fun disableVideoTransceivers(pc: PeerConnection) {
        runCatching {
            pc.transceivers
                .filter { it.mediaType == MediaStreamTrack.MediaType.MEDIA_TYPE_VIDEO }
                .forEach { videoTransceiver ->
                    videoTransceiver.setDirection(RtpTransceiver.RtpTransceiverDirection.INACTIVE)
                    videoTransceiver.receiver.track()?.setEnabled(false)
                }
        }
    }

    private fun detachLocalAudioTrackToRecvOnly() {
        val myPeerId = peerClient.localPeerId.value
        peers.values.forEach { entry ->
            val transceiver = entry.peerConnection.transceivers.firstOrNull {
                it.mediaType == MediaStreamTrack.MediaType.MEDIA_TYPE_AUDIO
            }
            if (transceiver != null) {
                runCatching {
                    transceiver.sender.setTrack(null, false)
                    transceiver.setDirection(RtpTransceiver.RtpTransceiverDirection.RECV_ONLY)
                }
                if (myPeerId.isNotBlank()) {
                    if (myPeerId > entry.remotePeerId) {
                        createAndSendOffer(entry)
                    } else {
                        peerClient.sendRenegotiationRequest(entry.remotePeerId, -1)
                    }
                }
            }
        }
        disposeLocalAudioTrackOnly()
    }

    private fun disposeLocalAudioTrackOnly() {
        synchronized(peerLock) {
            runCatching { localAudioTrack?.setEnabled(false) }
            runCatching { localAudioTrack?.dispose() }
            runCatching { localAudioSource?.dispose() }
            localAudioTrack = null
            localAudioSource = null
        }
    }

    private fun createPeerConnectionEntry(
        remotePeerId: String,
        meta: DesiredRemotePeer,
        connectionId: String,
        retryAttempt: Int = handshakeRetryCounts[remotePeerId] ?: 0
    ): PeerEntry? {
        synchronized(peerLock) {
            peers[remotePeerId]?.let { return it }
            val factory = peerConnectionFactory ?: return null

            val rtcConfig = PeerConnection.RTCConfiguration(iceServers).apply {
                sdpSemantics = PeerConnection.SdpSemantics.UNIFIED_PLAN
                continualGatheringPolicy = PeerConnection.ContinualGatheringPolicy.GATHER_CONTINUALLY
                iceTransportsType = PeerConnection.IceTransportsType.ALL
                iceCandidatePoolSize = 10
                bundlePolicy = PeerConnection.BundlePolicy.MAXBUNDLE
                rtcpMuxPolicy = PeerConnection.RtcpMuxPolicy.REQUIRE
                audioJitterBufferFastAccelerate = true
                enableDscp = true
            }

            lateinit var entry: PeerEntry
            val pc = factory.createPeerConnection(
                rtcConfig,
                object : PeerConnection.Observer {
                    override fun onIceCandidate(candidate: IceCandidate?) {
                        candidate ?: return
                        peerClient.sendCandidate(
                            dstPeerId = remotePeerId,
                            connectionId = entry.connectionId,
                            candidate = candidate.sdp,
                            sdpMid = candidate.sdpMid ?: "0",
                            sdpMLineIndex = candidate.sdpMLineIndex
                        )
                    }

                    override fun onIceConnectionChange(newState: PeerConnection.IceConnectionState?) {
                        when (newState) {
                            PeerConnection.IceConnectionState.CONNECTED,
                            PeerConnection.IceConnectionState.COMPLETED -> {
                                val wasConnected = entry.iceDiagnosticState == PeerIceDiagnosticState.CONNECTED
                                entry.iceDiagnosticState = PeerIceDiagnosticState.CONNECTED
                                entry.retriesExhausted = false
                                entry.iceRestartAttempts = 0
                                routingController.applyLoudspeakerRouting()
                                applyRemoteTrackMutePolicy(entry)
                                val expectAudio = entry.meta.seatNumber in 1..12
                                if (entry.hasRemoteAudioTrack || !expectAudio) {
                                    entry.retryJob?.cancel()
                                    entry.retryJob = null
                                    handshakeRetryCounts.remove(remotePeerId)
                                } else {
                                    // Keep 1.5s watchdog armed until the speaker's audio track actually arrives
                                    scheduleHandshakeWatchdog(remotePeerId)
                                }
                                if (!wasConnected) {
                                    onPeerJoinedToast("Voice connected: ${entry.meta.displayName}")
                                }
                            }
                            PeerConnection.IceConnectionState.FAILED -> {
                                entry.iceDiagnosticState = PeerIceDiagnosticState.CHECKING
                                attemptIceRestart(entry, reason = "ice_failed")
                            }
                            PeerConnection.IceConnectionState.CLOSED -> {
                                if ((handshakeRetryCounts[remotePeerId] ?: 0) < MAX_HANDSHAKE_RETRIES) {
                                    entry.iceDiagnosticState = PeerIceDiagnosticState.CHECKING
                                    scheduleHandshakeWatchdog(remotePeerId)
                                } else {
                                    entry.retriesExhausted = true
                                    entry.iceDiagnosticState = PeerIceDiagnosticState.FAILED
                                }
                            }
                            PeerConnection.IceConnectionState.DISCONNECTED -> {
                                // Trigger seamless ICE restart on mobile network switches
                                entry.iceDiagnosticState = PeerIceDiagnosticState.CHECKING
                                attemptIceRestart(entry, reason = "ice_disconnected")
                            }
                            else -> {
                                entry.iceDiagnosticState = PeerIceDiagnosticState.CHECKING
                            }
                        }
                        publishDiagnosticsSnapshot()
                    }

                    override fun onConnectionChange(newState: PeerConnection.PeerConnectionState?) {
                        when (newState) {
                            PeerConnection.PeerConnectionState.DISCONNECTED -> {
                                entry.iceDiagnosticState = PeerIceDiagnosticState.CHECKING
                                attemptIceRestart(entry, reason = "pc_disconnected")
                                publishDiagnosticsSnapshot()
                            }
                            PeerConnection.PeerConnectionState.FAILED -> {
                                entry.iceDiagnosticState = PeerIceDiagnosticState.CHECKING
                                attemptIceRestart(entry, reason = "pc_failed")
                                publishDiagnosticsSnapshot()
                            }
                            PeerConnection.PeerConnectionState.CONNECTED -> {
                                entry.iceRestartAttempts = 0
                                entry.retriesExhausted = false
                            }
                            else -> Unit
                        }
                    }

                    override fun onTrack(transceiver: RtpTransceiver?) {
                        val rawTrack = transceiver?.receiver?.track() ?: return
                        if (rawTrack !is AudioTrack) {
                            // Strictly disable any video/non-audio tracks in audio rooms
                            runCatching {
                                rawTrack.setEnabled(false)
                                transceiver.setDirection(RtpTransceiver.RtpTransceiverDirection.INACTIVE)
                            }
                            return
                        }
                        onRemoteAudioTrackReady(entry, rawTrack)
                    }

                    override fun onAddTrack(receiver: RtpReceiver?, mediaStreams: Array<out MediaStream>?) {
                        val rawTrack = receiver?.track() ?: return
                        if (rawTrack !is AudioTrack) {
                            runCatching { rawTrack.setEnabled(false) }
                            return
                        }
                        onRemoteAudioTrackReady(entry, rawTrack)
                    }

                    override fun onSignalingChange(p0: PeerConnection.SignalingState?) {}
                    override fun onIceConnectionReceivingChange(p0: Boolean) {}
                    override fun onIceGatheringChange(p0: PeerConnection.IceGatheringState?) {}
                    override fun onIceCandidatesRemoved(p0: Array<out IceCandidate>?) {}
                    override fun onAddStream(p0: MediaStream?) {}
                    override fun onRemoveStream(p0: MediaStream?) {}
                    override fun onDataChannel(p0: DataChannel?) {}
                    override fun onRenegotiationNeeded() {}
                    override fun onSelectedCandidatePairChanged(event: CandidatePairChangeEvent?) {}
                }
            ) ?: return null

            val sendTrack = localAudioTrack
            if (sendTrack != null) {
                val sender = pc.addTrack(sendTrack, listOf("voiceclub-stream"))
                applyAudioBitrateCap(sender)
            } else {
                pc.addTransceiver(
                    MediaStreamTrack.MediaType.MEDIA_TYPE_AUDIO,
                    RtpTransceiver.RtpTransceiverInit(RtpTransceiver.RtpTransceiverDirection.RECV_ONLY)
                )
            }

            entry = PeerEntry(
                remotePeerId = remotePeerId,
                connectionId = connectionId,
                peerConnection = pc,
                meta = meta,
                retryAttempt = retryAttempt
            )
            peers[remotePeerId] = entry
            scheduleHandshakeWatchdog(remotePeerId)
            publishDiagnosticsSnapshot()
            return entry
        }
    }

    /**
     * Immediately enables and plays incoming remote AudioTrack in a main-immediate dispatch
     * (Android equivalent of autoplay/playsInline + microtask .play()).
     */
    private fun onRemoteAudioTrackReady(entry: PeerEntry, track: AudioTrack) {
        entry.remoteAudioTrack = track
        entry.hasRemoteAudioTrack = true
        applyRemoteTrackMutePolicy(entry)
        scope.launch(Dispatchers.Main.immediate) {
            if (audioContextState.value != AudioContextState.RUNNING && roomSessionActive) {
                routingController.activateForRoom()
            } else {
                routingController.applyLoudspeakerRouting()
            }
            applyRemoteTrackMutePolicy(entry)
            if (entry.iceDiagnosticState == PeerIceDiagnosticState.CONNECTED) {
                entry.retryJob?.cancel()
                entry.retryJob = null
                handshakeRetryCounts.remove(entry.remotePeerId)
                entry.retriesExhausted = false
            }
            publishDiagnosticsSnapshot()
        }
    }

    /**
     * Automatic 1.5-second silent handshake retry (up to 3 fast retries spaced 1.5s apart).
     * Only marks retriesExhausted=true (showing the manual "Reconnect Audio" button) if all 3 fail.
     */
    private fun scheduleHandshakeWatchdog(remotePeerId: String) {
        val entry = peers[remotePeerId] ?: return
        entry.retryJob?.cancel()
        entry.retryJob = scope.launch {
            delay(HANDSHAKE_RETRY_DELAY_MS)
            if (!isActive || !roomSessionActive) return@launch
            val current = peers[remotePeerId] ?: return@launch
            if (current !== entry) return@launch
            if (peerClient.status.value != PeerMeshStatus.OPEN) return@launch

            val expectAudio = current.meta.seatNumber in 1..12
            val healthy = current.iceDiagnosticState == PeerIceDiagnosticState.CONNECTED &&
                (current.hasRemoteAudioTrack || !expectAudio)
            if (healthy) {
                handshakeRetryCounts.remove(remotePeerId)
                current.retriesExhausted = false
                publishDiagnosticsSnapshot()
                return@launch
            }

            val nextAttempt = (handshakeRetryCounts[remotePeerId] ?: 0) + 1
            if (nextAttempt <= MAX_HANDSHAKE_RETRIES) {
                handshakeRetryCounts[remotePeerId] = nextAttempt
                val meta = current.meta
                val myPeerId = readyPeerIdRef.get().ifBlank { peerClient.localPeerId.value }
                if (myPeerId.isBlank()) return@launch

                // Close stalled PeerConnection cleanly and re-initiate fresh call in the background
                closePeerConnectionOnly(remotePeerId)
                val freshConnId = "mc_${myPeerId.takeLast(6)}_${remotePeerId.takeLast(6)}_r$nextAttempt"
                val freshEntry = createPeerConnectionEntry(
                    remotePeerId = remotePeerId,
                    meta = meta,
                    connectionId = freshConnId,
                    retryAttempt = nextAttempt
                ) ?: return@launch

                if (myPeerId > remotePeerId || nextAttempt >= 2) {
                    createAndSendOffer(freshEntry)
                } else {
                    peerClient.sendRenegotiationRequest(remotePeerId, activeLocalSeat)
                }
                publishDiagnosticsSnapshot()
            } else {
                current.retriesExhausted = true
                current.iceDiagnosticState = PeerIceDiagnosticState.FAILED
                publishDiagnosticsSnapshot()
            }
        }
    }

    /**
     * Triggers a seamless ICE restart (`pc.restartIce()`) when a connection enters DISCONNECTED
     * or FAILED (e.g., Wi-Fi -> mobile data switch), falling back to a full PeerConnection rebuild
     * via the watchdog only if ICE restart attempts are exhausted.
     */
    private fun attemptIceRestart(entry: PeerEntry, reason: String) {
        if (!roomSessionActive) return
        val now = System.currentTimeMillis()
        if (now - entry.lastIceRestartAtMs < ICE_RESTART_DEBOUNCE_MS) return

        if (entry.iceRestartAttempts < MAX_ICE_RESTART_ATTEMPTS) {
            entry.lastIceRestartAtMs = now
            entry.iceRestartAttempts += 1
            Log.i(VOICE_ENGINE_TAG, "Restarting ICE for ${entry.remotePeerId} (attempt ${entry.iceRestartAttempts}, reason=$reason)")
            runCatching { entry.peerConnection.restartIce() }
            createAndSendOffer(entry, iceRestart = true)
            scheduleHandshakeWatchdog(entry.remotePeerId)
        } else {
            scheduleHandshakeWatchdog(entry.remotePeerId)
        }
    }

    private fun createAndSendOffer(entry: PeerEntry, iceRestart: Boolean = false) {
        val now = System.currentTimeMillis()
        if (!iceRestart && entry.isNegotiating && now - entry.negotiationStartedAtMs < 2_000L) return
        entry.isNegotiating = true
        entry.negotiationStartedAtMs = now
        val constraints = MediaConstraints().apply {
            mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveAudio", "true"))
            mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveVideo", "false"))
            if (iceRestart) {
                mandatory.add(MediaConstraints.KeyValuePair("IceRestart", "true"))
            }
        }
        entry.peerConnection.createOffer(
            object : SdpObserver {
                override fun onCreateSuccess(desc: SessionDescription?) {
                    if (desc == null) {
                        entry.isNegotiating = false
                        return
                    }
                    val mungedSdp = mungeOpusSdp(desc.description, OPUS_TARGET_BITRATE_BPS)
                    val mungedDesc = SessionDescription(desc.type, mungedSdp)
                    entry.peerConnection.setLocalDescription(
                        object : SdpObserver {
                            override fun onSetSuccess() {
                                entry.isNegotiating = false
                                peerClient.sendOffer(
                                    dstPeerId = entry.remotePeerId,
                                    connectionId = entry.connectionId,
                                    sdp = mungedSdp,
                                    localSeat = activeLocalSeat,
                                    localUid = activeUid
                                )
                                scheduleHandshakeWatchdog(entry.remotePeerId)
                            }

                            override fun onSetFailure(err: String?) {
                                entry.isNegotiating = false
                                if ((handshakeRetryCounts[entry.remotePeerId] ?: 0) < MAX_HANDSHAKE_RETRIES) {
                                    entry.iceDiagnosticState = PeerIceDiagnosticState.CHECKING
                                    scheduleHandshakeWatchdog(entry.remotePeerId)
                                } else {
                                    entry.retriesExhausted = true
                                    entry.iceDiagnosticState = PeerIceDiagnosticState.FAILED
                                }
                                publishDiagnosticsSnapshot()
                            }

                            override fun onCreateSuccess(p0: SessionDescription?) {}
                            override fun onCreateFailure(p0: String?) {}
                        },
                        mungedDesc
                    )
                }

                override fun onCreateFailure(err: String?) {
                    entry.isNegotiating = false
                    if ((handshakeRetryCounts[entry.remotePeerId] ?: 0) < MAX_HANDSHAKE_RETRIES) {
                        entry.iceDiagnosticState = PeerIceDiagnosticState.CHECKING
                        scheduleHandshakeWatchdog(entry.remotePeerId)
                    } else {
                        entry.retriesExhausted = true
                        entry.iceDiagnosticState = PeerIceDiagnosticState.FAILED
                    }
                    publishDiagnosticsSnapshot()
                }

                override fun onSetSuccess() {}
                override fun onSetFailure(p0: String?) {}
            },
            constraints
        )
    }

    private fun handleRemoteOffer(
        fromPeerId: String,
        connectionId: String,
        sdp: String,
        remoteSeat: Int,
        remoteUid: String
    ) {
        if (!roomSessionActive) return
        val existing = peers[fromPeerId]
        val meta = desiredPeersMap[fromPeerId] ?: existing?.meta ?: DesiredRemotePeer(
            uid = remoteUid,
            peerId = fromPeerId,
            seatNumber = remoteSeat,
            displayName = if (remoteSeat in 1..12) "Mic #$remoteSeat" else "Listener"
        )
        val entry = existing ?: createPeerConnectionEntry(fromPeerId, meta, connectionId) ?: return
        if (remoteSeat in 1..12) {
            entry.meta = entry.meta.copy(seatNumber = remoteSeat)
        }

        // Glare handling: if both sent offers simultaneously, smaller peerId backs off (unless stalled)
        val myPeerId = peerClient.localPeerId.value
        val isStalledWithoutAudio = entry.iceDiagnosticState != PeerIceDiagnosticState.CONNECTED && !entry.hasRemoteAudioTrack
        if (entry.peerConnection.signalingState() == PeerConnection.SignalingState.HAVE_LOCAL_OFFER &&
            myPeerId > fromPeerId &&
            !isStalledWithoutAudio
        ) {
            return
        }
        entry.isNegotiating = false

        val mungedRemoteOffer = mungeOpusSdp(sdp, OPUS_TARGET_BITRATE_BPS)
        entry.peerConnection.setRemoteDescription(
            object : SdpObserver {
                override fun onSetSuccess() {
                    entry.remoteDescriptionSet = true
                    disableVideoTransceivers(entry.peerConnection)
                    drainPendingCandidates(entry)
                    val constraints = MediaConstraints().apply {
                        mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveAudio", "true"))
                        mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveVideo", "false"))
                    }
                    entry.peerConnection.createAnswer(
                        object : SdpObserver {
                            override fun onCreateSuccess(answerDesc: SessionDescription?) {
                                if (answerDesc == null) return
                                val mungedAnswerSdp = mungeOpusSdp(answerDesc.description, OPUS_TARGET_BITRATE_BPS)
                                val mungedAnswerDesc = SessionDescription(answerDesc.type, mungedAnswerSdp)
                                entry.peerConnection.setLocalDescription(
                                    object : SdpObserver {
                                        override fun onSetSuccess() {
                                            peerClient.sendAnswer(
                                                dstPeerId = fromPeerId,
                                                connectionId = entry.connectionId,
                                                sdp = mungedAnswerSdp,
                                                localSeat = activeLocalSeat
                                            )
                                            scheduleHandshakeWatchdog(fromPeerId)
                                        }

                                        override fun onSetFailure(p0: String?) {
                                            scheduleHandshakeWatchdog(fromPeerId)
                                        }
                                        override fun onCreateSuccess(p0: SessionDescription?) {}
                                        override fun onCreateFailure(p0: String?) {}
                                    },
                                    mungedAnswerDesc
                                )
                            }

                            override fun onCreateFailure(p0: String?) {
                                scheduleHandshakeWatchdog(fromPeerId)
                                publishDiagnosticsSnapshot()
                            }

                            override fun onSetSuccess() {}
                            override fun onSetFailure(p0: String?) {}
                        },
                        constraints
                    )
                }

                override fun onSetFailure(p0: String?) {
                    scheduleHandshakeWatchdog(fromPeerId)
                    publishDiagnosticsSnapshot()
                }

                override fun onCreateSuccess(p0: SessionDescription?) {}
                override fun onCreateFailure(p0: String?) {}
            },
            SessionDescription(SessionDescription.Type.OFFER, mungedRemoteOffer)
        )
    }

    private fun handleRemoteAnswer(fromPeerId: String, sdp: String, remoteSeat: Int) {
        val entry = peers[fromPeerId] ?: return
        if (remoteSeat in 1..12) {
            entry.meta = entry.meta.copy(seatNumber = remoteSeat)
        }
        // Ignore stale answers from prior retried connections
        if (entry.peerConnection.signalingState() != PeerConnection.SignalingState.HAVE_LOCAL_OFFER) {
            return
        }
        val mungedRemoteAnswer = mungeOpusSdp(sdp, OPUS_TARGET_BITRATE_BPS)
        entry.peerConnection.setRemoteDescription(
            object : SdpObserver {
                override fun onSetSuccess() {
                    entry.remoteDescriptionSet = true
                    disableVideoTransceivers(entry.peerConnection)
                    drainPendingCandidates(entry)
                }

                override fun onSetFailure(p0: String?) {
                    scheduleHandshakeWatchdog(fromPeerId)
                    publishDiagnosticsSnapshot()
                }

                override fun onCreateSuccess(p0: SessionDescription?) {}
                override fun onCreateFailure(p0: String?) {}
            },
            SessionDescription(SessionDescription.Type.ANSWER, mungedRemoteAnswer)
        )
    }

    private fun handleRemoteIceCandidate(
        fromPeerId: String,
        candidate: String,
        sdpMid: String,
        sdpMLineIndex: Int
    ) {
        val entry = peers[fromPeerId] ?: return
        val ice = IceCandidate(sdpMid, sdpMLineIndex, candidate)
        if (entry.remoteDescriptionSet) {
            runCatching { entry.peerConnection.addIceCandidate(ice) }
        } else {
            entry.pendingRemoteIceCandidates.add(ice)
        }
    }

    private fun drainPendingCandidates(entry: PeerEntry) {
        val list = entry.pendingRemoteIceCandidates.toList()
        entry.pendingRemoteIceCandidates.clear()
        list.forEach { ice ->
            runCatching { entry.peerConnection.addIceCandidate(ice) }
        }
    }

    private fun closePeerConnectionOnly(remotePeerId: String) {
        val removed = peers.remove(remotePeerId) ?: return
        removed.retryJob?.cancel()
        removed.retryJob = null
        runCatching { removed.peerConnection.close() }
        runCatching { removed.peerConnection.dispose() }
    }

    private fun closeAndRemovePeer(remotePeerId: String) {
        val removed = peers.remove(remotePeerId)
        if (removed != null) {
            removed.retryJob?.cancel()
            removed.retryJob = null
            val seat = removed.meta.seatNumber
            if (seat in 1..12 && seat != activeLocalSeat) {
                updateSeatRms(seat, 0f)
            }
            runCatching { removed.peerConnection.close() }
            runCatching { removed.peerConnection.dispose() }
            publishDiagnosticsSnapshot()
        }
    }

    private fun clearAllPeerConnections() {
        val keys = peers.keys.toList()
        keys.forEach { pid ->
            peerClient.sendLeave(pid)
            peers.remove(pid)?.let { entry ->
                entry.retryJob?.cancel()
                entry.retryJob = null
                runCatching { entry.peerConnection.close() }
                runCatching { entry.peerConnection.dispose() }
            }
        }
        publishDiagnosticsSnapshot()
    }

    private fun startStatsPolling() {
        if (statsPollingJob?.isActive == true) return
        statsPollingJob = scope.launch {
            while (isActive && roomSessionActive) {
                peers.values.forEach { entry ->
                    val seat = entry.meta.seatNumber
                    if (seat in 1..12 && entry.iceDiagnosticState == PeerIceDiagnosticState.CONNECTED) {
                        if (hostMutedSeats[seat] == true) {
                            updateSeatRms(seat, 0f)
                        } else {
                            entry.peerConnection.getStats(
                                RTCStatsCollectorCallback { report ->
                                    var maxLevel = 0f
                                    report.statsMap.values.forEach { stat ->
                                        val levelAny = stat.members["audioLevel"]
                                        val kind = (stat.members["kind"] ?: stat.members["mediaType"]) as? String
                                        if (levelAny is Number && (kind == null || kind == "audio")) {
                                            val raw = levelAny.toFloat().coerceIn(0f, 1f)
                                            val boosted = (sqrt(raw) * 1.45f).coerceIn(0f, 1f)
                                            if (boosted > maxLevel) maxLevel = boosted
                                        }
                                    }
                                    updateSeatRms(seat, maxLevel)
                                }
                            )
                        }
                    }
                }
                delay(120L)
            }
        }
    }

    private fun publishDiagnosticsSnapshot() {
        val diags = peers.values.associate { entry ->
            entry.remotePeerId to PeerIceDiagnostic(
                peerId = entry.remotePeerId,
                displayName = entry.meta.displayName,
                seatNumber = entry.meta.seatNumber,
                iceState = entry.iceDiagnosticState,
                retryAttempt = entry.retryAttempt,
                retriesExhausted = entry.retriesExhausted
            )
        }
        _peerIceDiagnostics.value = diags
        _connectedPeerSeats.value = diags.values
            .filter { it.iceState == PeerIceDiagnosticState.CONNECTED && it.seatNumber in 1..12 }
            .map { it.seatNumber }
            .toSet()

        val anyExhaustedPeer = diags.values.any {
            it.iceState == PeerIceDiagnosticState.FAILED && it.retriesExhausted
        }
        val showFallback = peerWsRetriesExhausted || anyExhaustedPeer
        _showManualReconnect.value = showFallback
        _isAutoRetrying.value = !showFallback && (
            peerWsRetryCount > 0 || diags.values.any {
                it.retryAttempt > 0 && it.iceState != PeerIceDiagnosticState.CONNECTED
            }
        )
    }

    private fun applyRemoteTrackMutePolicy(entry: PeerEntry) {
        val shouldPlay = !speakerMuted.get() && !isSeatHostMuted(entry.meta.seatNumber)
        entry.remoteAudioTrack?.let { track ->
            runCatching {
                track.setEnabled(shouldPlay)
                track.setVolume(if (shouldPlay) 1.0 else 0.0)
            }
        }
    }

    private fun applyTrackMuteState(muted: Boolean) {
        runCatching { localAudioTrack?.setEnabled(!muted) }
        runCatching { audioDeviceModule?.setMicrophoneMute(muted) }
    }

    fun setMicBlocked() {
        val prevSeat = activeLocalSeat
        activeLocalSeat = -1
        if (prevSeat in 1..12) {
            updateSeatRms(prevSeat, 0f)
        }
        detachLocalAudioTrackToRecvOnly()
        _micStatus.value = MicLiveStatus.MIC_BLOCKED
    }

    fun setLocalMonitorEnabled(enabled: Boolean) {
        _localMonitorEnabled.value = enabled
    }

    fun setSpeakerMuted(muted: Boolean) {
        speakerMuted.set(muted)
        sfx.setSpeakerMuted(muted)
        spatialMixer.setSpeakerMuted(muted)
        peers.values.forEach { applyRemoteTrackMutePolicy(it) }
    }

    fun updateListenerOrbit(yaw: Float, pitch: Float) {
        spatialMixer.updateListenerOrientation(yaw, pitch)
    }

    fun setSeatHostMuted(seatNumber: Int, muted: Boolean) {
        if (muted) hostMutedSeats[seatNumber] = true else hostMutedSeats.remove(seatNumber)
        spatialMixer.setSeatHostMuted(seatNumber, muted)
        if (seatNumber == activeLocalSeat) {
            val effective = localMuted.get() || muted
            applyTrackMuteState(effective)
            _micStatus.value = if (effective) MicLiveStatus.MUTED else MicLiveStatus.LIVE_MIC_ON
        }
        if (muted) {
            updateSeatRms(seatNumber, 0f)
        }
        peers.values.filter { it.meta.seatNumber == seatNumber }.forEach { applyRemoteTrackMutePolicy(it) }
    }

    fun isSeatHostMuted(seatNumber: Int): Boolean =
        seatNumber in 1..12 && hostMutedSeats[seatNumber] == true

    fun setLocalMuted(muted: Boolean) {
        localMuted.set(muted)
        if (activeLocalSeat > 0) {
            val effective = muted || isSeatHostMuted(activeLocalSeat)
            applyTrackMuteState(effective)
            _micStatus.value = if (effective) MicLiveStatus.MUTED else MicLiveStatus.LIVE_MIC_ON
            if (effective) {
                updateSeatRms(activeLocalSeat, 0f)
            }
        }
    }

    private fun updateSeatRms(seatNumber: Int, rawLevel: Float) {
        val prev = smoothedRmsBySeat[seatNumber] ?: 0f
        val alpha = if (rawLevel > prev) 0.48f else 0.22f
        val next = (prev + (rawLevel - prev) * alpha).coerceIn(0f, 1f)
        smoothedRmsBySeat[seatNumber] = if (next < 0.01f) 0f else next
        _seatRmsLevels.value = smoothedRmsBySeat.toMap()
    }

    private fun computePcmBytesRms(bytes: ByteArray): Float {
        if (bytes.size < 2) return 0f
        val shortCount = bytes.size / 2
        val sb = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
        var sumSq = 0.0
        for (i in 0 until shortCount) {
            val norm = sb.get(i) / 32768.0
            sumSq += norm * norm
        }
        val rms = sqrt(sumSq / shortCount).toFloat()
        return (rms * 5.6f).coerceIn(0f, 1f)
    }

    fun releaseAll() {
        stopRoomAudioSession()
        sfx.release()
        synchronized(peerLock) {
            runCatching { peerConnectionFactory?.dispose() }
            runCatching { audioDeviceModule?.release() }
            peerConnectionFactory = null
            audioDeviceModule = null
        }
        scope.cancel()
    }
}
