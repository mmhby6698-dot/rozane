package ir.roozaneh.app.core.focus

/** Pomodoro state. Pure data + transitions so it can be unit-tested and persisted. */
enum class FocusPhase { IDLE, FOCUS, BREAK }

data class FocusState(
    val phase: FocusPhase = FocusPhase.IDLE,
    val taskId: Long? = null,
    val taskTitle: String? = null,
    /** When the current phase was first started (for the session log). */
    val startedAt: Long = 0,
    /** Planned length of the current phase. */
    val plannedMs: Long = 0,
    /** Wall-clock end while running; 0 while paused. */
    val endsAt: Long = 0,
    /** Remaining time while paused; 0 while running. */
    val pausedRemainingMs: Long = 0,
    /** Total time spent paused in this phase (excluded from focused time). */
    val pausedTotalMs: Long = 0,
    val pausedAt: Long = 0,
    val completedCycles: Int = 0
) {
    val running: Boolean get() = phase != FocusPhase.IDLE && endsAt > 0
    val paused: Boolean get() = phase != FocusPhase.IDLE && endsAt == 0L

    fun remainingMs(now: Long): Long = when {
        phase == FocusPhase.IDLE -> 0
        paused -> pausedRemainingMs
        else -> (endsAt - now).coerceAtLeast(0)
    }

    fun progress(now: Long): Float =
        if (plannedMs <= 0) 0f else (1f - remainingMs(now).toFloat() / plannedMs).coerceIn(0f, 1f)

    /** Seconds actually focused so far (wall time minus pauses, capped at the plan). */
    fun focusedSeconds(now: Long): Int {
        if (phase == FocusPhase.IDLE) return 0
        val pausedNow = if (paused) now - pausedAt else 0
        val elapsed = now - startedAt - pausedTotalMs - pausedNow
        return (elapsed.coerceIn(0, plannedMs) / 1000).toInt()
    }
}

/** A finished focus block to write to focus_sessions. */
data class FocusRecord(val taskId: Long?, val startedAt: Long, val seconds: Int, val completed: Boolean)

object FocusMachine {
    /** Sessions shorter than this are not worth logging when stopped early. */
    const val MIN_LOG_SECONDS = 60

    fun start(state: FocusState, minutes: Int, taskId: Long?, title: String?, now: Long) = FocusState(
        phase = FocusPhase.FOCUS,
        taskId = taskId,
        taskTitle = title,
        startedAt = now,
        plannedMs = minutes * 60_000L,
        endsAt = now + minutes * 60_000L,
        completedCycles = state.completedCycles
    )

    fun startBreak(state: FocusState, minutes: Int, now: Long) = state.copy(
        phase = FocusPhase.BREAK, startedAt = now, plannedMs = minutes * 60_000L,
        endsAt = now + minutes * 60_000L, pausedRemainingMs = 0, pausedTotalMs = 0, pausedAt = 0
    )

    fun pause(state: FocusState, now: Long): FocusState =
        if (!state.running) state else state.copy(pausedRemainingMs = state.remainingMs(now), endsAt = 0, pausedAt = now)

    fun resume(state: FocusState, now: Long): FocusState =
        if (!state.paused) state else state.copy(
            endsAt = now + state.pausedRemainingMs, pausedRemainingMs = 0,
            pausedTotalMs = state.pausedTotalMs + (now - state.pausedAt), pausedAt = 0
        )

    /**
     * Ends the current phase. Returns the new (idle) state and the record to log, if any.
     * A focus phase that reached its end is "completed"; stopped early it is logged only if
     * it lasted at least [MIN_LOG_SECONDS]. Breaks are never logged.
     */
    fun finish(state: FocusState, now: Long, reachedEnd: Boolean): Pair<FocusState, FocusRecord?> {
        if (state.phase != FocusPhase.FOCUS) return FocusState(completedCycles = state.completedCycles) to null
        val seconds = if (reachedEnd) (state.plannedMs / 1000).toInt() else state.focusedSeconds(now)
        val record = if (reachedEnd || seconds >= MIN_LOG_SECONDS) FocusRecord(state.taskId, state.startedAt, seconds, reachedEnd) else null
        val cycles = state.completedCycles + if (reachedEnd) 1 else 0
        return FocusState(taskId = state.taskId, taskTitle = state.taskTitle, completedCycles = cycles) to record
    }

    /** Every 4th completed focus gets a long break (3×). */
    fun breakMinutes(cycles: Int, base: Int): Int = if (cycles > 0 && cycles % 4 == 0) base * 3 else base
}
