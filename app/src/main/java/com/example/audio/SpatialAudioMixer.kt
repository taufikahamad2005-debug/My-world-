package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * 3D HRTF-inspired Stereo Spatial Audio Mixer synced directly to the 10 amphitheater seat
 * world coordinates and the interactive 3D stage camera orbit (yaw & pitch).
 */
class SpatialAudioMixer(private val sampleRate: Int = 16000) {

    @Volatile
    private var listenerYaw: Float = 0f

    @Volatile
    private var listenerPitch: Float = 0.24f

    private val speakerMuted = AtomicBoolean(false)
    private val hostMutedSeats = ConcurrentHashMap<Int, Boolean>()

    @Volatile
    private var stereoTrack: AudioTrack? = null
    private val trackLock = Any()

    fun updateListenerOrientation(yaw: Float, pitch: Float) {
        listenerYaw = yaw
        listenerPitch = pitch
    }

    fun setSpeakerMuted(muted: Boolean) {
        speakerMuted.set(muted)
    }

    fun setSeatHostMuted(seatNumber: Int, muted: Boolean) {
        if (muted) hostMutedSeats[seatNumber] = true else hostMutedSeats.remove(seatNumber)
    }

    fun isSeatHostMuted(seatNumber: Int): Boolean = hostMutedSeats[seatNumber] == true

    /**
     * Computes HRTF-inspired left/right stereo gain & inverse-distance attenuation for a seat
     * based on its exact 3D world position rotated by the current 3D orbit camera yaw.
     */
    fun computeStereoGains(seatNumber: Int): Pair<Float, Float> {
        if (speakerMuted.get() || hostMutedSeats[seatNumber] == true) return 0f to 0f

        val world = StageSpatialGeometry.seatWorldPosition(seatNumber - 1)
        // Rotate seat position into listener head-space matching Stage3DEngine orbit transform
        val cosY = cos(listenerYaw)
        val sinY = sin(listenerYaw)
        val rx = world.x * cosY - world.z * sinY
        val rz = world.x * sinY + world.z * cosY

        val listenerZ = 4.6f
        val dz = (listenerZ - rz).coerceAtLeast(0.65f)
        val dist = sqrt(rx * rx + world.y * world.y + dz * dz).coerceAtLeast(1.0f)

        // Inverse-distance attenuation (refDistance = 2.6, rolloff = 1.0)
        val refDist = 2.6f
        val distanceGain = (refDist / (refDist + (dist - refDist).coerceAtLeast(0f))).coerceIn(0.28f, 1.0f)

        // Equal-power stereo panning (-1 = hard left, +1 = hard right)
        val pan = (rx / 3.1f).coerceIn(-1f, 1f)
        val angle = (pan + 1f) * (PI.toFloat() / 4f) // 0..pi/2
        val leftGain = cos(angle) * distanceGain
        val rightGain = sin(angle) * distanceGain
        return leftGain to rightGain
    }

    fun startOutput() {
        synchronized(trackLock) {
            if (stereoTrack != null) return
            try {
                val minBuf = AudioTrack.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_STEREO,
                    AudioFormat.ENCODING_PCM_16BIT
                ).coerceAtLeast(2048)

                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuf * 2)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()

                if (track.state == AudioTrack.STATE_INITIALIZED) {
                    track.play()
                    stereoTrack = track
                } else {
                    track.release()
                }
            } catch (_: Throwable) {
                stereoTrack = null
            }
        }
    }

    /**
     * Spatializes a mono 16-bit PCM voice buffer for [seatNumber] into interleaved stereo PCM
     * and plays it through the spatial AudioTrack.
     */
    fun playSpatialVoiceFrame(
        seatNumber: Int,
        monoPcm: ShortArray,
        sampleCount: Int,
        extraGain: Float = 1.0f
    ) {
        if (sampleCount <= 0 || speakerMuted.get() || hostMutedSeats[seatNumber] == true) return
        val track = stereoTrack ?: return

        val (lGain, rGain) = computeStereoGains(seatNumber)
        val lg = lGain * extraGain
        val rg = rGain * extraGain
        if (lg <= 0.001f && rg <= 0.001f) return

        val stereo = ShortArray(sampleCount * 2)
        for (i in 0 until sampleCount) {
            val s = monoPcm[i].toFloat()
            stereo[i * 2] = (s * lg).toInt().coerceIn(-32767, 32767).toShort()
            stereo[i * 2 + 1] = (s * rg).toInt().coerceIn(-32767, 32767).toShort()
        }
        try {
            track.write(stereo, 0, stereo.size, AudioTrack.WRITE_NON_BLOCKING)
        } catch (_: Throwable) {
        }
    }

    fun stopOutput() {
        synchronized(trackLock) {
            try {
                stereoTrack?.pause()
                stereoTrack?.flush()
                stereoTrack?.stop()
                stereoTrack?.release()
            } catch (_: Throwable) {
            } finally {
                stereoTrack = null
            }
        }
    }
}
