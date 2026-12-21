package ir.roozaneh.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ir.roozaneh.app.core.AppContainer
import ir.roozaneh.app.core.DateFormatting
import ir.roozaneh.app.data.local.TaskWithTags
import ir.roozaneh.app.ui.components.UiStrings
import ir.roozaneh.app.ui.components.priorityLabel
import ir.roozaneh.app.ui.components.t
import ir.roozaneh.app.ui.theme.Violet

/** Parses 3–5 clean subtask lines from an AI response, stripping bullets/numbering. */
internal fun parseAiSubtasks(raw: String): List<String> {
    return raw.lineSequence()
        .map { it.trim() }
        .filter { it.isNotBlank() }
        .map { line ->
            line
                .replace(Regex("""^[-•*▪▫]+\s*"""), "")
                .replace(Regex("""^\d+[.)\-:]\s*"""), "")
                .replace(Regex("""^[۰-۹]+[.)\-:]\s*"""), "")
                .trim()
        }
        .filter { it.length >= 2 }
        .distinct()
        .take(5)
        .toList()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DailyAiPlanSheet(
    container: AppContainer,
    todayTasks: List<TaskWithTags>,
    persian: Boolean,
    onOpenAiHub: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var loading by remember { mutableStateOf(true) }
    var configured by remember { mutableStateOf(true) }
    var planText by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var runKey by remember { mutableIntStateOf(0) }

    LaunchedEffect(runKey) {
        loading = true
        error = null
        planText = null
        val selection = container.ai.selectionFor("PLANNING")
        if (selection == null) {
            configured = false
            loading = false
            return@LaunchedEffect
        }
        configured = true
        val openTasks = todayTasks.filter { it.task.status == 0 }
        val taskListText = if (openTasks.isEmpty()) {
            if (persian) "هیچ کار بازی برای امروز ثبت نشده است." else "No open tasks scheduled for today."
        } else {
            openTasks.joinToString("\n") { item ->
                val time = item.task.dueMinutes?.let { " (${DateFormatting.time(it, persian)})" } ?: ""
                val prio = priorityLabel(item.task.priority, persian)
                "- ${item.task.title}$time [${prio}]"
            }
        }
        val prompt = if (persian) {
            "این فهرست کارهای امروز من است:\n$taskListText\n\n" +
                "لطفاً یک برنامهٔ کوتاه، واقع‌بینانه و اولویت‌بندی‌شده به فارسی برای امروز بچین (با زمان‌بندی پیشنهادی و یک نکتهٔ تمرکز)."
        } else {
            "Here are my open tasks for today:\n$taskListText\n\n" +
                "Please suggest a concise, realistic prioritized plan for today with suggested time blocks and one focus tip."
        }
        runCatching { container.ai.ask(prompt, purpose = "PLANNING") }
            .onSuccess { planText = it.trim() }
            .onFailure { error = it.message ?: t(persian, "خطا در ارتباط با هوش مصنوعی", "AI request failed") }
        loading = false
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = Violet)
                Spacer(Modifier.width(8.dp))
                Text(
                    UiStrings.planMyDay(persian),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Outlined.Close, contentDescription = UiStrings.close(persian))
                }
            }

            when {
                loading -> {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.5.dp)
                        Spacer(Modifier.width(12.dp))
                        Text(
                            t(persian, "در حال چیدن برنامهٔ امروز...", "Planning your day..."),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
                !configured -> {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                    ) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(UiStrings.aiNotConfiguredTitle(persian), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(UiStrings.aiNotConfiguredBody(persian), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.height(4.dp))
                            Button(
                                onClick = {
                                    onDismiss()
                                    onOpenAiHub()
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(UiStrings.openAiHub(persian))
                            }
                        }
                    }
                }
                error != null -> {
                    Text(error!!, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                    OutlinedButton(onClick = { runKey++ }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(UiStrings.retry(persian))
                    }
                }
                planText != null -> {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Text(
                            planText!!,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                    OutlinedButton(onClick = { runKey++ }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(t(persian, "چیدمان دوباره", "Regenerate plan"))
                    }
                }
            }
        }
    }
}
