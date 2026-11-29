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

    val weekly: StateFlow<List<Pair<Long, Int>>> = container.tasks.observeDaily(today - 6, today)
        .map { counts ->
            (0..6).map { offset ->
                val day = today - 6 + offset
                day to (counts.firstOrNull { it.day == day }?.done ?: 0)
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

    fun toggleHabit(habit: HabitEntity) {
        viewModelScope.launch {
            container.habits.toggle(habit.id, today, habit.targetPerDay)
        }
    }
}

data class TaskFilters(
    val projectId: Long? = null,
    val showCompleted: Boolean = true,
    val priority: Int? = null,
    val onlyToday: Boolean = false
)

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
                (!f.onlyToday || t.dueDate == today) &&
                t.archived == archived
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun setProject(id: Long?) = _filters.update { it.copy(projectId = id) }
    fun setShowCompleted(value: Boolean) = _filters.update { it.copy(showCompleted = value) }
    fun setPriority(p: Int?) = _filters.update { it.copy(priority = p) }
    fun setOnlyToday(value: Boolean) = _filters.update { it.copy(onlyToday = value) }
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
    val reminderEnabled: Boolean = true,
    val recurrence: Int = 0,
    val checklist: List<ir.roozaneh.app.data.local.ChecklistItemEntity> = emptyList(),
    val subtasks: List<TaskEntity> = emptyList(),
    val projects: List<ProjectEntity> = emptyList(),
    val loading: Boolean = true,
    val saved: Boolean = false,
    val valid: Boolean = false
)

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

    init {
        viewModelScope.launch {
            val projects = container.projects.all()
            val base = EditorState(
                projects = projects,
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
                    reminderEnabled = task?.remindAt != null,
                    recurrence = task?.recurrence ?: 0,
                    checklist = checklist,
                    subtasks = subtasks,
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
    fun setDueDate(day: Long?) = _state.update { it.copy(dueDate = day) }
    fun setTime(minutes: Int?) = _state.update { it.copy(dueMinutes = minutes) }
    fun setReminder(value: Boolean) = _state.update { it.copy(reminderEnabled = value) }
    fun setRecurrence(value: Int) = _state.update { it.copy(recurrence = value) }

    fun save() {
        val s = _state.value
        if (s.title.isBlank()) return
        viewModelScope.launch {
            container.tasks.save(
                TaskEntity(
                    id = s.id,
                    title = s.title.trim(),
                    notes = s.notes.trim(),
                    projectId = s.projectId,
                    parentId = s.parentId,
                    priority = s.priority,
                    dueDate = s.dueDate,
                    dueMinutes = s.dueMinutes,
                    remindAt = if (s.reminderEnabled) {
                        ir.roozaneh.app.core.reminders.ReminderScheduler
                            .reminderMillis(s.dueDate, s.dueMinutes)
                    } else null,
                    recurrence = s.recurrence
                ),
                checklist = s.checklist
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
