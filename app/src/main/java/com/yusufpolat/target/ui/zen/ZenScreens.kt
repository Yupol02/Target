package com.yusufpolat.target.ui.zen

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.items as lazyColumnItems
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.automirrored.outlined.TrendingDown
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import android.view.HapticFeedbackConstants
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yusufpolat.target.data.Badge
import com.yusufpolat.target.data.BadgeCategory
import com.yusufpolat.target.data.defaultZenBadges
import com.yusufpolat.target.data.JournalEntry
import com.yusufpolat.target.data.JournalMood
import com.yusufpolat.target.data.Task
import com.yusufpolat.target.data.formatJournalDayLabel
import com.yusufpolat.target.data.formatJournalTimelineCardDate
import com.yusufpolat.target.data.moodSummaryLine
import com.yusufpolat.target.data.WeekAnalytics
import com.yusufpolat.target.data.WeeklyData
import com.yusufpolat.target.data.bestPerformingDayInWeek
import com.yusufpolat.target.data.computeCategoryCompletionRates
import com.yusufpolat.target.data.computeWeekAnalytics
import com.yusufpolat.target.data.findActiveFocusTask
import com.yusufpolat.target.ui.theme.ZenColors
import com.yusufpolat.target.ui.zen.focusplan.TodaysSummaryCard
import java.time.LocalDate
import kotlin.math.max
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

private enum class BadgeStatusFilter {
    ALL,
    UNLOCKED,
    LOCKED,
}

private fun badgeCategoryLabel(c: BadgeCategory): String = when (c) {
    BadgeCategory.ROUTINE -> "Rutin"
    BadgeCategory.FOCUS -> "Odak"
    BadgeCategory.HEALTH -> "Sağlık"
    BadgeCategory.MIND -> "Zihin"
    BadgeCategory.MILESTONE -> "Kilometre taşı"
}

@Composable
fun PlanScreen(
    tasks: List<Task>,
    progress: Int,
    pomodorosToday: Int,
    onTaskToggle: (Int, Boolean) -> Unit,
    onFocusStart: (Task) -> Unit,
    onEditTask: (Task) -> Unit = {},
    onDeleteTask: (Task) -> Unit = {},
) {
    val progressClamped = progress.coerceIn(0, 100)
    val sections = remember(tasks) { buildPlanCategorySections(tasks) }
    val activeFocus = remember(tasks) { findActiveFocusTask(tasks) }

    LazyColumn(modifier = Modifier.fillMaxSize(), userScrollEnabled = true) {
        item {
            TodaysSummaryCard(
                completedTasks = tasks.count { it.completed },
                totalTasks = tasks.size,
                progressPercent = progressClamped,
                modifier = Modifier.padding(bottom = 28.dp),
            )
            if (pomodorosToday > 0) {
                Text(
                    "Bugün $pomodorosToday pomodoro tamamlandı",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = ZenColors.AccentOrange,
                    modifier = Modifier.padding(bottom = 16.dp),
                )
            }
        }

        if (tasks.isEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 40.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = ZenColors.TextGray, modifier = Modifier.size(40.dp))
                    Spacer(modifier = Modifier.height(16.dp))
                    Text("Bu gün için görev bulunmuyor.", fontWeight = FontWeight.Bold, color = ZenColors.PrimaryDark)
                    Text("Dinlenmenin tadını çıkar.", fontSize = 14.sp, color = ZenColors.TextGray)
                }
            }
        } else {
            sections.forEach { (category, catTasks) ->
                val config = categoryConfigOrDefault(category)
                val catProgress = if (catTasks.isEmpty()) {
                    0
                } else {
                    (catTasks.count { it.completed }.toFloat() / catTasks.size * 100).toInt()
                }

                item(key = "h-$category") {
                    val section = categorySectionPresentation(category)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 16.dp, top = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .background(config.bg, RoundedCornerShape(10.dp))
                                    .border(1.dp, config.border.copy(alpha = 0.35f), RoundedCornerShape(10.dp)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(config.icon, contentDescription = null, tint = config.color, modifier = Modifier.size(18.dp))
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    section.title,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = ZenColors.PrimaryDark,
                                    letterSpacing = 0.2.sp,
                                )
                                if (section.subtitle.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        section.subtitle,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = Color(0xFF6B7280),
                                        lineHeight = 14.sp,
                                    )
                                }
                            }
                        }
                        Text(
                            "% $catProgress",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = ZenColors.TextGray,
                            modifier = Modifier
                                .background(Color.White, CircleShape)
                                .border(1.dp, Color(0xFFF3F4F6), CircleShape)
                                .padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                }

                lazyColumnItems(catTasks, key = { it.id }) { task ->
                    androidx.compose.runtime.key(task.id) {
                        Box(modifier = Modifier.animateItem()) {
                            TaskItemCard(
                                task = task,
                                config = config,
                                isFocusTarget = activeFocus?.id == task.id,
                                onToggle = onTaskToggle,
                                onFocusStart = onFocusStart,
                                onEdit = onEditTask,
                                onDelete = onDeleteTask,
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(100.dp)) }
    }
}

