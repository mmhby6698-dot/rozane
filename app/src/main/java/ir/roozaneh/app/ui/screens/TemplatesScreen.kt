package ir.roozaneh.app.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.PlaylistAdd
import androidx.compose.material.icons.outlined.SaveAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.roozaneh.app.core.AppContainer
import ir.roozaneh.app.data.local.TemplateEntity
import ir.roozaneh.app.ui.components.EmptyState
import ir.roozaneh.app.ui.components.t
import ir.roozaneh.app.ui.vm.TemplatesViewModel
import ir.roozaneh.app.ui.vm.containerViewModel
import java.time.LocalDate

@Composable
fun TemplatesScreen(container: AppContainer, persian: Boolean, onApplied: () -> Unit) {
    val vm = containerViewModel(container) { TemplatesViewModel(it) }
    val templates by vm.templates.collectAsStateWithLifecycle()
    val projects by vm.projects.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()

    var applyTarget by remember { mutableStateOf<TemplateEntity?>(null) }
    var result by remember { mutableStateOf<String?>(null) }
    var showSaveProject by remember { mutableStateOf(false) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { showSaveProject = true },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(Icons.Outlined.SaveAlt, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(t(persian, "ذخیره پروژه به‌عنوان قالب", "Save project as template"))
                }
            }
        }
        result?.let { text ->
            item {
                Text(
                    text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
        }
        if (templates.isEmpty()) {
            item {
                EmptyState(
                    icon = Icons.Outlined.PlaylistAdd,
                    title = t(persian, "قالبی نیست", "No templates"),
                    subtitle = t(persian, "قالب‌های آماده هنگام نصب اضافه می‌شوند.", "Starter templates ship with the app.")
                )
            }
        }
        items(templates, key = { it.id }) { template ->
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                template.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                template.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        AssistChip(
                            onClick = {},
                            label = {
                                Text(
                                    if (template.builtIn) t(persian, "آماده", "Built-in")
                                    else t(persian, "سفارشی", "Custom")
                                )
                            }
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { applyTarget = template },
                            enabled = !busy,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(t(persian, "استفاده", "Use"))
                        }
                        if (!template.builtIn) {
                            IconButton(onClick = { vm.delete(template) }) {
                                Icon(
                                    Icons.Outlined.Delete,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    val target = applyTarget
    if (target != null) {
        ApplyTemplateDialog(
            template = target,
            projects = projects.map { it.id to it.name },
            persian = persian,
            onDismiss = { applyTarget = null },
            onApply = { projectId, startDay ->
                vm.apply(target, startDay, projectId) { count ->
                    result = "✓ $count " + t(persian, "مورد ایجاد شد", "items created")
                    applyTarget = null
                    onApplied()
                }
            }
        )
    }

    if (showSaveProject) {
        SaveProjectDialog(
            projects = projects.map { it.id to it.name },
            persian = persian,
            onDismiss = { showSaveProject = false },
            onSave = { projectId, title ->
                vm.saveProjectAsTemplate(projectId, title) { ok ->
                    if (ok) result = "✓ " + t(persian, "قالب ذخیره شد", "Template saved")
                    showSaveProject = false
                }
            }
        )
    }
}

@Composable
private fun ApplyTemplateDialog(
    template: TemplateEntity,
    projects: List<Pair<Long, String>>,
    persian: Boolean,
    onDismiss: () -> Unit,
    onApply: (Long?, Long) -> Unit
) {
    var startDay by remember { mutableStateOf(LocalDate.now().toEpochDay()) }
    var projectId by remember { mutableStateOf<Long?>(null) }
    var projectMenu by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(template.title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    t(
                        persian,
                        "تاریخ شروع را انتخاب کن؛ موعد کارها نسبت به آن محاسبه می‌شود.",
                        "Pick a start date; task due dates are relative to it."
                    ),
                    style = MaterialTheme.typography.bodySmall
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AssistChip(
                        onClick = { startDay = LocalDate.now().toEpochDay() },
                        label = { Text(t(persian, "امروز", "Today")) }
                    )
                    AssistChip(
                        onClick = { startDay = LocalDate.now().toEpochDay() + 1 },
                        label = { Text(t(persian, "فردا", "Tomorrow")) }
                    )
                    AssistChip(
                        onClick = { startDay = LocalDate.now().toEpochDay() + 7 },
                        label = { Text(t(persian, "+۱ هفته", "+1 week")) }
                    )
                }
                Column {
                    TextButton(onClick = { projectMenu = true }) {
                        Text(
                            projects.firstOrNull { it.first == projectId }?.second
                                ?: t(persian, "پروژه‌ی قالب", "Template project")
                        )
                    }
                    DropdownMenu(expanded = projectMenu, onDismissRequest = { projectMenu = false }) {
                        DropdownMenuItem(
                            text = { Text(t(persian, "ساخت پروژه جدید", "Create new project")) },
                            onClick = {
                                projectId = null
                                projectMenu = false
                            }
                        )
                        projects.forEach { (id, name) ->
                            DropdownMenuItem(
                                text = { Text(name) },
                                onClick = {
                                    projectId = id
                                    projectMenu = false
                                }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onApply(projectId, startDay) }) {
                Text(t(persian, "ایجاد", "Create"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(t(persian, "انصراف", "Cancel")) }
        }
    )
}

@Composable
private fun SaveProjectDialog(
    projects: List<Pair<Long, String>>,
    persian: Boolean,
    onDismiss: () -> Unit,
    onSave: (Long, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var projectId by remember { mutableStateOf(projects.firstOrNull()?.first) }
    var menu by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(t(persian, "ذخیره به‌عنوان قالب", "Save as template")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(t(persian, "نام قالب", "Template name")) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                TextButton(onClick = { menu = true }) {
                    Text(
                        projects.firstOrNull { it.first == projectId }?.second
                            ?: t(persian, "انتخاب پروژه", "Choose project")
                    )
                }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    projects.forEach { (id, name) ->
                        DropdownMenuItem(
                            text = { Text(name) },
                            onClick = {
                                projectId = id
                                menu = false
                            }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = title.isNotBlank() && projectId != null,
                onClick = { projectId?.let { onSave(it, title.trim()) } }
            ) { Text(t(persian, "ذخیره", "Save")) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(t(persian, "انصراف", "Cancel")) } }
    )
}
