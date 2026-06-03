package com.yusufpolat.target.ui.zen.focusplan

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import androidx.compose.runtime.snapshotFlow

private val DatePillShape = RoundedCornerShape(32.dp)
private val SummaryCardShape = RoundedCornerShape(24.dp)
private const val GaugeStartAngle = 135f
private const val GaugeSweepAngle = 270f
private const val GaugeStrokeWidth = 24f

/** Tarih şeridi öğesi — seçim durumu üst bileşenden gelir. */
data class DatePillUiModel(
    val key: Long,
    val dayName: String,
    val dayNumber: String,
    val isSelected: Boolean,
)

@Composable
fun ModernDateSelector(
    dates: List<DatePillUiModel>,
    onDateClick: (key: Long) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp),
    horizontalArrangement: Arrangement.Horizontal = Arrangement.spacedBy(8.dp),
    scrollToSelectedOnChange: Boolean = true,
) {
    val listState = rememberLazyListState()
    var initialScrollDone by rememberSaveable { mutableStateOf(false) }
    val selectedIndex = remember(dates) { dates.indexOfFirst { it.isSelected } }

    LaunchedEffect(dates) {
        if (initialScrollDone || selectedIndex < 0) return@LaunchedEffect
        snapshotFlow { listState.layoutInfo.totalItemsCount }
            .filter { it > selectedIndex }
            .first()
        val scrollTarget = (selectedIndex - 1).coerceAtLeast(0)
        listState.scrollToItem(scrollTarget)
        initialScrollDone = true
    }

    LaunchedEffect(selectedIndex, scrollToSelectedOnChange) {
        if (!scrollToSelectedOnChange || !initialScrollDone || selectedIndex < 0) return@LaunchedEffect
        listState.animateScrollToItem((selectedIndex - 1).coerceAtLeast(0))
    }

    LazyRow(
        state = listState,
        modifier = modifier.fillMaxWidth(),
        contentPadding = contentPadding,
        horizontalArrangement = horizontalArrangement,
    ) {
        items(dates, key = { it.key }) { pill ->
            DatePillItem(
                dayName = pill.dayName,
                dayNumber = pill.dayNumber,
                isSelected = pill.isSelected,
                onClick = { onDateClick(pill.key) },
            )
        }
    }
}

@Composable
fun DatePillItem(
    dayName: String,
    dayNumber: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val backgroundColor = if (isSelected) FocusPlanColors.PrimaryDark else Color.Transparent
    val primaryTextColor = if (isSelected) Color.White else FocusPlanColors.TextGray
    val numberTextColor = if (isSelected) Color.White else FocusPlanColors.PrimaryDark

    Column(
        modifier = modifier
            .size(width = 56.dp, height = 84.dp)
            .clip(DatePillShape)
            .background(backgroundColor)
            .semantics { role = Role.Button }
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = dayName.uppercase(),
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.4.sp,
            color = primaryTextColor,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = dayNumber,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = numberTextColor,
        )
    }
}

@Composable
fun TodaysSummaryCard(
    completedTasks: Int,
    totalTasks: Int,
    progressPercent: Int,
    modifier: Modifier = Modifier,
    overline: String = "BUGÜNÜN ÖZETİ",
    headline: String = "Odak Planı",
    taskChipLabel: String = "$completedTasks / $totalTasks Görev tamam",
) {
    val progressRatio = if (totalTasks <= 0) {
        0f
    } else {
        (progressPercent.coerceIn(0, 100) / 100f)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 16.dp,
                shape = SummaryCardShape,
                spotColor = FocusPlanColors.ColoredShadow,
                ambientColor = FocusPlanColors.ColoredShadow,
            )
            .clip(SummaryCardShape)
            .background(FocusPlanColors.SurfaceCard)
            .padding(horizontal = 22.dp, vertical = 20.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SummaryInfoSection(
                overline = overline,
                headline = headline,
                taskChipLabel = taskChipLabel,
                modifier = Modifier.weight(1f),
            )
            ModernProgressRing(
                progressRatio = progressRatio,
                progressPercentLabel = progressPercent.coerceIn(0, 100),
                modifier = Modifier.padding(start = 12.dp),
            )
        }
    }
}

@Composable
private fun SummaryInfoSection(
    overline: String,
    headline: String,
    taskChipLabel: String,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Text(
            text = overline,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.5.sp,
            color = FocusPlanColors.TextGray,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = headline,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = FocusPlanColors.PrimaryDark,
            letterSpacing = (-0.3).sp,
        )
        Spacer(modifier = Modifier.height(14.dp))
        TaskCompletionChip(
            label = taskChipLabel,
        )
    }
}

@Composable
private fun TaskCompletionChip(
    label: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(FocusPlanColors.ChipBackground)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = FocusPlanColors.PrimaryDark,
        )
        Spacer(modifier = Modifier.width(6.dp))
        Icon(
            imageVector = Icons.Rounded.Check,
            contentDescription = null,
            tint = FocusPlanColors.AccentOrange,
            modifier = Modifier.size(16.dp),
        )
    }
}

@Composable
fun ModernProgressRing(
    progressRatio: Float,
    progressPercentLabel: Int,
    modifier: Modifier = Modifier,
    completedCaption: String = "Tamamlandı",
) {
    val clampedRatio = progressRatio.coerceIn(0f, 1f)
    val progressBrush = remember(FocusPlanColors.AccentOrange, FocusPlanColors.PrimaryDark) {
        Brush.linearGradient(
            colors = listOf(FocusPlanColors.AccentOrange, FocusPlanColors.PrimaryDark),
        )
    }
    val trackColor = remember { FocusPlanColors.TrackGray }
    val progressSweep = remember(clampedRatio) { GaugeSweepAngle * clampedRatio }

    Box(
        modifier = modifier.size(120.dp),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = Stroke(width = GaugeStrokeWidth, cap = StrokeCap.Round)
            drawArc(
                color = trackColor,
                startAngle = GaugeStartAngle,
                sweepAngle = GaugeSweepAngle,
                useCenter = false,
                style = stroke,
            )
            if (progressSweep > 0f) {
                drawArc(
                    brush = progressBrush,
                    startAngle = GaugeStartAngle,
                    sweepAngle = progressSweep,
                    useCenter = false,
                    style = stroke,
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "%$progressPercentLabel",
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold,
                color = FocusPlanColors.PrimaryDark,
            )
            Text(
                text = completedCaption,
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                color = FocusPlanColors.TextGray,
            )
        }
    }
}
