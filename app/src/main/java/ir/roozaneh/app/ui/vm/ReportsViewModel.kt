package ir.roozaneh.app.ui.vm

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ir.roozaneh.app.core.AppContainer
import ir.roozaneh.app.core.stats.Bucket
import ir.roozaneh.app.core.stats.DayRange
import ir.roozaneh.app.core.stats.FocusFact
import ir.roozaneh.app.core.stats.HabitFact
import ir.roozaneh.app.core.stats.HabitStats
import ir.roozaneh.app.core.stats.Insight
import ir.roozaneh.app.core.stats.Metrics
import ir.roozaneh.app.core.stats.Period
import ir.roozaneh.app.core.stats.Summary
import ir.roozaneh.app.core.stats.TaskFact
import ir.roozaneh.app.data.local.FocusSessionEntity
import ir.roozaneh.app.data.local.HabitEntity
import ir.roozaneh.app.data.local.HabitLogEntity
import ir.roozaneh.app.data.local.ProjectEntity
import ir.roozaneh.app.data.local.TagEntity
import ir.roozaneh.app.data.local.TaskEntity
import ir.roozaneh.app.data.local.TaskEventEntity
import ir.roozaneh.app.data.local.TaskTagCrossRef
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import java.time.LocalDate

data class ReportControls(
    val period: Period = Period.WEEK,
    val offset: Int = 0,
    val burndownProject: Long? = null
)

data class Named(val id: Long, val name: String, val color: Long, val value: Int)
data class HabitRow(val name: String, val color: Long, val stats: HabitStats)

data class ReportUi(
    val loaded: Boolean = false,
    val controls: ReportControls = ReportControls(),
    val jalali: Boolean = true,
    val today: Long = LocalDate.now().toEpochDay(),
    val range: DayRange = DayRange(0, 0),
    val buckets: List<Bucket> = emptyList(),
    val trend: List<Int> = emptyList(),
    val previousTrend: List<Int> = emptyList(),
    val hourTrend: List<Int> = emptyList(),
    val previousHourTrend: List<Int> = emptyList(),
    val focusTrend: List<Int> = emptyList(),
    val summary: Summary? = null,
    val previous: Summary? = null,
    val taskHeat: List<List<Int?>> = emptyList(),
    val habitHeat: List<List<Int?>> = emptyList(),
    val grid: List<IntArray> = emptyList(),
    val priorities: List<Pair<Int, Int>> = emptyList(),
    val projects: List<Named> = emptyList(),
    val tags: List<Named> = emptyList(),
    val burndownActual: List<Int> = emptyList(),
    val burndownIdeal: List<Float> = emptyList(),
    val burndownDays: List<Long> = emptyList(),
    val allProjects: List<ProjectEntity> = emptyList(),
    val habits: List<HabitRow> = emptyList(),
    val insights: List<Insight> = emptyList(),
    val openTotal: Int = 0
)

private data class Raw(
    val tasks: List<TaskEntity>,
    val taskTags: List<TaskTagCrossRef>,
    val projects: List<ProjectEntity>,
    val tags: List<TagEntity>,
    val habits: List<HabitEntity>,
    val logs: List<HabitLogEntity>,
    val focus: List<FocusSessionEntity>,
    val events: List<TaskEventEntity> = emptyList(),
    val allTasks: List<TaskEntity> = emptyList()
)

class ReportsViewModel(private val container: AppContainer) : ViewModel() {

    private val controls = MutableStateFlow(ReportControls())
    private val stats = container.database.statsDao()

    private val raw = combine(
        stats.observeAllTasks(),
        stats.observeAllEvents(),
        stats.observeTaskTags(),
        container.projects.observe(),
        container.database.tagDao().observe()
    ) { tasks, events, tt, projects, tags ->
        Raw(tasks.filter { it.parentId == null }, tt, projects, tags, emptyList(), emptyList(), emptyList(), events, tasks)
    }
        .combine(container.habits.observe()) { r, habits -> r.copy(habits = habits) }
        .combine(stats.observeAllHabitLogs()) { r, logs -> r.copy(logs = logs) }
        .combine(stats.observeFocus()) { r, focus -> r.copy(focus = focus) }

    val ui: StateFlow<ReportUi> = combine(raw, controls, container.settings.settings.map { it.calendarJalali }.distinctUntilChanged()) { r, c, jalali ->
        compute(r, c, jalali)
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ReportUi())

    fun setPeriod(p: Period) = controls.update { it.copy(period = p, offset = 0) }
    fun shift(by: Int) = controls.update { it.copy(offset = (it.offset + by).coerceAtMost(0)) }
    fun setBurndownProject(id: Long?) = controls.update { it.copy(burndownProject = id) }

