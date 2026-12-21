package ir.roozaneh.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {

    @Transaction
    @Query("SELECT * FROM tasks WHERE archived = 0 ORDER BY status ASC, priority DESC, dueDate IS NULL, dueDate ASC, sortOrder ASC, createdAt ASC")
    fun observeAll(): Flow<List<TaskWithTags>>

    @Transaction
    @Query("SELECT * FROM tasks WHERE archived = 1 ORDER BY updatedAt DESC")
    fun observeArchived(): Flow<List<TaskWithTags>>

    @Transaction
    @Query("SELECT * FROM tasks WHERE projectId = :projectId AND archived = 0 ORDER BY status ASC, dueDate IS NULL, dueDate ASC")
    fun observeByProject(projectId: Long): Flow<List<TaskWithTags>>

    @Transaction
    @Query("SELECT * FROM tasks WHERE parentId = :parentId ORDER BY status ASC, sortOrder ASC")
    fun observeSubtasks(parentId: Long): Flow<List<TaskWithTags>>

    @Transaction
    @Query("SELECT * FROM tasks WHERE dueDate BETWEEN :fromDay AND :toDay AND archived = 0 ORDER BY dueMinutes IS NULL, dueMinutes ASC")
    fun observeBetween(fromDay: Long, toDay: Long): Flow<List<TaskWithTags>>

    @Transaction
    @Query("SELECT * FROM tasks WHERE dueDate = :day AND parentId IS NULL AND archived = 0 ORDER BY status ASC, priority DESC, dueMinutes ASC")
    fun observeForDay(day: Long): Flow<List<TaskWithTags>>

    @Transaction
    @Query(
        "SELECT * FROM tasks WHERE title LIKE '%' || :query || '%' OR notes LIKE '%' || :query || '%' " +
            "ORDER BY archived ASC, createdAt DESC LIMIT 100"
    )
    fun searchLike(query: String): Flow<List<TaskWithTags>>

    /** Full-text search (prefix match on every word, AND); see SearchQuery.toFts. */
    @Transaction
    @Query(
        "SELECT tasks.* FROM tasks JOIN tasks_fts ON tasks.id = tasks_fts.docid " +
            "WHERE tasks_fts MATCH :match ORDER BY tasks.archived ASC, tasks.status ASC, tasks.createdAt DESC LIMIT 200"
    )
    fun searchFts(match: String): Flow<List<TaskWithTags>>

    @Query("UPDATE tasks SET stage = :stage, updatedAt = :now WHERE id = :id")
    suspend fun setStage(id: Long, stage: Int, now: Long = System.currentTimeMillis())

    @Query("UPDATE tasks SET sortOrder = :order WHERE id = :id")
    suspend fun setSortOrder(id: Long, order: Int)

    @Transaction
    @Query("SELECT * FROM tasks WHERE id = :id")
    suspend fun getById(id: Long): TaskWithTags?

    @Query("SELECT * FROM tasks WHERE id = :id")
    suspend fun getPlain(id: Long): TaskEntity?

    @Query("SELECT * FROM tasks ORDER BY createdAt DESC")
    suspend fun getAll(): List<TaskEntity>

    @Query("SELECT COUNT(*) FROM tasks WHERE status = 0 AND archived = 0 AND parentId IS NULL AND (dueDate IS NULL OR dueDate <= :day)")
    fun observeOpenDueCount(day: Long): Flow<Int>

    @Query("SELECT COUNT(*) FROM tasks WHERE status = 1 AND archived = 0 AND parentId IS NULL AND dueDate = :day")
    fun observeDoneCount(day: Long): Flow<Int>

    @Query(
        "SELECT dueDate AS day, COUNT(*) AS total, SUM(CASE WHEN status = 1 THEN 1 ELSE 0 END) AS done " +
            "FROM tasks WHERE dueDate IS NOT NULL AND dueDate BETWEEN :fromDay AND :toDay AND archived = 0 " +
            "GROUP BY dueDate ORDER BY dueDate ASC"
    )
    fun observeDailyCounts(fromDay: Long, toDay: Long): Flow<List<DailyCount>>

    @Query(
        "SELECT projectId, COUNT(*) AS total, SUM(CASE WHEN status = 1 THEN 1 ELSE 0 END) AS done, " +
            "SUM(CASE WHEN status = 0 AND dueDate IS NOT NULL AND dueDate < :today THEN 1 ELSE 0 END) AS overdue " +
            "FROM tasks WHERE projectId IS NOT NULL AND archived = 0 GROUP BY projectId"
    )
    fun observeProjectStats(today: Long): Flow<List<ProjectStats>>

    @Query("SELECT * FROM tasks WHERE parentId = :taskId")
    suspend fun subtasksOf(taskId: Long): List<TaskEntity>

    @Upsert
    suspend fun upsert(task: TaskEntity): Long

    @Update
    suspend fun update(task: TaskEntity)

    @Query("DELETE FROM tasks WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM tasks WHERE id IN (:ids)")
    suspend fun deleteMany(ids: List<Long>)

    @Query("UPDATE tasks SET status = :status, completedAt = :completedAt, updatedAt = :now WHERE id IN (:ids)")
    suspend fun setStatus(ids: List<Long>, status: Int, completedAt: Long?, now: Long = System.currentTimeMillis())

    @Query("UPDATE tasks SET archived = :archived, updatedAt = :now WHERE id IN (:ids)")
    suspend fun setArchived(ids: List<Long>, archived: Boolean, now: Long = System.currentTimeMillis())

    @Query("UPDATE tasks SET projectId = :projectId, updatedAt = :now WHERE id IN (:ids)")
    suspend fun moveToProject(ids: List<Long>, projectId: Long?, now: Long = System.currentTimeMillis())

    @Query("UPDATE tasks SET remindAt = NULL, reminderOffset = NULL WHERE id = :id")
    suspend fun clearReminder(id: Long)

    @Query("UPDATE tasks SET remindAt = :remindAt WHERE id = :id")
    suspend fun setRemindAt(id: Long, remindAt: Long?)

    @Query("SELECT * FROM tasks WHERE remindAt IS NOT NULL AND status = 0 AND archived = 0")
    suspend fun tasksWithReminders(): List<TaskEntity>

    @Query("SELECT * FROM tasks WHERE reminderOffset IS NOT NULL AND status = 0 AND archived = 0")
    suspend fun tasksWithReminderConfig(): List<TaskEntity>

    @Query("SELECT COUNT(*) FROM tasks WHERE status = 0 AND archived = 0 AND parentId IS NULL AND dueDate < :today")
    suspend fun overdueCount(today: Long): Int

    @Query("SELECT * FROM tasks WHERE id IN (:ids)")
    suspend fun getPlainMany(ids: List<Long>): List<TaskEntity>

    /** The task itself plus every descendant (any depth). */
    @Query(
        "WITH RECURSIVE tree(id) AS (SELECT :rootId UNION ALL " +
            "SELECT t.id FROM tasks t INNER JOIN tree ON t.parentId = tree.id) SELECT id FROM tree"
    )
    suspend fun treeIds(rootId: Long): List<Long>
}

