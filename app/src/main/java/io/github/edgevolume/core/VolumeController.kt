package io.github.edgevolume.core

import android.content.Context
import android.media.AudioManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import io.github.edgevolume.data.HapticTrigger
import io.github.edgevolume.data.PrefsRepository

class VolumeController(
    private val context: Context,
    private val prefs: PrefsRepository
) {

    private val audioManager: AudioManager by lazy {
        context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    }

    private val vibrator: Vibrator? by lazy {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vm?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    fun showSystemVolumePanel() {
        audioManager.adjustVolume(AudioManager.ADJUST_SAME, AudioManager.FLAG_SHOW_UI)
    }

    fun vibrateIfAllowed(trigger: HapticTrigger) {
        if (!prefs.shouldVibrate(trigger)) return
        val vib = vibrator ?: return
        if (!vib.hasVibrator()) return

        when (trigger) {
            HapticTrigger.VOLUME_TAP -> vibrateOneShot(18L, 110)
            HapticTrigger.DRAG_UNLOCK -> vibrateOneShot(32L, 180)
            HapticTrigger.EDGE_SWITCH -> vibrateOneShot(24L, 160)
            HapticTrigger.TAP_TO_DOCK -> vibrateOneShot(24L, 140)
            HapticTrigger.LOCATE -> vibrateLocatePattern()
        }
    }

    private fun vibrateOneShot(durationMs: Long, amplitude: Int) {
        val vib = vibrator ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vib.vibrate(VibrationEffect.createOneShot(durationMs, amplitude))
        } else {
            @Suppress("DEPRECATION")
            vib.vibrate(durationMs)
        }
    }

    private fun vibrateLocatePattern() {
        val vib = vibrator ?: return
        // 2x pulse pattern for Locate beacon
        val timings = longArrayOf(0L, 140L, 180L, 140L)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val amplitudes = intArrayOf(0, 220, 0, 220)
            vib.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
        } else {
            @Suppress("DEPRECATION")
            vib.vibrate(timings, -1)
        }
    }
}
