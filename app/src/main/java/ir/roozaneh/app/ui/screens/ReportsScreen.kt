package ir.roozaneh.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.TrendingDown
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.roozaneh.app.core.AppContainer
import ir.roozaneh.app.core.DateFormatting
import ir.roozaneh.app.core.Jalali
import ir.roozaneh.app.core.PersianText
import ir.roozaneh.app.core.stats.Metrics
import ir.roozaneh.app.core.stats.Period
import ir.roozaneh.app.core.stats.ReportImage
import ir.roozaneh.app.ui.components.BarChart
import ir.roozaneh.app.ui.components.BurndownChart
import ir.roozaneh.app.ui.components.DonutChart
import ir.roozaneh.app.ui.components.EmptyState
import ir.roozaneh.app.ui.components.Heatmap
import ir.roozaneh.app.ui.components.HourWeekdayGrid
import ir.roozaneh.app.ui.components.RankedBars
import ir.roozaneh.app.ui.components.SectionTitle
import ir.roozaneh.app.ui.components.Slice
import ir.roozaneh.app.ui.components.TrendChart
import ir.roozaneh.app.ui.components.priorityColor
import ir.roozaneh.app.ui.components.priorityLabel
import ir.roozaneh.app.ui.components.t
import ir.roozaneh.app.ui.theme.Amber
import ir.roozaneh.app.ui.theme.Coral
import ir.roozaneh.app.ui.theme.Mint
import ir.roozaneh.app.ui.theme.Violet
import ir.roozaneh.app.ui.vm.ReportUi
import ir.roozaneh.app.ui.vm.ReportsViewModel
import ir.roozaneh.app.ui.vm.containerViewModel
import java.time.LocalDate

private val WEEK_FA = listOf("ش", "ی", "د", "س", "چ", "پ", "ج")
private val WEEK_EN_SAT = listOf("Sa", "Su", "Mo", "Tu", "We", "Th", "Fr")
private val WEEK_EN_MON = listOf("Mo", "Tu", "We", "Th", "Fr", "Sa", "Su")

