package ir.roozaneh.app.core.reminders

import android.Manifest
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import ir.roozaneh.app.data.local.TaskEntity
import java.util.Calendar

/**
 * Reliable reminder scheduling: exact alarms when the OS allows them,
 * inexact-but-wakeup alarms as a graceful fallback.
 */
class ReminderScheduler(private val context: Context) {

    private val alarmManager: AlarmManager =
        context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun canScheduleExact(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            return alarmManager.canScheduleExactAlarms()
        }
        return true
    }

    fun schedule(taskId: Long, title: String, body: String, atMillis: Long) {
        if (atMillis <= System.currentTimeMillis()) return
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED && Build.VERSION.SDK_INT >= 33
        ) {
            // Still schedule: the user may grant the permission before it fires.
        }
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra(EXTRA_ID, taskId)
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_BODY, body)
        }
        val pending = PendingIntent.getBroadcast(
            context,
            taskId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        try {
            if (canScheduleExact()) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atMillis, pending)
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atMillis, pending)
            }
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atMillis, pending)
        }
    }

    /** Daily habit reminder, re-armed by the receiver after each firing. */
    fun scheduleHabit(habitId: Long, name: String, minutesOfDay: Int) {
        val now = java.time.LocalDateTime.now()
        var next = now.toLocalDate().atTime(minutesOfDay / 60, minutesOfDay % 60)
        if (!next.isAfter(now)) next = next.plusDays(1)
        val atMillis = next.atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra(EXTRA_KIND, KIND_HABIT)
            putExtra(EXTRA_ID, habitId)
            putExtra(EXTRA_TITLE, name)
            putExtra(EXTRA_MINUTES, minutesOfDay)
        }
        val pending = PendingIntent.getBroadcast(
            context,
            (100_000 + habitId).toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        try {
            if (canScheduleExact()) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atMillis, pending)
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atMillis, pending)
            }
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atMillis, pending)
        }
    }

    fun cancelHabit(habitId: Long) {
        val intent = Intent(context, ReminderReceiver::class.java)
        val pending = PendingIntent.getBroadcast(
            context,
            (100_000 + habitId).toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pending)
        pending.cancel()
    }

    fun cancel(taskId: Long) {
        val intent = Intent(context, ReminderReceiver::class.java)
        val pending = PendingIntent.getBroadcast(
            context,
            taskId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pending)
        pending.cancel()
    }

    /** Called on boot / package replace to restore every future reminder. */
    suspend fun rescheduleAll(tasks: List<TaskEntity>) {
        tasks.forEach { task ->
            val remindAt = task.remindAt ?: return@forEach
            if (remindAt > System.currentTimeMillis()) {
                schedule(task.id, task.title, task.notes, remindAt)
            }
        }
    }

    companion object {
        const val EXTRA_KIND = "extra_kind"
        const val EXTRA_MINUTES = "extra_minutes"
        const val KIND_HABIT = "habit"
        const val EXTRA_ID = "extra_task_id"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_BODY = "extra_body"

        /** Builds the absolute reminder instant for a task (default 09:00 when no time set). */
        fun reminderMillis(dueDate: Long?, dueMinutes: Int?): Long? {
            if (dueDate == null) return null
            val zone = java.time.ZoneId.systemDefault()
            val minutes = dueMinutes ?: (9 * 60)
            val local = java.time.LocalDate.ofEpochDay(dueDate).atTime(minutes / 60, minutes % 60)
            return local.atZone(zone).toInstant().toEpochMilli()
        }

        fun nextOccurrence(dueDate: Long, recurrence: Int): Long {
            val base = java.time.LocalDate.ofEpochDay(dueDate)
            val next = when (recurrence) {
                1 -> base.plusDays(1)
                2 -> base.plusWeeks(1)
                3 -> base.plusMonths(1)
                4 -> base.plusYears(1)
                else -> base
            }
            return next.toEpochDay()
        }

        /** Used by the daily digest worker to compute the next run time. */
        fun nextDigestTime(minutesOfDay: Int): Long {
            val cal = Calendar.getInstance()
            val target = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, minutesOfDay / 60)
                set(Calendar.MINUTE, minutesOfDay % 60)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            if (target.timeInMillis <= cal.timeInMillis) {
                target.add(Calendar.DAY_OF_YEAR, 1)
            }
            return target.timeInMillis
        }
    }
}
