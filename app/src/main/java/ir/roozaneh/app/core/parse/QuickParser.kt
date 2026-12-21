package ir.roozaneh.app.core.parse

import ir.roozaneh.app.core.Jalali
import ir.roozaneh.app.core.DateFormatting

/**
 * Natural-language quick add for Persian and English, fully offline.
 *
 * Examples: «جلسه با علی فردا ساعت ۵ عصر #کار !فوری @شرکت»,
 * «ورزش هر روز ساعت ۷», «تمدید بیمه ۱۵ آذر», "call mom tomorrow 8pm #family !2".
 */
data class ParsedTask(
    val title: String,
    val dueDate: Long? = null,
    val dueMinutes: Int? = null,
    val priority: Int? = null,
    val tags: List<String> = emptyList(),
    val project: String? = null,
    val recurrence: Int? = null
) {
    val hasAnything: Boolean
        get() = dueDate != null || dueMinutes != null || priority != null || tags.isNotEmpty() || project != null || recurrence != null
}

object QuickParser {

    private const val FA_DIGITS = "۰۱۲۳۴۵۶۷۸۹"
    private const val AR_DIGITS = "٠١٢٣٤٥٦٧٨٩"

    fun normalize(s: String): String {
        val sb = StringBuilder(s.length)
        for (c in s) {
            val fa = FA_DIGITS.indexOf(c)
            val ar = AR_DIGITS.indexOf(c)
            sb.append(
                when {
                    fa >= 0 -> '0' + fa
                    ar >= 0 -> '0' + ar
                    c == 'ي' -> 'ی'
                    c == 'ك' -> 'ک'
                    else -> c
                }
            )
        }
        return sb.toString()
    }

    private val WEEKDAYS_FA = listOf("شنبه", "یکشنبه", "دوشنبه", "سه‌شنبه", "چهارشنبه", "پنجشنبه", "جمعه")
    private val WEEKDAYS_EN = listOf("saturday", "sunday", "monday", "tuesday", "wednesday", "thursday", "friday")

    private class Cursor(var text: String) {
        fun take(regex: Regex, block: (MatchResult) -> Boolean) {
            val m = regex.find(text) ?: return
            if (block(m)) text = text.removeRange(m.range).replace(Regex("\\s{2,}"), " ")
        }
    }

