package ir.roozaneh.app.core.reminders

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.RemoteInput
import ir.roozaneh.app.MainActivity
import ir.roozaneh.app.R
import ir.roozaneh.app.RoozanehApp
import ir.roozaneh.app.core.parse.QuickParser
import ir.roozaneh.app.data.local.TaskEntity
import java.time.LocalDate

/**
 * Optional persistent "quick add" notification: type a task straight into the notification
 * (natural-language parsing included) or tap to open the editor.
 */
object QuickAddNotification {
    private const val ID = 7300
    const val KEY_TEXT = "quick_add_text"
    const val ACTION_ADD = "ir.roozaneh.QUICK_ADD_REPLY"

    fun update(context: Context, enabled: Boolean) {
        val nm = NotificationManagerCompat.from(context)
        if (!enabled) { nm.cancel(ID); return }
        if (!Notifier.canPost(context)) return
        Notifier.ensureChannels(context)
        val persian = (context.applicationContext as RoozanehApp).currentSettings.language != "en"
        val open = PendingIntent.getActivity(
            context, ID, Intent(context, MainActivity::class.java).putExtra(MainActivity.EXTRA_QUICK_ADD, true)
                .setAction("ir.roozaneh.QUICK_ADD_OPEN").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val reply = PendingIntent.getBroadcast(
            context, ID + 1, Intent(context, QuickAddReceiver::class.java).setAction(ACTION_ADD),
            PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val input = RemoteInput.Builder(KEY_TEXT)
            .setLabel(if (persian) "مثلاً: جلسه فردا ساعت ۵ #کار" else "e.g. meeting tomorrow 5pm #work")
            .build()
        val action = NotificationCompat.Action.Builder(0, if (persian) "افزودن کار" else "Add task", reply)
            .addRemoteInput(input).setAllowGeneratedReplies(false).build()
        val n = NotificationCompat.Builder(context, Notifier.CHANNEL_FOCUS)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(if (persian) "افزودن سریع کار" else "Quick add")
            .setContentText(if (persian) "بنویس و بفرست؛ تاریخ و ساعت خودکار تشخیص داده می‌شود" else "Type and send; dates and times are detected")
            .setOngoing(true)
            .setSilent(true)
            .setShowWhen(false)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(open)
            .addAction(action)
            .build()
        try { nm.notify(ID, n) } catch (_: SecurityException) { }
    }
}

class QuickAddReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val text = RemoteInput.getResultsFromIntent(intent)?.getCharSequence(QuickAddNotification.KEY_TEXT)?.toString()?.trim()
        if (text.isNullOrEmpty()) return
        val app = context.applicationContext as RoozanehApp
        runAsync {
            val p = QuickParser.parse(text, LocalDate.now().toEpochDay())
            val repo = app.container.tasks
            val tagIds = p.tags.map { repo.createTag(it, 0xFF8B7CF6) }
            val project = p.project?.let { name -> app.container.projects.all().firstOrNull { it.name.equals(name, true) } }
            val settings = app.currentSettings
            repo.save(
                TaskEntity(
                    title = p.title,
                    dueDate = p.dueDate,
                    dueMinutes = p.dueMinutes,
                    reminderOffset = if (p.dueDate != null && p.dueMinutes != null) settings.defaultReminderOffset else null,
                    priority = p.priority ?: 1,
                    recurrence = p.recurrence ?: 0,
                    projectId = project?.id
                ),
                tagIds = tagIds
            )
            QuickAddNotification.update(context, true)
        }
    }
}
