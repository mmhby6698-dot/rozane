package ir.roozaneh.app

import android.app.Application
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import ir.roozaneh.app.core.AppContainer
import ir.roozaneh.app.core.AppSettings
import ir.roozaneh.app.core.reminders.Notifier
import ir.roozaneh.app.core.reminders.ReminderScheduler
import ir.roozaneh.app.work.DailyDigestWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

class RoozanehApp : Application() {

    lateinit var container: AppContainer
        private set

    /** Cached latest settings for synchronous UI decisions (locale, theme). */
    @Volatile
    var currentSettings: AppSettings = AppSettings()
        private set

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        Notifier.ensureChannels(this)

        scope.launch {
            container.settings.settings.collect {
                val styleChanged = it.alarmStyle != container.reminders.alarmStyle
                val quickAddChanged = it.quickAddNotification != currentSettings.quickAddNotification || it.language != currentSettings.language
                currentSettings = it
                if (quickAddChanged || it.quickAddNotification) {
                    runCatching { ir.roozaneh.app.core.reminders.QuickAddNotification.update(this@RoozanehApp, it.quickAddNotification) }
                }
                container.reminders.alarmStyle = it.alarmStyle
                if (styleChanged) runCatching { container.tasks.rescheduleAll() }
            }
        }
        scope.launch {
            container.templates.seedBuiltInsIfNeeded()
            runCatching { container.tasks.rescheduleAll() }
            runCatching { container.habits.rescheduleReminders() }
            scheduleDigest()
            runCatching { ir.roozaneh.app.widget.WidgetRefreshWorker.schedule(this@RoozanehApp) }
        }
    }

    fun restoreReminders() {
        scope.launch {
            runCatching { container.tasks.rescheduleAll() }
        }
    }

    fun restoreHabitReminders() {
        scope.launch {
            runCatching { container.habits.rescheduleReminders() }
        }
    }

    fun scheduleDigest() {
        scope.launch {
            val settings = container.settings.settings.first()
            val wm = WorkManager.getInstance(this@RoozanehApp)
            if (!settings.dailyDigestEnabled) {
                wm.cancelUniqueWork(DailyDigestWorker.NAME)
                return@launch
            }
            val delay = (ReminderScheduler.nextDigestTime(settings.dailyDigestMinutes) -
                System.currentTimeMillis()).coerceAtLeast(1000L)
            val request = PeriodicWorkRequestBuilder<DailyDigestWorker>(1, TimeUnit.DAYS)
                .setInitialDelay(delay, TimeUnit.MILLISECONDS)
                .setConstraints(Constraints.Builder().build())
                .addTag(DailyDigestWorker.NAME)
                .build()
            wm.enqueueUniquePeriodicWork(
                DailyDigestWorker.NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                request
            )
        }
    }
}
