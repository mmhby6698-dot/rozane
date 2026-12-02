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
        BackupImportEntity::class
    ],
    version = 2,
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

    const val LATEST = 2

    val ALL: Array<Migration> = arrayOf(MIGRATION_1_2)
}
