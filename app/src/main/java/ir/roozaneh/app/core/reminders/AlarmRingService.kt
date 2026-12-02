package ir.roozaneh.app.core.reminders

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.Ringtone
import android.media.RingtoneManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.content.ContextCompat
import androidx.core.app.ServiceCompat
import ir.roozaneh.app.RoozanehApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Plays the alarm *ourselves* on [AudioManager.STREAM_ALARM] from a foreground service.
 *
 * Samsung (and many OEMs) route Notification-channel sound to STREAM_NOTIFICATION, which
 * users often have muted while Alarm volume is up — so a notification appears with no sound.
 * A BroadcastReceiver that finishes after posting a notification cannot keep audio running.
 */
class AlarmRingService : Service() {

    private val handler = Handler(Looper.getMainLooper())
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var player: MediaPlayer? = null
    private var ringtone: Ringtone? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var focusRequest: AudioFocusRequest? = null
    private var ringing = false
    private var notifId = 0

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        instance = this
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Notifier.ensureChannels(this)
        when (intent?.action) {
            ACTION_STOP -> {
                end(removeNotification = intent.getBooleanExtra(EXTRA_CANCEL_NOTIFICATION, true))
                return START_NOT_STICKY
            }
            ReminderActions.ACTION_DONE, ReminderActions.ACTION_SNOOZE, ReminderActions.ACTION_DISMISS -> {
                val kind = intent.getStringExtra(ReminderScheduler.EXTRA_KIND).orEmpty()
                val id = intent.getLongExtra(ReminderScheduler.EXTRA_ID, -1)
                val minutes = intent.getIntExtra(ReminderScheduler.EXTRA_MINUTES, 0)
                end(removeNotification = true)
                scope.launch {
                    ReminderActions.onAction(applicationContext, intent.action!!, kind, id, minutes)
                    stopSelf()
                }
                return START_NOT_STICKY
            }
        }
        val kind = intent?.getStringExtra(ReminderScheduler.EXTRA_KIND) ?: ReminderScheduler.KIND_TEST
        val id = intent?.getLongExtra(ReminderScheduler.EXTRA_ID, 0L) ?: 0L
        val title = intent?.getStringExtra(ReminderScheduler.EXTRA_TITLE).orEmpty()
            .ifBlank { if (isPersian()) "آلارم" else "Alarm" }
        val body = intent?.getStringExtra(ReminderScheduler.EXTRA_BODY).orEmpty()
        val settings = (application as? RoozanehApp)?.currentSettings
        val alarmStyle = settings?.alarmStyle != "notification"
        val persian = settings?.language != "en"
        val snooze = settings?.snoozeMinutes ?: 10
        notifId = Notifier.notificationId(kind, id)

        val notification = Notifier.buildReminder(
            this, kind, id, title, body, alarmStyle, persian, snooze,
            playSoundInNotification = !alarmStyle
        )
        val type = if (Build.VERSION.SDK_INT >= 29) ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK else 0
        ServiceCompat.startForeground(this, notifId, notification, type)

        val notificationsOff = settings?.notificationsEnabled == false && kind != ReminderScheduler.KIND_TEST
        if (!alarmStyle || notificationsOff) {
            // Heads-up reminder only (or disabled): leave the notification and exit.
            ServiceCompat.stopForeground(this, if (notificationsOff) ServiceCompat.STOP_FOREGROUND_REMOVE else ServiceCompat.STOP_FOREGROUND_DETACH)
            if (notificationsOff) Notifier.cancel(this, notifId)
            stopSelf()
            return START_NOT_STICKY
        }

