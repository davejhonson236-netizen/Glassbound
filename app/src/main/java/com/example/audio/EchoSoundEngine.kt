package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tanh
import kotlin.random.Random

/**
 * High-definition 44.1 kHz STEREO cinematic audio engine with biquad filtering,
 * modal acoustic synthesis, stereo spatial panning, and Gothic stone-hall multi-tap reverb.
 */
object EchoSoundEngine {
    private const val SAMPLE_RATE = 44100
    private const val MONO_RATE = 22050

    @Volatile
    var soundEnabled: Boolean = true

    // =========================================================================
    // FOYER PUZZLE SFX (PRESERVED & CLEAN)
    // =========================================================================

    suspend fun playDialClick(pulses: Int = 1) = withContext(Dispatchers.IO) {
        if (!soundEnabled) return@withContext
        val count = pulses.coerceIn(1, 10)
        val pulseMs = 55
        val totalSamples = (MONO_RATE * (count * pulseMs + 60) / 1000)
        val buffer = ShortArray(totalSamples)
        for (p in 0 until count) {
            val startSample = p * MONO_RATE * pulseMs / 1000
            val clickLen = MONO_RATE * 14 / 1000
            for (i in 0 until clickLen) {
                val idx = startSample + i
                if (idx < totalSamples) {
                    val env = exp(-i.toDouble() / (clickLen * 0.25))
                    val tone = sin(2.0 * PI * 920.0 * i / MONO_RATE) * 0.6 +
                        sin(2.0 * PI * 310.0 * i / MONO_RATE) * 0.4
                    buffer[idx] = clampToShort(tone * env * 14000.0)
                }
            }
        }
        playMonoBuffer(buffer)
    }

    suspend fun playGhostEcho5Seconds() = withContext(Dispatchers.IO) {
        if (!soundEnabled) return@withContext
        val durationSec = 4.6
        val totalSamples = (MONO_RATE * durationSec).toInt()
        val buffer = ShortArray(totalSamples)
        val clickTimes = listOf(0.75, 1.80, 2.80, 3.65)
        for (i in 0 until totalSamples) {
            val t = i.toDouble() / MONO_RATE
            val fadeIn = (t / 0.4).coerceIn(0.0, 1.0)
            val fadeOut = ((durationSec - t) / 0.6).coerceIn(0.0, 1.0)
            val shimmer = 0.5 + 0.5 * sin(2.0 * PI * 2.2 * t)
            var sample = (
                sin(2.0 * PI * 146.8 * t) * 0.35 +
                    sin(2.0 * PI * 220.0 * t + sin(t * 5.0)) * 0.22 +
                    sin(2.0 * PI * 440.0 * t) * 0.08 * shimmer
                ) * fadeIn * fadeOut * 9500.0

            for (ct in clickTimes) {
                val dt = t - ct
                if (dt in 0.0..0.16) {
                    val sub = (dt / 0.04).toInt()
                    val localDt = dt - sub * 0.04
                    if (localDt in 0.0..0.015) {
                        val clickEnv = exp(-localDt * 180.0)
                        sample += sin(2.0 * PI * 1150.0 * localDt) * clickEnv * 11000.0
                    }
                }
            }
            buffer[i] = clampToShort(sample)
        }
        playMonoBuffer(buffer)
    }

    suspend fun playClockChime() = withContext(Dispatchers.IO) {
        if (!soundEnabled) return@withContext
        val durationSec = 2.4
        val totalSamples = (MONO_RATE * durationSec).toInt()
        val buffer = ShortArray(totalSamples)
        val notes = listOf(0.0 to 329.63, 0.55 to 293.66, 1.1 to 261.63, 1.65 to 196.0)
        for (i in 0 until totalSamples) {
            val t = i.toDouble() / MONO_RATE
            var acc = 0.0
            for ((start, freq) in notes) {
                val dt = t - start
                if (dt >= 0.0 && dt < 0.9) {
                    val env = exp(-dt * 4.2)
                    acc += (sin(2.0 * PI * freq * dt) * 0.7 + sin(2.0 * PI * freq * 2.0 * dt) * 0.3) * env
                }
            }
            buffer[i] = clampToShort(acc * 12000.0)
        }
        playMonoBuffer(buffer)
    }

    suspend fun playMirrorResonance() = withContext(Dispatchers.IO) {
        if (!soundEnabled) return@withContext
        val durationSec = 1.2
        val totalSamples = (MONO_RATE * durationSec).toInt()
        val buffer = ShortArray(totalSamples)
        for (i in 0 until totalSamples) {
            val t = i.toDouble() / MONO_RATE
            val env = sin(PI * (t / durationSec).coerceIn(0.0, 1.0))
            val tone = sin(2.0 * PI * 523.25 * t) * 0.45 +
                sin(2.0 * PI * 783.99 * t) * 0.35 +
                sin(2.0 * PI * 1046.5 * t) * 0.2
            buffer[i] = clampToShort(tone * env * 11000.0)
        }
        playMonoBuffer(buffer)
    }

    suspend fun playUnlockLatch() = withContext(Dispatchers.IO) {
        if (!soundEnabled) return@withContext
        val durationSec = 0.45
        val totalSamples = (MONO_RATE * durationSec).toInt()
        val buffer = ShortArray(totalSamples)
        for (i in 0 until totalSamples) {
            val t = i.toDouble() / MONO_RATE
            var acc = 0.0
            if (t < 0.14) {
                acc += sin(2.0 * PI * 420.0 * t) * exp(-t * 26.0)
            }
            if (t > 0.16) {
                val dt = t - 0.16
                acc += (sin(2.0 * PI * 640.0 * dt) * 0.6 + sin(2.0 * PI * 960.0 * dt) * 0.4) * exp(-dt * 14.0)
            }
            buffer[i] = clampToShort(acc * 13000.0)
        }
        playMonoBuffer(buffer)
    }

    /** Soft band-passed graphite-on-parchment stroke for guestbook rubbing. */
    suspend fun playPencilShadePulse() = withContext(Dispatchers.IO) {
        if (!soundEnabled) return@withContext
        val dur = 0.095
        val n = (MONO_RATE * dur).toInt()
        val buffer = ShortArray(n)
        val rng = Random(System.nanoTime())
        val bp = BiquadFilter.bandPass(MONO_RATE, 2650.0, 1.3)
        for (i in 0 until n) {
            val t = i.toDouble() / MONO_RATE
            val env = sin(PI * (t / dur).coerceIn(0.0, 1.0))
            val grain = bp.process(rng.nextDouble(-1.0, 1.0)) * (0.7 + 0.3 * sin(2.0 * PI * 48.0 * t))
            buffer[i] = clampToShort(grain * env * 7200.0)
        }
        playMonoBuffer(buffer)
    }

