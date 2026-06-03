package com.yusufpolat.target.ui.gamification

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yusufpolat.target.gamification.BadgeTier
import com.yusufpolat.target.gamification.TieredAchievement
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Procedural Gamification Engine'in görsel imzası: tek bir madalyon içinde
 *  - Sürekli **Glow** (radial gradient + nefes alma)
 *  - Tier'a duyarlı **Ring** (progress arc + Diamond gradient halka)
 *  - Yeni tier kilidi açıldığında **Particle Burst** (Canvas tabanlı parçacık patlaması)
 *  - Detay kartına geçişte **3D Flip** (graphicsLayer.rotationY)
 *
 * Tüm efektler tek frame'de çiziliyor; ağır Bitmap allocate yok → 60fps koruma.
 */
@Composable
fun TieredBadgeMedallion(
    achievement: TieredAchievement,
    modifier: Modifier = Modifier,
    size: Dp = 132.dp,
    glowEnabled: Boolean = true,
    triggerBurst: Boolean = false,
    flipFront: Boolean = true,
    onBurstConsumed: () -> Unit = {},
) {
    val tier = achievement.currentTier
    val palette = tier.palette
    val locked = tier == BadgeTier.NONE

    // ---- Animasyon kayıtları ----
    val infinite = rememberInfiniteTransition(label = "tier-medallion")
    val breath by infinite.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(1700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "breath",
    )
    val sweep by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(6_400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "sweep",
    )

    // ---- 3D Flip ----
    val flipState = remember { Animatable(0f) }
    LaunchedEffect(flipFront) {
        val target = if (flipFront) 0f else 180f
        flipState.animateTo(
            target,
            animationSpec = tween(540, easing = FastOutSlowInEasing),
        )
    }

    // ---- Particle burst ----
    val burstProgress = remember { Animatable(0f) }
    var particles by remember(achievement.key) { mutableStateOf<List<Particle>>(emptyList()) }
    LaunchedEffect(triggerBurst, achievement.key, tier) {
        if (!triggerBurst || tier == BadgeTier.NONE) return@LaunchedEffect
        particles = generateParticles(tier, seed = achievement.key.hashCode().toLong())
        burstProgress.snapTo(0f)
        burstProgress.animateTo(1f, animationSpec = tween(900, easing = FastOutSlowInEasing))
        burstProgress.snapTo(0f)
        particles = emptyList()
        onBurstConsumed()
    }

    val rotation = flipState.value
    val showFront = rotation <= 90f || rotation >= 270f

    Box(
        modifier = modifier.size(size * 1.6f),
        contentAlignment = Alignment.Center,
    ) {
        // Particle burst (en arkada — disk arkasına ışık spridi gibi)
        if (burstProgress.value > 0.02f && particles.isNotEmpty()) {
            ParticleBurstLayer(
                particles = particles,
                progress = burstProgress.value,
                modifier = Modifier.size(size * 1.6f),
                tintFallback = palette.glow,
            )
        }

        // Glow halkası (nefes)
        if (glowEnabled && !locked) {
            GlowRing(
                color = palette.glow,
                accent = palette.ringHighlight,
                modifier = Modifier
                    .size(size)
                    .alpha(if (locked) 0.0f else 0.55f),
                breath = breath,
            )
        }

        // 3D Flip kapsayıcı
        Box(
            modifier = Modifier
                .size(size)
                .graphicsLayer {
                    rotationY = rotation
                    cameraDistance = 14f * this.density
                },
            contentAlignment = Alignment.Center,
        ) {
            if (showFront) {
                MedallionFront(
                    achievement = achievement,
                    sweep = sweep,
                    breath = if (glowEnabled) breath else 1f,
                    sizeDp = size,
                )
            } else {
                Box(
                    modifier = Modifier
                        .graphicsLayer { rotationY = 180f }
                        .size(size),
                    contentAlignment = Alignment.Center,
                ) {
                    MedallionBack(
                        achievement = achievement,
                        sizeDp = size,
                    )
                }
            }
        }
    }
}

