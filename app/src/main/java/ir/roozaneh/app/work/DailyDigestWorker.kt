package ir.roozaneh.app.work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import ir.roozaneh.app.RoozanehApp
import ir.roozaneh.app.core.reminders.Notifier
import kotlinx.coroutines.flow.first
import java.time.LocalDate

class DailyDigestWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? RoozanehApp ?: return Result.success()
        val container = app.container
        val today = LocalDate.now().toEpochDay()
        val settings = app.currentSettings
        val tasks = container.tasks.observeForDay(today).first()
        val open = tasks.filter { it.task.status == 0 }
        val overdue = container.database.taskDao().overdueCount(today)
        if (settings.notificationsEnabled && (open.isNotEmpty() || overdue > 0)) {
            val persian = settings.language != "en"
            val title = if (persian) "برنامه امروز" else "Today's plan"
            val body = buildString {
                if (persian) {
                    append("${ir.roozaneh.app.core.PersianText.number(open.size, true)} کار برای امروز")
                    if (overdue > 0) append(" · ${ir.roozaneh.app.core.PersianText.number(overdue, true)} کار عقب‌افتاده")
                    open.firstOrNull()?.let { append(". اولین مورد: ${it.task.title}") }
                } else {
                    append("${open.size} tasks today")
                    if (overdue > 0) append(" · $overdue overdue")
                    open.firstOrNull()?.let { append(". First up: ${it.task.title}") }
                }
            }
            Notifier.show(applicationContext, ir.roozaneh.app.core.reminders.ReminderMath.DIGEST_CODE, title, body, Notifier.CHANNEL_DIGEST)
        }
        return Result.success()
    }

    companion object {
        const val NAME = "roozaneh_daily_digest"
    }
}
