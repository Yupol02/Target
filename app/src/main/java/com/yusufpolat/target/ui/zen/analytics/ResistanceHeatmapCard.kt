package com.yusufpolat.target.ui.zen.analytics

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Whatshot
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.yusufpolat.target.domain.analytics.HeatmapCell
import com.yusufpolat.target.domain.analytics.ResistanceHeatmap
import com.yusufpolat.target.domain.analytics.TimeOfDayBucket
import com.yusufpolat.target.ui.theme.ZenColors
import java.time.DayOfWeek

/**
 * "Direnç ısı haritası" — haftanın günü × günün dilimi matrisi.
 *
 * Tasarım ilkeleri:
 * - Canvas tabanlı tek geçiş çizim (Compose hiyerarşisi minimum, GPU dostu).
 * - Renk çubuğu: Direnç (yüksek) → Kırmızı; Nötr → Sarı/Bej; Yüksek başarı → Yeşil.
 * - "Haftanın Zirvesi" hücresi parıldayan halka ile vurgulanır (infinite transition).
 * - Boş hücreler "soluk taş" tonunda — kullanıcıyı yargılamaz, sadece boş.
 * - A11y: tüm grid'in genel açıklaması; her hücre semantic node yerine tek summary
 *   (200+ node yerine 1 node) — TalkBack'te taranabilir kalır, performans bozulmaz.
 */
@Composable
fun ResistanceHeatmapCard(
    heatmap: ResistanceHeatmap,
    modifier: Modifier = Modifier,
) {
    AnalyticsGlassCard(
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp),
        ) {
        HeatmapHeader()
        Spacer(modifier = Modifier.height(14.dp))
        if (heatmap.totalTasks == 0) {
            HeatmapEmptyState()
            return@Column
        }
        HeatmapGridCanvas(heatmap = heatmap)
        Spacer(modifier = Modifier.height(14.dp))
        HeatmapLegend()
        Spacer(modifier = Modifier.height(14.dp))
        HeatmapHighlightsRow(heatmap = heatmap)
        }
    }
}

@Composable
private fun HeatmapHeader() {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(Color(0xFFFEE2E2)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Outlined.Whatshot,
                contentDescription = null,
                tint = Color(0xFFDC2626),
                modifier = Modifier.size(18.dp),
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column {
            Text(
                "Zaman / Direnç Haritası",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = ZenColors.PrimaryDark,
            )
            Text(
                "Haftanın hangi diliminde akıyorsun, nerede direnç var?",
                fontSize = 11.sp,
                color = ZenColors.TextGray,
            )
        }
    }
}

@Composable
private fun HeatmapEmptyState() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(ZenColors.AnalyzeInset)
            .padding(vertical = 28.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            "Görev verisi birikince ısı haritası çizilir.",
            fontSize = 12.sp,
            color = ZenColors.TextGray,
            fontWeight = FontWeight.Medium,
        )
    }
}

private val gridDays: List<DayOfWeek> = listOf(
    DayOfWeek.MONDAY,
    DayOfWeek.TUESDAY,
    DayOfWeek.WEDNESDAY,
    DayOfWeek.THURSDAY,
    DayOfWeek.FRIDAY,
    DayOfWeek.SATURDAY,
    DayOfWeek.SUNDAY,
)

private val gridBuckets: List<TimeOfDayBucket> = TimeOfDayBucket.values().toList()

/**
 * Canvas grid: solda gün etiketleri, üstte zaman dilimi başlıkları, ortada hücreler.
 * Yüksekliği aspect ratio ile kararlı tut — telefon-tablet farkı etkilenmesin.
 */
