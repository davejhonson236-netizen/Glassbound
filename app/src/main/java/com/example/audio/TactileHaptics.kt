package com.example.audio

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/**
 * Tactile haptic engine tailored for Glassbound's physical & spectral mechanisms.
 * Uses Android VibrationEffect safely (guarded with runCatching so headless/test devices never crash).
 */
object TactileHaptics {
    @Volatile
    var enabled: Boolean = true

    @Volatile
    private var lastLightTickMs: Long = 0L

    @Volatile
    private var lastFrostMs: Long = 0L

    /** Subtle crisp tick for graphite shading, frequency tuning, rotary passes, and weight detents. */
    fun lightTick(context: Context, minIntervalMs: Long = 45L) {
        if (!enabled) return
        val now = System.currentTimeMillis()
        if (now - lastLightTickMs < minIntervalMs) return
        lastLightTickMs = now
        vibrateOneShot(context, durationMs = 12L, amplitude = 55)
    }

    /** Punchy mechanical brass detent for trunk drums, clockwork gears, and sliding frames. */
    fun mechanicalClick(context: Context) {
        if (!enabled) return
        vibrateOneShot(context, durationMs = 22L, amplitude = 130)
    }

    /** Double rattle buzz for wrong codes, locked mechanisms, or missing required tools. */
    fun errorBuzz(context: Context) {
        if (!enabled) return
        vibrateWaveform(
            context = context,
            timings = longArrayOf(0L, 34L, 48L, 42L),
            amplitudes = intArrayOf(0, 170, 0, 195)
        )
    }

    /** Rising double-tap harmonic pulse for Echo resonance, mirror sync, ember calibration, and partner events. */
    fun resonancePulse(context: Context) {
        if (!enabled) return
        vibrateWaveform(
            context = context,
            timings = longArrayOf(0L, 22L, 38L, 44L),
            amplitudes = intArrayOf(0, 95, 0, 165)
        )
    }

    /** Gentle crystalline crackle vibration while melting frost with the Memory Candle. */
    fun frostShimmer(context: Context, minIntervalMs: Long = 105L) {
        if (!enabled) return
        val now = System.currentTimeMillis()
        if (now - lastFrostMs < minIntervalMs) return
        lastFrostMs = now
        vibrateOneShot(context, durationMs = 15L, amplitude = 72)
    }

    /** Heavy brass latch / deadbolt thud for unlocking the Trunk, Grandfather Clock, and Study Door finale. */
    fun heavyUnlock(context: Context) {
        if (!enabled) return
        vibrateWaveform(
            context = context,
            timings = longArrayOf(0L, 28L, 55L, 78L),
            amplitudes = intArrayOf(0, 150, 0, 235)
        )
    }

    private fun resolveVibrator(context: Context): Vibrator? = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            manager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }.getOrNull()

    private fun vibrateOneShot(context: Context, durationMs: Long, amplitude: Int) {
        runCatching {
            val vibrator = resolveVibrator(context) ?: return
            if (!vibrator.hasVibrator()) return
            val safeAmp = if (vibrator.hasAmplitudeControl()) {
                amplitude.coerceIn(1, 255)
            } else {
                VibrationEffect.DEFAULT_AMPLITUDE
            }
            vibrator.vibrate(VibrationEffect.createOneShot(durationMs, safeAmp))
        }
    }

    private fun vibrateWaveform(context: Context, timings: LongArray, amplitudes: IntArray) {
        runCatching {
            val vibrator = resolveVibrator(context) ?: return
            if (!vibrator.hasVibrator()) return
            if (vibrator.hasAmplitudeControl()) {
                vibrator.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
            } else {
                vibrator.vibrate(VibrationEffect.createWaveform(timings, -1))
            }
        }
    }
}