@Composable
fun WeeklyPomodoroTrendCard(
    pomodoroLast7Days: List<Int>,
    pomodoroLast7Minutes: List<Int>,
    focusWorkMinutes: Int = 25,
) {
    val series = remember(pomodoroLast7Days) {
        val c = pomodoroLast7Days
        if (c.size >= 7) c.take(7) else c + List(7 - c.size) { 0 }
    }
    val minutesSeries = remember(pomodoroLast7Minutes) {
        val m = pomodoroLast7Minutes
        if (m.size >= 7) m.take(7) else m + List(7 - m.size) { 0 }
    }
    val maxVal = remember(minutesSeries) { minutesSeries.maxOrNull()?.coerceAtLeast(1) ?: 1 }
    val today = LocalDate.now()
    val labels = remember(series, today) {
        List(7) { i ->
            val d = today.minusDays((6 - i).toLong())
            if (i == 6) "Bugün" else "${d.dayOfMonth}.${d.monthValue}"
        }
    }
    val totalSessions = remember(series) { series.sum() }
    val totalMinutes = remember(minutesSeries) { minutesSeries.sum() }
    com.yusufpolat.target.ui.zen.analytics.AnalyticsGlassCard(
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp)) {
            Text(
                "POMODORO TRENDİ",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                color = ZenColors.TextGray,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "Son 7 gün",
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    color = ZenColors.PrimaryDark,
                )
                Text(
                    "$totalMinutes dk",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = ZenColors.AccentOrange,
                    modifier = Modifier
                        .background(Color(0xFFFFF7ED), RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
            Text(
                "Room · $totalSessions oturum · $totalMinutes dk odak",
                fontSize = 12.sp,
                color = ZenColors.TextGray,
                modifier = Modifier.padding(top = 4.dp, bottom = 12.dp),
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(128.dp),
            ) {
                PomodoroTrendAreaChart(
                    values = minutesSeries,
                    maxValue = maxVal,
                    lineColor = ZenColors.AccentOrange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(92.dp)
                        .align(Alignment.BottomCenter),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .padding(top = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.Bottom,
                ) {
                    series.forEachIndexed { i, count ->
                        val frac = minutesSeries[i].toFloat() / maxVal.toFloat()
                        val barH = max(4, (72f * frac).roundToInt()).dp
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.width(36.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(20.dp)
                                    .height(barH)
                                    .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp, bottomEnd = 4.dp, bottomStart = 4.dp))
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                ZenColors.AccentOrange,
                                                ZenColors.AccentOrange.copy(alpha = 0.55f),
                                            ),
                                        ),
                                    ),
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                labels[i],
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Medium,
                                color = ZenColors.TextGray,
                                maxLines = 1,
                            )
                            Text(
                                "$count",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = ZenColors.PrimaryDark,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PomodoroTrendAreaChart(
    values: List<Int>,
    maxValue: Int,
    lineColor: Color,
    modifier: Modifier = Modifier,
) {
    if (values.isEmpty()) return
    androidx.compose.foundation.Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val step = w / (values.size - 1).coerceAtLeast(1)
        val points = values.mapIndexed { i, v ->
            val x = if (values.size == 1) w / 2f else i * step
            val y = h - (v.toFloat() / maxValue.coerceAtLeast(1) * h * 0.92f)
            Offset(x, y)
        }
        val fillPath = androidx.compose.ui.graphics.Path().apply {
            moveTo(points.first().x, h)
            points.forEach { lineTo(it.x, it.y) }
            lineTo(points.last().x, h)
            close()
        }
        drawPath(
            fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(lineColor.copy(alpha = 0.35f), lineColor.copy(alpha = 0.02f)),
                startY = 0f,
                endY = h,
            ),
        )
        val linePath = androidx.compose.ui.graphics.Path().apply {
            moveTo(points.first().x, points.first().y)
            for (i in 1 until points.size) {
                val prev = points[i - 1]
                val cur = points[i]
                cubicTo(
                    prev.x + step * 0.35f, prev.y,
                    cur.x - step * 0.35f, cur.y,
                    cur.x, cur.y,
                )
            }
        }
        drawPath(
            linePath,
            color = lineColor,
            style = androidx.compose.ui.graphics.drawscope.Stroke(
                width = 3f,
                cap = androidx.compose.ui.graphics.StrokeCap.Round,
            ),
        )
    }
}

@Composable
fun AnalyzeScreen(
    tasks: List<Task>,
    selectedDate: LocalDate,
    pomodoroLast7Days: List<Int>,
    pomodoroLast7Minutes: List<Int> = List(7) { 0 },
    focusWorkMinutes: Int = 25,
    onCreateTask: () -> Unit = {},
) {
    if (tasks.isEmpty()) {
        com.yusufpolat.target.ui.zen.analytics.AnalyticsEmptyState(
            onCreateTask = onCreateTask,
            modifier = Modifier.fillMaxSize(),
        )
        return
    }
    var weekOffset by rememberSaveable(selectedDate.toString()) { mutableIntStateOf(0) }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        classicAnalyzeItems(
            tasks = tasks,
            selectedDate = selectedDate,
            pomodoroLast7Days = pomodoroLast7Days,
            pomodoroLast7Minutes = pomodoroLast7Minutes,
            focusWorkMinutes = focusWorkMinutes,
            weekOffset = weekOffset,
            onWeekOffsetChange = { weekOffset = it },
        )
    }
}

