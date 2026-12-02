package ir.roozaneh.app

import android.app.AlarmManager
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import ir.roozaneh.app.core.reminders.ReminderScheduler
import ir.roozaneh.app.data.local.AppDatabase
import ir.roozaneh.app.data.local.ChecklistItemEntity
import ir.roozaneh.app.data.local.TaskEntity
import ir.roozaneh.app.data.repository.TaskRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowAlarmManager
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = android.app.Application::class)
class TaskRepositoryTest {

    private lateinit var context: Context
    private lateinit var db: AppDatabase
    private lateinit var repo: TaskRepository
    private lateinit var alarmManager: AlarmManager
    private val tomorrow = LocalDate.now().plusDays(1).toEpochDay()

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        ShadowAlarmManager.setCanScheduleExactAlarms(true)
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
        repo = TaskRepository(context, db, ReminderScheduler(context))
        alarmManager = context.getSystemService(AlarmManager::class.java)
    }

    @After
    fun tearDown() = db.close()

    private fun scheduled() = shadowOf(alarmManager).scheduledAlarms.size

    @Test
    fun timedTaskSchedulesAlarmClock() = runBlocking {
        repo.save(TaskEntity(title = "meeting", dueDate = tomorrow, dueMinutes = 17 * 60, reminderOffset = 0))
        assertEquals(1, scheduled())
        assertNotNull("alarm-clock style alarm expected", alarmManager.nextAlarmClock)
    }

    @Test
    fun disabledReminderStaysDisabled() = runBlocking {
        // Old bug: remindAt == null was replaced with an automatic 09:00 reminder.
        val id = repo.save(TaskEntity(title = "no alarm", dueDate = tomorrow, dueMinutes = 17 * 60, reminderOffset = null))
        assertNull(db.taskDao().getPlain(id)!!.remindAt)
        assertEquals(0, scheduled())
    }

    @Test
    fun editingDoesNotDuplicateChecklist() = runBlocking {
        val id = repo.save(
            TaskEntity(title = "a"),
            checklist = listOf(ChecklistItemEntity(taskId = 0, text = "x"), ChecklistItemEntity(taskId = 0, text = "y"))
        )
        val items = repo.checklistItems(id)
        repo.save(db.taskDao().getPlain(id)!!.copy(title = "b"), checklist = items)
        repo.save(db.taskDao().getPlain(id)!!.copy(title = "c"), checklist = items)
        assertEquals(2, repo.checklistItems(id).size)
    }

    @Test
    fun recurringCompletionCreatesNextWithAlarmAndChecklist() = runBlocking {
        val id = repo.save(
            TaskEntity(title = "daily", dueDate = tomorrow, dueMinutes = 8 * 60, reminderOffset = 0, recurrence = 1),
            checklist = listOf(ChecklistItemEntity(taskId = 0, text = "step"))
        )
        repo.setDoneById(id, true)
        val all = db.taskDao().getAll()
        assertEquals(2, all.size)
        val next = all.first { it.id != id }
        assertEquals(tomorrow + 1, next.dueDate)
        assertNotNull(next.remindAt)
        assertEquals(0, next.reminderOffset)
        assertEquals(1, repo.checklistItems(next.id).size)
        assertTrue(db.taskDao().getPlain(id)!!.completedAt != null)
    }

    @Test
    fun bulkCompleteAlsoRecurs() = runBlocking {
        val id = repo.save(TaskEntity(title = "weekly", dueDate = tomorrow, recurrence = 2))
        repo.completeMany(listOf(id), true)
        assertEquals(2, db.taskDao().getAll().size)
    }

    @Test
    fun uncompleteRearmsAlarm() = runBlocking {
        val id = repo.save(TaskEntity(title = "t", dueDate = tomorrow, dueMinutes = 9 * 60, reminderOffset = 0))
        repo.setDoneById(id, true)
        assertNull(db.taskDao().getPlain(id)!!.remindAt)
        repo.setDoneById(id, false)
        assertNotNull(db.taskDao().getPlain(id)!!.remindAt)
    }

    @Test
    fun deleteRemovesWholeTree() = runBlocking {
        val root = repo.save(TaskEntity(title = "root"))
        val child = repo.save(TaskEntity(title = "child", parentId = root))
        repo.save(TaskEntity(title = "grandchild", parentId = child, dueDate = tomorrow, dueMinutes = 600, reminderOffset = 0))
        assertEquals(3, db.taskDao().treeIds(root).size)
        repo.delete(root)
        assertEquals(0, db.taskDao().getAll().size)
    }

    @Test
    fun snoozeSetsPendingAlarm() = runBlocking {
        val id = repo.save(TaskEntity(title = "t"))
        val at = System.currentTimeMillis() + 600_000
        repo.snooze(id, at)
        assertEquals(at, db.taskDao().getPlain(id)!!.remindAt)
        assertEquals(1, scheduled())
    }

    @Test
    fun missedAlarmIsDeliveredOldOneDropped() = runBlocking {
        val now = System.currentTimeMillis()
        val recent = repo.importTask(TaskEntity(title = "recent", remindAt = now - 60_000))
        val old = repo.importTask(TaskEntity(title = "old", remindAt = now - 24 * 3_600_000L))
        repo.rearmAll(recompute = false)
        assertNotNull(db.taskDao().getPlain(recent)!!.remindAt)
        assertNull(db.taskDao().getPlain(old)!!.remindAt)
        assertEquals(1, scheduled())
    }

    @Test
    fun deleteThenRestoreBringsBackTreeChecklistTagsAndAlarm() = runBlocking {
        val tag = repo.createTag("work", 0xFF000000)
        val parent = repo.save(
            TaskEntity(title = "parent", dueDate = tomorrow, dueMinutes = 9 * 60, reminderOffset = 0),
            checklist = listOf(ChecklistItemEntity(taskId = 0, text = "c")),
            tagIds = listOf(tag)
        )
        val child = repo.save(TaskEntity(title = "child", parentId = parent))
        val snap = repo.snapshot(db.taskDao().treeIds(parent))
        repo.deleteMany(listOf(parent), undoable = false)
        assertNull(db.taskDao().getPlain(child))
        assertEquals(0, scheduled())
        repo.restore(snap)
        assertNotNull(db.taskDao().getPlain(parent))
        assertEquals(parent, db.taskDao().getPlain(child)!!.parentId)
        assertEquals(1, repo.checklistItems(parent).size)
        assertEquals(listOf(tag), repo.tagIdsOf(parent))
        assertEquals(1, scheduled())
    }

    @Test
    fun undoCompletionOfRecurringRemovesNextOccurrence() = runBlocking {
        val id = repo.save(TaskEntity(title = "daily", dueDate = LocalDate.now().toEpochDay(), recurrence = 1))
        val next = repo.setDoneById(id, true)
        assertNotNull(next)
        repo.setDoneById(id, false)
        repo.deleteMany(listOf(next!!), undoable = false)
        assertEquals(0, db.taskDao().getPlain(id)!!.status)
        assertNull(db.taskDao().getPlain(next))
    }

    @Test
    fun fullTextSearchFindsPersianPrefixesAndFollowsEdits() = runBlocking {
        val id = repo.save(TaskEntity(title = "ورزش صبحگاهی", notes = "دویدن در پارک"))
        repo.save(TaskEntity(title = "خرید نان"))
        assertEquals(listOf(id), repo.search("ورز").first().map { it.task.id })
        assertEquals(listOf(id), repo.search("صبح پارک").first().map { it.task.id })
        repo.save(db.taskDao().getPlain(id)!!.copy(title = "یوگا"))
        assertTrue(repo.search("ورزش").first().isEmpty())
        assertEquals(1, repo.search("یوگا").first().size)
    }

    @Test
    fun reorderAndStagePersist() = runBlocking {
        val a = repo.save(TaskEntity(title = "a"))
        val b = repo.save(TaskEntity(title = "b"))
        repo.reorder(listOf(b, a))
        assertEquals(0, db.taskDao().getPlain(b)!!.sortOrder)
        assertEquals(1, db.taskDao().getPlain(a)!!.sortOrder)
        repo.setStage(a, 1)
        assertEquals(1, db.taskDao().getPlain(a)!!.stage)
    }
}
