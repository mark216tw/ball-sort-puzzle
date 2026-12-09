package com.example.ballsort.util

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

class HapticsHelper(context: Context) {

    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        manager?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    @Volatile
    private var enabled: Boolean = true

    fun setEnabled(isEnabled: Boolean) {
        enabled = isEnabled
    }

    fun lightTap() {
        vibrate(durationMs = 16L, amplitude = 70)
    }

    fun success() {
        vibrate(durationMs = 32L, amplitude = 130)
    }

    fun error() {
        vibrate(durationMs = 45L, amplitude = 160)
    }

    private fun vibrate(durationMs: Long, amplitude: Int) {
        if (!enabled) return
        val vib = vibrator ?: return
        if (!vib.hasVibrator()) return
        try {
            vib.vibrate(VibrationEffect.createOneShot(durationMs, amplitude))
        } catch (_: SecurityException) {
            // Vibrate permission is optional; ignore if restricted by OEM
        }
    }
}
