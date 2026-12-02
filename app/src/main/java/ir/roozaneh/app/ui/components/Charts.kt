package ir.roozaneh.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import ir.roozaneh.app.core.PersianText

/*
 * Lightweight Canvas charts. In RTL (Persian) layouts the time axis is mirrored so time
 * flows right-to-left like the text; labels are laid out with Rows that mirror the same way.
 */

@Composable
private fun isRtl() = LocalLayoutDirection.current == LayoutDirection.Rtl

private fun Modifier.mirrorIf(rtl: Boolean) = graphicsLayer(scaleX = if (rtl) -1f else 1f)

@Composable
private fun rememberGrow(key: Any?): Float {
    val anim = remember { Animatable(0f) }
    LaunchedEffect(key) {
        anim.snapTo(0f)
        anim.animateTo(1f, tween(600))
    }
    return anim.value
}

/** Line/area trend for the current period with the previous period dashed behind it. Tap for values. */
@Composable
fun TrendChart(
    current: List<Int>,
    previous: List<Int>?,
    labels: List<String>,
    persian: Boolean,
    color: Color = MaterialTheme.colorScheme.primary,
    height: Dp = 170.dp,
    valueSuffix: String = ""
) {
    val rtl = isRtl()
    var selected by remember(current) { mutableStateOf<Int?>(null) }
    val grow = rememberGrow(current)
    val max = (listOf(current.maxOrNull() ?: 0, previous?.maxOrNull() ?: 0).max()).coerceAtLeast(1)
    val grid = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
    val prevColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
    Column {
        Box(Modifier.fillMaxWidth().height(22.dp)) {
            selected?.let { i ->
                val prevText = previous?.getOrNull(i)?.let { " · " + (if (persian) "قبل " else "prev ") + PersianText.number(it, persian) } ?: ""
                Text(
                    "${labels.getOrElse(i) { "" }}: ${PersianText.number(current.getOrElse(i) { 0 }, persian)}$valueSuffix$prevText",
                    style = MaterialTheme.typography.labelMedium,
                    color = color,
                    modifier = Modifier.align(Alignment.Center)
                )
            }
        }
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(height)
                .mirrorIf(rtl)
                .pointerInput(current) {
                    detectTapGestures { pos ->
                        if (current.isEmpty()) return@detectTapGestures
                        val step = size.width / (current.size - 1).coerceAtLeast(1).toFloat()
                        selected = (pos.x / step).let { kotlin.math.round(it).toInt() }.coerceIn(0, current.lastIndex)
                    }
                }
        ) {
            val n = current.size
            if (n == 0) return@Canvas
            val step = size.width / (n - 1).coerceAtLeast(1)
            fun y(v: Int) = size.height - (v.toFloat() / max) * size.height * 0.92f * grow
            for (g in 0..3) {
                val gy = size.height * g / 3f
                drawLine(grid, Offset(0f, gy), Offset(size.width, gy), strokeWidth = 1f)
            }
            previous?.takeIf { it.isNotEmpty() }?.let { prev ->
                val p = Path()
                prev.take(n).forEachIndexed { i, v -> if (i == 0) p.moveTo(0f, y(v)) else p.lineTo(i * step, y(v)) }
                drawPath(p, prevColor, style = Stroke(width = 3f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f))))
            }
            val line = Path()
            val area = Path()
            current.forEachIndexed { i, v ->
                val x = i * step
                if (i == 0) { line.moveTo(x, y(v)); area.moveTo(x, size.height); area.lineTo(x, y(v)) }
                else { line.lineTo(x, y(v)); area.lineTo(x, y(v)) }
            }
            area.lineTo((n - 1) * step, size.height)
            area.close()
            drawPath(area, Brush.verticalGradient(listOf(color.copy(alpha = 0.35f), color.copy(alpha = 0.02f))))
            drawPath(line, color, style = Stroke(width = 5f, cap = StrokeCap.Round))
            current.forEachIndexed { i, v ->
                if (n <= 31) drawCircle(color, radius = if (i == selected) 9f else 4.5f, center = Offset(i * step, y(v)))
            }
            selected?.let { i -> drawLine(color.copy(alpha = 0.4f), Offset(i * step, 0f), Offset(i * step, size.height), 2f) }
        }
        Spacer(Modifier.height(6.dp))
        AxisLabels(labels)
    }
}

