package ir.roozaneh.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Backspace
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Loop
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import kotlinx.coroutines.launch
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import ir.roozaneh.app.core.AppContainer
import ir.roozaneh.app.core.AppSettings
import ir.roozaneh.app.core.DateFormatting
import ir.roozaneh.app.ui.components.t
import ir.roozaneh.app.ui.screens.CalendarScreen
import ir.roozaneh.app.ui.screens.DashboardScreen
import ir.roozaneh.app.ui.screens.HabitsScreen
import ir.roozaneh.app.ui.screens.MoreScreen
import ir.roozaneh.app.ui.screens.ProjectsScreen
import ir.roozaneh.app.ui.screens.RemindersScreen
import ir.roozaneh.app.ui.screens.AiHubScreen
import ir.roozaneh.app.ui.screens.ReportsScreen
import ir.roozaneh.app.ui.screens.SearchScreen
import ir.roozaneh.app.ui.screens.SettingsScreen
import ir.roozaneh.app.ui.screens.TaskEditorSheet
import ir.roozaneh.app.ui.screens.TasksScreen
import ir.roozaneh.app.ui.screens.TemplatesScreen
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.FloatingActionButton
import java.time.LocalDate
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState

object Routes {
    const val DASHBOARD = "dashboard"
    const val TASKS = "tasks"
    const val CALENDAR = "calendar"
    const val HABITS = "habits"
    const val MORE = "more"
    const val PROJECTS = "projects"
    const val REPORTS = "reports"
    const val TEMPLATES = "templates"
    const val SEARCH = "search"
    const val REMINDERS = "reminders"
    const val AI = "ai"
    const val FOCUS = "focus"
    const val MATRIX = "matrix"
    const val BOARD = "board"
    const val SETTINGS = "settings"
}

private data class BottomDestination(
    val route: String,
    val icon: ImageVector,
    val fa: String,
    val en: String
)

private val bottomDestinations = listOf(
    BottomDestination(Routes.DASHBOARD, Icons.Outlined.Today, "امروز", "Today"),
    BottomDestination(Routes.TASKS, Icons.Outlined.Checklist, "کارها", "Tasks"),
    BottomDestination(Routes.CALENDAR, Icons.Outlined.CalendarMonth, "تقویم", "Calendar"),
    BottomDestination(Routes.REPORTS, Icons.Outlined.BarChart, "نمودار", "Charts"),
    BottomDestination(Routes.MORE, Icons.Outlined.GridView, "بیشتر", "More")
)

