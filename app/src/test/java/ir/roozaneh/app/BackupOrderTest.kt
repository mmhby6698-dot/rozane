package ir.roozaneh.app.data.repository

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupOrderTest {

    private fun task(id: Long, parent: Long?) = BackupTask(id = id, title = "t$id", parentRef = parent)

    @Test
    fun parentsComeBeforeChildrenAtAnyDepth() {
        // Grand-child listed first: the old "roots first" sort inserted it before its parent,
        // so it lost its parent and became a top-level task.
        val tasks = listOf(task(3, 2), task(2, 1), task(1, null), task(4, null))
        val ordered = orderParentsFirst(tasks).map { it.id }
        assertEquals(4, ordered.size)
        assertTrue(ordered.indexOf(1) < ordered.indexOf(2))
        assertTrue(ordered.indexOf(2) < ordered.indexOf(3))
    }

    @Test
    fun missingParentOrCycleDoesNotDropTasks() {
        val tasks = listOf(task(1, 99), task(2, 3), task(3, 2))
        val ordered = orderParentsFirst(tasks)
        assertEquals(setOf(1L, 2L, 3L), ordered.map { it.id }.toSet())
    }
}
