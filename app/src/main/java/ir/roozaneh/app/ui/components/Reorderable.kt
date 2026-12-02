package ir.roozaneh.app.ui.components

import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import ir.roozaneh.app.core.stats.Planning

/**
 * A vertical list whose items can be long-pressed and dragged to a new position.
 * [onReorder] receives the final key order once the drag ends.
 */
@Composable
fun <T> ReorderableColumn(
    items: List<T>,
    key: (T) -> Long,
    onReorder: (List<Long>) -> Unit,
    spacing: Dp = 8.dp,
    modifier: Modifier = Modifier,
    content: @Composable (item: T, dragging: Boolean) -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val spacingPx = with(LocalDensity.current) { spacing.toPx() }
    var order by remember(items.map(key)) { mutableStateOf(items.map(key)) }
    val heights = remember { mutableStateMapOf<Long, Int>() }
    var draggingId by remember { mutableStateOf<Long?>(null) }
    var offset by remember { mutableFloatStateOf(0f) }
    val byKey = items.associateBy(key)

    Column(modifier, verticalArrangement = Arrangement.spacedBy(spacing)) {
        order.forEach { id ->
            val item = byKey[id] ?: return@forEach
            val dragging = draggingId == id
            Box(
                Modifier
                    .zIndex(if (dragging) 1f else 0f)
                    .onSizeChanged { heights[id] = it.height }
                    .graphicsLayer { translationY = if (dragging) offset else 0f; scaleX = if (dragging) 1.03f else 1f; scaleY = scaleX }
                    .then(if (dragging) Modifier.shadow(12.dp, androidx.compose.foundation.shape.RoundedCornerShape(18.dp)) else Modifier)
                    .pointerInput(id) {
                        detectDragGesturesAfterLongPress(
                            onDragStart = { haptics.performHapticFeedback(HapticFeedbackType.LongPress); draggingId = id; offset = 0f },
                            onDragEnd = { draggingId = null; offset = 0f; onReorder(order) },
                            onDragCancel = { draggingId = null; offset = 0f },
                            onDrag = { change, amount ->
                                change.consume()
                                offset += amount.y
                                val idx = order.indexOf(id)
                                if (offset > 0 && idx < order.lastIndex) {
                                    val next = (heights[order[idx + 1]] ?: 0) + spacingPx
                                    if (offset > next / 2) { order = Planning.move(order, idx, idx + 1); offset -= next }
                                } else if (offset < 0 && idx > 0) {
                                    val prev = (heights[order[idx - 1]] ?: 0) + spacingPx
                                    if (-offset > prev / 2) { order = Planning.move(order, idx, idx - 1); offset += prev }
                                }
                            }
                        )
                    }
            ) { content(item, dragging) }
        }
    }
}
