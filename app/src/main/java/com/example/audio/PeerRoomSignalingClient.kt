package com.example.audio

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONObject
import java.util.UUID
import java.util.concurrent.TimeUnit

enum class PeerMeshStatus {
    DISCONNECTED,
    CONNECTING,
    OPEN,
    ERROR
}

data class PeerSignalingCallbacks(
    val onOpen: (peerId: String) -> Unit,
    val onOffer: (fromPeerId: String, connectionId: String, sdp: String, remoteSeat: Int, remoteUid: String) -> Unit,
    val onAnswer: (fromPeerId: String, connectionId: String, sdp: String, remoteSeat: Int) -> Unit,
    val onCandidate: (fromPeerId: String, connectionId: String, candidate: String, sdpMid: String, sdpMLineIndex: Int) -> Unit,
    val onRenegotiateRequested: (fromPeerId: String, remoteSeat: Int) -> Unit,
    val onPeerLeave: (fromPeerId: String) -> Unit,
    val onError: (reason: String) -> Unit
)

/**
 * PeerJS Cloud WebSocket signaling client using unique per-session peer IDs:
 *   vc-<roomId>-<uid>-<base36timestamp><rand>
 *
 * Exchanges standard WebRTC SDP offers, answers, and ICE candidates compatible with PeerJS 1.x
 * clients across Android native and browser peers.
 */
