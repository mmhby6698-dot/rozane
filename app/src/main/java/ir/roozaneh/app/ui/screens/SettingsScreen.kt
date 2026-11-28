package ir.roozaneh.app.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.roozaneh.app.BuildConfig
import ir.roozaneh.app.core.AppContainer
import ir.roozaneh.app.core.AppSettings
import ir.roozaneh.app.core.DateFormatting
import ir.roozaneh.app.data.local.AiModelEntity
import ir.roozaneh.app.ui.components.InfoBanner
import ir.roozaneh.app.ui.components.SectionTitle
import ir.roozaneh.app.ui.components.t
import ir.roozaneh.app.ui.vm.SettingsViewModel
import ir.roozaneh.app.ui.vm.containerViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SettingsScreen(container: AppContainer, settings: AppSettings, persian: Boolean) {
    val vm = containerViewModel(container) { SettingsViewModel(it) }
    val current by vm.settings.collectAsStateWithLifecycle()
    val providers by vm.providers.collectAsStateWithLifecycle()
    val models by vm.models.collectAsStateWithLifecycle()
    val message by vm.message.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var showPinDialog by remember { mutableStateOf(false) }
    var showDisablePin by remember { mutableStateOf(false) }
    var pinError by remember { mutableStateOf<String?>(null) }
    var showDigestTime by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri -> uri?.let(vm::exportBackup) }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> uri?.let(vm::importBackup) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        message?.let { text ->
            item { InfoBanner(text) }
        }

        item {
            SettingsCard(
                icon = Icons.Outlined.Palette,
                title = t(persian, "ظاهر", "Appearance")
            ) {
                Text(t(persian, "پوسته", "Theme"), style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("system" to t(persian, "سیستم", "System"),
                        "light" to t(persian, "روشن", "Light"),
                        "dark" to t(persian, "تیره", "Dark")).forEach { (value, label) ->
                        FilterChip(
                            selected = current.theme == value,
                            onClick = { vm.setTheme(value) },
                            label = { Text(label) }
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        t(persian, "رنگ پویا (Android 12+)", "Dynamic color (Android 12+)"),
                        modifier = Modifier.weight(1f)
                    )
                    Switch(checked = current.dynamicColor, onCheckedChange = vm::setDynamicColor)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(t(persian, "تقویم شمسی", "Jalali calendar"), modifier = Modifier.weight(1f))
                    Switch(checked = current.calendarJalali, onCheckedChange = vm::setCalendarJalali)
                }
            }
        }

        item {
            SettingsCard(
                icon = Icons.Outlined.Language,
                title = t(persian, "زبان", "Language")
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("fa" to "فارسی", "en" to "English", "system" to t(persian, "سیستم", "System"))
                        .forEach { (value, label) ->
                            FilterChip(
                                selected = current.language == value,
                                onClick = { vm.setLanguage(value) },
                                label = { Text(label) }
                            )
                        }
                }
            }
        }

        item {
            SettingsCard(
                icon = Icons.Outlined.Notifications,
                title = t(persian, "اعلان‌ها", "Notifications")
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(t(persian, "اعلان یادآوری", "Reminder notifications"), modifier = Modifier.weight(1f))
                    Switch(checked = current.notificationsEnabled, onCheckedChange = vm::setNotifications)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(t(persian, "خلاصه روزانه", "Daily digest"), modifier = Modifier.weight(1f))
                    Switch(checked = current.dailyDigestEnabled, onCheckedChange = vm::setDigest)
                }
                if (current.dailyDigestEnabled) {
                    TextButton(onClick = { showDigestTime = true }) {
                        Text(
                            t(persian, "ساعت خلاصه: ", "Digest time: ") +
                                DateFormatting.time(current.dailyDigestMinutes, persian)
                        )
                    }
                }
            }
        }

        item {
            SettingsCard(
                icon = Icons.Outlined.Lock,
                title = t(persian, "امنیت", "Security")
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(t(persian, "قفل با رمز", "PIN lock"))
                        Text(
                            t(
                                persian,
                                "رمز با PBKDF2 ذخیره می‌شود، نه به‌صورت متن ساده",
                                "PIN is stored as a PBKDF2 hash, never in plain text"
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = current.pinEnabled,
                        onCheckedChange = { enabled ->
                            if (enabled) showPinDialog = true else showDisablePin = true
                        }
                    )
                }
                if (current.pinEnabled) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(t(persian, "ورود با اثر انگشت", "Biometric unlock"), modifier = Modifier.weight(1f))
                        Switch(checked = current.biometricEnabled, onCheckedChange = vm::setBiometric)
                    }
                    TextButton(onClick = { showPinDialog = true }) {
                        Text(t(persian, "تغییر رمز", "Change PIN"))
                    }
                }
            }
        }

        item {
            SettingsCard(
                icon = Icons.Outlined.Psychology,
                title = t(persian, "پیش‌فرض‌های هوش مصنوعی", "AI defaults")
            ) {
                if (providers.isEmpty()) {
                    Text(
                        t(persian, "ابتدا در مرکز AI یک ارائه‌دهنده اضافه کن.", "Add a provider in the AI Hub first."),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    ModelSelector(
                        providers = providers.map { it.id to it.name },
                        models = models,
                        selectedProvider = current.defaultProviderId,
                        selectedModel = current.defaultModelId,
                        persian = persian,
                        onSelect = { providerId, modelId -> vm.setDefaultModel(providerId, modelId) }
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        t(persian, "مدل هر وظیفه", "Model per task"),
                        style = MaterialTheme.typography.labelMedium
                    )
                    models.forEach { model ->
                        ModelPurposeRow(
                            model = model,
                            persian = persian,
                            onPurpose = { purpose -> vm.setModelPurpose(model, purpose) }
                        )
                    }
                }
            }
        }

        item {
            SettingsCard(
                icon = Icons.Outlined.Backup,
                title = t(persian, "پشتیبان‌گیری", "Backup")
            ) {
                Text(
                    if (current.lastBackupAt > 0) {
                        t(persian, "آخرین پشتیبان: ", "Last backup: ") +
                            SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date(current.lastBackupAt))
                    } else {
                        t(persian, "هنوز پشتیبانی ساخته نشده است.", "No backup yet.")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = {
                        val name = "roozaneh-backup-${System.currentTimeMillis()}.json"
                        exportLauncher.launch(name)
                    }) {
                        Icon(Icons.Outlined.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(t(persian, "خروجی JSON", "Export JSON"))
                    }
                    TextButton(onClick = {
                        importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                    }) {
                        Icon(Icons.Outlined.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(t(persian, "بازیابی", "Restore"))
                    }
                }
                Text(
                    t(
                        persian,
                        "بازیابی اطلاعات را ادغام می‌کند و چیزی را پاک نمی‌کند. کلیدهای API در پشتیبان نیستند.",
                        "Restore merges data and never deletes. API keys are excluded from backups."
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            SettingsCard(
                icon = Icons.Outlined.Palette,
                title = t(persian, "درباره", "About")
            ) {
                Text(
                    "Roozaneh ${BuildConfig.VERSION_NAME}",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    t(
                        persian,
                        "کاملاً آفلاین؛ داده‌ها فقط روی همین دستگاه ذخیره می‌شوند.",
                        "Fully offline; data stays on this device."
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                TextButton(onClick = {
                    android.widget.Toast.makeText(
                        context,
                        t(
                            persian,
                            "ویجت را از صفحه اصلی گوشی اضافه کن",
                            "Add the widget from your home screen"
                        ),
                        android.widget.Toast.LENGTH_LONG
                    ).show()
                }) {
                    Text(t(persian, "ویجت امروز", "Today widget"))
                }
            }
        }
    }

    if (showPinDialog) {
        PinDialog(
            persian = persian,
            onDismiss = { showPinDialog = false },
            onSave = { pin, biometric ->
                vm.setPin(pin, biometric)
                showPinDialog = false
            }
        )
    }

    if (showDisablePin) {
        PinDialog(
            persian = persian,
            title = t(persian, "تأیید رمز فعلی", "Confirm current PIN"),
            onDismiss = { showDisablePin = false },
            onSave = { pin, _ ->
                if (vm.disablePin(pin)) {
                    showDisablePin = false
                    pinError = null
                } else {
                    pinError = t(persian, "رمز اشتباه است", "Wrong PIN")
                }
            },
            error = pinError
        )
    }

    if (showDigestTime) {
        DigestTimeDialog(
            initialMinutes = current.dailyDigestMinutes,
            persian = persian,
            onDismiss = { showDigestTime = false },
            onSave = {
                vm.setDigestMinutes(it)
                showDigestTime = false
            }
        )
    }
}

@Composable
private fun SettingsCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    content: @Composable () -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(title, style = MaterialTheme.typography.titleSmall)
            }
            content()
        }
    }
}

@Composable
private fun ModelSelector(
    providers: List<Pair<Long, String>>,
    models: List<AiModelEntity>,
    selectedProvider: Long?,
    selectedModel: Long?,
    persian: Boolean,
    onSelect: (Long, Long) -> Unit
) {
    var providerMenu by remember { mutableStateOf(false) }
    var modelMenu by remember { mutableStateOf(false) }
    val currentProvider = providers.firstOrNull { it.first == selectedProvider }?.second
    val available = models.filter { selectedProvider == null || it.providerId == selectedProvider }

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box {
            TextButton(onClick = { providerMenu = true }, modifier = Modifier.weight(1f)) {
                Text(currentProvider ?: t(persian, "ارائه‌دهنده", "Provider"))
            }
            DropdownMenu(expanded = providerMenu, onDismissRequest = { providerMenu = false }) {
                providers.forEach { (id, name) ->
                    DropdownMenuItem(
                        text = { Text(name) },
                        onClick = {
                            val firstModel = models.firstOrNull { it.providerId == id }
                            if (firstModel != null) onSelect(id, firstModel.id)
                            providerMenu = false
                        }
                    )
                }
            }
        }
        Box {
            TextButton(onClick = { modelMenu = true }) {
                Text(
                    models.firstOrNull { it.id == selectedModel }?.modelId
                        ?: t(persian, "مدل", "Model")
                )
            }
            DropdownMenu(expanded = modelMenu, onDismissRequest = { modelMenu = false }) {
                available.forEach { model ->
                    DropdownMenuItem(
                        text = { Text(model.modelId) },
                        onClick = {
                            onSelect(model.providerId, model.id)
                            modelMenu = false
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun ModelPurposeRow(model: AiModelEntity, persian: Boolean, onPurpose: (String) -> Unit) {
    var menu by remember { mutableStateOf(false) }
    val label = when (model.purpose) {
        "PLANNING" -> t(persian, "برنامه‌ریزی", "Planning")
        "EXTRACTION" -> t(persian, "استخراج", "Extraction")
        else -> t(persian, "عمومی", "General")
    }
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(model.modelId, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
        Box {
            TextButton(onClick = { menu = true }) { Text(label, style = MaterialTheme.typography.labelSmall) }
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                listOf("GENERAL", "PLANNING", "EXTRACTION").forEach { purpose ->
                    DropdownMenuItem(
                        text = { Text(purpose) },
                        onClick = {
                            onPurpose(purpose)
                            menu = false
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun PinDialog(
    persian: Boolean,
    title: String = t(persian, "تعیین رمز", "Set PIN"),
    error: String? = null,
    onDismiss: () -> Unit,
    onSave: (String, Boolean) -> Unit
) {
    var pin by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var biometric by remember { mutableStateOf(true) }
    var localError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = pin,
                    onValueChange = { pin = it.filter(Char::isDigit).take(8) },
                    label = { Text(t(persian, "رمز (۴ تا ۸ رقم)", "PIN (4-8 digits)")) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true
                )
                if (title == t(persian, "تعیین رمز", "Set PIN")) {
                    OutlinedTextField(
                        value = confirm,
                        onValueChange = { confirm = it.filter(Char::isDigit).take(8) },
                        label = { Text(t(persian, "تکرار رمز", "Repeat PIN")) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(t(persian, "فعال‌سازی اثر انگشت", "Enable biometric"), modifier = Modifier.weight(1f))
                        Switch(checked = biometric, onCheckedChange = { biometric = it })
                    }
                }
                (error ?: localError)?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (pin.length < 4) {
                    localError = t(persian, "رمز حداقل ۴ رقم باشد", "PIN must be at least 4 digits")
                } else if (title == t(persian, "تعیین رمز", "Set PIN") && pin != confirm) {
                    localError = t(persian, "رمزها یکسان نیستند", "PINs do not match")
                } else {
                    onSave(pin, biometric)
                }
            }) { Text(t(persian, "ذخیره", "Save")) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(t(persian, "انصراف", "Cancel")) } }
    )
}

@Composable
private fun DigestTimeDialog(
    initialMinutes: Int,
    persian: Boolean,
    onDismiss: () -> Unit,
    onSave: (Int) -> Unit
) {
    var hour by remember { mutableStateOf((initialMinutes / 60).toString()) }
    var minute by remember { mutableStateOf((initialMinutes % 60).toString()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(t(persian, "ساعت خلاصه روزانه", "Daily digest time")) },
        text = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = hour,
                    onValueChange = { hour = it.filter(Char::isDigit).take(2) },
                    label = { Text(t(persian, "ساعت", "Hour")) },
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = minute,
                    onValueChange = { minute = it.filter(Char::isDigit).take(2) },
                    label = { Text(t(persian, "دقیقه", "Minute")) },
                    modifier = Modifier.weight(1f)
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val h = hour.toIntOrNull()?.coerceIn(0, 23) ?: 8
                val m = minute.toIntOrNull()?.coerceIn(0, 59) ?: 0
                onSave(h * 60 + m)
            }) { Text(t(persian, "ذخیره", "Save")) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(t(persian, "انصراف", "Cancel")) } }
    )
}
