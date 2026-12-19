package ir.roozaneh.app.core.stats

import ir.roozaneh.app.core.Jalali
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.roundToInt

/** Plain, Android-free inputs so the whole metrics engine is unit-testable. */
data class TaskFact(
    val id: Long,
    val projectId: Long? = null,
    val priority: Int = 1,
    val dueDate: Long? = null,
    val createdAt: Long,
    val completedAt: Long? = null,
    val archived: Boolean = false,
    val tagIds: List<Long> = emptyList()
) {
    val done: Boolean get() = completedAt != null
}

data class FocusFact(val taskId: Long?, val startedAt: Long, val seconds: Int)

data class HabitFact(val id: Long, val daysMask: Int, val target: Int, val createdDay: Long)

enum class Period { DAY, WEEK, MONTH, YEAR }

/** Inclusive epoch-day range. */
data class DayRange(val start: Long, val end: Long) {
    val days: Int get() = (end - start + 1).toInt()
    operator fun contains(day: Long): Boolean = day in start..end
}

data class Bucket(val range: DayRange, val label: Int)

data class Summary(
    val completed: Int,
    val created: Int,
    val dueInRange: Int,
    val dueCompleted: Int,
    val completedWithDue: Int,
    val onTime: Int,
    val overdueOpen: Int,
    val focusMinutes: Int,
    val activeDays: Int,
    val avgLeadDays: Double?
) {
    /** Share of tasks due in the period that are done. */
    val completionRate: Int? get() = if (dueInRange == 0) null else dueCompleted * 100 / dueInRange
    /** Share of completed (dated) tasks finished on or before their due date. */
    val onTimeRate: Int? get() = if (completedWithDue == 0) null else onTime * 100 / completedWithDue
}

data class HabitStats(val current: Int, val best: Int, val consistency: Int, val doneDays: Int)

data class Insight(val fa: String, val en: String, val positive: Boolean = true)

object Metrics {

    fun dayOf(millis: Long, zone: ZoneId = ZoneId.systemDefault()): Long =
        Instant.ofEpochMilli(millis).atZone(zone).toLocalDate().toEpochDay()

    private fun hourOf(millis: Long, zone: ZoneId) = Instant.ofEpochMilli(millis).atZone(zone).hour

    /** Saturday-first week (Iranian week) in Jalali mode, Monday-first otherwise. */
    fun weekStart(day: Long, jalali: Boolean): Long =
        if (jalali) day - Jalali.weekdaySatFirst(day)
        else day - (LocalDate.ofEpochDay(day).dayOfWeek.value - 1)

    /** Period containing [today], shifted by [offset] periods (−1 = previous). */
    fun range(period: Period, today: Long, offset: Int = 0, jalali: Boolean = true): DayRange = when (period) {
        Period.DAY -> DayRange(today + offset, today + offset)
        Period.WEEK -> {
            val start = weekStart(today, jalali) + offset * 7L
            DayRange(start, start + 6)
        }
        Period.MONTH -> if (jalali) {
            val j = Jalali.fromEpochDay(today)
            var y = j[0]
            var m = j[1] + offset
            while (m < 1) { m += 12; y-- }
            while (m > 12) { m -= 12; y++ }
            val start = Jalali.toEpochDay(y, m, 1)
            DayRange(start, start + Jalali.monthLength(y, m) - 1)
        } else {
            val first = LocalDate.ofEpochDay(today).withDayOfMonth(1).plusMonths(offset.toLong())
            DayRange(first.toEpochDay(), first.plusMonths(1).toEpochDay() - 1)
        }
        Period.YEAR -> if (jalali) {
            val y = Jalali.fromEpochDay(today)[0] + offset
            val start = Jalali.toEpochDay(y, 1, 1)
            DayRange(start, Jalali.toEpochDay(y + 1, 1, 1) - 1)
        } else {
            val first = LocalDate.ofEpochDay(today).withDayOfYear(1).plusYears(offset.toLong())
            DayRange(first.toEpochDay(), first.plusYears(1).toEpochDay() - 1)
        }
    }