@Composable
private fun HeatmapGridCanvas(heatmap: ResistanceHeatmap) {
    val cellGap = 4.dp
    val cornerRadius = 6.dp
    val labelLeftWidth = 30.dp
    val labelTopHeight = 22.dp

    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()

    val labelStyle = remember {
        TextStyle(
            fontSize = 10.sp,
            color = Color(0xFF6B7480),
            fontWeight = FontWeight.SemiBold,
        )
    }

    val cellLabelStyle = remember {
        TextStyle(
            fontSize = 9.sp,
            color = Color.White,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        )
    }

    // Parlayan zirve hücresi için sürekli animasyon.
    val glow = rememberInfiniteTransition(label = "heatmap-glow")
    val glowAlpha by glow.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "heatmap-glow-alpha",
    )

    val a11y = remember(heatmap) { buildHeatmapSummary(heatmap) }

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1.55f) // 6 sütun × 7 satır oranı → ekrana naturel oturur
            .semantics { contentDescription = a11y },
    ) {
        val gapPx = with(density) { cellGap.toPx() }
        val cornerPx = with(density) { cornerRadius.toPx() }
        val leftPad = with(density) { labelLeftWidth.toPx() }
        val topPad = with(density) { labelTopHeight.toPx() }

        val totalCols = gridBuckets.size
        val totalRows = gridDays.size

        val gridLeft = leftPad + gapPx
        val gridTop = topPad + gapPx
        val gridRight = size.width
        val gridBottom = size.height

        val gridWidth = gridRight - gridLeft
        val gridHeight = gridBottom - gridTop

        val cellWidth = (gridWidth - gapPx * (totalCols - 1)) / totalCols
        val cellHeight = (gridHeight - gapPx * (totalRows - 1)) / totalRows

        for (col in 0 until totalCols) {
            val bucket = gridBuckets[col]
            val text = textMeasurer.measure(
                text = AnnotatedString(bucket.shortLabel),
                style = labelStyle,
            )
            val cx = gridLeft + col * (cellWidth + gapPx) + cellWidth / 2f - text.size.width / 2f
            drawText(
                textLayoutResult = text,
                topLeft = Offset(cx, 0f),
            )
        }

        for (row in 0 until totalRows) {
            val day = gridDays[row]
            val text = textMeasurer.measure(
                text = AnnotatedString(shortDayLabelTr(day)),
                style = labelStyle,
            )
            val cy = gridTop + row * (cellHeight + gapPx) + cellHeight / 2f - text.size.height / 2f
            drawText(
                textLayoutResult = text,
                topLeft = Offset(0f, cy),
            )
        }

        val bestKey = heatmap.bestCell?.let { it.dayOfWeek to it.bucket }
        val worstKey = heatmap.worstCell?.let { it.dayOfWeek to it.bucket }

        for (row in 0 until totalRows) {
            for (col in 0 until totalCols) {
                val day = gridDays[row]
                val bucket = gridBuckets[col]
                val cell = heatmap.cell(day, bucket) ?: continue

                val x = gridLeft + col * (cellWidth + gapPx)
                val y = gridTop + row * (cellHeight + gapPx)

                val baseColor = cellColor(cell)
                drawRoundRect(
                    color = baseColor,
                    topLeft = Offset(x, y),
                    size = Size(cellWidth, cellHeight),
                    cornerRadius = CornerRadius(cornerPx, cornerPx),
                )

                if (cell.hasData) {
                    val pct = (cell.completionRate * 100).toInt()
                    val labelText = textMeasurer.measure(
                        text = AnnotatedString("$pct"),
                        style = cellLabelStyle.copy(
                            color = if (cell.completionRate < 0.45f) Color(0xFF1F1F1F) else Color.White,
                        ),
                    )
                    val tx = x + cellWidth / 2f - labelText.size.width / 2f
                    val ty = y + cellHeight / 2f - labelText.size.height / 2f
                    drawText(
                        textLayoutResult = labelText,
                        topLeft = Offset(tx, ty),
                    )
                }

                val isBest = bestKey != null && bestKey == (day to bucket)
                val isWorst = worstKey != null && worstKey == (day to bucket)

                if (isBest) {
                    val ringWidth = with(density) { 2.dp.toPx() }
                    drawRoundRect(
                        color = Color(0xFF059669).copy(alpha = glowAlpha),
                        topLeft = Offset(x - ringWidth / 2f, y - ringWidth / 2f),
                        size = Size(cellWidth + ringWidth, cellHeight + ringWidth),
                        cornerRadius = CornerRadius(cornerPx + 2f, cornerPx + 2f),
                        style = Stroke(width = ringWidth),
                    )
                } else if (isWorst) {
                    val ringWidth = with(density) { 1.6.dp.toPx() }
                    drawRoundRect(
                        color = Color(0xFFDC2626).copy(alpha = 0.55f),
                        topLeft = Offset(x - ringWidth / 2f, y - ringWidth / 2f),
                        size = Size(cellWidth + ringWidth, cellHeight + ringWidth),
                        cornerRadius = CornerRadius(cornerPx + 2f, cornerPx + 2f),
                        style = Stroke(width = ringWidth),
                    )
                }
            }
        }
    }
}

/**
 * Direnç → Başarı renk skalası. Üç noktalı doğrusal interpolasyon:
 * 0.0 (kırmızı) → 0.5 (sarımsı / bej) → 1.0 (yeşil).
 *
 * Veri yoksa yumuşak nötr ton döner — kullanıcıya boşluk hissi vermez.
 */
private fun cellColor(cell: HeatmapCell): Color {
    if (!cell.hasData) return Color(0xFFE6E1DA).copy(alpha = 0.55f)
    val low = Color(0xFFE76F51) // direnç (kırmızı-mercan)
    val mid = Color(0xFFF4A261) // ılık nötr (turuncu-amber)
    val high = Color(0xFF7C9A82) // akış (zen yeşili)
    val r = cell.completionRate.coerceIn(0f, 1f)
    return if (r < 0.5f) lerp(low, mid, (r / 0.5f)) else lerp(mid, high, ((r - 0.5f) / 0.5f))
}

