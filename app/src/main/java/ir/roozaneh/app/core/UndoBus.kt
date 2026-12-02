package ir.roozaneh.app.core

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow

/** One undoable action shown as a snackbar ("Task deleted · Undo"). */
class UndoEvent(val fa: String, val en: String, val undo: suspend () -> Unit)

object UndoBus {
    private val _events = MutableSharedFlow<UndoEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<UndoEvent> = _events

    fun post(event: UndoEvent) {
        _events.tryEmit(event)
    }
}
