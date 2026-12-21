package ir.roozaneh.app.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.outlined.WbTwilight
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ir.roozaneh.app.ui.components.priorityColor
import ir.roozaneh.app.ui.components.priorityLabel
import ir.roozaneh.app.ui.components.t
import java.time.LocalDate
import java.time.LocalTime

/** 1-tap date/time presets directly in the main area of TaskEditorSheet to reduce friction. */
@Composable
internal fun QuickTimePresetsRow(
    persian: Boolean,
    onSelect: (epochDay: Long, minutesOfDay: Int) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        AssistChip(
            onClick = { onSelect(LocalDate.now().toEpochDay(), 18 * 60) },
            leadingIcon = { Icon(Icons.Outlined.WbTwilight, contentDescription = null, modifier = Modifier.size(16.dp)) },
            label = { Text(t(persian, "امروز عصر", "Today 6 PM")) }
        )
        AssistChip(
            onClick = { onSelect(LocalDate.now().plusDays(1).toEpochDay(), 9 * 60) },
            leadingIcon = { Icon(Icons.Outlined.WbSunny, contentDescription = null, modifier = Modifier.size(16.dp)) },
            label = { Text(t(persian, "فردا ۹ صبح", "Tomorrow 9 AM")) }
        )
        AssistChip(
            onClick = {
                val now = LocalTime.now()
                val totalMin = now.hour * 60 + now.minute + 60
                val dayOffset = if (totalMin >= 24 * 60) 1L else 0L
                val minOfDay = totalMin % (24 * 60)
                onSelect(LocalDate.now().plusDays(dayOffset).toEpochDay(), minOfDay)
            },
            leadingIcon = { Icon(Icons.Outlined.AccessTime, contentDescription = null, modifier = Modifier.size(16.dp)) },
            label = { Text(t(persian, "۱ ساعت دیگه", "In 1 hour")) }
        )
    }
}

/** Compact inline priority selector chips so users don't need to expand "More details". */
@Composable
internal fun InlinePriorityRow(
    selectedPriority: Int,
    persian: Boolean,
    onSelect: (Int) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(0, 1, 2, 3).forEach { level ->
                val color = priorityColor(level)
                FilterChip(
                    selected = selectedPriority == level,
                    onClick = { onSelect(level) },
                    leadingIcon = {
                        Icon(
                            if (level == 3) Icons.Outlined.Bolt else Icons.Outlined.Flag,
                            contentDescription = priorityLabel(level, persian),
                            tint = if (selectedPriority == level) color else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(15.dp)
                        )
                    },
                    label = { Text(priorityLabel(level, persian), style = MaterialTheme.typography.labelMedium) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = color.copy(alpha = 0.16f),
                        selectedLabelColor = color
                    )
                )
            }
        }
    }
}
