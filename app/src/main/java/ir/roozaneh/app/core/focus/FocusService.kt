package ir.roozaneh.app.core.focus

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import ir.roozaneh.app.MainActivity
import ir.roozaneh.app.R
import ir.roozaneh.app.RoozanehApp
import ir.roozaneh.app.core.reminders.Notifier
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Process-wide focus timer state, persisted so it survives the app being killed. */
object FocusTimer {
    private val _state = MutableStateFlow(FocusState())
    val state: StateFlow<FocusState> = _state.asStateFlow()
    private var loaded = false

    @Serializable
    private data class Saved(
        val phase: String, val taskId: Long? = null, val title: String? = null, val startedAt: Long = 0,
        val plannedMs: Long = 0, val endsAt: Long = 0, val pausedRemainingMs: Long = 0,
        val pausedTotalMs: Long = 0, val pausedAt: Long = 0, val cycles: Int = 0
    )

    fun load(context: Context) {
        if (loaded) return
        loaded = true
        val raw = context.getSharedPreferences("focus", Context.MODE_PRIVATE).getString("state", null) ?: return
        runCatching { Json.decodeFromString(Saved.serializer(), raw) }.getOrNull()?.let { s ->
            _state.value = FocusState(
                FocusPhase.valueOf(s.phase), s.taskId, s.title, s.startedAt, s.plannedMs, s.endsAt,
                s.pausedRemainingMs, s.pausedTotalMs, s.pausedAt, s.cycles
            )
        }
    }

    internal fun set(context: Context, value: FocusState) {
        _state.value = value
        val s = Saved(value.phase.name, value.taskId, value.taskTitle, value.startedAt, value.plannedMs, value.endsAt,
            value.pausedRemainingMs, value.pausedTotalMs, value.pausedAt, value.completedCycles)
        context.getSharedPreferences("focus", Context.MODE_PRIVATE).edit()
            .putString("state", Json.encodeToString(Saved.serializer(), s)).apply()
    }

    fun start(context: Context, minutes: Int, taskId: Long?, title: String?) =
        FocusService.send(context, FocusService.ACTION_START) {
            putExtra(FocusService.EXTRA_MINUTES, minutes)
            taskId?.let { putExtra(FocusService.EXTRA_TASK_ID, it) }
            putExtra(FocusService.EXTRA_TITLE, title)
        }

    fun pause(context: Context) = FocusService.send(context, FocusService.ACTION_PAUSE)
    fun resume(context: Context) = FocusService.send(context, FocusService.ACTION_RESUME)
    fun stop(context: Context) = FocusService.send(context, FocusService.ACTION_STOP)
    fun startBreak(context: Context) = FocusService.send(context, FocusService.ACTION_BREAK)
}

/**
 * Foreground service that keeps the Pomodoro running with the screen off, shows a live
 * countdown notification with Pause/Resume/Stop, and writes finished focus blocks to
 * focus_sessions (which feed the Reports screen).
 */
class FocusService : Service() {

