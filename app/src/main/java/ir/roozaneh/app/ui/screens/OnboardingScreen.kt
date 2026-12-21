package ir.roozaneh.app.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.AutoGraph
import androidx.compose.material.icons.outlined.BatteryAlert
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import ir.roozaneh.app.core.reminders.ReminderHealth
import ir.roozaneh.app.core.reminders.ReminderScheduler
import ir.roozaneh.app.core.reminders.ReminderSettingsIntents
import ir.roozaneh.app.ui.components.rememberReminderPermissionRequester
import ir.roozaneh.app.ui.components.t
import ir.roozaneh.app.ui.theme.Mint

/** First-run flow: what the app does, then the permissions alarms need to actually ring. */
@Composable
fun OnboardingScreen(persian: Boolean, onFinish: () -> Unit) {
    var page by remember { mutableIntStateOf(0) }
    val context = LocalContext.current
    var health by remember { mutableStateOf(ReminderHealth.check(context)) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { health = ReminderHealth.check(context) }
    val requestNotifications = rememberReminderPermissionRequester { health = ReminderHealth.check(context) }

    Box(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .systemBarsPadding()
            .padding(24.dp)
    ) {
        AnimatedContent(targetState = page, label = "onboarding") { current ->
            Column(
                Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Spacer(Modifier.height(24.dp))
                if (current == 0) {
                    Hero(Icons.Outlined.CheckCircle)
                    Text(t(persian, "به روزانه خوش آمدی", "Welcome to Roozaneh"), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text(
                        t(persian, "کارها، عادت‌ها و تمرکزت را آفلاین و با تقویم شمسی مدیریت کن.",
                            "Plan tasks, habits and focus — offline, with the Jalali calendar."),
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Feature(Icons.Outlined.Bolt, t(persian, "افزودن سریع با زبان فارسی", "Quick add in plain Persian"),
                        t(persian, "مثلاً «فردا ساعت ۵ جلسه #کار !مهم»", "e.g. “tomorrow 5pm meeting #work !high”"))
                    Feature(Icons.Outlined.Alarm, t(persian, "آلارم واقعی", "Real alarms"),
                        t(persian, "زنگ می‌زند تا انجامش بدهی یا چرت بزنی", "Rings until you finish or snooze"))
                    Feature(Icons.Outlined.Timer, t(persian, "تایمر تمرکز (پومودورو)", "Focus timer (Pomodoro)"),
                        t(persian, "متصل به کارها، با آمار", "Linked to tasks, with stats"))
                    Feature(Icons.Outlined.AutoGraph, t(persian, "گزارش‌های پیشرفته", "Advanced reports"),
                        t(persian, "روند، نقشه حرارتی، مرور هفتگی", "Trends, heatmaps, weekly review"))
                    Spacer(Modifier.weight(1f))
                    Button(onClick = { page = 1 }, modifier = Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(16.dp)) {
                        Text(t(persian, "ادامه", "Continue"))
                    }
                } else {
                    Hero(Icons.Outlined.Alarm)
                    Text(t(persian, "اجازه بده آلارم‌ها زنگ بزنند", "Let alarms ring"), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text(
                        t(persian, "اندروید بدون این اجازه‌ها آلارم را بی‌صدا می‌کند یا عقب می‌اندازد.",
                            "Without these, Android silences or delays alarms."),
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    PermissionCard(Icons.Outlined.Notifications, t(persian, "اعلان‌ها", "Notifications"), health.notificationsAllowed, persian) {
                        requestNotifications()
                    }
                    PermissionCard(Icons.Outlined.Timer, t(persian, "آلارم دقیق", "Exact alarms"), health.exactAlarms, persian) {
                        ReminderScheduler(context).exactAlarmSettingsIntent()?.let { ReminderSettingsIntents.launchFirst(context, listOf(it)) }
                    }
                    PermissionCard(Icons.Outlined.BatteryAlert, t(persian, "بدون محدودیت باتری", "No battery restriction"), health.batteryUnrestricted, persian) {
                        ReminderSettingsIntents.launchFirst(context, ReminderSettingsIntents.batteryOptimization(context))
                    }
                    Text(
                        ReminderSettingsIntents.oemGuide(health.manufacturer, persian),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.weight(1f))
                    Button(onClick = onFinish, modifier = Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(16.dp)) {
                        Text(t(persian, "شروع کنیم", "Let's start"))
                    }
                    TextButton(onClick = onFinish) { Text(t(persian, "بعداً", "Later")) }
                }
            }
        }
    }
}

@Composable
private fun Hero(icon: ImageVector) {
    Box(
        Modifier.size(96.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(52.dp))
    }
}

@Composable
private fun Feature(icon: ImageVector, title: String, subtitle: String) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(12.dp))
        Column {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun PermissionCard(icon: ImageVector, title: String, granted: Boolean, persian: Boolean, onGrant: () -> Unit) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null)
            Spacer(Modifier.width(12.dp))
            Text(title, modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
            if (granted) {
                Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = Mint)
            } else {
                OutlinedButton(onClick = onGrant) { Text(t(persian, "اجازه", "Allow")) }
            }
        }
    }
}
