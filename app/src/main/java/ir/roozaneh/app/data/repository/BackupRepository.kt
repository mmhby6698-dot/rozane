package ir.roozaneh.app.data.repository

import ir.roozaneh.app.core.reminders.ReminderMath

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import ir.roozaneh.app.data.local.AiLogEntity
import ir.roozaneh.app.data.local.AppDatabase
import ir.roozaneh.app.data.local.ChecklistItemEntity
import ir.roozaneh.app.data.local.FocusSessionEntity
import ir.roozaneh.app.data.local.TaskEventEntity
import ir.roozaneh.app.data.local.HabitEntity
import ir.roozaneh.app.data.local.HabitLogEntity
import ir.roozaneh.app.data.local.ProjectEntity
import ir.roozaneh.app.data.local.TagEntity
import ir.roozaneh.app.data.local.TaskEntity
import ir.roozaneh.app.data.local.TemplateEntity
import ir.roozaneh.app.widget.WidgetUpdater
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import java.security.MessageDigest

@Serializable
data class BackupTask(
    val id: Long,
    val title: String,
    val notes: String = "",
    val projectRef: Long? = null,
    val parentRef: Long? = null,
    val status: Int = 0,
    val priority: Int = 1,
    val dueDate: Long? = null,
    val dueMinutes: Int? = null,
    val remindAt: Long? = null,
    val reminderOffset: Int? = null,
    val recurrence: Int = 0,
    val archived: Boolean = false,
    val createdAt: Long = 0,
    val completedAt: Long? = null,
    val estimateMinutes: Int? = null,
    val sortOrder: Int = 0,
    val tags: List<String> = emptyList(),
    val checklist: List<BackupChecklist> = emptyList()
)

@Serializable
data class BackupChecklist(val text: String, val done: Boolean = false, val sortOrder: Int = 0)

@Serializable
data class BackupProject(
    val id: Long,
    val name: String,
    val description: String = "",
    val color: Long = 0xFF6C5CE7,
    val archived: Boolean = false,
    val icon: String = "folder",
    val sortOrder: Int = 0
)

@Serializable
data class BackupHabit(
    val id: Long,
    val name: String,
    val description: String = "",
    val color: Long = 0xFF00B894,
    val icon: String = "check",
    val daysMask: Int = 127,
    val targetPerDay: Int = 1,
    val reminderMinutes: Int? = null,
    val archived: Boolean = false,
    val createdAt: Long = 0,
    val logs: List<BackupHabitLog> = emptyList()
)

@Serializable
data class BackupHabitLog(val epochDay: Long, val count: Int = 1)

@Serializable
data class BackupTemplate(
    val title: String,
    val description: String = "",
    val category: String = "general",
    val builtIn: Boolean = false,
    val payload: String = "{}"
)

@Serializable
data class BackupTaskEvent(
    val taskRef: Long,
    val type: Int,
    val at: Long,
    val projectRef: Long? = null,
    val dueDate: Long? = null
)

@Serializable
data class BackupFocusSession(
    val taskRef: Long? = null,
    val startedAt: Long,
    val durationSeconds: Int,
    val completed: Boolean = true
)

@Serializable
data class BackupFile(
    val schema: Int = 3,
    val app: String = "roozaneh",
    val createdAt: Long = System.currentTimeMillis(),
    val projects: List<BackupProject> = emptyList(),
    val tasks: List<BackupTask> = emptyList(),
    val habits: List<BackupHabit> = emptyList(),
    val templates: List<BackupTemplate> = emptyList(),
    val taskEvents: List<BackupTaskEvent> = emptyList(),
    val focusSessions: List<BackupFocusSession> = emptyList(),
    val checksum: String = ""
)

data class ImportSummary(
    val projects: Int,
    val tasks: Int,
    val habits: Int,
    val templates: Int,
    val alreadyImported: Boolean = false
)

/** Orders tasks so every parent is inserted before its children, at any depth. */
internal fun orderParentsFirst(tasks: List<BackupTask>): List<BackupTask> {
    val byId = tasks.associateBy { it.id }
    val children = tasks.groupBy { it.parentRef }
    val result = ArrayList<BackupTask>(tasks.size)
    val visited = HashSet<Long>()
    fun visit(task: BackupTask) {
        if (!visited.add(task.id)) return
        result += task
        children[task.id].orEmpty().forEach { visit(it) }
    }
    // Roots = no parent, or a parent that is not in the file (becomes top-level).
    tasks.filter { it.parentRef == null || it.parentRef !in byId }.forEach { visit(it) }
    // Anything left is part of a cycle in a corrupted file; keep it as top-level.
    tasks.filter { it.id !in visited }.forEach { visit(it.copy(parentRef = null)) }
    return result
}

