package ir.roozaneh.app

import ir.roozaneh.app.core.Jalali
import ir.roozaneh.app.core.stats.DayRange
import ir.roozaneh.app.core.stats.FocusFact
import ir.roozaneh.app.core.stats.HabitFact
import ir.roozaneh.app.core.stats.Metrics
import ir.roozaneh.app.core.stats.Period
import ir.roozaneh.app.core.stats.TaskFact
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class MetricsTest {

    private val zone = ZoneId.of("Asia/Tehran")
    private fun day(y: Int, m: Int, d: Int) = LocalDate.of(y, m, d).toEpochDay()
    private fun at(day: Long, hour: Int = 12) =
        LocalDate.ofEpochDay(day).atTime(hour, 0).atZone(zone).toInstant().toEpochMilli()

    // Wednesday 2026-12-02 = 11 Azar 1405.
    private val today = day(2026, 12, 2)

    @Test
    fun jalaliWeekStartsOnSaturday() {
        val r = Metrics.range(Period.WEEK, today, 0, jalali = true)
        assertEquals(day(2026, 11, 28), r.start) // Saturday
        assertEquals(day(2026, 12, 4), r.end)    // Friday
        val prev = Metrics.range(Period.WEEK, today, -1, jalali = true)
        assertEquals(r.start - 7, prev.start)
    }

    @Test
    fun jalaliMonthAndYearBoundaries() {
        val month = Metrics.range(Period.MONTH, today, 0, jalali = true)
        assertEquals(Jalali.toEpochDay(1405, 9, 1), month.start)
        assertEquals(30, month.days) // Azar has 30 days
        val prev = Metrics.range(Period.MONTH, Jalali.toEpochDay(1405, 1, 10), -1, jalali = true)
        assertEquals(Jalali.toEpochDay(1404, 12, 1), prev.start) // wraps to Esfand of previous year
        val year = Metrics.range(Period.YEAR, today, 0, jalali = true)
        assertEquals(Jalali.toEpochDay(1405, 1, 1), year.start)
        assertEquals(12, Metrics.buckets(Period.YEAR, year).size)
        assertEquals(9, Metrics.buckets(Period.YEAR, year)[8].label)
    }

    @Test
    fun summaryCountsCompletionAndOnTime() {
        val week = Metrics.range(Period.WEEK, today)
        val tasks = listOf(
            TaskFact(1, dueDate = today, createdAt = at(today - 3), completedAt = at(today)),        // on time
            TaskFact(2, dueDate = today - 2, createdAt = at(today - 5), completedAt = at(today)),    // late
            TaskFact(3, dueDate = today + 1, createdAt = at(today - 1)),                             // open, due this week
            TaskFact(4, dueDate = today - 1, createdAt = at(today - 2)),                             // overdue
            TaskFact(5, createdAt = at(today - 30), completedAt = at(today - 20))                    // other period
        )
        val s = Metrics.summarize(tasks, listOf(FocusFact(1, at(today), 1500)), week, today, zone)
        assertEquals(2, s.completed)
        assertEquals(1, s.onTime)
        assertEquals(50, s.onTimeRate)
        assertEquals(4, s.dueInRange)
        assertEquals(2, s.dueCompleted) // tasks 1 and 2 are due this week and done
        assertEquals(50, s.completionRate)
        assertEquals(1, s.overdueOpen)
        assertEquals(25, s.focusMinutes)
        assertEquals(1, s.activeDays)
    }

    @Test
    fun trendUsesCompletionDateNotDueDate() {
        // The old report grouped by due date, so tasks without a due date never counted.
        val week = Metrics.range(Period.WEEK, today)
        val buckets = Metrics.buckets(Period.WEEK, week)
        val tasks = listOf(TaskFact(1, createdAt = at(today - 1), completedAt = at(today)))
        val trend = Metrics.trend(tasks, buckets, zone)
        assertEquals(1, trend.sum())
        assertEquals(1, trend[(today - week.start).toInt()])
    }

    @Test
    fun deltaAndEmptyPrevious() {
        assertEquals(50, Metrics.delta(15, 10))
        assertEquals(-50, Metrics.delta(5, 10))
        assertNull(Metrics.delta(5, 0))
    }

    @Test
    fun heatmapShape() {
        val grid = Metrics.heatmap(mapOf(today to 3), today, 4)
        assertEquals(4, grid.size)
        assertTrue(grid.all { it.size == 7 })
        assertEquals(3, grid.last()[Jalali.weekdaySatFirst(today)])
        assertNull(grid.last()[6]) // Friday after today
    }

    @Test
    fun hourWeekdayGrid() {
        val tasks = listOf(TaskFact(1, createdAt = at(today), completedAt = at(today, 21)))
        val grid = Metrics.hourWeekday(tasks, DayRange(today, today), zone)
        assertEquals(1, grid[Jalali.weekdaySatFirst(today)][21])
    }

    @Test
    fun breakdownByProjectSorted() {
        val r = DayRange(today, today)
        val tasks = listOf(
            TaskFact(1, projectId = 7, createdAt = at(today), completedAt = at(today)),
            TaskFact(2, projectId = 7, createdAt = at(today), completedAt = at(today)),
            TaskFact(3, projectId = 9, createdAt = at(today), completedAt = at(today)),
            TaskFact(4, projectId = 9, createdAt = at(today))
        )
        val b = Metrics.breakdown(tasks, r, zone) { listOf(it.projectId) }
        assertEquals(listOf(7L to 2, 9L to 1), b)
    }

    @Test
    fun burndownGoesDownAsTasksComplete() {
        val r = DayRange(today - 2, today)
        val tasks = listOf(
            TaskFact(1, createdAt = at(today - 2), completedAt = at(today - 1)),
            TaskFact(2, createdAt = at(today - 2), completedAt = at(today)),
            TaskFact(3, createdAt = at(today - 2))
        )
        val (actual, ideal) = Metrics.burndown(tasks, r, zone)
        assertEquals(listOf(3, 2, 1), actual)
        assertEquals(3f, ideal.first())
        assertEquals(0f, ideal.last())
    }

    @Test
    fun habitStreakSkipsUnscheduledDaysAndPendingToday() {
        // Every day except Friday (bit 6).
        val habit = HabitFact(1, daysMask = 0b0111111, target = 1, createdDay = today - 20)
        val logs = ((today - 6)..(today - 1)).filter { Jalali.weekdaySatFirst(it) != 6 }.associateWith { 1 }
        val stats = Metrics.habitStats(habit, logs, today)
        assertEquals(5, stats.current) // 6 days minus the Friday, today pending
        assertTrue(stats.best >= 5)
        assertTrue(stats.consistency in 1..100)
    }

    @Test
    fun insightsNeverEmpty() {
        val s = Metrics.summarize(emptyList(), emptyList(), DayRange(today, today), today, zone)
        assertTrue(Metrics.insights(s, s, List(7) { IntArray(24) }, emptyList(), null).isNotEmpty())
    }

    @Test fun dayRangeIsSingleDay() {
        val today = 20_000L
        val r = Metrics.range(Period.DAY, today, 0)
        assertEquals(today, r.start)
        assertEquals(today, r.end)
        assertEquals(today - 1, Metrics.range(Period.DAY, today, -1).start)
        assertEquals(1, Metrics.buckets(Period.DAY, r).size)
    }
}
