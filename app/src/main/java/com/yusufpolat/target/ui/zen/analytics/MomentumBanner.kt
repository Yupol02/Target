package com.yusufpolat.target.ui.zen.analytics

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.automirrored.outlined.TrendingDown
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yusufpolat.target.domain.analytics.MomentumState
import com.yusufpolat.target.ui.theme.ZenColors

/**
 * Momentum & Burnout banner.
 *
 * - [MomentumState.Momentum] aktifse: ALEV ikonunu yumuşakça nefes aldıran (1s loop) animasyon,
 *   gradient sarı-turuncu zemin, "n gün üst üste %X+" başlığı.
 * - [MomentumState.Burnout] aktifse: aşağı yön ikonunu titreten (axis = y) bir uyarı banner,
 *   yumuşak kırmızı/mercan zemin, dik düşüş bilgisi.
 * - [MomentumState.Idle] ise: composable hiç çizmez (`AnimatedVisibility` ile gizlenir).
 *
 * Banner başka mikro-animasyonu olmayan ekranda dikkat çeker; aşırı ya da rahatsız değildir
 * (Apple Health "Trends → Worth a closer look" çubuğuna mimari yakınlık).
 */
@Composable
fun MomentumBanner(
    state: MomentumState,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = state !is MomentumState.Idle,
        enter = fadeIn(tween(400)) + expandVertically(tween(400)),
        exit = fadeOut(tween(220)) + shrinkVertically(tween(220)),
    ) {
        when (state) {
            is MomentumState.Momentum -> MomentumStreakBanner(
                streakDays = state.streakDays,
                averagePercent = state.averagePercent,
                modifier = modifier,
            )
            is MomentumState.Burnout -> BurnoutWarningBanner(
                dropPoints = state.dropPoints,
                recentAveragePercent = state.recentAveragePercent,
                modifier = modifier,
            )
            MomentumState.Idle -> {} // unreachable
        }
    }
}

@Composable
private fun MomentumStreakBanner(
    streakDays: Int,
    averagePercent: Int,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "momentum-pulse")
    val pulseScale by transition.animateFloat(
        initialValue = 1f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "momentum-pulse-scale",
    )
    val rayRotation by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(8_000, easing = LinearEasing),
        ),
        label = "momentum-ray-rotation",
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 8.dp,
                shape = RoundedCornerShape(24.dp),
                ambientColor = Color(0xFFEF6C00).copy(alpha = 0.18f),
                spotColor = Color(0xFFEF6C00).copy(alpha = 0.18f),
            )
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xFFFFF7ED),
                        Color(0xFFFFE0B2),
                    ),
                ),
            )
            .border(1.dp, Color(0xFFEF6C00).copy(alpha = 0.32f), RoundedCornerShape(24.dp))
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .semantics {
                contentDescription = "Momentum aktif: $streakDays gün üst üste yüzde 90 üstü."
            },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.size(54.dp),
            contentAlignment = Alignment.Center,
        ) {
            // Arkaplan ışıma — yavaş döner.
            Canvas(modifier = Modifier.fillMaxSize()) {
                val rays = 12
                val center = Offset(size.width / 2f, size.height / 2f)
                val baseRadius = size.minDimension / 2f
                rotate(rayRotation, center) {
                    repeat(rays) { i ->
                        val angle = (Math.PI * 2 * i / rays).toFloat()
                        val from = Offset(
                            center.x + kotlin.math.cos(angle) * (baseRadius * 0.65f),
                            center.y + kotlin.math.sin(angle) * (baseRadius * 0.65f),
                        )
                        val to = Offset(
                            center.x + kotlin.math.cos(angle) * baseRadius,
                            center.y + kotlin.math.sin(angle) * baseRadius,
                        )
                        drawLine(
                            color = Color(0xFFEF6C00).copy(alpha = 0.28f),
                            start = from,
                            end = to,
                            strokeWidth = 2.5f,
                        )
                    }
                }
            }
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .scale(pulseScale)
                    .clip(CircleShape)
                    .background(Color(0xFFEF6C00)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Outlined.LocalFireDepartment,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier
            .weight(1f),
        ) {
            Text(
                "Momentum",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.2.sp,
                color = Color(0xFFB45309),
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                "$streakDays gün üst üste %90 üstü",
                fontSize = 16.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFF7C2D12),
                lineHeight = 18.sp,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                "Bu seri ortalaman: %$averagePercent · alevi besle",
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = Color(0xFF7C2D12).copy(alpha = 0.85f),
            )
        }
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(Color.White.copy(alpha = 0.65f))
                .border(1.dp, Color(0xFFEF6C00).copy(alpha = 0.45f), RoundedCornerShape(50))
                .padding(horizontal = 12.dp, vertical = 6.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Outlined.WbSunny,
                    contentDescription = null,
                    tint = Color(0xFFEF6C00),
                    modifier = Modifier.size(14.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    "$streakDays G",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFF7C2D12),
                )
            }
        }
    }
}

@Composable
private fun BurnoutWarningBanner(
    dropPoints: Int,
    recentAveragePercent: Int,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "burnout-shake")
    val verticalOffset by transition.animateFloat(
        initialValue = 0f,
        targetValue = 3f,
        animationSpec = infiniteRepeatable(
            animation = tween(700, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "burnout-shake-y",
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 6.dp,
                shape = RoundedCornerShape(24.dp),
                ambientColor = Color(0xFFDC2626).copy(alpha = 0.16f),
                spotColor = Color(0xFFDC2626).copy(alpha = 0.16f),
            )
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xFFFFF1F2),
                        Color(0xFFFEE2E2),
                    ),
                ),
            )
            .border(1.dp, Color(0xFFDC2626).copy(alpha = 0.32f), RoundedCornerShape(24.dp))
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .semantics {
                contentDescription =
                    "Yorulma sinyali: son üç günde $dropPoints puan düşüş, son ortalama yüzde $recentAveragePercent."
            },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(Color(0xFFDC2626)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.AutoMirrored.Outlined.TrendingDown,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier
                    .size(22.dp)
                    .offsetY(verticalOffset),
            )
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                "Yorulma sinyali",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.2.sp,
                color = Color(0xFF991B1B),
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                "Son 3 gün -$dropPoints puan",
                fontSize = 16.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFF7F1D1D),
                lineHeight = 18.sp,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                "Son ortalama %$recentAveragePercent · ritmi yumuşat, bir gün hafif planla",
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = Color(0xFF7F1D1D).copy(alpha = 0.85f),
            )
        }
    }
}

private fun Modifier.offsetY(dpValue: Float): Modifier =
    this.then(Modifier.padding(top = dpValue.dp))