    /** Days for week/month views, (Jalali) months for the year view. Label = day of month or month number. */
    fun buckets(period: Period, range: DayRange, jalali: Boolean = true): List<Bucket> = when (period) {
        Period.YEAR -> {
            val result = ArrayList<Bucket>(12)
            var start = range.start
            while (start <= range.end) {
                val end: Long
                val label: Int
                if (jalali) {
                    val j = Jalali.fromEpochDay(start)
                    end = start + Jalali.monthLength(j[0], j[1]) - 1
                    label = j[1]
                } else {
                    val d = LocalDate.ofEpochDay(start)
                    end = d.plusMonths(1).toEpochDay() - 1
                    label = d.monthValue
                }
                result += Bucket(DayRange(start, minOf(end, range.end)), label)
                start = end + 1
            }
            result
        }
        else -> (range.start..range.end).map { day ->
            Bucket(DayRange(day, day), if (jalali) Jalali.fromEpochDay(day)[2] else LocalDate.ofEpochDay(day).dayOfMonth)
        }
    }

    fun summarize(
        tasks: List<TaskFact>,
        focus: List<FocusFact>,
        range: DayRange,
        today: Long,
        zone: ZoneId = ZoneId.systemDefault(),
        /**
         * Completion history (see [completionHistory]). When given, "completed" counts,
         * on-time rate and active days come from it, so they survive deleting or reopening
         * a task. Due / overdue counts always come from [tasks].
         */
        completions: List<TaskFact>? = null
    ): Summary {
        var completed = 0
        var created = 0
        var due = 0
        var dueDone = 0
        var withDue = 0
        var onTime = 0
        var overdue = 0
        val active = HashSet<Long>()
        var leadSum = 0.0
        var leadCount = 0
        tasks.forEach { t ->
            val createdDay = dayOf(t.createdAt, zone)
            if (createdDay in range) created++
        }
        (completions ?: tasks).forEach { t ->
            val createdDay = dayOf(t.createdAt, zone)
            val doneDay = t.completedAt?.let { dayOf(it, zone) }
            if (doneDay != null && doneDay in range) {
                completed++
                active += doneDay
                leadSum += (doneDay - createdDay).coerceAtLeast(0)
                leadCount++
                if (t.dueDate != null) {
                    withDue++
                    if (doneDay <= t.dueDate) onTime++
                }
            }
        }
        tasks.forEach { t ->
            if (t.dueDate != null && t.dueDate in range && !t.archived) {
                due++
                if (t.done) dueDone++
            }
        }
        // Overdue = open tasks whose due date has passed as of the end of the reported
        // period (or today for the current period), including tasks due before the period.
        val overdueAsOf = if (range.end >= today) today else range.end + 1
        tasks.forEach { t ->
            if (!t.done && !t.archived && t.dueDate != null && t.dueDate < overdueAsOf) overdue++
        }
        val focusSeconds = focus.filter { dayOf(it.startedAt, zone) in range }.sumOf { it.seconds }
        return Summary(
            completed, created, due, dueDone, withDue, onTime, overdue,
            focusSeconds / 60, active.size, if (leadCount == 0) null else leadSum / leadCount
        )
    }

