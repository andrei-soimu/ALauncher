package dev.andrei.alauncher.data.focus

import android.app.NotificationChannel
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.RingtoneManager
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import android.util.Log
import androidx.annotation.RequiresApi

/**
 * Plays a notification's sound and vibration for an allowed app while a focus mode is on.
 *
 * DND mutes everything played as a *notification*, including by us, so the sound is played
 * on the alarm stream (which the mode allows) at the notification volume's level, and only
 * in normal ringer mode. Vibrate-only ringer mode vibrates; silent does nothing.
 */
class FocusAlerter(context: Context) {

    private val app = context.applicationContext
    private val audio = app.getSystemService(AudioManager::class.java)

    private fun debug(msg: String) { if (Log.isLoggable(TAG, Log.DEBUG)) Log.d(TAG, msg) }

    fun alert(channel: NotificationChannel?) {
        val ringer = userRingerMode()
        debug("alert: ringer=$ringer channel=${channel?.id} sound=${channel?.sound}")
        when (ringer) {
            AudioManager.RINGER_MODE_SILENT -> Unit
            AudioManager.RINGER_MODE_VIBRATE -> vibrate()
            else -> {
                playSound(channel)
                if (channel?.shouldVibrate() == true) vibrate()
            }
        }
    }

    /**
     * The ringer mode the user chose. While DND is on, [AudioManager.getRingerMode] reports
     * Silent (DND's own muting), so read the user's setting instead.
     */
    private fun userRingerMode(): Int =
        Settings.Global.getInt(app.contentResolver, Settings.Global.MODE_RINGER, audio.ringerMode)

    private fun playSound(channel: NotificationChannel?) {
        // A channel with no sound is silent on purpose.
        val uri = if (channel != null) channel.sound ?: return
        else RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val volume = relativeVolume() ?: return debug("notification volume is 0")
        val ringtone = RingtoneManager.getRingtone(app, uri) ?: return
        ringtone.audioAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        if (Build.VERSION.SDK_INT >= 28) ringtone.volume = volume
        runCatching { ringtone.play() }.onFailure { debug("play failed: $it") }
        debug("played $uri at $volume")
    }

    /** Notification volume expressed on the alarm stream; null if notifications are at 0. */
    private fun relativeVolume(): Float? {
        fun level(stream: Int) = audio.getStreamVolume(stream).toFloat() /
            audio.getStreamMaxVolume(stream).coerceAtLeast(1)
        val notification = level(AudioManager.STREAM_NOTIFICATION)
        val alarm = level(AudioManager.STREAM_ALARM)
        if (notification <= 0f || alarm <= 0f) return null
        return (notification / alarm).coerceAtMost(1f)
    }

    private fun vibrate() {
        val effect = VibrationEffect.createWaveform(longArrayOf(0, 180, 120, 180), -1)
        if (Build.VERSION.SDK_INT >= 33) vibrate33(effect) else {
            @Suppress("DEPRECATION")
            val vibrator = app.getSystemService(Vibrator::class.java)
            @Suppress("DEPRECATION")
            vibrator?.vibrate(effect, AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build())
        }
    }

    @RequiresApi(33)
    private fun vibrate33(effect: VibrationEffect) {
        val vibrator = app.getSystemService(VibratorManager::class.java)?.defaultVibrator ?: return
        vibrator.vibrate(effect, VibrationAttributes.createForUsage(VibrationAttributes.USAGE_ALARM))
    }

    private companion object {
        const val TAG = "ALauncherFocus"
    }
}
