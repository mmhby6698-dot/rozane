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
        if (settings.notificationsEnabled && open.isNotEmpty()) {
            val persian = settings.language != "en"
            val title = if (persian) "برنامه امروز" else "Today's plan"
            val body = if (persian) {
                "${open.size} کار در انتظار انجام است. اولین مورد: ${open.first().task.title}"
            } else {
                "${open.size} tasks are waiting. First up: ${open.first().task.title}"
            }
            Notifier.show(applicationContext, 8801, title, body, Notifier.CHANNEL_DIGEST)
        }
        return Result.success()
    }

    companion object {
        const val NAME = "roozaneh_daily_digest"
    }
}
