package ir.roozaneh.app.core.parse

object SearchQuery {
    /**
     * Turns user input into a safe FTS4 MATCH expression: every word becomes a prefix term,
     * all terms must match. Returns null when nothing usable is left (caller falls back to LIKE).
     */
    fun toFts(input: String): String? {
        val words = QuickParser.normalize(input)
            .replace(Regex("[\"*:()^\\-+'.,;!?#@/\\\\]"), " ")
            .split(Regex("\\s+"))
            .map { it.trim() }
            .filter { it.isNotEmpty() && it.uppercase() !in setOf("AND", "OR", "NOT", "NEAR") }
        if (words.isEmpty() || words.all { it.length < 2 }) return null
        return words.joinToString(" ") { "$it*" }
    }
}
