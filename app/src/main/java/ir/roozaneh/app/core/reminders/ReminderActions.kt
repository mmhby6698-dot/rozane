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
        val prepared = prepareFire(context, intent) ?: return
        Notifier.showReminder(context, prepared.kind, prepared.id, prepared.title, prepared.body, prepared.alarm, prepared.persian, prepared.snooze)
    }

    data class PreparedFire(
        val kind: String, val id: Long, val title: String, val body: String,
        val alarm: Boolean, val persian: Boolean, val snooze: Int
    )

    /** Validates and consumes the alarm (clears remindAt, arms the next habit). False = don't ring. */
    suspend fun shouldPresent(context: Context, intent: Intent): Boolean = prepareFire(context, intent) != null

    /**
     * Validates a task alarm and consumes it (clears remindAt). Returns null when it must not
     * ring. With in-app notifications disabled the reminder is NOT consumed, so it stays pending.
     */
    internal suspend fun consumeTaskReminder(
        dao: ir.roozaneh.app.data.local.TaskDao,
        id: Long,
        scheduledAt: Long,
        notificationsEnabled: Boolean
    ): ir.roozaneh.app.data.local.TaskEntity? {
        val task = dao.getPlain(id) ?: return null
        if (task.status != 0 || task.archived) return null
        val pending = task.remindAt ?: return null
        if (scheduledAt != 0L && abs(pending - scheduledAt) > 60_000) return null
        if (!notificationsEnabled) return null
        dao.setRemindAt(id, null)
        return task
    }

    internal suspend fun prepareFire(context: Context, intent: Intent): PreparedFire? {
        val app = context as? RoozanehApp ?: (context.applicationContext as? RoozanehApp) ?: return null
        val container = app.container
        val kind = intent.getStringExtra(ReminderScheduler.EXTRA_KIND) ?: return null
        val id = intent.getLongExtra(ReminderScheduler.EXTRA_ID, -1)
        val title = intent.getStringExtra(ReminderScheduler.EXTRA_TITLE).orEmpty()
        val body = intent.getStringExtra(ReminderScheduler.EXTRA_BODY).orEmpty()
        val scheduledAt = intent.getLongExtra(ReminderScheduler.EXTRA_AT, 0L)
        val settings = container.settings.settings.first()
        val persian = settings.language != "en"
        val alarm = settings.alarmStyle == "alarm"
        val snooze = settings.snoozeMinutes

        return when (kind) {
            ReminderScheduler.KIND_TASK -> {
                val task = consumeTaskReminder(container.database.taskDao(), id, scheduledAt, settings.notificationsEnabled) ?: return null
                val text = buildString {
                    task.dueMinutes?.let { append(ir.roozaneh.app.core.DateFormatting.time(it, persian)) }
                    if (task.notes.isNotBlank()) {
                        if (isNotEmpty()) append(" · ")
                        append(task.notes)
                    }
                }
                PreparedFire(kind, id, task.title, text, alarm, persian, snooze)
            }
            ReminderScheduler.KIND_HABIT -> {
                val habit = container.database.habitDao().get(id) ?: return null
                val minutes = habit.reminderMinutes
                if (habit.archived || minutes == null) {
                    container.reminders.cancelHabit(id); return null
                }
                container.reminders.scheduleHabit(id, habit.name, minutes, habit.daysMask)
                val today = LocalDate.now().toEpochDay()
                if (!ReminderMath.isScheduledDay(habit.daysMask, today)) return null
                val log = container.database.habitDao().logFor(id, today)
                if ((log?.count ?: 0) >= habit.targetPerDay) return null
                if (!settings.notificationsEnabled) return null
                PreparedFire(
                    kind, id, habit.name,
                    if (persian) "وقت عادتت رسیده" else "Time for your habit",
                    alarm, persian, snooze
                )
            }
            ReminderScheduler.KIND_HABIT_SNOOZE -> {
                val habit = container.database.habitDao().get(id) ?: return null
                if (habit.archived) return null
                if (!settings.notificationsEnabled) return null
                PreparedFire(
                    ReminderScheduler.KIND_HABIT, id, habit.name,
                    if (persian) "وقت عادتت رسیده" else "Time for your habit",
                    alarm, persian, snooze
                )
            }
            ReminderScheduler.KIND_TEST -> PreparedFire(kind, 0, title, body, alarm, persian, snooze)
            else -> null
        }
    }

    suspend fun onAction(context: Context, action: String, kind: String, id: Long, minutes: Int) {
        val app = context as? RoozanehApp ?: (context.applicationContext as? RoozanehApp) ?: return
        val container = app.container
        AlarmRingService.stop(context)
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
