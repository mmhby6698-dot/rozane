package ir.roozaneh.app.data.ai

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonPrimitive

@Serializable
data class PlannedAction(
    val type: String = "",
    val title: String = "",
    val description: String = "",
    val project: String? = null,
    val priority: Int = 1,
    val dueDate: String? = null,
    val time: String? = null,
    val recurrence: Int = 0,
    val subtasks: List<String> = emptyList(),
    val checklist: List<String> = emptyList(),
    val days: List<String> = emptyList(),
    val targetPerDay: Int = 1
) {
    val isSupported: Boolean
        get() = type.uppercase() in setOf("CREATE_TASK", "CREATE_PROJECT", "CREATE_HABIT", "ADD_SUBTASK")
}

@Serializable
data class PlanEnvelope(
    val summary: String = "",
    val actions: List<PlannedAction> = emptyList()
)

/**
 * Converts free text or chat answers into a *proposal*. The proposal is never
 * written to the database by the AI layer; the UI shows it and the user
 * confirms, then the repository applies it.
 */
object AiPlanner {

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    const val SYSTEM_PROMPT = """You are the planning engine of a personal productivity app.
Convert the user's request into explicit actions. Reply with JSON only, no markdown, using this schema:
{"summary":"short sentence","actions":[
 {"type":"CREATE_TASK","title":"...","description":"...","project":"project name or null","priority":1,"dueDate":"YYYY-MM-DD or null","time":"HH:MM or null","recurrence":0,"subtasks":["..."],"checklist":["..."]},
 {"type":"CREATE_PROJECT","title":"...","description":"...","priority":1},
 {"type":"CREATE_HABIT","title":"...","description":"...","days":["sat","sun","mon","tue","wed","thu","fri"],"targetPerDay":1}
]}
priority: 0 none, 1 low, 2 medium, 3 urgent. recurrence: 0 none, 1 daily, 2 weekly, 3 monthly, 4 yearly.
Never invent actions that the user did not ask for."""

    fun buildPrompt(userMessage: String, projects: List<String>, today: String): String = buildString {
        append("Today is ").append(today).append(".\n")
        if (projects.isNotEmpty()) {
            append("Existing projects: ").append(projects.joinToString(", ")).append(".\n")
        }
        append("Request: ").append(userMessage.trim())
    }

    /** Extracts the first JSON object from a model answer, tolerant of code fences. */
    fun parse(raw: String): PlanEnvelope {
        val cleaned = raw.trim()
            .removePrefix("```json").removePrefix("```").removeSuffix("```").trim()
        val start = cleaned.indexOf('{')
        val end = cleaned.lastIndexOf('}')
        if (start < 0 || end <= start) {
            throw AiException("The model did not return a JSON plan")
        }
        val candidate = cleaned.substring(start, end + 1)
        return json.decodeFromString(PlanEnvelope.serializer(), candidate).let { envelope ->
            envelope.copy(actions = envelope.actions.filter { it.title.isNotBlank() })
        }
    }

    /** Lenient fallback: some models wrap fields differently. Kept small and safe. */
    fun normalizeDate(input: String?): Long? {
        if (input.isNullOrBlank() || input == "null") return null
        return runCatching {
            val parts = input.trim().split("-", "/")
            if (parts.size != 3) return null
            java.time.LocalDate.of(parts[0].toInt(), parts[1].toInt(), parts[2].toInt()).toEpochDay()
        }.getOrNull()
    }

    fun normalizeMinutes(input: String?): Int? {
        if (input.isNullOrBlank() || input == "null") return null
        return runCatching {
            val parts = input.trim().split(":")
            val h = parts[0].toInt()
            val m = if (parts.size > 1) parts[1].toInt() else 0
            (h * 60 + m).coerceIn(0, 1439)
        }.getOrNull()
    }

    fun daysMask(days: List<String>): Int {
        if (days.isEmpty()) return 0b1111111
        val order = listOf("sat", "sun", "mon", "tue", "wed", "thu", "fri")
        var mask = 0
        days.map { it.lowercase().take(3) }.forEach { d ->
            val idx = order.indexOf(d)
            if (idx >= 0) mask = mask or (1 shl idx)
        }
        return if (mask == 0) 0b1111111 else mask
    }
}

/** Plain JSON body helpers used by tests and logging. */
fun JsonObject.string(key: String): String? = this[key]?.jsonPrimitive?.content

@Serializable
data class AiLogPayload(
    @SerialName("provider") val provider: String,
    @SerialName("model") val model: String,
    @SerialName("status") val status: String
)
