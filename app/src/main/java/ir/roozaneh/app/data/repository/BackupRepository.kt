package ir.roozaneh.app.data.repository

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import ir.roozaneh.app.data.local.AiLogEntity
import ir.roozaneh.app.data.local.AppDatabase
import ir.roozaneh.app.data.local.ChecklistItemEntity
import ir.roozaneh.app.data.local.HabitEntity
import ir.roozaneh.app.data.local.HabitLogEntity
import ir.roozaneh.app.data.local.ProjectEntity
import ir.roozaneh.app.data.local.TagEntity
import ir.roozaneh.app.data.local.TaskEntity
import ir.roozaneh.app.data.local.TemplateEntity
import ir.roozaneh.app.widget.WidgetUpdater
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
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
    val daysMask: Int = 127,
    val targetPerDay: Int = 1,
    val reminderMinutes: Int? = null,
    val archived: Boolean = false,
    val icon: String = "check",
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
data class BackupFile(
    val schema: Int = 1,
    val app: String = "roozaneh",
    val createdAt: Long = System.currentTimeMillis(),
    val projects: List<BackupProject> = emptyList(),
    val tasks: List<BackupTask> = emptyList(),
    val habits: List<BackupHabit> = emptyList(),
    val templates: List<BackupTemplate> = emptyList(),
    val checksum: String = ""
)

data class ImportSummary(
    val projects: Int,
    val tasks: Int,
    val habits: Int,
    val templates: Int
)

class BackupRepository(
    private val context: Context,
    private val db: AppDatabase
) {
    private val json = Json { prettyPrint = true; ignoreUnknownKeys = true; encodeDefaults = true }

    suspend fun export(): String {
        val projects = db.projectDao().getAll()
        val tasks = db.taskDao().getAll()
        val habits = db.habitDao().getAll()
        val logs = db.habitDao().allLogs()
        val templates = db.templateDao().getAll()
        val checklist = mutableMapOf<Long, List<BackupChecklist>>()
        val tagsByTask = mutableMapOf<Long, List<String>>()
        val tags = db.tagDao().getAll()
        tasks.forEach { task ->
            checklist[task.id] = db.checklistDao().itemsOf(task.id)
                .map { BackupChecklist(it.text, it.done, it.sortOrder) }
            val ids = db.tagDao().tagIdsOf(task.id).toSet()
            tagsByTask[task.id] = tags.filter { it.id in ids }.map { it.name }
        }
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
                    recurrence = t.recurrence,
                    archived = t.archived,
                    createdAt = t.createdAt,
                    completedAt = t.completedAt,
                    estimateMinutes = t.estimateMinutes,
                    sortOrder = t.sortOrder,
                    tags = tagsByTask[t.id].orEmpty(),
                    checklist = checklist[t.id].orEmpty()
                )
            },
            habits = habits.map { h ->
                BackupHabit(
                    id = h.id, name = h.name, description = h.description, color = h.color,
                    daysMask = h.daysMask, targetPerDay = h.targetPerDay,
                    reminderMinutes = h.reminderMinutes, archived = h.archived, icon = h.icon,
                    logs = logs.filter { it.habitId == h.id }.map { BackupHabitLog(it.epochDay, it.count) }
                )
            },
            templates = templates.filter { !it.builtIn }.map {
                BackupTemplate(it.title, it.description, it.category, it.builtIn, it.payload)
            }
        )
        val withoutChecksum = json.encodeToString(BackupFile.serializer(), backup.copy(checksum = ""))
        val checksum = sha256(withoutChecksum)
        return json.encodeToString(BackupFile.serializer(), backup.copy(checksum = checksum))
    }

    suspend fun import(text: String): ImportSummary {
        val parsed = json.decodeFromString(BackupFile.serializer(), text)
        if (parsed.app != "roozaneh") throw IllegalArgumentException("This file is not a Roozaneh backup")
        val expected = parsed.checksum
        if (expected.isNotEmpty()) {
            val encoded = json.encodeToString(BackupFile.serializer(), parsed.copy(checksum = ""))
            require(sha256(encoded) == expected) { "Backup checksum mismatch – the file looks corrupted" }
        }
        val fingerprint = sha256(json.encodeToString(BackupFile.serializer(), parsed.copy(checksum = "")))
        var projectCount = 0
        var taskCount = 0
        var habitCount = 0
        var templateCount = 0

        db.withTransaction {
            val recorded = db.backupImportDao().record(ir.roozaneh.app.data.local.BackupImportEntity(fingerprint))
            require(recorded != -1L) { "This backup has already been imported. Duplicate restoration was prevented." }
            val projectMap = mutableMapOf<Long, Long>()
            parsed.projects.forEach { p ->
                val newId = db.projectDao().upsert(
                    ProjectEntity(
                        name = p.name,
                        description = p.description,
                        color = p.color,
                        archived = p.archived,
                        icon = p.icon,
                        sortOrder = p.sortOrder
                    )
                )
                projectMap[p.id] = newId
                projectCount++
            }

            val existingTags = db.tagDao().getAll().associateBy { it.name.lowercase() }.toMutableMap()
            val taskMap = mutableMapOf<Long, Long>()
            // Topological ordering preserves arbitrary-depth task trees and rejects broken references.
            val ordered = orderTasksByParent(parsed.tasks)
            ordered.forEach { t ->
                val newId = db.taskDao().upsert(
                    TaskEntity(
                        title = t.title,
                        notes = t.notes,
                        projectId = t.projectRef?.let { projectMap[it] },
                        parentId = t.parentRef?.let { taskMap[it] },
                        status = t.status,
                        priority = t.priority,
                        dueDate = t.dueDate,
                        dueMinutes = t.dueMinutes,
                        remindAt = t.remindAt,
                        recurrence = t.recurrence,
                        archived = t.archived,
                        createdAt = if (t.createdAt > 0) t.createdAt else System.currentTimeMillis(),
                        completedAt = t.completedAt,
                        estimateMinutes = t.estimateMinutes,
                        sortOrder = t.sortOrder
                    )
                )
                taskMap[t.id] = newId
                t.checklist.forEach { c ->
                    db.checklistDao().upsert(
                        ChecklistItemEntity(taskId = newId, text = c.text, done = c.done, sortOrder = c.sortOrder)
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
                        daysMask = h.daysMask,
                        targetPerDay = h.targetPerDay,
                        reminderMinutes = h.reminderMinutes,
                        archived = h.archived,
                        icon = h.icon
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

    private fun orderTasksByParent(tasks: List<BackupTask>): List<BackupTask> {
        require(tasks.map { it.id }.toSet().size == tasks.size) { "Backup contains duplicate task IDs" }
        val byId = tasks.associateBy { it.id }
        tasks.forEach { task ->
            task.parentRef?.let { parent ->
                require(parent != task.id && byId.containsKey(parent)) {
                    "Backup contains a missing or invalid parent reference for task ${task.id}"
                }
            }
        }
        val remaining = tasks.associateBy { it.id }.toMutableMap()
        val ordered = mutableListOf<BackupTask>()
        val added = mutableSetOf<Long>()
        while (remaining.isNotEmpty()) {
            val ready = remaining.values.filter { it.parentRef == null || it.parentRef in added }
            require(ready.isNotEmpty()) { "Backup contains a cyclic task hierarchy" }
            ready.forEach { task ->
                ordered += task
                added += task.id
                remaining.remove(task.id)
            }
        }
        return ordered
    }

    private fun sha256(value: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(value.toByteArray())
        return digest.joinToString("") { "%02x".format(it) }
    }
}
