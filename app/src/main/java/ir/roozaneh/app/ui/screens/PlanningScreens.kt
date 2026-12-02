package ir.roozaneh.app.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.roozaneh.app.core.AppContainer
import ir.roozaneh.app.core.DateFormatting
import ir.roozaneh.app.core.PersianText
import ir.roozaneh.app.core.stats.Planning
import ir.roozaneh.app.core.stats.Quadrant
import ir.roozaneh.app.data.local.TaskEntity
import ir.roozaneh.app.ui.components.ReorderableColumn
import ir.roozaneh.app.ui.components.priorityColor
import ir.roozaneh.app.ui.components.t
import ir.roozaneh.app.ui.theme.Amber
import ir.roozaneh.app.ui.theme.Coral
import ir.roozaneh.app.ui.theme.Mint
import ir.roozaneh.app.ui.theme.Violet
import kotlinx.coroutines.launch
import java.time.LocalDate

@Composable
private fun MiniTask(task: TaskEntity, persian: Boolean, accent: Color, onOpen: () -> Unit, onToggle: () -> Unit, trailing: @Composable () -> Unit = {}) {
    Card(
        onClick = onOpen,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(1.dp)
    ) {
        Row(Modifier.padding(horizontal = 6.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onToggle, modifier = Modifier.size(36.dp)) {
                Icon(
                    if (task.status == 1) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                    t(persian, "انجام شد", "Done"), tint = accent
                )
            }
            Column(Modifier.weight(1f)) {
                Text(task.title, maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium)
                task.dueDate?.let { Text(DateFormatting.relativeDay(it, persian), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
            trailing()
        }
    }
}

/** Eisenhower matrix: urgent (due within 2 days / overdue) × important (priority medium+). */
@Composable
fun MatrixScreen(container: AppContainer, persian: Boolean, onOpenTask: (Long) -> Unit) {
    val all by remember { container.tasks.observeAll() }.collectAsStateWithLifecycle(emptyList())
    val scope = rememberCoroutineScope()
    val today = LocalDate.now().toEpochDay()
    val open = all.map { it.task }.filter { it.parentId == null && it.status == 0 }
    val groups = open.groupBy { Planning.quadrant(it.priority, it.dueDate, today) }
    @Composable
    fun Quad(q: Quadrant, title: String, hint: String, color: Color, modifier: Modifier) {
        val items = groups[q].orEmpty()
        Column(
            modifier.clip(RoundedCornerShape(20.dp)).background(color.copy(alpha = 0.12f)).padding(10.dp).animateContentSize()
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(10.dp).clip(CircleShape).background(color))
                Spacer(Modifier.width(6.dp))
                Text(title, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                Text(PersianText.number(items.size, persian), style = MaterialTheme.typography.labelLarge, color = color)
            }
            Text(hint, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(6.dp))
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items.forEach { task ->
                    MiniTask(task, persian, color, { onOpenTask(task.id) }, { scope.launch { container.tasks.setDone(task, true) } })
                }
                if (items.isEmpty()) Text("—", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
    Column(Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Quad(Quadrant.DO_FIRST, t(persian, "انجام فوری", "Do first"), t(persian, "فوری و مهم", "Urgent & important"), Coral, Modifier.weight(1f).fillMaxSize())
            Quad(Quadrant.SCHEDULE, t(persian, "برنامه‌ریزی", "Schedule"), t(persian, "مهم، نه فوری", "Important, not urgent"), Violet, Modifier.weight(1f).fillMaxSize())
        }
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Quad(Quadrant.DELEGATE, t(persian, "واگذاری", "Delegate"), t(persian, "فوری، کم‌اهمیت", "Urgent, less important"), Amber, Modifier.weight(1f).fillMaxSize())
            Quad(Quadrant.ELIMINATE, t(persian, "حذف/بعداً", "Later / drop"), t(persian, "نه فوری، نه مهم", "Neither"), Mint, Modifier.weight(1f).fillMaxSize())
        }
    }
}

/** Kanban per project: To do / Doing / Done. Long-press and drag to reorder inside a column. */
@Composable
fun BoardScreen(container: AppContainer, persian: Boolean, onOpenTask: (Long) -> Unit) {
    val all by remember { container.tasks.observeAll() }.collectAsStateWithLifecycle(emptyList())
    val projects by remember { container.projects.observe() }.collectAsStateWithLifecycle(emptyList())
    val scope = rememberCoroutineScope()
    var projectId by rememberSaveable { mutableStateOf<Long?>(null) }
    val tasks = all.map { it.task }.filter { it.parentId == null && (projectId == null || it.projectId == projectId) }
        .sortedWith(compareBy({ it.sortOrder }, { it.createdAt }))
    val todo = tasks.filter { it.status == 0 && it.stage == 0 }
    val doing = tasks.filter { it.status == 0 && it.stage == 1 }
    val done = tasks.filter { it.status == 1 }.sortedByDescending { it.completedAt ?: 0 }.take(30)

    fun moveTo(task: TaskEntity, column: Int) = scope.launch {
        when (column) {
            0, 1 -> {
                if (task.status == 1) container.tasks.setDoneById(task.id, false)
                container.tasks.setStage(task.id, column)
            }
            2 -> container.tasks.setDone(task, true)
        }
    }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterChip(projectId == null, { projectId = null }, { Text(t(persian, "همه", "All")) })
            projects.forEach { p ->
                FilterChip(projectId == p.id, { projectId = p.id }, { Text(p.name) },
                    leadingIcon = { Box(Modifier.size(8.dp).clip(CircleShape).background(Color(p.color))) })
            }
        }
        Row(
            Modifier.fillMaxSize().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            listOf(
                Triple(t(persian, "انجام‌نشده", "To do"), todo, Violet),
                Triple(t(persian, "در حال انجام", "Doing"), doing, Amber),
                Triple(t(persian, "انجام‌شده", "Done"), done, Mint)
            ).forEachIndexed { col, (title, items, color) ->
                Column(
                    Modifier.width(280.dp).heightIn(min = 200.dp).clip(RoundedCornerShape(20.dp))
                        .background(color.copy(alpha = 0.10f)).padding(10.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(10.dp).clip(CircleShape).background(color))
                        Spacer(Modifier.width(6.dp))
                        Text(title, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Text(PersianText.number(items.size, persian), color = color, style = MaterialTheme.typography.labelLarge)
                    }
                    Spacer(Modifier.height(8.dp))
                    ReorderableColumn(
                        items = items,
                        key = { it.id },
                        onReorder = { ids -> scope.launch { container.tasks.reorder(ids) } }
                    ) { task, _ ->
                        MiniTask(
                            task, persian, priorityColor(task.priority), { onOpenTask(task.id) },
                            { moveTo(task, if (task.status == 1) 0 else 2) }
                        ) {
                            if (col > 0) IconButton(onClick = { moveTo(task, col - 1) }, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.AutoMirrored.Outlined.ArrowBack, t(persian, "ستون قبل", "Previous column"), Modifier.size(18.dp))
                            }
                            if (col < 2) IconButton(onClick = { moveTo(task, col + 1) }, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.AutoMirrored.Outlined.ArrowForward, t(persian, "ستون بعد", "Next column"), Modifier.size(18.dp))
                            }
                        }
                    }
                    if (items.isEmpty()) Text(t(persian, "خالی", "Empty"), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}