    /** Pure silver Tuning Fork harmonic ring (528 Hz + overtones). Short ping when tuning, lush stereo bell on lock. */
    suspend fun playTuningForkHarmonic(locked: Boolean) = withContext(Dispatchers.IO) {
        if (!soundEnabled) return@withContext
        if (!locked) {
            val dur = 0.28
            val n = (MONO_RATE * dur).toInt()
            val buffer = ShortArray(n)
            for (i in 0 until n) {
                val t = i.toDouble() / MONO_RATE
                val env = (t / 0.012).coerceIn(0.0, 1.0) * exp(-t * 9.5)
                val tone = sin(2.0 * PI * 528.0 * t) * 0.65 +
                    sin(2.0 * PI * 1056.0 * t) * 0.25 +
                    sin(2.0 * PI * 1584.0 * t) * 0.10
                buffer[i] = clampToShort(tone * env * 9500.0)
            }
            playMonoBuffer(buffer)
        } else {
            val dur = 1.35
            val n = (SAMPLE_RATE * dur).toInt()
            val left = DoubleArray(n)
            val right = DoubleArray(n)
            for (i in 0 until n) {
                val t = i.toDouble() / SAMPLE_RATE
                val env = (t / 0.015).coerceIn(0.0, 1.0) * exp(-t * 2.4)
                val shimmer = 0.88 + 0.12 * sin(2.0 * PI * 5.2 * t)
                val sL = (sin(2.0 * PI * 528.0 * t) * 0.55 +
                    sin(2.0 * PI * 1056.0 * t) * 0.25 +
                    sin(2.0 * PI * 792.0 * t) * 0.20) * shimmer
                val sR = (sin(2.0 * PI * 529.2 * t) * 0.55 +
                    sin(2.0 * PI * 1054.5 * t) * 0.25 +
                    sin(2.0 * PI * 793.4 * t) * 0.20) * shimmer
                left[i] = sL * env
                right[i] = sR * env
            }
            applyHallReverb(left, right, wet = 0.42)
            playStereoBuffers(left, right, gain = 0.82)
        }
    }

    /** Crisp crystalline frost melt + candle warmth crackle for Mirror frost wipe. */
    suspend fun playFrostMeltCrackle() = withContext(Dispatchers.IO) {
        if (!soundEnabled) return@withContext
        val dur = 0.19
        val n = (MONO_RATE * dur).toInt()
        val buffer = ShortArray(n)
        val rng = Random(System.nanoTime())
        val hpIce = BiquadFilter.highPass(MONO_RATE, 3200.0, 1.1)
        for (i in 0 until n) {
            val t = i.toDouble() / MONO_RATE
            val env = sin(PI * (t / dur).coerceIn(0.0, 1.0))
            val sparkle = if (rng.nextDouble() > 0.82) 1.5 else 0.45
            val ice = hpIce.process(rng.nextDouble(-1.0, 1.0)) * sparkle
            val chime = sin(2.0 * PI * 2860.0 * t) * exp(-t * 18.0) * 0.35
            buffer[i] = clampToShort((ice * 0.65 + chime) * env * 11500.0)
        }
        playMonoBuffer(buffer)
    }

    /** Brass ratchet clunk for Echo Clock gears; plays a resonant brass detent chime when aligned to 12. */
    suspend fun playClockGearClunk(aligned: Boolean) = withContext(Dispatchers.IO) {
        if (!soundEnabled) return@withContext
        val dur = if (aligned) 0.42 else 0.16
        val n = (MONO_RATE * dur).toInt()
        val buffer = ShortArray(n)
        val rng = Random(44201)
        for (i in 0 until n) {
            val t = i.toDouble() / MONO_RATE
            val clunkEnv = exp(-t * 36.0)
            var sample = (sin(2.0 * PI * 290.0 * t) * 0.55 +
                sin(2.0 * PI * 740.0 * t) * 0.30 +
                rng.nextDouble(-0.35, 0.35)) * clunkEnv
            if (aligned && t > 0.03) {
                val dt = t - 0.03
                val chimeEnv = exp(-dt * 7.5)
                sample += (sin(2.0 * PI * 659.25 * dt) * 0.50 + sin(2.0 * PI * 987.77 * dt) * 0.32) * chimeEnv
            }
            buffer[i] = clampToShort(sample * 13500.0)
        }
        playMonoBuffer(buffer)
    }

    /** Fireplace ember hiss; flares into a bright warm resonant chord when calibrated to target height. */
    suspend fun playEmberSizzle(calibrated: Boolean) = withContext(Dispatchers.IO) {
        if (!soundEnabled) return@withContext
        val dur = if (calibrated) 0.52 else 0.15
        val n = (MONO_RATE * dur).toInt()
        val buffer = ShortArray(n)
        val rng = Random(System.nanoTime())
        val bpFire = BiquadFilter.bandPass(MONO_RATE, 1550.0, 0.9)
        for (i in 0 until n) {
            val t = i.toDouble() / MONO_RATE
            val hissEnv = sin(PI * (t / 0.15).coerceIn(0.0, 1.0))
            var sample = bpFire.process(rng.nextDouble(-1.0, 1.0)) * hissEnv * 0.65
            if (calibrated) {
                val flareEnv = (t / 0.025).coerceIn(0.0, 1.0) * exp(-t * 4.8)
                sample += (sin(2.0 * PI * 392.0 * t) * 0.42 +
                    sin(2.0 * PI * 493.88 * t) * 0.30 +
                    sin(2.0 * PI * 587.33 * t) * 0.25) * flareEnv
            }
            buffer[i] = clampToShort(sample * 12500.0)
        }
        playMonoBuffer(buffer)
    }

