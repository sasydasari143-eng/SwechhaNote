package com.swechhanote.app.haptics

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

class HapticHelper(context: Context) {

    var enabled: Boolean = true

    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        manager?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    fun lightTap() {
        if (!enabled) return
        vibrateEffect(
            predefined = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) VibrationEffect.EFFECT_TICK else null,
            durationMs = 14L,
            amplitude = 70
        )
    }

    fun cardTap() {
        if (!enabled) return
        vibrateEffect(
            predefined = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) VibrationEffect.EFFECT_CLICK else null,
            durationMs = 20L,
            amplitude = 100
        )
    }

    fun themeSwitch() {
        if (!enabled) return
        vibrateWaveform(longArrayOf(0, 16, 35, 22), intArrayOf(0, 90, 0, 140))
    }

    fun micStart() {
        if (!enabled) return
        vibrateWaveform(longArrayOf(0, 28, 45, 36), intArrayOf(0, 140, 0, 210))
    }

    fun micStop() {
        if (!enabled) return
        vibrateEffect(
            predefined = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) VibrationEffect.EFFECT_HEAVY_CLICK else null,
            durationMs = 35L,
            amplitude = 180
        )
    }

    fun success() {
        if (!enabled) return
        vibrateWaveform(longArrayOf(0, 24, 50, 24, 50, 42), intArrayOf(0, 110, 0, 150, 0, 230))
    }

    fun delete() {
        if (!enabled) return
        vibrateEffect(null, 45L, 200)
    }

    private fun vibrateEffect(predefined: Int?, durationMs: Long, amplitude: Int) {
        val v = vibrator ?: return
        if (!v.hasVibrator()) return
        try {
            if (predefined != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                v.vibrate(VibrationEffect.createPredefined(predefined))
            } else {
                v.vibrate(VibrationEffect.createOneShot(durationMs, amplitude.coerceIn(1, 255)))
            }
        } catch (_: SecurityException) {
            // Safe fallback if permission denied on restricted device
        }
    }

    private fun vibrateWaveform(timings: LongArray, amplitudes: IntArray) {
        val v = vibrator ?: return
        if (!v.hasVibrator()) return
        try {
            v.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
        } catch (_: Exception) {
            vibrateEffect(null, 25L, 120)
        }
    }
}