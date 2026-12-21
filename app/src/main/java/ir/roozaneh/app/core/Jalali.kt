package ir.roozaneh.app.core

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * Jalali (Solar Hijri) <-> Gregorian conversion, based on the well-known
 * jalaali algorithm. Pure Kotlin, no external dependency, works offline.
 */
object Jalali {

    private val gDaysInMonth = intArrayOf(0, 31, 59, 90, 120, 151, 181, 212, 243, 273, 304, 334)

    fun isLeapJalali(jy: Int): Boolean {
        val a = if (jy > 0) jy % 33 else (jy % 33 + 33) % 33
        return intArrayOf(1, 5, 9, 13, 17, 22, 26, 30).contains(a)
    }

    fun isLeapGregorian(gy: Int): Boolean =
        (gy % 4 == 0 && gy % 100 != 0) || gy % 400 == 0

    /** @return intArrayOf(jy, jm, jd) */
    fun toJalali(gy: Int, gm: Int, gd: Int): IntArray {
        val gy2 = if (gm > 2) gy + 1 else gy
        var days = 355666 + (365 * gy) + ((gy2 + 3) / 4) - ((gy2 + 99) / 100) +
            ((gy2 + 399) / 400) + gd + gDaysInMonth[gm - 1]
        var jy = -1595 + (33 * (days / 12053))
        days %= 12053
        jy += 4 * (days / 1461)
        days %= 1461
        if (days > 365) {
            jy += (days - 1) / 365
            days = (days - 1) % 365
        }
        val jm: Int
        val jd: Int
        if (days < 186) {
            jm = 1 + days / 31
            jd = 1 + days % 31
        } else {
            jm = 7 + (days - 186) / 30
            jd = 1 + (days - 186) % 30
        }
        return intArrayOf(jy, jm, jd)
    }

    /** @return intArrayOf(gy, gm, gd) */
    fun toGregorian(jy: Int, jm: Int, jd: Int): IntArray {
        var jy2 = jy + 1595
        var days = -355668 + (365 * jy2) + ((jy2 / 33) * 8) + (((jy2 % 33) + 3) / 4) + jd +
            (if (jm < 7) (jm - 1) * 31 else (jm - 7) * 30 + 186)
        var gy = 400 * (days / 146097)
        days %= 146097
        if (days > 36524) {
            gy += 100 * ((days - 1) / 36524)
            days = (days - 1) % 36524
            if (days >= 365) days++
        }
        gy += 4 * (days / 1461)
        days %= 1461
        if (days > 365) {
            gy += (days - 1) / 365
            days = (days - 1) % 365
        }
        var gd = days + 1
        val salA = intArrayOf(
            0, 31, if (isLeapGregorian(gy)) 29 else 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31
        )
        var gm = 0
        while (gm < 13 && gd > salA[gm]) {
            gd -= salA[gm]
            gm++
        }
        jy2 = 0
        return intArrayOf(gy, gm, gd)
    }

    fun monthLength(jy: Int, jm: Int): Int = when {
        jm <= 6 -> 31
        jm <= 11 -> 30
        isLeapJalali(jy) -> 30
        else -> 29
    }

    fun fromEpochDay(epochDay: Long): IntArray {
        val d = LocalDate.ofEpochDay(epochDay)
        return toJalali(d.year, d.monthValue, d.dayOfMonth)
    }

    fun toEpochDay(jy: Int, jm: Int, jd: Int): Long {
        val g = toGregorian(jy, jm, jd)
        return LocalDate.of(g[0], g[1], g[2]).toEpochDay()
    }

    /** Weekday index of a Jalali date, 0 = Saturday ... 6 = Friday. */
    fun weekdaySatFirst(epochDay: Long): Int {
        val iso = LocalDate.ofEpochDay(epochDay).dayOfWeek.value // 1=Mon..7=Sun
        // Saturday(6) -> 0, Sunday(7) ->1, Monday(1)->2 ...
        return (iso + 1) % 7
    }
}

object PersianText {
    private const val FA_DIGITS = "۰۱۲۳۴۵۶۷۸۹"