    /** Heavy iron Study Key turn + massive deadbolt slam + slow atmospheric oak Study Door creak (Chapter I finale). */
    suspend fun playHeavyStudyDoorUnlock() = withContext(Dispatchers.IO) {
        if (!soundEnabled) return@withContext
        val dur = 1.95
        val n = (SAMPLE_RATE * dur).toInt()
        val left = DoubleArray(n)
        val right = DoubleArray(n)
        val rng = Random(44301)
        val lpThud = BiquadFilter.lowPass(SAMPLE_RATE, 210.0, 0.85)
        val bpCreak = BiquadFilter.bandPass(SAMPLE_RATE, 540.0, 3.2)
        var creakPhase = 0.0

        for (i in 0 until n) {
            val t = i.toDouble() / SAMPLE_RATE
            val w = rng.nextDouble(-1.0, 1.0)
            var l = 0.0
            var r = 0.0

            // 1. Iron key insertion & metallic turn (0.04s .. 0.34s)
            val dtKey = t - 0.04
            if (dtKey in 0.0..0.28) {
                val env = exp(-dtKey * 16.0)
                val clink = (sin(2.0 * PI * 1240.0 * dtKey) * 0.45 +
                    sin(2.0 * PI * 2180.0 * dtKey) * 0.32 + w * 0.22) * env * 0.72
                l += clink * 0.95
                r += clink * 0.80
            }

            // 2. Massive wrought-iron deadbolt throw (0.36s .. 0.72s)
            val dtBolt = t - 0.36
            if (dtBolt in 0.0..0.38) {
                val env = exp(-dtBolt * 10.5)
                val slam = (sin(2.0 * PI * (94.0 * exp(-dtBolt * 7.5) + 36.0) * dtBolt) * 1.15 +
                    lpThud.process(w) * 0.90 +
                    sin(2.0 * PI * 510.0 * dtBolt) * exp(-dtBolt * 28.0) * 0.42) * env
                l += slam
                r += slam * 0.96
            }

            // 3. Slow Gothic oak Study Door hinge creak (0.68s .. 1.65s) + warm victory brass pad
            val dtCreak = t - 0.68
            if (dtCreak in 0.0..0.98) {
                val p = dtCreak / 0.98
                val cEnv = sin(PI * p) * (0.62 + 0.38 * sin(2.0 * PI * 11.5 * dtCreak))
                val cFreq = 185.0 + 145.0 * p + 28.0 * sin(2.0 * PI * 6.0 * dtCreak)
                creakPhase += 2.0 * PI * cFreq / SAMPLE_RATE
                val rawCreak = sin(creakPhase) * 0.45 + sin(creakPhase * 2.02) * 0.28 + bpCreak.process(w) * 0.35
                val creak = rawCreak * cEnv * 0.48
                l += creak * (1.0 - p * 0.35)
                r += creak * (0.65 + p * 0.35)
            }

            // 4. Warm mysterious resolution chord blooming as the door swings open (0.82s .. 1.95s)
            val dtChord = t - 0.82
            if (dtChord > 0.0) {
                val cEnv = (dtChord / 0.35).coerceIn(0.0, 1.0) * ((dur - t) / 0.55).coerceIn(0.0, 1.0)
                val padL = sin(2.0 * PI * 146.83 * t) * 0.26 +
                    sin(2.0 * PI * 220.00 * t) * 0.20 +
                    sin(2.0 * PI * 329.63 * t) * 0.16 +
                    sin(2.0 * PI * 440.00 * t) * 0.10
                val padR = sin(2.0 * PI * 146.50 * t) * 0.26 +
                    sin(2.0 * PI * 220.40 * t) * 0.20 +
                    sin(2.0 * PI * 329.10 * t) * 0.16 +
                    sin(2.0 * PI * 440.80 * t) * 0.10
                l += padL * cEnv * 0.65
                r += padR * cEnv * 0.65
            }

            left[i] = l
            right[i] = r
        }
        applyHallReverb(left, right, wet = 0.46)
        playStereoBuffers(left, right, gain = 0.94)
    }

    /** Soft low-pass distant storm thunder roll complementing lightning flashes in the Foyer. */
    suspend fun playDistantThunder() = withContext(Dispatchers.IO) {
        if (!soundEnabled) return@withContext
        val dur = 2.15
        val n = (SAMPLE_RATE * dur).toInt()
        val left = DoubleArray(n)
        val right = DoubleArray(n)
        val rng = Random(System.nanoTime())
        val lpL = BiquadFilter.lowPass(SAMPLE_RATE, 95.0, 0.72)
        val lpR = BiquadFilter.lowPass(SAMPLE_RATE, 88.0, 0.72)
        for (i in 0 until n) {
            val t = i.toDouble() / SAMPLE_RATE
            val swell = (t / 0.32).coerceIn(0.0, 1.0) * exp(-t * 1.15)
            val roll = 0.65 + 0.35 * sin(2.0 * PI * 1.8 * t + 0.4)
            left[i] = lpL.process(rng.nextDouble(-1.0, 1.0)) * swell * roll * 2.2
            right[i] = lpR.process(rng.nextDouble(-1.0, 1.0)) * swell * roll * 2.0
        }
        applyHallReverb(left, right, wet = 0.40)
        playStereoBuffers(left, right, gain = 0.42)
    }

    // =========================================================================
    // STUDIO-GRADE 44.1 kHz STEREO MOTION-COMIC CINEMATIC AUDIO ENGINE
    // =========================================================================

