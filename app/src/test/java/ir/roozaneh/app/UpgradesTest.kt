package ir.roozaneh.app

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import ir.roozaneh.app.core.reminders.MultiAlarmTracker
import ir.roozaneh.app.data.local.AppDatabase
import ir.roozaneh.app.data.local.FocusSessionEntity
import ir.roozaneh.app.data.local.ProjectEntity
import ir.roozaneh.app.data.local.TaskEntity
import ir.roozaneh.app.data.local.TaskEventEntity
import ir.roozaneh.app.data.local.TaskEventType
import ir.roozaneh.app.data.repository.BackupRepository
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.security.MessageDigest

@RunWith(RobolectricTestRunner::class)
@org.robolectric.annotation.Config(application = android.app.Application::class)
class UpgradesTest {

    @Test
    fun multiAlarmTimeoutReleasesOnlyTimedOutAlarm() {
        val tracker = MultiAlarmTracker()
        tracker.add(101)
        tracker.add(202)
        assertEquals(setOf(101, 202), tracker.activeIds())

        // Alarm 101 times out -> alarm 202 must remain active
        val emptyAfterFirst = tracker.onTimeout(101)
        assertFalse(emptyAfterFirst)
        assertEquals(setOf(202), tracker.activeIds())

        // Alarm 202 times out -> now service can stop
        val emptyAfterSecond = tracker.onTimeout(202)
        assertTrue(emptyAfterSecond)
        assertTrue(tracker.activeIds().isEmpty())
    }

    @Test
    fun backupRoundTripPreservesTaskEventsAndFocusSessions() = runTest {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val db1 = Room.inMemoryDatabaseBuilder(ctx, AppDatabase::class.java).allowMainThreadQueries().build()
        val db2 = Room.inMemoryDatabaseBuilder(ctx, AppDatabase::class.java).allowMainThreadQueries().build()
        try {
            val pid = db1.projectDao().upsert(ProjectEntity(name = "Work"))
            val tid = db1.taskDao().upsert(TaskEntity(title = "Ship v2.1", projectId = pid, status = 1))
            db1.statsDao().insertEvent(TaskEventEntity(taskId = tid, type = TaskEventType.CREATED, at = 1_000L, projectId = pid))
            db1.statsDao().insertEvent(TaskEventEntity(taskId = tid, type = TaskEventType.COMPLETED, at = 2_000L, projectId = pid))
            db1.statsDao().insertFocus(FocusSessionEntity(taskId = tid, startedAt = 1_500L, durationSeconds = 1500, completed = true))

            val exported = BackupRepository(ctx, db1).export()
            val summary = BackupRepository(ctx, db2).import(exported)
            assertEquals(1, summary.projects)
            assertEquals(1, summary.tasks)

            val restoredTasks = db2.taskDao().getAll()
            val restoredProjects = db2.projectDao().getAll()
            val restoredEvents = db2.statsDao().allEvents()
            val restoredFocus = db2.statsDao().allFocus()

            assertEquals(2, restoredEvents.size)
            assertEquals(restoredTasks.first().id, restoredEvents[0].taskId)
            assertEquals(restoredProjects.first().id, restoredEvents[0].projectId)
            assertEquals(TaskEventType.COMPLETED, restoredEvents[1].type)

            assertEquals(1, restoredFocus.size)
            assertEquals(restoredTasks.first().id, restoredFocus.first().taskId)
            assertEquals(1500, restoredFocus.first().durationSeconds)
            assertTrue(restoredFocus.first().completed)
        } finally {
            db1.close()
            db2.close()
        }
    }

    @Serializable
    private data class LegacySchema2Backup(
        val schema: Int = 2,
        val app: String = "roozaneh",
        val createdAt: Long = 1000L,
        val projects: List<String> = emptyList(),
        val tasks: List<String> = emptyList(),
        val habits: List<String> = emptyList(),
        val templates: List<String> = emptyList(),
        val checksum: String = ""
    )

    @Test
    fun backupImportAcceptsLegacySchema2WithChecksum() = runTest {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(ctx, AppDatabase::class.java).allowMainThreadQueries().build()
        try {
            val json = Json { prettyPrint = true; ignoreUnknownKeys = true; encodeDefaults = true }
            val rawNoChecksum = json.encodeToString(LegacySchema2Backup.serializer(), LegacySchema2Backup(checksum = ""))
            val sha = MessageDigest.getInstance("SHA-256").digest(rawNoChecksum.toByteArray())
                .joinToString("") { "%02x".format(it) }
            val legacyJson = json.encodeToString(LegacySchema2Backup.serializer(), LegacySchema2Backup(checksum = sha))

            val summary = BackupRepository(ctx, db).import(legacyJson)
            assertFalse(summary.alreadyImported)
            assertEquals(0, db.statsDao().allEvents().size)
            assertEquals(0, db.statsDao().allFocus().size)
        } finally {
            db.close()
        }
    }

    @Test
    fun postponeOneDayShiftsDueDateByOneDay() = runTest {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(ctx, AppDatabase::class.java).allowMainThreadQueries().build()
        try {
            val repo = ir.roozaneh.app.data.repository.TaskRepository(
                ctx, db, ir.roozaneh.app.core.reminders.ReminderScheduler(ctx)
            )
            val id = db.taskDao().upsert(TaskEntity(title = "Postpone me", dueDate = 20_000L))
            val task = db.taskDao().getPlain(id)!!
            repo.postponeOneDay(task)
            val updated = db.taskDao().getPlain(id)!!
            assertEquals(20_001L, updated.dueDate)
        } finally {
            db.close()
        }
    }

    @Test
    fun parseAiSubtasksCleansBulletsAndCapsAtFive() {
        val raw = """
            1. آماده کردن طرح اولیه
            2) بررسی با تیم
            - نوشتن تست‌ها
            • مستندسازی
            ۵. انتشار نسخه
            6. مورد ششم که باید حذف شود
        """.trimIndent()
        val items = ir.roozaneh.app.ui.screens.parseAiSubtasks(raw)
        assertEquals(
            listOf("آماده کردن طرح اولیه", "بررسی با تیم", "نوشتن تست‌ها", "مستندسازی", "انتشار نسخه"),
            items
        )
    }
}
