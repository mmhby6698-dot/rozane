package ir.roozaneh.app.core.reminders

import android.content.Context
import android.content.Intent
import ir.roozaneh.app.RoozanehApp
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import kotlin.math.abs

/** Shared handling for alarm firing and notification / alarm-screen actions. */
object ReminderActions {

    const val ACTION_DONE = "ir.roozaneh.app.action.REMINDER_DONE"
    const val ACTION_SNOOZE = "ir.roozaneh.app.action.REMINDER_SNOOZE"
    const val ACTION_DISMISS = "ir.roozaneh.app.action.REMINDER_DISMISS"

    suspend fun onFire(context: Context, intent: Intent) {
        val app = context as? RoozanehApp ?: (context.applicationContext as? RoozanehApp) ?: return
        val container = app.container
        val kind = intent.getStringExtra(ReminderScheduler.EXTRA_KIND) ?: return
        val id = intent.getLongExtra(ReminderScheduler.EXTRA_ID, -1)
        val title = intent.getStringExtra(ReminderScheduler.EXTRA_TITLE).orEmpty()
        val body = intent.getStringExtra(ReminderScheduler.EXTRA_BODY).orEmpty()
        val scheduledAt = intent.getLongExtra(ReminderScheduler.EXTRA_AT, 0L)
        val settings = container.settings.settings.first()
        val persian = settings.language != "en"
        val alarm = settings.alarmStyle == "alarm"

        when (kind) {
            ReminderScheduler.KIND_TASK -> {
                val task = container.database.taskDao().getPlain(id) ?: return
                if (task.status != 0 || task.archived) return
                val pending = task.remindAt ?: return
                // A newer schedule exists for this task: this alarm is stale.
                if (scheduledAt != 0L && abs(pending - scheduledAt) > 60_000) return
                container.database.taskDao().setRemindAt(id, null)
                if (!settings.notificationsEnabled) return
                val text = buildString {
                    task.dueMinutes?.let { append(ir.roozaneh.app.core.DateFormatting.time(it, persian)) }
                    if (task.notes.isNotBlank()) {
                        if (isNotEmpty()) append(" · ")
                        append(task.notes)
                    }
                }
                Notifier.showReminder(
                    context, kind, id, task.title, text, alarm, persian, settings.snoozeMinutes
                )
            }
            ReminderScheduler.KIND_HABIT -> {
                val habit = container.database.habitDao().get(id) ?: return
                val minutes = habit.reminderMinutes
                if (habit.archived || minutes == null) {
                    container.reminders.cancelHabit(id); return
                }
                container.reminders.scheduleHabit(id, habit.name, minutes, habit.daysMask)
                val today = LocalDate.now().toEpochDay()
                if (!ReminderMath.isScheduledDay(habit.daysMask, today)) return
                val log = container.database.habitDao().logFor(id, today)
                if ((log?.count ?: 0) >= habit.targetPerDay) return
                if (!settings.notificationsEnabled) return
                Notifier.showReminder(
                    context, kind, id, habit.name,
                    if (persian) "وقت عادتت رسیده" else "Time for your habit",
                    alarm, persian, settings.snoozeMinutes
                )
            }
            ReminderScheduler.KIND_HABIT_SNOOZE -> {
                val habit = container.database.habitDao().get(id) ?: return
                if (habit.archived) return
                Notifier.showReminder(
                    context, ReminderScheduler.KIND_HABIT, id, habit.name,
                    if (persian) "وقت عادتت رسیده" else "Time for your habit",
                    alarm, persian, settings.snoozeMinutes
                )
            }
            ReminderScheduler.KIND_TEST -> {
                Notifier.showReminder(context, kind, 0, title, body, alarm, persian, settings.snoozeMinutes)
            }
        }
    }

    suspend fun onAction(context: Context, action: String, kind: String, id: Long, minutes: Int) {
        val app = context as? RoozanehApp ?: (context.applicationContext as? RoozanehApp) ?: return
        val container = app.container
        Notifier.cancel(context, kind, id)
        when (action) {
            ACTION_DONE -> when (kind) {
                ReminderScheduler.KIND_TASK -> container.tasks.setDoneById(id, true)
                ReminderScheduler.KIND_HABIT, ReminderScheduler.KIND_HABIT_SNOOZE ->
                    container.habits.markDone(id, LocalDate.now().toEpochDay())
            }
            ACTION_SNOOZE -> {
                val snooze = if (minutes > 0) minutes else container.settings.settings.first().snoozeMinutes
                val at = System.currentTimeMillis() + snooze * 60_000L
                when (kind) {
                    ReminderScheduler.KIND_TASK -> container.tasks.snooze(id, at)
                    ReminderScheduler.KIND_HABIT, ReminderScheduler.KIND_HABIT_SNOOZE -> {
                        val habit = container.database.habitDao().get(id) ?: return
                        container.reminders.scheduleHabitSnooze(id, habit.name, at)
                    }
                    ReminderScheduler.KIND_TEST -> {
                        val persian = container.settings.settings.first().language != "en"
                        container.reminders.scheduleTest(
                            snooze * 60_000L,
                            if (persian) "آلارم آزمایشی" else "Test alarm",
                            if (persian) "چرت تمام شد" else "Snooze finished"
                        )
                    }
                }
            }
            ACTION_DISMISS -> Unit
        }
    }
}
