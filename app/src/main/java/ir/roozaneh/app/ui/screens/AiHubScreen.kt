package ir.roozaneh.app.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.roozaneh.app.core.AppContainer
import ir.roozaneh.app.ui.components.InfoBanner
import ir.roozaneh.app.ui.components.SectionTitle
import ir.roozaneh.app.ui.components.t
import ir.roozaneh.app.ui.vm.AiViewModel
import ir.roozaneh.app.ui.vm.containerViewModel

/**
 * Real AI hub: the user brings their own API key (stored only in EncryptedSharedPreferences
 * on the device), tests the connection, then asks for a plan. Proposed actions are shown as a
 * checklist and nothing is written until the user taps "Apply selected".
 */
@Composable
fun AiHubScreen(container: AppContainer, persian: Boolean) {
    val vm = containerViewModel(container) { AiViewModel(it) }
    val providers by vm.providers.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableIntStateOf(0) }
    Column {
        TabRow(selectedTabIndex = tab) {
            Tab(tab == 0, { tab = 0 }, text = { Text(t(persian, "دستیار", "Assistant")) })
            Tab(tab == 1, { tab = 1 }, text = { Text(t(persian, "سرویس‌ها و کلیدها", "Providers & keys")) })
        }
        if (tab == 0) AssistantTab(vm, persian, hasProvider = providers.isNotEmpty(), onSetup = { tab = 1 })
        else ProvidersTab(vm, persian)
    }
}

@Composable
private fun AssistantTab(vm: AiViewModel, persian: Boolean, hasProvider: Boolean, onSetup: () -> Unit) {
    val state by vm.state.collectAsStateWithLifecycle()
    var prompt by rememberSaveable { mutableStateOf("") }
    var selected by remember(state.plan) { mutableStateOf(state.plan?.actions?.indices?.filter { state.plan!!.actions[it].isSupported }?.toSet() ?: emptySet()) }
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (!hasProvider) {
            item {
                InfoBanner(
                    t(persian, "برای استفاده، یک سرویس هوش مصنوعی و کلید API خودت را اضافه کن. کلید فقط روی همین دستگاه و رمزنگاری‌شده ذخیره می‌شود.",
                        "Add an AI provider with your own API key first. The key is stored encrypted on this device only."),
                )
                Spacer(Modifier.height(8.dp))
                Button(onClick = onSetup) { Text(t(persian, "افزودن سرویس", "Add provider")) }
            }
        }
        item {
            OutlinedTextField(
                value = prompt,
                onValueChange = { prompt = it },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3,
                shape = RoundedCornerShape(16.dp),
                label = { Text(t(persian, "چه کاری داری؟", "What do you need?")) },
                placeholder = { Text(t(persian, "مثلاً: برای آمادگی امتحان ریاضی تا جمعه برنامه بریز", "e.g. plan my week to prepare for Friday's exam")) }
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { vm.generatePlan(prompt) }, enabled = hasProvider && prompt.isNotBlank() && !state.planning) {
                    Icon(Icons.Outlined.AutoAwesome, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp))
                    Text(t(persian, "پیشنهاد برنامه", "Suggest a plan"))
                }
                OutlinedButton(onClick = { vm.ask(prompt) }, enabled = hasProvider && prompt.isNotBlank() && !state.asking) {
                    Text(t(persian, "فقط بپرس", "Just ask"))
                }
            }
        }
        if (state.planning || state.asking || state.applying) item { CircularProgressIndicator() }
        state.planError?.let { err -> item { Text("✗ $err", color = MaterialTheme.colorScheme.error) } }
        state.askAnswer?.let { answer ->
            item {
                Card(shape = RoundedCornerShape(18.dp)) { Text(answer, Modifier.padding(16.dp)) }
            }
        }
        state.plan?.let { plan ->
            item {
                SectionTitle(t(persian, "پیشنهاد (هنوز چیزی ذخیره نشده)", "Proposal (nothing saved yet)"))
                if (plan.summary.isNotBlank()) Text(plan.summary, style = MaterialTheme.typography.bodyMedium)
            }
            items(plan.actions.indices.toList()) { i ->
                val a = plan.actions[i]
                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = i in selected,
                            enabled = a.isSupported,
                            onCheckedChange = { selected = if (it) selected + i else selected - i }
                        )
                        Column(Modifier.weight(1f)) {
                            Text(a.title, fontWeight = FontWeight.Medium)
                            val meta = listOfNotNull(
                                a.type.lowercase().replace('_', ' '),
                                a.project?.let { "@$it" },
                                a.dueDate, a.time,
                                a.subtasks.takeIf { it.isNotEmpty() }?.let { t(persian, "${it.size} زیرکار", "${it.size} subtasks") }
                            ).joinToString(" · ")
                            Text(meta, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { vm.applyPlan(selected.sorted().map { plan.actions[it] }) { prompt = "" } },
                        enabled = selected.isNotEmpty() && !state.applying
                    ) { Text(t(persian, "اعمال موارد انتخاب‌شده", "Apply selected")) }
                    TextButton(onClick = vm::discardPlan) { Text(t(persian, "رد کردن", "Discard")) }
                }
            }
        }
        state.applyingResult?.let { r -> item { Text(r, color = MaterialTheme.colorScheme.primary) } }
    }
}