@Dao
interface BackupImportDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun record(entity: BackupImportEntity): Long

    @Query("SELECT COUNT(*) FROM backup_imports WHERE fingerprint = :fingerprint")
    suspend fun exists(fingerprint: String): Int
}

@Dao
interface ChecklistDao {
    @Query("SELECT * FROM checklist_items WHERE taskId = :taskId ORDER BY sortOrder ASC, id ASC")
    fun observe(taskId: Long): Flow<List<ChecklistItemEntity>>

    @Query("SELECT * FROM checklist_items WHERE taskId = :taskId ORDER BY sortOrder ASC, id ASC")
    suspend fun itemsOf(taskId: Long): List<ChecklistItemEntity>

    @Upsert
    suspend fun upsert(item: ChecklistItemEntity): Long

    @Update
    suspend fun update(item: ChecklistItemEntity)

    @Query("DELETE FROM checklist_items WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("SELECT * FROM checklist_items")
    suspend fun all(): List<ChecklistItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<ChecklistItemEntity>)
}

@Dao
interface ProjectDao {
    @Query("SELECT * FROM projects WHERE archived = :archived ORDER BY sortOrder ASC, createdAt ASC")
    fun observe(archived: Boolean = false): Flow<List<ProjectEntity>>

    @Query("SELECT * FROM projects WHERE id = :id")
    suspend fun get(id: Long): ProjectEntity?

    @Query("SELECT * FROM projects")
    suspend fun getAll(): List<ProjectEntity>

    @Upsert
    suspend fun upsert(project: ProjectEntity): Long

    @Query("DELETE FROM projects WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("UPDATE projects SET archived = :archived WHERE id = :id")
    suspend fun setArchived(id: Long, archived: Boolean)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(projects: List<ProjectEntity>): List<Long>
}

@Dao
interface TagDao {
    @Query("SELECT * FROM tags ORDER BY name ASC")
    fun observe(): Flow<List<TagEntity>>

    @Query("SELECT * FROM tags")
    suspend fun getAll(): List<TagEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(tag: TagEntity): Long

    @Query("DELETE FROM tags WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("SELECT * FROM task_tags WHERE taskId = :taskId")
    suspend fun linksOf(taskId: Long): List<TaskTagCrossRef>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun link(links: List<TaskTagCrossRef>)

    @Query("DELETE FROM task_tags WHERE taskId = :taskId")
    suspend fun clearLinks(taskId: Long)

    @Query("SELECT tagId FROM task_tags WHERE taskId = :taskId")
    suspend fun tagIdsOf(taskId: Long): List<Long>
}

@Dao
interface HabitDao {
    @Query("SELECT * FROM habits WHERE archived = :archived ORDER BY createdAt ASC")
    fun observe(archived: Boolean = false): Flow<List<HabitEntity>>

    @Query("SELECT * FROM habits WHERE id = :id")
    suspend fun get(id: Long): HabitEntity?

    @Query("SELECT * FROM habits")
    suspend fun getAll(): List<HabitEntity>

    @Upsert
    suspend fun upsert(habit: HabitEntity): Long