internal fun LazyListScope.classicAnalyzeItems(
    tasks: List<Task>,
    selectedDate: LocalDate,
    pomodoroLast7Days: List<Int>,
    pomodoroLast7Minutes: List<Int>,
    focusWorkMinutes: Int = 25,
    weekOffset: Int,
    onWeekOffsetChange: (Int) -> Unit,
) {
    item("classic-hero") {
        val weekAnalytics = remember(tasks, selectedDate, weekOffset) {
            computeWeekAnalytics(tasks, selectedDate, weekOffset)
        }
        val weekScoreAnimated by animateFloatAsState(
            targetValue = (weekAnalytics.weekAveragePercent / 100f).coerceIn(0f, 1f),
            animationSpec = tween(700),
            label = "week-score-ring",
        )
        val view = LocalView.current
        val hapticNav = remember(view) {
            { view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK) }
        }
        val weekNavSemanticsLabel = remember(weekAnalytics.weekDateRangeLabel, weekAnalytics.weekOffset) {
            val ctx = when {
                weekAnalytics.weekOffset == 0 -> "Zaman çizelgesindeki günün haftası"
                weekAnalytics.weekOffset < 0 -> "${-weekAnalytics.weekOffset} hafta önce"
                else -> "${weekAnalytics.weekOffset} hafta sonra"
            }
            "Veri haftası ${weekAnalytics.weekDateRangeLabel}. $ctx"
        }
            com.yusufpolat.target.ui.zen.analytics.AnalyticsGlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 32.dp,
            ) {
                Column(modifier = Modifier.padding(horizontal = 22.dp, vertical = 20.dp)) {
                    Text(
                        text = "VERİ ANALİZİ",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.1.sp,
                        color = ZenColors.TextGray,
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    AnalyzeWeekNavigationRow(
                        weekDateRangeLabel = weekAnalytics.weekDateRangeLabel,
                        weekOffset = weekAnalytics.weekOffset,
                        canGoPrevious = weekAnalytics.canGoToPreviousWeek,
                        canGoNext = weekAnalytics.canGoToNextWeek,
                        centerSemanticsLabel = weekNavSemanticsLabel,
                        onPreviousWeek = {
                            if (weekAnalytics.canGoToPreviousWeek) {
                                hapticNav()
                                onWeekOffsetChange(weekOffset - 1)
                            }
                        },
                        onNextWeek = {
                            if (weekAnalytics.canGoToNextWeek) {
                                hapticNav()
                                onWeekOffsetChange(weekOffset + 1)
                            }
                        },
                    )
                    if (weekOffset != 0) {
                        TextButton(
                            onClick = {
                                hapticNav()
                                onWeekOffsetChange(0)
                            },
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .semantics {
                                    this.contentDescription = "Zaman çizelgesinde seçilen günün haftasına dön"
                                },
                        ) {
                            Text(
                                "Zaman çizelgesindeki haftaya dön",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = ZenColors.AccentOrange,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Crossfade(
                        targetState = weekOffset,
                        animationSpec = tween(280),
                        modifier = Modifier.fillMaxWidth(),
                        label = "analyze-hero",
                    ) {
                        val hero = remember(tasks, selectedDate, it) {
                            computeWeekAnalytics(tasks, selectedDate, it)
                        }
                        AnalyzeHeroMetrics(weekAnalytics = hero)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    LinearProgressIndicator(
                        progress = { weekScoreAnimated },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(50))
                            .semantics {
                                this.contentDescription =
                                    "Haftalık ortalama tamamlanma: yüzde ${weekAnalytics.weekAveragePercent}"
                            },
                        color = ZenColors.AccentOrange,
                        trackColor = ZenColors.AnalyzeInset,
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    AnalyzeWeekOverWeekStrip(weekAnalytics = weekAnalytics)
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        AnalyzeStatChip(
                            label = "Bu görünümde görev",
                            value = "${weekAnalytics.completedInWeek}/${weekAnalytics.totalInWeek}",
                            contentDescription = "Bu görünümde tamamlanan görevler: ${weekAnalytics.completedInWeek} / ${weekAnalytics.totalInWeek}",
                            modifier = Modifier.weight(1f),
                        )
                        AnalyzeStatChip(
                            label = "Seçili gün",
                            value = "%${weekAnalytics.selectedDayPercent}",
                            contentDescription = "Takvimde seçilen günün tamamlanması: yüzde ${weekAnalytics.selectedDayPercent}",
                            modifier = Modifier.weight(1f),
                        )
                    }
                    AnalyzeBestDayHighlight(weeklyBars = weekAnalytics.weeklyBars)
                    Spacer(modifier = Modifier.height(18.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "Haftalık görünüm",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = ZenColors.PrimaryDark,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            "Kaydır",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                            color = ZenColors.TextGray.copy(alpha = 0.85f),
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 140.dp)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        weekAnalytics.weeklyBars.forEach { data ->
                            WeeklyBarColumn(data = data)
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }

        item("classic-pomodoro") {
            WeeklyPomodoroTrendCard(
                pomodoroLast7Days = pomodoroLast7Days,
                pomodoroLast7Minutes = pomodoroLast7Minutes,
                focusWorkMinutes = focusWorkMinutes,
            )
        }

        item("classic-category-balance") {
            val categoryRates = remember(tasks) { computeCategoryCompletionRates(tasks) }
            com.yusufpolat.target.ui.zen.analytics.AnalyticsGlassCard(
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 20.dp),
                ) {
                    Text(
                        "Kategori dengesi",
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        color = ZenColors.PrimaryDark,
                    )
                    Text(
                        "Tüm program boyunca kategori bazlı tamamlanma.",
                        fontSize = 12.sp,
                        color = ZenColors.TextGray,
                        modifier = Modifier.padding(top = 4.dp, bottom = 14.dp),
                        lineHeight = 16.sp,
                    )
                    categoryRates.forEach { (categoryKey, ratio) ->
                        CategoryBalanceRow(categoryKey = categoryKey, ratio = ratio)
                    }
                }
            }
        }
    }

@Composable
private fun AnalyzeBestDayHighlight(
    weeklyBars: List<WeeklyData>,
) {
    val best = remember(weeklyBars) { bestPerformingDayInWeek(weeklyBars) }
    if (best == null) return
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 2.dp)
            .semantics(mergeDescendants = true) {
                this.contentDescription =
                    "Haftanın en yüksek günü: ${best.day}, tamamlanma yüzde ${best.valPercent}"
            }
            .clip(RoundedCornerShape(16.dp))
            .background(ZenColors.AnalyzeInset)
            .border(1.dp, ZenColors.AccentGreen.copy(alpha = 0.42f), RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            Icons.Outlined.AutoAwesome,
            contentDescription = null,
            tint = ZenColors.AccentGreen,
            modifier = Modifier.size(20.dp),
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                "Haftanın zirvesi",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.4.sp,
                color = ZenColors.AccentGreen,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                "${best.day} · %${best.valPercent}",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = ZenColors.PrimaryDark,
            )
        }
    }
}

@Composable
private fun AnalyzeWeekNavigationRow(
    weekDateRangeLabel: String,
    weekOffset: Int,
    canGoPrevious: Boolean,
    canGoNext: Boolean,
    centerSemanticsLabel: String,
    onPreviousWeek: () -> Unit,
    onNextWeek: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        IconButton(
            onClick = onPreviousWeek,
            enabled = canGoPrevious,
        ) {
            Icon(
                Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                contentDescription = "Önceki haftaya git",
                tint = if (canGoPrevious) ZenColors.PrimaryDark else ZenColors.TextGray.copy(alpha = 0.35f),
            )
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .weight(1f)
                .semantics { this.contentDescription = centerSemanticsLabel },
        ) {
            Text(
                weekDateRangeLabel,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = ZenColors.PrimaryDark,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = when {
                    weekOffset == 0 -> "Zaman çizelgesindeki günün haftası"
                    weekOffset < 0 -> "${-weekOffset} hafta önce"
                    else -> "$weekOffset hafta sonra"
                },
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = ZenColors.TextGray,
                textAlign = TextAlign.Center,
            )
        }
        IconButton(
            onClick = onNextWeek,
            enabled = canGoNext,
        ) {
            Icon(
                Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                contentDescription = "Sonraki haftaya git",
                tint = if (canGoNext) ZenColors.PrimaryDark else ZenColors.TextGray.copy(alpha = 0.35f),
            )
        }
    }
}

