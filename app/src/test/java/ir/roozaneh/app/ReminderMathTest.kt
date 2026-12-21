package ir.roozaneh.app

import ir.roozaneh.app.core.reminders.ReminderMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class ReminderMathTest {

    private val tehran = ZoneId.of("Asia/Tehran")
    private fun millis(dt: LocalDateTime, zone: ZoneId = tehran) = dt.atZone(zone).toInstant().toEpochMilli()

    @Test
    fun reminderRequiresDateTimeAndOffset() {
        val day = LocalDate.of(2026, 12, 2).toEpochDay()
        assertNull(ReminderMath.reminderMillis(null, 600, 0, tehran))
        assertNull(ReminderMath.reminderMillis(day, null, 0, tehran))
        assertNull("reminder switched off must stay off", ReminderMath.reminderMillis(day, 600, null, tehran))
    }

    @Test
    fun offsetIsSubtractedFromDueTime() {
        val day = LocalDate.of(2026, 12, 2).toEpochDay()
        val at = ReminderMath.reminderMillis(day, 17 * 60, 15, tehran)
        assertEquals(millis(LocalDateTime.of(2026, 12, 2, 16, 45)), at)
        val dayBefore = ReminderMath.reminderMillis(day, 17 * 60, 1440, tehran)
        assertEquals(millis(LocalDateTime.of(2026, 12, 1, 17, 0)), dayBefore)
    }

    @Test
    fun pastReminderIsNotUpcoming() {
        val day = LocalDate.of(2026, 12, 2).toEpochDay()
        val now = millis(LocalDateTime.of(2026, 12, 2, 12, 0))
        // The old code silently used 09:00 for date-only tasks, which was already in the past.
        assertNull(ReminderMath.upcoming(day, 9 * 60, 0, now, tehran))
        assertEquals(millis(LocalDateTime.of(2026, 12, 2, 17, 0)), ReminderMath.upcoming(day, 17 * 60, 0, now, tehran))
    }

    @Test
    fun missedReminderDecision() {
        val now = 10_000_000_000L
        assertEquals(ReminderMath.Decision.SCHEDULE, ReminderMath.decide(now + 1, now))
        assertEquals(ReminderMath.Decision.FIRE_NOW, ReminderMath.decide(now - 60_000, now))
        assertEquals(ReminderMath.Decision.DROP, ReminderMath.decide(now - ReminderMath.MISSED_GRACE_MS - 1, now))
    }

    @Test
    fun weekdayIndexIsSaturdayFirst() {
        // 2026-12-05 is a Saturday.
        assertEquals(0, ReminderMath.weekdaySatFirst(LocalDate.of(2026, 12, 5).toEpochDay()))
        assertEquals(6, ReminderMath.weekdaySatFirst(LocalDate.of(2026, 12, 4).toEpochDay()))
        assertEquals(2, ReminderMath.weekdaySatFirst(LocalDate.of(2026, 12, 7).toEpochDay()))
    }

    @Test
    fun habitReminderHonoursWeekdays() {
        // Wednesday 2026-12-02 10:00; habit only on Saturdays (bit 0) at 08:00.
        val now = millis(LocalDateTime.of(2026, 12, 2, 10, 0))
        val next = ReminderMath.nextHabitFire(0b0000001, 8 * 60, now, tehran)
        assertEquals(millis(LocalDateTime.of(2026, 12, 5, 8, 0)), next)
        // Every day: later today if still ahead.
        val today = ReminderMath.nextHabitFire(0b1111111, 20 * 60, now, tehran)
        assertEquals(millis(LocalDateTime.of(2026, 12, 2, 20, 0)), today)
        // Every day, time passed: tomorrow.
        val tomorrow = ReminderMath.nextHabitFire(0b1111111, 8 * 60, now, tehran)
        assertEquals(millis(LocalDateTime.of(2026, 12, 3, 8, 0)), tomorrow)
    }

    @Test
    fun isScheduledDay() {
        val sat = LocalDate.of(2026, 12, 5).toEpochDay()
        assertTrue(ReminderMath.isScheduledDay(0b0000001, sat))
        assertFalse(ReminderMath.isScheduledDay(0b0000010, sat))
        assertTrue("0 means every day", ReminderMath.isScheduledDay(0, sat))
    }

    @Test
    fun requestCodesDoNotCollideAcrossKinds() {
        // The old code used taskId for tasks and 100000+id for habits, so task 100001 == habit 1.
        assertNotEquals(ReminderMath.taskCode(100_001), ReminderMath.habitCode(1))
        assertNotEquals(ReminderMath.habitCode(1), ReminderMath.habitCode(2))
        assertTrue(ReminderMath.taskCode(Long.MAX_VALUE) >= 0)
    }
}
