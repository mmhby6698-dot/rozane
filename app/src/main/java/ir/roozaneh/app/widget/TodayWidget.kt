package ir.roozaneh.app.widget

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import ir.roozaneh.app.MainActivity
import ir.roozaneh.app.RoozanehApp
import ir.roozaneh.app.data.local.TaskEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate

val TaskIdKey = ActionParameters.Key<Long>("widget_task_id")

class TodayWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Responsive(
        setOf(androidx.compose.ui.unit.DpSize(250.dp, 110.dp), androidx.compose.ui.unit.DpSize(250.dp, 200.dp))
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as RoozanehApp
        val today = LocalDate.now().toEpochDay()
        val tasks = runCatching {
            app.container.tasks.observeForDay(today).first()
        }.getOrDefault(emptyList())
        val overdue = runCatching { app.container.database.taskDao().overdueCount(today) }.getOrDefault(0)
        val language = app.currentSettings.language
        val persian = language != "en"
        val dark = (context.resources.configuration.uiMode and
            android.content.res.Configuration.UI_MODE_NIGHT_MASK) ==
            android.content.res.Configuration.UI_MODE_NIGHT_YES

        provideContent {
            val background = if (dark) Color(0xFF1C1A2B) else Color(0xFFF7F5FF)
            val onSurface = if (dark) Color(0xFFEDEAFB) else Color(0xFF1B1830)
            val muted = if (dark) Color(0xFF9C97B8) else Color(0xFF6E6A86)
            val accent = Color(0xFF6C5CE7)
            val open = tasks.filter { it.task.status == 0 }
            val done = tasks.count { it.task.status == 1 }

            Column(
                modifier = GlanceModifier.fillMaxSize()
                    .background(ColorProvider(background))
                    .cornerRadius(20.dp)
                    .padding(12.dp)
            ) {
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (persian) "امروز" else "Today",
                        style = TextStyle(
                            color = ColorProvider(onSurface),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        modifier = GlanceModifier.fillMaxWidth()
                    )
                    if (overdue > 0) {
                        Text(
                            text = (if (persian) "${ir.roozaneh.app.core.PersianText.number(overdue, true)} عقب‌افتاده" else "$overdue overdue") + "  ",
                            style = TextStyle(color = ColorProvider(Color(0xFFE17055)), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        )
                    }
                    Text(
                        text = ir.roozaneh.app.core.PersianText.digits("${done}/${tasks.size}", persian),
                        style = TextStyle(color = ColorProvider(accent), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    )
                    Spacer(modifier = GlanceModifier.width(8.dp))
                    Text(
                        text = " ＋ ",
                        style = TextStyle(color = ColorProvider(Color.White), fontSize = 15.sp, fontWeight = FontWeight.Bold),
                        modifier = GlanceModifier.background(ColorProvider(accent)).cornerRadius(12.dp).padding(horizontal = 6.dp, vertical = 2.dp)
                            .clickable(actionStartActivity(
                                android.content.Intent(context, MainActivity::class.java)
                                    .putExtra(MainActivity.EXTRA_QUICK_ADD, true)
                                    .setAction("ir.roozaneh.QUICK_ADD")
                                    .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK or android.content.Intent.FLAG_ACTIVITY_CLEAR_TOP)
                            ))
                    )
                }
                Spacer(modifier = GlanceModifier.height(8.dp))
                if (tasks.isEmpty()) {
                    Text(
                        text = if (persian) "برای امروز کاری ثبت نشده است" else "Nothing scheduled for today",
                        style = TextStyle(color = ColorProvider(muted), fontSize = 12.sp)
                    )
                } else {
                    tasks.take(5).forEach { item ->
                        Row(
                            modifier = GlanceModifier.fillMaxWidth().padding(vertical = 2.dp)
                                .clickable(actionStartActivity(
                                    android.content.Intent(context, MainActivity::class.java)
                                        .putExtra(MainActivity.EXTRA_OPEN_TASK, item.task.id)
                                        .setAction("ir.roozaneh.OPEN_TASK_${item.task.id}")
                                        .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK or android.content.Intent.FLAG_ACTIVITY_CLEAR_TOP)
                                )),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (item.task.status == 1) "●" else "○",
                                style = TextStyle(
                                    color = ColorProvider(if (item.task.status == 1) accent else muted),
                                    fontSize = 14.sp
                                ),
                                modifier = GlanceModifier.clickable(
                                    actionRunCallback<ToggleTaskAction>(actionParametersOf(TaskIdKey to item.task.id))
                                )
                            )
                            Spacer(modifier = GlanceModifier.width(6.dp))
                            Text(
                                text = item.task.title,
                                maxLines = 1,
                                style = TextStyle(
                                    color = ColorProvider(if (item.task.status == 1) muted else onSurface),
                                    fontSize = 12.sp,
                                    textAlign = TextAlign.Start
                                ),
                                modifier = GlanceModifier.fillMaxWidth()
                            )
                        }
                    }
                    if (open.size > 5) {
                        Spacer(modifier = GlanceModifier.height(4.dp))
                        Text(
                            text = if (persian) "و ${open.size - 5} کار دیگر" else "and ${open.size - 5} more",
                            style = TextStyle(color = ColorProvider(muted), fontSize = 11.sp)
                        )
                    }
                }
            }
        }
    }
}

class ToggleTaskAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val id = parameters[TaskIdKey] ?: return
        val app = context.applicationContext as RoozanehApp
        val task: TaskEntity = app.container.database.taskDao().getPlain(id) ?: return
        app.container.tasks.setDoneById(task.id, task.status == 0)
        TodayWidget().updateAll(context)
    }
}

class TodayWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = TodayWidget()
}

object WidgetUpdater {
    fun requestUpdate(context: Context) {
        CoroutineScope(Dispatchers.IO).launch {
            runCatching { TodayWidget().updateAll(context) }
        }
    }
}


/** Keeps the widget fresh across midnight and slow-changing state (overdue count). */
class WidgetRefreshWorker(context: Context, params: androidx.work.WorkerParameters) : androidx.work.CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        runCatching { TodayWidget().updateAll(applicationContext) }
        return Result.success()
    }

    companion object {
        const val NAME = "widget_refresh"
        fun schedule(context: Context) {
            val request = androidx.work.PeriodicWorkRequestBuilder<WidgetRefreshWorker>(30, java.util.concurrent.TimeUnit.MINUTES).build()
            androidx.work.WorkManager.getInstance(context)
                .enqueueUniquePeriodicWork(NAME, androidx.work.ExistingPeriodicWorkPolicy.KEEP, request)
        }
    }
}