@Composable
private fun AnalyzeHeroMetrics(
    weekAnalytics: WeekAnalytics,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Outlined.BarChart,
                    contentDescription = null,
                    tint = ZenColors.AccentGreen,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        "Verimlilik skoru",
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        color = ZenColors.PrimaryDark,
                    )
                    Text(
                        "Haftalık ortalama",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = ZenColors.TextGray,
                        lineHeight = 14.sp,
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                productivityBandLabel(weekAnalytics.weekAveragePercent),
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = productivityBandColor(weekAnalytics.weekAveragePercent),
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                "Bu hafta içinde görev tanımlı günlerin tamamlanma ortalaması.",
                fontSize = 11.sp,
                color = ZenColors.TextBodyMuted,
                lineHeight = 15.sp,
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(
                "${weekAnalytics.weekAveragePercent}",
                fontSize = 40.sp,
                fontWeight = FontWeight.Black,
                color = ZenColors.PrimaryDark,
                lineHeight = 42.sp,
            )
            Text(
                "puan",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = ZenColors.PrimaryDark.copy(alpha = 0.62f),
            )
        }
    }
}

@Composable
private fun AnalyzeWeekOverWeekStrip(
    weekAnalytics: WeekAnalytics,
) {
    val prior = weekAnalytics.priorWeekAveragePercent ?: return
    val delta = weekAnalytics.weekOverWeekDelta ?: return
    val up = delta >= 0
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {
                this.contentDescription =
                    "Önceki hafta puanı $prior. Bir önceki haftaya göre ${if (up) "artış" else "düşüş"} $delta puan"
            }
            .clip(RoundedCornerShape(18.dp))
            .background(ZenColors.AnalyzeInset)
            .border(1.dp, ZenColors.StrokeSubtle, RoundedCornerShape(18.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column {
            Text(
                "Önceki hafta",
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                color = ZenColors.TextGray,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "$prior puan",
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = ZenColors.PrimaryDark,
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                if (up) Icons.AutoMirrored.Outlined.TrendingUp else Icons.AutoMirrored.Outlined.TrendingDown,
                contentDescription = if (up) "Yükseliş" else "Düşüş",
                tint = if (up) Color(0xFF059669) else Color(0xFFDC2626),
                modifier = Modifier.size(22.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    "Haftaya göre",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    color = ZenColors.TextGray,
                )
                Text(
                    text = "${if (delta > 0) "+" else ""}$delta",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Black,
                    color = if (up) Color(0xFF059669) else Color(0xFFDC2626),
                )
            }
        }
    }
}

@Composable
private fun CategoryBalanceRow(
    categoryKey: String,
    ratio: Float,
) {
    val label = categorySectionPresentation(categoryKey).title
    val animated by animateFloatAsState(
        targetValue = ratio.coerceIn(0f, 1f),
        animationSpec = tween(1000),
        label = "cat-$categoryKey",
    )
    val pct = (animated * 100f).toInt()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 7.dp)
            .semantics(mergeDescendants = true) {
                this.contentDescription = "$label kategorisi, tamamlanma yüzde $pct"
            },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = ZenColors.TextGray,
            modifier = Modifier.width(128.dp),
            maxLines = 2,
            lineHeight = 15.sp,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.width(10.dp))
        LinearProgressIndicator(
            progress = { animated },
            modifier = Modifier
                .weight(1f)
                .height(8.dp)
                .clip(RoundedCornerShape(50)),
            color = categoryConfigOrDefault(categoryKey).color,
            trackColor = ZenColors.AnalyzeInset,
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            "%$pct",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = ZenColors.PrimaryDark,
            modifier = Modifier.width(36.dp),
            textAlign = TextAlign.End,
        )
    }
}

@Composable
private fun AnalyzeStatChip(
    label: String,
    value: String,
    contentDescription: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .semantics(mergeDescendants = true) {
                this.contentDescription = contentDescription
            }
            .clip(RoundedCornerShape(14.dp))
            .background(ZenColors.AnalyzeInset)
            .border(1.dp, ZenColors.StrokeSubtle, RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Text(label, fontSize = 10.sp, fontWeight = FontWeight.Medium, color = ZenColors.TextGray)
        Spacer(modifier = Modifier.height(4.dp))
        Text(value, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = ZenColors.PrimaryDark)
    }
}

