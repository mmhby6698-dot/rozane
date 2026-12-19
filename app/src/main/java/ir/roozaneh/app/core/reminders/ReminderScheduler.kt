package ir.roozaneh.app.core.reminders

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import ir.roozaneh.app.MainActivity
import java.util.Calendar

/**
 * Schedules task / habit alarms with AlarmManager.
 *
 * - Every alarm has its own Intent action + data URI, so PendingIntents of different
 *   kinds or ids can never replace each other (request codes alone used to collide).
 * - Exact alarms use [AlarmManager.setAlarmClock] (alarm-clock style, most resistant to
 *   Doze and OEM battery savers) or setExactAndAllowWhileIdle; if exact alarms are not
 *   allowed we fall back to an inexact while-idle alarm instead of failing silently.
 */
class ReminderScheduler(private val context: Context) {

    private val alarmManager: AlarmManager =
        context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    /** "alarm" or "notification"; kept in sync by RoozanehApp from settings. */
    @Volatile
    var alarmStyle: String = "alarm"

    fun canScheduleExact(): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) alarmManager.canScheduleExactAlarms() else true

    /** Intent for the system screen where the user grants exact alarms (Android 12+). */
    fun exactAlarmSettingsIntent(): Intent? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${context.packageName}"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        } else null

    fun schedule(taskId: Long, title: String, body: String, atMillis: Long) {
        val intent = fireIntent(KIND_TASK, taskId).apply {
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_BODY, body)
            putExtra(EXTRA_AT, atMillis)
        }
        setAlarm(atMillis.coerceAtLeast(System.currentTimeMillis() + 1_000), pending(intent, ReminderMath.taskCode(taskId)))
    }

    fun cancel(taskId: Long) = cancelPending(fireIntent(KIND_TASK, taskId), ReminderMath.taskCode(taskId))

    /** Schedules the next occurrence of a habit reminder on one of its weekdays. */
    fun scheduleHabit(habitId: Long, name: String, minutesOfDay: Int, daysMask: Int = 0b1111111) {
        val at = ReminderMath.nextHabitFire(daysMask, minutesOfDay, System.currentTimeMillis()) ?: run {
            cancelHabit(habitId); return
        }
        val intent = fireIntent(KIND_HABIT, habitId).apply {
            putExtra(EXTRA_TITLE, name)
            putExtra(EXTRA_MINUTES, minutesOfDay)
            putExtra(EXTRA_DAYS, daysMask)
            putExtra(EXTRA_AT, at)
        }
        setAlarm(at, pending(intent, ReminderMath.habitCode(habitId)))
    }

    fun cancelHabit(habitId: Long) = cancelPending(fireIntent(KIND_HABIT, habitId), ReminderMath.habitCode(habitId))

    /** One-off snoozed habit reminder that does not affect the habit's regular schedule. */
    fun scheduleHabitSnooze(habitId: Long, name: String, atMillis: Long) {
        val intent = fireIntent(KIND_HABIT_SNOOZE, habitId).apply {
            putExtra(EXTRA_TITLE, name)
            putExtra(EXTRA_AT, atMillis)
        }
        setAlarm(atMillis, pending(intent, ReminderMath.habitCode(habitId) xor 0x0800_0000))
    }

    /** Real end-to-end test: goes through AlarmManager → receiver → alarm notification. */
    fun scheduleTest(delayMs: Long, title: String, body: String) {
        val at = System.currentTimeMillis() + delayMs
        val intent = fireIntent(KIND_TEST, 0).apply {
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_BODY, body)
            putExtra(EXTRA_AT, at)
        }
        setAlarm(at, pending(intent, ReminderMath.TEST_CODE))
    }

    private fun fireIntent(kind: String, id: Long): Intent =
        Intent(context, ReminderReceiver::class.java).apply {
            action = ACTION_FIRE
            data = Uri.parse("roozaneh://$kind/$id")
            putExtra(EXTRA_KIND, kind)
            putExtra(EXTRA_ID, id)
        }

    private fun pending(intent: Intent, code: Int): PendingIntent =
        PendingIntent.getBroadcast(
            context, code, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

    private fun cancelPending(intent: Intent, code: Int) {
        val existing = PendingIntent.getBroadcast(
            context, code, intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        ) ?: return
        alarmManager.cancel(existing)
        existing.cancel()
    }

    private fun setAlarm(atMillis: Long, operation: PendingIntent) {
        try {
            if (canScheduleExact()) {
                if (alarmStyle == "alarm") {
                    val show = PendingIntent.getActivity(
                        context, 0,
                        Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    alarmManager.setAlarmClock(AlarmManager.AlarmClockInfo(atMillis, show), operation)
                } else {
                    alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atMillis, operation)
                }
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atMillis, operation)
            }
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atMillis, operation)
        }
    }

    companion object {
        const val ACTION_FIRE = "ir.roozaneh.app.action.FIRE_REMINDER"
        const val EXTRA_KIND = "extra_kind"
        const val EXTRA_MINUTES = "extra_minutes"
        const val EXTRA_DAYS = "extra_days"
        const val EXTRA_AT = "extra_at"
        const val KIND_TASK = "task"
        const val KIND_HABIT = "habit"
        const val KIND_TEST = "test"
        const val KIND_HABIT_SNOOZE = "habit_snooze"
        const val EXTRA_ID = "extra_id"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_BODY = "extra_body"

        /**
         * Next due date (epoch day) of a recurring task. Monthly (3) and yearly (4) recurrence
         * follow the Jalali calendar when [jalali] is true: e.g. the 31st of a 31-day Jalali
         * month moves to the 30th, and 30 Esfand of a leap year moves to 29 Esfand.
         */
        fun nextOccurrence(dueDate: Long, recurrence: Int, jalali: Boolean = true): Long {
            if (jalali && (recurrence == 3 || recurrence == 4)) {
                val j = ir.roozaneh.app.core.Jalali.fromEpochDay(dueDate)
                var jy = j[0]
                var jm = j[1]
                if (recurrence == 3) {
                    jm++
                    if (jm > 12) { jm = 1; jy++ }
                } else {
                    jy++
                }
                val jd = minOf(j[2], ir.roozaneh.app.core.Jalali.monthLength(jy, jm))
                return ir.roozaneh.app.core.Jalali.toEpochDay(jy, jm, jd)
            }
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

        fun nextDigestTime(minutesOfDay: Int): Long {
            val cal = Calendar.getInstance()
            val target = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, minutesOfDay / 60)
                set(Calendar.MINUTE, minutesOfDay % 60)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            if (target.timeInMillis <= cal.timeInMillis) target.add(Calendar.DAY_OF_YEAR, 1)
            return target.timeInMillis
        }
    }
}
