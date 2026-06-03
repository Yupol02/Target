package com.yusufpolat.target.ui.zen

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yusufpolat.target.data.EpicCelebrationEvent
import com.yusufpolat.target.data.defaultZenBadges
import com.yusufpolat.target.ui.theme.ZenColors
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

fun EpicCelebrationEvent.toOverlayData(): EpicCelebrationData = when (this) {
    is EpicCelebrationEvent.BadgesUnlocked -> {
        val templates = defaultZenBadges()
        val idsSorted = badgeIds.sorted()
        val primary = templates.first { it.id == idsSorted.first() }
        when (idsSorted.size) {
            1 -> EpicCelebrationData(
                title = primary.title,
                subtitle = "KOLEKSİYONA EKLENDİ",
                xpAward = 0,
                icon = primary.icon,
                iconTint = primary.color,
                iconBgColor = primary.bg,
            )
            else -> EpicCelebrationData(
                title = "Yeni başarımlar",
                subtitle = "${idsSorted.size} rozet koleksiyonuna eklendi",
                xpAward = 0,
                icon = Icons.Outlined.EmojiEvents,
                iconTint = Color(0xFFF59E0B),
                iconBgColor = Color(0xFFFFFBEB),
            )
        }
    }
}

data class EpicCelebrationData(
    val title: String,
    val subtitle: String,
    /** 0 veya negatifse XP satırı gösterilmez (kilitli rozet ipucu). */
    val xpAward: Int,
    val icon: ImageVector,
    val iconTint: Color,
    val iconBgColor: Color,
)

@Composable
fun EpicCelebrationOverlay(
    data: EpicCelebrationData,
    onDismiss: () -> Unit,
) {
    val scrimAlpha by animateFloatAsState(0.58f, animationSpec = tween(220), label = "scrim")
    var entranceReady by remember { mutableStateOf(false) }
    LaunchedEffect(data) {
        entranceReady = false
        delay(24)
        entranceReady = true
    }
    val cardScale by animateFloatAsState(
        targetValue = if (entranceReady) 1f else 0.82f,
        animationSpec = spring(dampingRatio = 0.58f, stiffness = 320f),
        label = "card-scale",
    )
    val cardAlpha by animateFloatAsState(
        targetValue = if (entranceReady) 1f else 0f,
        animationSpec = tween(320, easing = FastOutSlowInEasing),
        label = "card-alpha",
    )
    val ringPulse = rememberInfiniteTransition(label = "ring")
    val pulse by ringPulse.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse",
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = scrimAlpha))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss,
            ),
        contentAlignment = Alignment.Center,
    ) {
        ConfettiBurstLayer(modifier = Modifier.fillMaxSize())

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .scale(cardScale * pulse.coerceIn(0.94f, 1.04f))
                .alpha(cardAlpha)
                .padding(28.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) { /* kart tıklaması dismiss'i tetiklemesin */ },
        ) {
            Box(
                modifier = Modifier
                    .shadow(24.dp, CircleShape, spotColor = data.iconTint.copy(alpha = 0.45f))
                    .size(112.dp)
                    .background(
                        brush = Brush.radialGradient(
                            colors = listOf(data.iconBgColor, data.iconBgColor.copy(alpha = 0.85f)),
                        ),
                        shape = CircleShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    data.icon,
                    contentDescription = null,
                    tint = data.iconTint,
                    modifier = Modifier.size(56.dp),
                )
            }
            Spacer(modifier = Modifier.height(22.dp))
            Text(
                data.title.uppercase(),
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp,
                color = Color.White.copy(alpha = 0.75f),
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                data.subtitle,
                fontSize = if (data.subtitle.length > 48) 17.sp else 26.sp,
                fontWeight = FontWeight.Black,
                color = Color.White,
                textAlign = TextAlign.Center,
                lineHeight = 24.sp,
                maxLines = 5,
                overflow = TextOverflow.Ellipsis,
            )
            if (data.xpAward > 0) {
                Spacer(modifier = Modifier.height(18.dp))
                Text(
                    "+${data.xpAward} XP",
                    fontSize = 36.sp,
                    fontWeight = FontWeight.Black,
                    color = ZenColors.AccentGreen,
                )
            }
            Spacer(modifier = Modifier.height(28.dp))
            TapHintFooter()
        }
    }
}

