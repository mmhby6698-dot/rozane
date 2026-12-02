package ir.roozaneh.app.core.reminders

import android.content.Context
import android.media.AudioManager
import android.media.RingtoneManager
import android.net.Uri
import android.provider.Settings
import ir.roozaneh.app.R

/** Resolves the URI used to *play* an alarm (MediaPlayer), independent of notification volume. */
object AlarmSound {

    fun fallbackUri(context: Context): Uri =
        Uri.parse("android.resource://${context.packageName}/${R.raw.alarm_fallback}")

    fun systemAlarmUri(context: Context): Uri? =
        RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getActualDefaultRingtoneUri(context, RingtoneManager.TYPE_ALARM)
            ?: Settings.System.DEFAULT_ALARM_ALERT_URI
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)

    /** Prefers the system alarm tone; always has a bundled fallback so a missing default cannot go silent. */
    fun playUri(context: Context): Uri = systemAlarmUri(context) ?: fallbackUri(context)

    fun isAlarmVolumeOn(context: Context): Boolean {
        val am = context.getSystemService(AudioManager::class.java) ?: return true
        val max = am.getStreamMaxVolume(AudioManager.STREAM_ALARM)
        return max <= 0 || am.getStreamVolume(AudioManager.STREAM_ALARM) > 0
    }

    /** Pure helper, unit-tested. */
    fun pickUri(defaultAlarm: Uri?, defaultRingtone: Uri?, fallback: Uri): Uri =
        defaultAlarm ?: defaultRingtone ?: fallback

    fun volumeAudible(volume: Int, max: Int): Boolean = max <= 0 || volume > 0
}