private data class EditorTarget(
    val taskId: Long = 0,
    val day: Long? = null,
    val projectId: Long? = null
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppRoot(container: AppContainer, settings: AppSettings, persian: Boolean) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val route = backStackEntry?.destination?.route ?: Routes.DASHBOARD
    var editor by remember { mutableStateOf<EditorTarget?>(null) }
    var tasksShowHabits by remember { mutableStateOf(false) }
    var openHabitsPane by remember { mutableStateOf(false) }
    val openTask by ir.roozaneh.app.MainActivity.openTaskRequest.collectAsState()
    LaunchedEffect(openTask) {
        openTask?.let {
            editor = EditorTarget(taskId = it)
            ir.roozaneh.app.MainActivity.openTaskRequest.value = null
        }
    }

    val quickAdd by ir.roozaneh.app.MainActivity.quickAddRequest.collectAsState()
    LaunchedEffect(quickAdd) {
        if (quickAdd) {
            editor = EditorTarget()
            ir.roozaneh.app.MainActivity.quickAddRequest.value = false
        }
    }
    val snackbar = remember { androidx.compose.material3.SnackbarHostState() }
    val undoScope = androidx.compose.runtime.rememberCoroutineScope()
    LaunchedEffect(persian) {
        ir.roozaneh.app.core.UndoBus.events.collect { ev ->
            undoScope.launch {
                snackbar.currentSnackbarData?.dismiss()
                val result = snackbar.showSnackbar(
                    message = if (persian) ev.fa else ev.en,
                    actionLabel = if (persian) "بازگردانی" else "Undo",
                    duration = androidx.compose.material3.SnackbarDuration.Short
                )
                if (result == androidx.compose.material3.SnackbarResult.ActionPerformed) ev.undo()
            }
        }
    }

    val openFocus by ir.roozaneh.app.MainActivity.openFocusRequest.collectAsState()
    var pendingFocus by remember { mutableStateOf(false) }
    LaunchedEffect(openFocus) {
        if (openFocus) { pendingFocus = true; ir.roozaneh.app.MainActivity.openFocusRequest.value = false }
    }

    fun go(target: String) {
        navController.navigate(target) {
            launchSingleTop = true
            restoreState = true
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
        }
    }
    LaunchedEffect(pendingFocus) {
        if (pendingFocus) { go(Routes.FOCUS); pendingFocus = false }
    }

    Surface(color = MaterialTheme.colorScheme.background) {
        Scaffold(
            snackbarHost = { androidx.compose.material3.SnackbarHost(snackbar) },
            containerColor = Color.Transparent,
            topBar = {
                CenterAlignedTopAppBar(
                    title = {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                titleFor(route, persian, tasksShowHabits),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            if (route == Routes.DASHBOARD) {
                                Text(
                                    DateFormatting.full(
                                        LocalDate.now().toEpochDay(),
                                        persian,
                                        settings.calendarJalali
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    },
                    navigationIcon = {},
                    actions = {
                        IconButton(onClick = { go(Routes.SETTINGS) }) {
                            Icon(
                                Icons.Outlined.Settings,
                                contentDescription = t(persian, "تنظیمات", "Settings")
                            )
                        }
                    },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = Color.Transparent
                    )
                )
            },
            bottomBar = {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainer, tonalElevation = 3.dp) {
                    bottomDestinations.forEach { destination ->
                        NavigationBarItem(
                            selected = route == destination.route,
                            onClick = { go(destination.route) },
                            icon = {
                                Icon(destination.icon, contentDescription = null)
                            },
                            label = { Text(t(persian, destination.fa, destination.en)) },
                            colors = NavigationBarItemDefaults.colors(
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary
                            )
                        )
                    }
                }
            },
            floatingActionButton = {
                if (route == Routes.DASHBOARD || (route == Routes.TASKS && !tasksShowHabits)) {
                    FloatingActionButton(
                        onClick = { editor = EditorTarget() },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        shape = RoundedCornerShape(20.dp),
                        elevation = androidx.compose.material3.FloatingActionButtonDefaults.elevation(8.dp)
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = t(persian, "کار جدید", "New task"))
                    }
                }
            }
        ) { padding ->
            NavHost(
                navController = navController,
                startDestination = Routes.DASHBOARD,
                modifier = Modifier.padding(padding)
            ) {
                composable(Routes.DASHBOARD) {
                    DashboardScreen(
                        container = container,
                        settings = settings,
                        persian = persian,
                        onOpenTask = { id -> editor = EditorTarget(taskId = id) },
                        onNewTask = { editor = EditorTarget() },
                        onOpenCalendar = { go(Routes.CALENDAR) },
                        onOpenHabits = { openHabitsPane = true; go(Routes.TASKS) },
                        onOpenReports = { go(Routes.REPORTS) },
                        onOpenReminders = { go(Routes.REMINDERS) }
                    )
                }
                composable(Routes.TASKS) {
                    TasksScreen(
                        container = container,
                        settings = settings,
                        persian = persian,
                        onOpenTask = { id -> editor = EditorTarget(taskId = id) },
                        startOnHabits = openHabitsPane,
                        onPaneChange = { habits ->
                            tasksShowHabits = habits
                            if (habits) openHabitsPane = false
                        }
                    )
                }
                composable(Routes.CALENDAR) {
                    CalendarScreen(
                        container = container,
                        settings = settings,
                        persian = persian,
                        onOpenTask = { id -> editor = EditorTarget(taskId = id) },
                        onNewTaskForDay = { day -> editor = EditorTarget(day = day) }
                    )
                }
                composable(Routes.HABITS) {
                    // Kept so old links still work; habits now live under Tasks.
                    TasksScreen(
                        container = container,
                        settings = settings,
                        persian = persian,
                        onOpenTask = { id -> editor = EditorTarget(taskId = id) },
                        startOnHabits = true,
                        onPaneChange = { }
                    )
                }
                composable(Routes.MORE) {
                    MoreScreen(
                        persian = persian,
                        onProjects = { go(Routes.PROJECTS) },
                        onReports = { go(Routes.REPORTS) },
                        onFocus = { go(Routes.FOCUS) },
                        onMatrix = { go(Routes.MATRIX) },
                        onBoard = { go(Routes.BOARD) },
                        onTemplates = { go(Routes.TEMPLATES) },
                        onSearch = { go(Routes.SEARCH) },
                        onReminders = { go(Routes.REMINDERS) },
                        onAiAccess = { go(Routes.AI) },
                        onSettings = { go(Routes.SETTINGS) }
                    )
                }
                composable(Routes.PROJECTS) {
                    ProjectsScreen(
                        container = container,
                        settings = settings,
                        persian = persian,
                        onOpenTask = { id -> editor = EditorTarget(taskId = id) },
                        onNewTaskInProject = { projectId ->
                            editor = EditorTarget(projectId = projectId)
                        }
                    )
                }
                composable(Routes.MATRIX) {
                    ir.roozaneh.app.ui.screens.MatrixScreen(container = container, persian = persian, onOpenTask = { id -> editor = EditorTarget(taskId = id) })
                }
                composable(Routes.BOARD) {
                    ir.roozaneh.app.ui.screens.BoardScreen(container = container, persian = persian, onOpenTask = { id -> editor = EditorTarget(taskId = id) })
                }
                composable(Routes.FOCUS) {
                    ir.roozaneh.app.ui.screens.FocusScreen(container = container, settings = settings, persian = persian)
                }
                composable(Routes.AI) {
                    AiHubScreen(container = container, persian = persian)
                }
                composable(Routes.REPORTS) {
                    ReportsScreen(container = container, persian = persian)
                }
                composable(Routes.TEMPLATES) {
                    TemplatesScreen(
                        container = container,
                        persian = persian,
                        onApplied = { go(Routes.TASKS) }
                    )
                }
                composable(Routes.SEARCH) {
                    SearchScreen(
                        container = container,
                        settings = settings,
                        persian = persian,
                        onOpenTask = { id -> editor = EditorTarget(taskId = id) }
                    )
                }
                composable(Routes.REMINDERS) {
                    RemindersScreen(container = container, settings = settings, persian = persian)
                }
                composable(Routes.SETTINGS) {
                    SettingsScreen(container = container, settings = settings, persian = persian)
                }
            }
        }

        editor?.let { target ->
            TaskEditorSheet(
                container = container,
                taskId = target.taskId,
                presetDay = target.day,
                settings = settings,
                persian = persian,
                onDismiss = { editor = null },
                onSaved = { editor = null },
                presetProjectId = target.projectId
            )
        }
    }
}