@Composable
private fun TapHintFooter() {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(
            Icons.Outlined.TouchApp,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.55f),
            modifier = Modifier.size(20.dp),
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            "Devam etmek için dokun",
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = Color.White.copy(alpha = 0.5f),
        )
    }
}

@Composable
internal fun ConfettiBurstLayer(modifier: Modifier = Modifier) {
    val rnd = remember { Random(42) }
    val specs = remember {
        List(48) {
            Triple(
                rnd.nextFloat(),
                rnd.nextFloat() * 360f,
                Color(
                    red = 0.35f + rnd.nextFloat() * 0.65f,
                    green = 0.45f + rnd.nextFloat() * 0.55f,
                    blue = 0.55f + rnd.nextFloat() * 0.45f,
                    alpha = 0.55f + rnd.nextFloat() * 0.45f,
                ),
            )
        }
    }
    val t = rememberInfiniteTransition(label = "conf")
    val phase by t.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "phase",
    )
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height * 0.38f
        val maxR = size.minDimension * 0.55f
        specs.forEachIndexed { i, (norm, angleDeg, color) ->
            val a = (angleDeg + phase * 120f + i * 7f) * (PI.toFloat() / 180f)
            val dist = maxR * (0.35f + norm * 0.65f) * (0.85f + phase * 0.15f)
            val x = cx + cos(a) * dist
            val y = cy + sin(a) * dist
            drawCircle(
                color = color.copy(alpha = color.alpha * (0.4f + phase * 0.6f)),
                radius = 3f + norm * 5f,
                center = Offset(x, y),
            )
        }
    }
}

/** Pomodoro tamamlandığında dopamin odaklı kısa kutlama (mola öncesi). */
@Composable
fun PomodoroCompleteOverlay(
    workMinutesCompleted: Int,
    nextBreakMinutes: Int,
    onDismiss: () -> Unit,
) {
    val scrimAlpha by animateFloatAsState(0.62f, animationSpec = tween(220), label = "pomo-scrim")
    var entranceReady by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        entranceReady = false
        delay(24)
        entranceReady = true
    }
    val cardScale by animateFloatAsState(
        targetValue = if (entranceReady) 1f else 0.78f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 340f),
        label = "pomo-scale",
    )
    val cardAlpha by animateFloatAsState(
        targetValue = if (entranceReady) 1f else 0f,
        animationSpec = tween(320, easing = FastOutSlowInEasing),
        label = "pomo-alpha",
    )
    val ringPulse = rememberInfiniteTransition(label = "pomo-ring")
    val pulse by ringPulse.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(850, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pomo-pulse",
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = scrimAlpha))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss,
            ),
        contentAlignment = Alignment.Center,
    ) {
        ConfettiBurstLayer(modifier = Modifier.fillMaxSize())

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .scale(cardScale * pulse.coerceIn(0.95f, 1.03f))
                .alpha(cardAlpha)
                .padding(28.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) { },
        ) {
            Box(
                modifier = Modifier
                    .shadow(26.dp, CircleShape, spotColor = ZenColors.AccentOrange.copy(alpha = 0.5f))
                    .size(118.dp)
                    .background(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                ZenColors.AccentOrange.copy(alpha = 0.35f),
                                Color(0xFFFFEDD5),
                            ),
                        ),
                        shape = CircleShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Outlined.Timer,
                    contentDescription = null,
                    tint = ZenColors.AccentOrange,
                    modifier = Modifier.size(58.dp),
                )
            }
            Spacer(modifier = Modifier.height(20.dp))
            Text(
                "POMODORO TAMAMLANDI",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp,
                color = Color.White.copy(alpha = 0.72f),
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                "Harika iş çıkardın",
                fontSize = 26.sp,
                fontWeight = FontWeight.Black,
                color = Color.White,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                "$workMinutesCompleted dk odak bloğu",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White.copy(alpha = 0.55f),
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                "+25 XP",
                fontSize = 40.sp,
                fontWeight = FontWeight.Black,
                color = ZenColors.AccentGreen,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                "Şimdi ${nextBreakMinutes} dakikalık molan başlıyor",
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = Color.White.copy(alpha = 0.72f),
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(26.dp))
            TapHintFooter()
        }
    }
}
