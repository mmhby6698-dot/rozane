package ir.roozaneh.app.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Junction
import androidx.room.PrimaryKey
import androidx.room.Relation

/* ----------------------------------------------------------------------------
 * Projects
 * -------------------------------------------------------------------------- */

@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val description: String = "",
    val color: Long = 0xFF6C5CE7,
    val icon: String = "folder",
    val archived: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val sortOrder: Int = 0
)

/* ----------------------------------------------------------------------------
 * Tasks (unlimited nesting through parentId) + checklist + tags
 * -------------------------------------------------------------------------- */

@Entity(
    tableName = "tasks",
    foreignKeys = [
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.SET_NULL
        ),
        ForeignKey(
            entity = TaskEntity::class,
            parentColumns = ["id"],
            childColumns = ["parentId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index("projectId"), Index("parentId"), Index("dueDate"), Index("status"), Index("remindAt"),
        Index("completedAt")
    ]
)
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val notes: String = "",
    val projectId: Long? = null,
    val parentId: Long? = null,
    /** 0 = open, 1 = done */
    val status: Int = 0,
    /** 0 none, 1 low, 2 medium, 3 urgent */
    val priority: Int = 1,
    /** epoch day, null = no due date */
    val dueDate: Long? = null,
    /** minutes of day 0..1439 */
    val dueMinutes: Int? = null,
    /**
     * Pending alarm time (epoch millis). Cleared after the alarm fired; a past value
     * means the alarm was missed. Derived from [reminderOffset] + due date/time, or
     * set directly by snooze.
     */
    val remindAt: Long? = null,
    /** 0 none, 1 daily, 2 weekly, 3 monthly, 4 yearly */
    val recurrence: Int = 0,
    val estimateMinutes: Int? = null,
    val completedAt: Long? = null,
    val archived: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val sortOrder: Int = 0,
    /** Reminder configuration: minutes before the due time (0 = at due time), null = none. */
    val reminderOffset: Int? = null,
    /** Kanban stage for open tasks: 0 = to do, 1 = doing. Done is status = 1. */
    @androidx.room.ColumnInfo(defaultValue = "0") val stage: Int = 0
)

/** Full-text index over task titles and notes (kept in sync by Room triggers). */
@androidx.room.Fts4(contentEntity = TaskEntity::class)
@Entity(tableName = "tasks_fts")
data class TaskFts(val title: String, val notes: String)

@Entity(
    tableName = "checklist_items",
    foreignKeys = [
        ForeignKey(
            entity = TaskEntity::class,
            parentColumns = ["id"],
            childColumns = ["taskId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("taskId")]
)
data class ChecklistItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val taskId: Long,
    val text: String,
    val done: Boolean = false,
    val sortOrder: Int = 0
)

@Entity(tableName = "tags", indices = [Index(value = ["name"], unique = true)])
data class TagEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val color: Long = 0xFF00B894
)

@Entity(
    tableName = "task_tags",
    primaryKeys = ["taskId", "tagId"],
    foreignKeys = [
        ForeignKey(TaskEntity::class, ["id"], ["taskId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(TagEntity::class, ["id"], ["tagId"], onDelete = ForeignKey.CASCADE)
    ],
    indices = [Index("tagId")]
)
data class TaskTagCrossRef(
    val taskId: Long,
    val tagId: Long
)

data class TaskWithTags(
    @Embedded val task: TaskEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "id",
        associateBy = Junction(
            value = TaskTagCrossRef::class,
            parentColumn = "taskId",
            entityColumn = "tagId"
        )
    )
    val tags: List<TagEntity> = emptyList()
)

data class ChecklistRow(
    @Embedded val item: ChecklistItemEntity
)

/** Aggregated per project counters used by the projects screen. */
data class ProjectStats(
    val projectId: Long,
    val total: Int,
    val done: Int,
    val overdue: Int
)

data class DailyCount(
    val day: Long,
    val total: Int,
    val done: Int
)

/* ----------------------------------------------------------------------------
 * Habits
 * -------------------------------------------------------------------------- */

@Entity(tableName = "habits")
data class HabitEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val description: String = "",
    val color: Long = 0xFF00B894,
    val icon: String = "check",
    /** bit 0 = Saturday ... bit 6 = Friday */
    val daysMask: Int = 0b1111111,
    val targetPerDay: Int = 1,
    /** minutes of day for the habit reminder, null = no reminder */
    val reminderMinutes: Int? = null,
    val archived: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "habit_logs",
    foreignKeys = [
        ForeignKey(HabitEntity::class, ["id"], ["habitId"], onDelete = ForeignKey.CASCADE)
    ],
    indices = [Index(value = ["habitId", "epochDay"], unique = true)]
)
data class HabitLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val habitId: Long,
    val epochDay: Long,
    val count: Int = 1
)