    private val handler = Handler(Looper.getMainLooper())
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val tick = Runnable { onTick() }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        FocusTimer.load(this)
        Notifier.ensureChannels(this)
        val now = System.currentTimeMillis()
        val s = FocusTimer.state.value
        when (intent?.action) {
            ACTION_START -> FocusTimer.set(
                this, FocusMachine.start(s, intent.getIntExtra(EXTRA_MINUTES, 25),
                    intent.getLongExtra(EXTRA_TASK_ID, -1).takeIf { it > 0 }, intent.getStringExtra(EXTRA_TITLE), now)
            )
            ACTION_PAUSE -> FocusTimer.set(this, FocusMachine.pause(s, now))
            ACTION_RESUME -> FocusTimer.set(this, FocusMachine.resume(s, now))
            ACTION_BREAK -> {
                val base = app().currentSettings.breakMinutes
                FocusTimer.set(this, FocusMachine.startBreak(s, FocusMachine.breakMinutes(s.completedCycles, base), now))
            }
            ACTION_STOP -> { finish(reachedEnd = false); return START_NOT_STICKY }
        }
        refresh()
        return START_STICKY
    }

    private fun app() = application as RoozanehApp

    private fun refresh() {
        val s = FocusTimer.state.value
        if (s.phase == FocusPhase.IDLE) { stopSelfCompat(); return }
        val type = if (Build.VERSION.SDK_INT >= 34) ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE else 0
        ServiceCompat.startForeground(this, NOTIF_ID, ongoing(s), type)
        handler.removeCallbacks(tick)
        if (s.running) handler.postDelayed(tick, s.remainingMs(System.currentTimeMillis()).coerceAtLeast(250))
    }

    private fun onTick() {
        val s = FocusTimer.state.value
        if (s.running && s.remainingMs(System.currentTimeMillis()) <= 0) finish(reachedEnd = true) else refresh()
    }

    private fun finish(reachedEnd: Boolean) {
        handler.removeCallbacks(tick)
        val s = FocusTimer.state.value
        val (next, record) = FocusMachine.finish(s, System.currentTimeMillis(), reachedEnd)
        FocusTimer.set(this, next)
        record?.let { r -> scope.launch { app().container.tasks.logFocus(r.taskId, r.startedAt, r.seconds, r.completed) } }
        if (reachedEnd) doneNotification(s.phase == FocusPhase.FOCUS, s.taskTitle)
        stopSelfCompat()
    }

    private fun stopSelfCompat() {
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun fa() = resources.configuration.locales[0].language != "en"

    private fun ongoing(s: FocusState): Notification {
        val persian = fa()
        val focus = s.phase == FocusPhase.FOCUS
        val title = if (focus) (if (persian) "تمرکز" else "Focus") + (s.taskTitle?.let { " · $it" } ?: "")
        else if (persian) "استراحت" else "Break"
        val b = NotificationCompat.Builder(this, Notifier.CHANNEL_FOCUS)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setContentIntent(openApp())
            .setProgress(1000, (s.progress(System.currentTimeMillis()) * 1000).toInt(), false)
        if (s.running) {
            b.setUsesChronometer(true).setChronometerCountDown(true).setWhen(s.endsAt).setShowWhen(true)
            b.addAction(0, if (persian) "توقف موقت" else "Pause", action(ACTION_PAUSE))
        } else {
            val m = s.pausedRemainingMs / 60000; val sec = (s.pausedRemainingMs / 1000) % 60
            b.setContentText((if (persian) "متوقف · " else "Paused · ") + "%d:%02d".format(m, sec))
            b.addAction(0, if (persian) "ادامه" else "Resume", action(ACTION_RESUME))
        }
        b.addAction(0, if (persian) "پایان" else "Stop", action(ACTION_STOP))
        return b.build()
    }

    private fun doneNotification(wasFocus: Boolean, title: String?) {
        if (!Notifier.canPost(this)) return
        val persian = fa()
        val n = NotificationCompat.Builder(this, Notifier.CHANNEL_REMINDERS)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(
                if (wasFocus) (if (persian) "جلسهٔ تمرکز تمام شد 🎉" else "Focus session done 🎉")
                else if (persian) "استراحت تمام شد" else "Break is over"
            )
            .setContentText(title ?: "")
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(openApp())
            .apply {
                if (wasFocus) addAction(0, if (persian) "شروع استراحت" else "Start break", action(ACTION_BREAK))
            }
            .build()
        try { NotificationManagerCompat.from(this).notify(DONE_ID, n) } catch (_: SecurityException) { }
    }

    private fun openApp() = PendingIntent.getActivity(
        this, 7100, Intent(this, MainActivity::class.java).putExtra(MainActivity.EXTRA_OPEN_FOCUS, true)
            .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    )

    private fun action(a: String) = PendingIntent.getService(
        this, a.hashCode(), Intent(this, FocusService::class.java).setAction(a),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    )

    override fun onDestroy() {
        handler.removeCallbacks(tick)
        super.onDestroy()
    }

    companion object {
        const val ACTION_START = "ir.roozaneh.focus.START"
        const val ACTION_PAUSE = "ir.roozaneh.focus.PAUSE"
        const val ACTION_RESUME = "ir.roozaneh.focus.RESUME"
        const val ACTION_STOP = "ir.roozaneh.focus.STOP"
        const val ACTION_BREAK = "ir.roozaneh.focus.BREAK"
        const val EXTRA_MINUTES = "minutes"
        const val EXTRA_TASK_ID = "taskId"
        const val EXTRA_TITLE = "title"
        private const val NOTIF_ID = 7001
        private const val DONE_ID = 7002

        private const val TAG = "FocusService"

        fun send(context: Context, action: String, extras: Intent.() -> Unit = {}) {
            val i = Intent(context, FocusService::class.java).setAction(action).apply(extras)
            try {
                if (action == ACTION_STOP) context.startService(i)
                else androidx.core.content.ContextCompat.startForegroundService(context, i)
            } catch (e: Exception) {
                android.util.Log.e(TAG, "Failed to start FocusService for action=$action", e)
            }
        }
    }
}