    /**
     * Crisp parchment envelope tear + dry brittle crimson wax seal crack with wooden desk resonance.
     */
    suspend fun playPaperLetterOpen() = withContext(Dispatchers.IO) {
        val dur = 1.25
        val n = (SAMPLE_RATE * dur).toInt()
        val left = DoubleArray(n)
        val right = DoubleArray(n)
        val rng = Random(44101)
        val bpCrack = BiquadFilter.bandPass(SAMPLE_RATE, 2400.0, 1.4)
        val bpPaper = BiquadFilter.bandPass(SAMPLE_RATE, 3600.0, 0.9)
        val lpDesk = BiquadFilter.lowPass(SAMPLE_RATE, 260.0, 0.8)

        for (i in 0 until n) {
            val t = i.toDouble() / SAMPLE_RATE
            val w = rng.nextDouble(-1.0, 1.0)

            var l = 0.0
            var r = 0.0

            // 1. Brittle wax seal snap (0.06s) + tiny secondary fracture (0.11s)
            val dtWax1 = t - 0.06
            if (dtWax1 in 0.0..0.045) {
                val env = exp(-dtWax1 * 110.0)
                val crack = bpCrack.process(w) * 1.9 + sin(2.0 * PI * 1920.0 * dtWax1) * 0.25
                l += crack * env * 0.95
                r += crack * env * 0.75
            }
            val dtWax2 = t - 0.115
            if (dtWax2 in 0.0..0.03) {
                val env = exp(-dtWax2 * 140.0)
                val crack = bpCrack.process(w) * 1.3
                l += crack * env * 0.55
                r += crack * env * 0.85
            }

            // 2. Crisp layered parchment fold-out with tactile micro-crinkles (0.18s .. 1.05s)
            if (t in 0.16..1.10) {
                val wave1 = if (t in 0.16..0.62) sin(PI * (t - 0.16) / 0.46) else 0.0
                val wave2 = if (t in 0.54..1.06) sin(PI * (t - 0.54) / 0.52) else 0.0
                val micro = 0.65 + 0.35 * sin(2.0 * PI * 17.5 * t) * sin(2.0 * PI * 6.3 * t)
                val crinkle = bpPaper.process(w) * (wave1 * 0.70 + wave2 * 0.55) * micro
                l += crinkle * 0.85
                r += crinkle * 1.05
            }

            // 3. Subtle warm leather-on-desk low thump at 0.05s
            if (t < 0.25) {
                val thud = lpDesk.process(w) * exp(-t * 18.0) * 0.65
                l += thud
                r += thud
            }
            left[i] = l
            right[i] = r
        }
        applyHallReverb(left, right, wet = 0.22)
        playStereoBuffers(left, right, gain = 0.85)
    }

    /**
     * Sweeping stereo mountain snowstorm gust + distant ominous winter thunder roll.
     */
    suspend fun playBlizzardWind() = withContext(Dispatchers.IO) {
        val dur = 2.2
        val n = (SAMPLE_RATE * dur).toInt()
        val left = DoubleArray(n)
        val right = DoubleArray(n)
        val rng = Random(44102)
        var pinkL = 0.0
        var pinkR = 0.0
        var b0 = 0.0
        var b1 = 0.0
        var b2 = 0.0
        val lpThunder = BiquadFilter.lowPass(SAMPLE_RATE, 115.0, 0.7)

        for (i in 0 until n) {
            val t = i.toDouble() / SAMPLE_RATE
            val env = sin(PI * (t / dur).coerceIn(0.0, 1.0))
            val wL = rng.nextDouble(-1.0, 1.0)
            val wR = rng.nextDouble(-1.0, 1.0)

            // Pinkish stereo wind bed sweeping left -> right
            b0 = 0.997 * b0 + wL * 0.030
            b1 = 0.985 * b1 + wL * 0.045
            b2 = 0.950 * b2 + wL * 0.065
            val pink = b0 + b1 + b2

            val sweepFreq = 310.0 + 210.0 * sin(2.0 * PI * 0.42 * t + 0.4)
            val alpha = (2.0 * PI * sweepFreq / SAMPLE_RATE).coerceIn(0.01, 0.18)
            pinkL += alpha * (wL - pinkL)
            pinkR += (alpha * 0.92) * (wR - pinkR)

            val pan = 0.5 + 0.35 * sin(2.0 * PI * 0.45 * t)
            val whistle = sin(2.0 * PI * sweepFreq * t + 0.6 * sin(t * 4.5)) * 0.06 * env
            val thunder = lpThunder.process(wL + wR) * 1.9 * exp(-((t - 0.65) * (t - 0.65)) / 0.28)

            left[i] = (pink * 0.85 + pinkL * 1.4 * (1.0 - pan * 0.4) + whistle + thunder) * env
            right[i] = (pink * 0.85 + pinkR * 1.4 * (0.6 + pan * 0.4) - whistle * 0.8 + thunder * 0.92) * env
        }
        applyHallReverb(left, right, wet = 0.32)
        playStereoBuffers(left, right, gain = 0.92)
    }

    /**
     * Eerie Gothic séance atmosphere: candle flame flare + haunting warm minor cello/glass-harmonica swell.
     */
    suspend fun playCandleAndSeanceHum() = withContext(Dispatchers.IO) {
        val dur = 2.1
        val n = (SAMPLE_RATE * dur).toInt()
        val left = DoubleArray(n)
        val right = DoubleArray(n)
        val rng = Random(44103)
        val bpFlame = BiquadFilter.bandPass(SAMPLE_RATE, 950.0, 0.7)
        // Dark cinematic D-minor-9 pad (D2, A2, D3, F3, E4, A4) with gentle stereo detuning
        val notesL = doubleArrayOf(73.42, 110.00, 146.83, 174.61, 329.63, 440.00)
        val notesR = doubleArrayOf(73.15, 110.35, 146.42, 175.10, 328.90, 441.20)
        val weights = doubleArrayOf(0.32, 0.24, 0.22, 0.18, 0.10, 0.07)

        for (i in 0 until n) {
            val t = i.toDouble() / SAMPLE_RATE
            val swell = (t / 0.55).coerceIn(0.0, 1.0) * ((dur - t) / 0.75).coerceIn(0.0, 1.0)
            val vib = 1.0 + 0.004 * sin(2.0 * PI * 4.8 * t)

            var l = 0.0
            var r = 0.0
            for (k in notesL.indices) {
                val pL = 2.0 * PI * notesL[k] * vib * t
                val pR = 2.0 * PI * notesR[k] * vib * t
                // Warm bowed string harmonic mix (fundamental + soft 2nd + 3rd)
                l += (sin(pL) * 0.72 + sin(pL * 2.0) * 0.20 + sin(pL * 3.0) * 0.08) * weights[k]
                r += (sin(pR) * 0.72 + sin(pR * 2.0) * 0.20 + sin(pR * 3.0) * 0.08) * weights[k]
            }
            // Candle drape whoosh in first 0.45s
            if (t < 0.48) {
                val fEnv = sin(PI * t / 0.48)
                val whoosh = bpFlame.process(rng.nextDouble(-1.0, 1.0)) * fEnv * 0.45
                l += whoosh * 0.9
                r += whoosh * 1.1
            }
            left[i] = l * swell
            right[i] = r * swell
        }
        applyHallReverb(left, right, wet = 0.45)
        playStereoBuffers(left, right, gain = 0.85)
    }

