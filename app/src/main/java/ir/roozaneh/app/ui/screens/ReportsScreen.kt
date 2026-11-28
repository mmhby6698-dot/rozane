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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.EventBusy
import androidx.compose.material.icons.outlined.Loop
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.roozaneh.app.core.AppContainer
import ir.roozaneh.app.core.DateFormatting
import ir.roozaneh.app.core.Jalali
import ir.roozaneh.app.core.PersianText
import ir.roozaneh.app.ui.components.SimpleBars
import ir.roozaneh.app.ui.components.SectionTitle
import ir.roozaneh.app.ui.components.StatCard
import ir.roozaneh.app.ui.components.t
import ir.roozaneh.app.ui.theme.Amber
import ir.roozaneh.app.ui.theme.Coral
import ir.roozaneh.app.ui.theme.Mint
import ir.roozaneh.app.ui.theme.Violet
import ir.roozaneh.app.ui.vm.ReportsViewModel
import ir.roozaneh.app.ui.vm.containerViewModel
import java.time.LocalDate

@Composable
fun ReportsScreen(container: AppContainer, persian: Boolean) {
    val vm = containerViewModel(container) { ReportsViewModel(it) }
    val data by vm.data.collectAsStateWithLifecycle()
    val all by vm.allTasks.collectAsStateWithLifecycle()
    val projectStats by vm.projectStats.collectAsStateWithLifecycle()
    val projects by vm.projects.collectAsStateWithLifecycle()
    val habits by vm.habits.collectAsStateWithLifecycle()
    val todayLogs by vm.todayLogs.collectAsStateWithLifecycle()

    val today = LocalDate.now().toEpochDay()
    val open = all.count { it.task.status == 0 }
    val completed = all.count { it.task.status == 1 }
    val overdue = all.count { it.task.status == 0 && (it.task.dueDate ?: Long.MAX_VALUE) < today }
    val completedLast30 = data.daily.sumOf { it.second }
    val scheduledLast30 = data.daily.count { it.second > 0 }
    val habitDone = habits.count { h ->
        (todayLogs.firstOrNull { it.habitId == h.id }?.count ?: 0) >= h.targetPerDay
    }
    val rate = if (open + completed == 0) 0 else completed * 100 / (open + completed)

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard(
                    t(persian, "نرخ انجام", "Completion"),
                    "$rate%",
                    Icons.Outlined.CheckCircle,
                    Mint,
                    Modifier.weight(1f)
                )
                StatCard(
                    t(persian, "باز", "Open"),
                    PersianText.number(open, persian),
                    Icons.Outlined.EventBusy,
                    Violet,
                    Modifier.weight(1f)
                )
                StatCard(
                    t(persian, "عقب‌افتاده", "Overdue"),
                    PersianText.number(overdue, persian),
                    Icons.Outlined.ErrorOutline,
                    Coral,
                    Modifier.weight(1f)
                )
            }
        }
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(Modifier.padding(16.dp)) {
                    SectionTitle(t(persian, "۳۰ روز گذشته", "Last 30 days"))
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "${PersianText.number(completedLast30, persian)} " +
                            t(persian, "کار انجام شده در", "tasks completed across") +
                            " ${PersianText.number(scheduledLast30, persian)} " +
                            t(persian, "روز فعال", "active days"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(12.dp))
                    SimpleBars(
                        values = data.daily.map { it.second.toFloat() },
                        labels = data.daily.map { (day, _) ->
                            val idx = data.daily.indexOfFirst { it.first == day }
                            if (idx % 5 == 0) {
                                val j = Jalali.fromEpochDay(day)
                                PersianText.number(j[2], persian)
                            } else ""
                        },
                        height = 110.dp
                    )
                }
            }
        }
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .height(38.dp)
                            .fillMaxWidth(0.02f)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Amber)
                    )
                    Spacer(Modifier.padding(6.dp))
                    Icon(Icons.Outlined.Loop, contentDescription = null, tint = Amber)
                    Spacer(Modifier.padding(6.dp))
                    Column {
                        Text(t(persian, "عادت‌های امروز", "Habits today"), style = MaterialTheme.typography.titleSmall)
                        Text(
                            "${PersianText.number(habitDone, persian)}/${PersianText.number(habits.size, persian)} " +
                                t(persian, "کامل شده", "completed"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
        item { SectionTitle(t(persian, "پروژه‌ها", "Projects")) }
        if (projects.isEmpty()) {
            item {
                Text(
                    t(persian, "هنوز پروژه‌ای ندارید.", "No projects yet."),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        items(projects, key = { it.id }) { project ->
            val stat = projectStats[project.id]
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(project.name, modifier = Modifier.weight(1f), fontWeight = FontWeight.Medium)
                        Text(
                            "${PersianText.number(stat?.done ?: 0, persian)}/${PersianText.number(stat?.total ?: 0, persian)}",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color(project.color)
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = {
                            ((stat?.done ?: 0).toFloat() / (stat?.total ?: 1).coerceAtLeast(1))
                        },
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                        color = Color(project.color)
                    )
                }
            }
        }
        item {
            Text(
                t(persian, "تحلیل بر اساس داده‌های محلی دستگاه", "Analytics computed on-device"),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 12.dp)
            )
        }
    }
}
