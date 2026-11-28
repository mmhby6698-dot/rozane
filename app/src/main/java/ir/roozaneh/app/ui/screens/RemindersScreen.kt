package ir.roozaneh.app.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.roozaneh.app.core.AppContainer
import ir.roozaneh.app.core.DateFormatting
import ir.roozaneh.app.core.reminders.Notifier
import ir.roozaneh.app.ui.components.EmptyState
import ir.roozaneh.app.ui.components.InfoBanner
import ir.roozaneh.app.ui.components.t
import ir.roozaneh.app.ui.vm.RemindersViewModel
import ir.roozaneh.app.ui.vm.containerViewModel
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

@Composable
fun RemindersScreen(container: AppContainer, persian: Boolean) {
    val vm = containerViewModel(container) { RemindersViewModel(it) }
    val upcoming by vm.upcoming.collectAsStateWithLifecycle()
    val exact by vm.exactAllowed.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var permissionGranted by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> permissionGranted = granted }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (!permissionGranted) {
            item {
                InfoBanner(
                    t(
                        persian,
                        "برای دریافت یادآوری‌ها اجازه اعلان لازم است.",
                        "Notification permission is required to receive reminders."
                    ),
                    tint = MaterialTheme.colorScheme.error
                )
            }
            item {
                Button(
                    onClick = {
                        if (Build.VERSION.SDK_INT >= 33) {
                            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                ) { Text(t(persian, "فعال‌سازی اعلان‌ها", "Enable notifications")) }
            }
        }
        if (!exact) {
            item {
                InfoBanner(
                    t(
                        persian,
                        "دقت یادآوری‌ها محدود است. برای زمان‌بندی دقیق، دسترسی آلارم دقیق را فعال کن.",
                        "Reminder precision is limited. Allow exact alarms for precise scheduling."
                    )
                )
            }
            item {
                OutlinedButton(
                    onClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            runCatching {
                                context.startActivity(
                                    Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${context.packageName}"))
                                )
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text(t(persian, "تنظیمات آلارم دقیق", "Exact alarm settings")) }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = {
                    vm.refresh()
                    Notifier.show(
                        context,
                        9001,
                        t(persian, "اعلان آزمایشی", "Test notification"),
                        t(persian, "یادآوری‌ها درست کار می‌کنند.", "Reminders are working.")
                    )
                }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp)) {
                    Icon(Icons.Outlined.Alarm, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(t(persian, "آزمایش", "Test"))
                }
                OutlinedButton(onClick = { vm.reschedule() }, modifier = Modifier.weight(1f)) {
                    Text(t(persian, "باززمان‌بندی", "Reschedule"))
                }
            }
        }
        if (upcoming.isEmpty()) {
            item {
                EmptyState(
                    icon = Icons.Outlined.NotificationsOff,
                    title = t(persian, "یادآوری فعالی نیست", "No active reminders"),
                    subtitle = t(
                        persian,
                        "برای هر کار می‌توانی تاریخ، ساعت و یادآوری تعیین کنی.",
                        "Set a date, time and reminder on any task."
                    )
                )
            }
        }
        items(upcoming, key = { it.id }) { task ->
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(task.title, style = MaterialTheme.typography.titleSmall)
                        val at = task.remindAt ?: 0
                        val zoned = Instant.ofEpochMilli(at).atZone(ZoneId.systemDefault())
                        Text(
                            DateFormatting.full(zoned.toLocalDate().toEpochDay(), persian, true) +
                                " · " + DateFormatting.time(zoned.hour * 60 + zoned.minute, persian),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { vm.cancelReminder(task.id) }) {
                        Icon(
                            Icons.Outlined.NotificationsOff,
                            contentDescription = t(persian, "لغو", "Cancel"),
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
        item {
            Text(
                t(
                    persian,
                    "یادآوری‌ها با AlarmManager زمان‌بندی می‌شوند و پس از راه‌اندازی مجدد گوشی بازیابی می‌شوند.",
                    "Reminders use AlarmManager and are restored after a device reboot."
                ),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
    }
}
