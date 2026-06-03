package com.yusufpolat.target.ui.zen.analytics

import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.material.icons.automirrored.outlined.AltRoute
import androidx.compose.material.icons.automirrored.outlined.TrendingDown
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yusufpolat.target.domain.analytics.CategoryCorrelation
import com.yusufpolat.target.ui.theme.ZenColors
import com.yusufpolat.target.ui.zen.categorySectionPresentation
import kotlin.math.abs

/**
 * Davranışsal korelasyon kartı.
 *
 * Karar: 7 kategorili tam bezier ağı (21 kenar) görsel olarak gürültülü olur.
 * Onun yerine **list-of-bonds** tasarımı kullanıyorum: her satır iki düğüm + bağ çizgisi
 * + uplift rozetidir. Apple Health'in "Highlights" satırlarına benzer.
 * Bilgi yoğunluğu yüksek, hızlı taranabilir.
 *
 * Renkler:
 * - Pozitif uplift (zincirleme amplifikasyon) → Yeşil dalgalı bağ.
 * - Negatif uplift (baskı) → Kırmızı kesik bağ.
 * - Nötr → soluk gri bağ.
 */
@Composable
fun CorrelationGraphCard(
    correlations: List<CategoryCorrelation>,
    modifier: Modifier = Modifier,
) {
    AnalyticsGlassCard(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(Color(0xFFE0E7FF)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.AutoMirrored.Outlined.AltRoute,
                    contentDescription = null,
                    tint = Color(0xFF4338CA),
                    modifier = Modifier.size(18.dp),
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    "Zincirleme Etki",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = ZenColors.PrimaryDark,
                )
                Text(
                    "Bir kategorideki başarı, gün içinde diğerini nasıl etkiliyor?",
                    fontSize = 11.sp,
                    color = ZenColors.TextGray,
                )
            }
        }
        Spacer(modifier = Modifier.height(14.dp))

        if (correlations.isEmpty()) {
            CorrelationEmptyState()
        } else {
            correlations.forEachIndexed { idx, c ->
                CorrelationRow(corr = c, animationDelayKey = idx)
                if (idx != correlations.lastIndex) {
                    Spacer(modifier = Modifier.height(10.dp))
                }
            }
        }
        }
    }
}

@Composable
private fun CorrelationEmptyState() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(ZenColors.AnalyzeInset)
            .padding(vertical = 28.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            "Belirgin bir zincirleme etki saptanmadı.",
            fontSize = 12.sp,
            color = ZenColors.TextGray,
            fontWeight = FontWeight.Medium,
        )
    }
}

@Composable
private fun CorrelationRow(
    corr: CategoryCorrelation,
    animationDelayKey: Int,
) {
    val pearsonAbs = abs(corr.pearson)
    val animatedStrength by animateFloatAsState(
        targetValue = pearsonAbs.coerceIn(0f, 1f),
        animationSpec = tween(600),
        label = "corr-strength-$animationDelayKey",
    )
    val (lineColor, badgeBg, badgeFg, icon, prefix) = when (corr.direction) {
        CategoryCorrelation.Direction.AMPLIFIES -> CorrStyle(
            line = Color(0xFF059669),
            badgeBg = Color(0xFFD1FAE5),
            badgeFg = Color(0xFF065F46),
            icon = Icons.AutoMirrored.Outlined.TrendingUp,
            prefix = "+",
        )
        CategoryCorrelation.Direction.SUPPRESSES -> CorrStyle(
            line = Color(0xFFDC2626),
            badgeBg = Color(0xFFFEE2E2),
            badgeFg = Color(0xFF7F1D1D),
            icon = Icons.AutoMirrored.Outlined.TrendingDown,
            prefix = "",
        )
        CategoryCorrelation.Direction.NEUTRAL -> CorrStyle(
            line = ZenColors.TextGray.copy(alpha = 0.55f),
            badgeBg = ZenColors.AnalyzeInset,
            badgeFg = ZenColors.PrimaryDark,
            icon = Icons.AutoMirrored.Outlined.TrendingUp,
            prefix = if (corr.conditionalUplift >= 0f) "+" else "",
        )
    }

    val sourceTitle = remember(corr.sourceCategory) { categorySectionPresentation(corr.sourceCategory).title }
    val targetTitle = remember(corr.targetCategory) { categorySectionPresentation(corr.targetCategory).title }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(ZenColors.AnalyzeInset)
            .border(1.dp, ZenColors.StrokeSubtle, RoundedCornerShape(18.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            CorrelationNode(label = sourceTitle, modifier = Modifier.weight(1f))
            CorrelationConnector(
                color = lineColor,
                strength = animatedStrength,
                modifier = Modifier
                    .weight(1.2f)
                    .height(36.dp)
                    .padding(horizontal = 6.dp),
            )
            CorrelationNode(
                label = targetTitle,
                modifier = Modifier.weight(1f),
                rightAligned = true,
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "Bağ gücü",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = ZenColors.TextGray,
                )
                Text(
                    "${(animatedStrength * 100).toInt()}%",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = lineColor,
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            LinearProgressIndicator(
                progress = { animatedStrength },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(50)),
                color = lineColor,
                trackColor = ZenColors.AnalyzeInset,
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(badgeBg)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(icon, contentDescription = null, tint = badgeFg, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "$prefix${corr.conditionalUplift.toInt()} puan",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = badgeFg,
                    )
                }
            }
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = describeCorrelation(corr),
                fontSize = 11.sp,
                lineHeight = 14.sp,
                fontWeight = FontWeight.Medium,
                color = ZenColors.TextBodyMuted,
            )
        }
    }
}

