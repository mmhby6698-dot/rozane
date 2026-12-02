package ir.roozaneh.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.BatteryAlert
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.roozaneh.app.core.AppContainer
import ir.roozaneh.app.core.AppSettings
import ir.roozaneh.app.core.DateFormatting
import ir.roozaneh.app.core.PersianText
import ir.roozaneh.app.core.reminders.ReminderHealth
import ir.roozaneh.app.core.reminders.ReminderSettingsIntents
import ir.roozaneh.app.ui.components.EmptyState
import ir.roozaneh.app.ui.components.SectionTitle
import ir.roozaneh.app.ui.components.rememberReminderPermissionRequester
import ir.roozaneh.app.ui.components.t
import ir.roozaneh.app.ui.theme.Coral
import ir.roozaneh.app.ui.theme.Mint
import ir.roozaneh.app.ui.vm.RemindersViewModel
import ir.roozaneh.app.ui.vm.SettingsViewModel
import ir.roozaneh.app.ui.vm.containerViewModel
import java.time.Instant
import java.time.ZoneId

/** Alarm health check: shows every reason an alarm might not ring, with a one-tap fix. */
@Composable
fun RemindersScreen(container: AppContainer, settings: AppSettings, persian: Boolean) {
    val vm = containerViewModel(container) { RemindersViewModel(it) }
    val settingsVm = containerViewModel(container) { SettingsViewModel(it) }
    val upcoming by vm.upcoming.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var health by remember { mutableStateOf(ReminderHealth.check(context)) }
    var testScheduled by remember { mutableStateOf(false) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        health = ReminderHealth.check(context)
        vm.refresh()
    }
    val requestPermission = rememberReminderPermissionRequester { health = ReminderHealth.check(context) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (health.allGood) Mint.copy(alpha = 0.18f) else Coral.copy(alpha = 0.16f)
                )
            ) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        if (health.allGood) Icons.Outlined.CheckCircle else Icons.Outlined.ErrorOutline,
                        contentDescription = null,
                        tint = if (health.allGood) Mint else Coral,
                        modifier = Modifier.size(36.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            if (health.allGood) t(persian, "آلارم‌ها آماده‌اند", "Alarms are ready")
                            else t(persian, "چند مورد جلوی زنگ آلارم را می‌گیرد", "Something may stop alarms from ringing"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            t(persian, "موارد قرمز را با یک لمس درست کن، سپس آلارم آزمایشی بزن.",
                                "Fix the red items with one tap, then run a test alarm."),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }

        item { SectionTitle(t(persian, "وضعیت", "Status")) }
        item {
            HealthRow(
                Icons.Outlined.Notifications, persian,
                t(persian, "اجازه اعلان", "Notification permission"),
                t(persian, "بدون این اجازه هیچ آلارمی نمایش داده نمی‌شود.", "Without it no alarm can be shown."),
                ok = health.notificationsAllowed,
                onFix = {
                    requestPermission()
                    if (!ir.roozaneh.app.ui.components.hasNotificationPermission(context) ||
                        android.os.Build.VERSION.SDK_INT < 33
                    ) ReminderSettingsIntents.launchFirst(context, listOf(ReminderSettingsIntents.appNotifications(context)))
                }
            )
        }
        item {
            HealthRow(
                Icons.Outlined.VolumeUp, persian,
                t(persian, "صدای آلارم (نه اعلان)", "Alarm volume (not notification)"),
                t(persian, "روی سامسونگ معمولاً صدای اعلان صفر است؛ زنگ از صدای «هشدار/آلارم» پخش می‌شود. آن را بالا ببر و آلارم آزمایشی را دوباره بزن.",
                    "On Samsung, notification volume is often muted. The ring uses Alarm volume — turn that up and run the test again."),
                ok = health.alarmVolumeOn,
                onFix = { ReminderSettingsIntents.launchFirst(context, listOf(ReminderSettingsIntents.soundSettings(context))) }
            )
        }
        item {
            HealthRow(
                Icons.Outlined.Alarm, persian,
                t(persian, "کانال آلارم روشن", "Alarm channel enabled"),
                t(persian, "اگر کانال «آلارم کارها» خاموش یا بی‌صدا باشد، زنگ نمی‌زند.", "If the “Task alarms” channel is off or silent it won't ring."),
                ok = health.alarmChannelOn,
                onFix = { ReminderSettingsIntents.launchFirst(context, listOf(ReminderSettingsIntents.alarmChannel(context))) }
            )
        }
        item {
            HealthRow(
                Icons.Outlined.Timer, persian,
                t(persian, "آلارم دقیق", "Exact alarms"),
                t(persian, "بدون آن، اندروید ممکن است آلارم را چند دقیقه تا چند ساعت عقب بیندازد.", "Without it Android may delay alarms by minutes or hours."),
                ok = health.exactAlarms,
                onFix = {
                    container.reminders.exactAlarmSettingsIntent()?.let {
                        ReminderSettingsIntents.launchFirst(context, listOf(it))
                    }
                }
            )
        }
        item {
            HealthRow(
                Icons.Outlined.Fullscreen, persian,
                t(persian, "صفحه تمام‌صفحه آلارم", "Full-screen alarm"),
                t(persian, "برای نمایش آلارم روی صفحه قفل (اندروید ۱۴ به بعد).", "Shows the alarm over the lock screen (Android 14+)."),
                ok = health.fullScreen,
                onFix = { ReminderSettingsIntents.fullScreen(context)?.let { ReminderSettingsIntents.launchFirst(context, listOf(it)) } }
            )
        }
        item {
            HealthRow(
                Icons.Outlined.BatteryAlert, persian,
                t(persian, "بهینه‌سازی باتری", "Battery optimisation"),
                t(persian, "صرفه‌جویی باتری ممکن است برنامه را ببندد و آلارم را از بین ببرد.", "Battery saving may kill the app and drop alarms."),
                ok = health.batteryUnrestricted,
                onFix = { ReminderSettingsIntents.launchFirst(context, ReminderSettingsIntents.batteryOptimization(context)) }
            )
        }
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.PhoneAndroid, contentDescription = null)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            t(persian, "تنظیمات مخصوص گوشی شما", "Settings for your phone") +
                                " (${android.os.Build.MANUFACTURER})",
                            style = MaterialTheme.typography.titleSmall
                        )
                    }
                    Text(
                        ReminderSettingsIntents.oemGuide(health.manufacturer, persian),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = { ReminderSettingsIntents.launchFirst(context, ReminderSettingsIntents.oemAutostart(context)) },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(t(persian, "باز کردن تنظیمات شروع خودکار", "Open autostart settings")) }
                }
            }
        }

        item { SectionTitle(t(persian, "سبک آلارم", "Alarm style")) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = settings.alarmStyle == "alarm",
                    onClick = { settingsVm.setAlarmStyle("alarm") },
                    label = { Text(t(persian, "زنگ‌دار (مثل ساعت)", "Ringing (alarm clock)")) }
                )
                FilterChip(
                    selected = settings.alarmStyle == "notification",
                    onClick = { settingsVm.setAlarmStyle("notification") },
                    label = { Text(t(persian, "اعلان معمولی", "Normal notification")) }
                )
            }
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(t(persian, "چرت:", "Snooze:"), style = MaterialTheme.typography.bodyMedium)
                listOf(5, 10, 15, 30).forEach { m ->
                    FilterChip(
                        selected = settings.snoozeMinutes == m,
                        onClick = { settingsVm.setSnoozeMinutes(m) },
                        label = { Text(PersianText.number(m, persian)) }
                    )
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        requestPermission()
                        container.reminders.scheduleTest(
                            10_000,
                            t(persian, "آلارم آزمایشی", "Test alarm"),
                            t(persian, "باید مثل ساعت زنگ‌دار صدا بدهد (صدای آلارم را بالا بیاور، نه اعلان).",
                                "It should ring like the Clock app (turn up Alarm volume, not notification).")
                        )
                        testScheduled = true
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                ) { Text(t(persian, "آلارم آزمایشی (۱۰ ثانیه)", "Test alarm (10 s)")) }
                OutlinedButton(onClick = { vm.reschedule() }, modifier = Modifier.weight(1f)) {
                    Text(t(persian, "باززمان‌بندی همه", "Re-arm all"))
                }
            }
        }
        if (testScheduled) {
            item {
                Text(
                    t(persian, "آلارم آزمایشی تا ۱۰ ثانیه دیگر با صدای آلارم زنگ می‌زند تا وقتی انجام شد / چرت / بستن را بزنی. صفحه را می‌توانی قفل کنی. اگر فقط اعلان دیدی و صدا نبود، صدای «هشدار» گوشی را بالا ببر.",
                        "The test alarm rings in 10 seconds on the Alarm volume stream until you tap Done, Snooze or Dismiss. You can lock the screen. If you only see a notification and hear nothing, turn up Alarm volume."),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        item { SectionTitle(t(persian, "آلارم‌های پیش رو", "Upcoming alarms")) }
        if (upcoming.isEmpty()) {
            item {
                EmptyState(
                    icon = Icons.Outlined.NotificationsOff,
                    title = t(persian, "آلارم فعالی نیست", "No active alarms"),
                    subtitle = t(
                        persian,
                        "برای هر کار تاریخ و ساعت بگذار تا آلارمش فعال شود.",
                        "Give a task a date and time to get an alarm."
                    )
                )
            }
        }
        items(upcoming, key = { it.id }) { task ->
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(task.title, style = MaterialTheme.typography.titleSmall)
                        val zoned = Instant.ofEpochMilli(task.remindAt ?: 0).atZone(ZoneId.systemDefault())
                        Text(
                            DateFormatting.full(zoned.toLocalDate().toEpochDay(), persian, settings.calendarJalali) +
                                " · " + DateFormatting.time(zoned.hour * 60 + zoned.minute, persian),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { vm.cancelReminder(task.id) }) {
                        Icon(Icons.Outlined.NotificationsOff, contentDescription = t(persian, "لغو", "Cancel"), tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

@Composable
private fun HealthRow(
    icon: ImageVector,
    persian: Boolean,
    title: String,
    subtitle: String,
    ok: Boolean,
    onFix: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = if (ok) Mint else Coral)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (ok) {
                Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = Mint)
            } else {
                TextButton(onClick = onFix) { Text(t(persian, "درست کن", "Fix")) }
            }
        }
    }
}