@Composable
private fun WeeklyBarColumn(data: WeeklyData) {
    val animated by animateFloatAsState(
        targetValue = data.valPercent / 100f,
        animationSpec = tween(900),
        label = "bar-${data.day}",
    )
    val barA11y = buildString {
        append("${data.day} günü, tamamlanma yüzde ${data.valPercent}")
        if (data.active) append(". Zaman çizelgesinde seçilen güne denk gelen gün")
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(44.dp)
            .semantics(mergeDescendants = true) {
                this.contentDescription = barA11y
            },
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(112.dp)
                .background(ZenColors.AnalyzeInset, RoundedCornerShape(50)),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(
                        if (data.valPercent <= 0) {
                            0f
                        } else {
                            animated.coerceIn(0.06f, 1f)
                        },
                    )
                    .background(
                        when {
                            data.valPercent == 100 -> ZenColors.AccentGreen
                            data.active -> ZenColors.AccentOrange
                            else -> ZenColors.PrimaryDark
                        },
                        RoundedCornerShape(50),
                    ),
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            data.day,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = if (data.active) ZenColors.AccentOrange else ZenColors.TextGray,
            textAlign = TextAlign.Center,
            maxLines = 1,
            modifier = Modifier.fillMaxWidth(),
        )
        if (data.valPercent > 0) {
            Text(
                "${data.valPercent}%",
                fontSize = 9.sp,
                fontWeight = FontWeight.Medium,
                color = ZenColors.TextGray,
                textAlign = TextAlign.Center,
                maxLines = 1,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

private fun productivityBandLabel(percent: Int): String = when {
    percent >= 86 -> "Mükemmel ritim"
    percent >= 71 -> "İyi gidiyorsun"
    percent >= 41 -> "Geliştirilebilir"
    percent > 0 -> "Odaklanma zamanı"
    else -> "Henüz veri yok"
}

private fun productivityBandColor(percent: Int): Color = when {
    percent >= 86 -> ZenColors.AccentGreen
    percent >= 71 -> Color(0xFF059669)
    percent >= 41 -> ZenColors.AccentOrange
    percent > 0 -> Color(0xFFEA580C)
    else -> ZenColors.TextGray
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JournalScreen(
    entries: List<JournalEntry>,
    onDelete: (LocalDate) -> Unit,
    noteViewModel: NoteViewModel = hiltViewModel(),
) {
    val today = remember { LocalDate.now() }
    val todayEntry = entries.firstOrNull { it.date == today }
    val noteFormState by noteViewModel.formState.collectAsStateWithLifecycle()
    var deleteTarget by remember { mutableStateOf<LocalDate?>(null) }
    var searchQuery by rememberSaveable { mutableStateOf("") }

    val sortedJournalEntries = remember(entries) {
        entries.sortedByDescending { it.date }
    }
    val filteredJournalList = remember(sortedJournalEntries, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) {
            sortedJournalEntries
        } else {
            sortedJournalEntries.filter { e ->
                e.text.contains(q, ignoreCase = true) ||
                    formatJournalDayLabel(e.date).contains(q, ignoreCase = true) ||
                    formatJournalTimelineCardDate(e.date).contains(q, ignoreCase = true) ||
                    e.mood.label.contains(q, ignoreCase = true) ||
                    moodSummaryLine(e.mood, e.energy).contains(q, ignoreCase = true)
            }
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { noteViewModel.open(existingEntry = todayEntry, date = today) },
                containerColor = ZenColors.PrimaryDark,
                contentColor = Color.White,
                elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 6.dp),
            ) {
                Icon(
                    Icons.Outlined.Add,
                    contentDescription = "Yeni yansıma",
                    modifier = Modifier.size(26.dp),
                )
            }
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    placeholder = {
                        Text(
                            "Not, tarih veya duyguda ara…",
                            fontSize = 14.sp,
                            color = ZenColors.TextGray,
                        )
                    },
                    leadingIcon = {
                        Icon(
                            Icons.Outlined.Search,
                            contentDescription = null,
                            tint = ZenColors.TextGray,
                            modifier = Modifier.size(22.dp),
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(
                                    Icons.Outlined.Close,
                                    contentDescription = "Temizle",
                                    tint = ZenColors.TextGray,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ZenColors.PrimaryDark.copy(alpha = 0.35f),
                        unfocusedBorderColor = ZenColors.StrokeSubtle,
                        focusedContainerColor = ZenColors.SurfaceCard,
                        unfocusedContainerColor = ZenColors.SurfaceCard,
                    ),
                )
            }

            item { Spacer(modifier = Modifier.height(14.dp)) }

            if (entries.isEmpty()) {
                item {
                    JournalTimelineEmptyState(
                        message = "Henüz kayıt yok. Sağ alttaki + ile ilk mikro-günlüğünü ekle; burada kronolojik akar.",
                    )
                }
            } else if (filteredJournalList.isEmpty()) {
                item {
                    JournalTimelineEmptyState(
                        message = "Bu aramaya uygun kayıt yok. Farklı bir kelime dene veya aramayı temizle.",
                    )
                }
            } else {
                lazyColumnItems(filteredJournalList, key = { it.date.toString() }) { entry ->
                    JournalTimelineEntryCard(
                        entry = entry,
                        today = today,
                        searchHighlight = searchQuery.trim(),
                        onDeleteClick = { deleteTarget = entry.date },
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }
            }

            item { Spacer(modifier = Modifier.height(88.dp)) }
        }
    }

    noteFormState?.let { form ->
        JournalCheckInSheet(
            state = form,
            onUpdate = noteViewModel::updateForm,
            onSave = noteViewModel::saveAndDismiss,
            onRequestDismiss = noteViewModel::requestDismiss,
            onConfirmDiscard = noteViewModel::confirmDiscard,
        )
    }

    deleteTarget?.let { date ->
        val isToday = date == today
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = {
                Text(
                    if (isToday) "Bugünkü kayıt silinsin mi?" else "Kaydı sil?",
                    fontWeight = FontWeight.Bold,
                )
            },
            text = {
                Text(
                    if (isToday) {
                        "Bugüne ait duygu, enerji ve notların silinecek. Bu işlem geri alınamaz."
                    } else {
                        "Bu güne ait yansıma kalıcı olarak silinecek."
                    },
                    fontSize = 14.sp,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDelete(date)
                        deleteTarget = null
                    },
                ) {
                    Text("Sil", color = Color(0xFFDC2626), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text("Vazgeç") }
            },
        )
    }
}

@Composable
private fun JournalTimelineEmptyState(message: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(ZenColors.SurfaceMuted)
            .border(1.dp, ZenColors.StrokeSubtle, RoundedCornerShape(20.dp))
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            message,
            fontSize = 14.sp,
            textAlign = TextAlign.Center,
            color = ZenColors.TextBodyMuted,
            lineHeight = 20.sp,
        )
    }
}

private fun energyStepAccent(level: Int): Color = when (level.coerceIn(1, 5)) {
    1 -> Color(0xFFEF4444)
    2 -> Color(0xFFF97316)
    3 -> Color(0xFFF59E0B)
    4 -> Color(0xFF22C55E)
    else -> Color(0xFF059669)
}

private fun energyLevelTitle(level: Int): String = when (level.coerceIn(1, 5)) {
    1 -> "Çok düşük"
    2 -> "Düşük"
    3 -> "Orta"
    4 -> "Yüksek"
    else -> "Çok yüksek"
}