    fun digits(value: String, persian: Boolean): String {
        if (!persian) return value
        val sb = StringBuilder(value.length)
        for (c in value) sb.append(if (c in '0'..'9') FA_DIGITS[c - '0'] else c)
        return sb.toString()
    }

    fun number(value: Int, persian: Boolean): String = digits(value.toString(), persian)
}

object DateFormatting {

    val JALALI_MONTHS_FA = listOf(
        "فروردین", "اردیبهشت", "خرداد", "تیر", "مرداد", "شهریور",
        "مهر", "آبان", "آذر", "دی", "بهمن", "اسفند"
    )
    val JALALI_MONTHS_EN = listOf(
        "Farvardin", "Ordibehesht", "Khordad", "Tir", "Mordad", "Shahrivar",
        "Mehr", "Aban", "Azar", "Dey", "Bahman", "Esfand"
    )
    val WEEKDAYS_FA = listOf("شنبه", "یکشنبه", "دوشنبه", "سه‌شنبه", "چهارشنبه", "پنجشنبه", "جمعه")
    val WEEKDAYS_EN = listOf("Sat", "Sun", "Mon", "Tue", "Wed", "Thu", "Fri")

    fun weekday(epochDay: Long, persian: Boolean, short: Boolean = true): String {
        val idx = Jalali.weekdaySatFirst(epochDay)
        return if (persian) WEEKDAYS_FA[idx] else {
            val full = listOf("Saturday", "Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday")[idx]
            if (short) WEEKDAYS_EN[idx] else full
        }
    }

    /** Example: "۱۲ آذر ۱۴۰۵" or "3 Dec 2026". */
    fun full(epochDay: Long, persian: Boolean, calendarJalali: Boolean): String {
        val d = LocalDate.ofEpochDay(epochDay)
        return if (calendarJalali) {
            val j = Jalali.toJalali(d.year, d.monthValue, d.dayOfMonth)
            val month = JALALI_MONTHS_FA[j[1] - 1]
            val text = "${PersianText.number(j[2], persian)} $month ${PersianText.number(j[0], persian)}"
            text
        } else {
            val month = d.month.getDisplayName(java.time.format.TextStyle.SHORT, java.util.Locale.ENGLISH)
            "${d.dayOfMonth} $month ${d.year}"
        }
    }

    fun monthYear(jy: Int, jm: Int, persian: Boolean): String {
        val name = if (persian) JALALI_MONTHS_FA[jm - 1] else JALALI_MONTHS_EN[jm - 1]
        return "$name ${PersianText.number(jy, persian)}"
    }

    fun monthName(jm: Int, persian: Boolean): String =
        if (persian) JALALI_MONTHS_FA[jm - 1] else JALALI_MONTHS_EN[jm - 1]

    fun relativeDay(epochDay: Long, persian: Boolean): String {
        val today = LocalDate.now().toEpochDay()
        return when (epochDay - today) {
            0L -> if (persian) "امروز" else "Today"
            1L -> if (persian) "فردا" else "Tomorrow"
            -1L -> if (persian) "دیروز" else "Yesterday"
            else -> if (persian) {
                val j = Jalali.fromEpochDay(epochDay)
                PersianText.number(j[2], true) + " " + JALALI_MONTHS_FA[j[1] - 1]
            } else {
                val d = LocalDate.ofEpochDay(epochDay)
                val fmt = java.text.SimpleDateFormat("d MMM", java.util.Locale.ENGLISH)
                fmt.format(java.util.Date(d.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()))
            }
        }
    }

    fun time(minutesOfDay: Int, persian: Boolean): String {
        val h = minutesOfDay / 60
        val m = minutesOfDay % 60
        return PersianText.digits(String.format(java.util.Locale.US, "%02d:%02d", h, m), persian)
    }

    fun fromMillis(millis: Long, minutes: Int?): LocalDateTime {
        val date = java.time.Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate()
        val m = minutes ?: date.atStartOfDay().let { 0 }
        return date.atTime(m / 60, m % 60)
    }
}
