package com.example.audio

import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Synthesizes 10 completely distinct PCM sound effects (one per SVIP 1..10 tier)
 * matched to each 4.5-second full-screen 3D room entry takeover animation.
 */
object SvipEntryAudioSynthesizer {

    const val SAMPLE_RATE = 24000

    fun synthesizeForLevel(level: Int): ShortArray = when (level.coerceIn(1, 10)) {
        1 -> synthSvip1RoseStarlightChime()
        2 -> synthSvip2EmeraldFalconThunder()
        3 -> synthSvip3SapphirePegasusCrystal()
        4 -> synthSvip4CyberSupercarDrift()
        5 -> synthSvip5GoldChopperLanding()
        6 -> synthSvip6CrimsonFireTiger()
        7 -> synthSvip7DiamondSpaceJet()
        8 -> synthSvip8PhoenixInferno()
        9 -> synthSvip9CelestialThunderDragon()
        else -> synthSvip10EmperorLionThrone()
    }

    /** SVIP 1: Soft golden rose & starlight harp shimmer chime */
    private fun synthSvip1RoseStarlightChime(): ShortArray {
        val dur = 2.4f
        val count = (SAMPLE_RATE * dur).toInt()
        val out = ShortArray(count)
        val notes = doubleArrayOf(523.25, 659.25, 783.99, 987.77, 1046.50, 1318.51, 1567.98)
        for (i in 0 until count) {
            val t = i.toFloat() / SAMPLE_RATE
            var mix = 0.0
            notes.forEachIndexed { idx, f ->
                val onset = idx * 0.14f
                if (t >= onset) {
                    val dt = t - onset
                    val env = (1.0 - exp(-dt * 120.0)) * exp(-dt * 2.4)
                    mix += (sin(2.0 * PI * f * dt) + 0.32 * sin(2.0 * PI * f * 2.0 * dt)) * env
                }
            }
            val tail = if (t > 2.05f) ((dur - t) / 0.35f).coerceIn(0f, 1f) else 1f
            out[i] = (mix * tail * 6200.0).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    /** SVIP 2: Emerald lightning crackle + soaring royal falcon cry */
    private fun synthSvip2EmeraldFalconThunder(): ShortArray {
        val dur = 2.7f
        val count = (SAMPLE_RATE * dur).toInt()
        val out = ShortArray(count)
        var seed = 17329L
        var lp = 0.0
        for (i in 0 until count) {
            val t = i.toFloat() / SAMPLE_RATE
            seed = seed * 6364136223846793005L + 1442695040888963407L
            val noise = ((seed ushr 33).toDouble() / 1073741824.0) - 1.0
            lp += 0.16 * (noise - lp)
            // Twin emerald lightning snaps
            val snap1 = exp(-t * 14.0) * noise * 0.9
            val snap2 = if (t >= 0.65f) exp(-(t - 0.65f) * 16.0) * lp * 1.4 else 0.0
            // Falcon metallic screech-whistle sweeping downward
            val falcon = if (t in 0.45f..1.65f) {
                val dt = t - 0.45f
                val f = 2250.0 - dt * 880.0 + 95.0 * sin(2.0 * PI * 14.0 * dt)
                val env = (1.0 - exp(-dt * 45.0)) * exp(-dt * 2.2)
                sin(2.0 * PI * f * dt) * env * 0.34
            } else 0.0
            val chime = if (t >= 1.1f) {
                val dt = t - 1.1f
                (sin(2.0 * PI * 659.25 * dt) + sin(2.0 * PI * 987.77 * dt)) * exp(-dt * 2.6) * 0.35
            } else 0.0
            val tail = if (t > 2.35f) ((dur - t) / 0.35f).coerceIn(0f, 1f) else 1f
            out[i] = ((snap1 + snap2 + falcon + chime) * tail * 11500.0).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    /** SVIP 3: Sapphire crystal shatter sparkles + Pegasus ascending bell cascade */
    private fun synthSvip3SapphirePegasusCrystal(): ShortArray {
        val dur = 2.8f
        val count = (SAMPLE_RATE * dur).toInt()
        val out = ShortArray(count)
        var seed = 88421L
        val shards = doubleArrayOf(1760.0, 2093.0, 2489.0, 2793.8, 3135.9, 3520.0)
        val pegasus = doubleArrayOf(587.33, 739.99, 880.0, 1174.66, 1479.98, 1760.0)
        for (i in 0 until count) {
            val t = i.toFloat() / SAMPLE_RATE
            seed = seed * 6364136223846793005L + 1442695040888963407L
            val noise = ((seed ushr 33).toDouble() / 1073741824.0) - 1.0
            var mix = noise * exp(-t * 28.0) * 0.45
            shards.forEachIndexed { idx, f ->
                val onset = idx * 0.045f
                if (t >= onset) {
                    val dt = t - onset
                    mix += sin(2.0 * PI * f * dt) * exp(-dt * 7.5) * 0.24
                }
            }
            pegasus.forEachIndexed { idx, f ->
                val onset = 0.38f + idx * 0.16f
                if (t >= onset) {
                    val dt = t - onset
                    val env = (1.0 - exp(-dt * 110.0)) * exp(-dt * 2.2)
                    mix += (sin(2.0 * PI * f * dt) + 0.35 * sin(2.0 * PI * f * 2.0 * dt)) * env * 0.26
                }
            }
            val tail = if (t > 2.45f) ((dur - t) / 0.35f).coerceIn(0f, 1f) else 1f
            out[i] = (mix * tail * 11000.0).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    /** SVIP 4: Neon cyber supercar engine rev + tire drift screech */
    private fun synthSvip4CyberSupercarDrift(): ShortArray {
        val dur = 3.1f
        val count = (SAMPLE_RATE * dur).toInt()
        val out = ShortArray(count)
        var phase = 0.0
        var phase2 = 0.0
        var seed = 51923L
        var bp = 0.0
        for (i in 0 until count) {
            val t = i.toFloat() / SAMPLE_RATE
            val rpm = when {
                t < 0.55f -> 60.0 + (t / 0.55f) * 110.0
                t < 0.78f -> 170.0 - ((t - 0.55f) / 0.23f) * 55.0
                t < 1.95f -> 115.0 + ((t - 0.78f) / 1.17f) * 160.0
                else -> 275.0 - ((t - 1.95f) / 1.15f) * 165.0
            }
            phase += (2.0 * PI * rpm) / SAMPLE_RATE
            phase2 += (2.0 * PI * rpm * 1.505) / SAMPLE_RATE
            val engine = sin(phase) * 0.55 + sin(phase * 2.0) * 0.4 + sin(phase * 3.0) * 0.26 + sin(phase2) * 0.32
            // Drift tire screech band
            seed = seed * 6364136223846793005L + 1442695040888963407L
            val noise = ((seed ushr 33).toDouble() / 1073741824.0) - 1.0
            bp += 0.28 * (noise - bp)
            val driftEnv = if (t in 0.8f..1.85f) sin(((t - 0.8f) / 1.05f) * PI).coerceIn(0.0, 1.0) else 0.0
            val tireScreech = (sin(2.0 * PI * 1840.0 * t) * 0.35 + bp * 0.75) * driftEnv * 0.35
            val turbo = sin(2.0 * PI * (1100.0 + rpm * 5.8) * t) * ((rpm - 120.0) / 160.0).coerceIn(0.0, 1.0) * 0.08
            val env = (1.0 - exp(-t * 18.0)) * if (t > 2.65f) ((dur - t) / 0.45f).coerceIn(0f, 1f).toDouble() else 1.0
            out[i] = ((engine * 0.42 + tireScreech + turbo) * env * 15500.0).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    /** SVIP 5: Royal gold helicopter rhythmic rotor blades + brass arrival gleam */
    private fun synthSvip5GoldChopperLanding(): ShortArray {
        val dur = 3.2f
        val count = (SAMPLE_RATE * dur).toInt()
        val out = ShortArray(count)
        var seed = 33912L
        var lp = 0.0
        for (i in 0 until count) {
            val t = i.toFloat() / SAMPLE_RATE
            seed = seed * 6364136223846793005L + 1442695040888963407L
            val noise = ((seed ushr 33).toDouble() / 1073741824.0) - 1.0
            lp += 0.09 * (noise - lp)
            // Helicopter blade chop frequency slows gently as it hovers/lands
            val chopRate = 11.5 - (t / dur) * 2.5
            val rotorEnv = (0.35 + 0.65 * sin(2.0 * PI * chopRate * t).coerceAtLeast(0.0))
            val rotor = (lp * 1.4 + sin(2.0 * PI * 64.0 * t) * 0.35) * rotorEnv
            val turbine = sin(2.0 * PI * (460.0 - t * 35.0) * t) * 0.07
            val brass = if (t >= 1.35f) {
                val dt = t - 1.35f
                val env = (1.0 - exp(-dt * 22.0)) * exp(-dt * 1.4)
                (sin(2.0 * PI * 261.63 * dt) + sin(2.0 * PI * 329.63 * dt) + sin(2.0 * PI * 392.0 * dt)) * env * 0.22
            } else 0.0
            val tail = if (t > 2.75f) ((dur - t) / 0.45f).coerceIn(0f, 1f) else 1f
            out[i] = ((rotor * 0.68 + turbine + brass) * tail * 14500.0).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    /** SVIP 6: Crimson samurai blade ring + blazing fire tiger deep roar */
    private fun synthSvip6CrimsonFireTiger(): ShortArray {
        val dur = 3.2f
        val count = (SAMPLE_RATE * dur).toInt()
        val out = ShortArray(count)
        var seed = 66109L
        var lp = 0.0
        for (i in 0 until count) {
            val t = i.toFloat() / SAMPLE_RATE
            seed = seed * 6364136223846793005L + 1442695040888963407L
            val noise = ((seed ushr 33).toDouble() / 1073741824.0) - 1.0
            lp += 0.11 * (noise - lp)
            // Katana metallic draw ring
            val blade = if (t < 0.8f) {
                val f = 1480.0 + t * 1400.0
                sin(2.0 * PI * f * t) * exp(-t * 5.2) * 0.26
            } else 0.0
            // Deep tiger roar burst with growl modulation
            val roarEnv = exp(-((t - 1.05).let { it * it }) / 0.36)
            val growl = 0.72 + 0.28 * sin(2.0 * PI * 28.0 * t)
            val roar = (sin(2.0 * PI * (112.0 - t * 18.0) * t) * 0.6 + lp * 1.45) * roarEnv * growl * 0.9
            // Taiko drum hit
            val taiko = if (t >= 0.35f) {
                val dt = t - 0.35f
                sin(2.0 * PI * (58.0 + 42.0 * exp(-dt * 20.0)) * dt) * exp(-dt * 3.2) * 0.75
            } else 0.0
            val tail = if (t > 2.75f) ((dur - t) / 0.45f).coerceIn(0f, 1f) else 1f
            out[i] = ((blade + roar + taiko) * tail * 14000.0).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    /** SVIP 7: Supersonic diamond jet Doppler pass + crisp sonic boom shockwave */
    private fun synthSvip7DiamondSpaceJet(): ShortArray {
        val dur = 3.1f
        val count = (SAMPLE_RATE * dur).toInt()
        val out = ShortArray(count)
        var seed = 74123L
        var lp = 0.0
        for (i in 0 until count) {
            val t = i.toFloat() / SAMPLE_RATE
            seed = seed * 6364136223846793005L + 1442695040888963407L
            val noise = ((seed ushr 33).toDouble() / 1073741824.0) - 1.0
            val cutoff = (0.05 + 0.26 * exp(-((t - 1.2).let { it * it }) / 0.4)).coerceIn(0.04, 0.35)
            lp += cutoff * (noise - lp)
            // Jet afterburner sweep
            val jetEnv = exp(-((t - 1.15).let { it * it }) / 0.75)
            val doppler = 680.0 - ((t - 1.15) * 260.0).coerceIn(-240.0, 260.0)
            val jet = (lp * 1.65 + sin(2.0 * PI * doppler * t) * 0.14) * jetEnv
            // Sonic boom impact at pass center
            val boom = if (t >= 1.15f) {
                val dt = t - 1.15f
                (sin(2.0 * PI * 48.0 * dt) * exp(-dt * 4.2) + noise * exp(-dt * 12.0) * 0.65) * 0.92
            } else 0.0
            val diamondPing = if (t >= 1.45f) {
                val dt = t - 1.45f
                (sin(2.0 * PI * 1567.98 * dt) + 0.5 * sin(2.0 * PI * 2093.0 * dt)) * exp(-dt * 2.8) * 0.22
            } else 0.0
            val tail = if (t > 2.75f) ((dur - t) / 0.35f).coerceIn(0f, 1f) else 1f
            out[i] = ((jet + boom + diamondPing) * tail * 13500.0).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    /** SVIP 8: Blazing Phoenix inferno wings eruption + majestic soaring cry */
    private fun synthSvip8PhoenixInferno(): ShortArray {
        val dur = 3.2f
        val count = (SAMPLE_RATE * dur).toInt()
        val out = ShortArray(count)
        var seed = 42197L
        var lp = 0.0
        val notes = doubleArrayOf(587.33, 880.00, 1174.66, 1760.00)
        for (i in 0 until count) {
            val t = i.toFloat() / SAMPLE_RATE
            seed = seed * 6364136223846793005L + 1442695040888963407L
            val noise = ((seed ushr 33).toDouble() / 1073741824.0) - 1.0
            val cutoff = (0.05 + 0.25 * sin((t / dur) * PI)).coerceIn(0.03, 0.34)
            lp += cutoff * (noise - lp)
            val wingBeat = 0.65 + 0.35 * sin(2.0 * PI * 3.6 * t)
            val inferno = lp * sin((t / dur) * PI).coerceIn(0.0, 1.0) * wingBeat * 1.6
            val cryFreq = 440.0 + 420.0 * sin((t / dur) * PI * 0.85)
            val cryEnv = exp(-((t - 1.05).let { it * it }) / 0.42)
            val cry = (sin(2.0 * PI * cryFreq * t) + 0.45 * sin(2.0 * PI * cryFreq * 2.0 * t)) * cryEnv * 0.34
            var chimes = 0.0
            notes.forEachIndexed { idx, f ->
                val onset = 0.4f + idx * 0.28f
                if (t >= onset) {
                    val dt = t - onset
                    chimes += sin(2.0 * PI * f * dt) * exp(-dt * 3.0) * 0.25
                }
            }
            val tail = if (t > 2.8f) ((dur - t) / 0.4f).coerceIn(0f, 1f) else 1f
            out[i] = ((inferno + cry + chimes) * tail * 13200.0).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    /** SVIP 9: Celestial thunder dragon storm + lightning cracks + eastern pentatonic gong */
    private fun synthSvip9CelestialThunderDragon(): ShortArray {
        val dur = 3.5f
        val count = (SAMPLE_RATE * dur).toInt()
        val out = ShortArray(count)
        var seed = 90210L
        var lp = 0.0
        val pentatonic = doubleArrayOf(293.66, 329.63, 440.0, 493.88, 587.33, 659.25, 880.0)
        for (i in 0 until count) {
            val t = i.toFloat() / SAMPLE_RATE
            seed = seed * 6364136223846793005L + 1442695040888963407L
            val noise = ((seed ushr 33).toDouble() / 1073741824.0) - 1.0
            lp += 0.06 * (noise - lp)
            // Rolling thunder + 2 lightning strikes
            val thunder = lp * (0.6 + 0.55 * sin(2.0 * PI * 1.4 * t).coerceAtLeast(0.0)) * 1.45
            val strike = (exp(-t * 16.0) + if (t >= 1.25f) exp(-(t - 1.25f) * 18.0) else 0.0) * noise * 0.72
            // Deep celestial dragon gong
            val gong = (sin(2.0 * PI * 98.0 * t) + 0.5 * sin(2.0 * PI * 146.83 * t) + 0.25 * sin(2.0 * PI * 246.94 * t)) *
                exp(-t * 1.15) * 0.55
            var melody = 0.0
            pentatonic.forEachIndexed { idx, f ->
                val onset = 0.3f + idx * 0.22f
                if (t >= onset) {
                    val dt = t - onset
                    melody += sin(2.0 * PI * f * dt) * exp(-dt * 2.5) * 0.19
                }
            }
            val tail = if (t > 3.1f) ((dur - t) / 0.4f).coerceIn(0f, 1f) else 1f
            out[i] = ((thunder + strike + gong + melody) * tail * 12800.0).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    /** SVIP 10 Emperor: Golden Lion roar + throne gong + full royal trumpet coronation fanfare */
    private fun synthSvip10EmperorLionThrone(): ShortArray {
        val dur = 4.1f
        val count = (SAMPLE_RATE * dur).toInt()
        val out = ShortArray(count)
        var seed = 918273645L
        var lp = 0.0
        val chords = arrayOf(
            doubleArrayOf(146.83, 220.00, 293.66),
            doubleArrayOf(164.81, 246.94, 329.63),
            doubleArrayOf(196.00, 293.66, 392.00, 493.88),
            doubleArrayOf(146.83, 220.00, 293.66, 369.99, 440.00, 587.33)
        )
        val onsets = floatArrayOf(0.55f, 1.05f, 1.60f, 2.25f)
        for (i in 0 until count) {
            val t = i.toFloat() / SAMPLE_RATE
            seed = seed * 6364136223846793005L + 1442695040888963407L
            val noise = ((seed ushr 33).toDouble() / 1073741824.0) - 1.0
            lp += 0.08 * (noise - lp)
            val roarEnv = exp(-((t - 0.38).let { it * it }) / 0.16)
            val roar = (sin(2.0 * PI * (92.0 - 22.0 * t) * t) * 0.65 + lp * 1.2) * roarEnv * 0.72
            var brass = 0.0
            onsets.forEachIndexed { idx, start ->
                if (t >= start) {
                    val dt = t - start
                    val maxHold = if (idx == onsets.lastIndex) 1.85 else 0.78
                    if (dt < maxHold) {
                        val env = (1.0 - exp(-dt * 24.0)) *
                            if (idx == onsets.lastIndex) exp(-dt * 0.85) else exp(-dt * 2.1)
                        val c = chords[idx]
                        val per = 1.0 / c.size
                        for (f in c) {
                            brass += (sin(2.0 * PI * f * dt) +
                                0.46 * sin(2.0 * PI * f * 2.0 * dt) +
                                0.22 * sin(2.0 * PI * f * 3.0 * dt)) * env * per
                        }
                    }
                }
            }
            val gong = if (t >= 2.25f) {
                val dt = t - 2.25f
                sin(2.0 * PI * 73.42 * dt) * exp(-dt * 1.65) * 0.58
            } else 0.0
            val tail = if (t > 3.65f) ((dur - t) / 0.45f).coerceIn(0f, 1f) else 1f
            out[i] = ((roar + brass * 0.68 + gong) * tail * 12800.0).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }
}