@Composable
private fun JournalMoodTag(mood: JournalMood) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(mood.chipBg.copy(alpha = 0.95f))
            .border(1.dp, mood.accent.copy(alpha = 0.2f), RoundedCornerShape(999.dp))
            .padding(horizontal = 10.dp, vertical = 5.dp),
    ) {
        Icon(
            mood.icon,
            contentDescription = mood.label,
            tint = mood.accent,
            modifier = Modifier.size(14.dp),
        )
        Text(
            mood.shortLabel,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = mood.accent,
        )
    }
}

@Composable
private fun JournalEnergyTag(energy: Int) {
    val safe = energy.coerceIn(1, 5)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(energyStepAccent(safe).copy(alpha = 0.12f))
            .border(1.dp, energyStepAccent(safe).copy(alpha = 0.25f), RoundedCornerShape(999.dp))
            .padding(horizontal = 10.dp, vertical = 5.dp),
    ) {
        Icon(
            Icons.Outlined.Bolt,
            contentDescription = null,
            tint = energyStepAccent(safe),
            modifier = Modifier.size(14.dp),
        )
        Text(
            "Enerji $safe",
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = energyStepAccent(safe),
        )
    }
}


private fun buildJournalHighlightedText(full: String, query: String): androidx.compose.ui.text.AnnotatedString {
    val q = query.trim()
    if (q.isEmpty() || full.isEmpty()) {
        return androidx.compose.ui.text.AnnotatedString(full)
    }
    return buildAnnotatedString {
        var current = 0
        val regex = Regex(Regex.escape(q), RegexOption.IGNORE_CASE)
        regex.findAll(full).forEach { match ->
            if (match.range.first > current) {
                append(full.substring(current, match.range.first))
            }
            withStyle(SpanStyle(background = ZenColors.AccentYellow.copy(alpha = 0.45f))) {
                append(match.value)
            }
            current = match.range.last + 1
        }
        if (current < full.length) {
            append(full.substring(current))
        }
    }
}

