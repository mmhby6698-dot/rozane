package ir.roozaneh.app.ui.vm

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ir.roozaneh.app.core.AppContainer
import ir.roozaneh.app.core.Jalali
import ir.roozaneh.app.data.local.HabitEntity
import ir.roozaneh.app.data.local.HabitLogEntity
import ir.roozaneh.app.data.local.ProjectEntity
import ir.roozaneh.app.data.local.ProjectStats
import ir.roozaneh.app.data.local.TaskWithTags
import ir.roozaneh.app.data.local.TemplateEntity
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth

class ProjectsViewModel(private val container: AppContainer) : ViewModel() {

    val projects: StateFlow<List<ProjectEntity>> = container.projects.observe()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val stats: StateFlow<Map<Long, ProjectStats>> = container.tasks
        .observeProjectStats(LocalDate.now().toEpochDay())
        .map { list -> list.associateBy { it.projectId } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    val archived: StateFlow<List<ProjectEntity>> = container.projects.observeArchived()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun save(project: ProjectEntity) {
        viewModelScope.launch { container.projects.save(project) }
    }

    fun delete(id: Long) {
        viewModelScope.launch { container.projects.delete(id) }
    }

    fun archive(id: Long, value: Boolean) {
        viewModelScope.launch { container.projects.setArchived(id, value) }
    }

    fun toggleTask(item: TaskWithTags) {
        viewModelScope.launch { container.tasks.setDone(item.task, item.task.status == 0) }
    }
}

data class MonthCursor(
    val jalali: Boolean = true,
    val jy: Int = 0,
    val jm: Int = 0,
    val gy: Int = 0,
    val gm: Int = 0,
    val selectedDay: Long = LocalDate.now().toEpochDay()
)

@OptIn(ExperimentalCoroutinesApi::class)
class CalendarViewModel(private val container: AppContainer) : ViewModel() {

    private val now = LocalDate.now()
    private val jalaliToday = Jalali.toJalali(now.year, now.monthValue, now.dayOfMonth)

    private val _cursor = MutableStateFlow(
        MonthCursor(
            jalali = true,
            jy = jalaliToday[0],
            jm = jalaliToday[1],
            gy = now.year,
            gm = now.monthValue,
            selectedDay = now.toEpochDay()
        )
    )
    val cursor: StateFlow<MonthCursor> = _cursor.asStateFlow()

    private val _monthRange = MutableStateFlow(monthRange(_cursor.value))
    val monthRange: StateFlow<Pair<Long, Long>> = _monthRange.asStateFlow()