    /** [today] is an epoch day; [jalaliMonths] lets "15 Azar" style dates resolve. */
    fun parse(input: String, today: Long): ParsedTask {
        val c = Cursor(" " + normalize(input).replace('\u200c', '\u200c') + " ")
        var due: Long? = null
        var minutes: Int? = null
        var priority: Int? = null
        var recurrence: Int? = null
        var project: String? = null
        val tags = ArrayList<String>()

        // #tags and @project
        Regex("(?<=\\s)#([\\p{L}\\p{N}_\\-\u200c]+)").findAll(c.text).toList().forEach { tags += it.groupValues[1] }
        c.text = c.text.replace(Regex("(?<=\\s)#[\\p{L}\\p{N}_\\-\u200c]+"), " ")
        c.take(Regex("(?<=\\s)@([\\p{L}\\p{N}_\\-\u200c]+)")) { project = it.groupValues[1].replace('_', ' '); true }

        // priority: !1..!3, !فوری, !مهم, !high, or words
        c.take(Regex("(?<=\\s)!([0-3])(?=\\s)")) { priority = it.groupValues[1].toInt(); true }
        c.take(Regex("(?<=\\s)!?(فوری|خیلی مهم|urgent|!high)(?=\\s)", RegexOption.IGNORE_CASE)) { if (priority == null) priority = 3; true }
        c.take(Regex("(?<=\\s)!(مهم|medium)(?=\\s)", RegexOption.IGNORE_CASE)) { if (priority == null) priority = 2; true }
        c.take(Regex("(?<=\\s)!(کم|low)(?=\\s)", RegexOption.IGNORE_CASE)) { if (priority == null) priority = 1; true }

        // recurrence
        c.take(Regex("(?<=\\s)(هر روز|روزانه|every day|daily)(?=\\s)", RegexOption.IGNORE_CASE)) { recurrence = 1; true }
        c.take(Regex("(?<=\\s)(هر هفته|هفتگی|every week|weekly)(?=\\s)", RegexOption.IGNORE_CASE)) { recurrence = 2; true }
        c.take(Regex("(?<=\\s)(هر ماه|ماهانه|every month|monthly)(?=\\s)", RegexOption.IGNORE_CASE)) { recurrence = 3; true }
        c.take(Regex("(?<=\\s)(هر سال|سالانه|every year|yearly)(?=\\s)", RegexOption.IGNORE_CASE)) { recurrence = 4; true }

        // time: "ساعت 5 عصر", "ساعت 17:30", "at 9:30", "8pm", "8:15 am"
        c.take(Regex("(?<=\\s)(?:ساعت|at)\\s+(\\d{1,2})(?::(\\d{2}))?(?:\\s*(صبح|ظهر|بعدازظهر|بعد از ظهر|عصر|شب|am|pm))?(?=\\s)", RegexOption.IGNORE_CASE)) {
            minutes = toMinutes(it.groupValues[1].toInt(), it.groupValues[2].ifEmpty { "0" }.toInt(), it.groupValues[3])
            minutes != null
        }
        if (minutes == null) {
            c.take(Regex("(?<=\\s)(\\d{1,2})(?::(\\d{2}))?\\s*(am|pm)(?=\\s)", RegexOption.IGNORE_CASE)) {
                minutes = toMinutes(it.groupValues[1].toInt(), it.groupValues[2].ifEmpty { "0" }.toInt(), it.groupValues[3]); minutes != null
            }
        }
        if (minutes == null) {
            c.take(Regex("(?<=\\s)(\\d{1,2}):(\\d{2})(?=\\s)")) {
                minutes = toMinutes(it.groupValues[1].toInt(), it.groupValues[2].toInt(), ""); minutes != null
            }
        }
        // bare part-of-day words
        if (minutes == null) {
            c.take(Regex("(?<=\\s)(امشب|tonight)(?=\\s)", RegexOption.IGNORE_CASE)) { minutes = 21 * 60; if (due == null) due = today; true }
        }

        // relative days
        c.take(Regex("(?<=\\s)(امروز|today)(?=\\s)", RegexOption.IGNORE_CASE)) { due = today; true }
        c.take(Regex("(?<=\\s)(پس[‌ ]?فردا|day after tomorrow)(?=\\s)", RegexOption.IGNORE_CASE)) { due = today + 2; true }
        c.take(Regex("(?<=\\s)(فردا|tomorrow|tmr)(?=\\s)", RegexOption.IGNORE_CASE)) { due = today + 1; true }
        c.take(Regex("(?<=\\s)(\\d{1,3})\\s*(روز|هفته|ماه)\\s*(دیگه|دیگر|بعد)(?=\\s)")) {
            val n = it.groupValues[1].toLong()
            due = today + when (it.groupValues[2]) { "روز" -> n; "هفته" -> n * 7; else -> n * 30 }
            true
        }
        c.take(Regex("(?<=\\s)in\\s+(\\d{1,3})\\s+(day|days|week|weeks)(?=\\s)", RegexOption.IGNORE_CASE)) {
            val n = it.groupValues[1].toLong()
            due = today + if (it.groupValues[2].startsWith("week", true)) n * 7 else n
            true
        }
        c.take(Regex("(?<=\\s)(هفته بعد|هفته‌ی بعد|هفته آینده|next week)(?=\\s)", RegexOption.IGNORE_CASE)) { due = today + 7; true }

        // weekday names → next occurrence (today counts if it is that weekday? no: next one)
        if (due == null) {
            val fa = WEEKDAYS_FA.withIndex().sortedByDescending { it.value.length }
            for ((idx, name) in fa) {
                val alt = name.replace("\u200c", "[\u200c ]?")
                var matched = false
                c.take(Regex("(?<=\\s)(?:این\\s+)?$alt(?=\\s)")) { due = nextWeekday(today, idx); matched = true; true }
                if (matched) break
            }
        }
        if (due == null) {
            for ((idx, name) in WEEKDAYS_EN.withIndex()) {
                var matched = false
                c.take(Regex("(?<=\\s)(?:on\\s+|next\\s+)?(?:$name|${name.take(3)})(?=\\s)", RegexOption.IGNORE_CASE)) { due = nextWeekday(today, idx); matched = true; true }
                if (matched) break
            }
        }

        // explicit Jalali date "15 آذر" / "15 azar" (+ optional year)
        if (due == null) {
            val months = (DateFormatting.JALALI_MONTHS_FA + DateFormatting.JALALI_MONTHS_EN.map { it.lowercase() })
            val alternation = months.sortedByDescending { it.length }.joinToString("|") { Regex.escape(it) }
            c.take(Regex("(?<=\\s)(\\d{1,2})\\s+($alternation)(?:\\s+(\\d{4}))?(?=\\s)", RegexOption.IGNORE_CASE)) {
                val d = it.groupValues[1].toInt()
                val name = it.groupValues[2].lowercase()
                var m = DateFormatting.JALALI_MONTHS_FA.indexOf(name) + 1
                if (m == 0) m = DateFormatting.JALALI_MONTHS_EN.map { x -> x.lowercase() }.indexOf(name) + 1
                val tj = Jalali.fromEpochDay(today)
                var y = it.groupValues[3].toIntOrNull() ?: tj[0]
                if (m !in 1..12 || d < 1 || d > Jalali.monthLength(y, m)) return@take false
                var day = Jalali.toEpochDay(y, m, d)
                if (it.groupValues[3].isEmpty() && day < today) { y++; day = Jalali.toEpochDay(y, m, d.coerceAtMost(Jalali.monthLength(y, m))) }
                due = day
                true
            }
        }
        // ISO-ish "1405/09/15"
        if (due == null) {
            c.take(Regex("(?<=\\s)(1[34]\\d{2})/(\\d{1,2})/(\\d{1,2})(?=\\s)")) {
                val y = it.groupValues[1].toInt(); val m = it.groupValues[2].toInt(); val d = it.groupValues[3].toInt()
                if (m !in 1..12 || d < 1 || d > Jalali.monthLength(y, m)) false else { due = Jalali.toEpochDay(y, m, d); true }
            }
        }

        if (minutes != null && due == null) {
            // a time alone means today, or tomorrow if that time has already passed
            due = today
        }
        if (recurrence != null && due == null) due = today

        // leftover connector words
        var title = c.text.trim()
        title = title.replace(Regex("\\s+(در|on|at)$", RegexOption.IGNORE_CASE), "").trim()
        return ParsedTask(title.ifEmpty { input.trim() }, due, minutes, priority, tags.distinct(), project, recurrence)
    }

    private fun toMinutes(h: Int, m: Int, part: String): Int? {
        if (m !in 0..59) return null
        var hour = h
        when (part.lowercase()) {
            "pm", "عصر", "شب", "بعدازظهر", "بعد از ظهر" -> if (hour in 1..11) hour += 12
            "ظهر" -> if (hour in 1..5) hour += 12
            "am", "صبح" -> if (hour == 12) hour = 0
        }
        if (hour !in 0..23) return null
        return hour * 60 + m
    }

    private fun nextWeekday(today: Long, satFirstIndex: Int): Long {
        val cur = Jalali.weekdaySatFirst(today)
        var diff = (satFirstIndex - cur + 7) % 7
        if (diff == 0) diff = 7
        return today + diff
    }
}
