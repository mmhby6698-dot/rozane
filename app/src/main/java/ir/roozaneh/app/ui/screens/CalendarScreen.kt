package ir.roozaneh.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.roozaneh.app.core.AppContainer
import ir.roozaneh.app.core.AppSettings
import ir.roozaneh.app.core.DateFormatting
import ir.roozaneh.app.core.Jalali
import ir.roozaneh.app.core.PersianText
import ir.roozaneh.app.ui.components.EmptyState
import ir.roozaneh.app.ui.components.TaskCard
import ir.roozaneh.app.ui.components.t
import ir.roozaneh.app.ui.vm.CalendarViewModel
import ir.roozaneh.app.ui.vm.containerViewModel
import java.time.LocalDate
import java.time.YearMonth

@Composable
fun CalendarScreen(
    container: AppContainer,
    settings: AppSettings,
    persian: Boolean,
    onOpenTask: (Long) -> Unit,
    onNewTaskForDay: (Long) -> Unit
) {
    val vm = containerViewModel(container) { CalendarViewModel(it) }
    val cursor by vm.cursor.collectAsStateWithLifecycle()
    val monthTasks by vm.monthTasks.collectAsStateWithLifecycle()
    val dayTasks by vm.dayTasks.collectAsStateWithLifecycle()
    val projects by vm.projects.collectAsStateWithLifecycle()
    val projectMap = remember(projects) { projects.associateBy { it.id } }

    val taskDays = remember(monthTasks) {
        monthTasks.mapNotNull { it.task.dueDate }.groupBy { it }.mapValues { it.value.size }
    }

    val firstDay: Long
    val daysInMonth: Int
    val title: String
    if (cursor.jalali) {
        firstDay = Jalali.toEpochDay(cursor.jy, cursor.jm, 1)
        daysInMonth = Jalali.monthLength(cursor.jy, cursor.jm)
        title = DateFormatting.monthYear(cursor.jy, cursor.jm, persian)
    } else {
        val ym = YearMonth.of(cursor.gy, cursor.gm)
        firstDay = ym.atDay(1).toEpochDay()
        daysInMonth = ym.lengthOfMonth()
        val monthName = ym.month.getDisplayName(
            java.time.format.TextStyle.FULL,
            if (persian) java.util.Locale("fa") else java.util.Locale.ENGLISH
        )
        title = "$monthName ${PersianText.digits(cursor.gy.toString(), persian)}"
    }
    val offset = Jalali.weekdaySatFirst(firstDay)
    val cells = List(offset) { null } + (0 until daysInMonth).map { firstDay + it }
    val rows = cells.chunked(7)
    val today = LocalDate.now().toEpochDay()
    val weekdays = if (persian) DateFormatting.WEEKDAYS_FA else DateFormatting.WEEKDAYS_EN

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = vm::previousMonth) {
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = t(persian, "ماه قبل", "Previous month"))
                }
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center
                )
                IconButton(onClick = vm::nextMonth) {
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = t(persian, "ماه بعد", "Next month"))
                }
                IconButton(onClick = vm::goToday) {
                    Icon(Icons.Outlined.Today, contentDescription = t(persian, "امروز", "Today"))
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = cursor.jalali,
                    onClick = { vm.setMode(true) },
                    label = { Text(t(persian, "شمسی", "Jalali")) }
                )
                FilterChip(
                    selected = !cursor.jalali,
                    onClick = { vm.setMode(false) },
                    label = { Text(t(persian, "میلادی", "Gregorian")) }
                )
            }
        }
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(Modifier.padding(10.dp)) {
                    Row(Modifier.fillMaxWidth()) {
                        weekdays.forEach { label ->
                            Text(
                                label,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    rows.forEach { week ->
                        Row(Modifier.fillMaxWidth()) {
                            week.forEach { day ->
                                if (day == null) {
                                    Spacer(Modifier.weight(1f))
                                } else {
                                    val selected = day == cursor.selectedDay
                                    val isToday = day == today
                                    val count = taskDays[day] ?: 0
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(2.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(
                                                when {
                                                    selected -> MaterialTheme.colorScheme.primary
                                                    isToday -> MaterialTheme.colorScheme.primaryContainer
                                                    else -> androidx.compose.ui.graphics.Color.Transparent
                                                }
                                            )
                                            .clickable { vm.selectDay(day) }
                                            .padding(vertical = 6.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = PersianText.number(
                                                LocalDate.ofEpochDay(day).dayOfMonth,
                                                persian
                                            ),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                                            color = if (selected) MaterialTheme.colorScheme.onPrimary
                                            else MaterialTheme.colorScheme.onSurface
                                        )
                                        if (count > 0) {
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                                modifier = Modifier.padding(top = 2.dp)
                                            ) {
                                                repeat(count.coerceAtMost(3)) {
                                                    Box(
                                                        Modifier
                                                            .size(4.dp)
                                                            .clip(CircleShape)
                                                            .background(
                                                                if (selected) MaterialTheme.colorScheme.onPrimary
                                                                else MaterialTheme.colorScheme.primary
                                                            )
                                                    )
                                                }
                                            }
                                        } else {
                                            Spacer(Modifier.height(6.dp))
                                        }
                                    }
                                }
                            }
                            repeat(7 - week.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
            }
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        DateFormatting.full(cursor.selectedDay, persian, settings.calendarJalali),
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        DateFormatting.weekday(cursor.selectedDay, persian, short = false),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(onClick = { onNewTaskForDay(cursor.selectedDay) }) {
                    Icon(Icons.Filled.Add, contentDescription = t(persian, "کار جدید", "New task"), modifier = Modifier.size(18.dp))
                    Text(t(persian, "کار", "Task"))
                }
            }
        }
        if (dayTasks.isEmpty()) {
            item {
                EmptyState(
                    icon = Icons.Outlined.EventAvailable,
                    title = t(persian, "این روز خالی است", "Nothing this day"),
                    subtitle = t(persian, "می‌توانی از همین‌جا کار اضافه کنی.", "Add a task right here.")
                )
            }
        } else {
            items(dayTasks, key = { it.task.id }) { item ->
                val project = item.task.projectId?.let { projectMap[it] }
                TaskCard(
                    modifier = Modifier.animateItem(),
                    item = item,
                    persian = persian,
                    calendarJalali = settings.calendarJalali,
                    onClick = { onOpenTask(item.task.id) },
                    onToggle = { vm.toggleTask(item) },
                    projectName = project?.name,
                    projectColor = project?.color
                )
            }
        }
    }
}