@Composable
private fun HeatmapLegend() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LegendChip("Direnç", Color(0xFFE76F51))
        Spacer(modifier = Modifier.width(8.dp))
        LegendChip("Geliştir", Color(0xFFF4A261))
        Spacer(modifier = Modifier.width(8.dp))
        LegendChip("Akış", Color(0xFF7C9A82))
        Spacer(modifier = Modifier.weight(1f))
        Text(
            "%hücre",
            fontSize = 9.sp,
            fontWeight = FontWeight.Medium,
            color = ZenColors.TextGray,
        )
    }
}

@Composable
private fun LegendChip(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(color),
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            label,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            color = ZenColors.PrimaryDark,
        )
    }
}

@Composable
private fun HeatmapHighlightsRow(heatmap: ResistanceHeatmap) {
    val best = heatmap.bestCell
    val worst = heatmap.worstCell
    if (best == null && worst == null) return

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (best != null && best.completionRate >= 0.6f) {
            HighlightCard(
                modifier = Modifier.weight(1f),
                title = "Akış zirven",
                subtitle = buildHighlightSubtitle(best),
                emphasisColor = Color(0xFF059669),
                bgColor = Color(0xFFD1FAE5),
                iconColor = Color(0xFF059669),
                isBest = true,
            )
        }
        if (worst != null && worst.completionRate <= 0.5f && worst.taskCount >= 2) {
            HighlightCard(
                modifier = Modifier.weight(1f),
                title = "Direnç noktan",
                subtitle = buildHighlightSubtitle(worst),
                emphasisColor = Color(0xFFDC2626),
                bgColor = Color(0xFFFEE2E2),
                iconColor = Color(0xFFDC2626),
                isBest = false,
            )
        }
    }
}

@Composable
private fun HighlightCard(
    modifier: Modifier,
    title: String,
    subtitle: AnnotatedString,
    emphasisColor: Color,
    bgColor: Color,
    iconColor: Color,
    isBest: Boolean,
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(bgColor.copy(alpha = 0.55f))
            .border(1.dp, emphasisColor.copy(alpha = 0.32f), RoundedCornerShape(16.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(bgColor),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                if (isBest) Icons.Outlined.Bolt else Icons.Outlined.Whatshot,
                contentDescription = null,
                tint = iconColor,
                modifier = Modifier.size(16.dp),
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column {
            Text(
                title,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.4.sp,
                color = emphasisColor,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                subtitle,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = ZenColors.PrimaryDark,
                lineHeight = 14.sp,
            )
        }
    }
}

private fun buildHighlightSubtitle(cell: HeatmapCell): AnnotatedString = buildAnnotatedString {
    append(longDayLabelTr(cell.dayOfWeek))
    append(" · ")
    append(cell.bucket.label)
    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
        append(" · %${(cell.completionRate * 100).toInt()}")
    }
}

private fun buildHeatmapSummary(heatmap: ResistanceHeatmap): String {
    val avg = (heatmap.averageCompletion * 100).toInt()
    val best = heatmap.bestCell
    val worst = heatmap.worstCell
    return buildString {
        append("Zaman ve direnç ısı haritası. ")
        append("Tüm hücrelerin ortalaması yüzde $avg. ")
        if (best != null) {
            append("En iyi: ${longDayLabelTr(best.dayOfWeek)}, ${best.bucket.label}, yüzde ${(best.completionRate * 100).toInt()}. ")
        }
        if (worst != null && worst.completionRate < 0.5f) {
            append("En çok direnç: ${longDayLabelTr(worst.dayOfWeek)}, ${worst.bucket.label}, yüzde ${(worst.completionRate * 100).toInt()}.")
        }
    }
}

internal fun shortDayLabelTr(d: DayOfWeek): String = when (d) {
    DayOfWeek.MONDAY -> "Pzt"
    DayOfWeek.TUESDAY -> "Sal"
    DayOfWeek.WEDNESDAY -> "Çar"
    DayOfWeek.THURSDAY -> "Per"
    DayOfWeek.FRIDAY -> "Cum"
    DayOfWeek.SATURDAY -> "Cmt"
    DayOfWeek.SUNDAY -> "Paz"
}

internal fun longDayLabelTr(d: DayOfWeek): String = when (d) {
    DayOfWeek.MONDAY -> "Pazartesi"
    DayOfWeek.TUESDAY -> "Salı"
    DayOfWeek.WEDNESDAY -> "Çarşamba"
    DayOfWeek.THURSDAY -> "Perşembe"
    DayOfWeek.FRIDAY -> "Cuma"
    DayOfWeek.SATURDAY -> "Cumartesi"
    DayOfWeek.SUNDAY -> "Pazar"
}

@Suppress("unused")
private fun Color.toArgbHex(): String = String.format("#%08X", toArgb())
