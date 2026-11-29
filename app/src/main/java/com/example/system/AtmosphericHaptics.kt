package com.example.system

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.example.data.model.HapticIntensity

/**
 * Tactile meteorology engine providing distinct hardware haptic waveforms for
 * critical atmospheric updates (tornado emergencies, severe cells, barometric drops, radar ticks).
 */
class AtmosphericHaptics(context: Context) {

    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        manager?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    fun triggerTornadoEmergency(enabled: Boolean, intensity: HapticIntensity) {
        if (!enabled) return
        val amp = (255 * intensity.multiplier).toInt().coerceIn(80, 255)
        val timings = longArrayOf(0, 180, 90, 180, 90, 320)
        val amplitudes = intArrayOf(0, amp, 0, amp, 0, amp)
        playWaveform(timings, amplitudes)
    }

    fun triggerSevereStormAlert(enabled: Boolean, intensity: HapticIntensity) {
        if (!enabled) return
        val amp = (220 * intensity.multiplier).toInt().coerceIn(60, 255)
        val timings = longArrayOf(0, 120, 80, 180)
        val amplitudes = intArrayOf(0, amp, 0, amp)
        playWaveform(timings, amplitudes)
    }

    fun triggerBarometricShift(enabled: Boolean, intensity: HapticIntensity) {
        if (!enabled) return
        val amp = (155 * intensity.multiplier).toInt().coerceIn(45, 220)
        val timings = longArrayOf(0, 55, 50, 85)
        val amplitudes = intArrayOf(0, amp, 0, (amp * 0.7f).toInt().coerceAtLeast(30))
        playWaveform(timings, amplitudes)
    }

    fun triggerTelemetryTick(enabled: Boolean, intensity: HapticIntensity) {
        if (!enabled) return
        val amp = (110 * intensity.multiplier).toInt().coerceIn(30, 180)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching {
                vibrator?.vibrate(VibrationEffect.createOneShot(22L, amp))
            }
        } else {
            @Suppress("DEPRECATION")
            runCatching { vibrator?.vibrate(22L) }
        }
    }

    private fun playWaveform(timings: LongArray, amplitudes: IntArray) {
        val vib = vibrator ?: return
        if (!vib.hasVibrator()) return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                if (vib.hasAmplitudeControl()) {
                    vib.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
                } else {
                    vib.vibrate(VibrationEffect.createWaveform(timings, -1))
                }
            } else {
                @Suppress("DEPRECATION")
                vib.vibrate(timings, -1)
            }
        }
    }
}
