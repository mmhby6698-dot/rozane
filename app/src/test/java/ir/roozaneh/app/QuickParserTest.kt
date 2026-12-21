package ir.roozaneh.app

import ir.roozaneh.app.core.Jalali
import ir.roozaneh.app.core.parse.QuickParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class QuickParserTest {
    // Wednesday 2 Dec 2026 = 11 Azar 1405
    private val today = LocalDate.of(2026, 12, 2).toEpochDay()

    @Test fun persianTomorrowAfternoonTagPriorityProject() {
        val p = QuickParser.parse("جلسه با علی فردا ساعت ۵ عصر #کار !فوری @شرکت", today)
        assertEquals("جلسه با علی", p.title)
        assertEquals(today + 1, p.dueDate)
        assertEquals(17 * 60, p.dueMinutes)
        assertEquals(3, p.priority)
        assertEquals(listOf("کار"), p.tags)
        assertEquals("شرکت", p.project)
    }

    @Test fun englishTomorrow8pm() {
        val p = QuickParser.parse("call mom tomorrow 8pm #family !2", today)
        assertEquals("call mom", p.title)
        assertEquals(today + 1, p.dueDate)
        assertEquals(20 * 60, p.dueMinutes)
        assertEquals(2, p.priority)
        assertEquals(listOf("family"), p.tags)
    }

    @Test fun recurrenceDailyWithTime() {
        val p = QuickParser.parse("ورزش هر روز ساعت ۷", today)
        assertEquals("ورزش", p.title)
        assertEquals(1, p.recurrence)
        assertEquals(7 * 60, p.dueMinutes)
        assertEquals(today, p.dueDate)
    }

    @Test fun jalaliDateInFutureAndRollover() {
        val p = QuickParser.parse("تمدید بیمه ۱۵ آذر", today)
        assertEquals("تمدید بیمه", p.title)
        assertEquals(Jalali.toEpochDay(1405, 9, 15), p.dueDate)
        val past = QuickParser.parse("تولد ۱ مهر", today)
        assertEquals(Jalali.toEpochDay(1406, 7, 1), past.dueDate)
    }

    @Test fun weekdayIsNextOccurrence() {
        // today is Wednesday (چهارشنبه, index 4); شنبه is index 0 → +3 days
        val p = QuickParser.parse("خرید شنبه", today)
        assertEquals(today + 3, p.dueDate)
        assertEquals("خرید", p.title)
        val same = QuickParser.parse("گزارش چهارشنبه", today)
        assertEquals(today + 7, same.dueDate)
        val friday = QuickParser.parse("pay rent friday", today)
        assertEquals(today + 2, friday.dueDate)
    }

    @Test fun relativeDays() {
        assertEquals(today + 3, QuickParser.parse("کار ۳ روز دیگه", today).dueDate)
        assertEquals(today + 2, QuickParser.parse("کار پس‌فردا", today).dueDate)
        assertEquals(today + 14, QuickParser.parse("task in 2 weeks", today).dueDate)
    }

    @Test fun plainTitleUntouched() {
        val p = QuickParser.parse("خواندن کتاب", today)
        assertEquals("خواندن کتاب", p.title)
        assertNull(p.dueDate)
        assertTrue(!p.hasAnything)
    }

    @Test fun morningAndNoon() {
        assertEquals(9 * 60 + 30, QuickParser.parse("x ساعت ۹:۳۰ صبح", today).dueMinutes)
        assertEquals(13 * 60, QuickParser.parse("x ساعت ۱ ظهر", today).dueMinutes)
        assertEquals(12 * 60, QuickParser.parse("x ساعت ۱۲ ظهر", today).dueMinutes)
    }
}
