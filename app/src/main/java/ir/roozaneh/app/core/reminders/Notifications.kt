package ir.roozaneh.app.core.reminders

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import ir.roozaneh.app.MainActivity
import ir.roozaneh.app.R
import ir.roozaneh.app.RoozanehApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

object Notifier {

    /** Channel settings are immutable once created, so ringing alarms get a fresh id. */
    const val CHANNEL_ALARM = "alarm_ring_v3"
    const val CHANNEL_REMINDERS = "reminders_v2"
    const val CHANNEL_DIGEST = "digest"
    const val CHANNEL_FOCUS = "focus"
    private const val LEGACY_REMINDERS = "reminders"

    /** Stop ringing automatically after this long if nobody reacts. */
    private const val RING_TIMEOUT_MS = 10L * 60 * 1000

    val VIBRATION = longArrayOf(0, 800, 400, 800, 400, 800)

    fun alarmSound(): Uri =
        RingtoneManager.getActualDefaultRingtoneUri(null, RingtoneManager.TYPE_ALARM)
            ?: Settings.System.DEFAULT_ALARM_ALERT_URI
            ?: Settings.System.DEFAULT_NOTIFICATION_URI

    fun ensureChannels(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java)
        // Channel sound/usage is immutable; delete older silent or notification-stream ids.
        listOf(LEGACY_REMINDERS, "alarm_ringing_v2", "alarm_ringing", "alarm_ring_v2").forEach {
            runCatching { manager.deleteNotificationChannel(it) }
        }

