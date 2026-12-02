package ir.roozaneh.app.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.roozaneh.app.core.AppContainer
import ir.roozaneh.app.core.AppSettings
import ir.roozaneh.app.core.PersianText
import ir.roozaneh.app.core.focus.FocusPhase
import ir.roozaneh.app.core.focus.FocusTimer
import ir.roozaneh.app.core.stats.Metrics
import ir.roozaneh.app.ui.components.ProgressRing
import ir.roozaneh.app.ui.components.SectionTitle
import ir.roozaneh.app.ui.components.t
import ir.roozaneh.app.ui.theme.HeroHeader
import kotlinx.coroutines.delay
import java.time.LocalDate

@Composable
fun FocusScreen(container: AppContainer, settings: AppSettings, persian: Boolean, presetTaskId: Long? = null) {
    val context = LocalContext.current
    LaunchedEffect(Unit) { FocusTimer.load(context) }
    val state by FocusTimer.state.collectAsStateWithLifecycle()
    val tasks by remember { container.database.statsDao().observeAllTopLevel() }.collectAsStateWithLifecycle(emptyList())
    val sessions by remember { container.database.statsDao().observeFocus() }.collectAsStateWithLifecycle(emptyList())
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(state) { while (true) { now = System.currentTimeMillis(); delay(500) } }

    var minutes by rememberSaveable { mutableIntStateOf(settings.focusMinutes) }
    var taskId by rememberSaveable { mutableStateOf(presetTaskId ?: state.taskId) }
    val today = LocalDate.now().toEpochDay()
    val open = tasks.filter { it.status == 0 && !it.archived }
        .sortedWith(compareBy({ it.dueDate == null }, { kotlin.math.abs((it.dueDate ?: today) - today) }, { -it.priority }))
        .take(12)
    val todaySessions = sessions.filter { Metrics.dayOf(it.startedAt) == today }
    val todayMinutes = todaySessions.sumOf { it.durationSeconds } / 60

    val remaining = state.remainingMs(now)
    val mm = remaining / 60000
    val ss = (remaining / 1000) % 60
    val active = state.phase != FocusPhase.IDLE

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            HeroHeader(Modifier.fillMaxWidth()) {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        when (state.phase) {
                            FocusPhase.FOCUS -> t(persian, "در حال تمرکز", "Focusing")
                            FocusPhase.BREAK -> t(persian, "استراحت", "Break")
                            FocusPhase.IDLE -> t(persian, "تایمر تمرکز (پومودورو)", "Focus timer (Pomodoro)")
                        },
                        color = ir.roozaneh.app.ui.theme.heroContentColor(), style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(Modifier.height(12.dp))
                    ProgressRing(
                        progress = if (active) state.progress(now) else 0f,
                        size = 200.dp, stroke = 12.dp, color = ir.roozaneh.app.ui.theme.heroContentColor(), track = ir.roozaneh.app.ui.theme.heroContentColor().copy(alpha = 0.25f)
                    ) {
                        Text(
                            PersianText.digits(if (active) "%02d:%02d".format(mm, ss) else "%02d:00".format(minutes), persian),
                            style = MaterialTheme.typography.displaySmall, color = ir.roozaneh.app.ui.theme.heroContentColor(), fontWeight = FontWeight.Bold
                        )
                    }
                    state.taskTitle?.takeIf { active }?.let {
                        Spacer(Modifier.height(8.dp)); Text(it, color = ir.roozaneh.app.ui.theme.heroContentColor().copy(alpha = 0.9f))
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        t(persian, "امروز: ", "Today: ") + PersianText.number(todayMinutes, persian) + t(persian, " دقیقه · ", " min · ") +
                            PersianText.number(todaySessions.size, persian) + t(persian, " جلسه", " sessions"),
                        color = ir.roozaneh.app.ui.theme.heroContentColor().copy(alpha = 0.85f), style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally)) {
                if (!active) {
                    Button(onClick = {
                        FocusTimer.start(context, minutes, taskId, open.firstOrNull { it.id == taskId }?.title ?: tasks.firstOrNull { it.id == taskId }?.title)
                    }) {
                        Icon(Icons.Filled.PlayArrow, null); Spacer(Modifier.width(6.dp)); Text(t(persian, "شروع تمرکز", "Start focus"))
                    }
                    if (state.completedCycles > 0) {
                        OutlinedButton(onClick = { FocusTimer.startBreak(context) }) { Text(t(persian, "استراحت", "Break")) }
                    }
                } else {
                    if (state.running) FilledTonalButton(onClick = { FocusTimer.pause(context) }) {
                        Icon(Icons.Filled.Pause, null); Spacer(Modifier.width(6.dp)); Text(t(persian, "توقف موقت", "Pause"))
                    } else FilledTonalButton(onClick = { FocusTimer.resume(context) }) {
                        Icon(Icons.Filled.PlayArrow, null); Spacer(Modifier.width(6.dp)); Text(t(persian, "ادامه", "Resume"))
                    }
                    OutlinedButton(onClick = { FocusTimer.stop(context) }) {
                        Icon(Icons.Filled.Stop, null); Spacer(Modifier.width(6.dp)); Text(t(persian, "پایان", "Stop"))
                    }
                }
            }
        }
        if (!active) {
            item {
                SectionTitle(t(persian, "مدت", "Length"))
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(15, 25, 45, 50, 90).plus(settings.focusMinutes).distinct().sorted().forEach { m ->
                        FilterChip(minutes == m, { minutes = m }, { Text(PersianText.number(m, persian) + t(persian, " دقیقه", " min")) })
                    }
                }
            }
            item {
                SectionTitle(t(persian, "روی کدام کار؟", "Focus on"))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(taskId == null, { taskId = null }, { Text(t(persian, "بدون کار مشخص", "No specific task")) })
                    open.forEach { task ->
                        FilterChip(taskId == task.id, { taskId = task.id }, { Text(task.title, maxLines = 1) }, modifier = Modifier.fillMaxWidth())
                    }
                }
            }
        }
        item {
            Text(
                t(persian, "بعد از هر ۴ جلسه، استراحت طولانی‌تر پیشنهاد می‌شود. زمان تمرکز در «گزارش‌ها» نمایش داده می‌شود.",
                    "Every 4th session suggests a long break. Focus time appears in Reports."),
                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}