class BackupRepository(
    private val context: Context,
    private val db: AppDatabase
) {
    private val json = Json { prettyPrint = true; ignoreUnknownKeys = true; encodeDefaults = true }

    suspend fun export(): String {
        val projects = db.projectDao().getAll()
        val tasks = db.taskDao().getAll()
        val habits = db.habitDao().getAll()
        val logs = db.habitDao().allLogs().groupBy { it.habitId }
        val templates = db.templateDao().getAll()
        val checklist = db.checklistDao().all().groupBy { it.taskId }
        val tags = db.tagDao().getAll().associateBy { it.id }
        val events = db.statsDao().allEvents()
        val focusSessions = db.statsDao().allFocus()
        val backup = BackupFile(
            projects = projects.map {
                BackupProject(it.id, it.name, it.description, it.color, it.archived, it.icon, it.sortOrder)
            },
            tasks = tasks.map { t ->
                BackupTask(
                    id = t.id,
                    title = t.title,
                    notes = t.notes,
                    projectRef = t.projectId,
                    parentRef = t.parentId,
                    status = t.status,
                    priority = t.priority,
                    dueDate = t.dueDate,
                    dueMinutes = t.dueMinutes,
                    remindAt = t.remindAt,
                    reminderOffset = t.reminderOffset,
                    recurrence = t.recurrence,
                    archived = t.archived,
                    createdAt = t.createdAt,
                    completedAt = t.completedAt,
                    estimateMinutes = t.estimateMinutes,
                    sortOrder = t.sortOrder,
                    tags = db.tagDao().tagIdsOf(t.id).mapNotNull { tags[it]?.name },
                    checklist = checklist[t.id].orEmpty()
                        .sortedBy { it.sortOrder }
                        .map { BackupChecklist(it.text, it.done, it.sortOrder) }
                )
            },
            habits = habits.map { h ->
                BackupHabit(
                    id = h.id, name = h.name, description = h.description, color = h.color, icon = h.icon,
                    daysMask = h.daysMask, targetPerDay = h.targetPerDay,
                    reminderMinutes = h.reminderMinutes, archived = h.archived, createdAt = h.createdAt,
                    logs = logs[h.id].orEmpty().map { BackupHabitLog(it.epochDay, it.count) }
                )
            },
            templates = templates.filter { !it.builtIn }.map {
                BackupTemplate(it.title, it.description, it.category, it.builtIn, it.payload)
            },
            taskEvents = events.map {
                BackupTaskEvent(it.taskId, it.type, it.at, it.projectId, it.dueDate)
            },
            focusSessions = focusSessions.map {
                BackupFocusSession(it.taskId, it.startedAt, it.durationSeconds, it.completed)
            }
        )
        val withoutChecksum = json.encodeToString(BackupFile.serializer(), backup.copy(checksum = ""))
        val checksum = sha256(withoutChecksum)
        return json.encodeToString(BackupFile.serializer(), backup.copy(checksum = checksum))
    }

    /**
     * Restores a backup on top of the current data. The same file is never imported
     * twice (fingerprint), subtasks of any depth keep their parent, and reminders are
     * re-armed by the caller afterwards.
     */
    suspend fun import(text: String, force: Boolean = false): ImportSummary {
        val parsed = json.decodeFromString(BackupFile.serializer(), text)
        if (parsed.app != "roozaneh") throw IllegalArgumentException("This file is not a Roozaneh backup")
        val expected = parsed.checksum
        if (expected.isNotEmpty()) {
            val encoded = json.encodeToString(BackupFile.serializer(), parsed.copy(checksum = ""))
            val matchesCurrent = sha256(encoded) == expected
            val matchesRawLegacy = if (!matchesCurrent) {
                runCatching {
                    val obj = json.parseToJsonElement(text) as? JsonObject
                    if (obj != null) {
                        val stripped = JsonObject(obj.toMutableMap().apply { put("checksum", JsonPrimitive("")) })
                        sha256(json.encodeToString(JsonObject.serializer(), stripped)) == expected
                    } else false
                }.getOrDefault(false)
            } else false
            require(matchesCurrent || matchesRawLegacy) { "Backup checksum mismatch – the file looks corrupted" }
        }
        val fingerprint = sha256(json.encodeToString(BackupFile.serializer(), parsed.copy(checksum = "")))
        if (!force && db.backupImportDao().exists(fingerprint) > 0) {
            return ImportSummary(0, 0, 0, 0, alreadyImported = true)
        }
        var projectCount = 0
        var taskCount = 0
        var habitCount = 0
        var templateCount = 0
        val now = System.currentTimeMillis()

        db.withTransaction {
            val projectMap = mutableMapOf<Long, Long>()
            parsed.projects.forEach { p ->
                val newId = db.projectDao().upsert(
                    ProjectEntity(
                        name = p.name,
                        description = p.description,
                        color = p.color,
                        icon = p.icon,
                        sortOrder = p.sortOrder,
                        archived = p.archived
                    )
                )
                projectMap[p.id] = newId
                projectCount++
            }

            val existingTags = db.tagDao().getAll().associateBy { it.name.lowercase() }.toMutableMap()
            val taskMap = mutableMapOf<Long, Long>()
            orderParentsFirst(parsed.tasks).forEach { t ->
                // Legacy (schema 1) backups only had remindAt: keep those reminders at due time.
                val offset = t.reminderOffset ?: if (t.remindAt != null && t.dueDate != null) 0 else null
                val minutes = t.dueMinutes ?: if (offset != null) 9 * 60 else null
                val newId = db.taskDao().upsert(
                    TaskEntity(
                        title = t.title,
                        notes = t.notes,
                        projectId = t.projectRef?.let { projectMap[it] },
                        parentId = t.parentRef?.let { taskMap[it] },
                        status = t.status,
                        priority = t.priority,
                        dueDate = t.dueDate,
                        dueMinutes = minutes,
                        reminderOffset = offset,
                        remindAt = if (t.status == 0 && !t.archived) {
                            ReminderMath.upcoming(t.dueDate, minutes, offset, now)
                        } else null,
                        recurrence = t.recurrence,
                        archived = t.archived,
                        createdAt = if (t.createdAt > 0) t.createdAt else now,
                        completedAt = t.completedAt ?: if (t.status == 1) (t.createdAt.takeIf { it > 0 } ?: now) else null,
                        estimateMinutes = t.estimateMinutes,
                        sortOrder = t.sortOrder
                    )
                )
                taskMap[t.id] = newId
                if (t.checklist.isNotEmpty()) {
                    db.checklistDao().insertAll(
                        t.checklist.mapIndexed { i, c ->
                            ChecklistItemEntity(taskId = newId, text = c.text, done = c.done, sortOrder = if (c.sortOrder != 0) c.sortOrder else i)
                        }
                    )
                }
                t.tags.forEach { name ->
                    val tag = existingTags[name.lowercase()] ?: run {
                        val created = TagEntity(name = name)
                        val id = db.tagDao().insert(created)
                        val entity = created.copy(id = id)
                        existingTags[name.lowercase()] = entity
                        entity
                    }
                    db.tagDao().link(listOf(ir.roozaneh.app.data.local.TaskTagCrossRef(newId, tag.id)))
                }
                taskCount++
            }

            parsed.habits.forEach { h ->
                val newId = db.habitDao().upsert(
                    HabitEntity(
                        name = h.name,
                        description = h.description,
                        color = h.color,
                        icon = h.icon,
                        daysMask = h.daysMask,
                        targetPerDay = h.targetPerDay,
                        reminderMinutes = h.reminderMinutes,
                        archived = h.archived,
                        createdAt = if (h.createdAt > 0) h.createdAt else now
                    )
                )
                db.habitDao().insertLogs(
                    h.logs.map { HabitLogEntity(habitId = newId, epochDay = it.epochDay, count = it.count) }
                )
                habitCount++
            }

            parsed.templates.filter { !it.builtIn }.forEach { t ->
                db.templateDao().upsert(
                    TemplateEntity(
                        title = t.title,
                        description = t.description,
                        category = t.category,
                        builtIn = false,
                        payload = t.payload
                    )
                )
                templateCount++
            }
            parsed.taskEvents.forEach { ev ->
                val mappedTaskId = taskMap[ev.taskRef] ?: ev.taskRef
                db.statsDao().insertEvent(
                    TaskEventEntity(
                        taskId = mappedTaskId,
                        type = ev.type,
                        at = ev.at,
                        projectId = ev.projectRef?.let { projectMap[it] },
                        dueDate = ev.dueDate
                    )
                )
            }

            parsed.focusSessions.forEach { fs ->
                db.statsDao().insertFocus(
                    FocusSessionEntity(
                        taskId = fs.taskRef?.let { taskMap[it] },
                        startedAt = fs.startedAt,
                        durationSeconds = fs.durationSeconds,
                        completed = fs.completed
                    )
                )
            }

            db.backupImportDao().record(ir.roozaneh.app.data.local.BackupImportEntity(fingerprint))
        }
        WidgetUpdater.requestUpdate(context)
        return ImportSummary(projectCount, taskCount, habitCount, templateCount)
    }

    fun write(uri: Uri, content: String) {
        context.contentResolver.openOutputStream(uri)?.use { out ->
            out.write(content.toByteArray(Charsets.UTF_8))
        } ?: throw IllegalStateException("Cannot write to the selected file")
    }

    fun read(uri: Uri): String =
        context.contentResolver.openInputStream(uri)?.use { it.readBytes().toString(Charsets.UTF_8) }
            ?: throw IllegalStateException("Cannot read the selected file")

    private fun sha256(value: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(value.toByteArray())
        return digest.joinToString("") { "%02x".format(it) }
    }
}
