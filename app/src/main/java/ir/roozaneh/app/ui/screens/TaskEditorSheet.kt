package ir.roozaneh.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import ir.roozaneh.app.core.reminders.ReminderMath
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.roozaneh.app.core.AppContainer
import ir.roozaneh.app.core.AppSettings
import ir.roozaneh.app.core.DateFormatting
import ir.roozaneh.app.core.Jalali
import ir.roozaneh.app.data.local.ChecklistItemEntity
import ir.roozaneh.app.ui.components.ConfirmDialog
import ir.roozaneh.app.ui.components.SectionTitle
import ir.roozaneh.app.ui.components.priorityColor
import ir.roozaneh.app.ui.components.priorityLabel
import ir.roozaneh.app.ui.components.t
import ir.roozaneh.app.ui.vm.TaskEditorViewModel
import ir.roozaneh.app.ui.vm.containerViewModel
import kotlinx.coroutines.launch
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskEditorSheet(
    container: AppContainer,
    taskId: Long,
    presetDay: Long?,
    settings: AppSettings,
    persian: Boolean,
    onDismiss: () -> Unit,
    onSaved: (Long) -> Unit,
    presetProjectId: Long? = null,
    onOpenAiHub: () -> Unit = {}
) {
    val vm = containerViewModel(container, key = "editor-$taskId-${presetDay ?: 0}-${presetProjectId ?: 0}") {
        TaskEditorViewModel(it, taskId, presetDay, presetProjectId)
    }
    val state by vm.state.collectAsStateWithLifecycle()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showDate by remember { mutableStateOf(false) }
    var showTime by remember { mutableStateOf(false) }
    var showDelete by remember { mutableStateOf(false) }
    var checklistDraft by remember { mutableStateOf("") }
    var detailsOpen by remember { mutableStateOf(taskId != 0L) }
    var subtaskDraft by remember { mutableStateOf("") }
    var aiBreaking by remember { mutableStateOf(false) }
    var aiNeedSetup by remember { mutableStateOf(false) }
    var aiError by remember { mutableStateOf<String?>(null) }
    val aiScope = androidx.compose.runtime.rememberCoroutineScope()
    val requestReminderPermissions = ir.roozaneh.app.ui.components.rememberReminderPermissionRequester()

    LaunchedEffect(state.saved) {
        if (state.saved) onSaved(state.id)
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp)
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (taskId == 0L) t(persian, "کار جدید", "New task")
                    else t(persian, "ویرایش کار", "Edit task"),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f)
                )
                if (taskId != 0L && state.title.isNotBlank()) {
                    val ctx = androidx.compose.ui.platform.LocalContext.current
                    IconButton(onClick = {
                        ir.roozaneh.app.core.focus.FocusTimer.start(ctx, settings.focusMinutes, taskId, state.title)
                        ir.roozaneh.app.MainActivity.openFocusRequest.value = true
                        onDismiss()
                    }) {
                        Icon(Icons.Outlined.Timer, contentDescription = t(persian, "شروع تمرکز روی این کار", "Focus on this task"), tint = MaterialTheme.colorScheme.primary)
                    }
                }
                if (taskId != 0L) {
                    IconButton(onClick = { showDelete = true }) {
                        Icon(Icons.Outlined.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Outlined.Close, contentDescription = t(persian, "بستن", "Close"))
                }
            }

            OutlinedTextField(
                value = state.title,
                onValueChange = vm::setTitle,
                label = { Text(t(persian, "عنوان", "Title")) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                supportingText = if (taskId == 0L && state.title.isEmpty()) {
                    { Text(t(persian, "مثال: جلسه فردا ساعت ۵ عصر #کار !فوری", "e.g. meeting tomorrow 5pm #work !3")) }
                } else null
            )
            if (taskId == 0L) {
                SmartParsePreview(state.title, persian, settings.calendarJalali, onApply = vm::applySmartParse)
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AssistChip(onClick = { showDate = true }, leadingIcon = { Icon(Icons.Outlined.CalendarMonth, null, Modifier.size(16.dp)) },
                        label = { Text(state.dueDate?.let { DateFormatting.full(it, persian, settings.calendarJalali) } ?: t(persian, "تاریخ", "Date"), maxLines = 1) })
                    AssistChip(onClick = {
                        if (state.dueDate == null) vm.setDueDate(java.time.LocalDate.now().toEpochDay())
                        showTime = true
                    }, leadingIcon = { Icon(Icons.Outlined.Schedule, null, Modifier.size(16.dp)) },
                        label = { Text(state.dueMinutes?.let { DateFormatting.time(it, persian) } ?: t(persian, "ساعت", "Time")) })
                    AssistChip(onClick = { detailsOpen = true }, leadingIcon = { Icon(Icons.Outlined.Folder, null, Modifier.size(16.dp)) },
                        label = { Text(state.projects.firstOrNull { it.id == state.projectId }?.name ?: t(persian, "پروژه", "Project"), maxLines = 1) })
                }
                QuickTimePresetsRow(persian = persian) { day, minutes ->
                    vm.setDueDate(day)
                    vm.setTime(minutes)
                }
                InlinePriorityRow(
                    selectedPriority = state.priority,
                    persian = persian,
                    onSelect = vm::setPriority
                )
                TextButton(onClick = { detailsOpen = !detailsOpen }, modifier = Modifier.fillMaxWidth()) {
                    Icon(if (detailsOpen) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore, null)
                    Spacer(Modifier.width(6.dp))
                    Text(if (detailsOpen) t(persian, "بستن جزئیات", "Hide details") else t(persian, "جزئیات بیشتر", "More details"))
                }
            }
            if (taskId != 0L || detailsOpen) {
            OutlinedTextField(
                value = state.notes,
                onValueChange = vm::setNotes,
                label = { Text(t(persian, "توضیحات", "Notes")) },
                modifier = Modifier.fillMaxWidth(),
                minLines = 2,
                shape = RoundedCornerShape(14.dp)
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { showDate = true }, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Outlined.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        state.dueDate?.let { DateFormatting.full(it, persian, settings.calendarJalali) }
                            ?: t(persian, "بدون تاریخ", "No date"),
                        maxLines = 1
                    )
                }
                OutlinedButton(
                    onClick = { showTime = true },
                    enabled = state.dueDate != null
                ) {
                    Icon(Icons.Outlined.Schedule, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(state.dueMinutes?.let { DateFormatting.time(it, persian) } ?: "--:--")
                }
                if (state.dueMinutes != null) {
                    IconButton(onClick = { vm.setTime(null) }) {
                        Icon(Icons.Outlined.Close, contentDescription = t(persian, "حذف ساعت", "Clear time"), modifier = Modifier.size(18.dp))
                    }
                }
            }

            ProjectPicker(
                projects = state.projects.map { it.id to it.name },
                selectedId = state.projectId,
                persian = persian,
                onSelect = vm::setProject
            )

            SectionTitle(t(persian, "اولویت", "Priority"))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0, 1, 2, 3).forEach { p ->
                    FilterChip(
                        selected = state.priority == p,
                        onClick = { vm.setPriority(p) },
                        label = { Text(priorityLabel(p, persian), style = MaterialTheme.typography.labelMedium) },
                        leadingIcon = {
                            Box(
                                Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(priorityColor(p))
                            )
                        }
                    )
                }
            }

            TagPicker(
                tags = state.allTags,
                selected = state.tagIds,
                persian = persian,
                onToggle = vm::toggleTag,
                onCreate = vm::createTag
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.NotificationsActive, contentDescription = null)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        if (settings.alarmStyle == "alarm") t(persian, "آلارم زنگ‌دار", "Ringing alarm")
                        else t(persian, "یادآوری", "Reminder"),
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Text(
                        when {
                            state.dueDate == null -> t(persian, "اول تاریخ را انتخاب کن", "Pick a date first")
                            state.dueMinutes == null -> t(persian, "برای آلارم، ساعت را انتخاب کن", "Pick a time to get an alarm")
                            state.reminderAt != null -> t(persian, "زنگ: ", "Rings: ") +
                                DateFormatting.relativeDay(java.time.Instant.ofEpochMilli(state.reminderAt!!).atZone(java.time.ZoneId.systemDefault()).toLocalDate().toEpochDay(), persian) +
                                " " + DateFormatting.time(java.time.Instant.ofEpochMilli(state.reminderAt!!).atZone(java.time.ZoneId.systemDefault()).toLocalTime().let { it.hour * 60 + it.minute }, persian)
                            else -> t(persian, "خاموش", "Off")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = state.reminderEnabled,
                    onCheckedChange = { on ->
                        vm.setReminder(on)
                        if (on) {
                            requestReminderPermissions()
                            if (state.dueMinutes == null) showTime = true
                        }
                    },
                    enabled = state.dueDate != null
                )
            }
            if (state.reminderEnabled && state.dueMinutes != null) {
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ReminderMath.OFFSETS.forEach { offset ->
                        FilterChip(
                            selected = state.reminderOffset == offset,
                            onClick = { vm.setReminderOffset(offset) },
                            label = { Text(offsetLabel(offset, persian), style = MaterialTheme.typography.labelMedium) }
                        )
                    }
                }
            }
            if (state.reminderEnabled && state.reminderInPast) {
                Text(
                    t(persian, "⚠ این زمان گذشته است؛ آلارم زنگ نمی‌زند. تاریخ یا ساعت را تغییر بده.",
                        "⚠ This time has passed, so the alarm will not ring. Change the date or time."),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            RecurrenceRow(
                value = state.recurrence,
                persian = persian,
                onSelect = vm::setRecurrence
            )

            SectionTitle(
                t(persian, "چک‌لیست", "Checklist"),
                trailing = {
                    TextButton(
                        enabled = !aiBreaking && state.title.isNotBlank(),
                        onClick = {
                            aiError = null
                            aiNeedSetup = false
                            aiBreaking = true
                            aiScope.launch {
                                val sel = container.ai.selectionFor("PLANNING")
                                if (sel == null) {
                                    aiNeedSetup = true
                                    aiBreaking = false
                                    return@launch
                                }
                                val prompt = if (persian) {
                                    "کار: «${state.title}»\nاین کار را به ۳ تا ۵ زیرکار کوتاه، عملی و یک‌خطی به فارسی بشکن. فقط خود زیرکارها را در هر خط بنویس."
                                } else {
                                    "Task: “${state.title}”\nBreak this task into 3 to 5 short, actionable one-line subtasks. Return only the subtasks, one per line."
                                }
                                runCatching { container.ai.ask(prompt, purpose = "PLANNING") }
                                    .onSuccess { raw ->
                                        val items = parseAiSubtasks(raw)
                                        if (items.isEmpty()) {
                                            aiError = t(persian, "زیرکاری پیشنهاد نشد.", "No subtasks suggested.")
                                        } else {
                                            items.forEach { vm.addChecklist(it) }
                                        }
                                    }
                                    .onFailure { e ->
                                        aiError = e.message ?: t(persian, "خطا در ارتباط با هوش مصنوعی", "AI request failed")
                                    }
                                aiBreaking = false
                            }
                        }
                    ) {
                        Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            if (aiBreaking) t(persian, "در حال شکستن...", "Breaking...")
                            else ir.roozaneh.app.ui.components.UiStrings.breakIntoSubtasks(persian),
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            )
            if (aiNeedSetup) {
                androidx.compose.material3.Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = androidx.compose.material3.CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                    )
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            ir.roozaneh.app.ui.components.UiStrings.aiNotConfiguredTitle(persian),
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = { onDismiss(); onOpenAiHub() }) {
                            Text(ir.roozaneh.app.ui.components.UiStrings.openAiHub(persian))
                        }
                    }
                }
            }
            aiError?.let { err ->
                Text(err, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }
            state.checklist.forEach { item ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = item.done, onCheckedChange = { vm.toggleChecklist(item) })
                    Text(
                        item.text,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { vm.removeChecklist(item) }) {
                        Icon(Icons.Outlined.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = checklistDraft,
                    onValueChange = { checklistDraft = it },
                    label = { Text(t(persian, "افزودن مورد", "Add item")) },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )
                IconButton(
                    onClick = {
                        vm.addChecklist(checklistDraft)
                        checklistDraft = ""
                    },
                    enabled = checklistDraft.isNotBlank()
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                }
            }

            if (taskId != 0L) {
                SectionTitle(t(persian, "زیرکارها", "Subtasks"))
                state.subtasks.forEach { sub ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("•", color = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text(sub.title, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        Text(
                            if (sub.status == 1) "✓" else "",
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = subtaskDraft,
                        onValueChange = { subtaskDraft = it },
                        label = { Text(t(persian, "افزودن زیرکار", "Add subtask")) },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )
                    IconButton(
                        onClick = {
                            vm.addSubtask(subtaskDraft)
                            subtaskDraft = ""
                        },
                        enabled = subtaskDraft.isNotBlank()
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null)
                    }
                }
            }

            } // details

            Spacer(Modifier.height(4.dp))
            Button(
                onClick = vm::save,
                enabled = state.title.isNotBlank(),
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text(t(persian, "ذخیره", "Save"))
            }
        }
    }

    if (showDate) {
        TaskDateDialog(
            currentDay = state.dueDate,
            jalali = settings.calendarJalali,
            persian = persian,
            onDismiss = { showDate = false },
            onPick = { day ->
                vm.setDueDate(day)
                showDate = false
            }
        )
    }

    if (showTime) {
        val initial = state.dueMinutes ?: (9 * 60)
        val pickerState = rememberTimePickerState(
            initialHour = initial / 60,
            initialMinute = initial % 60,
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { showTime = false },
            title = { Text(t(persian, "ساعت", "Time")) },
            text = { TimePicker(state = pickerState) },
            confirmButton = {
                TextButton(onClick = {
                    vm.setTime(pickerState.hour * 60 + pickerState.minute)
                    showTime = false
                }) { Text(t(persian, "تأیید", "OK")) }
            },
            dismissButton = {
                TextButton(onClick = { showTime = false }) { Text(t(persian, "انصراف", "Cancel")) }
            }
        )
    }

    if (showDelete) {
        ConfirmDialog(
            title = t(persian, "حذف کار", "Delete task"),
            message = t(persian, "این کار و زیرکارهای آن حذف می‌شوند. ادامه می‌دهی؟", "This task and its subtasks will be deleted. Continue?"),
            confirmLabel = t(persian, "حذف", "Delete"),
            dismissLabel = t(persian, "انصراف", "Cancel"),
            onConfirm = vm::delete,
            onDismiss = { showDelete = false }
        )
    }
}