@Composable
fun ReportsScreen(container: AppContainer, persian: Boolean) {
    val vm = containerViewModel(container) { ReportsViewModel(it) }
    val ui by vm.ui.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val s = ui.summary
    val p = ui.previous
    val period = ui.controls.period
    val title = periodTitle(ui, persian)
    val labels = bucketLabels(ui, persian)
    val satFirst = ui.jalali
    val heatLabels = if (persian) WEEK_FA else if (satFirst) WEEK_EN_SAT else WEEK_EN_MON

    var chartFocus by remember { mutableStateOf("overview") }
    var detailsExpanded by remember { mutableStateOf(false) }
    fun show(id: String) = chartFocus == id || (chartFocus == "overview" && detailsExpanded)
    fun showTop(id: String) = chartFocus == "overview" || chartFocus == id

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Period picker
        item {
            Column {
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    Period.entries.forEachIndexed { i, per ->
                        SegmentedButton(
                            selected = period == per,
                            onClick = { vm.setPeriod(per) },
                            shape = SegmentedButtonDefaults.itemShape(i, Period.entries.size)
                        ) {
                            Text(
                                when (per) {
                                    Period.DAY -> t(persian, "روز", "Day")
                                    Period.WEEK -> t(persian, "هفته", "Week")
                                    Period.MONTH -> t(persian, "ماه", "Month")
                                    Period.YEAR -> t(persian, "سال", "Year")
                                }
                            )
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { vm.shift(-1) }) {
                        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, t(persian, "دوره قبل", "Previous"))
                    }
                    Text(title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                    IconButton(onClick = { vm.shift(1) }, enabled = ui.controls.offset < 0) {
                        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowLeft, t(persian, "دوره بعد", "Next"))
                    }
                    IconButton(onClick = {
                        if (s == null) return@IconButton
                        ReportImage.share(
                            context,
                            ReportImage.Content(
                                title = t(persian, "گزارش روزانه", "Roozaneh report"),
                                subtitle = title,
                                kpis = listOf(
                                    t(persian, "انجام‌شده", "Completed") to PersianText.number(s.completed, persian),
                                    t(persian, "نرخ تکمیل", "Completion") to pct(s.completionRate, persian),
                                    t(persian, "به‌موقع", "On time") to pct(s.onTimeRate, persian),
                                    t(persian, "دقیقه تمرکز", "Focus min") to PersianText.number(s.focusMinutes, persian)
                                ),
                                bars = ui.trend,
                                insights = ui.insights.map { if (persian) it.fa else it.en },
                                footer = t(persian, "ساخته‌شده با روزانه", "Made with Roozaneh"),
                                rtl = persian
                            ),
                            t(persian, "اشتراک گزارش", "Share report")
                        )
                    }) { Icon(Icons.Outlined.Share, t(persian, "اشتراک", "Share")) }
                }
            }
        }

        if (!ui.loaded || s == null || p == null) return@LazyColumn

        item {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(
                    "overview" to t(persian, "نمای کلی", "Overview"),
                    "trend" to t(persian, "روند", "Trend"),
                    "heat" to t(persian, "نقشه حرارتی", "Heatmap"),
                    "habits" to t(persian, "عادت‌ها", "Habits"),
                    "break" to t(persian, "تفکیک", "Breakdown"),
                    "hours" to t(persian, "ساعت‌ها", "Hours"),
                    "burn" to t(persian, "فرسایش", "Burndown"),
                    "focus" to t(persian, "تمرکز", "Focus")
                ).forEach { (id, label) ->
                    FilterChip(selected = chartFocus == id, onClick = { chartFocus = id }, label = { Text(label) })
                }
            }
        }

        if (showTop("overview")) item {
            ir.roozaneh.app.ui.theme.HeroHeader(Modifier.fillMaxWidth()) {
                Text(title, style = MaterialTheme.typography.labelLarge, color = ir.roozaneh.app.ui.theme.heroContentColor().copy(alpha = 0.85f))
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(PersianText.number(s.completed, persian), style = MaterialTheme.typography.displaySmall, color = ir.roozaneh.app.ui.theme.heroContentColor(), fontWeight = FontWeight.Bold)
                    Spacer(Modifier.width(8.dp))
                    Text(t(persian, "کار انجام شد", "tasks done"), style = MaterialTheme.typography.titleMedium, color = ir.roozaneh.app.ui.theme.heroContentColor().copy(alpha = 0.9f), modifier = Modifier.padding(bottom = 6.dp))
                }
                Metrics.delta(s.completed, p.completed)?.let { d ->
                    Text(
                        (if (d >= 0) "▲ " else "▼ ") + PersianText.number(kotlin.math.abs(d), persian) + t(persian, "٪ نسبت به دوره قبل", "% vs previous period"),
                        style = MaterialTheme.typography.bodyMedium, color = ir.roozaneh.app.ui.theme.heroContentColor()
                    )
                }
                ui.insights.firstOrNull()?.let { Text(if (persian) it.fa else it.en, style = MaterialTheme.typography.bodySmall, color = ir.roozaneh.app.ui.theme.heroContentColor().copy(alpha = 0.85f), modifier = Modifier.padding(top = 6.dp)) }
            }
        }

        if (showTop("overview")) item {
            ChartCard(t(persian, "مرور و بینش‌ها", "Review & insights"), null) {
                ui.insights.forEach { ins ->
                    Row(Modifier.padding(vertical = 5.dp), verticalAlignment = Alignment.Top) {
                        Icon(
                            if (ins.positive) Icons.Outlined.AutoAwesome else Icons.Outlined.TrendingDown,
                            null, tint = if (ins.positive) Mint else Coral, modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(if (persian) ins.fa else ins.en, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                s.avgLeadDays?.let {
                    Text(
                        t(persian, "میانگین فاصله ایجاد تا انجام: ", "Average time to finish: ") +
                            PersianText.digits(String.format(java.util.Locale.US, "%.1f", it), persian) + t(persian, " روز", " days"),
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
            }
        }

        if (showTop("overview") || showTop("trend")) item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Kpi(t(persian, "انجام‌شده", "Completed"), PersianText.number(s.completed, persian), Metrics.delta(s.completed, p.completed), persian, Mint, Modifier.weight(1f))
                    Kpi(t(persian, "نرخ تکمیل", "Completion rate"), pct(s.completionRate, persian), diff(s.completionRate, p.completionRate), persian, Violet, Modifier.weight(1f), points = true)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Kpi(t(persian, "انجام به‌موقع", "On-time"), pct(s.onTimeRate, persian), diff(s.onTimeRate, p.onTimeRate), persian, Amber, Modifier.weight(1f), points = true)
                    Kpi(t(persian, "تمرکز (دقیقه)", "Focus (min)"), PersianText.number(s.focusMinutes, persian), Metrics.delta(s.focusMinutes, p.focusMinutes), persian, Violet, Modifier.weight(1f))
                }
                if (detailsExpanded || chartFocus != "overview") {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Kpi(t(persian, "ایجادشده", "Created"), PersianText.number(s.created, persian), Metrics.delta(s.created, p.created), persian, Mint, Modifier.weight(1f), goodWhenUp = null)
                        Kpi(t(persian, "روز فعال", "Active days"), PersianText.number(s.activeDays, persian), Metrics.delta(s.activeDays, p.activeDays), persian, Amber, Modifier.weight(1f))
                        Kpi(t(persian, "عقب‌افتاده", "Overdue"), PersianText.number(s.overdueOpen, persian), null, persian, Coral, Modifier.weight(1f))
                    }
                }
            }
        }

        if (showTop("trend") || showTop("overview")) item {
            ChartCard(t(persian, "روند انجام کارها", "Completion trend"), t(persian, "خط‌چین: دوره قبل · برای جزئیات لمس کنید", "Dashed: previous period · tap for details")) {
                val dayMode = period == Period.DAY
                val trendValues = if (dayMode) ui.hourTrend else ui.trend
                val prevValues = if (dayMode) ui.previousHourTrend else ui.previousTrend
                val trendLabels = if (dayMode) (0..23).map { PersianText.number(it, persian) } else labels
                TrendChart(trendValues, prevValues, trendLabels, persian, color = MaterialTheme.colorScheme.primary, height = 220.dp)
            }
        }

        if (chartFocus == "overview") item {
            DetailedChartsToggle(
                expanded = detailsExpanded,
                persian = persian,
                onToggle = { detailsExpanded = !detailsExpanded }
            )
        }

        if (show("heat")) item {
            ChartCard(t(persian, "نقشه حرارتی کارها (۱۸ هفته)", "Task heatmap (18 weeks)"), null) {
                Heatmap(ui.taskHeat, MaterialTheme.colorScheme.primary, heatLabels, persian, cell = 16.dp)
            }
        }
        if (ui.habits.isNotEmpty() && (show("habits") || show("heat"))) {
            item {
                ChartCard(t(persian, "نقشه حرارتی عادت‌ها", "Habit heatmap"), null) {
                    Heatmap(ui.habitHeat, Mint, heatLabels, persian, cell = 16.dp)
                }
            }
            item {
                ChartCard(t(persian, "زنجیره و پایبندی عادت‌ها", "Habit streaks & consistency"), null) {
                    ui.habits.forEach { h ->
                        Column(Modifier.padding(vertical = 6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(h.name, modifier = Modifier.weight(1f), fontWeight = FontWeight.Medium, maxLines = 1)
                                Text(
                                    "🔥 ${PersianText.number(h.stats.current, persian)} · " +
                                        t(persian, "بهترین ", "best ") + PersianText.number(h.stats.best, persian),
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                LinearProgressIndicator(
                                    progress = { h.stats.consistency / 100f },
                                    modifier = Modifier.weight(1f).height(6.dp).clip(RoundedCornerShape(3.dp)),
                                    color = Color(h.color)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(pct(h.stats.consistency, persian), style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }

        if (show("break")) {
        // Breakdown
        if (ui.priorities.isNotEmpty()) {
            item {
                ChartCard(t(persian, "بر اساس اولویت", "By priority"), null) {
                    DonutChart(
                        ui.priorities.map { (pr, n) -> Slice(priorityLabel(pr, persian), n, priorityColor(pr)) },
                        persian, t(persian, "انجام‌شده", "done")
                    )
                }
            }
        }
        if (ui.projects.isNotEmpty()) {
            item {
                ChartCard(t(persian, "بر اساس پروژه", "By project"), null) {
                    RankedBars(ui.projects.take(8).map {
                        Slice(if (it.id == -1L) t(persian, "بدون پروژه", "No project") else it.name, it.value, Color(it.color))
                    }, persian)
                }
            }
        }
        if (ui.tags.isNotEmpty()) {
            item {
                ChartCard(t(persian, "بر اساس برچسب", "By tag"), null) {
                    RankedBars(ui.tags.take(8).map { Slice("#" + it.name, it.value, Color(it.color)) }, persian)
                }
            }
        }

        } // end breakdown
        if (show("hours") || (chartFocus == "overview" && period == Period.DAY)) item {
            ChartCard(t(persian, "ساعت‌های پربازده", "Productive hours"), t(persian, "تعداد کارهای انجام‌شده بر اساس روز هفته و ساعت", "Completions by weekday and hour")) {
                HourWeekdayGrid(ui.grid, if (persian) WEEK_FA else WEEK_EN_SAT, persian, MaterialTheme.colorScheme.tertiary)
            }
        }

        if (show("burn")) item {
            ChartCard(t(persian, "نمودار فرسایش (Burndown)", "Burndown"), t(persian, "کارهای باز در پایان هر روز · خط‌چین: مسیر ایده‌آل", "Open tasks at end of each day · dashed: ideal")) {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(ui.controls.burndownProject == null, { vm.setBurndownProject(null) }, { Text(t(persian, "همه", "All")) })
                    ui.allProjects.forEach { pr ->
                        FilterChip(ui.controls.burndownProject == pr.id, { vm.setBurndownProject(pr.id) }, { Text(pr.name) })
                    }
                }
                Spacer(Modifier.height(8.dp))
                if (ui.burndownActual.size < 2) {
                    Text(t(persian, "برای این دوره هنوز داده‌ای نیست.", "No data for this period yet."), style = MaterialTheme.typography.bodySmall)
                } else {
                    BurndownChart(
                        ui.burndownActual, ui.burndownIdeal,
                        ui.burndownDays.map { dayLabel(it, ui.jalali, persian) },
                        Coral
                    )
                }
            }
        }

        if (show("focus") || show("overview")) {
        // Focus
        if (ui.focusTrend.any { it > 0 }) {
            item {
                ChartCard(t(persian, "زمان تمرکز (دقیقه)", "Focus time (min)"), null) {
                    BarChart(ui.focusTrend, labels, MaterialTheme.colorScheme.primary, height = 180.dp, highlight = null)
                }
            }
        }
        } // end focus

        if (s.completed == 0 && ui.openTotal == 0) {
            item {
                EmptyState(
                    icon = Icons.Outlined.AutoAwesome,
                    title = t(persian, "هنوز داده‌ای نیست", "No data yet"),
                    subtitle = t(persian, "با انجام کارها و عادت‌ها، نمودارها اینجا پر می‌شوند.", "Charts fill up as you complete tasks and habits.")
                )
            }
        }
        item {
            Text(
                t(persian, "همه تحلیل‌ها روی دستگاه و بدون اینترنت محاسبه می‌شوند.", "All analytics are computed on-device, offline."),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ChartCard(title: String, subtitle: String?, content: @Composable ColumnScope.() -> Unit) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            SectionTitle(title)
            subtitle?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.height(10.dp))
            content()
        }
    }
}

/** KPI tile with a change badge vs the previous period. */
@Composable
private fun Kpi(
    label: String,
    value: String,
    change: Int?,
    persian: Boolean,
    color: Color,
    modifier: Modifier = Modifier,
    points: Boolean = false,
    goodWhenUp: Boolean? = true
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.padding(12.dp)) {
            Box(Modifier.size(width = 22.dp, height = 4.dp).clip(RoundedCornerShape(2.dp)).background(color))
            Spacer(Modifier.height(8.dp))
            Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            if (change != null && change != 0) {
                val up = change > 0
                val good = goodWhenUp?.let { it == up }
                val tint = when (good) { true -> Mint; false -> Coral; null -> MaterialTheme.colorScheme.onSurfaceVariant }
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
                    Icon(if (up) Icons.Outlined.TrendingUp else Icons.Outlined.TrendingDown, null, tint = tint, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(3.dp))
                    Text(
                        (if (up) "+" else "−") + PersianText.number(kotlin.math.abs(change), persian) + (if (points) t(persian, " واحد", " pts") else t(persian, "٪", "%")),
                        style = MaterialTheme.typography.labelSmall, color = tint
                    )
                }
            }
        }
    }
}

private fun pct(v: Int?, persian: Boolean) = if (v == null) "—" else PersianText.number(v, persian) + if (persian) "٪" else "%"
private fun diff(a: Int?, b: Int?): Int? = if (a == null || b == null) null else a - b

private fun dayLabel(day: Long, jalali: Boolean, persian: Boolean): String =
    if (jalali) PersianText.number(Jalali.fromEpochDay(day)[2], persian)
    else PersianText.number(LocalDate.ofEpochDay(day).dayOfMonth, persian)

private fun bucketLabels(ui: ReportUi, persian: Boolean): List<String> = when (ui.controls.period) {
    Period.DAY -> ui.buckets.map { DateFormatting.weekday(it.range.start, persian) }
        Period.WEEK -> ui.buckets.map { DateFormatting.weekday(it.range.start, persian).take(if (persian) 6 else 3) }
    Period.MONTH -> ui.buckets.map { PersianText.number(it.label, persian) }
    Period.YEAR -> ui.buckets.map {
        if (ui.jalali) DateFormatting.monthName(it.label, persian).take(if (persian) 5 else 3)
        else java.time.Month.of(it.label).getDisplayName(java.time.format.TextStyle.SHORT, java.util.Locale.ENGLISH)
    }
}

private fun periodTitle(ui: ReportUi, persian: Boolean): String {
    val r = ui.range
    return when (ui.controls.period) {
        Period.DAY -> DateFormatting.full(r.start, persian, ui.jalali) + " · " + DateFormatting.weekday(r.start, persian, short = false)
        Period.WEEK -> DateFormatting.full(r.start, persian, ui.jalali) + " – " + DateFormatting.full(r.end, persian, ui.jalali)
        Period.MONTH -> if (ui.jalali) {
            val j = Jalali.fromEpochDay(r.start); DateFormatting.monthYear(j[0], j[1], persian)
        } else {
            val d = LocalDate.ofEpochDay(r.start)
            d.month.getDisplayName(java.time.format.TextStyle.FULL, java.util.Locale.ENGLISH) + " " + d.year
        }
        Period.YEAR -> if (ui.jalali) PersianText.number(Jalali.fromEpochDay(r.start)[0], persian) else LocalDate.ofEpochDay(r.start).year.toString()
    }
}