        val alarm = NotificationChannel(
            CHANNEL_ALARM,
            context.getString(R.string.channel_alarm),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.channel_alarm_desc)
            // Plays on the ALARM stream: audible in silent/vibrate mode and uses alarm volume.
            setSound(
                RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                    ?: Settings.System.DEFAULT_ALARM_ALERT_URI,
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            enableVibration(true)
            vibrationPattern = VIBRATION
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            setBypassDnd(true)
        }
        val reminders = NotificationChannel(
            CHANNEL_REMINDERS,
            context.getString(R.string.channel_reminders),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.channel_reminders_desc)
            enableVibration(true)
        }
        val digest = NotificationChannel(
            CHANNEL_DIGEST,
            context.getString(R.string.channel_digest),
            NotificationManager.IMPORTANCE_DEFAULT
        )
        val focus = NotificationChannel(
            CHANNEL_FOCUS,
            context.getString(R.string.channel_focus),
            NotificationManager.IMPORTANCE_LOW
        ).apply { setShowBadge(false) }
        manager.createNotificationChannels(listOf(alarm, reminders, digest, focus))
    }

    fun canPost(context: Context): Boolean = NotificationManagerCompat.from(context).areNotificationsEnabled()

    fun channelEnabled(context: Context, id: String): Boolean {
        val manager = context.getSystemService(NotificationManager::class.java)
        val channel = manager.getNotificationChannel(id) ?: return true
        return channel.importance != NotificationManager.IMPORTANCE_NONE
    }

    fun canFullScreen(context: Context): Boolean =
        if (Build.VERSION.SDK_INT >= 34) {
            context.getSystemService(NotificationManager::class.java).canUseFullScreenIntent()
        } else true

    /** Simple informational notification (digest, test without ringing…). */
    fun show(context: Context, id: Int, title: String, text: String, channel: String = CHANNEL_REMINDERS) {
        val open = PendingIntent.getActivity(
            context, id,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(open)
            .build()
        post(context, id, notification)
    }

    /**
     * Shows a reminder. In "alarm" style it rings on the alarm stream and keeps ringing
     * (FLAG_INSISTENT) until the user acts, with a full-screen alarm screen on the lock
     * screen when allowed; otherwise it is a normal heads-up reminder.
     */
    fun showReminder(
        context: Context,
        kind: String,
        id: Long,
        title: String,
        body: String,
        alarmStyle: Boolean,
        persian: Boolean,
        snoozeMinutes: Int
    ) {
        post(context, notificationId(kind, id), buildReminder(context, kind, id, title, body, alarmStyle, persian, snoozeMinutes, playSoundInNotification = !alarmStyle))
    }

    /**
     * @param playSoundInNotification when false (ringing style) the notification stays quiet:
     * [AlarmRingService] plays on STREAM_ALARM instead, so Samsung users with muted
     * notification volume still hear it. Channel still has USAGE_ALARM as a backup.
     */
    fun buildReminder(
        context: Context,
        kind: String,
        id: Long,
        title: String,
        body: String,
        alarmStyle: Boolean,
        persian: Boolean,
        snoozeMinutes: Int,
        playSoundInNotification: Boolean = !alarmStyle
    ): Notification {
        val code = notificationId(kind, id)
        val channel = if (alarmStyle) CHANNEL_ALARM else CHANNEL_REMINDERS
        val open = PendingIntent.getActivity(
            context, code,
            Intent(context, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                .putExtra(MainActivity.EXTRA_OPEN_TASK, if (kind == ReminderScheduler.KIND_TASK) id else 0L),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val doneLabel = if (persian) "انجام شد" else "Done"
        val snoozeLabel = if (persian) "چرت ${ir.roozaneh.app.core.PersianText.number(snoozeMinutes, true)} دقیقه" else "Snooze ${snoozeMinutes}m"
        val dismissLabel = if (persian) "بستن" else "Dismiss"

        val builder = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(body.ifBlank { title })
            .setStyle(NotificationCompat.BigTextStyle().bigText(body.ifBlank { title }))
            .setPriority(if (alarmStyle) NotificationCompat.PRIORITY_MAX else NotificationCompat.PRIORITY_HIGH)
            .setCategory(if (alarmStyle) NotificationCompat.CATEGORY_ALARM else NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(open)
            .setAutoCancel(!alarmStyle)
            .setDeleteIntent(actionIntent(context, ReminderActions.ACTION_DISMISS, kind, id, 0))
        if (kind != ReminderScheduler.KIND_TEST) {
            builder.addAction(0, doneLabel, actionIntent(context, ReminderActions.ACTION_DONE, kind, id, 0))
        }
        builder.addAction(0, snoozeLabel, actionIntent(context, ReminderActions.ACTION_SNOOZE, kind, id, snoozeMinutes))
        if (alarmStyle) {
            builder.addAction(0, dismissLabel, actionIntent(context, ReminderActions.ACTION_DISMISS, kind, id, 0))
            builder.setTimeoutAfter(RING_TIMEOUT_MS)
            builder.setVibrate(VIBRATION)
            builder.setOngoing(true)
            if (playSoundInNotification) {
                builder.setSound(AlarmSound.playUri(context), android.media.AudioManager.STREAM_ALARM)
            }
            if (canFullScreen(context)) {
                val full = PendingIntent.getActivity(
                    context, code,
                    AlarmActivity.intent(context, kind, id, title, body),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                builder.setFullScreenIntent(full, true)
            }
        }
        val notification = builder.build()
        if (alarmStyle) notification.flags = notification.flags or Notification.FLAG_INSISTENT
        return notification
    }

    /** Posts an already built notification (used for an extra alarm while another one rings). */
    fun postNotification(context: Context, id: Int, notification: Notification) = post(context, id, notification)

    /** The currently shown notification with [id], if any. */
    fun activeNotification(context: Context, id: Int): Notification? = runCatching {
        context.getSystemService(NotificationManager::class.java).activeNotifications
            .firstOrNull { it.id == id }?.notification
    }.getOrNull()

    fun cancel(context: Context, id: Int) {
        NotificationManagerCompat.from(context).cancel(id)
    }

    fun cancel(context: Context, kind: String, id: Long) {
        NotificationManagerCompat.from(context).cancel(notificationId(kind, id))
    }

    fun notificationId(kind: String, id: Long): Int = when (kind) {
        ReminderScheduler.KIND_HABIT, ReminderScheduler.KIND_HABIT_SNOOZE -> ReminderMath.habitCode(id)
        ReminderScheduler.KIND_TEST -> ReminderMath.TEST_CODE
        else -> ReminderMath.taskCode(id)
    }

    private fun actionIntent(context: Context, action: String, kind: String, id: Long, minutes: Int): PendingIntent {
        val intent = Intent(context, ReminderActionReceiver::class.java).apply {
            this.action = action
            data = Uri.parse("roozaneh://$kind/$id")
            putExtra(ReminderScheduler.EXTRA_KIND, kind)
            putExtra(ReminderScheduler.EXTRA_ID, id)
            putExtra(ReminderScheduler.EXTRA_MINUTES, minutes)
        }
        return PendingIntent.getBroadcast(
            context, notificationId(kind, id), intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun post(context: Context, id: Int, notification: Notification) {
        try {
            NotificationManagerCompat.from(context).notify(id, notification)
        } catch (_: SecurityException) {
            // POST_NOTIFICATIONS not granted; the health-check screen surfaces this.
        }
    }
}

/** Runs suspend work from a BroadcastReceiver without the process being killed mid-way. */
internal fun BroadcastReceiver.runAsync(block: suspend () -> Unit) {
    val pending = goAsync()
    CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
        try {
            block()
        } catch (t: Throwable) {
            android.util.Log.e("RoozanehReceiver", "Background receiver work failed", t)
        } finally {
            pending.finish()
        }
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ReminderScheduler.ACTION_FIRE) return
        // Start the foreground ringer immediately — do not wait on goAsync.
        AlarmRingService.startFromAlarm(context.applicationContext, intent)
    }
}

class ReminderActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val kind = intent.getStringExtra(ReminderScheduler.EXTRA_KIND) ?: return
        val id = intent.getLongExtra(ReminderScheduler.EXTRA_ID, -1)
        val minutes = intent.getIntExtra(ReminderScheduler.EXTRA_MINUTES, 0)
        runAsync { ReminderActions.onAction(context.applicationContext, action, kind, id, minutes) }
    }
}

/**
 * Re-arms everything after reboot, app update, clock/time-zone change or when the
 * exact-alarm permission is granted (alarms set while it was denied were inexact).
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val recompute = action == Intent.ACTION_TIMEZONE_CHANGED || action == Intent.ACTION_TIME_CHANGED
        val handled = action in setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            "android.intent.action.QUICKBOOT_POWERON",
            "android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED"
        )
        if (!handled) return
        val app = context.applicationContext as? RoozanehApp ?: return
        runAsync {
            app.container.tasks.rearmAll(recompute = recompute)
            app.container.habits.rescheduleReminders()
            app.scheduleDigest()
        }
    }
}
