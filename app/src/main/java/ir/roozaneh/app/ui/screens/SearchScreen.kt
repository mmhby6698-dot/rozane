package ir.roozaneh.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.roozaneh.app.core.AppContainer
import ir.roozaneh.app.core.AppSettings
import ir.roozaneh.app.ui.components.EmptyState
import ir.roozaneh.app.ui.components.TaskCard
import ir.roozaneh.app.ui.components.t
import ir.roozaneh.app.ui.vm.SearchViewModel
import ir.roozaneh.app.ui.vm.containerViewModel

@Composable
fun SearchScreen(
    container: AppContainer,
    settings: AppSettings,
    persian: Boolean,
    onOpenTask: (Long) -> Unit
) {
    val vm = containerViewModel(container) { SearchViewModel(it) }
    val query by vm.query.collectAsStateWithLifecycle()
    val results by vm.results.collectAsStateWithLifecycle()
    val archived by vm.archivedTasks.collectAsStateWithLifecycle()
    var tab by remember { mutableStateOf(0) }

    Column(Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = tab) {
            Tab(
                selected = tab == 0,
                onClick = { tab = 0 },
                text = { Text(t(persian, "جست‌وجو", "Search")) }
            )
            Tab(
                selected = tab == 1,
                onClick = { tab = 1 },
                text = { Text(t(persian, "بایگانی", "Archive")) }
            )
        }
        if (tab == 0) {
            OutlinedTextField(
                value = query,
                onValueChange = vm::setQuery,
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                placeholder = { Text(t(persian, "عنوان یا توضیح کار...", "Search task title or notes...")) },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                singleLine = true
            )
            if (results.isEmpty()) {
                EmptyState(
                    icon = Icons.Outlined.Search,
                    title = if (query.isBlank()) t(persian, "چه چیزی را جست‌وجو می‌کنی؟", "What are you looking for?")
                    else t(persian, "نتیجه‌ای پیدا نشد", "No results"),
                    subtitle = t(
                        persian,
                        "در عنوان و توضیحات همه کارها جست‌وجو می‌شود.",
                        "Searches titles and notes of all tasks."
                    )
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(results, key = { it.task.id }) { item ->
                        TaskCard(
                            modifier = Modifier.animateItem(),
                            item = item,
                            persian = persian,
                            calendarJalali = settings.calendarJalali,
                            onClick = { onOpenTask(item.task.id) },
                            onToggle = { vm.toggle(item) }
                        )
                    }
                }
            }
        } else {
            if (archived.isEmpty()) {
                EmptyState(
                    icon = Icons.Outlined.Restore,
                    title = t(persian, "بایگانی خالی است", "Archive is empty"),
                    subtitle = t(
                        persian,
                        "کارهای بایگانی‌شده اینجا نگه داشته می‌شوند و حذف نمی‌شوند.",
                        "Archived tasks are kept here, not deleted."
                    )
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(archived, key = { it.task.id }) { item ->
                        Row(Modifier.animateItem()) {
                            TaskCard(
                                item = item,
                                persian = persian,
                                calendarJalali = settings.calendarJalali,
                                onClick = { onOpenTask(item.task.id) },
                                onToggle = { vm.toggle(item) },
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { vm.restore(item) }) {
                                Icon(Icons.Outlined.Restore, contentDescription = t(persian, "بازگردانی", "Restore"))
                            }
                            IconButton(onClick = { vm.purge(item) }) {
                                Icon(
                                    Icons.Outlined.Delete,
                                    contentDescription = t(persian, "حذف", "Delete"),
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
