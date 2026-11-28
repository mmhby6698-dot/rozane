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
        AiLogEntity::class
    ],
    version = 1,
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
    val ALL = emptyArray<androidx.room.migration.Migration>()
}
