package ir.roozaneh.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddTask
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Loop
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.roozaneh.app.core.AppSettings
import ir.roozaneh.app.core.AppContainer
import ir.roozaneh.app.core.DateFormatting
import ir.roozaneh.app.ui.components.EmptyState
import ir.roozaneh.app.ui.components.ProgressRing
import ir.roozaneh.app.ui.components.SimpleBars
import ir.roozaneh.app.ui.components.SectionTitle
import ir.roozaneh.app.ui.components.StatCard
import ir.roozaneh.app.ui.components.CompactTodayTask
import ir.roozaneh.app.ui.components.t
import ir.roozaneh.app.ui.theme.Amber
import ir.roozaneh.app.ui.theme.Mint
import ir.roozaneh.app.ui.theme.Violet
import ir.roozaneh.app.ui.vm.DashboardViewModel
import ir.roozaneh.app.ui.vm.containerViewModel
import java.time.LocalDate

@Composable
fun DashboardScreen(
    container: AppContainer,
    settings: AppSettings,
    persian: Boolean,
    onOpenTask: (Long) -> Unit,
    onNewTask: () -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenHabits: () -> Unit,
    onOpenReports: () -> Unit,
    onOpenReminders: () -> Unit = {},
    onOpenAiHub: () -> Unit = {}
) {
    val vm = containerViewModel(container) { DashboardViewModel(it) }
    var showAiPlan by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    val todayTasks by vm.todayTasks.collectAsStateWithLifecycle()
    val openCount by vm.openCount.collectAsStateWithLifecycle()
    val habits by vm.habits.collectAsStateWithLifecycle()
    val logs by vm.todayLogs.collectAsStateWithLifecycle()
    val projects by vm.projects.collectAsStateWithLifecycle()
    val projectMap by vm.projectNames.collectAsStateWithLifecycle()
    val weekly by vm.weekly.collectAsStateWithLifecycle()

    val today = LocalDate.now().toEpochDay()
    val doneToday = todayTasks.count { it.task.status == 1 }
    val totalToday = todayTasks.size
    val habitDone = habits.count { h -> (logs.firstOrNull { it.habitId == h.id }?.count ?: 0) >= h.targetPerDay }

    val context = androidx.compose.ui.platform.LocalContext.current
    var alarmHealth by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(ir.roozaneh.app.core.reminders.ReminderHealth.check(context)) }
    androidx.lifecycle.compose.LifecycleEventEffect(androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
        alarmHealth = ir.roozaneh.app.core.reminders.ReminderHealth.check(context)
    }

    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            ir.roozaneh.app.ui.theme.HeroHeader(Modifier.fillMaxWidth()) {
                run {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(if (persian) "سلام 👋" else "Hello 👋", style = MaterialTheme.typography.titleMedium, color = ir.roozaneh.app.ui.theme.heroContentColor().copy(alpha = 0.85f))
                            Spacer(Modifier.height(4.dp))
                            Text(DateFormatting.full(today, persian, settings.calendarJalali), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = ir.roozaneh.app.ui.theme.heroContentColor())
                            Text(DateFormatting.weekday(today, persian, short = false), style = MaterialTheme.typography.bodyMedium, color = ir.roozaneh.app.ui.theme.heroContentColor().copy(alpha = 0.8f))
                            Spacer(Modifier.height(12.dp))
                            Text(if (totalToday == 0) t(persian, "برای امروز برنامه‌ای ثبت نشده", "No tasks scheduled today") else if (persian) "${ir.roozaneh.app.core.PersianText.number(doneToday, true)} از ${ir.roozaneh.app.core.PersianText.number(totalToday, true)} کار امروز انجام شده" else "$doneToday of $totalToday tasks done", style = MaterialTheme.typography.bodySmall, color = ir.roozaneh.app.ui.theme.heroContentColor().copy(alpha = 0.9f))
                        }
                        ProgressRing(progress = if (totalToday == 0) 0f else doneToday.toFloat() / totalToday, size = 84.dp, stroke = 8.dp, color = ir.roozaneh.app.ui.theme.heroContentColor(), track = ir.roozaneh.app.ui.theme.heroContentColor().copy(alpha = 0.22f)) {
                            Text(if (totalToday == 0) "—" else "${(doneToday * 100 / totalToday)}%", style = MaterialTheme.typography.titleSmall, color = ir.roozaneh.app.ui.theme.heroContentColor(), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        if (!alarmHealth.notificationsAllowed || !alarmHealth.exactAlarms || !alarmHealth.alarmChannelOn) {
            item {
                Card(
                    onClick = onOpenReminders,
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                ) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.NotificationsOff, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(t(persian, "آلارم‌ها ممکن است زنگ نزنند", "Alarms may not ring"), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onErrorContainer)
                            Text(t(persian, "برای بررسی و رفع، لمس کن", "Tap to check and fix"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onErrorContainer)
                        }
                    }
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard(label = t(persian, "کارهای باز", "Open tasks"), value = "$openCount", icon = Icons.Outlined.AddTask, tint = Violet, modifier = Modifier.weight(1f))
                StatCard(label = t(persian, "عادت‌های امروز", "Habits today"), value = "$habitDone/${habits.size}", icon = Icons.Outlined.Loop, tint = Mint, modifier = Modifier.weight(1f))
                StatCard(label = t(persian, "پروژه‌ها", "Projects"), value = "${projects.size}", icon = Icons.Outlined.FolderOpen, tint = Amber, modifier = Modifier.weight(1f))
            }
        }

        item {
            Card(
                onClick = { showAiPlan = true },
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = Violet.copy(alpha = 0.12f))
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Outlined.AutoAwesome,
                        contentDescription = ir.roozaneh.app.ui.components.UiStrings.planMyDay(persian),
                        tint = Violet,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            ir.roozaneh.app.ui.components.UiStrings.planMyDay(persian),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            t(persian, "پیشنهاد اولویت و زمان‌بندی هوشمند برای کارهای امروز", "Smart priorities and time-blocks for today"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item {
            SectionTitle(text = t(persian, "وظایف امروز", "Today's tasks"), trailing = { Row(verticalAlignment = Alignment.CenterVertically) { TextButton(onClick = onOpenCalendar) { Text(t(persian, "تقویم", "Calendar"), style = MaterialTheme.typography.labelLarge) }; TextButton(onClick = onNewTask) { Text(t(persian, "افزودن", "Add"), style = MaterialTheme.typography.labelLarge) } } })
        }

        if (todayTasks.isEmpty()) {
            item {
                EmptyState(icon = Icons.Outlined.EventAvailable, title = t(persian, "امروز آزاد است", "Today is clear"), subtitle = t(persian, "برای امروز کاری ثبت نشده. یک کار اضافه کن یا از قالب‌ها استفاده کن.", "Nothing scheduled. Add a task or start from a template."), actionLabel = t(persian, "افزودن کار", "Add task"), onAction = onNewTask)
            }
        } else {
            items(todayTasks, key = { it.task.id }) { item ->
                val project = item.task.projectId?.let { projectMap[it] }
                ir.roozaneh.app.ui.components.SwipeableTaskRow(
                    done = item.task.status == 1,
                    persian = persian,
                    onToggle = { vm.toggleTask(item) },
                    onPostpone = { vm.postponeTask(item) }
                ) {
                    CompactTodayTask(
                        item = item,
                        persian = persian,
                        onClick = { onOpenTask(item.task.id) },
                        onToggle = { vm.toggleTask(item) },
                        projectName = project?.name
                    )
                }
            }
        }

        item { Spacer(Modifier.height(2.dp)) }

        if (habits.isNotEmpty()) {
            item { SectionTitle(text = t(persian, "عادت‌ها", "Habits"), trailing = { TextButton(onClick = onOpenHabits) { Text(t(persian, "همه", "All"), style = MaterialTheme.typography.labelLarge) } }) }
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    habits.take(3).forEach { habit ->
                        val count = logs.firstOrNull { it.habitId == habit.id }?.count ?: 0
                        val ratio = (count.toFloat() / habit.targetPerDay).coerceIn(0f, 1f)
                        Card(modifier = Modifier.weight(1f), shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Column(Modifier.padding(12.dp)) {
                                Box(Modifier.size(30.dp).clip(CircleShape).background(androidx.compose.ui.graphics.Color(habit.color).copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
                                    Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = androidx.compose.ui.graphics.Color(habit.color), modifier = Modifier.size(16.dp))
                                }
                                Spacer(Modifier.height(8.dp))
                                Text(habit.name, style = MaterialTheme.typography.bodySmall, maxLines = 1)
                                Spacer(Modifier.height(6.dp))
                                LinearProgressIndicator(progress = { ratio }, modifier = Modifier.fillMaxWidth().height(4.dp), color = androidx.compose.ui.graphics.Color(habit.color), trackColor = MaterialTheme.colorScheme.surfaceVariant)
                            }
                        }
                    }
                }
            }
        }

        if (weekly.isNotEmpty()) {
            item { SectionTitle(text = t(persian, "هفته گذشته", "Last 7 days"), trailing = { TextButton(onClick = onOpenReports) { Text(t(persian, "نمودار", "Charts"), style = MaterialTheme.typography.labelLarge) } }) }
            item {
                Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.BarChart, contentDescription = null, tint = Violet)
                            Spacer(Modifier.width(8.dp))
                            Text(t(persian, "کارهای انجام‌شده", "Completed tasks"), style = MaterialTheme.typography.titleSmall)
                            Spacer(Modifier.weight(1f))
                            Text("${weekly.sumOf { it.second }}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.height(12.dp))
                        SimpleBars(values = weekly.map { it.second.toFloat() }, labels = weekly.map { DateFormatting.weekday(it.first, persian) }, height = 90.dp)
                    }
                }
            }
        }
    }

    if (showAiPlan) {
        DailyAiPlanSheet(
            container = container,
            todayTasks = todayTasks,
            persian = persian,
            onOpenAiHub = onOpenAiHub,
            onDismiss = { showAiPlan = false }
        )
    }
}