fun offsetLabel(offset: Int, persian: Boolean): String = when {
    offset == 0 -> t(persian, "سر وقت", "On time")
    offset % 1440 == 0 -> t(persian, "${ir.roozaneh.app.core.PersianText.number(offset / 1440, true)} روز قبل", "${offset / 1440}d before")
    offset % 60 == 0 -> t(persian, "${ir.roozaneh.app.core.PersianText.number(offset / 60, true)} ساعت قبل", "${offset / 60}h before")
    else -> t(persian, "${ir.roozaneh.app.core.PersianText.number(offset, true)} دقیقه قبل", "${offset}m before")
}

@Composable
private fun ProjectPicker(
    projects: List<Pair<Long, String>>,
    selectedId: Long?,
    persian: Boolean,
    onSelect: (Long?) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val selectedName = projects.firstOrNull { it.first == selectedId }?.second
    Box {
        OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) {
            Text(
                selectedName ?: t(persian, "بدون پروژه", "No project"),
                maxLines = 1
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text(t(persian, "بدون پروژه", "No project")) },
                onClick = {
                    onSelect(null)
                    expanded = false
                }
            )
            projects.forEach { (id, name) ->
                DropdownMenuItem(
                    text = { Text(name) },
                    onClick = {
                        onSelect(id)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
private fun RecurrenceRow(value: Int, persian: Boolean, onSelect: (Int) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val labels = listOf(
        t(persian, "بدون تکرار", "No repeat"),
        t(persian, "روزانه", "Daily"),
        t(persian, "هفتگی", "Weekly"),
        t(persian, "ماهانه", "Monthly"),
        t(persian, "سالانه", "Yearly")
    )
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Outlined.Repeat, contentDescription = null)
        Spacer(Modifier.width(10.dp))
        Text(t(persian, "تکرار", "Repeat"), modifier = Modifier.weight(1f))
        Box {
            AssistChip(
                onClick = { expanded = true },
                label = { Text(labels.getOrElse(value) { labels[0] }) }
            )
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                labels.forEachIndexed { index, label ->
                    DropdownMenuItem(
                        text = { Text(label) },
                        onClick = {
                            onSelect(index)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun TaskDateDialog(
    currentDay: Long?,
    jalali: Boolean,
    persian: Boolean,
    onDismiss: () -> Unit,
    onPick: (Long?) -> Unit
) = ir.roozaneh.app.ui.components.CalendarDatePickerDialog(currentDay, jalali, persian, onDismiss, onPick)


@Composable
private fun SmartParsePreview(title: String, persian: Boolean, jalali: Boolean, onApply: () -> Unit) {
    val parsed = remember(title) { ir.roozaneh.app.core.parse.QuickParser.parse(title, LocalDate.now().toEpochDay()) }
    if (!parsed.hasAnything) return
    val parts = buildList {
        parsed.dueDate?.let { add(if (kotlin.math.abs(it - LocalDate.now().toEpochDay()) <= 1) DateFormatting.relativeDay(it, persian) else DateFormatting.weekday(it, persian) + " " + DateFormatting.full(it, persian, jalali)) }
        parsed.dueMinutes?.let { add(DateFormatting.time(it, persian)) }
        parsed.priority?.let { add(priorityLabel(it, persian)) }
        parsed.recurrence?.let {
            add(when (it) { 1 -> t(persian, "هر روز", "daily"); 2 -> t(persian, "هر هفته", "weekly"); 3 -> t(persian, "هر ماه", "monthly"); else -> t(persian, "هر سال", "yearly") })
        }
        parsed.project?.let { add("@$it") }
        parsed.tags.forEach { add("#$it") }
    }
    androidx.compose.material3.Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.AutoAwesome, null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(8.dp))
            Text(parts.joinToString(" · "), style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
            TextButton(onClick = onApply) { Text(t(persian, "اعمال", "Apply")) }
        }
    }
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun TagPicker(
    tags: List<ir.roozaneh.app.data.local.TagEntity>,
    selected: Set<Long>,
    persian: Boolean,
    onToggle: (Long) -> Unit,
    onCreate: (String) -> Unit
) {
    var adding by remember { mutableStateOf(false) }
    var draft by remember { mutableStateOf("") }
    SectionTitle(t(persian, "برچسب‌ها", "Tags"))
    androidx.compose.foundation.layout.FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        tags.forEach { tag ->
            FilterChip(
                selected = tag.id in selected,
                onClick = { onToggle(tag.id) },
                label = { Text("#" + tag.name) },
                leadingIcon = {
                    Box(Modifier.size(8.dp).clip(CircleShape).background(androidx.compose.ui.graphics.Color(tag.color)))
                }
            )
        }
        androidx.compose.material3.AssistChip(
            onClick = { adding = !adding },
            label = { Text(t(persian, "+ برچسب جدید", "+ New tag")) }
        )
    }
    if (adding) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                singleLine = true,
                modifier = Modifier.weight(1f),
                placeholder = { Text(t(persian, "نام برچسب", "Tag name")) },
                shape = RoundedCornerShape(12.dp)
            )
            TextButton(
                onClick = { onCreate(draft); draft = ""; adding = false },
                enabled = draft.isNotBlank()
            ) { Text(t(persian, "افزودن", "Add")) }
        }
    }
}
