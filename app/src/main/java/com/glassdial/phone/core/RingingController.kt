package com.glassdial.phone.core

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.Ringtone
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.glassdial.phone.data.Prefs
import kotlinx.coroutines.flow.first

/** Plays/stops the user's chosen ringtone + vibration while an incoming call rings. */
object RingingController {
    private var ringtone: Ringtone? = null
    private var vibrating = false

    suspend fun start(c: Context) {
        stop(c)
        val uriStr = Prefs.ringtoneUri(c).first()
        val uri = if (uriStr != null) Uri.parse(uriStr)
        else RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
        ringtone = RingtoneManager.getRingtone(c, uri)?.apply {
            if (Build.VERSION.SDK_INT >= 28) isLooping = true
            audioAttributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val am = c.getSystemService(AudioManager::class.java)
            if (am?.ringerMode == AudioManager.RINGER_MODE_NORMAL) play()
        }
        if (Prefs.vibrateRing(c).first()) {
            val am = c.getSystemService(AudioManager::class.java)
            if (am?.ringerMode != AudioManager.RINGER_MODE_SILENT) {
                val vib: Vibrator? = if (Build.VERSION.SDK_INT >= 31)
                    c.getSystemService(VibratorManager::class.java)?.defaultVibrator
                else @Suppress("DEPRECATION") c.getSystemService(Vibrator::class.java)
                vib?.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 800, 600), 0))
                vibrating = true
            }
        }
    }

    fun stop(c: Context) {
        try { ringtone?.stop() } catch (_: Exception) {}
        ringtone = null
        if (vibrating) {
            val vib: Vibrator? = if (Build.VERSION.SDK_INT >= 31)
                c.getSystemService(VibratorManager::class.java)?.defaultVibrator
            else @Suppress("DEPRECATION") c.getSystemService(Vibrator::class.java)
            vib?.cancel()
            vibrating = false
        }
    }
}
