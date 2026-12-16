package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

object EchoSoundEngine {
    private const val SAMPLE_RATE = 22050

    @Volatile
    var soundEnabled: Boolean = true

    suspend fun playDialClick(pulses: Int = 1) = withContext(Dispatchers.IO) {
        val count = pulses.coerceIn(1, 10)
        val pulseMs = 55
        val totalSamples = (SAMPLE_RATE * (count * pulseMs + 60) / 1000)
        val buffer = ShortArray(totalSamples)
        for (p in 0 until count) {
            val startSample = p * SAMPLE_RATE * pulseMs / 1000
            val clickLen = SAMPLE_RATE * 14 / 1000
            for (i in 0 until clickLen) {
                val idx = startSample + i
                if (idx < totalSamples) {
                    val env = exp(-i.toDouble() / (clickLen * 0.25))
                    val tone = sin(2.0 * PI * 920.0 * i / SAMPLE_RATE) * 0.6 +
                        sin(2.0 * PI * 310.0 * i / SAMPLE_RATE) * 0.4
                    buffer[idx] = (tone * env * 14000).toInt().toShort()
                }
            }
        }
        playBuffer(buffer)
    }

    suspend fun playGhostEcho5Seconds() = withContext(Dispatchers.IO) {
        val durationSec = 4.6
        val totalSamples = (SAMPLE_RATE * durationSec).toInt()
        val buffer = ShortArray(totalSamples)
        // Spectral low whisper drone + 4 rotary dial click bursts at 0.7s, 1.8s, 2.8s, 3.7s
        val clickTimes = listOf(0.75, 1.80, 2.80, 3.65)
        for (i in 0 until totalSamples) {
            val t = i.toDouble() / SAMPLE_RATE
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
            buffer[i] = sample.toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        playBuffer(buffer)
    }

    suspend fun playClockChime() = withContext(Dispatchers.IO) {
        val durationSec = 2.4
        val totalSamples = (SAMPLE_RATE * durationSec).toInt()
        val buffer = ShortArray(totalSamples)
        val notes = listOf(0.0 to 329.63, 0.55 to 293.66, 1.1 to 261.63, 1.65 to 196.0)
        for (i in 0 until totalSamples) {
            val t = i.toDouble() / SAMPLE_RATE
            var acc = 0.0
            for ((start, freq) in notes) {
                val dt = t - start
                if (dt >= 0.0 && dt < 0.9) {
                    val env = exp(-dt * 4.2)
                    acc += (sin(2.0 * PI * freq * dt) * 0.7 + sin(2.0 * PI * freq * 2.0 * dt) * 0.3) * env
                }
            }
            buffer[i] = (acc * 12000.0).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        playBuffer(buffer)
    }

    suspend fun playMirrorResonance() = withContext(Dispatchers.IO) {
        val durationSec = 1.2
        val totalSamples = (SAMPLE_RATE * durationSec).toInt()
        val buffer = ShortArray(totalSamples)
        for (i in 0 until totalSamples) {
            val t = i.toDouble() / SAMPLE_RATE
            val env = sin(PI * (t / durationSec).coerceIn(0.0, 1.0))
            val tone = sin(2.0 * PI * 523.25 * t) * 0.45 +
                sin(2.0 * PI * 783.99 * t) * 0.35 +
                sin(2.0 * PI * 1046.5 * t) * 0.2
            buffer[i] = (tone * env * 11000.0).toInt().toShort()
        }
        playBuffer(buffer)
    }

    suspend fun playUnlockLatch() = withContext(Dispatchers.IO) {
        val durationSec = 0.45
        val totalSamples = (SAMPLE_RATE * durationSec).toInt()
        val buffer = ShortArray(totalSamples)
        for (i in 0 until totalSamples) {
            val t = i.toDouble() / SAMPLE_RATE
            var acc = 0.0
            if (t < 0.14) {
                acc += sin(2.0 * PI * 420.0 * t) * exp(-t * 26.0)
            }
            if (t > 0.16) {
                val dt = t - 0.16
                acc += (sin(2.0 * PI * 640.0 * dt) * 0.6 + sin(2.0 * PI * 960.0 * dt) * 0.4) * exp(-dt * 14.0)
            }
            buffer[i] = (acc * 13000.0).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        playBuffer(buffer)
    }

    private fun playBuffer(buffer: ShortArray) {
        if (!soundEnabled) return
        var track: AudioTrack? = null
        try {
            val minBuf = AudioTrack.getMinBufferSize(
                SAMPLE_RATE,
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
                        .setSampleRate(SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(bytesNeeded)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            track.write(buffer, 0, buffer.size)
            track.play()
            val durationMs = (buffer.size * 1000L / SAMPLE_RATE) + 40L
            Thread.sleep(durationMs)
        } catch (_: Throwable) {
            // Silently ignore on headless/no-audio environments; visual subtitles always show
        } finally {
            try {
                track?.stop()
                track?.release()
            } catch (_: Throwable) {
            }
        }
    }
}
