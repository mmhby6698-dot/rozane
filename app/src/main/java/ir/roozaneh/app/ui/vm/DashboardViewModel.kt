package ir.roozaneh.app.ui.vm

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ir.roozaneh.app.core.AppContainer
import ir.roozaneh.app.data.local.HabitEntity
import ir.roozaneh.app.data.local.HabitLogEntity
import ir.roozaneh.app.data.local.ProjectEntity
import ir.roozaneh.app.data.local.TaskEntity
import ir.roozaneh.app.data.local.TaskWithTags
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

class DashboardViewModel(private val container: AppContainer) : ViewModel() {

    val today: Long = LocalDate.now().toEpochDay()

    val todayTasks: StateFlow<List<TaskWithTags>> = container.tasks.observeForDay(today)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val openCount: StateFlow<Int> = container.tasks.observeOpenDue(today)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    val projects: StateFlow<List<ProjectEntity>> = container.projects.observe()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val habits: StateFlow<List<HabitEntity>> = container.habits.observe()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val todayLogs: StateFlow<List<HabitLogEntity>> = container.habits.observeLogs(today, today)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Tasks completed on each of the last 7 days (by completion date, not due date). */
    val weekly: StateFlow<List<Pair<Long, Int>>> = container.database.statsDao().observeAllTopLevel()
        .map { tasks ->
            val byDay = tasks.mapNotNull { t -> t.completedAt?.takeIf { t.status == 1 }?.let { ir.roozaneh.app.core.stats.Metrics.dayOf(it) } }
                .groupingBy { it }.eachCount()
            (0..6).map { offset ->
                val day = today - 6 + offset
                day to (byDay[day] ?: 0)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val projectNames: StateFlow<Map<Long, ProjectEntity>> = projects
        .map { list -> list.associateBy { it.id } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    val greetingStats: StateFlow<Pair<Int, Int>> = combine(todayTasks, openCount) { tasks, open ->
        tasks.count { it.task.status == 1 } to open
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0 to 0)

    fun toggleTask(item: TaskWithTags) {
        viewModelScope.launch {
            container.tasks.setDone(item.task, item.task.status == 0)
        }
    }

    fun postponeTask(item: TaskWithTags) {
        viewModelScope.launch { container.tasks.postponeOneDay(item.task) }
    }

    fun toggleHabit(habit: HabitEntity) {
        viewModelScope.launch {
            container.habits.toggle(habit.id, today, habit.targetPerDay)
        }
    }
}

/** Built-in smart lists (like Todoist/TickTick filters). */
enum class SmartList { ALL, TODAY, OVERDUE, NEXT7, NO_DATE, URGENT }

data class TaskFilters(
    val projectId: Long? = null,
    val showCompleted: Boolean = true,
    val priority: Int? = null,
    val smart: SmartList = SmartList.ALL,
    val tagId: Long? = null
) {
    val onlyToday: Boolean get() = smart == SmartList.TODAY

    fun matches(t: TaskEntity, tagIds: List<Long>, today: Long): Boolean = when (smart) {
        SmartList.ALL -> true
        SmartList.TODAY -> t.dueDate == today || (t.status == 0 && t.dueDate != null && t.dueDate < today)
        SmartList.OVERDUE -> t.status == 0 && t.dueDate != null && t.dueDate < today
        SmartList.NEXT7 -> t.dueDate != null && t.dueDate in today..(today + 7)
        SmartList.NO_DATE -> t.dueDate == null
        SmartList.URGENT -> t.priority == 3
    } && (tagId == null || tagId in tagIds)
}

class TasksViewModel(private val container: AppContainer) : ViewModel() {

    val tasks: StateFlow<List<TaskWithTags>> = container.tasks.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val projects: StateFlow<List<ProjectEntity>> = container.projects.observe()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _filters = MutableStateFlow(TaskFilters())
    val filters: StateFlow<TaskFilters> = _filters.asStateFlow()

    private val _selection = MutableStateFlow<Set<Long>>(emptySet())
    val selection: StateFlow<Set<Long>> = _selection.asStateFlow()

    private val _archived = MutableStateFlow(false)
    val archived: StateFlow<Boolean> = _archived.asStateFlow()

    val visible: StateFlow<List<TaskWithTags>> = combine(tasks, _filters, _archived) { list, f, archived ->
        val today = LocalDate.now().toEpochDay()
        list.filter { item ->
            val t = item.task
            (f.projectId == null || t.projectId == f.projectId) &&
                (f.showCompleted || t.status == 0) &&
                (f.priority == null || t.priority == f.priority) &&
                f.matches(t, item.tags.map { it.id }, today) &&
                t.archived == archived
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun setProject(id: Long?) = _filters.update { it.copy(projectId = id) }
    fun setShowCompleted(value: Boolean) = _filters.update { it.copy(showCompleted = value) }
    fun setPriority(p: Int?) = _filters.update { it.copy(priority = p) }
    fun setOnlyToday(value: Boolean) = _filters.update { it.copy(smart = if (value) SmartList.TODAY else SmartList.ALL) }
    fun setSmart(value: SmartList) = _filters.update { it.copy(smart = if (it.smart == value) SmartList.ALL else value) }
    fun setTag(id: Long?) = _filters.update { it.copy(tagId = if (it.tagId == id) null else id) }

    val tags: StateFlow<List<ir.roozaneh.app.data.local.TagEntity>> = container.database.tagDao().observe()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    fun clearFilters() { _filters.value = TaskFilters() }
    fun setArchivedMode(value: Boolean) {
        _archived.value = value
        _selection.value = emptySet()
    }

    fun toggleSelect(id: Long) = _selection.update { if (id in it) it - id else it + id }
    fun clearSelection() = _selection.update { emptySet() }
    fun selectAll() = _selection.update { visible.value.map { it.task.id }.toSet() }

    fun toggleDone(item: TaskWithTags) {
        viewModelScope.launch { container.tasks.setDone(item.task, item.task.status == 0) }
    }

    fun postponeTask(item: TaskWithTags) {
        viewModelScope.launch { container.tasks.postponeOneDay(item.task) }
    }

    fun completeSelected(done: Boolean) {
        val ids = _selection.value.toList()
        if (ids.isEmpty()) return
        viewModelScope.launch {
            container.tasks.completeMany(ids, done)
            clearSelection()
        }
    }

    fun archiveSelected(archived: Boolean) {
        val ids = _selection.value.toList()
        if (ids.isEmpty()) return
        viewModelScope.launch {
            container.tasks.archiveMany(ids, archived)
            clearSelection()
        }
    }

    fun deleteSelected() {
        val ids = _selection.value.toList()
        if (ids.isEmpty()) return
        viewModelScope.launch {
            container.tasks.deleteMany(ids)
            clearSelection()
        }
    }

    fun moveSelected(projectId: Long?) {
        val ids = _selection.value.toList()
        if (ids.isEmpty()) return
        viewModelScope.launch {
            container.tasks.moveMany(ids, projectId)
            clearSelection()
        }
    }
}

data class EditorState(
    val id: Long = 0,
    val title: String = "",
    val notes: String = "",
    val projectId: Long? = null,
    val parentId: Long? = null,
    val projectName: String? = null,
    val priority: Int = 1,
    val dueDate: Long? = null,
    val dueMinutes: Int? = null,
    /** Minutes before the due time; null = no reminder. */
    val reminderOffset: Int? = null,
    val recurrence: Int = 0,
    val estimateMinutes: Int? = null,
    val checklist: List<ir.roozaneh.app.data.local.ChecklistItemEntity> = emptyList(),
    val subtasks: List<TaskEntity> = emptyList(),
    val projects: List<ProjectEntity> = emptyList(),
    val allTags: List<ir.roozaneh.app.data.local.TagEntity> = emptyList(),
    val tagIds: Set<Long> = emptySet(),
    val loading: Boolean = true,
    val saved: Boolean = false,
    val valid: Boolean = false,
    val deleted: TaskEntity? = null
) {
    val reminderEnabled: Boolean get() = reminderOffset != null

    /** Fire time of the configured reminder, or null. */
    val reminderAt: Long?
        get() = ir.roozaneh.app.core.reminders.ReminderMath.reminderMillis(dueDate, dueMinutes, reminderOffset)

    /** True when a reminder is configured but its time has already passed (it would never ring). */
    val reminderInPast: Boolean
        get() = reminderAt?.let { it <= System.currentTimeMillis() } ?: false
}

class TaskEditorViewModel(
    private val container: AppContainer,
    private val taskId: Long,
    private val presetDay: Long? = null,
    private val presetProjectId: Long? = null
) : ViewModel() {

    private val _state = MutableStateFlow(
        EditorState(dueDate = presetDay, projectId = presetProjectId)
    )
    val state: StateFlow<EditorState> = _state.asStateFlow()

    /** The row as loaded, so saving an edit never resets status, dates or ordering. */
    private var original: TaskEntity? = null
    private var defaultOffset: Int = 0

    init {
        viewModelScope.launch {
            val projects = container.projects.all()
            val tags = container.tasks.tags()
            defaultOffset = container.settings.settings.first().defaultReminderOffset
            val base = EditorState(
                projects = projects,
                allTags = tags,
                dueDate = presetDay,
                projectId = presetProjectId
            )
            if (taskId == 0L) {
                _state.value = base.copy(loading = false, valid = false)
            } else {
                val existing = container.tasks.get(taskId)
                val checklist = container.tasks.checklistItems(taskId)
                val subtasks = container.database.taskDao().subtasksOf(taskId)
                val task = existing?.task
                original = task
                _state.value = base.copy(
                    id = taskId,
                    title = task?.title.orEmpty(),
                    notes = task?.notes.orEmpty(),
                    projectId = task?.projectId,
                    parentId = task?.parentId,
                    projectName = projects.firstOrNull { it.id == task?.projectId }?.name,
                    priority = task?.priority ?: 1,
                    dueDate = task?.dueDate,
                    dueMinutes = task?.dueMinutes,
                    reminderOffset = task?.reminderOffset,
                    recurrence = task?.recurrence ?: 0,
                    estimateMinutes = task?.estimateMinutes,
                    checklist = checklist,
                    subtasks = subtasks,
                    tagIds = existing?.tags?.map { it.id }?.toSet().orEmpty(),
                    loading = false,
                    valid = task != null
                )
            }
        }
    }

    fun setTitle(value: String) = _state.update { it.copy(title = value, valid = value.isNotBlank()) }
    fun setNotes(value: String) = _state.update { it.copy(notes = value) }
    fun setProject(id: Long?) = _state.update { it.copy(projectId = id) }
    fun setPriority(value: Int) = _state.update { it.copy(priority = value) }
    fun setDueDate(day: Long?) = _state.update {
        if (day == null) it.copy(dueDate = null, dueMinutes = null, reminderOffset = null) else it.copy(dueDate = day)
    }

    /** Picking a time turns the reminder on by default (like other task apps). */
    fun setTime(minutes: Int?) = _state.update {
        when {
            minutes == null -> it.copy(dueMinutes = null, reminderOffset = null)
            it.dueMinutes == null && it.reminderOffset == null -> it.copy(dueMinutes = minutes, reminderOffset = defaultOffset)
            else -> it.copy(dueMinutes = minutes)
        }
    }

    fun setReminder(value: Boolean) = _state.update {
        it.copy(reminderOffset = if (value) (it.reminderOffset ?: defaultOffset) else null)
    }

    fun setReminderOffset(minutes: Int) = _state.update { it.copy(reminderOffset = minutes) }
    fun setRecurrence(value: Int) = _state.update { it.copy(recurrence = value) }
    fun setEstimate(value: Int?) = _state.update { it.copy(estimateMinutes = value) }
    fun toggleTag(id: Long) = _state.update { s -> s.copy(tagIds = if (id in s.tagIds) s.tagIds - id else s.tagIds + id) }

    fun createTag(name: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            val id = container.tasks.createTag(name.trim().removePrefix("#"), 0xFF8B7CF6)
            val tags = container.tasks.tags()
            _state.update { it.copy(allTags = tags, tagIds = it.tagIds + id) }
        }
    }

    /**
     * Natural-language quick add: pull date/time/priority/#tags/@project/recurrence out of the
     * title. Only fills fields the user has not set explicitly.
     */
    fun applySmartParse() {
        viewModelScope.launch { applySmartParseNow() }
    }

    private suspend fun applySmartParseNow() {
        val s = _state.value
        val parsed = ir.roozaneh.app.core.parse.QuickParser.parse(s.title, java.time.LocalDate.now().toEpochDay())
        if (!parsed.hasAnything) return
        val tagIds = s.tagIds.toMutableSet()
        var allTags = s.allTags
        parsed.tags.forEach { name ->
            val existing = allTags.firstOrNull { it.name.equals(name, ignoreCase = true) }
            tagIds += existing?.id ?: container.tasks.createTag(name, 0xFF8B7CF6)
        }
        if (parsed.tags.isNotEmpty()) allTags = container.tasks.tags()
        val project = parsed.project?.let { name ->
            s.projects.firstOrNull { it.name.equals(name, true) } ?: s.projects.firstOrNull { it.name.contains(name, true) }
        }
        _state.update {
            val due = it.dueDate ?: parsed.dueDate
            val minutes = it.dueMinutes ?: parsed.dueMinutes
            it.copy(
                title = parsed.title,
                dueDate = due,
                dueMinutes = if (due == null) null else minutes,
                reminderOffset = it.reminderOffset ?: if (due != null && parsed.dueMinutes != null && it.dueMinutes == null) defaultOffset else null,
                priority = parsed.priority ?: it.priority,
                recurrence = if (it.recurrence == 0) parsed.recurrence ?: 0 else it.recurrence,
                projectId = it.projectId ?: project?.id,
                tagIds = tagIds,
                allTags = allTags,
                valid = parsed.title.isNotBlank()
            )
        }
    }

    fun save() {
        if (_state.value.title.isBlank()) return
        viewModelScope.launch {
            if (_state.value.id == 0L) applySmartParseNow()
            val s = _state.value
            val base = original ?: TaskEntity(title = s.title.trim())
            container.tasks.save(
                base.copy(
                    id = s.id,
                    title = s.title.trim(),
                    notes = s.notes.trim(),
                    projectId = s.projectId,
                    parentId = s.parentId,
                    priority = s.priority,
                    dueDate = s.dueDate,
                    dueMinutes = if (s.dueDate == null) null else s.dueMinutes,
                    reminderOffset = if (s.dueDate != null && s.dueMinutes != null) s.reminderOffset else null,
                    recurrence = s.recurrence,
                    estimateMinutes = s.estimateMinutes
                ),
                checklist = if (s.id == 0L) s.checklist else null,
                tagIds = s.tagIds.toList()
            )
            _state.update { it.copy(saved = true) }
        }
    }

    fun delete() {
        val id = _state.value.id
        if (id == 0L) return
        viewModelScope.launch {
            container.tasks.delete(id)
            _state.update { it.copy(saved = true) }
        }
    }

    fun addChecklist(text: String) {
        val id = _state.value.id
        if (text.isBlank()) return
        if (id == 0L) {
            val draft = ir.roozaneh.app.data.local.ChecklistItemEntity(
                taskId = 0,
                text = text.trim(),
                sortOrder = _state.value.checklist.size
            )
            _state.update { it.copy(checklist = it.checklist + draft) }
        } else {
            viewModelScope.launch {
                container.tasks.addChecklistItem(id, text.trim())
                _state.update { it.copy(checklist = container.tasks.checklistItems(id)) }
            }
        }
    }

    fun toggleChecklist(item: ir.roozaneh.app.data.local.ChecklistItemEntity) {
        val id = _state.value.id
        if (id == 0L) {
            _state.update { s ->
                s.copy(checklist = s.checklist.map { if (it === item) it.copy(done = !it.done) else it })
            }
        } else {
            viewModelScope.launch {
                container.tasks.toggleChecklist(item)
                _state.update { it.copy(checklist = container.tasks.checklistItems(id)) }
            }
        }
    }

    fun removeChecklist(item: ir.roozaneh.app.data.local.ChecklistItemEntity) {
        val id = _state.value.id
        if (id == 0L) {
            _state.update { s -> s.copy(checklist = s.checklist.filter { it !== item }) }
        } else {
            viewModelScope.launch {
                container.tasks.removeChecklist(item.id)
                _state.update { it.copy(checklist = container.tasks.checklistItems(id)) }
            }
        }
    }

    fun addSubtask(text: String) {
        val s = _state.value
        if (text.isBlank() || s.id == 0L) return
        viewModelScope.launch {
            container.tasks.addSubtask(TaskEntity(id = s.id, title = s.title, projectId = s.projectId), text.trim())
            _state.update { it.copy(subtasks = container.database.taskDao().subtasksOf(s.id)) }
        }
    }
}