@Composable
private fun JournalTimelineEntryCard(
    entry: JournalEntry,
    today: LocalDate,
    searchHighlight: String = "",
    onDeleteClick: () -> Unit,
) {
    val view = LocalView.current
    val dateLabel = formatJournalTimelineCardDate(entry.date)
    val notePreview = entry.text.trim()

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(ZenColors.SurfaceCard)
            .border(1.dp, ZenColors.StrokeSubtle, RoundedCornerShape(20.dp)),
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    if (notePreview.isNotBlank()) {
                        Text(
                            buildJournalHighlightedText(notePreview, searchHighlight),
                            fontSize = 15.sp,
                            lineHeight = 22.sp,
                            fontWeight = FontWeight.Medium,
                            color = ZenColors.PrimaryDark,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                        )
                    } else {
                        Text(
                            "Not eklenmedi — duygu ve enerji kayıtlı.",
                            fontSize = 14.sp,
                            fontStyle = FontStyle.Italic,
                            lineHeight = 20.sp,
                            color = ZenColors.TextBodyMuted,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        dateLabel,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = ZenColors.TextBodyMuted,
                    )
                    if (entry.date == today) {
                        Text(
                            "Bugün",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                            color = ZenColors.AccentOrange,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                    IconButton(
                        onClick = {
                            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                            onDeleteClick()
                        },
                        modifier = Modifier.size(36.dp),
                    ) {
                        Icon(
                            Icons.Outlined.DeleteOutline,
                            contentDescription = "Sil",
                            tint = ZenColors.TextGray,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                JournalMoodTag(entry.mood)
                JournalEnergyTag(entry.energy)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BadgesScreen(
    xp: Int,
    xpIntoLevel: Int,
    xpForNextLevel: Int,
    level: Int,
    levelTitle: String,
    badges: List<Badge> = defaultZenBadges(),
    /** Plan / başka sekmede yeni açılan rozetler — kutlama animasyonu tetiklenir, tüketilince kaldırılır. */
    badgeIdsPendingUnlockCelebration: Set<Int> = emptySet(),
    onConsumeBadgeUnlockCelebration: (Int) -> Unit = {},
) {
    val levelBarFraction = remember(xpIntoLevel, xpForNextLevel) {
        if (xpForNextLevel <= 0) 1f else (xpIntoLevel.toFloat() / xpForNextLevel).coerceIn(0f, 1f)
    }
    val xpRemainingToNext = remember(xpIntoLevel, xpForNextLevel) {
        (xpForNextLevel - xpIntoLevel).coerceAtLeast(0)
    }
    var statusFilter by rememberSaveable { mutableStateOf(BadgeStatusFilter.ALL) }
    var categoryFilter by rememberSaveable { mutableStateOf<BadgeCategory?>(null) }
    var selectedBadge by remember { mutableStateOf<Badge?>(null) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val unlockedCount = remember(badges) { badges.count { it.unlocked } }
    val totalCount = badges.size
    val collectionPercent = remember(unlockedCount, totalCount) {
        if (totalCount == 0) 0 else (unlockedCount * 100f / totalCount).roundToInt()
    }

    val filteredBadges = remember(badges, statusFilter, categoryFilter) {
        badges.filter { b ->
            val catOk = categoryFilter == null || b.category == categoryFilter
            val statusOk = when (statusFilter) {
                BadgeStatusFilter.ALL -> true
                BadgeStatusFilter.UNLOCKED -> b.unlocked
                BadgeStatusFilter.LOCKED -> !b.unlocked
            }
            catOk && statusOk
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 88.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(16.dp, RoundedCornerShape(32.dp), spotColor = ZenColors.PrimaryDark.copy(alpha = 0.35f))
                        .clip(RoundedCornerShape(32.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(ZenColors.PrimaryDark, Color(0xFF2A4B7C), Color(0xFF1E3A5F)),
                            ),
                        )
                        .padding(24.dp),
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "ÖDÜL & ROZETLER",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.2.sp,
                                    color = Color.White.copy(alpha = 0.55f),
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    "Seviye $level",
                                    fontSize = 28.sp,
                                    fontWeight = FontWeight.Black,
                                    color = Color.White,
                                )
                                Text(
                                    levelTitle,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color.White.copy(alpha = 0.88f),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    "$collectionPercent%",
                                    fontSize = 26.sp,
                                    fontWeight = FontWeight.Black,
                                    color = ZenColors.AccentGreen,
                                )
                                Text(
                                    "koleksiyon",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color.White.copy(alpha = 0.65f),
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color.Black.copy(alpha = 0.18f))
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text(
                                    "$unlockedCount / $totalCount rozet",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                )
                                Text(
                                    "Yeni rozetler için görevlerine devam et",
                                    fontSize = 11.sp,
                                    color = Color.White.copy(alpha = 0.65f),
                                )
                            }
                            Icon(
                                Icons.Outlined.EmojiEvents,
                                contentDescription = null,
                                tint = Color(0xFFFFD54F),
                                modifier = Modifier.size(36.dp),
                            )
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text(
                                    "Toplam deneyim",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White.copy(alpha = 0.55f),
                                    letterSpacing = 0.3.sp,
                                )
                                Text(
                                    "$xp XP",
                                    fontSize = 28.sp,
                                    fontWeight = FontWeight.Black,
                                    color = Color.White,
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    "Bu seviyede",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White.copy(alpha = 0.55f),
                                )
                                Text(
                                    "$xpIntoLevel / $xpForNextLevel",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White.copy(alpha = 0.92f),
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .background(Color.Black.copy(alpha = 0.25f), RoundedCornerShape(50)),
                        ) {
                            val bar by animateFloatAsState(
                                targetValue = levelBarFraction,
                                animationSpec = tween(600),
                                label = "xp-bar",
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(bar)
                                    .fillMaxHeight()
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(ZenColors.AccentGreen, Color(0xFF34D399)),
                                        ),
                                        RoundedCornerShape(50),
                                    ),
                            )
                        }
                        Text(
                            "Sonraki seviyeye $xpRemainingToNext XP kaldı",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.White.copy(alpha = 0.58f),
                            modifier = Modifier.padding(top = 8.dp),
                        )
                    }
                }
            }

            item(span = { GridItemSpan(maxLineSpan) }) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        Text(
                            "Koleksiyon",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = ZenColors.PrimaryDark,
                        )
                        Text(
                            "${filteredBadges.size} gösteriliyor",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = ZenColors.TextGray,
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilterChip(
                            selected = statusFilter == BadgeStatusFilter.ALL,
                            onClick = { statusFilter = BadgeStatusFilter.ALL },
                            label = { Text("Tümü", fontSize = 13.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ZenColors.PrimaryDark,
                                selectedLabelColor = Color.White,
                            ),
                        )
                        FilterChip(
                            selected = statusFilter == BadgeStatusFilter.UNLOCKED,
                            onClick = { statusFilter = BadgeStatusFilter.UNLOCKED },
                            label = { Text("Açıldı", fontSize = 13.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ZenColors.PrimaryDark,
                                selectedLabelColor = Color.White,
                            ),
                        )
                        FilterChip(
                            selected = statusFilter == BadgeStatusFilter.LOCKED,
                            onClick = { statusFilter = BadgeStatusFilter.LOCKED },
                            label = { Text("Kilitli", fontSize = 13.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ZenColors.PrimaryDark,
                                selectedLabelColor = Color.White,
                            ),
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilterChip(
                            selected = categoryFilter == null,
                            onClick = { categoryFilter = null },
                            label = { Text("Tüm kategoriler", fontSize = 13.sp) },
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = categoryFilter == null,
                            ),
                        )
                        BadgeCategory.entries.forEach { cat ->
                            FilterChip(
                                selected = categoryFilter == cat,
                                onClick = { categoryFilter = if (categoryFilter == cat) null else cat },
                                label = { Text(badgeCategoryLabel(cat), fontSize = 13.sp) },
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = categoryFilter == cat,
                                ),
                            )
                        }
                    }
                }
            }

            if (filteredBadges.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(
                            Icons.Outlined.Search,
                            contentDescription = null,
                            tint = ZenColors.TextGray,
                            modifier = Modifier.size(40.dp),
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            "Bu filtrelere uygun rozet yok",
                            fontWeight = FontWeight.Bold,
                            color = ZenColors.PrimaryDark,
                        )
                        Text(
                            "Farklı bir durum veya kategori seç",
                            fontSize = 13.sp,
                            color = ZenColors.TextGray,
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        TextButton(
                            onClick = {
                                statusFilter = BadgeStatusFilter.ALL
                                categoryFilter = null
                            },
                        ) {
                            Text("Filtreleri sıfırla")
                        }
                    }
                }
            }

            items(
                items = filteredBadges,
                key = { it.id },
            ) { badge ->
                BadgeCard(
                    badge = badge,
                    playPendingUnlockCelebration = badge.id in badgeIdsPendingUnlockCelebration,
                    onUnlockCelebrationConsumed = { onConsumeBadgeUnlockCelebration(badge.id) },
                    onClick = { selectedBadge = badge },
                )
            }
        }

        selectedBadge?.let { detail ->
            ModalBottomSheet(
                onDismissRequest = { selectedBadge = null },
                sheetState = sheetState,
                containerColor = Color.White,
                dragHandle = {
                    Box(
                        modifier = Modifier
                            .padding(vertical = 12.dp)
                            .width(40.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Color(0xFFE5E7EB)),
                    )
                },
            ) {
                BadgeDetailPanel(
                    badge = detail,
                    onClose = { selectedBadge = null },
                )
            }
        }
    }
}

