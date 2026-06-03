package com.yusufpolat.target.ui.zen.analytics

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.yusufpolat.target.ui.theme.ZenColors

/**
 * Analitik kartları için hafif cam yüzey + yumuşak gölge (SaaS panel estetiği).
 */
@Composable
fun AnalyticsGlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 28.dp,
    elevation: Dp = 8.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .shadow(
                elevation = elevation,
                shape = RoundedCornerShape(cornerRadius),
                ambientColor = ZenColors.PrimaryDark.copy(alpha = 0.05f),
                spotColor = ZenColors.PrimaryDark.copy(alpha = 0.1f),
            )
            .clip(RoundedCornerShape(cornerRadius))
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.92f),
                        Color(0xFFF8FAFC).copy(alpha = 0.88f),
                    ),
                ),
            )
            .border(1.dp, Color.White.copy(alpha = 0.65f), RoundedCornerShape(cornerRadius))
            .border(1.dp, ZenColors.StrokeSubtle.copy(alpha = 0.55f), RoundedCornerShape(cornerRadius)),
        content = content,
    )
}