/* ----------------------------------------------------------------------------
 * Templates
 * -------------------------------------------------------------------------- */

@Entity(tableName = "templates")
data class TemplateEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String = "",
    val category: String = "general",
    val builtIn: Boolean = false,
    val payload: String = "{}",
    val createdAt: Long = System.currentTimeMillis()
)

/* ----------------------------------------------------------------------------
 * AI providers / models / logs
 * -------------------------------------------------------------------------- */

@Entity(tableName = "ai_providers")
data class AiProviderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** OPENAI | GEMINI | ANTHROPIC | GROK | DEEPSEEK | QWEN | CUSTOM */
    val kind: String = "OPENAI",
    val name: String,
    val baseUrl: String,
    /** Alias of the API key inside the Android Keystore backed store. Never the key itself. */
    val keyAlias: String,
    /** comma separated model ids */
    val models: String = "",
    val enabled: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    val lastTestAt: Long? = null,
    val lastTestOk: Boolean? = null
)

@Entity(
    tableName = "ai_models",
    foreignKeys = [
        ForeignKey(AiProviderEntity::class, ["id"], ["providerId"], onDelete = ForeignKey.CASCADE)
    ],
    indices = [Index("providerId")]
)
data class AiModelEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val providerId: Long,
    val modelId: String,
    val label: String = "",
    /** GENERAL | PLANNING | EXTRACTION */
    val purpose: String = "GENERAL"
)

@Entity(tableName = "ai_logs")
data class AiLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val providerName: String,
    val modelId: String,
    val purpose: String,
    val promptPreview: String,
    val responsePreview: String = "",
    /** OK | ERROR | CANCELLED */
    val status: String,
    val error: String? = null,
    val latencyMs: Long = 0,
    val createdAt: Long = System.currentTimeMillis()
)

data class AiUsageRow(
    val providerName: String,
    val calls: Int,
    val failed: Int,
    val lastUsedAt: Long?
)

/** Fingerprints of imported backups so the same file is not imported twice. */
@Entity(tableName = "backup_imports")
data class BackupImportEntity(
    @PrimaryKey val fingerprint: String,
    val importedAt: Long = System.currentTimeMillis()
)

/**
 * Append-only history of task changes, used by reports (trends, burndown, on-time
 * rate). Not a foreign key: history survives task deletion.
 */
@Entity(tableName = "task_events", indices = [Index("taskId"), Index("at")])
data class TaskEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val taskId: Long,
    /** see [TaskEventType] */
    val type: Int,
    val at: Long = System.currentTimeMillis(),
    val projectId: Long? = null,
    val dueDate: Long? = null
)

object TaskEventType {
    const val CREATED = 0
    const val COMPLETED = 1
    const val REOPENED = 2
    const val RESCHEDULED = 3
    const val DELETED = 4
}

/** A Pomodoro / focus session, optionally linked to a task. */
@Entity(tableName = "focus_sessions", indices = [Index("taskId"), Index("startedAt")])
data class FocusSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val taskId: Long? = null,
    val startedAt: Long,
    val durationSeconds: Int,
    /** true = finished the full planned focus block */
    val completed: Boolean = true
)
