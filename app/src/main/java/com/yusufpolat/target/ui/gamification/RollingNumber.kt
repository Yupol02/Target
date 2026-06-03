package com.yusufpolat.target.ui.gamification

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp

/**
 * Casino-stili rolling number — toplam XP değiştiğinde her hane sırayla
 * yukarıdan aşağı kayar; göz "büyüme"yi hissedilebilir bir ritimle algılar.
 *
 *  - `targetValue` değiştiğinde `animateFloatAsState` ile interpolasyon yapılır.
 *  - Aktif animasyon süresi `animationDurationMs` ile kontrol edilir
 *    (varsayılan 900ms — "büyük artış" hissi için ideal).
 *  - Her hane [AnimatedContent] içinde tek başına slide eder; göz sayıyı
 *    "yuvarlanırken" yakalar (mental Counter Hook).
 */
@Composable
fun RollingNumber(
    targetValue: Int,
    modifier: Modifier = Modifier,
    fontSize: TextUnit = 28.sp,
    fontWeight: FontWeight = FontWeight.Black,
    color: Color = Color.White,
    animationDurationMs: Int = 900,
    prefix: String = "",
    suffix: String = "",
) {
    val animated by animateFloatAsState(
        targetValue = targetValue.toFloat(),
        animationSpec = tween(animationDurationMs, easing = LinearOutSlowInEasing),
        label = "rolling-number",
    )
    val displayValue = animated.toInt()
    val ascending = animated > 0f

    Row(modifier = modifier) {
        if (prefix.isNotEmpty()) {
            Text(prefix, fontSize = fontSize, fontWeight = fontWeight, color = color)
        }
        val text = displayValue.toString()
        text.forEachIndexed { index, char ->
            AnimatedContent(
                targetState = char,
                transitionSpec = {
                    val sign = if (ascending) 1 else -1
                    (slideInVertically { full -> full * sign } + fadeIn(tween(220)))
                        .togetherWith(slideOutVertically { full -> -full * sign } + fadeOut(tween(160)))
                },
                label = "digit-$index",
            ) { ch ->
                Text(
                    text = ch.toString(),
                    fontSize = fontSize,
                    fontWeight = fontWeight,
                    color = color,
                )
            }
        }
        if (suffix.isNotEmpty()) {
            Text(suffix, fontSize = fontSize, fontWeight = fontWeight, color = color)
        }
    }
}
