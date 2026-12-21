package ir.roozaneh.app.data.repository

import android.content.Context
import androidx.room.withTransaction
import ir.roozaneh.app.core.reminders.ReminderMath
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
    private val scheduler: ReminderScheduler,
    /** Whether monthly/yearly recurrence follows the Jalali calendar (the user's calendar setting). */
    private val jalaliCalendar: suspend () -> Boolean = { true }
) {
    private val taskDao = db.taskDao()
    private val checklistDao = db.checklistDao()
    private val tagDao = db.tagDao()
    private val statsDao = db.statsDao()

    private suspend fun log(task: TaskEntity, type: Int) {
        runCatching {
            statsDao.insertEvent(
                ir.roozaneh.app.data.local.TaskEventEntity(
                    taskId = task.id, type = type, projectId = task.projectId, dueDate = task.dueDate
                )
            )
        }
    }

    fun observeAll(): Flow<List<TaskWithTags>> = taskDao.observeAll()
    fun observeArchived(): Flow<List<TaskWithTags>> = taskDao.observeArchived()
    fun observeByProject(id: Long): Flow<List<TaskWithTags>> = taskDao.observeByProject(id)
    fun observeSubtasks(id: Long): Flow<List<TaskWithTags>> = taskDao.observeSubtasks(id)
    fun observeBetween(from: Long, to: Long): Flow<List<TaskWithTags>> = taskDao.observeBetween(from, to)
    fun observeForDay(day: Long): Flow<List<TaskWithTags>> = taskDao.observeForDay(day)
    fun observeOpenDue(day: Long): Flow<Int> = taskDao.observeOpenDueCount(day)
    fun observeDaily(from: Long, to: Long) = taskDao.observeDailyCounts(from, to)
    fun observeProjectStats(today: Long) = taskDao.observeProjectStats(today)
    /** Full-text search with prefix matching; falls back to LIKE for very short or symbol-only queries. */
    fun search(q: String): Flow<List<TaskWithTags>> {
        val fts = ir.roozaneh.app.core.parse.SearchQuery.toFts(q)
        return if (fts == null) taskDao.searchLike(q.trim()) else taskDao.searchFts(fts)
    }

    suspend fun setStage(id: Long, stage: Int) {
        taskDao.setStage(id, stage)
        WidgetUpdater.requestUpdate(context)
    }

    /** Persists a manual order (index = position) for the given ids. */
    suspend fun reorder(ids: List<Long>) {
        db.withTransaction { ids.forEachIndexed { i, id -> taskDao.setSortOrder(id, i) } }
    }
    suspend fun get(id: Long): TaskWithTags? = taskDao.getById(id)
    fun observeChecklist(taskId: Long) = checklistDao.observe(taskId)
    suspend fun checklistItems(taskId: Long) = checklistDao.itemsOf(taskId)

    /**
     * Inserts or updates a task. The pending alarm (`remindAt`) is always derived from
     * the reminder configuration so a disabled reminder stays disabled and an edited
     * due time moves the alarm. Checklist drafts are only inserted for new tasks (the
     * editor edits existing checklist rows directly, re-inserting them duplicated them).
     */
    suspend fun save(
        task: TaskEntity,
        checklist: List<ChecklistItemEntity>? = null,
        tagIds: List<Long>? = null
    ): Long {
        val now = System.currentTimeMillis()
        val isNew = task.id == 0L
        val before = if (isNew) null else taskDao.getPlain(task.id)
        // Editing without touching the schedule (e.g. only the title) must not throw away a
        // pending alarm that differs from the configured one: a snoozed reminder, or one
        // that already fired / was missed (remindAt null or in the past).
        val scheduleUnchanged = before != null && before.status == 0 && !before.archived &&
            before.dueDate == task.dueDate &&
            before.dueMinutes == task.dueMinutes &&
            before.reminderOffset == task.reminderOffset
        val prepared = task.copy(
            remindAt = when {
                task.status != 0 || task.archived -> null
                scheduleUnchanged -> before!!.remindAt
                else -> ReminderMath.upcoming(task.dueDate, task.dueMinutes, task.reminderOffset, now)
            },
            updatedAt = now
        )
        val id = db.withTransaction {
            val newId = if (isNew) taskDao.upsert(prepared) else {
                taskDao.upsert(prepared)
                prepared.id
            }
            if (isNew) {
                checklist?.let { items ->
                    checklistDao.insertAll(items.mapIndexed { i, it -> it.copy(id = 0, taskId = newId, sortOrder = i) })
                }
            }
            tagIds?.let { ids ->
                tagDao.clearLinks(newId)
                if (ids.isNotEmpty()) tagDao.link(ids.distinct().map { TaskTagCrossRef(newId, it) })
            }
            newId
        }
        arm(prepared.copy(id = id))
        if (isNew) log(prepared.copy(id = id), ir.roozaneh.app.data.local.TaskEventType.CREATED)
        else if (before != null && before.dueDate != prepared.dueDate) {
            log(prepared, ir.roozaneh.app.data.local.TaskEventType.RESCHEDULED)
        }
        WidgetUpdater.requestUpdate(context)
        return id
    }

    private fun arm(task: TaskEntity) {
        val at = task.remindAt
        if (at != null && task.status == 0 && !task.archived) {
            scheduler.schedule(task.id, task.title, task.notes, at)
        } else {
            scheduler.cancel(task.id)
        }
    }

    /** Recomputes the pending alarm from the reminder configuration (used after un-complete / restore). */
    private suspend fun rearmFromConfig(task: TaskEntity) {
        val at = if (task.status == 0 && !task.archived) {
            ReminderMath.upcoming(task.dueDate, task.dueMinutes, task.reminderOffset, System.currentTimeMillis())
        } else null
        taskDao.setRemindAt(task.id, at)
        arm(task.copy(remindAt = at))
    }

    /** UI entry point: completing posts an Undo snackbar (which also removes a spawned next occurrence). */
    suspend fun setDone(task: TaskEntity, done: Boolean) {
        val next = setDoneById(task.id, done)
        if (done) {
            ir.roozaneh.app.core.UndoBus.post(
                ir.roozaneh.app.core.UndoEvent("«${task.title}» انجام شد", "“${task.title}” completed") {
                    setDoneById(task.id, false)
                    next?.let { deleteMany(listOf(it), undoable = false) }
                }
            )
        } else {
            ir.roozaneh.app.core.UndoBus.post(
                ir.roozaneh.app.core.UndoEvent("«${task.title}» دوباره باز شد", "“${task.title}” reopened") {
                    setDoneById(task.id, true)
                }
            )
        }
    }

    /** Completes / re-opens a task using its *current* row (never a stale UI copy). */
    suspend fun setDoneById(taskId: Long, done: Boolean): Long? {
        val now = System.currentTimeMillis()
        val task = taskDao.getPlain(taskId) ?: return null
        if ((task.status == 1) == done) return null
        var next: TaskEntity? = null
        db.withTransaction {
            taskDao.update(
                task.copy(
                    status = if (done) 1 else 0,
                    completedAt = if (done) now else null,
                    remindAt = if (done) null else task.remindAt,
                    updatedAt = now
                )
            )
            if (done && task.recurrence > 0) {
                val baseDate = task.dueDate ?: LocalDate.now().toEpochDay()
                val jalali = runCatching { jalaliCalendar() }.getOrDefault(true)
                var nextDate = ReminderScheduler.nextOccurrence(baseDate, task.recurrence, jalali)
                // Never create the next occurrence in the past (e.g. completing an old daily task).
                val today = LocalDate.now().toEpochDay()
                while (nextDate < today) nextDate = ReminderScheduler.nextOccurrence(nextDate, task.recurrence, jalali)
                val candidate = task.copy(
                    id = 0,
                    status = 0,
                    completedAt = null,
                    dueDate = nextDate,
                    remindAt = ReminderMath.upcoming(nextDate, task.dueMinutes, task.reminderOffset, now),
                    createdAt = now,
                    updatedAt = now
                )
                val newId = taskDao.upsert(candidate)
                next = candidate.copy(id = newId)
                tagDao.tagIdsOf(task.id).takeIf { it.isNotEmpty() }?.let { ids ->
                    tagDao.link(ids.map { TaskTagCrossRef(newId, it) })
                }
                checklistDao.itemsOf(task.id).takeIf { it.isNotEmpty() }?.let { items ->
                    checklistDao.insertAll(items.map { it.copy(id = 0, taskId = newId, done = false) })
                }
                taskDao.subtasksOf(task.id).forEach { child ->
                    taskDao.upsert(
                        child.copy(
                            id = 0, parentId = newId, status = 0, completedAt = null,
                            dueDate = nextDate, remindAt = null, createdAt = now, updatedAt = now
                        )
                    )
                }
            }
        }
        if (done) scheduler.cancel(task.id) else rearmFromConfig(task.copy(status = 0, completedAt = null))
        log(task, if (done) ir.roozaneh.app.data.local.TaskEventType.COMPLETED else ir.roozaneh.app.data.local.TaskEventType.REOPENED)
        next?.let {
            arm(it)
            log(it, ir.roozaneh.app.data.local.TaskEventType.CREATED)
        }
        WidgetUpdater.requestUpdate(context)
        return next?.id
    }

    /** Snoozes a reminder to [atMillis] without changing the task's configuration. */
    /** Postpones a task's due date by +1 day (from dueDate or today), with Undo. */
    suspend fun postponeOneDay(task: TaskEntity) {
        val current = taskDao.getPlain(task.id) ?: return
        val prevDue = current.dueDate
        val prevRemind = current.remindAt
        val baseDay = prevDue ?: java.time.LocalDate.now().toEpochDay()
        val newDay = baseDay + 1L
        val newRemind = if (current.status == 0 && !current.archived) {
            ReminderMath.upcoming(newDay, current.dueMinutes, current.reminderOffset, System.currentTimeMillis())
        } else null
        val updated = current.copy(dueDate = newDay, remindAt = newRemind)
        taskDao.update(updated)
        arm(updated)
        log(updated, ir.roozaneh.app.data.local.TaskEventType.RESCHEDULED)
        WidgetUpdater.requestUpdate(context)
        ir.roozaneh.app.core.UndoBus.post(
            ir.roozaneh.app.core.UndoEvent(
                "«${current.title}» به فردا موکول شد",
                "“${current.title}” postponed +1 day"
            ) {
                val latest = taskDao.getPlain(current.id) ?: return@UndoEvent
                val reverted = latest.copy(dueDate = prevDue, remindAt = prevRemind)
                taskDao.update(reverted)
                arm(reverted)
                WidgetUpdater.requestUpdate(context)
            }
        )
    }

    suspend fun snooze(taskId: Long, atMillis: Long) {
        val task = taskDao.getPlain(taskId) ?: return
        if (task.status != 0 || task.archived) return
        taskDao.setRemindAt(taskId, atMillis)
        scheduler.schedule(taskId, task.title, task.notes, atMillis)
    }

    suspend fun delete(id: Long) = deleteMany(listOf(id))

    /** Deletes tasks and all their descendants, cancelling every descendant alarm too. */
    suspend fun deleteMany(ids: List<Long>, undoable: Boolean = true) {
        val all = ids.flatMap { taskDao.treeIds(it) }.distinct()
        if (undoable && all.isNotEmpty()) {
            val snapshot = snapshot(all)
            val n = ids.size
            ir.roozaneh.app.core.UndoBus.post(
                ir.roozaneh.app.core.UndoEvent(
                    if (n == 1) "کار حذف شد" else "${ir.roozaneh.app.core.PersianText.number(n, true)} کار حذف شد",
                    if (n == 1) "Task deleted" else "$n tasks deleted"
                ) { restore(snapshot) }
            )
        }
        all.forEach { scheduler.cancel(it) }
        taskDao.getPlainMany(ids).forEach { log(it, ir.roozaneh.app.data.local.TaskEventType.DELETED) }
        taskDao.deleteMany(ids)
        WidgetUpdater.requestUpdate(context)
    }

    suspend fun completeMany(ids: List<Long>, done: Boolean) {
        val spawned = ids.mapNotNull { id -> setDoneById(id, done)?.let { id to it } }
        if (done && ids.isNotEmpty()) {
            ir.roozaneh.app.core.UndoBus.post(
                ir.roozaneh.app.core.UndoEvent(
                    "${ir.roozaneh.app.core.PersianText.number(ids.size, true)} کار انجام شد",
                    "${ids.size} tasks completed"
                ) {
                    ids.forEach { setDoneById(it, false) }
                    deleteMany(spawned.map { it.second }, undoable = false)
                }
            )
        }
    }

    /** Everything needed to bring deleted tasks back exactly (ids, tree, checklists, tags). */
    class Snapshot(
        val tasks: List<TaskEntity>,
        val checklist: List<ChecklistItemEntity>,
        val links: List<TaskTagCrossRef>
    )

    suspend fun snapshot(treeIds: List<Long>): Snapshot {
        val tasks = taskDao.getPlainMany(treeIds).sortedBy { treeIds.indexOf(it.id) }
        return Snapshot(
            tasks,
            treeIds.flatMap { checklistDao.itemsOf(it) },
            treeIds.flatMap { tagDao.linksOf(it) }
        )
    }

    suspend fun restore(snapshot: Snapshot) {
        db.withTransaction {
            // parents first so parentId foreign keys are satisfied
            val pending = snapshot.tasks.toMutableList()
            val inserted = HashSet<Long>()
            while (pending.isNotEmpty()) {
                val ready = pending.filter { it.parentId == null || it.parentId in inserted || pending.none { p -> p.id == it.parentId } }
                if (ready.isEmpty()) break
                ready.forEach { taskDao.upsert(it); inserted += it.id }
                pending.removeAll(ready)
            }
            if (snapshot.checklist.isNotEmpty()) checklistDao.insertAll(snapshot.checklist)
            if (snapshot.links.isNotEmpty()) tagDao.link(snapshot.links)
        }
        snapshot.tasks.forEach { rearmFromConfig(it) }
        WidgetUpdater.requestUpdate(context)
    }

    suspend fun archiveMany(ids: List<Long>, archived: Boolean) {
        taskDao.setArchived(ids, archived)
        if (archived) {
            ids.flatMap { taskDao.treeIds(it) }.distinct().forEach { scheduler.cancel(it) }
        } else {
            taskDao.getPlainMany(ids).forEach { rearmFromConfig(it) }
        }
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

    suspend fun rescheduleAll() = rearmAll(recompute = false)

    /**
     * Re-arms every pending alarm (app start, boot, update, permission change).
     * Missed alarms from the last few hours fire right away instead of being lost.
     * With [recompute] (clock / time-zone change) fire times are rebuilt from the
     * due date + time in the current zone.
     */
    suspend fun rearmAll(recompute: Boolean) {
        val now = System.currentTimeMillis()
        if (recompute) {
            taskDao.tasksWithReminderConfig().forEach { task ->
                val at = ReminderMath.upcoming(task.dueDate, task.dueMinutes, task.reminderOffset, now)
                taskDao.setRemindAt(task.id, at)
                arm(task.copy(remindAt = at))
            }
        }
        taskDao.tasksWithReminders().forEach { task ->
            val at = task.remindAt ?: return@forEach
            when (ReminderMath.decide(at, now)) {
                ReminderMath.Decision.SCHEDULE, ReminderMath.Decision.FIRE_NOW ->
                    scheduler.schedule(task.id, task.title, task.notes, at)
                ReminderMath.Decision.DROP -> taskDao.setRemindAt(task.id, null)
            }
        }
    }

    fun hasExactAlarmPermission(): Boolean = scheduler.canScheduleExact()

    /** Used by restore/import and by the AI action executor (single funnel for writes). */
    suspend fun importTask(task: TaskEntity): Long = db.withTransaction {
        val id = taskDao.upsert(task.copy(id = 0))
        id
    }

    suspend fun logFocus(taskId: Long?, startedAt: Long, seconds: Int, completed: Boolean) {
        statsDao.insertFocus(
            ir.roozaneh.app.data.local.FocusSessionEntity(
                taskId = taskId, startedAt = startedAt, durationSeconds = seconds, completed = completed
            )
        )
    }
}

class ProjectRepository(private val db: AppDatabase) {
    private val dao = db.projectDao()

    fun observe() = dao.observe(false)
    fun observeArchived() = dao.observe(true)
    fun observeAll() = dao.observe(false)
    suspend fun get(id: Long) = dao.get(id)
    suspend fun all() = dao.getAll()

    suspend fun save(project: ProjectEntity): Long =
        if (project.id == 0L) dao.upsert(project) else project.id.also { dao.upsert(project) }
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
        // @Upsert returns -1 when it updates an existing row; keep the real id.
        val id = if (habit.id == 0L) dao.upsert(habit) else habit.id.also { dao.upsert(habit) }
        val saved = habit.copy(id = id)
        if (saved.reminderMinutes != null && !saved.archived) {
            scheduler.scheduleHabit(id, saved.name, saved.reminderMinutes, saved.daysMask)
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
            if (!habit.archived) scheduler.scheduleHabit(habit.id, habit.name, minutes, habit.daysMask)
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

    /** Marks a habit as fully done for [day] (used by the reminder "Done" action). */
    suspend fun markDone(habitId: Long, day: Long) {
        val habit = dao.get(habitId) ?: return
        val existing = dao.logFor(habitId, day)
        dao.insertLog(
            (existing ?: HabitLogEntity(habitId = habitId, epochDay = day)).copy(count = habit.targetPerDay.coerceAtLeast(1))
        )
    }

    suspend fun importHabit(habit: HabitEntity): Long = dao.upsert(habit.copy(id = 0))
}