private fun titleFor(route: String, persian: Boolean, habitsPane: Boolean = false): String = when (route) {
    Routes.DASHBOARD -> t(persian, "روزانه", "Roozaneh")
    Routes.TASKS -> if (habitsPane) t(persian, "عادت‌ها", "Habits") else t(persian, "کارها", "Tasks")
    Routes.CALENDAR -> t(persian, "تقویم", "Calendar")
    Routes.HABITS -> t(persian, "عادت‌ها", "Habits")
    Routes.MORE -> t(persian, "بیشتر", "More")
    Routes.PROJECTS -> t(persian, "پروژه‌ها", "Projects")
    Routes.REPORTS -> t(persian, "نمودار", "Charts")
    Routes.TEMPLATES -> t(persian, "قالب‌ها", "Templates")
    Routes.SEARCH -> t(persian, "جست‌وجو و آرشیو", "Search & archive")
    Routes.REMINDERS -> t(persian, "یادآوری‌ها", "Reminders")
    Routes.AI -> t(persian, "دستیار هوشمند", "AI assistant")
    Routes.FOCUS -> t(persian, "تمرکز", "Focus")
    Routes.MATRIX -> t(persian, "ماتریس آیزنهاور", "Eisenhower matrix")
    Routes.BOARD -> t(persian, "برد کانبان", "Kanban board")
    Routes.SETTINGS -> t(persian, "تنظیمات", "Settings")
    else -> t(persian, "روزانه", "Roozaneh")
}
