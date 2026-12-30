package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Real-time synthesized PCM sound effects engine (zero external MP3/WAV files).
 * Produces crisp chimes, mechanical clicks, gift sparkle arpeggios, and 3D wheel ticks/fanfares.
 */
class SoundEffectsSynthesizer {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val speakerMuted = AtomicBoolean(false)
    private val sampleRate = 24000

    private val seatHopPcm: ShortArray by lazy { synthesizeSeatHopChime() }
    private val lockPcm: ShortArray by lazy { synthesizeLockClick(locked = true) }
    private val unlockPcm: ShortArray by lazy { synthesizeLockClick(locked = false) }
    private val giftSparklePcm: ShortArray by lazy { synthesizeGiftSparkleArpeggio() }
    private val wheelTickPcm: ShortArray by lazy { synthesizeWheelTick() }
    private val wheelWinPcm: ShortArray by lazy { synthesizeWheelWinChime() }
    private val svipFanfarePcm: ShortArray by lazy { synthesizeSvipFanfare() }
    private val nobleGrandChimePcm: ShortArray by lazy { synthesizeNobleGrandChime() }
    private val megaTakeoverFanfarePcm: ShortArray by lazy { synthesizeMegaTakeoverFanfare() }
    private val luxuryCarRevPcm: ShortArray by lazy { synthesizeLuxuryCarRev() }
    private val phoenixFlameSwooshPcm: ShortArray by lazy { synthesizePhoenixFlameSwoosh() }
    private val emperorThroneFanfarePcm: ShortArray by lazy { synthesizeEmperorThroneFanfare() }
    private val goldenCoinChimePcm: ShortArray by lazy { synthesizeGoldenCoinChime() }

    fun setSpeakerMuted(muted: Boolean) {
        speakerMuted.set(muted)
    }

    fun playSeatHopChime() = playBufferAsync(seatHopPcm, gain = 0.72f)

    fun playLockClick(locked: Boolean) = playBufferAsync(if (locked) lockPcm else unlockPcm, gain = 0.65f)

    fun playGiftSparkleArpeggio() = playBufferAsync(giftSparklePcm, gain = 0.78f)

    fun playSvipFanfare() = playBufferAsync(svipFanfarePcm, gain = 0.86f)

    fun playLuxuryCarRev() = playBufferAsync(luxuryCarRevPcm, gain = 0.88f)

    fun playPhoenixFlameSwoosh() = playBufferAsync(phoenixFlameSwooshPcm, gain = 0.90f)

    fun playEmperorThroneFanfare() = playBufferAsync(emperorThroneFanfarePcm, gain = 0.96f)

    private val svipEntryPcmCache = java.util.concurrent.ConcurrentHashMap<Int, ShortArray>()

    fun playSvipEntrySound(level: Int) {
        val tier = level.coerceIn(1, 10)
        val gain = (0.78f + tier * 0.018f).coerceAtMost(0.96f)
        scope.launch {
            val pcm = svipEntryPcmCache.getOrPut(tier) {
                SvipEntryAudioSynthesizer.synthesizeForLevel(tier)
            }
            playBufferAsync(pcm, gain = gain)
        }
    }

    fun playNobleGrandChime() = playBufferAsync(nobleGrandChimePcm, gain = 0.90f)

    fun playMegaTakeoverFanfare() = playBufferAsync(megaTakeoverFanfarePcm, gain = 0.94f)

    fun playWheelTick() = playBufferAsync(wheelTickPcm, gain = 0.48f)

    fun playWheelWinChime() = playBufferAsync(wheelWinPcm, gain = 0.85f)

    fun playGoldenCoinChime() = playBufferAsync(goldenCoinChimePcm, gain = 0.88f)

    fun release() {
        scope.cancel()
    }