    /**
     * One [TaskFact] per recorded completion (COMPLETED event in `task_events`), plus the
     * current completion of tasks that have no completion event at all (e.g. restored from
     * a backup, which does not carry history). Deleted tasks keep their history: their
     * project / due date come from the event and their creation time from the CREATED event.
     * Subtasks are excluded, matching the top-level task list the reports use. A completion
     * stays counted if the task is deleted later; one undone by a REOPENED event is dropped.
     */
    fun completionHistory(
        events: List<ir.roozaneh.app.data.local.TaskEventEntity>,
        allTasks: List<ir.roozaneh.app.data.local.TaskEntity>,
        tagIdsByTask: Map<Long, List<Long>> = emptyMap()
    ): List<TaskFact> {
        val byId = allTasks.associateBy { it.id }
        val createdAt = HashMap<Long, Long>()
        val completedEventIds = HashSet<Long>()
        events.forEach { e ->
            if (e.type == ir.roozaneh.app.data.local.TaskEventType.CREATED) {
                createdAt[e.taskId] = minOf(createdAt[e.taskId] ?: e.at, e.at)
            }
            if (e.type == ir.roozaneh.app.data.local.TaskEventType.COMPLETED) completedEventIds += e.taskId
        }
        // A REOPENED event undoes the latest still-standing completion of that task, so an
        // undone completion (tap by mistake, undo) is not counted.
        val undone = HashSet<ir.roozaneh.app.data.local.TaskEventEntity>()
        val standing = HashMap<Long, ArrayDeque<ir.roozaneh.app.data.local.TaskEventEntity>>()
        events.sortedBy { it.at }.forEach { e ->
            when (e.type) {
                ir.roozaneh.app.data.local.TaskEventType.COMPLETED ->
                    standing.getOrPut(e.taskId) { ArrayDeque() }.addLast(e)
                ir.roozaneh.app.data.local.TaskEventType.REOPENED ->
                    standing[e.taskId]?.removeLastOrNull()?.let { undone += it }
            }
        }
        val out = ArrayList<TaskFact>()
        events.forEach { e ->
            if (e.type != ir.roozaneh.app.data.local.TaskEventType.COMPLETED) return@forEach
            if (e in undone) return@forEach
            val task = byId[e.taskId]
            if (task != null && task.parentId != null) return@forEach
            out += TaskFact(
                id = e.taskId,
                projectId = task?.projectId ?: e.projectId,
                priority = task?.priority ?: 1,
                dueDate = e.dueDate ?: task?.dueDate,
                createdAt = task?.createdAt ?: createdAt[e.taskId] ?: e.at,
                completedAt = e.at,
                archived = false,
                tagIds = tagIdsByTask[e.taskId].orEmpty()
            )
        }
        allTasks.forEach { t ->
            if (t.parentId == null && t.status == 1 && t.completedAt != null && t.id !in completedEventIds) {
                out += TaskFact(
                    t.id, t.projectId, t.priority, t.dueDate, t.createdAt, t.completedAt, t.archived,
                    tagIdsByTask[t.id].orEmpty()
                )
            }
        }
        return out
    }

    /** Completed tasks per bucket. */
    fun trend(tasks: List<TaskFact>, buckets: List<Bucket>, zone: ZoneId = ZoneId.systemDefault()): List<Int> {
        val days = completionsByDay(tasks, zone)
        return buckets.map { b -> (b.range.start..b.range.end).sumOf { days[it] ?: 0 } }
    }

    fun focusTrend(focus: List<FocusFact>, buckets: List<Bucket>, zone: ZoneId = ZoneId.systemDefault()): List<Int> {
        val byDay = focus.groupBy { dayOf(it.startedAt, zone) }.mapValues { e -> e.value.sumOf { it.seconds } / 60 }
        return buckets.map { b -> (b.range.start..b.range.end).sumOf { byDay[it] ?: 0 } }
    }

    fun completionsByDay(tasks: List<TaskFact>, zone: ZoneId = ZoneId.systemDefault()): Map<Long, Int> =
        tasks.mapNotNull { it.completedAt?.let { c -> dayOf(c, zone) } }.groupingBy { it }.eachCount()

    /** Percentage change, null when there is no previous value to compare with. */
    fun delta(current: Int, previous: Int): Int? =
        if (previous == 0) null else ((current - previous) * 100.0 / previous).roundToInt()

    /**
     * GitHub-style heatmap: [weeks] columns ending with the week of [endDay]; each column
     * has 7 cells (Saturday-first in Jalali mode). Cells after [endDay] are null.
     */
    fun heatmap(values: Map<Long, Int>, endDay: Long, weeks: Int, jalali: Boolean = true): List<List<Int?>> {
        val lastWeekStart = weekStart(endDay, jalali)
        val firstWeekStart = lastWeekStart - (weeks - 1) * 7L
        return (0 until weeks).map { w ->
            (0 until 7).map { d ->
                val day = firstWeekStart + w * 7L + d
                if (day > endDay) null else values[day] ?: 0
            }
        }
    }

