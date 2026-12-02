package ir.roozaneh.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.ViewKanban
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ir.roozaneh.app.ui.components.SectionTitle
import ir.roozaneh.app.ui.components.t
import ir.roozaneh.app.ui.theme.Amber
import ir.roozaneh.app.ui.theme.Coral
import ir.roozaneh.app.ui.theme.Mint
import ir.roozaneh.app.ui.theme.Violet

@Composable
fun MoreScreen(
    persian: Boolean,
    onProjects: () -> Unit,
    onReports: () -> Unit,
    onFocus: () -> Unit,
    onMatrix: () -> Unit,
    onBoard: () -> Unit,
    onTemplates: () -> Unit,
    onSearch: () -> Unit,
    onReminders: () -> Unit,
    onAiAccess: () -> Unit,
    onSettings: () -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Outlined.Widgets,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            t(persian, "همه ماژول‌ها", "All modules"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            t(
                                persian,
                                "پروژه‌ها، گزارش‌ها، قالب‌ها، جست‌وجو و یادآوری‌ها",
                                "Projects, reports, templates, search and reminders"
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                        )
                    }
                }
            }
        }

        item { SectionTitle(t(persian, "کار و برنامه‌ریزی", "Work & planning")) }

        item {
            MoreRow(
                icon = Icons.Outlined.FolderOpen,
                tint = Violet,
                title = t(persian, "پروژه‌ها", "Projects"),
                subtitle = t(persian, "گروه‌بندی کارها و پیشرفت هر پروژه", "Group tasks and track progress per project"),
                persian = persian,
                onClick = onProjects
            )
        }
        item {
            MoreRow(
                icon = Icons.Outlined.Description,
                tint = Mint,
                title = t(persian, "قالب‌ها", "Templates"),
                subtitle = t(persian, "شروع سریع از قالب‌های آماده یا پروژه‌های خودت", "Start fast from built-ins or your own projects"),
                persian = persian,
                onClick = onTemplates
            )
        }
        item {
            MoreRow(
                icon = Icons.Outlined.Search,
                tint = Amber,
                title = t(persian, "جست‌وجو و آرشیو", "Search & archive"),
                subtitle = t(persian, "یافتن کارها، بازیابی و پاک‌سازی آرشیو", "Find tasks, restore and purge the archive"),
                persian = persian,
                onClick = onSearch
            )
        }

        item { SectionTitle(t(persian, "بهره‌وری", "Productivity")) }
        item {
            MoreRow(
                icon = Icons.Outlined.Timer,
                tint = Coral,
                title = t(persian, "تایمر تمرکز (پومودورو)", "Focus timer (Pomodoro)"),
                subtitle = t(persian, "تمرکز روی یک کار، با ثبت زمان در گزارش‌ها", "Focus on a task; time goes into Reports"),
                persian = persian,
                onClick = onFocus
            )
        }
        item {
            MoreRow(
                icon = Icons.Outlined.GridView,
                tint = Violet,
                title = t(persian, "ماتریس آیزنهاور", "Eisenhower matrix"),
                subtitle = t(persian, "فوری/مهم — تصمیم بگیر چه کاری اول", "Urgent vs important — decide what comes first"),
                persian = persian,
                onClick = onMatrix
            )
        }
        item {
            MoreRow(
                icon = Icons.Outlined.ViewKanban,
                tint = Mint,
                title = t(persian, "برد کانبان", "Kanban board"),
                subtitle = t(persian, "انجام‌نشده، در حال انجام، انجام‌شده برای هر پروژه", "To do, doing, done per project"),
                persian = persian,
                onClick = onBoard
            )
        }

        item { SectionTitle(t(persian, "پیگیری", "Tracking")) }

        item {
            MoreRow(
                icon = Icons.Outlined.BarChart,
                tint = Coral,
                title = t(persian, "نمودار پیشرفت", "Progress charts"),
                subtitle = t(persian, "روند، نقشه حرارتی، عادت‌ها و تفکیک پروژه‌ها", "Trends, heatmaps, habits and project breakdowns"),
                persian = persian,
                onClick = onReports
            )
        }
        item {
            MoreRow(
                icon = Icons.Outlined.NotificationsActive,
                tint = Amber,
                title = t(persian, "یادآوری‌ها", "Reminders"),
                subtitle = t(persian, "زمان‌بندی‌های آینده و وضعیت دسترسی اعلان", "Upcoming alarms and notification permission state"),
                persian = persian,
                onClick = onReminders
            )
        }

        item { SectionTitle(t(persian, "هوش مصنوعی", "AI")) }

        item {
            MoreRow(
                icon = Icons.Outlined.Link,
                tint = Violet,
                title = t(persian, "اتصال به AI", "Connect to AI"),
                subtitle = t(persian, "یک لینک موقت بساز تا AI بتواند زنده با اپ کار کند", "Generate a temporary link so AI can work with the app live"),
                persian = persian,
                onClick = onAiAccess
            )
        }

        item { SectionTitle(t(persian, "تنظیمات", "Settings")) }

        item {
            MoreRow(
                icon = Icons.Outlined.Settings,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                title = t(persian, "تنظیمات", "Settings"),
                subtitle = t(persian, "ظاهر، زبان، امنیت، اعلان‌ها و پشتیبان‌گیری", "Appearance, language, security, notifications and backup"),
                persian = persian,
                onClick = onSettings
            )
        }

        item {
            Text(
                t(
                    persian,
                    "ویجت «امروز» را از صفحه اصلی گوشی اضافه کن؛ داده‌ها کاملاً آفلاین روی همین دستگاه می‌مانند.",
                    "Add the Today widget from your home screen; all data stays offline on this device."
                ),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }
    }
}

@Composable
private fun MoreRow(
    icon: ImageVector,
    tint: Color,
    title: String,
    subtitle: String,
    persian: Boolean,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = tint.copy(alpha = 0.14f),
                shape = RoundedCornerShape(12.dp)
            ) {
                Box(Modifier.size(38.dp), contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.width(8.dp))
            Icon(
                if (persian) Icons.Outlined.ChevronLeft else Icons.Outlined.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
