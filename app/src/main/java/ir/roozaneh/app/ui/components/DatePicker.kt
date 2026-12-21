package ir.roozaneh.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import ir.roozaneh.app.core.DateFormatting
import ir.roozaneh.app.core.Jalali
import ir.roozaneh.app.core.PersianText
import java.time.LocalDate

/** Month-grid date picker for the Jalali (Saturday-first) or Gregorian calendar, with shortcuts. */
@Composable
fun CalendarDatePickerDialog(
    currentDay: Long?,
    jalali: Boolean,
    persian: Boolean,
    onDismiss: () -> Unit,
    onPick: (Long?) -> Unit
) {
    val today = LocalDate.now().toEpochDay()
    var selected by remember { mutableLongStateOf(currentDay ?: today) }
    val start = currentDay ?: today
    var year by remember { mutableIntStateOf(if (jalali) Jalali.fromEpochDay(start)[0] else LocalDate.ofEpochDay(start).year) }
    var month by remember { mutableIntStateOf(if (jalali) Jalali.fromEpochDay(start)[1] else LocalDate.ofEpochDay(start).monthValue) }

    val first = if (jalali) Jalali.toEpochDay(year, month, 1) else LocalDate.of(year, month, 1).toEpochDay()
    val length = if (jalali) Jalali.monthLength(year, month) else LocalDate.of(year, month, 1).lengthOfMonth()
    val lead = Jalali.weekdaySatFirst(first)
    val title = if (jalali) DateFormatting.monthYear(year, month, persian)
    else LocalDate.of(year, month, 1).month.getDisplayName(java.time.format.TextStyle.FULL, java.util.Locale.ENGLISH) + " " + year

    fun shift(by: Int) {
        var m = month + by
        var y = year
        if (m < 1) { m = 12; y-- }
        if (m > 12) { m = 1; y++ }
        month = m; year = y
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = null,
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AssistChip(onClick = { onPick(today) }, label = { Text(t(persian, "امروز", "Today")) })
                    AssistChip(onClick = { onPick(today + 1) }, label = { Text(t(persian, "فردا", "Tomorrow")) })
                    AssistChip(onClick = { onPick(today + 7) }, label = { Text(t(persian, "هفته بعد", "Next week")) })
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { shift(-1) }) { Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, t(persian, "ماه قبل", "Previous month")) }
                    Text(title, modifier = Modifier.weight(1f), textAlign = TextAlign.Center, style = MaterialTheme.typography.titleMedium)
                    IconButton(onClick = { shift(1) }) { Icon(Icons.AutoMirrored.Outlined.KeyboardArrowLeft, t(persian, "ماه بعد", "Next month")) }
                }
                val names = if (persian) listOf("ش", "ی", "د", "س", "چ", "پ", "ج") else listOf("Sa", "Su", "Mo", "Tu", "We", "Th", "Fr")
                Row(Modifier.fillMaxWidth()) {
                    names.forEach { Text(it, Modifier.weight(1f), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                }
                val cells = lead + length
                val rows = (cells + 6) / 7
                for (r in 0 until rows) {
                    Row(Modifier.fillMaxWidth()) {
                        for (c in 0 until 7) {
                            val index = r * 7 + c - lead
                            Box(Modifier.weight(1f).aspectRatio(1f).padding(2.dp), contentAlignment = Alignment.Center) {
                                if (index in 0 until length) {
                                    val day = first + index
                                    val isSel = day == selected
                                    val isToday = day == today
                                    Box(
                                        Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(1f)
                                            .clip(CircleShape)
                                            .background(if (isSel) MaterialTheme.colorScheme.primary else androidx.compose.ui.graphics.Color.Transparent)
                                            .then(if (isToday && !isSel) Modifier.border(1.dp, MaterialTheme.colorScheme.primary, CircleShape) else Modifier)
                                            .clickable { selected = day },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            PersianText.number(index + 1, persian),
                                            color = if (isSel) MaterialTheme.colorScheme.onPrimary else if (c == 6) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                                            fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                Text(
                    DateFormatting.full(selected, persian, jalali) + " · " + DateFormatting.weekday(selected, persian, short = false),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = { TextButton(onClick = { onPick(selected) }) { Text(t(persian, "تأیید", "OK")) } },
        dismissButton = { TextButton(onClick = { onPick(null) }) { Text(t(persian, "حذف تاریخ", "Clear date")) } }
    )
}
