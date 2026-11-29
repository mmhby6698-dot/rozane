package ir.roozaneh.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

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
    private val MIGRATION_1_2 = object : androidx.room.migration.Migration(1, 2) {
        override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
            db.execSQL("CREATE TABLE IF NOT EXISTS backup_imports (fingerprint TEXT NOT NULL PRIMARY KEY, importedAt INTEGER NOT NULL)")
        }
    }
    val ALL = arrayOf(MIGRATION_1_2)
}