    val monthTasks: StateFlow<List<TaskWithTags>> = _monthRange
        .flatMapLatest { range -> container.tasks.observeBetween(range.first, range.second) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val dayTasks: StateFlow<List<TaskWithTags>> = _cursor
        .map { it.selectedDay }
        .flatMapLatest { day -> container.tasks.observeForDay(day) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val projects: StateFlow<List<ProjectEntity>> = container.projects.observe()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun setMode(jalali: Boolean) {
        _cursor.update { c ->
            val day = LocalDate.ofEpochDay(c.selectedDay)
            if (jalali) {
                val j = Jalali.toJalali(day.year, day.monthValue, day.dayOfMonth)
                c.copy(jalali = true, jy = j[0], jm = j[1])
            } else {
                c.copy(jalali = false, gy = day.year, gm = day.monthValue)
            }
        }
        refreshRange()
    }

    fun selectDay(epochDay: Long) = _cursor.update { it.copy(selectedDay = epochDay) }

    fun nextMonth() {
        _cursor.update { c ->
            if (c.jalali) {
                val (y, m) = if (c.jm == 12) c.jy + 1 to 1 else c.jy to c.jm + 1
                c.copy(jy = y, jm = m)
            } else {
                val next = YearMonth.of(c.gy, c.gm).plusMonths(1)
                c.copy(gy = next.year, gm = next.monthValue)
            }
        }
        refreshRange()
    }

    fun previousMonth() {
        _cursor.update { c ->
            if (c.jalali) {
                val (y, m) = if (c.jm == 1) c.jy - 1 to 12 else c.jy to c.jm - 1
                c.copy(jy = y, jm = m)
            } else {
                val prev = YearMonth.of(c.gy, c.gm).minusMonths(1)
                c.copy(gy = prev.year, gm = prev.monthValue)
            }
        }
        refreshRange()
    }

    fun goToday() {
        val today = LocalDate.now()
        val j = Jalali.toJalali(today.year, today.monthValue, today.dayOfMonth)
        _cursor.value = _cursor.value.copy(
            jy = j[0], jm = j[1], gy = today.year, gm = today.monthValue,
            selectedDay = today.toEpochDay()
        )
        refreshRange()
    }

    fun toggleTask(item: TaskWithTags) {
        viewModelScope.launch { container.tasks.setDone(item.task, item.task.status == 0) }
    }

    private fun refreshRange() {
        _monthRange.value = monthRange(_cursor.value)
    }

    private fun monthRange(cursor: MonthCursor): Pair<Long, Long> {
        return if (cursor.jalali) {
            val start = Jalali.toEpochDay(cursor.jy, cursor.jm, 1)
            val end = start + Jalali.monthLength(cursor.jy, cursor.jm) - 1
            start to end
        } else {
            val ym = YearMonth.of(cursor.gy, cursor.gm)
            ym.atDay(1).toEpochDay() to ym.atEndOfMonth().toEpochDay()
        }
    }
}

class HabitsViewModel(private val container: AppContainer) : ViewModel() {

    val today: Long = LocalDate.now().toEpochDay()

    val habits: StateFlow<List<HabitEntity>> = container.habits.observe()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val logs: StateFlow<List<HabitLogEntity>> = container.habits.observeLogs(today - 60, today)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun toggle(habit: HabitEntity) {
        viewModelScope.launch { container.habits.toggle(habit.id, today, habit.targetPerDay) }
    }

    fun save(habit: HabitEntity) {
        viewModelScope.launch { container.habits.save(habit) }
    }

    fun delete(id: Long) {
        viewModelScope.launch { container.habits.delete(id) }
    }

    fun logsFor(habitId: Long): Map<Long, Int> =
        logs.value.filter { it.habitId == habitId }.associate { it.epochDay to it.count }

    /** Consecutive scheduled days that were completed, walked backwards from today. */
    fun streak(habit: HabitEntity): Int {
        val byDay = logsFor(habit.id)
        var cursor = today
        var streak = 0
        var guard = 0
        while (guard < 366) {
            guard++
            val weekday = Jalali.weekdaySatFirst(cursor)
            val scheduled = (habit.daysMask shr weekday) and 1 == 1
            if (scheduled) {
                if ((byDay[cursor] ?: 0) >= habit.targetPerDay) {
                    streak++
                } else if (cursor != today) {
                    break
                }
            }
            cursor -= 1
        }
        return streak
    }
}

data class ReportData(
    val daily: List<Pair<Long, Int>> = emptyList(),
    val completedTotal: Int = 0,
    val openTotal: Int = 0,
    val overdue: Int = 0,
    val habitsDoneToday: Int = 0,
    val habitsTotal: Int = 0,
    val projectStats: List<Pair<ProjectEntity, ProjectStats>> = emptyList()
)

class ReportsViewModel(private val container: AppContainer) : ViewModel() {

    private val today = LocalDate.now().toEpochDay()

    val data: StateFlow<ReportData> = container.tasks.observeDaily(today - 29, today)
        .map { counts ->
            val days = (0..29).map { offset ->
                val day = today - 29 + offset
                day to (counts.firstOrNull { it.day == day }?.done ?: 0)
            }
            ReportData(daily = days)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ReportData())

    val allTasks: StateFlow<List<TaskWithTags>> = container.tasks.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val projectStats: StateFlow<Map<Long, ProjectStats>> = container.tasks.observeProjectStats(today)
        .map { it.associateBy { p -> p.projectId } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    val projects: StateFlow<List<ProjectEntity>> = container.projects.observe()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val habits: StateFlow<List<HabitEntity>> = container.habits.observe()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val todayLogs: StateFlow<List<HabitLogEntity>> = container.habits.observeLogs(today, today)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
}

class SearchViewModel(private val container: AppContainer) : ViewModel() {

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val results: StateFlow<List<TaskWithTags>> = _query
        .flatMapLatest { q ->
            if (q.isBlank()) kotlinx.coroutines.flow.flowOf(emptyList())
            else container.tasks.search(q.trim())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val archivedTasks: StateFlow<List<TaskWithTags>> = container.tasks.observeArchived()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun setQuery(value: String) {
        _query.value = value
    }

    fun purge(item: TaskWithTags) {
        viewModelScope.launch { container.tasks.delete(item.task.id) }
    }

    fun toggle(item: TaskWithTags) {
        viewModelScope.launch { container.tasks.setDone(item.task, item.task.status == 0) }
    }

    fun restore(item: TaskWithTags) {
        viewModelScope.launch { container.tasks.archiveMany(listOf(item.task.id), false) }
    }

    fun delete(item: TaskWithTags) {
        viewModelScope.launch { container.tasks.delete(item.task.id) }
    }
}

class TemplatesViewModel(private val container: AppContainer) : ViewModel() {

    val templates: StateFlow<List<TemplateEntity>> = container.templates.observe()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val projects: StateFlow<List<ProjectEntity>> = container.projects.observe()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    fun clearMessage() {
        _message.value = null
    }

    fun apply(template: TemplateEntity, startDay: Long, projectId: Long? = null, onDone: (Int) -> Unit) {
        viewModelScope.launch {
            _busy.value = true
            val count = container.templates.apply(template, startDay, projectId)
            _busy.value = false
            onDone(count)
        }
    }

    fun delete(template: TemplateEntity) {
        viewModelScope.launch { container.templates.delete(template.id) }
    }

    fun saveProjectAsTemplate(projectId: Long, title: String, onDone: (Boolean) -> Unit) {
        viewModelScope.launch {
            val project = container.projects.get(projectId)
            val tasks = container.tasks.observeByProject(projectId).first()
            val payload = ir.roozaneh.app.data.repository.TemplatePayload(
                projectName = project?.name,
                tasks = tasks.map { item ->
                    ir.roozaneh.app.data.repository.TemplateTask(
                        title = item.task.title,
                        description = item.task.notes,
                        priority = item.task.priority,
                        dueOffset = item.task.dueDate?.let { (it - LocalDate.now().toEpochDay()).toInt() },
                        checklist = container.tasks.checklistItems(item.task.id).map { it.text }
                    )
                }
            )
            val json = kotlinx.serialization.json.Json { encodeDefaults = true }
            container.templates.save(
                TemplateEntity(
                    title = title,
                    description = project?.description.orEmpty(),
                    category = "custom",
                    builtIn = false,
                    payload = json.encodeToString(
                        ir.roozaneh.app.data.repository.TemplatePayload.serializer(),
                        payload
                    )
                )
            )
            onDone(true)
        }
    }
}

class RemindersViewModel(private val container: AppContainer) : ViewModel() {

    private val _upcoming = MutableStateFlow<List<ir.roozaneh.app.data.local.TaskEntity>>(emptyList())
    val upcoming: StateFlow<List<ir.roozaneh.app.data.local.TaskEntity>> = _upcoming.asStateFlow()

    private val _exactAllowed = MutableStateFlow(true)
    val exactAllowed: StateFlow<Boolean> = _exactAllowed.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _upcoming.value = container.tasks.upcomingReminders()
                .filter { (it.remindAt ?: 0) > System.currentTimeMillis() }
                .sortedBy { it.remindAt }
            _exactAllowed.value = container.tasks.hasExactAlarmPermission()
        }
    }

    fun reschedule() {
        viewModelScope.launch {
            container.tasks.rescheduleAll()
            refresh()
        }
    }

    fun cancelReminder(taskId: Long) {
        viewModelScope.launch {
            container.database.taskDao().setRemindAt(taskId, null)
            container.reminders.cancel(taskId)
            refresh()
        }
    }
}
