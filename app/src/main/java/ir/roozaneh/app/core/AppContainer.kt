package ir.roozaneh.app.core

import android.content.Context
import ir.roozaneh.app.core.reminders.ReminderScheduler
import kotlinx.coroutines.flow.first
import ir.roozaneh.app.data.local.AppDatabase
import ir.roozaneh.app.data.repository.AiRepository
import ir.roozaneh.app.data.repository.BackupRepository
import ir.roozaneh.app.data.repository.HabitRepository
import ir.roozaneh.app.data.repository.ProjectRepository
import ir.roozaneh.app.data.repository.TaskRepository
import ir.roozaneh.app.data.repository.TemplateRepository

/**
 * Minimal, explicit dependency container (no DI framework needed).
 * Presentation -> repository -> DAO. Nothing else touches the database.
 */
class AppContainer(context: Context) {

    val database: AppDatabase = AppDatabase.get(context)
    val settings = SettingsRepository(context)
    val secure = SecureStore(context)
    val reminders = ReminderScheduler(context)

    val tasks = TaskRepository(context, database, reminders) { settings.settings.first().calendarJalali }
    val projects = ProjectRepository(database)
    val habits = HabitRepository(database, reminders)
    val templates = TemplateRepository(database, tasks)
    val ai = AiRepository(database, secure, settings)
    val backup = BackupRepository(context, database)
    val context: Context = context.applicationContext
}
