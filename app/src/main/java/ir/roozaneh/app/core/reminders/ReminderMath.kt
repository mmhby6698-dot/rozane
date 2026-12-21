package ir.roozaneh.app.core.reminders

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * Pure, Android-free reminder calculations so they can be unit tested.
 *
 * Model:
 *  - `reminderOffset` on a task is the user's *configuration*: minutes before the due
 *    date/time (0 = at due time). `null` means "no reminder".
 *  - `remindAt` is the *pending* fire time. It is cleared once the alarm fired, so a
 *    non-null `remindAt` in the past means the alarm was missed (device off, app killed)
 *    and can be delivered late instead of silently lost.
 */
object ReminderMath {

    /** Offsets the editor offers, in minutes before the due time. */
    val OFFSETS = listOf(0, 5, 10, 15, 30, 60, 120, 1440)

    /** A missed reminder older than this is dropped rather than fired late. */
    const val MISSED_GRACE_MS = 6L * 60 * 60 * 1000

    fun reminderMillis(
        dueDate: Long?,
        dueMinutes: Int?,
        offsetMinutes: Int?,
        zone: ZoneId = ZoneId.systemDefault()
    ): Long? {
        if (dueDate == null || dueMinutes == null || offsetMinutes == null) return null
        val due = LocalDate.ofEpochDay(dueDate)
            .atTime(dueMinutes / 60, dueMinutes % 60)
            .atZone(zone)
            .toInstant()
            .toEpochMilli()
        return due - offsetMinutes * 60_000L
    }

    /** Fire time for a reminder configured on a task, or null if none / already passed. */
    fun upcoming(
        dueDate: Long?,
        dueMinutes: Int?,
        offsetMinutes: Int?,
        now: Long,
        zone: ZoneId = ZoneId.systemDefault()
    ): Long? = reminderMillis(dueDate, dueMinutes, offsetMinutes, zone)?.takeIf { it > now }

    enum class Decision { SCHEDULE, FIRE_NOW, DROP }

    /** What to do with a stored pending `remindAt` when re-arming (boot, app start, time change). */
    fun decide(remindAt: Long, now: Long): Decision = when {
        remindAt > now -> Decision.SCHEDULE
        now - remindAt <= MISSED_GRACE_MS -> Decision.FIRE_NOW
        else -> Decision.DROP
    }

    /** Saturday-first weekday index (0 = Saturday … 6 = Friday), matching `HabitEntity.daysMask`. */
    fun weekdaySatFirst(epochDay: Long): Int =
        (LocalDate.ofEpochDay(epochDay).dayOfWeek.value + 1) % 7

    fun isScheduledDay(daysMask: Int, epochDay: Long): Boolean =
        daysMask == 0 || (daysMask shr weekdaySatFirst(epochDay)) and 1 == 1

    /**
     * Next habit reminder strictly after [now], honouring the habit's weekdays.
     * Returns null if the mask selects no day at all.
     */
    fun nextHabitFire(
        daysMask: Int,
        minutesOfDay: Int,
        now: Long,
        zone: ZoneId = ZoneId.systemDefault()
    ): Long? {
        val mask = daysMask and 0b1111111
        if (daysMask != 0 && mask == 0) return null
        val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        for (i in 0..7) {
            val day = today.plusDays(i.toLong())
            if (!isScheduledDay(mask, day.toEpochDay())) continue
            val at = day.atTime(minutesOfDay / 60, minutesOfDay % 60).atZone(zone).toInstant().toEpochMilli()
            if (at > now) return at
        }
        return null
    }

    /** Stable, non-colliding notification / PendingIntent request codes per kind. */
    fun taskCode(taskId: Long): Int = (taskId and 0x3FFF_FFFF).toInt()
    fun habitCode(habitId: Long): Int = 0x4000_0000 or (habitId and 0x0FFF_FFFF).toInt()
    const val DIGEST_CODE = 0x7FFF_FF00
    const val TEST_CODE = 0x7FFF_FF01
}