    /** 7 × 24 grid of completions (row = weekday Saturday-first, column = hour). */
    fun hourWeekday(tasks: List<TaskFact>, range: DayRange, zone: ZoneId = ZoneId.systemDefault()): List<IntArray> {
        val grid = List(7) { IntArray(24) }
        tasks.forEach { t ->
            val c = t.completedAt ?: return@forEach
            val day = dayOf(c, zone)
            if (day in range) grid[Jalali.weekdaySatFirst(day)][hourOf(c, zone)]++
        }
        return grid
    }

    /** Completed tasks in [range] grouped by an arbitrary key (project, priority…), biggest first. */
    fun <K> breakdown(
        tasks: List<TaskFact>,
        range: DayRange,
        zone: ZoneId = ZoneId.systemDefault(),
        keys: (TaskFact) -> List<K>
    ): List<Pair<K, Int>> {
        val counts = LinkedHashMap<K, Int>()
        tasks.forEach { t ->
            val c = t.completedAt ?: return@forEach
            if (dayOf(c, zone) !in range) return@forEach
            keys(t).forEach { k -> counts[k] = (counts[k] ?: 0) + 1 }
        }
        return counts.entries.sortedByDescending { it.value }.map { it.key to it.value }
    }

    /**
     * Burndown: open (created, not yet completed) tasks at the end of each day, plus the
     * ideal straight line from the first day's value down to zero.
     */
    fun burndown(tasks: List<TaskFact>, range: DayRange, zone: ZoneId = ZoneId.systemDefault()): Pair<List<Int>, List<Float>> {
        val actual = (range.start..range.end).map { day ->
            tasks.count { t ->
                !t.archived && dayOf(t.createdAt, zone) <= day &&
                    (t.completedAt == null || dayOf(t.completedAt, zone) > day)
            }
        }
        val first = actual.firstOrNull() ?: 0
        val n = (actual.size - 1).coerceAtLeast(1)
        val ideal = actual.indices.map { i -> first * (1f - i.toFloat() / n) }
        return actual to ideal
    }

    private fun scheduled(h: HabitFact, day: Long): Boolean =
        h.daysMask == 0 || (h.daysMask shr Jalali.weekdaySatFirst(day)) and 1 == 1

    /**
     * Streaks over scheduled days only (a Friday-off habit is not broken by Friday).
     * Today not being done yet does not break the current streak.
     */
    fun habitStats(h: HabitFact, logs: Map<Long, Int>, today: Long, window: Int = 30): HabitStats {
        fun done(day: Long) = (logs[day] ?: 0) >= h.target.coerceAtLeast(1)
        var current = 0
        var day = today
        if (scheduled(h, today) && !done(today)) day--
        while (day >= h.createdDay) {
            if (scheduled(h, day)) {
                if (done(day)) current++ else break
            }
            day--
        }
        var best = 0
        var run = 0
        val first = minOf(h.createdDay, logs.keys.minOrNull() ?: h.createdDay)
        for (d in first..today) {
            if (!scheduled(h, d)) continue
            if (done(d)) { run++; best = maxOf(best, run) } else if (d != today) run = 0
        }
        var scheduledDays = 0
        var doneDays = 0
        for (d in (today - window + 1)..today) {
            if (d < h.createdDay || !scheduled(h, d)) continue
            scheduledDays++
            if (done(d)) doneDays++
        }
        val consistency = if (scheduledDays == 0) 0 else doneDays * 100 / scheduledDays
        return HabitStats(current, maxOf(best, current), consistency, doneDays)
    }

