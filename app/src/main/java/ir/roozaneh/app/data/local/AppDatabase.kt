package ir.roozaneh.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        ProjectEntity::class,
        TaskEntity::class,
        ChecklistItemEntity::class,
        TagEntity::class,
        TaskTagCrossRef::class,
        HabitEntity::class,
        HabitLogEntity::class,
        TemplateEntity::class,
        AiProviderEntity::class,
        AiModelEntity::class,
        AiLogEntity::class,
        BackupImportEntity::class,
        TaskEventEntity::class,
        FocusSessionEntity::class,
        TaskFts::class
    ],
    version = 4,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun taskDao(): TaskDao
    abstract fun checklistDao(): ChecklistDao
    abstract fun projectDao(): ProjectDao
    abstract fun tagDao(): TagDao
    abstract fun habitDao(): HabitDao
    abstract fun templateDao(): TemplateDao
    abstract fun aiDao(): AiDao
    abstract fun backupImportDao(): BackupImportDao
    abstract fun statsDao(): StatsDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        fun get(context: Context): AppDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                "roozaneh.db"
            )
                .addMigrations(*Migrations.ALL)
                .build()
                .also { instance = it }
        }
    }
}

/**
 * Migration registry. Version 1 is the initial schema; every later change must
 * register an explicit, tested migration here (never destructive fallback).
 */
object Migrations {

    /**
     * v2: reminder configuration column (reminderOffset), completedAt index for
     * reports, and the backup_imports table used to de-duplicate restores.
     * Existing reminders keep working: tasks that had a pending reminder get
     * offset 0, and legacy date-only reminders (which used an implicit 09:00)
     * get an explicit 09:00 due time.
     */
    val MIGRATION_1_2 = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE tasks ADD COLUMN reminderOffset INTEGER")
            db.execSQL("UPDATE tasks SET dueMinutes = 540 WHERE remindAt IS NOT NULL AND dueDate IS NOT NULL AND dueMinutes IS NULL")
            db.execSQL("UPDATE tasks SET reminderOffset = 0 WHERE remindAt IS NOT NULL AND dueDate IS NOT NULL")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_tasks_completedAt ON tasks (completedAt)")
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS backup_imports (" +
                    "fingerprint TEXT NOT NULL, importedAt INTEGER NOT NULL, PRIMARY KEY(fingerprint))"
            )
        }
    }

    /**
     * v3: task_events (history for reports) and focus_sessions (Pomodoro).
     * Existing tasks are back-filled with CREATED / COMPLETED events so reports
     * have history from day one.
     */
    val MIGRATION_2_3 = object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS task_events (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "taskId INTEGER NOT NULL, type INTEGER NOT NULL, at INTEGER NOT NULL, projectId INTEGER, dueDate INTEGER)"
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS index_task_events_taskId ON task_events (taskId)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_task_events_at ON task_events (at)")
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS focus_sessions (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "taskId INTEGER, startedAt INTEGER NOT NULL, durationSeconds INTEGER NOT NULL, completed INTEGER NOT NULL)"
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS index_focus_sessions_taskId ON focus_sessions (taskId)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_focus_sessions_startedAt ON focus_sessions (startedAt)")
            db.execSQL(
                "INSERT INTO task_events (taskId, type, at, projectId, dueDate) " +
                    "SELECT id, 0, createdAt, projectId, dueDate FROM tasks"
            )
            db.execSQL(
                "INSERT INTO task_events (taskId, type, at, projectId, dueDate) " +
                    "SELECT id, 1, completedAt, projectId, dueDate FROM tasks WHERE status = 1 AND completedAt IS NOT NULL"
            )
        }
    }

    /** v4: Kanban stage column + FTS4 index for search. */
    val MIGRATION_3_4 = object : Migration(3, 4) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE tasks ADD COLUMN stage INTEGER NOT NULL DEFAULT 0")
            FTS_SQL.forEach { db.execSQL(it) }
            db.execSQL("INSERT INTO tasks_fts(tasks_fts) VALUES ('rebuild')")
        }
    }

    private val FTS_SQL = listOf(
        "CREATE VIRTUAL TABLE IF NOT EXISTS `tasks_fts` USING FTS4(`title` TEXT NOT NULL, `notes` TEXT NOT NULL, content=`tasks`)",
        "CREATE TRIGGER IF NOT EXISTS room_fts_content_sync_tasks_fts_BEFORE_UPDATE BEFORE UPDATE ON `tasks` BEGIN DELETE FROM `tasks_fts` WHERE `docid`=OLD.`rowid`; END",
        "CREATE TRIGGER IF NOT EXISTS room_fts_content_sync_tasks_fts_BEFORE_DELETE BEFORE DELETE ON `tasks` BEGIN DELETE FROM `tasks_fts` WHERE `docid`=OLD.`rowid`; END",
        "CREATE TRIGGER IF NOT EXISTS room_fts_content_sync_tasks_fts_AFTER_UPDATE AFTER UPDATE ON `tasks` BEGIN INSERT INTO `tasks_fts`(`docid`, `title`, `notes`) VALUES (NEW.`rowid`, NEW.`title`, NEW.`notes`); END",
        "CREATE TRIGGER IF NOT EXISTS room_fts_content_sync_tasks_fts_AFTER_INSERT AFTER INSERT ON `tasks` BEGIN INSERT INTO `tasks_fts`(`docid`, `title`, `notes`) VALUES (NEW.`rowid`, NEW.`title`, NEW.`notes`); END"
    )

    const val LATEST = 4

    val ALL: Array<Migration> = arrayOf(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
}
