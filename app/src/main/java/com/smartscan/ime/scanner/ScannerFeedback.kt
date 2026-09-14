package com.smartscan.ime.scanner

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.smartscan.ime.model.ScanSettings

class ScannerFeedback(private val context: Context) {
    private val toneGenerator = ToneGenerator(AudioManager.STREAM_MUSIC, 80)

    fun play(settings: ScanSettings) {
        if (settings.beep) {
            toneGenerator.startTone(ToneGenerator.TONE_PROP_BEEP, 120)
        }
        if (settings.vibrate) {
            vibrator()?.vibrate(VibrationEffect.createOneShot(70, VibrationEffect.DEFAULT_AMPLITUDE))
        }
    }

    fun release() {
        toneGenerator.release()
    }

    private fun vibrator(): Vibrator? {
        return if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
            context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            context.getSystemService(Vibrator::class.java)
        }
    }
}
