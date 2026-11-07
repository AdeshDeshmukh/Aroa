package com.aroa.app.ui.animation

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/**
 * Somatic Haptic Engine: Delivers biologically calming, millisecond-synchronized
 * haptic waveforms that soothe the autonomic nervous system during cycle transitions.
 */
class SomaticHapticManager(private val context: Context) {

    private val vibrator: Vibrator? = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vibratorManager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vibratorManager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    } catch (e: Throwable) {
        null
    }

    /**
     * Calming double-beat somatic heartbeat sensation for Period Start Ceremony (lub-dub).
     * Mimics resting heart rate to signal physical safety and pelvic ease.
     */
    fun playHeartbeat() {
        runCatching {
            if (vibrator?.hasVibrator() == true) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    val timings = longArrayOf(0, 50, 110, 45)
                    val amplitudes = intArrayOf(0, 95, 0, 130)
                    val effect = VibrationEffect.createWaveform(timings, amplitudes, -1)
                    vibrator.vibrate(effect)
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(longArrayOf(0, 50, 110, 45), -1)
                }
            }
        }
    }

    /**
     * Deep grounding reset ripple: A smooth, slow-decaying somatic pulse.
     */
    fun playDeepResetRipple() {
        runCatching {
            if (vibrator?.hasVibrator() == true) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    val timings = longArrayOf(0, 30, 40, 60, 50, 80)
                    val amplitudes = intArrayOf(0, 140, 0, 90, 0, 50)
                    val effect = VibrationEffect.createWaveform(timings, amplitudes, -1)
                    vibrator.vibrate(effect)
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(80)
                }
            }
        }
    }

    /**
     * Ascending 3-stage vitality bloom tick for Period End Ceremony.
     * Starts soft and lifts upward to reflect ascending energy and dopamine.
     */
    fun playAscendingBloom() {
        runCatching {
            if (vibrator?.hasVibrator() == true) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    val timings = longArrayOf(0, 35, 60, 45, 60, 65)
                    val amplitudes = intArrayOf(0, 50, 0, 100, 0, 175)
                    val effect = VibrationEffect.createWaveform(timings, amplitudes, -1)
                    vibrator.vibrate(effect)
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(60)
                }
            }
        }
    }

    /**
     * Soft single bloom tick (backward compatibility).
     */
    fun playGentleBloom() {
        playAscendingBloom()
    }

    /**
     * Subtle micro-tick for box-breathing cadence alignment.
     */
    fun playBreathTick() {
        runCatching {
            if (vibrator?.hasVibrator() == true) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    vibrator.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK))
                }
            }
        }
    }
}
