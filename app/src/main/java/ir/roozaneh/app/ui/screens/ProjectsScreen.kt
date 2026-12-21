package ir.roozaneh.app.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.roozaneh.app.core.AppContainer
import ir.roozaneh.app.core.AppSettings
import ir.roozaneh.app.data.local.ProjectEntity
import ir.roozaneh.app.ui.components.ConfirmDialog
import ir.roozaneh.app.ui.components.EmptyState
import ir.roozaneh.app.ui.components.TaskCard
import ir.roozaneh.app.ui.components.t
import ir.roozaneh.app.ui.vm.ProjectsViewModel
import ir.roozaneh.app.ui.vm.containerViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import androidx.compose.runtime.collectAsState

private val palette = listOf(
    0xFF6C5CE7, 0xFF00B894, 0xFFF6B93B, 0xFFE05C5C, 0xFF0984E3, 0xFFE17055, 0xFFA29BFE
)

@Composable
fun ProjectsScreen(
    container: AppContainer,
    settings: AppSettings,
    persian: Boolean,
    onOpenTask: (Long) -> Unit,
    onNewTaskInProject: (Long) -> Unit
) {
    val vm = containerViewModel(container) { ProjectsViewModel(it) }
    val projects by vm.projects.collectAsStateWithLifecycle()
    val stats by vm.stats.collectAsStateWithLifecycle()
    val archived by vm.archived.collectAsStateWithLifecycle()

    var selected by remember { mutableStateOf<Long?>(null) }
    var editing by remember { mutableStateOf<ProjectEntity?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<Long?>(null) }

    val current = projects.firstOrNull { it.id == selected }

    if (current != null) {
        val projectTasks: List<ir.roozaneh.app.data.local.TaskWithTags> =
            remember(current.id) { container.tasks.observeByProject(current.id) }
                .collectAsState(initial = emptyList())
                .value
        Column(Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { selected = null }) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = t(persian, "بازگشت", "Back"))
                }
                Box(
                    Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(Color(current.color))
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    current.name,
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = { onNewTaskInProject(current.id) }) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Text(t(persian, "کار", "Task"))
                }
            }
            val stat = stats[current.id]
            if (stat != null && stat.total > 0) {
                Column(Modifier.padding(horizontal = 20.dp)) {
                    Text(
                        "${stat.done}/${stat.total} " + t(persian, "کار انجام شده", "tasks done"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { stat.done.toFloat() / stat.total.coerceAtLeast(1) },
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                        color = Color(current.color)
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            if (projectTasks.isEmpty()) {
                EmptyState(
                    icon = Icons.Outlined.FolderOpen,
                    title = t(persian, "این پروژه کاری ندارد", "No tasks in this project"),
                    subtitle = t(persian, "اولین کار را اضافه کن.", "Add the first task.")
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(projectTasks, key = { it.task.id }) { item ->
                        TaskCard(
                            item = item,
                            persian = persian,
                            calendarJalali = settings.calendarJalali,
                            onClick = { onOpenTask(item.task.id) },
                            onToggle = { vm.toggleTask(item) }
                        )
                    }
                }
            }
        }
    } else {
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Button(
                    onClick = {
                        editing = null
                        showEditor = true
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(t(persian, "پروژه جدید", "New project"))
                }
            }
            if (projects.isEmpty()) {
                item {
                    EmptyState(
                        icon = Icons.Outlined.FolderOpen,
                        title = t(persian, "هنوز پروژه‌ای نیست", "No projects yet"),
                        subtitle = t(
                            persian,
                            "کارها را در پروژه‌ها دسته‌بندی کن تا تمرکز بهتری داشته باشی.",
                            "Group tasks into projects to stay focused."
                        )
                    )
                }
            }
            items(projects, key = { it.id }) { project ->
                val stat = stats[project.id]
                ProjectCard(
                    project = project,
                    done = stat?.done ?: 0,
                    total = stat?.total ?: 0,
                    overdue = stat?.overdue ?: 0,
                    persian = persian,
                    onClick = { selected = project.id },
                    onEdit = {
                        editing = project
                        showEditor = true
                    },
                    onArchive = { vm.archive(project.id, true) },
                    onDelete = { deleteTarget = project.id }
                )
            }
            if (archived.isNotEmpty()) {
                item {
                    Text(
                        t(persian, "بایگانی پروژه‌ها", "Archived projects"),
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.padding(top = 12.dp)
                    )
                }
                items(archived, key = { "arch-${it.id}" }) { project ->
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Row(
                            Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(project.name, modifier = Modifier.weight(1f))
                            TextButton(onClick = { vm.archive(project.id, false) }) {
                                Text(t(persian, "بازگردانی", "Restore"))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditor) {
        ProjectEditorDialog(
            initial = editing,
            persian = persian,
            onDismiss = { showEditor = false },
            onSave = {
                vm.save(it)
                showEditor = false
            }
        )
    }

    val target = deleteTarget
    if (target != null) {
        ConfirmDialog(
            title = t(persian, "حذف پروژه", "Delete project"),
            message = t(
                persian,
                "پروژه حذف می‌شود اما کارهای آن باقی می‌مانند و بدون پروژه می‌شوند.",
                "The project is removed; its tasks stay and become unassigned."
            ),
            confirmLabel = t(persian, "حذف", "Delete"),
            dismissLabel = t(persian, "انصراف", "Cancel"),
            onConfirm = { vm.delete(target) },
            onDismiss = { deleteTarget = null }
        )
    }
}

@Composable
private fun ProjectCard(
    project: ProjectEntity,
    done: Int,
    total: Int,
    overdue: Int,
    persian: Boolean,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onArchive: () -> Unit,
    onDelete: () -> Unit
) {
    var menu by remember { mutableStateOf(false) }
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(project.color).copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Outlined.FolderOpen, contentDescription = null, tint = Color(project.color))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(project.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                if (project.description.isNotBlank()) {
                    Text(
                        project.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "$done/$total " + t(persian, "کار", "tasks") +
                        if (overdue > 0) " · $overdue " + t(persian, "عقب‌افتاده", "overdue") else "",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (overdue > 0) MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (total > 0) {
                    Spacer(Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { done.toFloat() / total },
                        modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)),
                        color = Color(project.color)
                    )
                }
            }
            Box {
                IconButton(onClick = { menu = true }) {
                    Icon(Icons.Outlined.MoreVert, contentDescription = t(persian, "گزینه‌های پروژه", "Project options"))
                }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(
                        text = { Text(t(persian, "ویرایش", "Edit")) },
                        leadingIcon = { Icon(Icons.Outlined.Edit, contentDescription = null) },
                        onClick = {
                            menu = false
                            onEdit()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(t(persian, "بایگانی", "Archive")) },
                        onClick = {
                            menu = false
                            onArchive()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(t(persian, "حذف", "Delete"), color = MaterialTheme.colorScheme.error) },
                        leadingIcon = { Icon(Icons.Outlined.Delete, contentDescription = null) },
                        onClick = {
                            menu = false
                            onDelete()
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun ProjectEditorDialog(
    initial: ProjectEntity?,
    persian: Boolean,
    onDismiss: () -> Unit,
    onSave: (ProjectEntity) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var description by remember { mutableStateOf(initial?.description.orEmpty()) }
    var color by remember { mutableStateOf(initial?.color ?: palette.first()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (initial == null) t(persian, "پروژه جدید", "New project")
                else t(persian, "ویرایش پروژه", "Edit project")
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(t(persian, "نام پروژه", "Project name")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text(t(persian, "توضیح", "Description")) },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(t(persian, "رنگ", "Color"), style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    palette.forEach { c ->
                        Box(
                            Modifier
                                .size(if (color == c) 30.dp else 24.dp)
                                .clip(CircleShape)
                                .background(Color(c))
                                .clickable { color = c }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank(),
                onClick = {
                    onSave(
                        (initial ?: ProjectEntity(name = name)).copy(
                            name = name.trim(),
                            description = description.trim(),
                            color = color
                        )
                    )
                }
            ) { Text(t(persian, "ذخیره", "Save")) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(t(persian, "انصراف", "Cancel")) } }
    )
}
