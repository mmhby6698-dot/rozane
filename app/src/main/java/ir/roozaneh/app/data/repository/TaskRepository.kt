package ir.roozaneh.app.data.repository

import android.content.Context
import androidx.room.withTransaction
import ir.roozaneh.app.core.reminders.ReminderScheduler
import ir.roozaneh.app.data.local.AppDatabase
import ir.roozaneh.app.data.local.ChecklistItemEntity
import ir.roozaneh.app.data.local.HabitEntity
import ir.roozaneh.app.data.local.HabitLogEntity
import ir.roozaneh.app.data.local.ProjectEntity
import ir.roozaneh.app.data.local.TagEntity
import ir.roozaneh.app.data.local.TaskEntity
import ir.roozaneh.app.data.local.TaskTagCrossRef
import ir.roozaneh.app.data.local.TaskWithTags
import ir.roozaneh.app.widget.WidgetUpdater
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

class TaskRepository(
    private val context: Context,
    private val db: AppDatabase,
    private val scheduler: ReminderScheduler
) {
    private val taskDao = db.taskDao()
    private val checklistDao = db.checklistDao()
    private val tagDao = db.tagDao()

    fun observeAll(): Flow<List<TaskWithTags>> = taskDao.observeAll()
    fun observeArchived(): Flow<List<TaskWithTags>> = taskDao.observeArchived()
    fun observeByProject(id: Long): Flow<List<TaskWithTags>> = taskDao.observeByProject(id)
    fun observeSubtasks(id: Long): Flow<List<TaskWithTags>> = taskDao.observeSubtasks(id)
    fun observeBetween(from: Long, to: Long): Flow<List<TaskWithTags>> = taskDao.observeBetween(from, to)
    fun observeForDay(day: Long): Flow<List<TaskWithTags>> = taskDao.observeForDay(day)
    fun observeOpenDue(day: Long): Flow<Int> = taskDao.observeOpenDueCount(day)
    fun observeDaily(from: Long, to: Long) = taskDao.observeDailyCounts(from, to)
    fun observeProjectStats(today: Long) = taskDao.observeProjectStats(today)
    fun search(q: String): Flow<List<TaskWithTags>> = taskDao.search(q)
    suspend fun get(id: Long): TaskWithTags? = taskDao.getById(id)
    fun observeChecklist(taskId: Long) = checklistDao.observe(taskId)
    suspend fun checklistItems(taskId: Long) = checklistDao.itemsOf(taskId)

    suspend fun save(
        task: TaskEntity,
        checklist: List<ChecklistItemEntity>? = null,
        tagIds: List<Long>? = null
    ): Long {
        val withReminder = task.copy(
            remindAt = task.remindAt ?: ReminderScheduler.reminderMillis(task.dueDate, task.dueMinutes),
            updatedAt = System.currentTimeMillis()
        )
        val id = db.withTransaction {
            val newId = if (withReminder.id == 0L) taskDao.upsert(withReminder) else {
                taskDao.upsert(withReminder)
                withReminder.id
            }
            checklist?.let { items ->
                // Replace, rather than append, checklist rows when editing an existing task.
                checklistDao.deleteForTask(newId)
                checklistDao.insertAll(items.map { it.copy(id = 0, taskId = newId) })
            }
            tagIds?.let { ids ->
                tagDao.clearLinks(newId)
                tagDao.link(ids.map { TaskTagCrossRef(newId, it) })
            }
            newId
        }
        val saved = withReminder.copy(id = id)
        if (saved.remindAt != null && saved.status == 0 && !saved.archived) {
            scheduler.schedule(saved.id, saved.title, saved.notes, saved.remindAt)
        } else {
            scheduler.cancel(saved.id)
            if (withReminder.remindAt == null) taskDao.setRemindAt(id, null)
        }
        WidgetUpdater.requestUpdate(context)
        return id
    }

    suspend fun setDone(task: TaskEntity, done: Boolean) {
        val now = System.currentTimeMillis()
        db.withTransaction {
            taskDao.update(task.copy(status = if (done) 1 else 0, completedAt = if (done) now else null))
            if (done && task.recurrence > 0) {
                val baseDate = task.dueDate ?: LocalDate.now().toEpochDay()
                val nextDate = ReminderScheduler.nextOccurrence(baseDate, task.recurrence)
                val next = task.copy(
                    id = 0,
                    status = 0,
                    completedAt = null,
                    dueDate = nextDate,
                    remindAt = ReminderScheduler.reminderMillis(nextDate, task.dueMinutes),
                    createdAt = now,
                    updatedAt = now
                )
                val newId = taskDao.upsert(next)
                // Recreate the entire nested subtask tree for a recurring occurrence.
                suspend fun copyChildren(oldParentId: Long, newParentId: Long) {
                    val children = taskDao.subtasksOf(oldParentId)
                    children.forEach { child ->
                        val childId = taskDao.upsert(child.copy(
                            id = 0,
                            parentId = newParentId,
                            status = 0,
                            completedAt = null,
                            dueDate = nextDate,
                            createdAt = now,
                            updatedAt = now
                        ))
                        copyChildren(child.id, childId)
                    }
                }
                copyChildren(task.id, newId)
                next.remindAt?.let { scheduler.schedule(newId, next.title, next.notes, it) }
            }
        }
        if (done) scheduler.cancel(task.id)
        WidgetUpdater.requestUpdate(context)
    }

    suspend fun delete(id: Long) {
        scheduler.cancel(id)
        taskDao.delete(id)
        WidgetUpdater.requestUpdate(context)
    }

    suspend fun deleteMany(ids: List<Long>) {
        ids.forEach { scheduler.cancel(it) }
        taskDao.deleteMany(ids)
        WidgetUpdater.requestUpdate(context)
    }

    suspend fun completeMany(ids: List<Long>, done: Boolean) {
        taskDao.setStatus(ids, if (done) 1 else 0, if (done) System.currentTimeMillis() else null)
        if (done) ids.forEach { scheduler.cancel(it) }
        WidgetUpdater.requestUpdate(context)
    }

    suspend fun archiveMany(ids: List<Long>, archived: Boolean) {
        taskDao.setArchived(ids, archived)
        if (archived) ids.forEach { scheduler.cancel(it) }
        WidgetUpdater.requestUpdate(context)
    }

    suspend fun moveMany(ids: List<Long>, projectId: Long?) {
        taskDao.moveToProject(ids, projectId)
        WidgetUpdater.requestUpdate(context)
    }

    suspend fun addSubtask(parent: TaskEntity, title: String) {
        taskDao.upsert(
            TaskEntity(
                title = title,
                parentId = parent.id,
                projectId = parent.projectId,
                dueDate = parent.dueDate,
                priority = parent.priority
            )
        )
        WidgetUpdater.requestUpdate(context)
    }

    suspend fun addChecklistItem(taskId: Long, text: String) {
        val items = checklistDao.itemsOf(taskId)
        checklistDao.upsert(
            ChecklistItemEntity(taskId = taskId, text = text, sortOrder = items.size)
        )
    }

    suspend fun toggleChecklist(item: ChecklistItemEntity) {
        checklistDao.update(item.copy(done = !item.done))
    }

    suspend fun removeChecklist(id: Long) = checklistDao.delete(id)

    suspend fun tags(): List<TagEntity> = tagDao.getAll()
    suspend fun tagIdsOf(taskId: Long): List<Long> = tagDao.tagIdsOf(taskId)

    suspend fun createTag(name: String, color: Long): Long {
        val existing = tagDao.getAll().firstOrNull { it.name.equals(name.trim(), true) }
        if (existing != null) return existing.id
        return tagDao.insert(TagEntity(name = name.trim(), color = color))
    }

    suspend fun upcomingReminders(): List<TaskEntity> = taskDao.tasksWithReminders()

    suspend fun rescheduleAll() = scheduler.rescheduleAll(taskDao.tasksWithReminders())

    fun hasExactAlarmPermission(): Boolean = scheduler.canScheduleExact()

    /** Used by restore/import and by the AI action executor (single funnel for writes). */
    suspend fun importTask(task: TaskEntity): Long = db.withTransaction {
        val id = taskDao.upsert(task.copy(id = 0))
        id
    }
}

