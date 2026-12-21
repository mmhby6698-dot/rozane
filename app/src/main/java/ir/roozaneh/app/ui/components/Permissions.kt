package ir.roozaneh.app.ui.components

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import ir.roozaneh.app.core.reminders.ReminderScheduler

fun hasNotificationPermission(context: Context): Boolean =
    Build.VERSION.SDK_INT < 33 ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
        PackageManager.PERMISSION_GRANTED

/**
 * Returns a function that makes sure reminders can actually ring: asks for the
 * notification permission (Android 13+) and, if exact alarms are blocked, opens the
 * system screen to allow them.
 */
@Composable
fun rememberReminderPermissionRequester(onResult: (Boolean) -> Unit = {}): () -> Unit {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        onResult(granted)
    }
    return remember(context) {
        {
            if (!hasNotificationPermission(context) && Build.VERSION.SDK_INT >= 33) {
                launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                val scheduler = ReminderScheduler(context)
                if (!scheduler.canScheduleExact()) {
                    scheduler.exactAlarmSettingsIntent()?.let { runCatching { context.startActivity(it) } }
                }
                onResult(true)
            }
        }
    }
}
