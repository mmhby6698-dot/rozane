package ir.roozaneh.app

import ir.roozaneh.app.core.focus.FocusMachine
import ir.roozaneh.app.core.focus.FocusPhase
import ir.roozaneh.app.core.focus.FocusState
import ir.roozaneh.app.core.parse.SearchQuery
import ir.roozaneh.app.core.stats.Planning
import ir.roozaneh.app.core.stats.Quadrant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlanningTest {
    private val today = 20_000L

    @Test fun quadrants() {
        assertEquals(Quadrant.DO_FIRST, Planning.quadrant(3, today - 1, today))
        assertEquals(Quadrant.SCHEDULE, Planning.quadrant(2, today + 10, today))
        assertEquals(Quadrant.SCHEDULE, Planning.quadrant(3, null, today))
        assertEquals(Quadrant.DELEGATE, Planning.quadrant(1, today + 2, today))
        assertEquals(Quadrant.ELIMINATE, Planning.quadrant(0, today + 3, today))
    }

    @Test fun move() {
        assertEquals(listOf("b", "c", "a"), Planning.move(listOf("a", "b", "c"), 0, 2))
        assertEquals(listOf("c", "a", "b"), Planning.move(listOf("a", "b", "c"), 2, 0))
        assertEquals(listOf("a", "b"), Planning.move(listOf("a", "b"), 5, 0))
    }

    @Test fun ftsQuery() {
        assertEquals("ورزش* صبح*", SearchQuery.toFts("ورزش صبح"))
        assertEquals("report* 2026*", SearchQuery.toFts("report \"2026\" OR"))
        assertEquals("خرید*", SearchQuery.toFts("خرید*"))
        assertNull(SearchQuery.toFts("a"))
        assertNull(SearchQuery.toFts("  -* "))
        assertEquals("12*", SearchQuery.toFts("۱۲"))
    }

    @Test fun focusFullSessionIsLoggedAsCompleted() {
        val s = FocusMachine.start(FocusState(), 25, 7, "t", 0)
        val (idle, rec) = FocusMachine.finish(s, 25 * 60_000L, reachedEnd = true)
        assertEquals(FocusPhase.IDLE, idle.phase)
        assertEquals(1, idle.completedCycles)
        assertEquals(1500, rec!!.seconds)
        assertEquals(true, rec.completed)
        assertEquals(7L, rec.taskId)
    }

    @Test fun focusPausesAreExcludedAndShortStopsDropped() {
        var s = FocusMachine.start(FocusState(), 25, null, null, 0)
        s = FocusMachine.pause(s, 5 * 60_000L)          // focused 5 min
        assertEquals(20 * 60_000L, s.remainingMs(100 * 60_000L))
        s = FocusMachine.resume(s, 15 * 60_000L)        // paused 10 min
        assertEquals(35 * 60_000L, s.endsAt)
        val (_, rec) = FocusMachine.finish(s, 20 * 60_000L, reachedEnd = false) // focused 10 min total
        assertEquals(600, rec!!.seconds)
        assertEquals(false, rec.completed)
        val short = FocusMachine.start(FocusState(), 25, null, null, 0)
        assertNull(FocusMachine.finish(short, 30_000L, reachedEnd = false).second)
    }

    @Test fun longBreakEveryFourth() {
        assertEquals(5, FocusMachine.breakMinutes(1, 5))
        assertEquals(15, FocusMachine.breakMinutes(4, 5))
    }
}