class ProjectRepository(private val db: AppDatabase) {
    private val dao = db.projectDao()

    fun observe() = dao.observe(false)
    fun observeArchived() = dao.observe(true)
    fun observeAll() = dao.observe(false)
    suspend fun get(id: Long) = dao.get(id)
    suspend fun all() = dao.getAll()

    suspend fun save(project: ProjectEntity): Long = dao.upsert(project)
    suspend fun delete(id: Long) = dao.delete(id)
    suspend fun setArchived(id: Long, archived: Boolean) = dao.setArchived(id, archived)
}

class HabitRepository(
    private val db: AppDatabase,
    private val scheduler: ReminderScheduler
) {
    private val dao = db.habitDao()

    fun observe() = dao.observe(false)
    fun observeArchived() = dao.observe(true)
    fun observeLogs(from: Long, to: Long) = dao.observeLogs(from, to)
    suspend fun get(id: Long) = dao.get(id)
    suspend fun all() = dao.getAll()
    suspend fun allLogs() = dao.allLogs()
    suspend fun save(habit: HabitEntity): Long {
        val id = dao.upsert(habit)
        val saved = habit.copy(id = id)
        if (saved.reminderMinutes != null && !saved.archived) {
            scheduler.scheduleHabit(id, saved.name, saved.reminderMinutes)
        } else {
            scheduler.cancelHabit(id)
        }
        return id
    }

    suspend fun delete(id: Long) {
        scheduler.cancelHabit(id)
        dao.delete(id)
    }

    /** Re-arms every habit reminder after a reboot or app update. */
    suspend fun rescheduleReminders() {
        dao.getAll().forEach { habit ->
            val minutes = habit.reminderMinutes ?: return@forEach
            if (!habit.archived) scheduler.scheduleHabit(habit.id, habit.name, minutes)
        }
    }

    suspend fun toggle(habitId: Long, day: Long, target: Int): Boolean {
        val existing = dao.logFor(habitId, day)
        return if (existing == null) {
            dao.insertLog(HabitLogEntity(habitId = habitId, epochDay = day, count = 1))
            true
        } else if (existing.count < target) {
            dao.insertLog(existing.copy(count = existing.count + 1))
            true
        } else {
            dao.deleteLog(habitId, day)
            false
        }
    }

    suspend fun importHabit(habit: HabitEntity): Long = dao.upsert(habit.copy(id = 0))
}
