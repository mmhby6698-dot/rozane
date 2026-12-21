package ir.roozaneh.app.core.stats

/** Eisenhower quadrants. */
enum class Quadrant { DO_FIRST, SCHEDULE, DELEGATE, ELIMINATE }

object Planning {
    /** Days ahead that still count as "urgent". */
    const val URGENT_DAYS = 2

    fun isUrgent(dueDate: Long?, today: Long): Boolean = dueDate != null && dueDate <= today + URGENT_DAYS
    fun isImportant(priority: Int): Boolean = priority >= 2

    fun quadrant(priority: Int, dueDate: Long?, today: Long): Quadrant {
        val u = isUrgent(dueDate, today)
        val i = isImportant(priority)
        return when {
            u && i -> Quadrant.DO_FIRST
            !u && i -> Quadrant.SCHEDULE
            u && !i -> Quadrant.DELEGATE
            else -> Quadrant.ELIMINATE
        }
    }

    /** Moves an item to [target] list position, returning the new id order. */
    fun <T> move(list: List<T>, from: Int, to: Int): List<T> {
        if (from !in list.indices) return list
        val m = list.toMutableList()
        val item = m.removeAt(from)
        m.add(to.coerceIn(0, m.size), item)
        return m
    }
}