    private fun playBufferAsync(samples: ShortArray, gain: Float) {
        if (speakerMuted.get() || samples.isEmpty()) return
        scope.launch {
            var track: AudioTrack? = null
            try {
                val byteCount = samples.size * 2
                track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(byteCount.coerceAtLeast(1024))
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                if (track.state == AudioTrack.STATE_INITIALIZED) {
                    track.setVolume(gain)
                    track.write(samples, 0, samples.size)
                    track.play()
                    val durationMs = ((samples.size.toFloat() / sampleRate) * 1000f).toLong() + 45L
                    kotlinx.coroutines.delay(durationMs)
                    track.stop()
                }
            } catch (_: Throwable) {
                // Gracefully ignore if emulator/device audio sink is momentarily unavailable
            } finally {
                try {
                    track?.release()
                } catch (_: Throwable) {
                }
            }
        }
    }

    private fun synthesizeSeatHopChime(): ShortArray {
        val durationSec = 0.26f
        val count = (sampleRate * durationSec).toInt()
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toFloat() / sampleRate
            // Rising warm bell interval: C5 (523Hz) -> G5 (784Hz)
            val note1 = sin(2.0 * PI * 523.25 * t) * exp(-t * 14.0)
            val note2 = if (t > 0.06f) {
                val t2 = t - 0.06f
                sin(2.0 * PI * 783.99 * t2) * exp(-t2 * 12.0) +
                    0.35 * sin(2.0 * PI * 1567.98 * t2) * exp(-t2 * 18.0)
            } else 0.0
            val sample = ((note1 * 0.55 + note2 * 0.65) * 18000.0).toInt().coerceIn(-32767, 32767)
            out[i] = sample.toShort()
        }
        return out
    }

    private fun synthesizeLockClick(locked: Boolean): ShortArray {
        val durationSec = 0.09f
        val count = (sampleRate * durationSec).toInt()
        val out = ShortArray(count)
        val f1 = if (locked) 620.0 else 860.0
        val f2 = if (locked) 410.0 else 1180.0
        for (i in 0 until count) {
            val t = i.toFloat() / sampleRate
            val click1 = sin(2.0 * PI * f1 * t) * exp(-t * 68.0)
            val click2 = if (t > 0.028f) {
                val t2 = t - 0.028f
                sin(2.0 * PI * f2 * t2) * exp(-t2 * 64.0)
            } else 0.0
            val sample = ((click1 * 0.7 + click2 * 0.8) * 19000.0).toInt().coerceIn(-32767, 32767)
            out[i] = sample.toShort()
        }
        return out
    }

    private fun synthesizeGiftSparkleArpeggio(): ShortArray {
        val durationSec = 0.52f
        val count = (sampleRate * durationSec).toInt()
        val out = ShortArray(count)
        val notes = doubleArrayOf(659.25, 830.61, 987.77, 1318.51, 1661.22) // E5 G#5 B5 E6 G#6
        for (i in 0 until count) {
            val t = i.toFloat() / sampleRate
            var mix = 0.0
            notes.forEachIndexed { idx, freq ->
                val onset = idx * 0.062f
                if (t >= onset) {
                    val dt = t - onset
                    val env = exp(-dt * 9.5) * (1.0 - exp(-dt * 180.0))
                    mix += (sin(2.0 * PI * freq * dt) + 0.3 * sin(2.0 * PI * freq * 2.0 * dt)) * env
                }
            }
            val sample = (mix * 8500.0).toInt().coerceIn(-32767, 32767)
            out[i] = sample.toShort()
        }
        return out
    }

    private fun synthesizeWheelTick(): ShortArray {
        val durationSec = 0.032f
        val count = (sampleRate * durationSec).toInt()
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toFloat() / sampleRate
            val env = exp(-t * 140.0)
            val tone = sin(2.0 * PI * 1420.0 * t) + 0.5 * sin(2.0 * PI * 2840.0 * t)
            out[i] = (tone * env * 14500.0).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun synthesizeWheelWinChime(): ShortArray {
        val durationSec = 0.72f
        val count = (sampleRate * durationSec).toInt()
        val out = ShortArray(count)
        val chord = doubleArrayOf(523.25, 659.25, 783.99, 1046.50, 1318.51) // C5 E5 G5 C6 E6
        for (i in 0 until count) {
            val t = i.toFloat() / sampleRate
            var mix = 0.0
            chord.forEachIndexed { idx, freq ->
                val onset = idx * 0.075f
                if (t >= onset) {
                    val dt = t - onset
                    val env = exp(-dt * 5.2) * (1.0 - exp(-dt * 120.0))
                    mix += (sin(2.0 * PI * freq * dt) + 0.25 * sin(2.0 * PI * freq * 2.0 * dt)) * env
                }
            }
            out[i] = (mix * 9000.0).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun synthesizeGoldenCoinChime(): ShortArray {
        val durationSec = 0.56f
        val count = (sampleRate * durationSec).toInt()
        val out = ShortArray(count)
        // Two bright metallic gold coin clinks + ascending diamond sparkle overtone
        val hits = doubleArrayOf(987.77, 1318.51, 1975.53, 2637.02) // B5 E6 B6 E7
        val onsets = floatArrayOf(0.0f, 0.085f, 0.165f, 0.245f)
        for (i in 0 until count) {
            val t = i.toFloat() / sampleRate
            var mix = 0.0
            hits.forEachIndexed { idx, freq ->
                val onset = onsets[idx]
                if (t >= onset) {
                    val dt = t - onset
                    val env = exp(-dt * 8.8) * (1.0 - exp(-dt * 240.0))
                    mix += (sin(2.0 * PI * freq * dt) + 0.35 * sin(2.0 * PI * freq * 2.0 * dt)) * env
                }
            }
            out[i] = (mix * 8600.0).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun synthesizeSvipFanfare(): ShortArray {
        val durationSec = 1.45f
        val count = (sampleRate * durationSec).toInt()
        val out = ShortArray(count)
        // Bright SVIP brass/crystal fanfare: G4 -> C5 -> E5 -> G5 -> C6 chord shimmer
        val freqs = doubleArrayOf(392.00, 523.25, 659.25, 783.99, 1046.50, 1567.98)
        val onsets = floatArrayOf(0.00f, 0.11f, 0.22f, 0.34f, 0.48f, 0.56f)
        for (i in 0 until count) {
            val t = i.toFloat() / sampleRate
            var mix = 0.0
            for (n in freqs.indices) {
                val onset = onsets[n]
                if (t >= onset) {
                    val dt = t - onset
                    val attack = 1.0 - exp(-dt * 95.0)
                    val decay = if (n >= 3) exp(-dt * 2.5) else exp(-dt * 4.4)
                    val freq = freqs[n]
                    // Fundamental + warm 2nd harmonic + crystalline 3rd harmonic
                    val wave = sin(2.0 * PI * freq * dt) +
                        0.42 * sin(2.0 * PI * freq * 2.0 * dt) +
                        0.18 * sin(2.0 * PI * freq * 3.0 * dt)
                    mix += wave * attack * decay
                }
            }
            out[i] = (mix * 5400.0).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun synthesizeNobleGrandChime(): ShortArray {
        val durationSec = 2.15f
        val count = (sampleRate * durationSec).toInt()
        val out = ShortArray(count)
        // Resonant palace gong base + majestic ascending royal chime arpeggio
        val bellNotes = doubleArrayOf(261.63, 392.00, 523.25, 659.25, 783.99, 1046.50, 1318.51, 1567.98)
        val onsets = floatArrayOf(0.00f, 0.09f, 0.18f, 0.28f, 0.40f, 0.52f, 0.65f, 0.78f)
        for (i in 0 until count) {
            val t = i.toFloat() / sampleRate
            // Deep royal gong shimmer at t=0
            val gongEnv = exp(-t * 1.65) * (1.0 - exp(-t * 60.0))
            val gong = (sin(2.0 * PI * 130.81 * t) + 0.55 * sin(2.0 * PI * 196.00 * t) +
                0.28 * sin(2.0 * PI * 329.63 * t)) * gongEnv

            var chimes = 0.0
            for (n in bellNotes.indices) {
                val onset = onsets[n]
                if (t >= onset) {
                    val dt = t - onset
                    val env = exp(-dt * 2.1) * (1.0 - exp(-dt * 140.0))
                    val f = bellNotes[n]
                    chimes += (sin(2.0 * PI * f * dt) + 0.35 * sin(2.0 * PI * f * 2.0 * dt) +
                        0.15 * sin(2.0 * PI * f * 4.0 * dt)) * env
                }
            }
            val total = gong * 0.65 + chimes * 0.52
            out[i] = (total * 7400.0).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    /**
     * Cinematic ~3.8s synthesized orchestral fanfare for >= 500,000 diamond full-screen 3D takeovers.
     * Combines timpani boom impacts, heroic brass fifths, chorused string swells, and royal harp chimes.
     */
    private fun synthesizeMegaTakeoverFanfare(): ShortArray {
        val durationSec = 3.85f
        val count = (sampleRate * durationSec).toInt()
        val out = ShortArray(count)

        val brassOnsets = floatArrayOf(0.08f, 0.55f, 1.05f, 1.95f)
        val brassChords = arrayOf(
            doubleArrayOf(130.81, 196.00, 261.63),          // C3-G3-C4 heroic open fifth
            doubleArrayOf(146.83, 220.00, 293.66),          // D3-A3-D4 rising tension
            doubleArrayOf(164.81, 246.94, 329.63, 392.00),  // E3-B3-E4-G4 majestic lift
            doubleArrayOf(130.81, 196.00, 261.63, 329.63, 392.00, 523.25) // Full C Major royal climax
        )
        val harpNotes = doubleArrayOf(
            523.25, 659.25, 783.99, 987.77, 1046.50,
            1318.51, 1567.98, 1975.53, 2093.00, 1567.98, 1318.51, 1046.50
        )

        for (i in 0 until count) {
            val t = i.toFloat() / sampleRate

            // 1. Timpani orchestral drum impacts synced with camera reveal & climax push
            var timpani = 0.0
            val drumHits = floatArrayOf(0.00f, 1.05f, 1.95f)
            for (hIdx in drumHits.indices) {
                val hit = drumHits[hIdx]
                if (t >= hit) {
                    val dt = t - hit
                    val pitch = 62.0 + 48.0 * exp(-dt * 18.0)
                    val env = exp(-dt * 3.1) * (1.0 - exp(-dt * 180.0))
                    val weight = if (hIdx == 2) 1.15 else 0.85
                    timpani += sin(2.0 * PI * pitch * dt) * env * weight
                }
            }

            // 2. Warm brass horn chord progression
            var brass = 0.0
            for (c in brassOnsets.indices) {
                val start = brassOnsets[c]
                if (t >= start) {
                    val dt = t - start
                    val maxHold = if (c == brassOnsets.lastIndex) 1.85 else 0.88
                    if (dt < maxHold) {
                        val attack = 1.0 - exp(-dt * 12.0)
                        val release = if (c == brassOnsets.lastIndex) exp(-dt * 0.92) else exp(-dt * 2.15)
                        val chord = brassChords[c]
                        val perNote = 1.0 / chord.size
                        for (freq in chord) {
                            val vibrato = 1.0 + 0.003 * sin(2.0 * PI * 5.2 * dt)
                            val f = freq * vibrato
                            val tone = sin(2.0 * PI * f * dt) +
                                0.38 * sin(2.0 * PI * f * 2.0 * dt) +
                                0.16 * sin(2.0 * PI * f * 3.0 * dt)
                            brass += tone * attack * release * perNote
                        }
                    }
                }
            }

            // 3. Ethereal string pad swell peaking around the climax
            val padEnv = (1.0 - exp(-t * 1.4)) * exp(-((t - 2.2).let { it * it }) / 2.4)
            val pad = (sin(2.0 * PI * 261.63 * t) + sin(2.0 * PI * 262.3 * t) +
                sin(2.0 * PI * 392.00 * t) + sin(2.0 * PI * 523.25 * t)) * 0.14 * padEnv

            // 4. Sparkling royal harp & glockenspiel ascending/descending arpeggio
            var harp = 0.0
            for (n in harpNotes.indices) {
                val onset = 1.25f + n * 0.125f
                if (t >= onset) {
                    val dt = t - onset
                    val env = exp(-dt * 3.4) * (1.0 - exp(-dt * 180.0))
                    val f = harpNotes[n]
                    harp += (sin(2.0 * PI * f * dt) + 0.28 * sin(2.0 * PI * f * 2.0 * dt)) * env * 0.18
                }
            }

            // Soft master envelope to prevent end click
            val tailFade = if (t > 3.55f) ((durationSec - t) / 0.30f).coerceIn(0f, 1f) else 1f
            val mix = (timpani * 0.44 + brass * 0.56 + pad * 0.42 + harp * 0.60) * tailFade
            out[i] = (mix * 11500.0).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    /**
     * Realistic synthesized V10/V12 luxury sports car engine rev + gear-shift fly-by for SVIP 4-6 rides.
     */
    private fun synthesizeLuxuryCarRev(): ShortArray {
        val durationSec = 2.15f
        val count = (sampleRate * durationSec).toInt()
        val out = ShortArray(count)
        var phase = 0.0
        var phase2 = 0.0
        for (i in 0 until count) {
            val t = i.toFloat() / sampleRate
            // Two-stage aggressive rev envelope: idle growl -> 1st surge -> quick shift blip -> redline pass
            val rpm = when {
                t < 0.42f -> 56.0 + (t / 0.42f) * 86.0
                t < 0.62f -> 142.0 - ((t - 0.42f) / 0.20f) * 44.0
                t < 1.38f -> 98.0 + ((t - 0.62f) / 0.76f) * 145.0
                else -> 243.0 - ((t - 1.38f) / 0.77f) * 155.0
            }
            phase += (2.0 * PI * rpm) / sampleRate
            phase2 += (2.0 * PI * (rpm * 1.503)) / sampleRate
            // Sawtooth-like exhaust growl harmonics
            val engine = sin(phase) * 0.55 +
                sin(phase * 2.0) * 0.42 +
                sin(phase * 3.0) * 0.28 +
                sin(phase * 4.0) * 0.16 +
                sin(phase2) * 0.30
            // Subtle turbo whistle on high RPM
            val turboGain = ((rpm - 110.0) / 140.0).coerceIn(0.0, 1.0)
            val turbo = sin(2.0 * PI * (1200.0 + rpm * 6.5) * t) * 0.09 * turboGain
            // Subtle stereo Doppler pass-by amplitude curve
            val env = (1.0 - exp(-t * 18.0)) *
                (if (t > 1.65f) ((durationSec - t) / 0.50f).coerceIn(0f, 1f).toDouble() else 1.0)
            val exhaustCrack = if (t in 0.43f..0.52f || t in 1.38f..1.48f) {
                sin(2.0 * PI * 92.0 * t) * exp(-((t % 0.1) * 32.0)) * 0.35
            } else 0.0
            val mix = (engine * 0.42 + turbo + exhaustCrack) * env
            out[i] = (mix * 15000.0).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    /**
     * Blazing Golden Phoenix / Fire Dragon fly-in swoosh + shimmering ember chimes for SVIP 7-9.
     */
    private fun synthesizePhoenixFlameSwoosh(): ShortArray {
        val durationSec = 2.45f
        val count = (sampleRate * durationSec).toInt()
        val out = ShortArray(count)
        var seed = 42197L
        var lp = 0.0
        val notes = doubleArrayOf(587.33, 880.00, 1174.66, 1760.00) // D5 A5 D6 A6 fiery chimes
        for (i in 0 until count) {
            val t = i.toFloat() / sampleRate
            // White noise filtered for sweeping fire wind
            seed = (seed * 6364136223846793005L + 1442695040888963407L)
            val noise = ((seed ushr 33).toDouble() / 1073741824.0) - 1.0
            val cutoff = (0.04 + 0.24 * sin((t / durationSec) * PI)).coerceIn(0.03, 0.32)
            lp += cutoff * (noise - lp)
            val wingBeat = 0.65 + 0.35 * sin(2.0 * PI * 3.8 * t)
            val swooshEnv = sin((t / durationSec) * PI).coerceIn(0.0, 1.0)
            val fireSwoosh = lp * swooshEnv * wingBeat * 1.45

            // Dragon/Phoenix rising harmonic cry
            val cryFreq = 420.0 + 380.0 * sin((t / durationSec) * PI * 0.85)
            val cryEnv = exp(-((t - 0.85).let { it * it }) / 0.32)
            val cry = (sin(2.0 * PI * cryFreq * t) + 0.4 * sin(2.0 * PI * cryFreq * 2.0 * t)) * cryEnv * 0.32

            var chimes = 0.0
            notes.forEachIndexed { idx, f ->
                val onset = 0.25f + idx * 0.26f
                if (t >= onset) {
                    val dt = t - onset
                    val env = exp(-dt * 3.8) * (1.0 - exp(-dt * 120.0))
                    chimes += sin(2.0 * PI * f * dt) * env * 0.28
                }
            }
            val tail = if (t > 2.15f) ((durationSec - t) / 0.30f).coerceIn(0f, 1f) else 1f
            out[i] = ((fireSwoosh + cry + chimes) * tail * 13500.0).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    /**
     * Royal Lion roar rumble + Imperial coronation brass fanfare for SVIP 10 Emperor takeover.
     */
    private fun synthesizeEmperorThroneFanfare(): ShortArray {
        val durationSec = 3.60f
        val count = (sampleRate * durationSec).toInt()
        val out = ShortArray(count)
        var seed = 918273645L
        var lp = 0.0
        val chords = arrayOf(
            doubleArrayOf(146.83, 220.00, 293.66),          // D3 A3 D4 imperial power fifth
            doubleArrayOf(164.81, 246.94, 329.63),          // E3 B3 E4 rising majesty
            doubleArrayOf(196.00, 293.66, 392.00, 493.88),  // G3 D4 G4 B4 golden lift
            doubleArrayOf(146.83, 220.00, 293.66, 369.99, 440.00, 587.33) // D major throne climax
        )
        val onsets = floatArrayOf(0.45f, 0.95f, 1.45f, 2.05f)
        for (i in 0 until count) {
            val t = i.toFloat() / sampleRate
            // Lion roar low-frequency rumble + breath noise (0.0s .. 1.0s)
            seed = (seed * 6364136223846793005L + 1442695040888963407L)
            val noise = ((seed ushr 33).toDouble() / 1073741824.0) - 1.0
            lp += 0.08 * (noise - lp)
            val roarEnv = exp(-((t - 0.36).let { it * it }) / 0.14)
            val roarPitch = 92.0 - 24.0 * t
            val roar = (sin(2.0 * PI * roarPitch * t) * 0.65 + lp * 1.15) * roarEnv * 0.68

            // Imperial brass fanfare
            var brass = 0.0
            onsets.forEachIndexed { idx, start ->
                if (t >= start) {
                    val dt = t - start
                    val maxHold = if (idx == onsets.lastIndex) 1.55 else 0.72
                    if (dt < maxHold) {
                        val env = (1.0 - exp(-dt * 24.0)) *
                            if (idx == onsets.lastIndex) exp(-dt * 0.95) else exp(-dt * 2.2)
                        val c = chords[idx]
                        val per = 1.0 / c.size
                        for (f in c) {
                            brass += (sin(2.0 * PI * f * dt) +
                                0.44 * sin(2.0 * PI * f * 2.0 * dt) +
                                0.20 * sin(2.0 * PI * f * 3.0 * dt)) * env * per
                        }
                    }
                }
            }
            // Throne gong impact at climax
            val gong = if (t >= 2.05f) {
                val dt = t - 2.05f
                sin(2.0 * PI * 73.42 * dt) * exp(-dt * 1.8) * 0.55
            } else 0.0

            val tail = if (t > 3.25f) ((durationSec - t) / 0.35f).coerceIn(0f, 1f) else 1f
            out[i] = ((roar + brass * 0.64 + gong) * tail * 12500.0).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }
}