    /**
     * Authentic modal cathedral/grandfather clock midnight toll (inharmonic bronze partials!)
     * cut abruptly by a heavy vintage brass breaker snap + sparking chandelier filament crackle!
     */
    suspend fun playMidnightClockAndBlackout() = withContext(Dispatchers.IO) {
        val dur = 2.25
        val n = (SAMPLE_RATE * dur).toInt()
        val left = DoubleArray(n)
        val right = DoubleArray(n)
        val rng = Random(44104)
        // True acoustic bronze bell partial ratios & decays (hum, prime, minor-3rd tierce, quint, nominal, superquint)
        val ratios = doubleArrayOf(0.50, 1.00, 1.183, 1.506, 2.00, 2.514, 3.011, 4.16)
        val amps = doubleArrayOf(0.45, 0.55, 0.34, 0.20, 0.28, 0.14, 0.11, 0.06)
        val decays = doubleArrayOf(1.1, 1.5, 2.1, 2.8, 3.4, 4.6, 5.8, 8.2)
        val baseFreq = 164.81 // Deep E3 bronze bell
        val hpSpark = BiquadFilter.highPass(SAMPLE_RATE, 2800.0, 1.1)

        for (i in 0 until n) {
            val t = i.toDouble() / SAMPLE_RATE
            var l = 0.0
            var r = 0.0

            // Deep bronze midnight bell strike at t = 0.04s
            if (t >= 0.04) {
                val dt = t - 0.04
                var bellL = 0.0
                var bellR = 0.0
                for (k in ratios.indices) {
                    val f = baseFreq * ratios[k]
                    val e = exp(-dt * decays[k]) * (1.0 - exp(-dt * 180.0))
                    // Slight stereo detune gives rich authentic bell shimmer
                    bellL += sin(2.0 * PI * f * dt) * amps[k] * e
                    bellR += sin(2.0 * PI * (f * 1.0025) * dt + 0.3) * amps[k] * e
                }
                l += bellL * 0.72
                r += bellR * 0.72
            }

            // Sharp electrical chandelier blackout snap ("КЛАЦ!") at t = 1.08s
            val dtSnap = t - 1.08
            if (dtSnap in 0.0..0.09) {
                val snapEnv = exp(-dtSnap * 75.0)
                val mech = (sin(2.0 * PI * 1450.0 * dtSnap) * 0.45 +
                    sin(2.0 * PI * 320.0 * dtSnap) * 0.55 +
                    rng.nextDouble(-0.7, 0.7)) * snapEnv * 1.25
                l += mech
                r += mech * 0.92
            }

            // Chandelier bulb electrical arc crackle (1.10s .. 1.62s)
            val dtArc = t - 1.10
            if (dtArc in 0.0..0.55) {
                val burst = if (sin(dtArc * 74.0) > 0.45) 1.0 else 0.15
                val spark = hpSpark.process(rng.nextDouble(-1.0, 1.0)) * exp(-dtArc * 5.5) * burst * 0.75
                l += spark * 0.65
                r += spark * 1.15
            }
            left[i] = l
            right[i] = r
        }
        applyHallReverb(left, right, wet = 0.42)
        playStereoBuffers(left, right, gain = 0.92)
    }

    /**
     * Cinema-grade 1924 revolver gunshot (supersonic crack + sub-bass chest thump + stone hall echo)
     * followed 190ms later by 42 spatially panned crystalline mirror shards exploding across stereo!
     */
    suspend fun playGunshotAndMirrorShatter() = withContext(Dispatchers.IO) {
        val dur = 2.65
        val n = (SAMPLE_RATE * dur).toInt()
        val left = DoubleArray(n)
        val right = DoubleArray(n)
        val rng = Random(44105)
        val lpGun = BiquadFilter.lowPass(SAMPLE_RATE, 620.0, 0.7)
        val bpCrack = BiquadFilter.bandPass(SAMPLE_RATE, 1850.0, 0.8)

        // 42 crystal glass shards with spatial L/R stereo pan & natural falling bounce rhythm
        data class Shard(val start: Double, val freq: Double, val decay: Double, val amp: Double, val panL: Double, val panR: Double)
        val shards = List(42) { idx ->
            val cluster = if (idx < 16) 0.19 + rng.nextDouble(0.0, 0.22) else 0.36 + (idx - 16) * 0.048 + rng.nextDouble(0.0, 0.06)
            val freq = rng.nextDouble(2100.0, 7400.0)
            val decay = rng.nextDouble(16.0, 42.0)
            val amp = rng.nextDouble(0.08, 0.24) * if (idx < 16) 1.25 else 0.85
            val pan = rng.nextDouble(0.08, 0.92)
            Shard(cluster, freq, decay, amp, sqrt(1.0 - pan), sqrt(pan))
        }

        for (i in 0 until n) {
            val t = i.toDouble() / SAMPLE_RATE
            val wL = rng.nextDouble(-1.0, 1.0)
            val wR = rng.nextDouble(-1.0, 1.0)
            var l = 0.0
            var r = 0.0

            // 1. Revolver muzzle crack + massive low-end body + hall explosion
            if (t < 1.15) {
                val sharpCrack = exp(-t * 58.0)
                val bodyEnv = exp(-t * 8.2)
                val tailEnv = exp(-t * 2.8)
                val subPunch = sin(2.0 * PI * (128.0 * exp(-t * 14.0) + 34.0) * t) * bodyEnv * 1.15
                val crackL = (wL * 0.95 * sharpCrack + bpCrack.process(wL) * 0.85 * bodyEnv + lpGun.process(wL) * 1.35 * tailEnv)
                val crackR = (wR * 0.95 * sharpCrack + bpCrack.process(wR) * 0.85 * bodyEnv + lpGun.process(wR) * 1.35 * tailEnv)
                l += (subPunch + crackL) * 1.25
                r += (subPunch + crackR) * 1.25
            }

            // 2. Initial heavy glass impact fracture burst at 0.19s
            val dtBreak = t - 0.19
            if (dtBreak in 0.0..0.34) {
                val e = exp(-dtBreak * 11.5)
                l += wL * e * 0.52
                r += wR * e * 0.58
            }

            // 3. 42 sparkling stereo crystal mirror shards raining onto parquet floor
            for (s in shards) {
                val dt = t - s.start
                if (dt in 0.0..0.38) {
                    val e = exp(-dt * s.decay)
                    // Inharmonic glass mode triplet
                    val ping = (sin(2.0 * PI * s.freq * dt) * 0.55 +
                        sin(2.0 * PI * s.freq * 1.37 * dt) * 0.28 +
                        sin(2.0 * PI * s.freq * 2.13 * dt) * 0.17) * e * s.amp
                    l += ping * s.panL
                    r += ping * s.panR
                }
            }
            left[i] = l
            right[i] = r
        }
        applyHallReverb(left, right, wet = 0.44)
        playStereoBuffers(left, right, gain = 0.98)
    }