    @Query("DELETE FROM habits WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("SELECT * FROM habit_logs WHERE epochDay BETWEEN :fromDay AND :toDay")
    fun observeLogs(fromDay: Long, toDay: Long): Flow<List<HabitLogEntity>>

    @Query("SELECT * FROM habit_logs")
    suspend fun allLogs(): List<HabitLogEntity>

    @Query("SELECT * FROM habit_logs WHERE habitId = :habitId AND epochDay = :day LIMIT 1")
    suspend fun logFor(habitId: Long, day: Long): HabitLogEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: HabitLogEntity): Long

    @Query("DELETE FROM habit_logs WHERE habitId = :habitId AND epochDay = :day")
    suspend fun deleteLog(habitId: Long, day: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLogs(logs: List<HabitLogEntity>)
}

@Dao
interface TemplateDao {
    @Query("SELECT * FROM templates ORDER BY builtIn DESC, category ASC, createdAt ASC")
    fun observe(): Flow<List<TemplateEntity>>

    @Query("SELECT * FROM templates")
    suspend fun getAll(): List<TemplateEntity>

    @Upsert
    suspend fun upsert(template: TemplateEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(templates: List<TemplateEntity>)

    @Query("DELETE FROM templates WHERE id = :id AND builtIn = 0")
    suspend fun delete(id: Long)

    @Query("SELECT COUNT(*) FROM templates")
    suspend fun count(): Int
}

@Dao
interface AiDao {
    @Query("SELECT * FROM ai_providers ORDER BY createdAt ASC")
    fun observeProviders(): Flow<List<AiProviderEntity>>

    @Query("SELECT * FROM ai_providers WHERE enabled = 1")
    suspend fun enabledProviders(): List<AiProviderEntity>

    @Query("SELECT * FROM ai_providers WHERE id = :id")
    suspend fun provider(id: Long): AiProviderEntity?

    @Upsert
    suspend fun upsertProvider(provider: AiProviderEntity): Long

    @Query("DELETE FROM ai_providers WHERE id = :id")
    suspend fun deleteProvider(id: Long)

    @Query("UPDATE ai_providers SET lastTestAt = :at, lastTestOk = :ok WHERE id = :id")
    suspend fun markTested(id: Long, at: Long, ok: Boolean)

    @Query("SELECT * FROM ai_models WHERE providerId = :providerId ORDER BY id ASC")
    fun observeModels(providerId: Long): Flow<List<AiModelEntity>>

    @Query("SELECT * FROM ai_models ORDER BY providerId, id")
    suspend fun allModels(): List<AiModelEntity>

    @Query("SELECT * FROM ai_models WHERE id = :id")
    suspend fun model(id: Long): AiModelEntity?

    @Upsert
    suspend fun upsertModel(model: AiModelEntity): Long

    @Query("DELETE FROM ai_models WHERE id = :id")
    suspend fun deleteModel(id: Long)

    @Query("DELETE FROM ai_models WHERE providerId = :providerId")
    suspend fun deleteModelsOf(providerId: Long)

    @Query("SELECT * FROM ai_logs ORDER BY createdAt DESC LIMIT 200")
    fun observeLogs(): Flow<List<AiLogEntity>>

    @Insert
    suspend fun insertLog(log: AiLogEntity): Long

    @Query("DELETE FROM ai_logs")
    suspend fun clearLogs()

    @Query(
        "SELECT providerName, COUNT(*) AS calls, SUM(CASE WHEN status = 'ERROR' THEN 1 ELSE 0 END) AS failed, " +
            "MAX(createdAt) AS lastUsedAt FROM ai_logs GROUP BY providerName ORDER BY calls DESC"
    )
    fun observeUsage(): Flow<List<AiUsageRow>>
}

@Dao
interface StatsDao {
    @Insert
    suspend fun insertEvent(event: TaskEventEntity): Long

    @Query("SELECT * FROM task_events ORDER BY at ASC")
    fun observeAllEvents(): Flow<List<TaskEventEntity>>

    @Query("SELECT * FROM tasks")
    fun observeAllTasks(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM task_events WHERE at BETWEEN :from AND :to ORDER BY at ASC")
    fun observeEvents(from: Long, to: Long): Flow<List<TaskEventEntity>>

    @Query("SELECT * FROM task_events ORDER BY at ASC")
    suspend fun allEvents(): List<TaskEventEntity>

    @Insert
    suspend fun insertFocus(session: FocusSessionEntity): Long

    @Query("SELECT * FROM focus_sessions ORDER BY startedAt ASC")
    fun observeFocus(): Flow<List<FocusSessionEntity>>

    @Query("SELECT * FROM focus_sessions ORDER BY startedAt ASC")
    suspend fun allFocus(): List<FocusSessionEntity>

    @Query("SELECT * FROM tasks WHERE parentId IS NULL")
    fun observeAllTopLevel(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM task_tags")
    fun observeTaskTags(): Flow<List<TaskTagCrossRef>>

    @Query("SELECT * FROM habit_logs")
    fun observeAllHabitLogs(): Flow<List<HabitLogEntity>>
}