    /** Rule-based, on-device insights for the review screen. */
    fun insights(
        current: Summary,
        previous: Summary,
        grid: List<IntArray>,
        habits: List<Pair<String, HabitStats>>,
        topProject: String?
    ): List<Insight> {
        val out = ArrayList<Insight>()
        val d = delta(current.completed, previous.completed)
        if (d != null && d >= 10) out += Insight("${fa(current.completed)} کار انجام دادی؛ ${fa(d)}٪ بیشتر از دوره قبل. عالیه!", "You completed ${current.completed} tasks — $d% more than last period.")
        if (d != null && d <= -10) out += Insight("${fa(-d)}٪ کمتر از دوره قبل کار انجام شد. کارهای کوچک‌تر تعریف کن.", "Completions are down ${-d}% vs last period. Try smaller tasks.", false)
        val weekdayTotals = grid.map { it.sum() }
        if (weekdayTotals.sum() >= 5) {
            val best = weekdayTotals.indices.maxBy { weekdayTotals[it] }
            out += Insight("پربازده‌ترین روزت ${WEEKDAYS_FA[best]} است.", "Your most productive day is ${WEEKDAYS_EN[best]}.")
            val hours = IntArray(24) { h -> grid.sumOf { it[h] } }
            val peak = hours.indices.maxBy { hours[it] }
            out += Insight("بیشترین کارها را حدود ساعت ${fa(peak)} انجام می‌دهی؛ کارهای مهم را آن موقع بگذار.", "You get most done around $peak:00 — schedule important work then.")
        }
        val onTime = current.onTimeRate
        val prevOnTime = previous.onTimeRate
        if (onTime != null && prevOnTime != null && onTime - prevOnTime <= -10) {
            out += Insight("انجام به‌موقع از ${fa(prevOnTime)}٪ به ${fa(onTime)}٪ رسید. تاریخ‌ها را واقع‌بینانه‌تر بگذار.", "On-time rate fell from $prevOnTime% to $onTime%. Set more realistic dates.", false)
        } else if (onTime != null && onTime >= 80 && current.completedWithDue >= 3) {
            out += Insight("${fa(onTime)}٪ کارها را سر وقت تمام کردی.", "$onTime% of your tasks were finished on time.")
        }
        if (current.overdueOpen > 0) out += Insight("${fa(current.overdueOpen)} کار عقب‌افتاده داری؛ امروز یکی‌اش را تمام یا جابه‌جا کن.", "You have ${current.overdueOpen} overdue tasks — finish or reschedule one today.", false)
        habits.maxByOrNull { it.second.current }?.takeIf { it.second.current >= 3 }?.let { (name, s) ->
            out += Insight("زنجیره «$name» به ${fa(s.current)} روز رسیده؛ نشکنش!", "“$name” is on a ${s.current}-day streak — keep it going!")
        }
        habits.filter { it.second.consistency in 1..49 }.minByOrNull { it.second.consistency }?.let { (name, s) ->
            out += Insight("پایبندی به «$name» ${fa(s.consistency)}٪ است؛ شاید هدفش را کوچک‌تر کنی.", "“$name” consistency is ${s.consistency}% — consider a smaller goal.", false)
        }
        if (current.focusMinutes >= 60) out += Insight("${fa(current.focusMinutes / 60)} ساعت تمرکز عمیق ثبت کردی.", "You logged ${current.focusMinutes / 60} h of deep focus.")
        topProject?.let { out += Insight("بیشترین پیشرفت در پروژه «$it» بود.", "Most progress was in “$it”.") }
        if (out.isEmpty()) out += Insight("هنوز داده کافی نیست؛ چند کار انجام بده تا تحلیل‌ها ظاهر شوند.", "Not enough data yet — complete a few tasks to see insights.")
        return out
    }

    private val WEEKDAYS_FA = listOf("شنبه", "یکشنبه", "دوشنبه", "سه‌شنبه", "چهارشنبه", "پنجشنبه", "جمعه")
    private val WEEKDAYS_EN = listOf("Saturday", "Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday")
    private fun fa(n: Int) = ir.roozaneh.app.core.PersianText.number(n, true)
}
