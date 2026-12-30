package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioDeviceInfo
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class AudioContextState {
    RUNNING,
    SUSPENDED
}

/**
 * Manages Android loudspeaker routing (preventing silent earpiece routing on VoIP tracks)
 * and system AudioFocus so room listeners and speakers hear audio immediately on room entry
 * or after tapping the "Tap to Enable Sound" banner.
 */
class AudioRoutingController(context: Context) {

    private val appContext = context.applicationContext
    private val audioManager: AudioManager by lazy {
        appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    }

    private val _audioContextState = MutableStateFlow(AudioContextState.SUSPENDED)
    val audioContextState: StateFlow<AudioContextState> = _audioContextState.asStateFlow()

    private var focusRequest: AudioFocusRequest? = null
    private var previousAudioMode: Int = AudioManager.MODE_NORMAL
    private var sessionActive: Boolean = false

    private val focusChangeListener = AudioManager.OnAudioFocusChangeListener { focusChange ->
        when (focusChange) {
            AudioManager.AUDIOFOCUS_GAIN,
            AudioManager.AUDIOFOCUS_GAIN_TRANSIENT -> {
                applyLoudspeakerRouting()
                _audioContextState.value = AudioContextState.RUNNING
            }
            AudioManager.AUDIOFOCUS_LOSS,
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                _audioContextState.value = AudioContextState.SUSPENDED
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                // Keep live voice running smoothly without suspending the room
                _audioContextState.value = AudioContextState.RUNNING
            }
        }
    }

    /**
     * Activates communication audio mode, requests audio focus, and routes voice playback
     * to loudspeaker (unless a wired/Bluetooth headset is connected).
     */
    fun activateForRoom(): Boolean {
        if (!sessionActive) {
            previousAudioMode = runCatching { audioManager.mode }.getOrDefault(AudioManager.MODE_NORMAL)
            sessionActive = true
        }

        runCatching {
            audioManager.mode = AudioManager.MODE_IN_COMMUNICATION
        }

        val granted = requestAudioFocusInternal()
        applyLoudspeakerRouting()

        _audioContextState.value = if (granted) AudioContextState.RUNNING else AudioContextState.SUSPENDED
        return granted
    }

    fun applyLoudspeakerRouting() {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val devices = audioManager.availableCommunicationDevices
                val headset = devices.firstOrNull { d ->
                    d.type == AudioDeviceInfo.TYPE_BLE_HEADSET ||
                        d.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO ||
                        d.type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
                        d.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
                        d.type == AudioDeviceInfo.TYPE_USB_HEADSET
                }
                val speaker = devices.firstOrNull { it.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER }
                val target = headset ?: speaker
                if (target != null && audioManager.communicationDevice?.id != target.id) {
                    audioManager.setCommunicationDevice(target)
                }
            } else {
                @Suppress("DEPRECATION")
                val hasExternal = audioManager.isWiredHeadsetOn || audioManager.isBluetoothScoOn
                @Suppress("DEPRECATION")
                audioManager.isSpeakerphoneOn = !hasExternal
            }
        }
    }

    private fun requestAudioFocusInternal(): Boolean {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val req = focusRequest ?: AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    .setAcceptsDelayedFocusGain(true)
                    .setOnAudioFocusChangeListener(focusChangeListener)
                    .build()
                    .also { focusRequest = it }
                audioManager.requestAudioFocus(req) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
            } else {
                @Suppress("DEPRECATION")
                audioManager.requestAudioFocus(
                    focusChangeListener,
                    AudioManager.STREAM_VOICE_CALL,
                    AudioManager.AUDIOFOCUS_GAIN
                ) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
            }
        }.getOrDefault(false)
    }

    fun deactivate() {
        if (!sessionActive) {
            _audioContextState.value = AudioContextState.SUSPENDED
            return
        }
        sessionActive = false
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                audioManager.clearCommunicationDevice()
            } else {
                @Suppress("DEPRECATION")
                audioManager.isSpeakerphoneOn = false
            }
        }
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                focusRequest?.let { audioManager.abandonAudioFocusRequest(it) }
            } else {
                @Suppress("DEPRECATION")
                audioManager.abandonAudioFocus(focusChangeListener)
            }
        }
        runCatching {
            audioManager.mode = AudioManager.MODE_NORMAL
        }
        previousAudioMode = AudioManager.MODE_NORMAL
        _audioContextState.value = AudioContextState.SUSPENDED
    }
}
