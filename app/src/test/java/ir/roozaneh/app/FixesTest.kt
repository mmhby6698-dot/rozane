package ir.roozaneh.app

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import android.content.Context
import ir.roozaneh.app.core.Jalali
import ir.roozaneh.app.core.reminders.ReminderActions
import ir.roozaneh.app.core.reminders.ReminderScheduler
import ir.roozaneh.app.core.stats.DayRange
import ir.roozaneh.app.core.stats.Metrics
import ir.roozaneh.app.core.stats.TaskFact
import ir.roozaneh.app.data.ai.AiClient
import ir.roozaneh.app.data.local.AiProviderEntity
import ir.roozaneh.app.data.local.AppDatabase
import ir.roozaneh.app.data.local.TaskEntity
import ir.roozaneh.app.data.local.TaskEventEntity
import ir.roozaneh.app.data.local.TaskEventType
import ir.roozaneh.app.data.repository.TaskRepository
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowAlarmManager
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = android.app.Application::class)
class FixesTest {
    private lateinit var context: Context
    private lateinit var db: AppDatabase
    private lateinit var repo: TaskRepository
    private val tomorrow = LocalDate.now().plusDays(1).toEpochDay()

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        ShadowAlarmManager.setCanScheduleExactAlarms(true)
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
        repo = TaskRepository(context, db, ReminderScheduler(context))
    }

    @After
    fun tearDown() = db.close()

    @Test
    fun disabledNotificationsDoNotConsumeReminder() = runBlocking {
        val id = repo.save(TaskEntity(title = "t", dueDate = tomorrow, dueMinutes = 600, reminderOffset = 0))
        val at = db.taskDao().getPlain(id)!!.remindAt
        assertNotNull(at)
        assertNull(ReminderActions.consumeTaskReminder(db.taskDao(), id, at!!, notificationsEnabled = false))
        assertEquals(at, db.taskDao().getPlain(id)!!.remindAt)
        assertNotNull(ReminderActions.consumeTaskReminder(db.taskDao(), id, at, notificationsEnabled = true))
        assertNull(db.taskDao().getPlain(id)!!.remindAt)
    }

    @Test
    fun editingTitleKeepsSnoozedReminder() = runBlocking {
        val id = repo.save(TaskEntity(title = "t", dueDate = tomorrow, dueMinutes = 600, reminderOffset = 0))
        val snoozed = System.currentTimeMillis() + 5 * 60_000
        db.taskDao().setRemindAt(id, snoozed)
        repo.save(db.taskDao().getPlain(id)!!.copy(title = "renamed"))
        assertEquals(snoozed, db.taskDao().getPlain(id)!!.remindAt)
        // Changing the time recomputes it.
        repo.save(db.taskDao().getPlain(id)!!.copy(dueMinutes = 700))
        assertTrue(db.taskDao().getPlain(id)!!.remindAt != snoozed)
    }

    @Test
    fun jalaliMonthlyRecurrenceClampsMonthEnd() {
        val d = Jalali.toEpochDay(1403, 6, 31)
        val next = Jalali.fromEpochDay(ReminderScheduler.nextOccurrence(d, 3, jalali = true))
        assertEquals(listOf(1403, 7, 30), next.toList())
        val dec = Jalali.fromEpochDay(ReminderScheduler.nextOccurrence(Jalali.toEpochDay(1403, 12, 10), 3, true))
        assertEquals(listOf(1404, 1, 10), dec.toList())
        val normal = Jalali.fromEpochDay(ReminderScheduler.nextOccurrence(Jalali.toEpochDay(1403, 2, 15), 3, true))
        assertEquals(listOf(1403, 3, 15), normal.toList())
    }

    @Test
    fun jalaliYearlyRecurrence() {
        val y = Jalali.fromEpochDay(ReminderScheduler.nextOccurrence(Jalali.toEpochDay(1402, 1, 1), 4, true))
        assertEquals(listOf(1403, 1, 1), y.toList())
        val last = Jalali.monthLength(1403, 12)
        val e = Jalali.fromEpochDay(ReminderScheduler.nextOccurrence(Jalali.toEpochDay(1403, 12, last), 4, true))
        assertEquals(listOf(1404, 12, minOf(last, Jalali.monthLength(1404, 12))), e.toList())
        // Gregorian setting keeps Gregorian months.
        val g = ReminderScheduler.nextOccurrence(LocalDate.of(2025, 1, 31).toEpochDay(), 3, jalali = false)
        assertEquals(LocalDate.of(2025, 2, 28).toEpochDay(), g)
    }

    @Test
    fun overdueIncludesTasksDueBeforeRange() {
        val today = 20_000L
        val tasks = listOf(
            TaskFact(1, dueDate = today - 30, createdAt = 0),
            TaskFact(2, dueDate = today - 1, createdAt = 0),
            TaskFact(3, dueDate = today + 1, createdAt = 0),
            TaskFact(4, dueDate = today - 40, createdAt = 0, completedAt = 1)
        )
        val s = Metrics.summarize(tasks, emptyList(), DayRange(today - 6, today), today)
        assertEquals(2, s.overdueOpen)
    }

    @Test
    fun undoneCompletionIsNotCounted() {
        val t = TaskEntity(id = 1, title = "a", createdAt = 0)
        val events = listOf(
            TaskEventEntity(taskId = 1, type = TaskEventType.COMPLETED, at = 100),
            TaskEventEntity(taskId = 1, type = TaskEventType.REOPENED, at = 200),
            TaskEventEntity(taskId = 2, type = TaskEventType.CREATED, at = 10),
            TaskEventEntity(taskId = 2, type = TaskEventType.COMPLETED, at = 300)
        )
        val h = Metrics.completionHistory(events, listOf(t))
        assertEquals(listOf(2L), h.map { it.id })
    }

    @Test
    fun geminiDefaultAndHeader() {
        val preset = AiClient.PRESETS.first { it.kind == "GEMINI" }
        assertTrue(preset.models.startsWith(AiClient.DEFAULT_GEMINI_MODEL + ","))
        assertEquals("gemini-3.5-flash-lite", AiClient.DEFAULT_GEMINI_MODEL)
        val p = AiProviderEntity(kind = "GEMINI", name = "g", baseUrl = "https://generativelanguage.googleapis.com", keyAlias = "a")
        val (url, _, headers) = AiClient().buildRequest(p, "SECRET", "gemini-3.5-flash-lite", "hi", null, 10)
        assertFalse(url.contains("SECRET"))
        assertFalse(url.contains("key="))
        assertEquals("SECRET", headers["x-goog-api-key"])
    }
}
