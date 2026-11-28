package ir.roozaneh.app.core.reminders

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import ir.roozaneh.app.MainActivity
import ir.roozaneh.app.R
import ir.roozaneh.app.RoozanehApp

object Notifier {

    const val CHANNEL_REMINDERS = "reminders"
    const val CHANNEL_DIGEST = "digest"

    fun ensureChannels(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java)
        val reminders = NotificationChannel(
            CHANNEL_REMINDERS,
            context.getString(R.string.app_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.app_name)
            enableVibration(true)
        }
        manager.createNotificationChannel(reminders)

        val digest = NotificationChannel(
            CHANNEL_DIGEST,
            context.getString(R.string.app_name),
            NotificationManager.IMPORTANCE_DEFAULT
        )
        manager.createNotificationChannel(digest)
    }

    fun show(context: Context, id: Int, title: String, text: String, channel: String = CHANNEL_REMINDERS) {
        val open = PendingIntent.getActivity(
            context,
            id,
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
        try {
            NotificationManagerCompat.from(context).notify(id, notification)
        } catch (_: SecurityException) {
            // POST_NOTIFICATIONS revoked by the user; nothing else to do.
        }
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getIntExtra(ReminderScheduler.EXTRA_ID, 0)
        val title = intent.getStringExtra(ReminderScheduler.EXTRA_TITLE) ?: return
        val isHabit = intent.getStringExtra(ReminderScheduler.EXTRA_KIND) == ReminderScheduler.KIND_HABIT
        val body = intent.getStringExtra(ReminderScheduler.EXTRA_BODY).orEmpty()
        Notifier.show(context, if (isHabit) 100_000 + id.toInt() else id, title, body.ifBlank { title })
        if (isHabit) {
            val minutes = intent.getIntExtra(ReminderScheduler.EXTRA_MINUTES, -1)
            if (minutes >= 0) {
                ReminderScheduler(context).scheduleHabit(id.toLong(), title, minutes)
            }
        }
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        if (action != Intent.ACTION_BOOT_COMPLETED && action != Intent.ACTION_MY_PACKAGE_REPLACED) return
        val app = context.applicationContext as? RoozanehApp ?: return
        app.restoreReminders()
        app.restoreHabitReminders()
        app.scheduleDigest()
    }
}
