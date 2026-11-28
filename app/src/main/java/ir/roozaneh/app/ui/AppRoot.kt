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
import ir.roozaneh.app.ui.screens.AiHubScreen
import ir.roozaneh.app.ui.screens.CalendarScreen
import ir.roozaneh.app.ui.screens.DashboardScreen
import ir.roozaneh.app.ui.screens.HabitsScreen
import ir.roozaneh.app.ui.screens.MoreScreen
import ir.roozaneh.app.ui.screens.ProjectsScreen
import ir.roozaneh.app.ui.screens.RemindersScreen
import ir.roozaneh.app.ui.screens.ReportsScreen
import ir.roozaneh.app.ui.screens.SearchScreen
import ir.roozaneh.app.ui.screens.SettingsScreen
import ir.roozaneh.app.ui.screens.TaskEditorSheet
import ir.roozaneh.app.ui.screens.TasksScreen
import ir.roozaneh.app.ui.screens.TemplatesScreen
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.FloatingActionButton
import java.time.LocalDate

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
    BottomDestination(Routes.HABITS, Icons.Outlined.Loop, "عادت‌ها", "Habits"),
    BottomDestination(Routes.MORE, Icons.Outlined.GridView, "بیشتر", "More")
)

/** What the shared task editor should open: a new task, or an existing one. */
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

    fun go(target: String) {
        navController.navigate(target) {
            launchSingleTop = true
            restoreState = true
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
        }
    }

    Surface(color = MaterialTheme.colorScheme.background) {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                CenterAlignedTopAppBar(
                    title = {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                titleFor(route, persian),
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
                NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                    bottomDestinations.forEach { destination ->
                        NavigationBarItem(
                            selected = route == destination.route,
                            onClick = { go(destination.route) },
                            icon = {
                                Icon(destination.icon, contentDescription = null)
                            },
                            label = { Text(t(persian, destination.fa, destination.en)) },
                            colors = NavigationBarItemDefaults.colors(
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer
                            )
                        )
                    }
                }
            },
            floatingActionButton = {
                if (route == Routes.DASHBOARD || route == Routes.TASKS) {
                    FloatingActionButton(
                        onClick = { editor = EditorTarget() },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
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
                        onOpenHabits = { go(Routes.HABITS) },
                        onOpenReports = { go(Routes.REPORTS) }
                    )
                }
                composable(Routes.TASKS) {
                    TasksScreen(
                        container = container,
                        settings = settings,
                        persian = persian,
                        onOpenTask = { id -> editor = EditorTarget(taskId = id) }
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
                    HabitsScreen(container = container, persian = persian)
                }
                composable(Routes.MORE) {
                    MoreScreen(
                        persian = persian,
                        onProjects = { go(Routes.PROJECTS) },
                        onReports = { go(Routes.REPORTS) },
                        onTemplates = { go(Routes.TEMPLATES) },
                        onSearch = { go(Routes.SEARCH) },
                        onReminders = { go(Routes.REMINDERS) },
                        onAi = { go(Routes.AI) },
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
                    RemindersScreen(container = container, persian = persian)
                }
                composable(Routes.AI) {
                    AiHubScreen(container = container, persian = persian)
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

private fun titleFor(route: String, persian: Boolean): String = when (route) {
    Routes.DASHBOARD -> t(persian, "روزانه", "Roozaneh")
    Routes.TASKS -> t(persian, "کارها", "Tasks")
    Routes.CALENDAR -> t(persian, "تقویم", "Calendar")
    Routes.HABITS -> t(persian, "عادت‌ها", "Habits")
    Routes.MORE -> t(persian, "بیشتر", "More")
    Routes.PROJECTS -> t(persian, "پروژه‌ها", "Projects")
    Routes.REPORTS -> t(persian, "گزارش‌ها", "Reports")
    Routes.TEMPLATES -> t(persian, "قالب‌ها", "Templates")
    Routes.SEARCH -> t(persian, "جست‌وجو و آرشیو", "Search & archive")
    Routes.REMINDERS -> t(persian, "یادآوری‌ها", "Reminders")
    Routes.AI -> t(persian, "مرکز هوش مصنوعی", "AI Hub")
    Routes.SETTINGS -> t(persian, "تنظیمات", "Settings")
    else -> t(persian, "روزانه", "Roozaneh")
}

/**
 * PIN + biometric gate shown before the app content when the user enabled a PIN.
 * The PIN never leaves the device: it is verified against the PBKDF2 hash in [ir.roozaneh.app.core.SecureStore].
 */
@Composable
fun LockScreen(
    persian: Boolean,
    biometricEnabled: Boolean,
    onVerifyPin: (String) -> Boolean,
    onBiometricRequest: () -> Unit,
    onUnlocked: () -> Unit
) {
    var pin by rememberSaveable { mutableStateOf("") }
    var error by rememberSaveable { mutableStateOf(false) }
    val maxLength = 8
    val minLength = 4

    fun submit() {
        if (pin.length < minLength) return
        if (onVerifyPin(pin)) {
            error = false
            onUnlocked()
        } else {
            error = true
            pin = ""
        }
    }

    Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 32.dp, vertical = 48.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = CircleShape
            ) {
                Icon(
                    Icons.Outlined.Settings,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier
                        .padding(18.dp)
                        .size(32.dp)
                )
            }
            Spacer(Modifier.height(18.dp))
            Text(
                t(persian, "روزانه قفل است", "Roozaneh is locked"),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(6.dp))
            Text(
                t(persian, "رمز عددی خود را وارد کن", "Enter your numeric PIN"),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(24.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                repeat(maxLength) { index ->
                    val filled = index < pin.length
                    Surface(
                        color = if (filled) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.surfaceVariant,
                        shape = CircleShape,
                        modifier = Modifier.size(if (filled) 14.dp else 12.dp)
                    ) {}
                }
            }

            Spacer(Modifier.height(10.dp))
            Text(
                if (error) t(persian, "رمز اشتباه است", "Wrong PIN") else " ",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
            Spacer(Modifier.height(8.dp))

            val keys = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "", "0", "⌫")
            keys.chunked(3).forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    row.forEach { key ->
                        when (key) {
                            "" -> Spacer(Modifier.width(68.dp).height(56.dp))
                            "⌫" -> IconButton(
                                onClick = { pin = pin.dropLast(1); error = false },
                                modifier = Modifier.size(68.dp)
                            ) {
                                Icon(Icons.Outlined.Backspace, contentDescription = t(persian, "حذف", "Delete"))
                            }
                            else -> OutlinedButton(
                                onClick = {
                                    if (pin.length < maxLength) {
                                        pin += key
                                        error = false
                                        if (pin.length >= maxLength) submit()
                                    }
                                },
                                shape = CircleShape,
                                modifier = Modifier.size(68.dp)
                            ) {
                                Text(key, fontSize = 22.sp, fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
            }

            Spacer(Modifier.height(14.dp))
            TextButton(onClick = ::submit, enabled = pin.length >= minLength) {
                Text(t(persian, "باز کردن", "Unlock"), style = MaterialTheme.typography.titleSmall)
            }
            if (biometricEnabled) {
                Spacer(Modifier.height(4.dp))
                TextButton(onClick = onBiometricRequest) {
                    Icon(Icons.Outlined.Fingerprint, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(t(persian, "استفاده از اثر انگشت", "Use fingerprint"))
                }
            }
        }
    }
}