@Composable
private fun MedallionFront(
    achievement: TieredAchievement,
    sweep: Float,
    breath: Float,
    sizeDp: Dp,
) {
    val palette = achievement.currentTier.palette
    val ring = achievement.ringProgress.coerceIn(0f, 1f)

    Box(
        modifier = Modifier
            .size(sizeDp)
            .graphicsLayer {
                scaleX = breath
                scaleY = breath
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(sizeDp)) {
            val outerR = size.minDimension / 2f
            val center = Offset(size.width / 2f, size.height / 2f)

            // Arka disk gradient (Diamond için extra brüt halka katmanı)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.ringHighlight,
                        palette.secondary,
                        palette.primary,
                    ),
                    center = center,
                    radius = outerR,
                ),
                radius = outerR,
                center = center,
            )

            // İnce iç ışık halkası
            drawCircle(
                color = palette.ringHighlight.copy(alpha = 0.65f),
                radius = outerR * 0.74f,
                center = center,
                style = Stroke(width = 2f),
            )

            // Tier'a göre dönen "sweep" highlight (Diamond/Platinum'da daha belirgin)
            val sweepAlpha = when (achievement.currentTier) {
                BadgeTier.DIAMOND -> 0.85f
                BadgeTier.PLATINUM -> 0.65f
                BadgeTier.GOLD -> 0.45f
                BadgeTier.SILVER -> 0.32f
                BadgeTier.BRONZE -> 0.22f
                BadgeTier.NONE -> 0.0f
            }
            if (sweepAlpha > 0f) {
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(
                            Color.Transparent,
                            palette.ringHighlight.copy(alpha = sweepAlpha),
                            Color.Transparent,
                            Color.Transparent,
                            Color.Transparent,
                        ),
                        center = center,
                    ),
                    startAngle = sweep,
                    sweepAngle = 90f,
                    useCenter = false,
                    topLeft = Offset(center.x - outerR * 0.86f, center.y - outerR * 0.86f),
                    size = androidx.compose.ui.geometry.Size(outerR * 1.72f, outerR * 1.72f),
                    style = Stroke(width = outerR * 0.18f),
                )
            }

            // Progress arc (sonraki tier'a kalan)
            val ringStroke = outerR * 0.12f
            drawArc(
                color = Color.Black.copy(alpha = 0.18f),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(
                    center.x - (outerR - ringStroke),
                    center.y - (outerR - ringStroke),
                ),
                size = androidx.compose.ui.geometry.Size(
                    (outerR - ringStroke) * 2,
                    (outerR - ringStroke) * 2,
                ),
                style = Stroke(width = ringStroke * 0.6f),
            )
            drawArc(
                color = palette.ringHighlight,
                startAngle = -90f,
                sweepAngle = 360f * ring,
                useCenter = false,
                topLeft = Offset(
                    center.x - (outerR - ringStroke),
                    center.y - (outerR - ringStroke),
                ),
                size = androidx.compose.ui.geometry.Size(
                    (outerR - ringStroke) * 2,
                    (outerR - ringStroke) * 2,
                ),
                style = Stroke(width = ringStroke * 0.62f, cap = androidx.compose.ui.graphics.StrokeCap.Round),
            )
        }

        // İkon overlay'i
        Icon(
            imageVector = achievement.icon,
            contentDescription = achievement.title,
            tint = if (achievement.currentTier == BadgeTier.NONE) {
                palette.primary.copy(alpha = 0.4f)
            } else {
                Color.White
            },
            modifier = Modifier.size(sizeDp * 0.42f),
        )
    }
}

@Composable
private fun MedallionBack(
    achievement: TieredAchievement,
    sizeDp: Dp,
) {
    val palette = achievement.currentTier.palette
    Box(
        modifier = Modifier
            .size(sizeDp),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(sizeDp)) {
            val r = size.minDimension / 2f
            val c = Offset(size.width / 2f, size.height / 2f)
            drawCircle(
                brush = Brush.linearGradient(
                    colors = listOf(palette.primary, palette.secondary.copy(alpha = 0.9f)),
                ),
                radius = r,
                center = c,
            )
            // Hafif dokulu çapraz tarama (engraving simülasyonu)
            for (i in -8..8) {
                drawLine(
                    color = Color.White.copy(alpha = 0.06f),
                    start = Offset(0f, size.height / 2 + i * 8f),
                    end = Offset(size.width, size.height / 2 + i * 4f),
                    strokeWidth = 1f,
                )
            }
        }
        Text(
            text = achievement.currentTier.displayName.uppercase(),
            fontSize = (sizeDp.value * 0.13f).sp,
            fontWeight = FontWeight.Black,
            color = Color.White,
        )
    }
}

@Composable
private fun GlowRing(
    color: Color,
    accent: Color,
    modifier: Modifier,
    breath: Float,
) {
    Canvas(modifier = modifier) {
        val r = size.minDimension / 2f * breath
        val center = Offset(size.width / 2f, size.height / 2f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    accent.copy(alpha = 0.55f),
                    color.copy(alpha = 0.42f),
                    color.copy(alpha = 0.12f),
                    Color.Transparent,
                ),
                center = center,
                radius = r * 1.45f,
            ),
            radius = r * 1.45f,
            center = center,
        )
    }
}

@Composable
private fun ParticleBurstLayer(
    particles: List<Particle>,
    progress: Float,
    modifier: Modifier,
    tintFallback: Color,
) {
    Canvas(modifier = modifier) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val maxR = size.minDimension * 0.5f
        particles.forEach { p ->
            val travelled = p.distanceFactor * maxR * progress
            val a = p.angleRad
            val x = center.x + cos(a) * travelled
            val y = center.y + sin(a) * travelled + (progress * progress * p.gravity * 22f)
            val alpha = (1f - progress) * p.alpha
            drawCircle(
                color = (p.color ?: tintFallback).copy(alpha = alpha.coerceIn(0f, 1f)),
                radius = p.radius * (1f - progress * 0.45f),
                center = Offset(x, y),
            )
        }
    }
}

private data class Particle(
    val angleRad: Float,
    val distanceFactor: Float,
    val radius: Float,
    val gravity: Float,
    val alpha: Float,
    val color: Color?,
)

private fun generateParticles(tier: BadgeTier, seed: Long): List<Particle> {
    val rnd = Random(seed)
    val count = when (tier) {
        BadgeTier.DIAMOND -> 84
        BadgeTier.PLATINUM -> 64
        BadgeTier.GOLD -> 48
        BadgeTier.SILVER -> 36
        BadgeTier.BRONZE -> 24
        BadgeTier.NONE -> 0
    }
    val palette = tier.palette
    val accentChoices = listOf(palette.glow, palette.ringHighlight, palette.secondary)
    return List(count) {
        val angle = rnd.nextFloat() * 2f * PI.toFloat()
        Particle(
            angleRad = angle,
            distanceFactor = 0.55f + rnd.nextFloat() * 0.55f,
            radius = 3f + rnd.nextFloat() * 5.5f,
            gravity = 0.4f + rnd.nextFloat() * 0.8f,
            alpha = 0.7f + rnd.nextFloat() * 0.3f,
            color = accentChoices[rnd.nextInt(accentChoices.size)],
        )
    }
}