    private fun compute(r: Raw, c: ReportControls, jalali: Boolean): ReportUi {
        val today = LocalDate.now().toEpochDay()
        val tagsByTask = r.taskTags.groupBy({ it.taskId }, { it.tagId })
        val facts = r.tasks.map { t ->
            TaskFact(t.id, t.projectId, t.priority, t.dueDate, t.createdAt, t.completedAt?.takeIf { t.status == 1 }, t.archived, tagsByTask[t.id].orEmpty())
        }
        val focus = r.focus.map { FocusFact(it.taskId, it.startedAt, it.durationSeconds) }
        val history = Metrics.completionHistory(r.events, r.allTasks, tagsByTask)

        val range = Metrics.range(c.period, today, c.offset, jalali)
        val prevRange = Metrics.range(c.period, today, c.offset - 1, jalali)
        val buckets = Metrics.buckets(c.period, range, jalali)
        val prevBuckets = Metrics.buckets(c.period, prevRange, jalali)
        val summary = Metrics.summarize(facts, focus, range, today, completions = history)
        val previous = Metrics.summarize(facts, focus, prevRange, today, completions = history)
        val grid = Metrics.hourWeekday(history, range)

        val projectById = r.projects.associateBy { it.id }
        val projectBreak = Metrics.breakdown(history, range) { listOf(it.projectId ?: -1L) }.map { (id, n) ->
            val p = projectById[id]
            Named(id, p?.name ?: "", p?.color ?: 0xFF9E9E9E, n)
        }
        val tagById = r.tags.associateBy { it.id }
        val tagBreak = Metrics.breakdown(history, range) { it.tagIds }.mapNotNull { (id, n) ->
            tagById[id]?.let { Named(id, it.name, it.color, n) }
        }
        val priorities = Metrics.breakdown(history, range) { listOf(it.priority) }.sortedByDescending { it.first }

        val bdEnd = minOf(range.end, today)
        val bdRange = DayRange(range.start, maxOf(range.start, bdEnd))
        val bdTasks = facts.filter { c.burndownProject == null || it.projectId == c.burndownProject }
        val (actual, ideal) = Metrics.burndown(bdTasks, bdRange)

        val heatEnd = minOf(today, range.end)
        val taskHeat = Metrics.heatmap(Metrics.completionsByDay(history), heatEnd, 18, jalali)

        val habitById = r.habits.associateBy { it.id }
        val logsByHabit = r.logs.groupBy { it.habitId }
        val habitDoneByDay = HashMap<Long, Int>()
        r.logs.forEach { l ->
            val h = habitById[l.habitId] ?: return@forEach
            if (l.count >= h.targetPerDay.coerceAtLeast(1)) habitDoneByDay[l.epochDay] = (habitDoneByDay[l.epochDay] ?: 0) + 1
        }
        val habitHeat = Metrics.heatmap(habitDoneByDay, heatEnd, 18, jalali)
        val habitRows = r.habits.map { h ->
            val fact = HabitFact(h.id, h.daysMask, h.targetPerDay, Metrics.dayOf(h.createdAt))
            val logs = logsByHabit[h.id].orEmpty().associate { it.epochDay to it.count }
            HabitRow(h.name, h.color, Metrics.habitStats(fact, logs, today, window = range.days.coerceAtLeast(7)))
        }.sortedByDescending { it.stats.current }

        val insights = Metrics.insights(
            summary, previous, grid,
            habitRows.map { it.name to it.stats },
            projectBreak.firstOrNull { it.id != -1L }?.name
        )

        return ReportUi(
            loaded = true,
            controls = c,
            jalali = jalali,
            today = today,
            range = range,
            buckets = buckets,
            trend = Metrics.trend(history, buckets),
            previousTrend = Metrics.trend(history, prevBuckets),
            hourTrend = Metrics.hourWeekday(history, range).getOrNull(ir.roozaneh.app.core.Jalali.weekdaySatFirst(range.start))?.toList().orEmpty(),
            previousHourTrend = Metrics.hourWeekday(history, prevRange).getOrNull(ir.roozaneh.app.core.Jalali.weekdaySatFirst(prevRange.start))?.toList().orEmpty(),
            focusTrend = Metrics.focusTrend(focus, buckets),
            summary = summary,
            previous = previous,
            taskHeat = taskHeat,
            habitHeat = habitHeat,
            grid = grid,
            priorities = priorities,
            projects = projectBreak,
            tags = tagBreak,
            burndownActual = actual,
            burndownIdeal = ideal,
            burndownDays = (bdRange.start..bdRange.end).toList(),
            allProjects = r.projects,
            habits = habitRows,
            insights = insights,
            openTotal = facts.count { !it.done && !it.archived }
        )
    }
}
