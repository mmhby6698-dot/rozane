package ir.roozaneh.app.core.reminders

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.lifecycleScope
import ir.roozaneh.app.RoozanehApp
import ir.roozaneh.app.core.DateFormatting
import ir.roozaneh.app.core.PersianText
import ir.roozaneh.app.ui.theme.RoozanehTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalTime

/**
 * Full-screen alarm shown over the lock screen (via the notification's full-screen
 * intent). The ringing itself comes from the insistent alarm-channel notification, so
 * it keeps ringing even if this screen cannot be shown; every button here stops it.
 */
class AlarmActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setShowWhenLocked(true)
        setTurnScreenOn(true)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        val kind = intent.getStringExtra(ReminderScheduler.EXTRA_KIND) ?: ReminderScheduler.KIND_TASK
        val id = intent.getLongExtra(ReminderScheduler.EXTRA_ID, 0)
        val title = intent.getStringExtra(ReminderScheduler.EXTRA_TITLE).orEmpty()
        val body = intent.getStringExtra(ReminderScheduler.EXTRA_BODY).orEmpty()
        val app = application as RoozanehApp
        val settings = app.currentSettings
        val persian = settings.language != "en"

        fun act(action: String, minutes: Int = 0) {
            lifecycleScope.launch {
                ReminderActions.onAction(app, action, kind, id, minutes)
                finish()
            }
        }

        setContent {
            RoozanehTheme(darkTheme = true, dynamicColor = false, rtl = persian) {
                AlarmContent(
                    persian = persian,
                    title = title,
                    body = body,
                    snooze = settings.snoozeMinutes,
                    showDone = kind != ReminderScheduler.KIND_TEST,
                    onDone = { act(ReminderActions.ACTION_DONE) },
                    onSnooze = { act(ReminderActions.ACTION_SNOOZE, it) },
                    onDismiss = { act(ReminderActions.ACTION_DISMISS) }
                )
            }
        }
    }

    companion object {
        fun intent(context: Context, kind: String, id: Long, title: String, body: String): Intent =
            Intent(context, AlarmActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_USER_ACTION)
                putExtra(ReminderScheduler.EXTRA_KIND, kind)
                putExtra(ReminderScheduler.EXTRA_ID, id)
                putExtra(ReminderScheduler.EXTRA_TITLE, title)
                putExtra(ReminderScheduler.EXTRA_BODY, body)
            }
    }
}

@Composable
private fun AlarmContent(
    persian: Boolean,
    title: String,
    body: String,
    snooze: Int,
    showDone: Boolean,
    onDone: () -> Unit,
    onSnooze: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    var now by remember { mutableStateOf(LocalTime.now()) }
    var pulse by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        while (true) {
            now = LocalTime.now()
            pulse = !pulse
            delay(700)
        }
    }
    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF2A1F5C), Color(0xFF0E0D15))))
            .padding(28.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(
                DateFormatting.time(now.hour * 60 + now.minute, persian),
                color = Color.White, fontSize = 64.sp, fontWeight = FontWeight.Bold
            )
            Box(
                Modifier
                    .size(96.dp)
                    .scale(if (pulse) 1.08f else 0.94f)
                    .clip(CircleShape)
                    .background(Color(0x338B7CF6)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Outlined.Alarm, contentDescription = null, tint = Color.White, modifier = Modifier.size(52.dp))
            }
            Text(title, color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            if (body.isNotBlank()) {
                Text(body, color = Color(0xFFCFC9F2), fontSize = 16.sp, textAlign = TextAlign.Center)
            }
            Spacer(Modifier.height(24.dp))
            if (showDone) {
                Button(
                    onClick = onDone,
                    modifier = Modifier.fillMaxWidth().height(58.dp),
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF3DDBC0), contentColor = Color(0xFF0E0D15))
                ) { Text(if (persian) "انجام شد ✓" else "Done ✓", fontSize = 18.sp, fontWeight = FontWeight.Bold) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                listOf(snooze, 30, 60).distinct().forEach { m ->
                    OutlinedButton(
                        onClick = { onSnooze(m) },
                        modifier = Modifier.weight(1f).height(52.dp),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text(
                            if (persian) "${PersianText.number(m, true)} دقیقه" else "${m}m",
                            color = Color.White
                        )
                    }
                }
            }
            TextButton(onClick = onDismiss) {
                Text(if (persian) "بستن آلارم" else "Dismiss", color = Color(0xFFEE7A7A), fontSize = 16.sp)
            }
        }
    }
}
