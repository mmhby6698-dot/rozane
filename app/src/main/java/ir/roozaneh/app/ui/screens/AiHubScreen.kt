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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.Send
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Divider
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.roozaneh.app.core.AppContainer
import ir.roozaneh.app.data.ai.PlannedAction
import ir.roozaneh.app.ui.components.ConfirmDialog
import ir.roozaneh.app.ui.components.InfoBanner
import ir.roozaneh.app.ui.components.SectionTitle
import ir.roozaneh.app.ui.components.t
import ir.roozaneh.app.ui.theme.Mint
import ir.roozaneh.app.ui.theme.Violet
import ir.roozaneh.app.ui.vm.AiViewModel
import ir.roozaneh.app.ui.vm.containerViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiHubScreen(container: AppContainer, persian: Boolean) {
    val vm = containerViewModel(container) { AiViewModel(it) }
    val providers by vm.providers.collectAsStateWithLifecycle()
    val logs by vm.logs.collectAsStateWithLifecycle()
    val usage by vm.usage.collectAsStateWithLifecycle()
    val state by vm.state.collectAsStateWithLifecycle()
    val confirmedPlan = state.plan
    val plan = state.plan

    var showForm by remember { mutableStateOf(false) }
    var prompt by remember { mutableStateOf("") }
    var question by remember { mutableStateOf("") }
    var selectedActions by remember { mutableStateOf<Set<Int>>(emptySet()) }
    var confirmApply by remember { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<Long?>(null) }

    val applyActions: () -> Unit = {
        if (plan != null) {
            val actions = plan.actions.filterIndexed { index, _ -> index in selectedActions }
            vm.applyPlan(actions) {
                selectedActions = emptySet()
                prompt = ""
            }
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = Violet)
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            t(persian, "مرکز هوش مصنوعی", "AI Integration Hub"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            t(
                                persian,
                                "چند ارائه‌دهنده، چند مدل، کاملاً تحت کنترل تو",
                                "Multiple providers and models, fully under your control"
                            ),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }

        item {
            SectionTitle(
                text = t(persian, "ارائه‌دهنده‌ها", "Providers"),
                trailing = {
                    TextButton(onClick = {
                        vm.newProvider()
                        showForm = true
                    }) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text(t(persian, "افزودن", "Add"))
                    }
                }
            )
        }

        if (providers.isEmpty()) {
            item {
                InfoBanner(
                    t(
                        persian,
                        "هنوز ارائه‌دهنده‌ای اضافه نشده. کلید API را فقط خودت وارد می‌کنی و رمزنگاری‌شده در Keystore دستگاه ذخیره می‌شود.",
                        "No provider configured yet. You enter the API key; it is stored encrypted by the Android Keystore."
                    )
                )
            }
        }

        items(providers, key = { it.id }) { provider ->
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(Violet.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Outlined.Psychology, contentDescription = null, tint = Violet)
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(provider.name, style = MaterialTheme.typography.titleSmall)
                            Text(
                                provider.kind + " · " + provider.baseUrl,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                        if (provider.lastTestOk == true) {
                            Icon(Icons.Outlined.Check, contentDescription = null, tint = Mint)
                        }
                        IconButton(onClick = { deleteTarget = provider.id }) {
                            Icon(Icons.Outlined.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        provider.models.split(',').map { it.trim() }.filter { it.isNotEmpty() }
                            .take(3).forEach { model ->
                                AssistChip(onClick = {}, label = { Text(model, style = MaterialTheme.typography.labelSmall) })
                            }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { vm.testProviderById(provider.id) }) {
                            Icon(Icons.Outlined.Science, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(t(persian, "تست اتصال", "Test"))
                        }
                        OutlinedButton(onClick = {
                            vm.loadProvider(provider)
                            showForm = true
                        }) {
                            Icon(Icons.Outlined.Key, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(t(persian, "کلید و مدل", "Key & models"))
                        }
                    }
                }
            }
        }

        if (state.testResult != null) {
            item { InfoBanner(state.testResult!!) }
        }

        item {
            SectionTitle(t(persian, "دستیار برنامه‌ریزی", "Planning assistant"))
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = prompt,
                    onValueChange = { prompt = it },
                    label = {
                        Text(t(persian, "مثلاً: برای سفر هفته آینده چک‌لیست بساز", "e.g. build a checklist for next week's trip"))
                    },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )
                Button(
                    onClick = {
                        selectedActions = emptySet()
                        vm.generatePlan(prompt)
                    },
                    enabled = prompt.isNotBlank() && !state.planning,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    if (state.planning) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        Icon(Icons.Outlined.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(t(persian, "ساخت پیشنهاد", "Generate proposal"))
                }
            }
        }

        state.planError?.let { error ->
            item { InfoBanner("✗ $error", tint = MaterialTheme.colorScheme.error) }
        }

        val plan = state.plan
        if (plan != null) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(Modifier.padding(14.dp)) {
                        Text(
                            t(persian, "پیشنهاد تغییرات", "Proposed changes"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        if (plan.summary.isNotBlank()) {
                            Text(
                                plan.summary,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        plan.actions.forEachIndexed { index, action ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(
                                    checked = index in selectedActions,
                                    onCheckedChange = { checked ->
                                        selectedActions = if (checked) selectedActions + index
                                        else selectedActions - index
                                    }
                                )
                                Column(Modifier.weight(1f)) {
                                    Text(action.title, style = MaterialTheme.typography.bodyMedium)
                                    Text(
                                        labelForAction(action, persian),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { confirmApply = true },
                                enabled = selectedActions.isNotEmpty() && !state.applying,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            ) { Text(t(persian, "اعمال موارد انتخابی", "Apply selected")) }
                            OutlinedButton(onClick = vm::discardPlan) {
                                Text(t(persian, "رد", "Discard"))
                            }
                        }
                    }
                }
            }
            item {
                InfoBanner(
                    t(
                        persian,
                        "هیچ تغییری بدون تأیید تو اعمال نمی‌شود؛ AI به دیتابیس دسترسی مستقیم ندارد.",
                        "Nothing is written without your confirmation; the AI has no direct database access."
                    )
                )
            }
        }

        state.applyingResult?.let { result ->
            item { InfoBanner(result) }
        }

        item { SectionTitle(t(persian, "پرسش سریع", "Ask")) }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = question,
                    onValueChange = { question = it },
                    label = { Text(t(persian, "سؤال از دستیار", "Ask the assistant")) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                )
                IconButton(
                    onClick = { vm.ask(question) },
                    enabled = question.isNotBlank() && !state.asking
                ) {
                    Icon(Icons.Outlined.Send, contentDescription = null)
                }
            }
        }
        state.askAnswer?.let { answer ->
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Text(answer, modifier = Modifier.padding(14.dp), style = MaterialTheme.typography.bodyMedium)
                }
            }
        }

        if (usage.isNotEmpty()) {
            item { SectionTitle(t(persian, "مصرف", "Usage")) }
            items(usage, key = { "u-${it.providerName}" }) { row ->
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    Text(row.providerName, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                    Text(
                        "${row.calls} " + t(persian, "درخواست", "calls") +
                            if (row.failed > 0) " · ${row.failed} " + t(persian, "خطا", "errors") else "",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (logs.isNotEmpty()) {
            item {
                SectionTitle(
                    t(persian, "تاریخچه درخواست‌ها", "Request history"),
                    trailing = {
                        TextButton(onClick = vm::clearLogs) {
                            Text(t(persian, "پاک کردن", "Clear"))
                        }
                    }
                )
            }
            items(logs.take(15), key = { "log-${it.id}" }) { log ->
                Column(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                    Row {
                        Text(
                            log.providerName + " · " + log.modelId,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (log.status == "OK") Mint else MaterialTheme.colorScheme.error
                        )
                        Spacer(Modifier.weight(1f))
                        Text(
                            "${log.latencyMs} ms",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        log.promptPreview,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Divider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                }
            }
        }
    }

    if (showForm) {
        ProviderDialog(
            container = container,
            vm = vm,
            persian = persian,
            onDismiss = { showForm = false },
            onSaved = {
                showForm = false
                vm.refreshModels()
            }
        )
    }

    if (confirmApply && confirmedPlan != null) {
        val actions = confirmedPlan.actions.filterIndexed { index, _ -> index in selectedActions }
        ConfirmDialog(
            title = t(persian, "اعمال تغییرات", "Apply changes"),
            message = t(
                persian,
                "${actions.size} مورد ساخته می‌شود: " + actions.joinToString("، ") { it.title },
                "${actions.size} items will be created: " + actions.joinToString(", ") { action -> action.title }
            ),
            confirmLabel = t(persian, "تأیید و ساخت", "Confirm & create"),
            dismissLabel = t(persian, "انصراف", "Cancel"),
            destructive = false,
            onConfirm = applyActions,
            onDismiss = { confirmApply = false }
        )
    }

    val target = deleteTarget
    if (target != null) {
        ConfirmDialog(
            title = t(persian, "حذف ارائه‌دهنده", "Delete provider"),
            message = t(
                persian,
                "کلید ذخیره‌شده در Keystore هم حذف می‌شود.",
                "The API key stored in the Keystore is deleted too."
            ),
            confirmLabel = t(persian, "حذف", "Delete"),
            dismissLabel = t(persian, "انصراف", "Cancel"),
            onConfirm = { vm.deleteProvider(target) },
            onDismiss = { deleteTarget = null }
        )
    }
}

private fun labelForAction(action: PlannedAction, persian: Boolean): String {
    val type = when (action.type.uppercase()) {
        "CREATE_TASK" -> if (persian) "کار" else "Task"
        "CREATE_PROJECT" -> if (persian) "پروژه" else "Project"
        "CREATE_HABIT" -> if (persian) "عادت" else "Habit"
        "ADD_SUBTASK" -> if (persian) "زیرکار" else "Subtask"
        else -> action.type
    }
    val extra = buildList {
        action.dueDate?.let { add(it) }
        action.time?.let { add(it) }
        action.project?.let { add(if (persian) "پروژه: $it" else "project: $it") }
    }.joinToString(" · ")
    return if (extra.isBlank()) type else "$type · $extra"
}

@Composable
private fun ProviderDialog(
    container: AppContainer,
    vm: AiViewModel,
    persian: Boolean,
    onDismiss: () -> Unit,
    onSaved: () -> Unit
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val form = state.form
    var presetMenu by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (form.id == 0L) t(persian, "افزودن ارائه‌دهنده", "Add provider")
                else t(persian, "ویرایش ارائه‌دهنده", "Edit provider")
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Box {
                    OutlinedButton(onClick = { presetMenu = true }, modifier = Modifier.fillMaxWidth()) {
                        Text(form.name.ifBlank { t(persian, "انتخاب سرویس", "Choose service") })
                    }
                    DropdownMenu(expanded = presetMenu, onDismissRequest = { presetMenu = false }) {
                        vm.presets().forEach { preset ->
                            DropdownMenuItem(
                                text = { Text(preset.label) },
                                onClick = {
                                    vm.selectPreset(preset.kind)
                                    presetMenu = false
                                }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = form.name,
                    onValueChange = { v -> vm.editForm { it.copy(name = v) } },
                    label = { Text(t(persian, "نام", "Name")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = form.baseUrl,
                    onValueChange = { v -> vm.editForm { it.copy(baseUrl = v) } },
                    label = { Text(t(persian, "آدرس پایه API", "Base URL")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = form.models,
                    onValueChange = { v -> vm.editForm { it.copy(models = v) } },
                    label = { Text(t(persian, "مدل‌ها (با کاما جدا کن)", "Models (comma separated)")) },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = form.apiKey,
                    onValueChange = { v -> vm.editForm { it.copy(apiKey = v) } },
                    label = {
                        Text(
                            if (form.hasStoredKey) t(persian, "کلید ذخیره شده — برای تغییر وارد کن", "Key stored — enter to replace")
                            else t(persian, "کلید API", "API key")
                        )
                    },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    t(
                        persian,
                        "کلید فقط در حافظه امن دستگاه ذخیره می‌شود و در پشتیبان‌گیری قرار نمی‌گیرد.",
                        "The key is stored only in the device secure store and never in backups."
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = form.name.isNotBlank() && form.baseUrl.isNotBlank(),
                onClick = {
                    vm.saveProvider { id ->
                        if (id > 0) {
                            vm.loadProvider(
                                ir.roozaneh.app.data.local.AiProviderEntity(
                                    id = id,
                                    kind = form.kind,
                                    name = form.name,
                                    baseUrl = form.baseUrl,
                                    keyAlias = "provider_$id",
                                    models = form.models
                                )
                            )
                            onSaved()
                        }
                    }
                }
            ) { Text(t(persian, "ذخیره", "Save")) }
        },
        dismissButton = {
            Row {
                TextButton(onClick = { vm.testProvider() }) {
                    Text(t(persian, "تست", "Test"))
                }
                TextButton(onClick = onDismiss) { Text(t(persian, "بستن", "Close")) }
            }
        }
    )
}
