package ir.roozaneh.app

import ir.roozaneh.app.data.ai.AiException
import ir.roozaneh.app.data.ai.AiPlanner
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AiPlannerTest {

    @Test
    fun `parses a fenced JSON plan and drops untitled actions`() {
        val raw = """
            ```json
            {"summary":"Plan for tomorrow","actions":[
              {"type":"CREATE_TASK","title":"Buy milk","priority":2,"dueDate":"2026-12-01","time":"09:30",
               "checklist":["2 litres"],"subtasks":["Check the fridge"]},
              {"type":"CREATE_PROJECT","title":"Home"},
              {"type":"CREATE_TASK","title":"","priority":1}
            ]}
            ```
        """.trimIndent()

        val plan = AiPlanner.parse(raw)
        assertEquals("Plan for tomorrow", plan.summary)
        assertEquals(2, plan.actions.size)
        val task = plan.actions[0]
        assertEquals("Buy milk", task.title)
        assertEquals(2, task.priority)
        assertEquals(listOf("2 litres"), task.checklist)
        assertEquals(listOf("Check the fridge"), task.subtasks)
        assertTrue(task.isSupported)
        assertEquals("CREATE_PROJECT", plan.actions[1].type)
    }

    @Test
    fun `parses JSON surrounded by prose`() {
        val raw = "Sure, here is the plan: {\"summary\":\"x\",\"actions\":[]} — let me know."
        val plan = AiPlanner.parse(raw)
        assertEquals("x", plan.summary)
        assertTrue(plan.actions.isEmpty())
    }

    @Test(expected = AiException::class)
    fun `rejects an answer without JSON`() {
        AiPlanner.parse("I could not understand that.")
    }

    @Test
    fun `normalizes dates and times leniently`() {
        assertEquals(20_000L, AiPlanner.normalizeDate("2024-10-04"))
        assertEquals(20_000L, AiPlanner.normalizeDate("2024/10/04"))
        assertNull(AiPlanner.normalizeDate(null))
        assertNull(AiPlanner.normalizeDate("tomorrow"))
        assertEquals(570, AiPlanner.normalizeMinutes("09:30"))
        assertEquals(540, AiPlanner.normalizeMinutes("9"))
        assertNull(AiPlanner.normalizeMinutes("nope"))
    }

    @Test
    fun `maps day names to the habit bit mask`() {
        // Saturday = bit 0, Friday = bit 6
        assertEquals(0b1111111, AiPlanner.daysMask(emptyList()))
        assertEquals(0b0000001, AiPlanner.daysMask(listOf("sat")))
        assertEquals(0b1000001, AiPlanner.daysMask(listOf("Saturday", "Friday")))
        assertEquals(0b1111111, AiPlanner.daysMask(listOf("everyday")))
    }

    @Test
    fun `unsupported action types are flagged`() {
        val action = ir.roozaneh.app.data.ai.PlannedAction(type = "DELETE_ALL_TASKS", title = "x")
        assertEquals(false, action.isSupported)
    }
}