    /**
     * Heavy wrought-iron chains rattling across oak manor doors + massive deadbolt slam.
     */
    suspend fun playChainRattle() = withContext(Dispatchers.IO) {
        val dur = 1.45
        val n = (SAMPLE_RATE * dur).toInt()
        val left = DoubleArray(n)
        val right = DoubleArray(n)
        val rng = Random(44106)
        data class LinkHit(val start: Double, val freq: Double, val pan: Double, val vol: Double)
        val hits = listOf(
            LinkHit(0.03, 680.0, 0.25, 0.72),
            LinkHit(0.11, 940.0, 0.40, 0.85),
            LinkHit(0.19, 1210.0, 0.55, 0.68),
            LinkHit(0.28, 790.0, 0.72, 0.90),
            LinkHit(0.39, 1080.0, 0.35, 0.75),
            LinkHit(0.52, 620.0, 0.62, 0.95),
            LinkHit(0.66, 860.0, 0.50, 1.05)
        )
        val lpSlam = BiquadFilter.lowPass(SAMPLE_RATE, 190.0, 0.8)

        for (i in 0 until n) {
            val t = i.toDouble() / SAMPLE_RATE
            val w = rng.nextDouble(-1.0, 1.0)
            var l = 0.0
            var r = 0.0
            for (h in hits) {
                val dt = t - h.start
                if (dt in 0.0..0.32) {
                    val env = exp(-dt * 24.0)
                    // Metallic wrought-iron inharmonic cluster
                    val metal = (sin(2.0 * PI * h.freq * dt) * 0.42 +
                        sin(2.0 * PI * h.freq * 1.57 * dt) * 0.31 +
                        sin(2.0 * PI * h.freq * 2.38 * dt) * 0.22 +
                        sin(2.0 * PI * h.freq * 3.41 * dt) * 0.14 +
                        w * 0.22 * exp(-dt * 60.0)) * env * h.vol
                    l += metal * sqrt(1.0 - h.pan)
                    r += metal * sqrt(h.pan)
                }
            }
            // Heavy oak door + iron padlock slam at 0.66s
            val dtSlam = t - 0.66
            if (dtSlam in 0.0..0.45) {
                val thump = (sin(2.0 * PI * (86.0 * exp(-dtSlam * 8.0) + 32.0) * dtSlam) * 1.1 +
                    lpSlam.process(w) * 0.85) * exp(-dtSlam * 9.5)
                l += thump
                r += thump
            }
            left[i] = l
            right[i] = r
        }
        applyHallReverb(left, right, wet = 0.38)
        playStereoBuffers(left, right, gain = 0.92)
    }

    /**
     * Deep cinema page-turn + subtle warm sub-bass dramatic pulse for dialogue panels.
     */
    suspend fun playComicPanelPop() = withContext(Dispatchers.IO) {
        val dur = 0.42
        val n = (SAMPLE_RATE * dur).toInt()
        val left = DoubleArray(n)
        val right = DoubleArray(n)
        val rng = Random(44107)
        val bpSwoosh = BiquadFilter.bandPass(SAMPLE_RATE, 720.0, 0.9)

        for (i in 0 until n) {
            val t = i.toDouble() / SAMPLE_RATE
            val w = rng.nextDouble(-1.0, 1.0)
            val swoosh = bpSwoosh.process(w) * sin(PI * (t / 0.18).coerceIn(0.0, 1.0)) * 0.45
            val sub = sin(2.0 * PI * (92.0 * exp(-t * 7.0) + 38.0) * t) * exp(-t * 11.0) * 0.72
            left[i] = swoosh * 0.9 + sub
            right[i] = swoosh * 1.1 + sub
        }
        applyHallReverb(left, right, wet = 0.24)
        playStereoBuffers(left, right, gain = 0.78)
    }

    /**
     * Chilling reverse-reverb spectral vortex pulling Evelyn's spirit into the Mirror's crack!
     */
    suspend fun playMirrorVortexPull() = withContext(Dispatchers.IO) {
        val dur = 2.15
        val n = (SAMPLE_RATE * dur).toInt()
        val left = DoubleArray(n)
        val right = DoubleArray(n)
        val rng = Random(44108)
        var phaseL = 0.0
        var phaseR = 0.0
        var lpL = 0.0
        var lpR = 0.0

        for (i in 0 until n) {
            val t = i.toDouble() / SAMPLE_RATE
            val p = (t / dur).coerceIn(0.0, 1.0)
            // Classic cinematic reverse-suction swell peaking at 0.74 then snapping into void
            val env = if (p < 0.74) {
                val u = p / 0.74
                u * u * u
            } else {
                exp(-(p - 0.74) * 16.0)
            }
            val freq = 135.0 + 780.0 * p * p
            phaseL += 2.0 * PI * freq / SAMPLE_RATE
            phaseR += 2.0 * PI * (freq * 1.012) / SAMPLE_RATE

            val alpha = (0.015 + 0.18 * p).coerceIn(0.01, 0.25)
            lpL += alpha * (rng.nextDouble(-1.0, 1.0) - lpL)
            lpR += alpha * (rng.nextDouble(-1.0, 1.0) - lpR)

            val ghostVoiceL = sin(phaseL) * 0.34 + sin(phaseL * 1.5) * 0.24 + sin(phaseL * 2.01) * 0.14
            val ghostVoiceR = sin(phaseR) * 0.34 + sin(phaseR * 1.5) * 0.24 + sin(phaseR * 2.01) * 0.14
            val subDrop = sin(2.0 * PI * (72.0 - 28.0 * p) * t) * 0.55

            // Snap-impact glass shimmer right at peak p = 0.74
            val dtSnap = t - dur * 0.74
            val snap = if (dtSnap in 0.0..0.45) {
                sin(2.0 * PI * 1568.0 * dtSnap) * exp(-dtSnap * 9.0) * 0.42
            } else 0.0

            left[i] = (ghostVoiceL + lpL * 1.15 + subDrop) * env + snap
            right[i] = (ghostVoiceR + lpR * 1.15 + subDrop) * env - snap * 0.85
        }
        applyHallReverb(left, right, wet = 0.48)
        playStereoBuffers(left, right, gain = 0.90)
    }