/** Sparse axis labels (about six visible) laid out evenly. */
@Composable
fun AxisLabels(labels: List<String>) {
    val every = (labels.size / 6).coerceAtLeast(1)
    Row(Modifier.fillMaxWidth()) {
        labels.forEachIndexed { i, l ->
            Text(
                if (i % every == 0 || i == labels.lastIndex) l else "",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 1,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

/** Vertical bars (one per bucket) with an optional highlighted bar. */
@Composable
fun BarChart(
    values: List<Int>,
    labels: List<String>,
    color: Color = MaterialTheme.colorScheme.primary,
    height: Dp = 140.dp,
    highlight: Int? = values.lastIndex
) {
    val rtl = isRtl()
    val grow = rememberGrow(values)
    val max = (values.maxOrNull() ?: 0).coerceAtLeast(1)
    Column {
        Canvas(Modifier.fillMaxWidth().height(height).mirrorIf(rtl)) {
            val n = values.size.coerceAtLeast(1)
            val slot = size.width / n
            val w = slot * 0.62f
            values.forEachIndexed { i, v ->
                val h = (v.toFloat() / max) * size.height * grow
                drawRoundRect(
                    if (i == highlight) color else color.copy(alpha = 0.45f),
                    topLeft = Offset(i * slot + (slot - w) / 2, size.height - h.coerceAtLeast(3f)),
                    size = Size(w, h.coerceAtLeast(3f)),
                    cornerRadius = CornerRadius(w / 3, w / 3)
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        AxisLabels(labels)
    }
}

data class Slice(val label: String, val value: Int, val color: Color)

/** Donut with legend. */
@Composable
fun DonutChart(slices: List<Slice>, persian: Boolean, centerTitle: String, size: Dp = 130.dp) {
    val total = slices.sumOf { it.value }.coerceAtLeast(1)
    val grow = rememberGrow(slices)
    val track = MaterialTheme.colorScheme.surfaceVariant
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(contentAlignment = Alignment.Center) {
            Canvas(Modifier.size(size)) {
                val stroke = this.size.minDimension * 0.16f
                val inset = stroke / 2
                val arcSize = Size(this.size.width - stroke, this.size.height - stroke)
                drawArc(track, 0f, 360f, false, Offset(inset, inset), arcSize, style = Stroke(stroke))
                var start = -90f
                slices.forEach { s ->
                    val sweep = 360f * s.value / total * grow
                    drawArc(s.color, start, (sweep - 2f).coerceAtLeast(0f), false, Offset(inset, inset), arcSize, style = Stroke(stroke, cap = StrokeCap.Butt))
                    start += sweep
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(PersianText.number(slices.sumOf { it.value }, persian), style = MaterialTheme.typography.titleLarge)
                Text(centerTitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Spacer(Modifier.width(16.dp))
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            slices.forEach { s ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(10.dp).clip(RoundedCornerShape(3.dp)).background(s.color))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "${s.label} · ${PersianText.number(s.value, persian)} (${PersianText.number(s.value * 100 / total, persian)}٪)",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    }
}

/** Horizontal ranked bars (projects, tags). */
@Composable
fun RankedBars(items: List<Slice>, persian: Boolean) {
    val max = (items.maxOfOrNull { it.value } ?: 0).coerceAtLeast(1)
    val grow = rememberGrow(items)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items.forEach { s ->
            Column {
                Row {
                    Text(s.label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f), maxLines = 1)
                    Text(PersianText.number(s.value, persian), style = MaterialTheme.typography.labelMedium)
                }
                Box(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)).background(MaterialTheme.colorScheme.surfaceVariant)) {
                    Box(
                        Modifier.fillMaxWidth(s.value.toFloat() / max * grow).height(8.dp)
                            .clip(RoundedCornerShape(4.dp)).background(s.color)
                    )
                }
            }
        }
    }
}

/** GitHub-style calendar heatmap: columns = weeks, rows = weekdays (Saturday first). */
@Composable
fun Heatmap(
    columns: List<List<Int?>>,
    color: Color,
    weekdayLabels: List<String>,
    persian: Boolean,
    cell: Dp = 14.dp
) {
    val rtl = isRtl()
    val max = (columns.flatten().filterNotNull().maxOrNull() ?: 0).coerceAtLeast(1)
    val empty = MaterialTheme.colorScheme.surfaceVariant
    Column {
        Row {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                weekdayLabels.forEachIndexed { i, l ->
                    Text(if (i % 2 == 0) l else "", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.height(cell))
                }
            }
            Spacer(Modifier.width(6.dp))
            Canvas(Modifier.fillMaxWidth().height(cell * 7 + 18.dp).mirrorIf(rtl)) {
                val gap = 3.dp.toPx()
                val sizePx = ((size.width - gap * (columns.size - 1)) / columns.size.coerceAtLeast(1)).coerceAtMost(cell.toPx())
                columns.forEachIndexed { w, days ->
                    days.forEachIndexed { d, v ->
                        if (v == null) return@forEachIndexed
                        val c = if (v == 0) empty else color.copy(alpha = 0.25f + 0.75f * v / max)
                        drawRoundRect(
                            c, Offset(w * (sizePx + gap), d * (sizePx + gap)), Size(sizePx, sizePx),
                            CornerRadius(sizePx / 4, sizePx / 4)
                        )
                    }
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
            Text(if (persian) "کم" else "Less", style = MaterialTheme.typography.labelSmall)
            listOf(0f, 0.3f, 0.55f, 0.8f, 1f).forEach { a ->
                Spacer(Modifier.width(3.dp))
                Box(Modifier.size(10.dp).clip(RoundedCornerShape(2.dp)).background(if (a == 0f) empty else color.copy(alpha = 0.25f + 0.75f * a)))
            }
            Spacer(Modifier.width(3.dp))
            Text(if (persian) "زیاد" else "More", style = MaterialTheme.typography.labelSmall)
        }
    }
}

/** Weekday × hour productivity grid. */
@Composable
fun HourWeekdayGrid(grid: List<IntArray>, weekdayLabels: List<String>, persian: Boolean, color: Color) {
    val rtl = isRtl()
    val max = (grid.maxOfOrNull { it.maxOrNull() ?: 0 } ?: 0).coerceAtLeast(1)
    val empty = MaterialTheme.colorScheme.surfaceVariant
    Column {
        Row {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                weekdayLabels.forEach { l ->
                    Text(l, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.height(14.dp))
                }
            }
            Spacer(Modifier.width(6.dp))
            Canvas(Modifier.fillMaxWidth().height(16.dp * 7).mirrorIf(rtl)) {
                val gap = 2.dp.toPx()
                val w = (size.width - gap * 23) / 24
                val h = 14.dp.toPx()
                grid.forEachIndexed { r, row ->
                    row.forEachIndexed { hr, v ->
                        drawRoundRect(
                            if (v == 0) empty else color.copy(alpha = 0.2f + 0.8f * v / max),
                            Offset(hr * (w + gap), r * (h + gap)), Size(w, h), CornerRadius(3f, 3f)
                        )
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(start = 30.dp)) {
            listOf(0, 6, 12, 18, 23).forEachIndexed { i, h ->
                Text(PersianText.number(h, persian), style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f),
                    textAlign = if (i == 0) TextAlign.Start else if (i == 4) TextAlign.End else TextAlign.Center)
            }
        }
    }
}

/** Burndown: remaining open tasks per day with the ideal line. */
@Composable
fun BurndownChart(actual: List<Int>, ideal: List<Float>, labels: List<String>, color: Color) {
    val rtl = isRtl()
    val grow = rememberGrow(actual)
    val max = ((actual.maxOrNull() ?: 0).toFloat()).coerceAtLeast(1f)
    val idealColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
    Column {
        Canvas(Modifier.fillMaxWidth().height(150.dp).mirrorIf(rtl)) {
            val n = actual.size
            if (n < 2) return@Canvas
            val step = size.width / (n - 1)
            fun y(v: Float) = size.height - v / max * size.height * 0.92f * grow
            val ip = Path()
            ideal.forEachIndexed { i, v -> if (i == 0) ip.moveTo(0f, y(v)) else ip.lineTo(i * step, y(v)) }
            drawPath(ip, idealColor, style = Stroke(3f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))))
            val p = Path()
            actual.forEachIndexed { i, v -> if (i == 0) p.moveTo(0f, y(v.toFloat())) else p.lineTo(i * step, y(v.toFloat())) }
            drawPath(p, color, style = Stroke(5f, cap = StrokeCap.Round))
        }
        Spacer(Modifier.height(6.dp))
        AxisLabels(labels)
    }
}