@Composable
private fun BadgeDetailPanel(badge: Badge, onClose: () -> Unit) {
    val view = LocalView.current
    val progressValue = if (badge.unlocked) 1f else (badge.progress / 100f).coerceIn(0f, 1f)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .padding(bottom = 28.dp)
            .navigationBarsPadding(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(96.dp)
                    .clip(CircleShape)
                    .background(badge.bg)
                    .border(2.dp, badge.color.copy(alpha = 0.35f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    badge.icon,
                    contentDescription = null,
                    tint = badge.color.copy(alpha = if (badge.unlocked) 1f else 0.4f),
                    modifier = Modifier.size(48.dp),
                )
                if (!badge.unlocked) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(6.dp)
                            .size(28.dp)
                            .background(Color.White, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Outlined.Lock,
                            contentDescription = null,
                            tint = ZenColors.TextGray,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            badge.title,
            fontSize = 22.sp,
            fontWeight = FontWeight.Black,
            color = ZenColors.PrimaryDark,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            badgeCategoryLabel(badge.category),
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = badge.color,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            badge.desc,
            fontSize = 15.sp,
            lineHeight = 22.sp,
            color = ZenColors.TextBodyMuted,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(20.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                if (badge.unlocked) "Tamamlandı" else "İlerleme",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = ZenColors.TextGray,
            )
            Text(
                "${badge.progress}%",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = ZenColors.PrimaryDark,
            )
        }
        LinearProgressIndicator(
            progress = { progressValue },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(50)),
            color = badge.color,
            trackColor = Color(0xFFF3F4F6),
        )
        Spacer(modifier = Modifier.height(12.dp))
        val hint = when {
            badge.unlocked -> "Bu başarım kalıcı olarak koleksiyonunda."
            badge.progress >= 80 -> "Bitiş çizgisindesin; biraz daha!"
            badge.progress >= 40 -> "İyi gidiyorsun, ritmini koru."
            else -> "Küçük adımlar büyük alışkanlıkları doğurur."
        }
        Text(
            hint,
            fontSize = 13.sp,
            color = ZenColors.TextGray,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(20.dp))
        Button(
            onClick = {
                view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                onClose()
            },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = ZenColors.PrimaryDark),
            shape = RoundedCornerShape(14.dp),
        ) {
            Text("Tamam", fontWeight = FontWeight.Bold)
        }
    }
}

private val LockedBadgeCardBg = Color(0xFFEFF1F4)
private val LockedBadgeBorder = Color(0xFFE2E8F0)
private val LockedBadgeIconTint = Color(0xFF94A3B8)
private val LockedBadgeText = Color(0xFF64748B)
private val LockedBadgeProgressFg = Color(0xFFCBD5E1)
private val LockedBadgeProgressTrack = Color(0xFFE2E8F0)

@Composable
private fun BadgeCard(
    badge: Badge,
    playPendingUnlockCelebration: Boolean,
    onUnlockCelebrationConsumed: () -> Unit,
    onClick: () -> Unit,
) {
    val view = LocalView.current
    val locked = !badge.unlocked
    val unlockScale = remember(badge.id) { Animatable(1f) }
    var unlockBurst by remember(badge.id) { mutableStateOf(false) }

    LaunchedEffect(playPendingUnlockCelebration, badge.id) {
        if (!playPendingUnlockCelebration) return@LaunchedEffect
        unlockBurst = true
        view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
        unlockScale.snapTo(1f)
        unlockScale.animateTo(
            1.13f,
            spring(dampingRatio = 0.48f, stiffness = 440f),
        )
        unlockScale.animateTo(
            1f,
            spring(dampingRatio = 0.72f, stiffness = 320f),
        )
        delay(380)
        unlockBurst = false
        onUnlockCelebrationConsumed()
    }

    val progressAnimated by animateFloatAsState(
        targetValue = if (badge.unlocked) 1f else (badge.progress / 100f).coerceIn(0f, 1f),
        animationSpec = tween(500),
        label = "badge-progress",
    )
    val burstGlow by animateFloatAsState(
        targetValue = if (unlockBurst) 1f else 0f,
        animationSpec = tween(260),
        label = "badge-burst-glow",
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .scale(unlockScale.value)
            .drawBehind {
                if (burstGlow > 0.02f && badge.unlocked) {
                    val cx = size.width / 2f
                    val cy = size.height * 0.22f
                    val r = size.maxDimension * 0.72f
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                badge.color.copy(alpha = 0.55f * burstGlow),
                                badge.color.copy(alpha = 0.12f * burstGlow),
                                Color.Transparent,
                            ),
                            center = Offset(cx, cy),
                            radius = r,
                        ),
                        radius = r,
                        center = Offset(cx, cy),
                    )
                }
            },
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .clickable {
                    view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                    onClick()
                },
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(
                containerColor = if (locked) LockedBadgeCardBg else badge.bg,
            ),
            elevation = CardDefaults.cardElevation(
                defaultElevation = if (badge.unlocked) 6.dp else 0.dp,
                pressedElevation = 2.dp,
            ),
            border = BorderStroke(
                1.dp,
                if (locked) {
                    LockedBadgeBorder
                } else {
                    badge.color.copy(alpha = 0.35f + 0.15f * burstGlow)
                },
            ),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box {
                    Icon(
                        badge.icon,
                        contentDescription = badge.title,
                        tint = if (locked) LockedBadgeIconTint else badge.color,
                        modifier = Modifier
                            .size(40.dp)
                            .alpha(if (locked) 0.55f else 1f)
                            .scale(if (unlockBurst && badge.unlocked) 1.08f else 1f),
                    )
                    if (!badge.unlocked) {
                        Icon(
                            Icons.Outlined.Lock,
                            contentDescription = null,
                            tint = LockedBadgeText.copy(alpha = 0.85f),
                            modifier = Modifier
                                .align(Alignment.Center)
                                .size(20.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    badge.title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = if (locked) LockedBadgeText else ZenColors.PrimaryDark,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    minLines = 2,
                    modifier = Modifier.height(32.dp),
                )
                Text(
                    badgeCategoryLabel(badge.category),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (locked) LockedBadgeText.copy(alpha = 0.75f) else badge.color.copy(alpha = 0.9f),
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    badge.desc,
                    fontSize = 10.sp,
                    color = if (locked) LockedBadgeText.copy(alpha = 0.8f) else ZenColors.TextGray,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 13.sp,
                )
                Spacer(modifier = Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { progressAnimated },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(50)),
                    color = if (locked) LockedBadgeProgressFg else badge.color,
                    trackColor = if (locked) LockedBadgeProgressTrack else Color.White.copy(alpha = 0.55f),
                )
            }
        }
    }
}