class PeerRoomSignalingClient(
    private val callbacks: PeerSignalingCallbacks
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .pingInterval(12, TimeUnit.SECONDS)
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(0, TimeUnit.MILLISECONDS)
            .retryOnConnectionFailure(true)
            .build()
    }

    private val _status = MutableStateFlow(PeerMeshStatus.DISCONNECTED)
    val status: StateFlow<PeerMeshStatus> = _status.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _localPeerId = MutableStateFlow("")
    val localPeerId: StateFlow<String> = _localPeerId.asStateFlow()

    @Volatile
    private var webSocket: WebSocket? = null
    private var heartbeatJob: Job? = null

    @Volatile
    private var activeSessionToken: String = ""

    fun generateSessionPeerId(roomId: String, uid: String): String {
        val cleanRoom = roomId.filter { it.isLetterOrDigit() || it == '_' || it == '-' }.take(14).ifBlank { "room" }
        val cleanUid = uid.filter { it.isLetterOrDigit() || it == '_' || it == '-' }.take(12).ifBlank { "user" }
        val ts = System.currentTimeMillis().toString(36)
        val suffix = UUID.randomUUID().toString().replace("-", "").take(4)
        return "vc-$cleanRoom-$cleanUid-$ts$suffix"
    }

    fun connectSession(roomId: String, uid: String): String {
        disconnect()
        val peerId = generateSessionPeerId(roomId, uid)
        val token = UUID.randomUUID().toString().replace("-", "").take(14)
        activeSessionToken = token
        _localPeerId.value = peerId
        _errorMessage.value = null
        _status.value = PeerMeshStatus.CONNECTING

        val url = "wss://0.peerjs.com/peerjs?key=peerjs&id=$peerId&token=$token"
        val request = Request.Builder().url(url).build()

        try {
            webSocket = httpClient.newWebSocket(request, object : WebSocketListener() {
                override fun onOpen(ws: WebSocket, response: Response) {
                    if (activeSessionToken != token) {
                        ws.close(1000, "Stale session")
                        return
                    }
                    startHeartbeat(ws, token)
                }

                override fun onMessage(ws: WebSocket, text: String) {
                    if (activeSessionToken != token) return
                    handleSignalingMessage(text, peerId)
                }

                override fun onFailure(ws: WebSocket, t: Throwable, response: Response?) {
                    if (activeSessionToken != token) return
                    val reason = (t.message ?: response?.message ?: "Socket error").take(42)
                    _errorMessage.value = reason
                    _status.value = PeerMeshStatus.ERROR
                    callbacks.onError(reason)
                }

                override fun onClosed(ws: WebSocket, code: Int, reason: String) {
                    if (activeSessionToken != token) return
                    if (_status.value != PeerMeshStatus.ERROR) {
                        _status.value = PeerMeshStatus.DISCONNECTED
                    }
                }
            })
        } catch (t: Throwable) {
            val reason = (t.message ?: "Connect failed").take(42)
            _errorMessage.value = reason
            _status.value = PeerMeshStatus.ERROR
            callbacks.onError(reason)
        }
        return peerId
    }

    private fun startHeartbeat(ws: WebSocket, token: String) {
        heartbeatJob?.cancel()
        heartbeatJob = scope.launch {
            while (isActive && activeSessionToken == token) {
                delay(10_000L)
                try {
                    ws.send("""{"type":"HEARTBEAT"}""")
                } catch (_: Throwable) {
                    break
                }
            }
        }
    }

    fun sendOffer(
        dstPeerId: String,
        connectionId: String,
        sdp: String,
        localSeat: Int,
        localUid: String
    ) {
        val src = _localPeerId.value
        val ws = webSocket ?: return
        if (src.isBlank() || dstPeerId.isBlank()) return
        val msg = JSONObject().apply {
            put("type", "OFFER")
            put("src", src)
            put("dst", dstPeerId)
            put(
                "payload",
                JSONObject().apply {
                    put("type", "media")
                    put("connectionId", connectionId)
                    put("serialization", "binary")
                    put(
                        "sdp",
                        JSONObject().apply {
                            put("type", "offer")
                            put("sdp", sdp)
                        }
                    )
                    put(
                        "metadata",
                        JSONObject().apply {
                            put("seat", localSeat)
                            put("uid", localUid)
                        }
                    )
                }
            )
        }
        runCatching { ws.send(msg.toString()) }
    }

    fun sendAnswer(
        dstPeerId: String,
        connectionId: String,
        sdp: String,
        localSeat: Int
    ) {
        val src = _localPeerId.value
        val ws = webSocket ?: return
        if (src.isBlank() || dstPeerId.isBlank()) return
        val msg = JSONObject().apply {
            put("type", "ANSWER")
            put("src", src)
            put("dst", dstPeerId)
            put(
                "payload",
                JSONObject().apply {
                    put("type", "media")
                    put("connectionId", connectionId)
                    put("browser", "Android")
                    put(
                        "sdp",
                        JSONObject().apply {
                            put("type", "answer")
                            put("sdp", sdp)
                        }
                    )
                    put(
                        "metadata",
                        JSONObject().apply {
                            put("seat", localSeat)
                        }
                    )
                }
            )
        }
        runCatching { ws.send(msg.toString()) }
    }

    fun sendCandidate(
        dstPeerId: String,
        connectionId: String,
        candidate: String,
        sdpMid: String,
        sdpMLineIndex: Int
    ) {
        val src = _localPeerId.value
        val ws = webSocket ?: return
        if (src.isBlank() || dstPeerId.isBlank()) return
        val msg = JSONObject().apply {
            put("type", "CANDIDATE")
            put("src", src)
            put("dst", dstPeerId)
            put(
                "payload",
                JSONObject().apply {
                    put("type", "media")
                    put("connectionId", connectionId)
                    put(
                        "candidate",
                        JSONObject().apply {
                            put("candidate", candidate)
                            put("sdpMid", sdpMid)
                            put("sdpMLineIndex", sdpMLineIndex)
                        }
                    )
                }
            )
        }
        runCatching { ws.send(msg.toString()) }
    }

    fun sendRenegotiationRequest(dstPeerId: String, localSeat: Int) {
        val src = _localPeerId.value
        val ws = webSocket ?: return
        if (src.isBlank() || dstPeerId.isBlank()) return
        val msg = JSONObject().apply {
            put("type", "CANDIDATE")
            put("src", src)
            put("dst", dstPeerId)
            put(
                "payload",
                JSONObject().apply {
                    put("control", "RENEGOTIATE")
                    put("seat", localSeat)
                }
            )
        }
        runCatching { ws.send(msg.toString()) }
    }

    fun sendLeave(dstPeerId: String) {
        val src = _localPeerId.value
        val ws = webSocket ?: return
        if (src.isBlank() || dstPeerId.isBlank()) return
        val msg = JSONObject().apply {
            put("type", "LEAVE")
            put("src", src)
            put("dst", dstPeerId)
        }
        runCatching { ws.send(msg.toString()) }
    }

    private fun handleSignalingMessage(raw: String, currentPeerId: String) {
        try {
            val json = JSONObject(raw)
            val type = json.optString("type")
            val src = json.optString("src")
            val payload = json.optJSONObject("payload")

            when (type) {
                "OPEN" -> {
                    _errorMessage.value = null
                    _status.value = PeerMeshStatus.OPEN
                    callbacks.onOpen(currentPeerId)
                }

                "ERROR", "ID-TAKEN", "INVALID-KEY" -> {
                    val reason = payload?.optString("msg")?.takeIf { it.isNotBlank() } ?: type
                    val shortReason = reason.take(42)
                    _errorMessage.value = shortReason
                    _status.value = PeerMeshStatus.ERROR
                    callbacks.onError(shortReason)
                }

                "OFFER" -> {
                    if (src.isBlank() || payload == null) return
                    val sdpObj = payload.optJSONObject("sdp") ?: return
                    val sdp = sdpObj.optString("sdp")
                    if (sdp.isBlank()) return
                    val connectionId = payload.optString("connectionId").ifBlank { "mc_${src.takeLast(8)}" }
                    val meta = payload.optJSONObject("metadata")
                    val seat = meta?.optInt("seat", -1) ?: -1
                    val remoteUid = meta?.optString("uid").orEmpty()
                    callbacks.onOffer(src, connectionId, sdp, seat, remoteUid)
                }

                "ANSWER" -> {
                    if (src.isBlank() || payload == null) return
                    val sdpObj = payload.optJSONObject("sdp") ?: return
                    val sdp = sdpObj.optString("sdp")
                    if (sdp.isBlank()) return
                    val connectionId = payload.optString("connectionId").ifBlank { "mc_${src.takeLast(8)}" }
                    val meta = payload.optJSONObject("metadata")
                    val seat = meta?.optInt("seat", -1) ?: -1
                    callbacks.onAnswer(src, connectionId, sdp, seat)
                }

                "CANDIDATE" -> {
                    if (src.isBlank() || payload == null) return
                    if (payload.optString("control") == "RENEGOTIATE") {
                        val seat = payload.optInt("seat", -1)
                        callbacks.onRenegotiateRequested(src, seat)
                        return
                    }
                    val candObj = payload.optJSONObject("candidate") ?: return
                    val candidateStr = candObj.optString("candidate")
                    if (candidateStr.isBlank()) return
                    val sdpMid = candObj.optString("sdpMid", "0")
                    val sdpMLineIndex = candObj.optInt("sdpMLineIndex", 0)
                    val connectionId = payload.optString("connectionId")
                    callbacks.onCandidate(src, connectionId, candidateStr, sdpMid, sdpMLineIndex)
                }

                "LEAVE" -> {
                    if (src.isNotBlank()) {
                        callbacks.onPeerLeave(src)
                    }
                }
            }
        } catch (_: Throwable) {
        }
    }

    fun disconnect() {
        activeSessionToken = ""
        heartbeatJob?.cancel()
        heartbeatJob = null
        try {
            webSocket?.close(1000, "Session closed")
        } catch (_: Throwable) {
        }
        webSocket = null
        _localPeerId.value = ""
        _errorMessage.value = null
        _status.value = PeerMeshStatus.DISCONNECTED
    }
}
