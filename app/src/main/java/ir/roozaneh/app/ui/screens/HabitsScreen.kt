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
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Loop
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.roozaneh.app.core.AppContainer
import ir.roozaneh.app.core.DateFormatting
import ir.roozaneh.app.core.PersianText
import ir.roozaneh.app.data.local.HabitEntity
import ir.roozaneh.app.ui.components.ConfirmDialog
import ir.roozaneh.app.ui.components.EmptyState
import ir.roozaneh.app.ui.components.ProgressRing
import ir.roozaneh.app.ui.components.t
import ir.roozaneh.app.ui.theme.Mint
import ir.roozaneh.app.ui.vm.HabitsViewModel
import ir.roozaneh.app.ui.vm.containerViewModel
import java.time.LocalDate

@Composable
fun HabitsScreen(container: AppContainer, persian: Boolean, modifier: Modifier = Modifier) {
    val vm = containerViewModel(container) { HabitsViewModel(it) }
    val habits by vm.habits.collectAsStateWithLifecycle()
    val logs by vm.logs.collectAsStateWithLifecycle()

    var editing by remember { mutableStateOf<HabitEntity?>(null) }
    var showDialog by remember { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<HabitEntity?>(null) }
    var celebration by remember { mutableStateOf<String?>(null) }
    val haptics = androidx.compose.ui.platform.LocalHapticFeedback.current

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        celebration?.let { msg ->
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = Mint.copy(alpha = 0.16f))
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Outlined.LocalFireDepartment, contentDescription = null, tint = Mint, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(msg, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        TextButton(onClick = { celebration = null }) {
                            Text(t(persian, "عالی!", "Nice!"))
                        }
                    }
                }
            }
        }
        item {
            Button(
                onClick = {
                    editing = null
                    showDialog = true
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(t(persian, "عادت جدید", "New habit"))
            }
        }
        if (habits.isEmpty()) {
            item {
                EmptyState(
                    icon = Icons.Outlined.Loop,
                    title = t(persian, "هنوز عادتی نیست", "No habits yet"),
                    subtitle = t(
                        persian,
                        "عادت‌ها را روزانه دنبال کن و زنجیره‌ات را نشکن.",
                        "Track habits daily and keep your streak alive."
                    )
                )
            }
        }
        items(habits, key = { it.id }) { habit ->
            val todayLog = logs.firstOrNull { it.habitId == habit.id && it.epochDay == vm.today }
            val count = todayLog?.count ?: 0
            val done = count >= habit.targetPerDay
            val streak = vm.streak(habit)
            var menu by remember { mutableStateOf(false) }

            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val progress = (count.toFloat() / habit.targetPerDay.coerceAtLeast(1)).coerceIn(0f, 1f)
                        Box(
                            Modifier
                                .size(50.dp)
                                .clip(CircleShape)
                                .clickable(
                                    onClickLabel = t(persian, "ثبت عادت", "Check off habit")
                                ) {
                                    haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                                    val willComplete = !done && (count + 1 >= habit.targetPerDay)
                                    val nextStreak = if (willComplete) streak + 1 else streak
                                    vm.toggle(habit)
                                    if (willComplete && nextStreak in setOf(7, 14, 30, 60, 100)) {
                                        celebration = t(
                                            persian,
                                            "آفرین! زنجیرهٔ «${habit.name}» به ${PersianText.number(nextStreak, true)} روز رسید 🎉",
                                            "Awesome! “${habit.name}” reached a $nextStreak-day streak 🎉"
                                        )
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            ProgressRing(
                                progress = progress,
                                size = 48.dp,
                                stroke = 4.5.dp,
                                color = Color(habit.color),
                                track = Color(habit.color).copy(alpha = 0.16f)
                            ) {
                                if (done) {
                                    Icon(
                                        Icons.Outlined.Check,
                                        contentDescription = t(persian, "انجام شد", "Done"),
                                        tint = Color(habit.color),
                                        modifier = Modifier.size(20.dp)
                                    )
                                } else {
                                    Text(
                                        PersianText.number(count, persian),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = Color(habit.color),
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(habit.name, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${PersianText.number(count, persian)}/${PersianText.number(habit.targetPerDay, persian)} · " +
                                    t(persian, "زنجیره", "streak") + " ${PersianText.number(streak, persian)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (streak > 0) {
                            Icon(
                                Icons.Outlined.LocalFireDepartment,
                                contentDescription = null,
                                tint = Mint,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                PersianText.number(streak, persian),
                                style = MaterialTheme.typography.labelLarge,
                                color = Mint
                            )
                        }
                        Box {
                            IconButton(onClick = { menu = true }) {
                                Icon(Icons.Outlined.MoreVert, contentDescription = t(persian, "گزینه‌های عادت", "Habit options"))
                            }
                            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                                DropdownMenuItem(
                                    text = { Text(t(persian, "ویرایش", "Edit")) },
                                    leadingIcon = { Icon(Icons.Outlined.Edit, contentDescription = null) },
                                    onClick = {
                                        menu = false
                                        editing = habit
                                        showDialog = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            t(persian, "حذف", "Delete"),
                                            color = MaterialTheme.colorScheme.error
                                        )
                                    },
                                    leadingIcon = { Icon(Icons.Outlined.Delete, contentDescription = null) },
                                    onClick = {
                                        menu = false
                                        deleteTarget = habit
                                    }
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    WeekDots(habit = habit, logs = logs, today = vm.today, persian = persian)
                }
            }
        }
    }

    if (showDialog) {
        HabitEditorDialog(
            initial = editing,
            persian = persian,
            onDismiss = { showDialog = false },
            onSave = {
                vm.save(it)
                showDialog = false
            }
        )
    }

    val target = deleteTarget
    if (target != null) {
        ConfirmDialog(
            title = t(persian, "حذف عادت", "Delete habit"),
            message = t(persian, "تمام تاریخچه این عادت حذف می‌شود.", "All history for this habit will be deleted."),
            confirmLabel = t(persian, "حذف", "Delete"),
            dismissLabel = t(persian, "انصراف", "Cancel"),
            onConfirm = { vm.delete(target.id) },
            onDismiss = { deleteTarget = null }
        )
    }
}

@Composable
private fun WeekDots(
    habit: HabitEntity,
    logs: List<ir.roozaneh.app.data.local.HabitLogEntity>,
    today: Long,
    persian: Boolean
) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        (6 downTo 0).forEach { offset ->
            val day = today - offset
            val weekday = ir.roozaneh.app.core.Jalali.weekdaySatFirst(day)
            val scheduled = (habit.daysMask shr weekday) and 1 == 1
            val count = logs.firstOrNull { it.habitId == habit.id && it.epochDay == day }?.count ?: 0
            val done = count >= habit.targetPerDay
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    DateFormatting.weekday(day, persian).take(1),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(4.dp))
                Box(
                    Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                done -> Color(habit.color)
                                scheduled -> MaterialTheme.colorScheme.surfaceVariant
                                else -> Color.Transparent
                            }
                        )
                        .border(
                            1.dp,
                            if (scheduled) Color(habit.color).copy(alpha = 0.35f)
                            else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
                            CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (done) {
                        Icon(
                            Icons.Outlined.Check,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HabitEditorDialog(
    initial: HabitEntity?,
    persian: Boolean,
    onDismiss: () -> Unit,
    onSave: (HabitEntity) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var description by remember { mutableStateOf(initial?.description.orEmpty()) }
    var target by remember { mutableStateOf((initial?.targetPerDay ?: 1).toString()) }
    var mask by remember { mutableStateOf(initial?.daysMask ?: 0b1111111) }
    var reminder by remember { mutableStateOf(initial?.reminderMinutes != null) }
    var reminderMinutes by remember { mutableStateOf(initial?.reminderMinutes ?: (9 * 60)) }
    var showTime by remember { mutableStateOf(false) }
    val colors = listOf(0xFF00B894, 0xFF6C5CE7, 0xFFF6B93B, 0xFFE05C5C, 0xFF0984E3)
    var color by remember { mutableStateOf(initial?.color ?: colors.first()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (initial == null) t(persian, "عادت جدید", "New habit")
                else t(persian, "ویرایش عادت", "Edit habit")
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(t(persian, "نام عادت", "Habit name")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text(t(persian, "توضیح", "Description")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = target,
                    onValueChange = { target = it.filter(Char::isDigit).take(2) },
                    label = { Text(t(persian, "هدف روزانه", "Daily target")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(t(persian, "روزهای هفته", "Days of week"), style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    (0..6).forEach { index ->
                        val selected = (mask shr index) and 1 == 1
                        FilterChip(
                            selected = selected,
                            onClick = { mask = mask xor (1 shl index) },
                            label = {
                                Text(
                                    DateFormatting.weekday(
                                        LocalDate.now().toEpochDay() - ir.roozaneh.app.core.Jalali.weekdaySatFirst(LocalDate.now().toEpochDay()) + index,
                                        persian
                                    ).take(1)
                                )
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    colors.forEach { c ->
                        Box(
                            Modifier
                                .size(if (color == c) 28.dp else 22.dp)
                                .clip(CircleShape)
                                .background(Color(c))
                                .clickable { color = c }
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.NotificationsActive, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(t(persian, "یادآوری روزانه", "Daily reminder"), modifier = Modifier.weight(1f))
                    Switch(checked = reminder, onCheckedChange = { reminder = it })
                }
                if (reminder) {
                    TextButton(onClick = { showTime = true }) {
                        Icon(Icons.Outlined.Timer, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(DateFormatting.time(reminderMinutes, persian))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank(),
                onClick = {
                    onSave(
                        (initial ?: HabitEntity(name = name, color = color)).copy(
                            name = name.trim(),
                            description = description.trim(),
                            color = color,
                            targetPerDay = target.toIntOrNull()?.coerceAtLeast(1) ?: 1,
                            daysMask = if (mask == 0) 0b1111111 else mask,
                            reminderMinutes = if (reminder) reminderMinutes else null
                        )
                    )
                }
            ) { Text(t(persian, "ذخیره", "Save")) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(t(persian, "انصراف", "Cancel")) } }
    )

    if (showTime) {
        val picker = rememberTimePickerState(
            initialHour = reminderMinutes / 60,
            initialMinute = reminderMinutes % 60,
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { showTime = false },
            title = { Text(t(persian, "ساعت یادآوری", "Reminder time")) },
            text = { TimePicker(state = picker) },
            confirmButton = {
                TextButton(onClick = {
                    reminderMinutes = picker.hour * 60 + picker.minute
                    showTime = false
                }) { Text(t(persian, "تأیید", "OK")) }
            }
        )
    }
}