    /**
     * Haunting crystalline mirror hum & ghost whisper ping when both hear each other through the glass.
     */
    suspend fun playMirrorAlertPing() = withContext(Dispatchers.IO) {
        val dur = 1.45
        val n = (SAMPLE_RATE * dur).toInt()
        val left = DoubleArray(n)
        val right = DoubleArray(n)
        val rng = Random(44109)
        val bpWhisper = BiquadFilter.bandPass(SAMPLE_RATE, 1950.0, 2.2)

        for (i in 0 until n) {
            val t = i.toDouble() / SAMPLE_RATE
            val env = (t / 0.06).coerceIn(0.0, 1.0) * exp(-t * 2.5)
            val tremL = 0.8 + 0.2 * sin(2.0 * PI * 6.2 * t)
            val tremR = 0.8 + 0.2 * cos(2.0 * PI * 6.2 * t)
            val glassL = (sin(2.0 * PI * 659.25 * t) * 0.38 +
                sin(2.0 * PI * 987.77 * t) * 0.26 +
                sin(2.0 * PI * 1318.51 * t) * 0.16) * tremL
            val glassR = (sin(2.0 * PI * 661.0 * t) * 0.38 +
                sin(2.0 * PI * 985.5 * t) * 0.26 +
                sin(2.0 * PI * 1322.0 * t) * 0.16) * tremR
            val whisper = bpWhisper.process(rng.nextDouble(-1.0, 1.0)) * sin(PI * (t / 0.8).coerceIn(0.0, 1.0)) * 0.38

            left[i] = (glassL + whisper * 0.9) * env
            right[i] = (glassR + whisper * 1.1) * env
        }
        applyHallReverb(left, right, wet = 0.50)
        playStereoBuffers(left, right, gain = 0.82)
    }

    /**
     * Deep cinema thriller reveal sting: Hans-Zimmer low brass/sub boom + dark diminished string cluster.
     */
    suspend fun playDramaticChord() = withContext(Dispatchers.IO) {
        val dur = 2.2
        val n = (SAMPLE_RATE * dur).toInt()
        val left = DoubleArray(n)
        val right = DoubleArray(n)
        // Dark cinematic D-minor-flat-5 thriller chord across bass & strings
        val freqsL = doubleArrayOf(55.0, 73.42, 110.0, 174.61, 207.65, 329.63)
        val freqsR = doubleArrayOf(55.2, 73.12, 110.4, 174.10, 208.30, 328.70)
        val amps = doubleArrayOf(0.45, 0.40, 0.28, 0.22, 0.18, 0.12)

        for (i in 0 until n) {
            val t = i.toDouble() / SAMPLE_RATE
            val attack = (t / 0.07).coerceIn(0.0, 1.0)
            val decay = exp(-t * 1.35)
            // Sub-bass impact drop
            val boom = sin(2.0 * PI * (78.0 * exp(-t * 5.0) + 36.0) * t) * exp(-t * 2.8) * 0.85

            var sL = 0.0
            var sR = 0.0
            for (k in freqsL.indices) {
                val pL = 2.0 * PI * freqsL[k] * t
                val pR = 2.0 * PI * freqsR[k] * t
                // Rich saw-like warm brass saturation via soft harmonic series
                sL += (sin(pL) * 0.65 + sin(pL * 2.0) * 0.24 + sin(pL * 3.0) * 0.11) * amps[k]
                sR += (sin(pR) * 0.65 + sin(pR * 2.0) * 0.24 + sin(pR * 3.0) * 0.11) * amps[k]
            }
            left[i] = (boom + tanh(sL * 1.6) * 0.72) * attack * decay
            right[i] = (boom + tanh(sR * 1.6) * 0.72) * attack * decay
        }
        applyHallReverb(left, right, wet = 0.45)
        playStereoBuffers(left, right, gain = 0.94)
    }

    /**
     * Emotional finale: deep warm acoustic double-heartbeat ("тук-тук... тук-тук")
     * blooming into a lush stereo bittersweet D-minor-add9 piano/pad resolution as palms touch glass!
     */
    suspend fun playHeartbeatMirrorFinale() = withContext(Dispatchers.IO) {
        val dur = 2.8
        val n = (SAMPLE_RATE * dur).toInt()
        val left = DoubleArray(n)
        val right = DoubleArray(n)
        val beats = listOf(0.08 to 1.0, 0.34 to 0.68, 1.02 to 1.0, 1.28 to 0.68)
        val chordL = doubleArrayOf(146.83, 220.00, 261.63, 329.63, 440.00, 659.25)
        val chordR = doubleArrayOf(146.45, 220.45, 261.10, 330.30, 439.10, 660.80)
        val cAmp = doubleArrayOf(0.30, 0.26, 0.20, 0.20, 0.14, 0.08)

        for (i in 0 until n) {
            val t = i.toDouble() / SAMPLE_RATE
            var hb = 0.0
            for ((start, w) in beats) {
                val dt = t - start
                if (dt in 0.0..0.24) {
                    val env = sin(PI * (dt / 0.045).coerceIn(0.0, 0.5)) * exp(-dt * 14.5)
                    hb += (sin(2.0 * PI * (56.0 * exp(-dt * 4.0) + 32.0) * dt) * 0.85 +
                        sin(2.0 * PI * 92.0 * dt) * 0.15) * env * w * 1.15
                }
            }

            var padL = 0.0
            var padR = 0.0
            if (t > 0.38) {
                val dt = t - 0.38
                val swell = (dt / 0.65).coerceIn(0.0, 1.0) * ((dur - t) / 0.85).coerceIn(0.0, 1.0)
                for (k in chordL.indices) {
                    padL += (sin(2.0 * PI * chordL[k] * t) * 0.78 + sin(2.0 * PI * chordL[k] * 2.0 * t) * 0.14) * cAmp[k]
                    padR += (sin(2.0 * PI * chordR[k] * t) * 0.78 + sin(2.0 * PI * chordR[k] * 2.0 * t) * 0.14) * cAmp[k]
                }
                padL *= swell * 0.78
                padR *= swell * 0.78
            }
            left[i] = hb + padL
            right[i] = hb + padR
        }
        applyHallReverb(left, right, wet = 0.48)
        playStereoBuffers(left, right, gain = 0.94)
    }