private data class CorrStyle(
    val line: Color,
    val badgeBg: Color,
    val badgeFg: Color,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val prefix: String,
)

@Composable
private fun CorrelationNode(
    label: String,
    modifier: Modifier = Modifier,
    rightAligned: Boolean = false,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(ZenColors.SurfaceCard)
            .border(1.dp, ZenColors.StrokeSubtle, RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        contentAlignment = if (rightAligned) Alignment.CenterEnd else Alignment.CenterStart,
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = ZenColors.PrimaryDark,
            maxLines = 2,
            lineHeight = 14.sp,
        )
    }
}

/**
 * İki düğümü birleştiren bezier kavisi. Strength yükseldikçe çizgi
 * kalınlaşır ve dolgun renge yaklaşır — zayıf bağıntılar şeffaflaşır.
 */
@Composable
private fun CorrelationConnector(
    color: Color,
    strength: Float,
    modifier: Modifier = Modifier,
) {
    val s = strength.coerceIn(0f, 1f)
    val strokeWidthDp = (1.4f + 2.6f * s).dp
    val alpha = 0.35f + 0.65f * s
    androidx.compose.foundation.Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cy = h / 2f
        val path = androidx.compose.ui.graphics.Path().apply {
            moveTo(0f, cy)
            // S harfi şeklinde simetrik bezier — soft, akıcı.
            cubicTo(
                w * 0.35f, cy - h * 0.45f,
                w * 0.65f, cy + h * 0.45f,
                w, cy,
            )
        }
        drawPath(
            path = path,
            color = color.copy(alpha = alpha),
            style = androidx.compose.ui.graphics.drawscope.Stroke(
                width = strokeWidthDp.toPx(),
                cap = androidx.compose.ui.graphics.StrokeCap.Round,
            ),
        )
        // Bağlantı uçlarındaki minik düğüm noktaları.
        drawCircle(
            color = color.copy(alpha = alpha),
            radius = (3.5f + 2f * s).dp.toPx(),
            center = androidx.compose.ui.geometry.Offset(0f, cy),
        )
        drawCircle(
            color = color.copy(alpha = alpha),
            radius = (3.5f + 2f * s).dp.toPx(),
            center = androidx.compose.ui.geometry.Offset(w, cy),
        )
    }
}

private fun describeCorrelation(corr: CategoryCorrelation): AnnotatedString {
    val src = categorySectionPresentation(corr.sourceCategory).title
    val tgt = categorySectionPresentation(corr.targetCategory).title
    val pct = corr.conditionalUplift.toInt()
    return buildAnnotatedString {
        when (corr.direction) {
            CategoryCorrelation.Direction.AMPLIFIES -> {
                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(src) }
                append(" güçlüyse ")
                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(tgt) }
                append(" %$pct daha başarılı.")
            }
            CategoryCorrelation.Direction.SUPPRESSES -> {
                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(src) }
                append(" yüksekken ")
                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(tgt) }
                append(" ${abs(pct)} puan düşüyor.")
            }
            CategoryCorrelation.Direction.NEUTRAL -> {
                append("Hafif bağ: ")
                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(src) }
                append(" ↔ ")
                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(tgt) }
                append(" · ${corr.observations} gün gözlem.")
            }
        }
    }
}
