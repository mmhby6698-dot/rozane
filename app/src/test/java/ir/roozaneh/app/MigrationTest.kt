package ir.roozaneh.app

import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import ir.roozaneh.app.data.local.AppDatabase
import ir.roozaneh.app.data.local.Migrations
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = android.app.Application::class)
class MigrationTest {

    private val dbName = "migration-test"

    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        AppDatabase::class.java
    )

    @Test
    fun migrate1To2KeepsRemindersWorking() {
        helper.createDatabase(dbName, 1).apply {
            // Timed reminder, legacy date-only reminder (implicit 09:00), and no reminder.
            execSQL(
                "INSERT INTO tasks (id,title,notes,status,priority,dueDate,dueMinutes,remindAt,recurrence,archived,createdAt,updatedAt,sortOrder) " +
                    "VALUES (1,'timed','',0,1,20000,600,123,0,0,0,0,0)"
            )
            execSQL(
                "INSERT INTO tasks (id,title,notes,status,priority,dueDate,dueMinutes,remindAt,recurrence,archived,createdAt,updatedAt,sortOrder) " +
                    "VALUES (2,'date only','',0,1,20000,NULL,456,0,0,0,0,0)"
            )
            execSQL(
                "INSERT INTO tasks (id,title,notes,status,priority,dueDate,dueMinutes,remindAt,recurrence,archived,createdAt,updatedAt,sortOrder) " +
                    "VALUES (3,'none','',0,1,NULL,NULL,NULL,0,0,0,0,0)"
            )
            close()
        }
        val db = helper.runMigrationsAndValidate(dbName, Migrations.LATEST, true, *Migrations.ALL)
        db.query("SELECT id, dueMinutes, reminderOffset FROM tasks ORDER BY id").use { c ->
            c.moveToNext(); assertEquals(600, c.getInt(1)); assertEquals(0, c.getInt(2))
            c.moveToNext(); assertEquals(540, c.getInt(1)); assertEquals(0, c.getInt(2))
            c.moveToNext(); assertTrue(c.isNull(1)); assertTrue(c.isNull(2))
        }
        db.query("SELECT COUNT(*) FROM backup_imports").use { c -> c.moveToNext(); assertEquals(0, c.getInt(0)) }
        // v3 back-fills one CREATED event per existing task.
        db.query("SELECT COUNT(*) FROM task_events WHERE type = 0").use { c -> c.moveToNext(); assertEquals(3, c.getInt(0)) }
        // v4: FTS index rebuilt from existing rows, stage defaults to "to do".
        db.query("SELECT docid FROM tasks_fts WHERE tasks_fts MATCH 'tim*'").use { c -> c.moveToNext(); assertEquals(1, c.getInt(0)) }
        db.query("SELECT COUNT(*) FROM tasks WHERE stage = 0").use { c -> c.moveToNext(); assertEquals(3, c.getInt(0)) }
    }
}