        if (!ringing) startRinging()
        // Validate the underlying task/habit; stale or already-done alarms are silenced.
        scope.launch {
            if (!ReminderActions.shouldPresent(applicationContext, intent ?: return@launch)) {
                handler.post { end(removeNotification = true) }
            }
        }
        handler.removeCallbacks(timeout)
        handler.postDelayed(timeout, RING_TIMEOUT_MS)
        return START_REDELIVER_INTENT
    }

    private val timeout = Runnable { end(removeNotification = true) }

    private fun startRinging() {
        ringing = true
        val pm = getSystemService(PowerManager::class.java)
        wakeLock = pm?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "roozaneh:alarm").apply {
            this?.acquire(RING_TIMEOUT_MS + 30_000)
        }
        requestFocus()
        if (!startMediaPlayer(AlarmSound.playUri(this))) {
            if (!startMediaPlayer(AlarmSound.fallbackUri(this))) startRingtone()
        }
        startVibration()
    }

    private fun startMediaPlayer(uri: android.net.Uri): Boolean = try {
        releasePlayer()
        MediaPlayer().apply {
            setDataSource(this@AlarmRingService, uri)
            setAudioAttributes(ALARM_ATTRS)
            isLooping = true
            setVolume(1f, 1f)
            prepare()
            start()
            player = this
        }
        player?.isPlaying == true
    } catch (_: Exception) {
        releasePlayer()
        false
    }

    private fun startRingtone() {
        try {
            val uri = AlarmSound.playUri(this)
            val rt = RingtoneManager.getRingtone(this, uri) ?: return
            rt.audioAttributes = ALARM_ATTRS
            if (Build.VERSION.SDK_INT >= 28) rt.isLooping = true
            rt.play()
            ringtone = rt
            if (Build.VERSION.SDK_INT < 28) handler.post(reloop)
        } catch (_: Exception) { }
    }

    private val reloop = object : Runnable {
        override fun run() {
            val rt = ringtone ?: return
            if (!rt.isPlaying) runCatching { rt.play() }
            handler.postDelayed(this, 1_000)
        }
    }

    private fun startVibration() {
        val v = if (Build.VERSION.SDK_INT >= 31) {
            getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Vibrator::class.java)
        } ?: return
        runCatching {
            v.vibrate(VibrationEffect.createWaveform(Notifier.VIBRATION, 0))
        }
    }

    private fun stopVibration() {
        runCatching {
            if (Build.VERSION.SDK_INT >= 31) getSystemService(VibratorManager::class.java)?.defaultVibrator?.cancel()
            else @Suppress("DEPRECATION") getSystemService(Vibrator::class.java)?.cancel()
        }
    }

    private fun requestFocus() {
        val am = getSystemService(AudioManager::class.java) ?: return
        focusRequest = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
            .setAudioAttributes(ALARM_ATTRS)
            .setOnAudioFocusChangeListener { }
            .build()
            .also { runCatching { am.requestAudioFocus(it) } }
    }

    private fun abandonFocus() {
        val am = getSystemService(AudioManager::class.java) ?: return
        focusRequest?.let { runCatching { am.abandonAudioFocusRequest(it) } }
        focusRequest = null
    }

    private fun releasePlayer() {
        runCatching { player?.stop() }
        runCatching { player?.release() }
        player = null
        runCatching { ringtone?.stop() }
        ringtone = null
        handler.removeCallbacks(reloop)
    }

    internal fun end(removeNotification: Boolean) {
        ringing = false
        handler.removeCallbacks(timeout)
        handler.removeCallbacks(reloop)
        releasePlayer()
        stopVibration()
        abandonFocus()
        runCatching { if (wakeLock?.isHeld == true) wakeLock?.release() }
        wakeLock = null
        if (removeNotification) {
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
            Notifier.cancel(this, notifId)
        } else {
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_DETACH)
        }
        stopSelf()
    }

    private fun isPersian(): Boolean = (application as? RoozanehApp)?.currentSettings?.language != "en"

    override fun onDestroy() {
        if (instance === this) instance = null
        if (ringing) end(removeNotification = false)
        super.onDestroy()
    }

    companion object {
        const val ACTION_FIRE = "ir.roozaneh.alarm.FIRE"
        const val ACTION_STOP = "ir.roozaneh.alarm.STOP"
        const val EXTRA_CANCEL_NOTIFICATION = "cancel_notification"
        const val RING_TIMEOUT_MS = 10L * 60 * 1000

        val ALARM_ATTRS: AudioAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .setLegacyStreamType(AudioManager.STREAM_ALARM)
            .build()

        fun startFromAlarm(context: Context, fireIntent: Intent) {
            val i = Intent(context, AlarmRingService::class.java).setAction(ACTION_FIRE)
            fireIntent.extras?.let { i.putExtras(it) }
            ContextCompat.startForegroundService(context, i)
        }

        @Volatile private var instance: AlarmRingService? = null

        fun stop(context: Context, cancelNotification: Boolean = true) {
            val running = instance
            if (running != null) {
                running.handler.post { running.end(removeNotification = cancelNotification) }
                return
            }
            val i = Intent(context, AlarmRingService::class.java).setAction(ACTION_STOP)
                .putExtra(EXTRA_CANCEL_NOTIFICATION, cancelNotification)
            runCatching { context.startService(i) }
        }
    }
}
