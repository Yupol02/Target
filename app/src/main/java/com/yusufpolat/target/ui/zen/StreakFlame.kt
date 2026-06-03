package com.yusufpolat.target.ui.zen

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yusufpolat.target.data.Task
import kotlin.math.roundToInt

/** Seri ateşinin yandığı eşik — günün görevlerinin en az %30'u tamamlanmalı. */
const val STREAK_ACTIVATION_THRESHOLD: Float = 0.30f

/**
 * Günlük görev başarma oranı (0..1) → seri ateşi aktif mi?
 */
fun isStreakFlameActive(dailyTasks: List<Task>): Boolean {
    if (dailyTasks.isEmpty()) return false
    val completed = dailyTasks.count { it.completed }
    val ratio = completed.toFloat() / dailyTasks.size
    return ratio >= STREAK_ACTIVATION_THRESHOLD
}

fun dailyCompletionRatio(dailyTasks: List<Task>): Float {
    if (dailyTasks.isEmpty()) return 0f
    return dailyTasks.count { it.completed }.toFloat() / dailyTasks.size
}

/**
 * Duolingo benzeri "nefes alan" seri ateşi.
 *
 * Tasarım:
 *  - Aktif (`active=true`): Sıcak gradient alev rengi, halo (radial blur),
 *    yumuşak nabız scale animasyonu (1.0 ↔ 1.08), küçük yukarı-aşağı sallanma.
 *  - Pasif: Gri ton, halo yok, animasyon yavaş ve %2'lik nefes (canlılık ipucu).
 *  - Sayı bilgisi rozetin yanında: aktiflendiğinde turuncu, pasifte gri.
 *  - Clickable: Açıklayıcı AlertDialog (Duolingo'nun "What's a streak?" pattern'i).
 */
@Composable
fun StreakFlame(
    streakCount: Int,
    active: Boolean,
    completionRatio: Float,
    modifier: Modifier = Modifier,
) {
    var showInfoDialog by remember { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme

    val transition = rememberInfiniteTransition(label = "streak-flame")
    val pulse by transition.animateFloat(
        initialValue = 1f,
        targetValue = if (active) 1.08f else 1.02f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse",
    )
    val haloAlpha by transition.animateFloat(
        initialValue = if (active) 0.45f else 0f,
        targetValue = if (active) 0.85f else 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "halo",
    )
    val sway by transition.animateFloat(
        initialValue = -1.4f,
        targetValue = 1.4f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "sway",
    )

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (active) colors.primaryContainer else colors.surfaceVariant)
            .border(
                width = 1.dp,
                color = if (active) colors.primary.copy(alpha = 0.35f) else colors.outline,
                shape = RoundedCornerShape(14.dp),
            )
            .clickable { showInfoDialog = true }
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.size(28.dp),
            contentAlignment = Alignment.Center,
        ) {
            // Halo (yalnızca aktifken görünür, scale ile birlikte değişir).
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .drawBehind {
                        if (haloAlpha > 0f) {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        colors.primary.copy(alpha = haloAlpha * 0.6f),
                                        colors.primary.copy(alpha = 0f),
                                    ),
                                    center = Offset(size.width / 2f, size.height / 2f),
                                    radius = size.minDimension * 0.85f,
                                ),
                            )
                        }
                    },
            )
            Icon(
                imageVector = Icons.Outlined.LocalFireDepartment,
                contentDescription = if (active) {
                    "Seri ateşi aktif"
                } else {
                    "Seri ateşi sönük — günün %30'unu tamamla"
                },
                modifier = Modifier
                    .size(20.dp)
                    .scale(pulse)
                    .let { mod ->
                        // Hafif sallanma efekti (rotation taklidi — graphicsLayer'sız)
                        mod.padding(start = (sway / 2).dp.coerceAtLeast(0.dp))
                    },
                // Compose Icon imageVector ile gradient yapmak gerekirse Canvas
                // gerekir; basit ama net çözüm: tek renk + halo katmanı.
                tint = if (active) colors.primary else colors.onSurfaceVariant,
            )
        }
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = "$streakCount",
            fontSize = 13.sp,
            fontWeight = FontWeight.Black,
            color = if (active) colors.onPrimaryContainer else colors.onSurfaceVariant,
        )
    }

    if (showInfoDialog) {
        StreakFlameInfoDialog(
            streakCount = streakCount,
            active = active,
            completionRatio = completionRatio,
            onDismiss = { showInfoDialog = false },
        )
    }
}

@Composable
private fun StreakFlameInfoDialog(
    streakCount: Int,
    active: Boolean,
    completionRatio: Float,
    onDismiss: () -> Unit,
) {
    val pct = (completionRatio * 100f).roundToInt().coerceIn(0, 100)
    val threshold = (STREAK_ACTIVATION_THRESHOLD * 100f).roundToInt()
    val colors = MaterialTheme.colorScheme

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                Icons.Outlined.LocalFireDepartment,
                contentDescription = null,
                tint = if (active) colors.primary else colors.onSurfaceVariant,
                modifier = Modifier.size(40.dp),
            )
        },
        title = {
            Text(
                if (active) "Seri ateşin canlı! 🔥" else "Seri ateşin sönük",
                fontWeight = FontWeight.Black,
                color = colors.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = if (active) {
                        "Bugünün görevlerinin %$pct'ini tamamladın — seri ateşin yanıyor. " +
                            "Günü kapatmadan önce %$threshold eşiğinin altına düşersen sönecek."
                    } else {
                        "Seri ateşini canlı tutmak için günlük görevlerinin en az %$threshold'unu " +
                            "tamamlamalısın! Şu an oranın: %$pct."
                    },
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    color = colors.onSurface,
                )
                Spacer(modifier = Modifier.height(16.dp))
                StreakProgressBar(ratio = completionRatio, active = active)
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        "%$pct tamamlandı",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurfaceVariant,
                    )
                    Text(
                        "Eşik: %$threshold",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (active) colors.primary else colors.onSurfaceVariant,
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.primaryContainer)
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(colors.surface),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            "$streakCount",
                            fontWeight = FontWeight.Black,
                            color = colors.onPrimaryContainer,
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            "Mevcut serin",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.onSurfaceVariant,
                        )
                        Text(
                            "$streakCount gün",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.onSurface,
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Anladım", fontWeight = FontWeight.Bold)
            }
        },
    )
}

@Composable
private fun StreakProgressBar(ratio: Float, active: Boolean) {
    val clamped = ratio.coerceIn(0f, 1f)
    val colors = MaterialTheme.colorScheme
    LinearProgressIndicator(
        progress = { clamped },
        modifier = Modifier
            .fillMaxWidth()
            .height(8.dp)
            .clip(RoundedCornerShape(50)),
        color = if (active) colors.primary else colors.onSurfaceVariant,
        trackColor = colors.surfaceVariant,
    )
}
