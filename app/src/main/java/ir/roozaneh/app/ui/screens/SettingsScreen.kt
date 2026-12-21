package ir.roozaneh.app.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.roozaneh.app.BuildConfig
import ir.roozaneh.app.core.AppContainer
import ir.roozaneh.app.core.AppSettings
import ir.roozaneh.app.core.DateFormatting
import ir.roozaneh.app.ui.components.InfoBanner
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
            SettingsCard(icon = Icons.Outlined.Palette, title = t(persian, "ظاهر", "Appearance")) {
                Text(t(persian, "سبک ظاهری", "Visual style"), style = MaterialTheme.typography.labelMedium)
                Spacer(Modifier.height(6.dp))
                ir.roozaneh.app.ui.theme.StylePicker(selected = current.uiStyle, persian = persian, onSelect = vm::setUiStyle)
                Spacer(Modifier.height(12.dp))
                Text(t(persian, "پوسته", "Theme"), style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        "system" to t(persian, "سیستم", "System"),
                        "light" to t(persian, "روشن", "Light"),
                        "dark" to t(persian, "تیره", "Dark")
                    ).forEach { (value, label) ->
                        FilterChip(
                            selected = current.theme == value,
                            onClick = { vm.setTheme(value) },
                            enabled = ir.roozaneh.app.ui.theme.UiStyle.of(current.uiStyle).forcedDark == null,
                            label = { Text(label) }
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(t(persian, "رنگ اصلی برنامه", "Accent color"), style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(6.dp))
                ir.roozaneh.app.ui.theme.AccentPicker(
                    selected = current.accent,
                    persian = persian,
                    enabled = !current.dynamicColor,
                    onSelect = vm::setAccent
                )
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(t(persian, "رنگ پویا (Android 12+)", "Dynamic color (Android 12+)"), modifier = Modifier.weight(1f))
                    Switch(checked = current.dynamicColor, onCheckedChange = vm::setDynamicColor)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(t(persian, "اعلان افزودن سریع", "Quick-add notification"))
                        Text(t(persian, "از نوار اعلان، کار بنویس و اضافه کن", "Add tasks right from the notification shade"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = current.quickAddNotification, onCheckedChange = vm::setQuickAddNotification)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(t(persian, "تقویم شمسی", "Jalali calendar"), modifier = Modifier.weight(1f))
                    Switch(checked = current.calendarJalali, onCheckedChange = vm::setCalendarJalali)
                }
            }
        }

        item {
            SettingsCard(icon = Icons.Outlined.Language, title = t(persian, "زبان", "Language")) {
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
            SettingsCard(icon = Icons.Outlined.Notifications, title = t(persian, "اعلان‌ها", "Notifications")) {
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
                        Text(t(persian, "ساعت خلاصه: ", "Digest time: ") + DateFormatting.time(current.dailyDigestMinutes, persian))
                    }
                }
            }
        }

        item {
            SettingsCard(icon = Icons.Outlined.Lock, title = t(persian, "امنیت", "Security")) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(t(persian, "قفل با رمز", "PIN lock"))
                        Text(
                            t(persian, "رمز با PBKDF2 ذخیره می‌شود، نه به‌صورت متن ساده", "PIN is stored as a PBKDF2 hash, never in plain text"),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = current.pinEnabled,
                        onCheckedChange = { enabled -> if (enabled) showPinDialog = true else showDisablePin = true }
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
            SettingsCard(icon = Icons.Outlined.Backup, title = t(persian, "پشتیبان‌گیری", "Backup")) {
                Text(
                    if (current.lastBackupAt > 0) {
                        t(persian, "آخرین پشتیبان: ", "Last backup: ") + SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date(current.lastBackupAt))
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
            }
        }

        item {
            SettingsCard(icon = Icons.Rounded.Info, title = t(persian, "درباره", "About")) {
                Text("Roozaneh ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.bodyMedium)
                Text(
                    t(persian, "کاملاً آفلاین؛ داده‌ها فقط روی همین دستگاه ذخیره می‌شوند.", "Fully offline; data stays on this device."),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                TextButton(onClick = {
                    android.widget.Toast.makeText(context, t(persian, "ویجت را از صفحه اصلی گوشی اضافه کن", "Add the widget from your home screen"), android.widget.Toast.LENGTH_LONG).show()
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
