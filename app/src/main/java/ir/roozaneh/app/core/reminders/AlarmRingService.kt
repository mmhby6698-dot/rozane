package ir.roozaneh.app.core.reminders

import android.app.Notification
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
import android.util.Log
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
    /** Notification used for the foreground slot, so a later alarm cannot replace it. */
    private var foregroundNotification: Notification? = null
    /** Notification ids of every alarm currently ringing (several can overlap). */
    private val activeAlarms = LinkedHashSet<Int>()
    /** Per-alarm timeout callbacks so timing out one alarm never silences another. */
    private val alarmTimeouts = HashMap<Int, Runnable>()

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
                // Only this alarm is acted on; another alarm that is still ringing keeps ringing.
                release(Notifier.notificationId(kind, id), removeNotification = true)
                scope.launch {
                    ReminderActions.onAction(applicationContext, intent.action!!, kind, id, minutes)
                    if (activeAlarms.isEmpty()) stopSelf()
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
        val thisId = Notifier.notificationId(kind, id)
        val alreadyRinging = ringing && foregroundNotification != null

        val notification = Notifier.buildReminder(
            this, kind, id, title, body, alarmStyle, persian, snooze,
            playSoundInNotification = !alarmStyle
        )
        val type = if (Build.VERSION.SDK_INT >= 29) ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK else 0
        if (alreadyRinging) {
            // Another alarm is ringing: satisfy startForeground with the existing id and
            // notification so that alarm's notification (and its actions) is not replaced.
            ServiceCompat.startForeground(this, notifId, foregroundNotification!!, type)
        } else {
            notifId = thisId
            foregroundNotification = notification
            ServiceCompat.startForeground(this, notifId, notification, type)
        }

        val notificationsOff = settings?.notificationsEnabled == false && kind != ReminderScheduler.KIND_TEST
        if (!alarmStyle || notificationsOff) {
            if (alreadyRinging) {
                // Heads-up reminder only (or disabled): never cut off the alarm already ringing.
                if (!notificationsOff && thisId != notifId) Notifier.postNotification(this, thisId, notification)
                return START_NOT_STICKY
            }
            // Heads-up reminder only (or disabled): leave the notification and exit.
            ServiceCompat.stopForeground(this, if (notificationsOff) ServiceCompat.STOP_FOREGROUND_REMOVE else ServiceCompat.STOP_FOREGROUND_DETACH)
            if (notificationsOff) Notifier.cancel(this, notifId)
            foregroundNotification = null
            stopSelf()
            return START_NOT_STICKY
        }

        if (alreadyRinging && thisId != notifId) Notifier.postNotification(this, thisId, notification)
        activeAlarms.add(thisId)
        if (!ringing) startRinging()
        // Validate the underlying task/habit; stale or already-done alarms are silenced
        // without silencing other alarms that are still ringing.
        scope.launch {
            if (!ReminderActions.shouldPresent(applicationContext, intent ?: return@launch)) {
                handler.post { release(thisId, removeNotification = true) }
            }
        }
        alarmTimeouts.remove(thisId)?.let { handler.removeCallbacks(it) }
        val timeoutRunnable = Runnable {
            alarmTimeouts.remove(thisId)
            release(thisId, removeNotification = true)
        }
        alarmTimeouts[thisId] = timeoutRunnable
        handler.postDelayed(timeoutRunnable, RING_TIMEOUT_MS)
        return START_REDELIVER_INTENT
    }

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

    /** Removes one alarm; the service keeps ringing while another active alarm remains. */
    private fun release(id: Int, removeNotification: Boolean) {
        alarmTimeouts.remove(id)?.let { handler.removeCallbacks(it) }
        activeAlarms.remove(id)
        if (activeAlarms.isEmpty()) {
            end(removeNotification)
            return
        }
        if (id != notifId) {
            if (removeNotification) Notifier.cancel(this, id)
            return
        }
        // The released alarm owned the foreground notification: hand it to a remaining one.
        val next = activeAlarms.first()
        val nextNotification = Notifier.activeNotification(this, next)
        if (removeNotification) Notifier.cancel(this, id)
        notifId = next
        if (nextNotification != null) {
            foregroundNotification = nextNotification
            val type = if (Build.VERSION.SDK_INT >= 29) ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK else 0
            runCatching { ServiceCompat.startForeground(this, next, nextNotification, type) }
        }
    }

    internal fun end(removeNotification: Boolean) {
        ringing = false
        val others = activeAlarms.filter { it != notifId }
        activeAlarms.clear()
        foregroundNotification = null
        alarmTimeouts.values.forEach { handler.removeCallbacks(it) }
        alarmTimeouts.clear()
        handler.removeCallbacks(reloop)
        releasePlayer()
        stopVibration()
        abandonFocus()
        runCatching { if (wakeLock?.isHeld == true) wakeLock?.release() }
        wakeLock = null
        if (removeNotification) {
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
            Notifier.cancel(this, notifId)
            others.forEach { Notifier.cancel(this, it) }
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
        private const val TAG = "AlarmRingService"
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
            try {
                ContextCompat.startForegroundService(context, i)
            } catch (e: Exception) {
            // Android 12+ can refuse a foreground-service start from the background
            // (ForegroundServiceStartNotAllowedException). Never fail silently: post the
            // alarm notification instead, with sound on the alarm stream.
            Log.e(TAG, "Could not start alarm service; posting fallback notification", e)
            postFallbackNotification(context, fireIntent)
            }
        }

        private fun postFallbackNotification(context: Context, fireIntent: Intent) {
        runCatching {
            Notifier.ensureChannels(context)
            val kind = fireIntent.getStringExtra(ReminderScheduler.EXTRA_KIND) ?: ReminderScheduler.KIND_TEST
            val id = fireIntent.getLongExtra(ReminderScheduler.EXTRA_ID, 0L)
            val settings = (context.applicationContext as? RoozanehApp)?.currentSettings
            if (settings?.notificationsEnabled == false && kind != ReminderScheduler.KIND_TEST) return
            val persian = settings?.language != "en"
            val title = fireIntent.getStringExtra(ReminderScheduler.EXTRA_TITLE).orEmpty()
                .ifBlank { if (persian) "آلارم" else "Alarm" }
            val body = fireIntent.getStringExtra(ReminderScheduler.EXTRA_BODY).orEmpty()
            Notifier.showReminder(
                context, kind, id, title, body,
                alarmStyle = settings?.alarmStyle != "notification",
                persian = persian,
                snoozeMinutes = settings?.snoozeMinutes ?: 10
            )
        }.onFailure { Log.e(TAG, "Fallback alarm notification failed", it) }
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

/** Pure multi-alarm timeout tracker used to verify per-alarm release semantics in unit tests. */
internal class MultiAlarmTracker {
    private val active = LinkedHashSet<Int>()

    fun add(id: Int) { active.add(id) }
    fun activeIds(): Set<Int> = active.toSet()

    /** Releases only [id] when its timeout expires; returns true when no alarms remain. */
    fun onTimeout(id: Int): Boolean {
        active.remove(id)
        return active.isEmpty()
    }
}