    // =========================================================================
    // DSP HELPERS — BIQUAD FILTER & MULTI-TAP STEREO GOTHIC HALL REVERB
    // =========================================================================

    private class BiquadFilter(
        private val b0: Double,
        private val b1: Double,
        private val b2: Double,
        private val a1: Double,
        private val a2: Double
    ) {
        private var x1 = 0.0
        private var x2 = 0.0
        private var y1 = 0.0
        private var y2 = 0.0

        fun process(x0: Double): Double {
            val y0 = b0 * x0 + b1 * x1 + b2 * x2 - a1 * y1 - a2 * y2
            x2 = x1
            x1 = x0
            y2 = y1
            y1 = y0
            return y0
        }

        companion object {
            fun lowPass(sampleRate: Int, freq: Double, q: Double): BiquadFilter {
                val w0 = 2.0 * PI * freq / sampleRate
                val alpha = sin(w0) / (2.0 * q)
                val c = cos(w0)
                val a0 = 1.0 + alpha
                return BiquadFilter(
                    b0 = ((1.0 - c) / 2.0) / a0,
                    b1 = (1.0 - c) / a0,
                    b2 = ((1.0 - c) / 2.0) / a0,
                    a1 = (-2.0 * c) / a0,
                    a2 = (1.0 - alpha) / a0
                )
            }

            fun highPass(sampleRate: Int, freq: Double, q: Double): BiquadFilter {
                val w0 = 2.0 * PI * freq / sampleRate
                val alpha = sin(w0) / (2.0 * q)
                val c = cos(w0)
                val a0 = 1.0 + alpha
                return BiquadFilter(
                    b0 = ((1.0 + c) / 2.0) / a0,
                    b1 = (-(1.0 + c)) / a0,
                    b2 = ((1.0 + c) / 2.0) / a0,
                    a1 = (-2.0 * c) / a0,
                    a2 = (1.0 - alpha) / a0
                )
            }

            fun bandPass(sampleRate: Int, freq: Double, q: Double): BiquadFilter {
                val w0 = 2.0 * PI * freq / sampleRate
                val alpha = sin(w0) / (2.0 * q)
                val c = cos(w0)
                val a0 = 1.0 + alpha
                return BiquadFilter(
                    b0 = alpha / a0,
                    b1 = 0.0,
                    b2 = -alpha / a0,
                    a1 = (-2.0 * c) / a0,
                    a2 = (1.0 - alpha) / a0
                )
            }
        }
    }

    /**
     * Multi-tap stereo cross-feeding hall reverb simulating a tall 1924 stone mansion hall.
     */
    private fun applyHallReverb(left: DoubleArray, right: DoubleArray, wet: Double) {
        val n = left.size
        val tapDelaysL = intArrayOf(1327, 2539, 4127, 6311, 9137, 13417)
        val tapDelaysR = intArrayOf(1511, 2803, 4493, 6829, 9851, 14293)
        val tapGains = doubleArrayOf(0.46, 0.36, 0.28, 0.21, 0.14, 0.09)

        val wetL = DoubleArray(n)
        val wetR = DoubleArray(n)
        for (t in tapDelaysL.indices) {
            val dL = tapDelaysL[t]
            val dR = tapDelaysR[t]
            val g = tapGains[t]
            for (i in dL until n) {
                wetL[i] += (left[i - dL] * 0.72 + right[i - dL] * 0.28) * g
            }
            for (i in dR until n) {
                wetR[i] += (right[i - dR] * 0.72 + left[i - dR] * 0.28) * g
            }
        }
        // Subtle warmth damping on reverb tail
        var lpL = 0.0
        var lpR = 0.0
        val dry = 1.0 - wet * 0.35
        for (i in 0 until n) {
            lpL += (wetL[i] - lpL) * 0.32
            lpR += (wetR[i] - lpR) * 0.32
            left[i] = left[i] * dry + lpL * wet
            right[i] = right[i] * dry + lpR * wet
        }
    }

    private fun clampToShort(value: Double): Short =
        value.toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()

    private fun playStereoBuffers(left: DoubleArray, right: DoubleArray, gain: Double = 0.9) {
        if (!soundEnabled) return
        val frames = left.size
        val interleaved = ShortArray(frames * 2)
        // Soft analog limiter via tanh so loud transients stay punchy and never clip harshly
        for (i in 0 until frames) {
            interleaved[i * 2] = clampToShort(tanh(left[i] * gain) * 28500.0)
            interleaved[i * 2 + 1] = clampToShort(tanh(right[i] * gain) * 28500.0)
        }
        var track: AudioTrack? = null
        try {
            val minBuf = AudioTrack.getMinBufferSize(
                SAMPLE_RATE,
                AudioFormat.CHANNEL_OUT_STEREO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            val bytesNeeded = maxOf(minBuf, interleaved.size * 2)
            track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                        .build()
                )
                .setBufferSizeInBytes(bytesNeeded)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            track.write(interleaved, 0, interleaved.size)
            track.play()
            val durationMs = (frames * 1000L / SAMPLE_RATE) + 60L
            Thread.sleep(durationMs)
        } catch (_: Throwable) {
            // Silently ignore in headless/no-audio environments
        } finally {
            try {
                track?.stop()
                track?.release()
            } catch (_: Throwable) {
            }
        }
    }

    private fun playMonoBuffer(buffer: ShortArray) {
        if (!soundEnabled) return
        var track: AudioTrack? = null
        try {
            val minBuf = AudioTrack.getMinBufferSize(
                MONO_RATE,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            val bytesNeeded = maxOf(minBuf, buffer.size * 2)
            track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(MONO_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(bytesNeeded)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            track.write(buffer, 0, buffer.size)
            track.play()
            val durationMs = (buffer.size * 1000L / MONO_RATE) + 40L
            Thread.sleep(durationMs)
        } catch (_: Throwable) {
            // Silently ignore in headless/no-audio environments
        } finally {
            try {
                track?.stop()
                track?.release()
            } catch (_: Throwable) {
            }
        }
    }
}