@Composable
private fun ProvidersTab(vm: AiViewModel, persian: Boolean) {
    val state by vm.state.collectAsStateWithLifecycle()
    val providers by vm.providers.collectAsStateWithLifecycle()
    val form = state.form
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { SectionTitle(t(persian, "سرویس‌های ذخیره‌شده", "Saved providers")) }
        if (providers.isEmpty()) item { Text(t(persian, "هنوز سرویسی اضافه نشده.", "No providers yet."), color = MaterialTheme.colorScheme.onSurfaceVariant) }
        items(providers, key = { it.id }) { p ->
            val models = state.models.filter { it.providerId == p.id }
            Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.animateContentSize()) {
                Column(Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(p.name, fontWeight = FontWeight.SemiBold)
                            Text(p.baseUrl, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                        }
                        TextButton(onClick = { vm.loadProvider(p) }) { Text(t(persian, "ویرایش", "Edit")) }
                        IconButton(onClick = { vm.deleteProvider(p.id) }) { Icon(Icons.Outlined.Delete, t(persian, "حذف", "Delete"), tint = MaterialTheme.colorScheme.error) }
                    }
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        models.forEach { m ->
                            val isDefault = state.defaultModelId == m.id
                            FilterChip(
                                selected = isDefault,
                                onClick = { vm.setDefault(p.id, m.id) },
                                label = { Text(m.modelId) },
                                leadingIcon = { Icon(if (isDefault) Icons.Outlined.Star else Icons.Outlined.StarBorder, null, Modifier.size(16.dp)) }
                            )
                        }
                    }
                    OutlinedButton(onClick = { vm.testProviderById(p.id, models.firstOrNull { it.id == state.defaultModelId }?.modelId) }, enabled = !state.testing) {
                        Icon(Icons.Outlined.CheckCircle, null, Modifier.size(16.dp)); Spacer(Modifier.width(6.dp))
                        Text(t(persian, "تست اتصال", "Test connection"))
                    }
                }
            }
        }
        item {
            SectionTitle(if (form.id == 0L) t(persian, "افزودن سرویس", "Add provider") else t(persian, "ویرایش سرویس", "Edit provider"))
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                vm.presets().forEach { p -> FilterChip(form.kind == p.kind, { vm.selectPreset(p.kind) }, { Text(p.label) }) }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(form.name, { v -> vm.editForm { it.copy(name = v) } }, Modifier.fillMaxWidth(), label = { Text(t(persian, "نام", "Name")) }, singleLine = true)
                OutlinedTextField(form.baseUrl, { v -> vm.editForm { it.copy(baseUrl = v) } }, Modifier.fillMaxWidth(), label = { Text("Base URL") }, singleLine = true)
                OutlinedTextField(form.models, { v -> vm.editForm { it.copy(models = v) } }, Modifier.fillMaxWidth(), label = { Text(t(persian, "مدل‌ها (با کاما)", "Models (comma separated)")) }, singleLine = true)
                OutlinedTextField(
                    form.apiKey, { v -> vm.editForm { it.copy(apiKey = v) } }, Modifier.fillMaxWidth(),
                    label = { Text(if (form.hasStoredKey) t(persian, "کلید API (ذخیره شده — برای تغییر وارد کن)", "API key (saved — type to replace)") else t(persian, "کلید API", "API key")) },
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Outlined.Key, null) },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
                )
                Text(
                    t(persian, "کلید فقط روی این دستگاه و به‌صورت رمزنگاری‌شده نگه داشته می‌شود و مستقیم به همان سرویس فرستاده می‌شود.",
                        "Your key stays encrypted on this device and is sent only to that provider."),
                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { vm.saveProvider { } }, enabled = form.name.isNotBlank() && form.baseUrl.isNotBlank()) { Text(t(persian, "ذخیره", "Save")) }
                    OutlinedButton(onClick = vm::testProvider, enabled = form.id != 0L && !state.testing) { Text(t(persian, "تست", "Test")) }
                    if (form.id != 0L) TextButton(onClick = vm::newProvider) { Text(t(persian, "جدید", "New")) }
                }
                if (state.testing) CircularProgressIndicator(Modifier.size(24.dp))
                state.testResult?.let { Text(it, color = if (it.startsWith("✗")) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary) }
            }
        }
    }
}
