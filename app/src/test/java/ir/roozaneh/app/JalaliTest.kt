package ir.roozaneh.app

import ir.roozaneh.app.core.DateFormatting
import ir.roozaneh.app.core.Jalali
import ir.roozaneh.app.core.PersianText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class JalaliTest {

    @Test
    fun `known Gregorian dates convert to Jalali`() {
        // Iranian revolution, 11 February 1979
        assertArrayEqualsInt(intArrayOf(1357, 11, 22), Jalali.toJalali(1979, 2, 11))
        // Millennium, 1 January 2000
        assertArrayEqualsInt(intArrayOf(1378, 10, 11), Jalali.toJalali(2000, 1, 1))
        // Nowruz 1403
        assertArrayEqualsInt(intArrayOf(1403, 1, 1), Jalali.toJalali(2024, 3, 20))
    }

    @Test
    fun `Jalali dates convert back to Gregorian`() {
        assertArrayEqualsInt(intArrayOf(1979, 2, 11), Jalali.toGregorian(1357, 11, 22))
        assertArrayEqualsInt(intArrayOf(2000, 1, 1), Jalali.toGregorian(1378, 10, 11))
        assertArrayEqualsInt(intArrayOf(2024, 3, 20), Jalali.toGregorian(1403, 1, 1))
    }

    @Test
    fun `round trip is stable for every day of a decade`() {
        var day = LocalDate.of(2020, 1, 1).toEpochDay()
        val end = LocalDate.of(2030, 12, 31).toEpochDay()
        while (day <= end) {
            val j = Jalali.fromEpochDay(day)
            assertEquals(day, Jalali.toEpochDay(j[0], j[1], j[2]))
            day++
        }
    }

    @Test
    fun `month lengths follow the Jalali rules`() {
        assertEquals(31, Jalali.monthLength(1404, 1))
        assertEquals(31, Jalali.monthLength(1404, 6))
        assertEquals(30, Jalali.monthLength(1404, 7))
        assertEquals(30, Jalali.monthLength(1403, 12)) // 1403 is leap
        assertEquals(29, Jalali.monthLength(1404, 12))
        assertTrue(Jalali.isLeapJalali(1403))
        assertFalse(Jalali.isLeapJalali(1404))
    }

    @Test
    fun `weekday index starts on Saturday`() {
        // 2026-11-28 is a Saturday
        val epochDay = LocalDate.of(2026, 11, 28).toEpochDay()
        assertEquals(0, Jalali.weekdaySatFirst(epochDay))
        assertEquals("شنبه", DateFormatting.weekday(epochDay, persian = true))
        assertEquals("Sat", DateFormatting.weekday(epochDay, persian = false))
    }

    @Test
    fun `persian digits and time formatting`() {
        assertEquals("۰۹:۰۵", DateFormatting.time(9 * 60 + 5, persian = true))
        assertEquals("09:05", DateFormatting.time(9 * 60 + 5, persian = false))
        assertEquals("۱۴۰۴", PersianText.number(1404, persian = true))
        assertEquals("1404", PersianText.number(1404, persian = false))
    }

    private fun assertArrayEqualsInt(expected: IntArray, actual: IntArray) {
        assertEquals(expected.toList(), actual.toList())
    }
}
