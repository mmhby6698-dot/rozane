package ir.roozaneh.app.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DriveFileMove
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.roozaneh.app.core.AppContainer
import ir.roozaneh.app.core.AppSettings
import ir.roozaneh.app.ui.components.ConfirmDialog
import ir.roozaneh.app.ui.components.EmptyState
import ir.roozaneh.app.ui.components.TaskCard
import ir.roozaneh.app.ui.components.priorityLabel
import ir.roozaneh.app.ui.components.t
import ir.roozaneh.app.ui.vm.TasksViewModel
import ir.roozaneh.app.ui.vm.containerViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TasksScreen(
    container: AppContainer,
    settings: AppSettings,
    persian: Boolean,
    onOpenTask: (Long) -> Unit,
    startOnHabits: Boolean = false,
    onPaneChange: (Boolean) -> Unit = {}
) {
    val vm = containerViewModel(container) { TasksViewModel(it) }
    val tasks by vm.visible.collectAsStateWithLifecycle()
    val projects by vm.projects.collectAsStateWithLifecycle()
    val tags by vm.tags.collectAsStateWithLifecycle()
    val filters by vm.filters.collectAsStateWithLifecycle()
    val selection by vm.selection.collectAsStateWithLifecycle()
    val archived by vm.archived.collectAsStateWithLifecycle()
    val projectMap = remember(projects) { projects.associateBy { it.id } }

    var showMove by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var showHabits by remember { mutableStateOf(startOnHabits) }
    LaunchedEffect(startOnHabits) { if (startOnHabits) showHabits = true }
    LaunchedEffect(showHabits) { onPaneChange(showHabits) }

    Column(Modifier.fillMaxSize()) {
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) {
            SegmentedButton(
                selected = !showHabits,
                onClick = { showHabits = false },
                shape = SegmentedButtonDefaults.itemShape(0, 2)
            ) { Text(t(persian, "کارها", "Tasks")) }
            SegmentedButton(
                selected = showHabits,
                onClick = { showHabits = true },
                shape = SegmentedButtonDefaults.itemShape(1, 2)
            ) { Text(t(persian, "عادت‌ها", "Habits")) }
        }
        if (showHabits) {
            HabitsScreen(container = container, persian = persian, modifier = Modifier.weight(1f).fillMaxWidth())
            return@Column
        }
        if (selection.isNotEmpty()) {
            Surface(color = MaterialTheme.colorScheme.primaryContainer) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${selection.size} " + t(persian, "انتخاب‌شده", "selected"),
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(start = 8.dp).weight(1f)
                    )
                    IconButton(onClick = { vm.completeSelected(true) }) {
                        Icon(Icons.Outlined.CheckCircle, contentDescription = t(persian, "انجام شد", "Done"))
                    }
                    IconButton(onClick = { vm.archiveSelected(true) }) {
                        Icon(Icons.Outlined.Archive, contentDescription = t(persian, "بایگانی", "Archive"))
                    }
                    Box {
                        IconButton(onClick = { showMove = true }) {
                            Icon(Icons.Outlined.DriveFileMove, contentDescription = t(persian, "انتقال", "Move"))
                        }
                        DropdownMenu(expanded = showMove, onDismissRequest = { showMove = false }) {
                            DropdownMenuItem(
                                text = { Text(t(persian, "بدون پروژه", "No project")) },
                                onClick = {
                                    vm.moveSelected(null)
                                    showMove = false
                                }
                            )
                            projects.forEach { p ->
                                DropdownMenuItem(
                                    text = { Text(p.name) },
                                    onClick = {
                                        vm.moveSelected(p.id)
                                        showMove = false
                                    }
                                )
                            }
                        }
                    }
                    IconButton(onClick = { confirmDelete = true }) {
                        Icon(Icons.Outlined.Delete, contentDescription = t(persian, "حذف", "Delete"))
                    }
                }
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                FilterChip(
                    selected = archived,
                    onClick = { vm.setArchivedMode(!archived) },
                    label = { Text(t(persian, "بایگانی", "Archive")) },
                    leadingIcon = {
                        Icon(
                            if (archived) Icons.Outlined.Unarchive else Icons.Outlined.Archive,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                )
            }
            if (!archived) {
                items(
                    listOf(
                        ir.roozaneh.app.ui.vm.SmartList.TODAY to t(persian, "امروز", "Today"),
                        ir.roozaneh.app.ui.vm.SmartList.OVERDUE to t(persian, "عقب‌افتاده", "Overdue"),
                        ir.roozaneh.app.ui.vm.SmartList.NEXT7 to t(persian, "۷ روز آینده", "Next 7 days"),
                        ir.roozaneh.app.ui.vm.SmartList.NO_DATE to t(persian, "بدون تاریخ", "No date"),
                        ir.roozaneh.app.ui.vm.SmartList.URGENT to t(persian, "فوری", "Urgent")
                    ),
                    key = { "smart-${it.first}" }
                ) { (list, label) ->
                    FilterChip(
                        selected = filters.smart == list,
                        onClick = { vm.setSmart(list) },
                        label = { Text(label) }
                    )
                }
                item {
                    FilterChip(
                        selected = filters.showCompleted,
                        onClick = { vm.setShowCompleted(!filters.showCompleted) },
                        label = { Text(t(persian, "نمایش انجام‌شده", "Show done")) }
                    )
                }
                item {
                    FilterChip(
                        selected = filters.projectId == null,
                        onClick = { vm.setProject(null) },
                        label = { Text(t(persian, "همه پروژه‌ها", "All projects")) }
                    )
                }
                items(projects, key = { it.id }) { p ->
                    FilterChip(
                        selected = filters.projectId == p.id,
                        onClick = { vm.setProject(if (filters.projectId == p.id) null else p.id) },
                        label = { Text(p.name) }
                    )
                }
                items(tags, key = { "tag-${it.id}" }) { tag ->
                    FilterChip(
                        selected = filters.tagId == tag.id,
                        onClick = { vm.setTag(tag.id) },
                        label = { Text("#" + tag.name) }
                    )
                }
                items(listOf(3, 2, 1), key = { "prio-$it" }) { p ->
                    FilterChip(
                        selected = filters.priority == p,
                        onClick = { vm.setPriority(if (filters.priority == p) null else p) },
                        label = { Text(priorityLabel(p, persian)) }
                    )
                }
            }
        }

        val hasActiveFilters = filters.projectId != null ||
            !filters.showCompleted || filters.priority != null || filters.smart != ir.roozaneh.app.ui.vm.SmartList.ALL || filters.tagId != null
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (archived) {
                    "${tasks.size} " + t(persian, "کار بایگانی‌شده", "archived tasks")
                } else {
                    "${tasks.size} " + t(persian, "کار", "tasks")
                },
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            if (hasActiveFilters) {
                TextButton(onClick = { vm.clearFilters() }) {
                    Text(t(persian, "پاک‌کردن فیلترها", "Clear filters"))
                }
            }
        }

        if (tasks.isEmpty()) {
            EmptyState(
                icon = Icons.Outlined.Inbox,
                title = if (archived) t(persian, "بایگانی خالی است", "Archive is empty")
                else t(persian, "کاری پیدا نشد", "No tasks found"),
                subtitle = t(
                    persian,
                    "فیلترها را تغییر بده یا یک کار تازه بساز.",
                    "Adjust the filters or create a new task."
                )
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 100.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(tasks, key = { it.task.id }) { item ->
                    val project = item.task.projectId?.let { projectMap[it] }
                    ir.roozaneh.app.ui.components.SwipeableTaskRow(
                        modifier = Modifier.animateItem(),
                        done = item.task.status == 1,
                        persian = persian,
                        enabled = selection.isEmpty(),
                        onToggle = { vm.toggleDone(item) },
                        onPostpone = { vm.postponeTask(item) }
                    ) {
                        TaskCard(
                            item = item,
                            persian = persian,
                            calendarJalali = settings.calendarJalali,
                            onClick = { onOpenTask(item.task.id) },
                            onToggle = { vm.toggleDone(item) },
                            onLongClick = { vm.toggleSelect(item.task.id) },
                            selected = item.task.id in selection,
                            selectionMode = selection.isNotEmpty(),
                            projectName = project?.name,
                            projectColor = project?.color
                        )
                    }
                }
                if (archived) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                            horizontalArrangement = Arrangement.Center
                        ) {
                            TextButton(onClick = { vm.archiveSelected(false) }, enabled = selection.isNotEmpty()) {
                                Text(t(persian, "بازگردانی انتخاب‌شده‌ها", "Restore selected"))
                            }
                        }
                    }
                }
            }
        }
    }

    if (confirmDelete) {
        ConfirmDialog(
            title = t(persian, "حذف کارها", "Delete tasks"),
            message = t(persian, "این کارها برای همیشه حذف می‌شوند. ادامه می‌دهی؟", "These tasks will be permanently deleted. Continue?"),
            confirmLabel = t(persian, "حذف", "Delete"),
            dismissLabel = t(persian, "انصراف", "Cancel"),
            onConfirm = { vm.deleteSelected() },
            onDismiss = { confirmDelete = false }
        )
    }
}
